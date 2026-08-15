package com.elevate.health_care.features.reservation.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.common.exception.SlotAlreadyBookedException;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.admin.service.ClinicAdminProfileService;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.clinic.dto.ClinicResponse;
import com.elevate.health_care.features.clinic.service.ClinicService;
import com.elevate.health_care.features.doctor.dto.DoctorProfileResponse;
import com.elevate.health_care.features.doctor.service.DoctorProfileService;
import com.elevate.health_care.features.notification.entity.NotificationType;
import com.elevate.health_care.features.notification.event.AppointmentDomainEvent;
import com.elevate.health_care.features.patient.dto.DependentResponse;
import com.elevate.health_care.features.patient.dto.PatientProfileResponse;
import com.elevate.health_care.features.patient.service.PatientProfileService;
import com.elevate.health_care.features.reservation.dto.CancelReservationRequest;
import com.elevate.health_care.features.reservation.dto.CreateReservationRequest;
import com.elevate.health_care.features.reservation.dto.ReservationResponse;
import com.elevate.health_care.features.reservation.dto.UpdateReservationStatusRequest;
import com.elevate.health_care.features.reservation.entity.Reservation;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import com.elevate.health_care.features.reservation.mapper.ReservationMapper;
import com.elevate.health_care.features.reservation.repository.ReservationRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReservationServiceImpl implements ReservationService {

    private static final Set<ReservationStatus> ACTIVE_STATUSES = Set.of(
            ReservationStatus.PENDING_CONFIRMATION,
            ReservationStatus.CONFIRMED
    );

    private final ReservationRepository reservationRepository;
    private final ReservationMapper reservationMapper;
    private final DoctorProfileService doctorProfileService;
    private final PatientProfileService patientProfileService;
    private final ClinicService clinicService;
    private final ClinicAdminProfileService clinicAdminProfileService;
    private final UserDirectoryService userDirectoryService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public ReservationResponse bookReservation(UUID patientId, CreateReservationRequest request) {
        if (request.appointmentDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Appointment date cannot be in the past");
        }
        if (!request.endTime().isAfter(request.startTime())) {
            throw new IllegalArgumentException("Appointment endTime must be after startTime");
        }

        // 1. Validate Doctor
        DoctorProfileResponse doctor = doctorProfileService.getDoctorProfileById(request.doctorId());
        BigDecimal price = doctor.pricePerVisit() != null ? doctor.pricePerVisit() : BigDecimal.ZERO;

        // 2. Validate Dependent (if applicable)
        if (request.dependentId() != null) {
            boolean belongsToPatient = patientProfileService.isDependentOwnedByPatient(patientId, request.dependentId());
            if (!belongsToPatient) {
                throw new EntityNotFoundException();
            }
        }

        // 3. Double-booking check (fast user-friendly pre-check)
        boolean isSlotTaken = reservationRepository.existsByDoctorIdAndAppointmentDateAndStartTimeAndStatusIn(
                request.doctorId(),
                request.appointmentDate(),
                request.startTime(),
                ACTIVE_STATUSES
        );
        if (isSlotTaken) {
            throw new SlotAlreadyBookedException();
        }

        // 4. Create and persist reservation
        Reservation reservation = reservationMapper.toEntity(request);
        reservation.setPatientId(patientId);
        reservation.setStatus(ReservationStatus.PENDING_CONFIRMATION);
        reservation.setPrice(price);

        Reservation saved;
        try {
            saved = reservationRepository.saveAndFlush(reservation);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new SlotAlreadyBookedException();
        }

        // 5. Publish domain event
        eventPublisher.publishEvent(new AppointmentDomainEvent(
                saved.getId(),
                saved.getPatientId(),
                saved.getDoctorId(),
                saved.getClinicId(),
                NotificationType.APPOINTMENT_BOOKED,
                "New appointment booked for " + saved.getAppointmentDate() + " at " + saved.getStartTime()
        ));

        return buildResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ReservationResponse getReservationById(UUID currentUserId, UUID reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(EntityNotFoundException::new);

        boolean isPatient = reservation.getPatientId().equals(currentUserId);
        boolean isDoctor = reservation.getDoctorId().equals(currentUserId);

        boolean isClinicAdmin = false;
        if (reservation.getClinicId() != null) {
            try {
                UUID adminClinicId = clinicAdminProfileService.getClinicId(currentUserId);
                isClinicAdmin = reservation.getClinicId().equals(adminClinicId);
            } catch (Exception ignored) {
            }
        }

        if (!isPatient && !isDoctor && !isClinicAdmin) {
            throw new org.springframework.security.access.AccessDeniedException("Not authorized to view this reservation");
        }

        return buildResponse(reservation);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReservationResponse> listPatientReservations(UUID patientId, ReservationStatus status, Pageable pageable) {
        Page<Reservation> page = (status != null)
                ? reservationRepository.findByPatientIdAndStatusOrderByAppointmentDateDescStartTimeDesc(patientId, status, pageable)
                : reservationRepository.findByPatientIdOrderByAppointmentDateDescStartTimeDesc(patientId, pageable);

        return buildBatchResponses(page);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReservationResponse> listDoctorReservations(
            UUID doctorId, LocalDate date, ReservationStatus status, Pageable pageable) {
        Page<Reservation> page;
        if (date != null && status != null) {
            page = reservationRepository.findByDoctorIdAndAppointmentDateAndStatusOrderByStartTimeAsc(doctorId, date, status, pageable);
        } else if (date != null) {
            page = reservationRepository.findByDoctorIdAndAppointmentDateOrderByStartTimeAsc(doctorId, date, pageable);
        } else if (status != null) {
            page = reservationRepository.findByDoctorIdAndStatusOrderByAppointmentDateDescStartTimeDesc(doctorId, status, pageable);
        } else {
            page = reservationRepository.findByDoctorIdOrderByAppointmentDateDescStartTimeDesc(doctorId, pageable);
        }

        return buildBatchResponses(page);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReservationResponse> listClinicReservations(
            UUID clinicAdminId, LocalDate date, ReservationStatus status, Pageable pageable) {
        UUID clinicId = clinicAdminProfileService.getClinicId(clinicAdminId);
        if (clinicId == null) {
            return Page.empty(pageable);
        }

        Page<Reservation> page;
        if (date != null && status != null) {
            page = reservationRepository.findByClinicIdAndAppointmentDateAndStatusOrderByStartTimeAsc(clinicId, date, status, pageable);
        } else if (date != null) {
            page = reservationRepository.findByClinicIdAndAppointmentDateOrderByStartTimeAsc(clinicId, date, pageable);
        } else if (status != null) {
            page = reservationRepository.findByClinicIdAndStatusOrderByAppointmentDateDescStartTimeDesc(clinicId, status, pageable);
        } else {
            page = reservationRepository.findByClinicIdOrderByAppointmentDateDescStartTimeDesc(clinicId, pageable);
        }

        return buildBatchResponses(page);
    }

    @Override
    @Transactional
    public ReservationResponse cancelReservation(UUID currentUserId, UUID reservationId, CancelReservationRequest request) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(EntityNotFoundException::new);

        if (reservation.getStatus() == ReservationStatus.COMPLETED || reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalStateException("Cannot cancel a completed or already cancelled reservation.");
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setCancellationReason(request != null ? request.reason() : null);
        reservation.setCancelledBy(currentUserId.toString());

        Reservation updated = reservationRepository.save(reservation);

        eventPublisher.publishEvent(new AppointmentDomainEvent(
                updated.getId(),
                updated.getPatientId(),
                updated.getDoctorId(),
                updated.getClinicId(),
                NotificationType.APPOINTMENT_CANCELLED,
                request != null ? request.reason() : "Cancelled by user"
        ));

        return buildResponse(updated);
    }

    @Override
    @Transactional
    public ReservationResponse updateReservationStatus(UUID doctorOrAdminId, UUID reservationId, UpdateReservationStatusRequest request) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(EntityNotFoundException::new);

        reservation.setStatus(request.status());
        Reservation updated = reservationRepository.save(reservation);

        NotificationType eventType = switch (request.status()) {
            case CONFIRMED -> NotificationType.APPOINTMENT_CONFIRMED;
            case COMPLETED -> NotificationType.APPOINTMENT_COMPLETED;
            case CANCELLED -> NotificationType.APPOINTMENT_CANCELLED;
            default -> NotificationType.APPOINTMENT_BOOKED;
        };

        eventPublisher.publishEvent(new AppointmentDomainEvent(
                updated.getId(),
                updated.getPatientId(),
                updated.getDoctorId(),
                updated.getClinicId(),
                eventType,
                "Status updated to " + request.status()
        ));

        return buildResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public ReservationResponse getReservationDirect(UUID reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(EntityNotFoundException::new);
        return buildResponse(reservation);
    }

    @Override
    @Transactional
    public void updateReservationStatusDirect(UUID reservationId, ReservationStatus newStatus) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(EntityNotFoundException::new);
        reservation.setStatus(newStatus);
        reservationRepository.save(reservation);
    }

    @Override
    @Transactional(readOnly = true)
    public long countReservations() {
        return reservationRepository.count();
    }

    @Override
    @Transactional(readOnly = true)
    public long countReservationsByStatus(ReservationStatus status) {
        return reservationRepository.countByStatus(status);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal sumCompletedRevenue() {
        BigDecimal sum = reservationRepository.sumPriceByStatus(ReservationStatus.COMPLETED);
        return sum != null ? sum : BigDecimal.ZERO;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LocalTime> findActiveSlotStartTimes(UUID doctorId, LocalDate date) {
        return reservationRepository.findActiveSlotTimesByDoctorAndDate(doctorId, date, ACTIVE_STATUSES);
    }

    private ReservationResponse buildResponse(Reservation r) {
        UserSummaryResponse patientUser = userDirectoryService.getUserSummary(r.getPatientId()).orElse(null);
        String patientName = (patientUser != null) ? patientUser.name() : null;
        String patientPhone = (patientUser != null) ? patientUser.phone() : null;

        UserSummaryResponse doctorUser = userDirectoryService.getUserSummary(r.getDoctorId()).orElse(null);
        String doctorName = (doctorUser != null) ? doctorUser.name() : null;

        String clinicName = null;
        if (r.getClinicId() != null) {
            try {
                ClinicResponse clinic = clinicService.getClinicById(r.getClinicId());
                clinicName = (clinic != null) ? clinic.name() : null;
            } catch (Exception ignored) {
            }
        }

        String dependentName = null;
        if (r.getDependentId() != null) {
            try {
                PatientProfileResponse patient = patientProfileService.getPatientProfileById(r.getPatientId());
                if (patient != null && patient.dependents() != null) {
                    dependentName = patient.dependents().stream()
                            .filter(d -> d.id().equals(r.getDependentId()))
                            .map(DependentResponse::name)
                            .findFirst()
                            .orElse(null);
                }
            } catch (Exception ignored) {
            }
        }

        return new ReservationResponse(
                r.getId(),
                r.getPatientId(),
                patientName,
                patientPhone,
                r.getDependentId(),
                dependentName,
                r.getDoctorId(),
                doctorName,
                r.getClinicId(),
                clinicName,
                r.getReservationType(),
                r.getStatus(),
                r.getAppointmentDate(),
                r.getStartTime(),
                r.getEndTime(),
                r.getPrice(),
                r.getNotes(),
                r.getCancellationReason(),
                r.getCancelledBy(),
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }

    private Page<ReservationResponse> buildBatchResponses(Page<Reservation> page) {
        List<Reservation> reservations = page.getContent();
        if (reservations.isEmpty()) {
            return new PageImpl<>(List.of(), page.getPageable(), page.getTotalElements());
        }

        Set<UUID> userIds = new HashSet<>();
        Set<UUID> clinicIds = new HashSet<>();
        Set<UUID> patientIds = new HashSet<>();

        for (Reservation r : reservations) {
            if (r.getPatientId() != null) {
                userIds.add(r.getPatientId());
                patientIds.add(r.getPatientId());
            }
            if (r.getDoctorId() != null) {
                userIds.add(r.getDoctorId());
            }
            if (r.getClinicId() != null) {
                clinicIds.add(r.getClinicId());
            }
        }

        Map<UUID, UserSummaryResponse> userMap = userDirectoryService.getUserSummaries(userIds);
        Map<UUID, ClinicResponse> clinicMap = clinicService.getClinicsByIds(clinicIds);
        Map<UUID, PatientProfileResponse> patientMap = patientProfileService.getPatientProfilesByIds(patientIds);

        List<ReservationResponse> content = reservations.stream()
                .map(r -> {
                    UserSummaryResponse patient = userMap.get(r.getPatientId());
                    String patientName = (patient != null) ? patient.name() : null;
                    String patientPhone = (patient != null) ? patient.phone() : null;

                    UserSummaryResponse doctor = userMap.get(r.getDoctorId());
                    String doctorName = (doctor != null) ? doctor.name() : null;

                    ClinicResponse clinic = clinicMap.get(r.getClinicId());
                    String clinicName = (clinic != null) ? clinic.name() : null;

                    String dependentName = null;
                    if (r.getDependentId() != null) {
                        PatientProfileResponse patientProfile = patientMap.get(r.getPatientId());
                        if (patientProfile != null && patientProfile.dependents() != null) {
                            dependentName = patientProfile.dependents().stream()
                                    .filter(d -> d.id().equals(r.getDependentId()))
                                    .map(DependentResponse::name)
                                    .findFirst()
                                    .orElse(null);
                        }
                    }

                    return new ReservationResponse(
                            r.getId(),
                            r.getPatientId(),
                            patientName,
                            patientPhone,
                            r.getDependentId(),
                            dependentName,
                            r.getDoctorId(),
                            doctorName,
                            r.getClinicId(),
                            clinicName,
                            r.getReservationType(),
                            r.getStatus(),
                            r.getAppointmentDate(),
                            r.getStartTime(),
                            r.getEndTime(),
                            r.getPrice(),
                            r.getNotes(),
                            r.getCancellationReason(),
                            r.getCancelledBy(),
                            r.getCreatedAt(),
                            r.getUpdatedAt()
                    );
                })
                .toList();

        return new PageImpl<>(content, page.getPageable(), page.getTotalElements());
    }
}
