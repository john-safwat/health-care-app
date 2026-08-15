package com.elevate.health_care.features.reservation.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.admin.entity.ClinicAdminProfile;
import com.elevate.health_care.features.admin.repository.ClinicAdminProfileRepository;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.repository.AuthRepository;
import com.elevate.health_care.features.clinic.entity.Clinic;
import com.elevate.health_care.features.clinic.repository.ClinicRepository;
import com.elevate.health_care.features.doctor.entity.DoctorProfile;
import com.elevate.health_care.features.doctor.repository.DoctorProfileRepository;
import com.elevate.health_care.features.patient.entity.Dependent;
import com.elevate.health_care.features.patient.entity.PatientProfile;
import com.elevate.health_care.features.patient.repository.PatientProfileRepository;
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
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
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
    private final DoctorProfileRepository doctorProfileRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final ClinicRepository clinicRepository;
    private final ClinicAdminProfileRepository clinicAdminProfileRepository;
    private final AuthRepository authRepository;
    private final org.springframework.context.ApplicationEventPublisher eventPublisher;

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
        DoctorProfile doctor = doctorProfileRepository.findById(request.doctorId())
                .orElseThrow(EntityNotFoundException::new);

        BigDecimal price = doctor.getPricePerVisit() != null ? doctor.getPricePerVisit() : BigDecimal.ZERO;

        // 2. Validate Dependent (if applicable)
        if (request.dependentId() != null) {
            PatientProfile patient = patientProfileRepository.findById(patientId)
                    .orElseThrow(EntityNotFoundException::new);
            boolean belongsToPatient = patient.getDependents() != null && patient.getDependents().stream()
                    .anyMatch(d -> d.getId().equals(request.dependentId()));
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
            throw new com.elevate.health_care.common.exception.SlotAlreadyBookedException();
        }

        // 4. Create and persist reservation (DB partial unique index enforces strict concurrency atomicity)
        Reservation reservation = reservationMapper.toEntity(request);
        reservation.setPatientId(patientId);
        reservation.setPrice(price);
        reservation.setStatus(ReservationStatus.PENDING_CONFIRMATION);

        Reservation saved;
        try {
            saved = reservationRepository.saveAndFlush(reservation);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new com.elevate.health_care.common.exception.SlotAlreadyBookedException();
        }

        // Publish booking event
        eventPublisher.publishEvent(new com.elevate.health_care.features.notification.event.AppointmentDomainEvent(
                saved.getId(),
                saved.getPatientId(),
                saved.getDoctorId(),
                saved.getClinicId(),
                com.elevate.health_care.features.notification.entity.NotificationType.APPOINTMENT_BOOKED,
                saved.getAppointmentDate() + " at " + saved.getStartTime()
        ));

        return buildResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ReservationResponse getReservationById(UUID currentUserId, UUID reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(EntityNotFoundException::new);

        // Security check: caller must be patient, doctor, or clinic admin assigned to clinic
        boolean isPatient = reservation.getPatientId().equals(currentUserId);
        boolean isDoctor = reservation.getDoctorId().equals(currentUserId);
        boolean isClinicAdmin = false;
        if (reservation.getClinicId() != null) {
            ClinicAdminProfile admin = clinicAdminProfileRepository.findById(currentUserId).orElse(null);
            isClinicAdmin = (admin != null && reservation.getClinicId().equals(admin.getClinicId()));
        }

        if (!isPatient && !isDoctor && !isClinicAdmin) {
            throw new EntityNotFoundException();
        }

        return buildResponse(reservation);
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<ReservationResponse> listPatientReservations(
            UUID patientId, ReservationStatus status, org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<Reservation> page = (status != null)
                ? reservationRepository.findByPatientIdAndStatusOrderByAppointmentDateDescStartTimeDesc(patientId, status, pageable)
                : reservationRepository.findByPatientIdOrderByAppointmentDateDescStartTimeDesc(patientId, pageable);

        return page.map(this::buildResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<ReservationResponse> listDoctorReservations(
            UUID doctorId, LocalDate date, ReservationStatus status, org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<Reservation> page;
        if (date != null && status != null) {
            page = reservationRepository.findByDoctorIdAndAppointmentDateAndStatusOrderByStartTimeAsc(doctorId, date, status, pageable);
        } else if (date != null) {
            page = reservationRepository.findByDoctorIdAndAppointmentDateOrderByStartTimeAsc(doctorId, date, pageable);
        } else if (status != null) {
            page = reservationRepository.findByDoctorIdAndStatusOrderByAppointmentDateDescStartTimeDesc(doctorId, status, pageable);
        } else {
            page = reservationRepository.findByDoctorIdOrderByAppointmentDateDescStartTimeDesc(doctorId, pageable);
        }

        return page.map(this::buildResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<ReservationResponse> listClinicReservations(
            UUID clinicAdminId, LocalDate date, ReservationStatus status, org.springframework.data.domain.Pageable pageable) {
        ClinicAdminProfile admin = clinicAdminProfileRepository.findById(clinicAdminId)
                .orElseThrow(EntityNotFoundException::new);

        if (admin.getClinicId() == null) {
            return org.springframework.data.domain.Page.empty(pageable);
        }

        UUID clinicId = admin.getClinicId();
        org.springframework.data.domain.Page<Reservation> page;
        if (date != null && status != null) {
            page = reservationRepository.findByClinicIdAndAppointmentDateAndStatusOrderByStartTimeAsc(clinicId, date, status, pageable);
        } else if (date != null) {
            page = reservationRepository.findByClinicIdAndAppointmentDateOrderByStartTimeAsc(clinicId, date, pageable);
        } else if (status != null) {
            page = reservationRepository.findByClinicIdAndStatusOrderByAppointmentDateDescStartTimeDesc(clinicId, status, pageable);
        } else {
            page = reservationRepository.findByClinicIdOrderByAppointmentDateDescStartTimeDesc(clinicId, pageable);
        }

        return page.map(this::buildResponse);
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

        // Publish cancel event
        eventPublisher.publishEvent(new com.elevate.health_care.features.notification.event.AppointmentDomainEvent(
                updated.getId(),
                updated.getPatientId(),
                updated.getDoctorId(),
                updated.getClinicId(),
                com.elevate.health_care.features.notification.entity.NotificationType.APPOINTMENT_CANCELLED,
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
        if (request.status() == ReservationStatus.CANCELLED) {
            reservation.setCancellationReason(request.reason());
            reservation.setCancelledBy(doctorOrAdminId.toString());
        }

        Reservation updated = reservationRepository.save(reservation);

        // Map status to notification event
        com.elevate.health_care.features.notification.entity.NotificationType eventType = switch (request.status()) {
            case CONFIRMED -> com.elevate.health_care.features.notification.entity.NotificationType.APPOINTMENT_CONFIRMED;
            case CANCELLED -> com.elevate.health_care.features.notification.entity.NotificationType.APPOINTMENT_CANCELLED;
            case COMPLETED -> com.elevate.health_care.features.notification.entity.NotificationType.APPOINTMENT_COMPLETED;
            default -> com.elevate.health_care.features.notification.entity.NotificationType.GENERAL;
        };

        eventPublisher.publishEvent(new com.elevate.health_care.features.notification.event.AppointmentDomainEvent(
                updated.getId(),
                updated.getPatientId(),
                updated.getDoctorId(),
                updated.getClinicId(),
                eventType,
                "Status updated to " + request.status()
        ));

        return buildResponse(updated);
    }

    private ReservationResponse buildResponse(Reservation r) {
        AppUser patientUser = authRepository.findById(r.getPatientId()).orElse(null);
        String patientName = (patientUser != null) ? patientUser.getName() : null;
        String patientPhone = (patientUser != null) ? patientUser.getPhone() : null;

        AppUser doctorUser = authRepository.findById(r.getDoctorId()).orElse(null);
        String doctorName = (doctorUser != null) ? doctorUser.getName() : null;

        String clinicName = null;
        if (r.getClinicId() != null) {
            Clinic clinic = clinicRepository.findById(r.getClinicId()).orElse(null);
            clinicName = (clinic != null) ? clinic.getName() : null;
        }

        String dependentName = null;
        if (r.getDependentId() != null) {
            PatientProfile patient = patientProfileRepository.findById(r.getPatientId()).orElse(null);
            if (patient != null && patient.getDependents() != null) {
                dependentName = patient.getDependents().stream()
                        .filter(d -> d.getId().equals(r.getDependentId()))
                        .map(Dependent::getName)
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
    }
}
