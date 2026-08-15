package com.elevate.health_care.features.reservation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.common.exception.SlotAlreadyBookedException;
import com.elevate.health_care.features.admin.service.ClinicAdminProfileService;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.clinic.service.ClinicService;
import com.elevate.health_care.features.doctor.dto.DoctorProfileResponse;
import com.elevate.health_care.features.doctor.service.DoctorProfileService;
import com.elevate.health_care.features.patient.service.PatientProfileService;
import com.elevate.health_care.features.reservation.dto.CancelReservationRequest;
import com.elevate.health_care.features.reservation.dto.CreateReservationRequest;
import com.elevate.health_care.features.reservation.dto.ReservationResponse;
import com.elevate.health_care.features.reservation.dto.UpdateReservationStatusRequest;
import com.elevate.health_care.features.reservation.entity.Reservation;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import com.elevate.health_care.features.reservation.entity.ReservationType;
import com.elevate.health_care.features.reservation.mapper.ReservationMapper;
import com.elevate.health_care.features.reservation.repository.ReservationRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class ReservationServiceImplTest {

    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private DoctorProfileService doctorProfileService;
    @Mock
    private PatientProfileService patientProfileService;
    @Mock
    private ClinicService clinicService;
    @Mock
    private ClinicAdminProfileService clinicAdminProfileService;
    @Mock
    private UserDirectoryService userDirectoryService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private ReservationMapper reservationMapper;
    private ReservationServiceImpl reservationService;

    @BeforeEach
    void setUp() {
        reservationMapper = Mappers.getMapper(ReservationMapper.class);
        reservationService = new ReservationServiceImpl(
                reservationRepository,
                reservationMapper,
                doctorProfileService,
                patientProfileService,
                clinicService,
                clinicAdminProfileService,
                userDirectoryService,
                eventPublisher
        );
    }

    @Test
    void bookReservation_valid_createsSuccessfully() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        LocalDate futureDate = LocalDate.now().plusDays(2);

        DoctorProfileResponse doctor = new DoctorProfileResponse(
                doctorId, "Dr. Doctor", "doc@example.com", "+201000000000", "Bio", List.of("CARDIOLOGY"), BigDecimal.valueOf(350), List.of()
        );

        when(doctorProfileService.getDoctorProfileById(doctorId)).thenReturn(doctor);
        when(reservationRepository.existsByDoctorIdAndAppointmentDateAndStartTimeAndStatusIn(
                eq(doctorId), eq(futureDate), eq(LocalTime.of(10, 0)), anyCollection()))
                .thenReturn(false);

        when(reservationRepository.saveAndFlush(any(Reservation.class))).thenAnswer(i -> {
            Reservation r = i.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        CreateReservationRequest request = new CreateReservationRequest(
                doctorId,
                null,
                null,
                ReservationType.IN_PERSON,
                futureDate,
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                "First consultation"
        );

        ReservationResponse response = reservationService.bookReservation(patientId, request);

        assertNotNull(response.id());
        assertEquals(patientId, response.patientId());
        assertEquals(doctorId, response.doctorId());
        assertEquals(ReservationStatus.PENDING_CONFIRMATION, response.status());
        assertEquals(BigDecimal.valueOf(350), response.price());
    }

    @Test
    void bookReservation_pastDate_throwsIllegalArgumentException() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        LocalDate pastDate = LocalDate.now().minusDays(1);

        CreateReservationRequest request = new CreateReservationRequest(
                doctorId,
                null,
                null,
                ReservationType.IN_PERSON,
                pastDate,
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                "Past"
        );

        assertThrows(IllegalArgumentException.class, () -> reservationService.bookReservation(patientId, request));
    }

    @Test
    void bookReservation_whenSlotAlreadyBooked_throwsSlotAlreadyBookedException() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        LocalDate futureDate = LocalDate.now().plusDays(2);

        DoctorProfileResponse doctor = new DoctorProfileResponse(
                doctorId, "Dr. Doctor", "doc@example.com", "+201000000000", "Bio", List.of("CARDIOLOGY"), BigDecimal.valueOf(350), List.of()
        );

        when(doctorProfileService.getDoctorProfileById(doctorId)).thenReturn(doctor);
        when(reservationRepository.existsByDoctorIdAndAppointmentDateAndStartTimeAndStatusIn(
                eq(doctorId), eq(futureDate), eq(LocalTime.of(10, 0)), anyCollection()))
                .thenReturn(true);

        CreateReservationRequest request = new CreateReservationRequest(
                doctorId,
                null,
                null,
                ReservationType.IN_PERSON,
                futureDate,
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                "Slot clash"
        );

        assertThrows(SlotAlreadyBookedException.class,
                () -> reservationService.bookReservation(patientId, request));
    }

    @Test
    void bookReservation_whenDataIntegrityViolationOccurs_throwsSlotAlreadyBookedException() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        LocalDate futureDate = LocalDate.now().plusDays(2);

        DoctorProfileResponse doctor = new DoctorProfileResponse(
                doctorId, "Dr. Doctor", "doc@example.com", "+201000000000", "Bio", List.of("CARDIOLOGY"), BigDecimal.valueOf(350), List.of()
        );

        when(doctorProfileService.getDoctorProfileById(doctorId)).thenReturn(doctor);
        when(reservationRepository.existsByDoctorIdAndAppointmentDateAndStartTimeAndStatusIn(
                eq(doctorId), eq(futureDate), eq(LocalTime.of(10, 0)), anyCollection()))
                .thenReturn(false);
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate slot"));

        CreateReservationRequest request = new CreateReservationRequest(
                doctorId,
                null,
                null,
                ReservationType.IN_PERSON,
                futureDate,
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                "Concurrent race"
        );

        assertThrows(SlotAlreadyBookedException.class,
                () -> reservationService.bookReservation(patientId, request));
    }

    @Test
    void bookReservation_whenDependentNotBelongingToPatient_throwsEntityNotFoundException() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID foreignDependentId = UUID.randomUUID();
        LocalDate futureDate = LocalDate.now().plusDays(2);

        DoctorProfileResponse doctor = new DoctorProfileResponse(
                doctorId, "Dr. Doctor", "doc@example.com", "+201000000000", "Bio", List.of("CARDIOLOGY"), BigDecimal.valueOf(350), List.of()
        );

        when(doctorProfileService.getDoctorProfileById(doctorId)).thenReturn(doctor);
        when(patientProfileService.isDependentOwnedByPatient(patientId, foreignDependentId)).thenReturn(false);

        CreateReservationRequest request = new CreateReservationRequest(
                doctorId,
                null,
                foreignDependentId,
                ReservationType.IN_PERSON,
                futureDate,
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                "Dependent mismatch"
        );

        assertThrows(EntityNotFoundException.class, () -> reservationService.bookReservation(patientId, request));
    }

    @Test
    void cancelReservation_transitionsToCancelled() {
        UUID currentUserId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation();
        reservation.setId(reservationId);
        reservation.setPatientId(currentUserId);
        reservation.setStatus(ReservationStatus.CONFIRMED);

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(i -> i.getArgument(0));

        CancelReservationRequest request = new CancelReservationRequest("Personal emergency");

        ReservationResponse response = reservationService.cancelReservation(currentUserId, reservationId, request);

        assertEquals(ReservationStatus.CANCELLED, response.status());
        assertEquals("Personal emergency", response.cancellationReason());
    }

    @Test
    void updateReservationStatus_transitionsStatus() {
        UUID doctorId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation();
        reservation.setId(reservationId);
        reservation.setDoctorId(doctorId);
        reservation.setStatus(ReservationStatus.PENDING_CONFIRMATION);

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(i -> i.getArgument(0));

        UpdateReservationStatusRequest request = new UpdateReservationStatusRequest(ReservationStatus.CONFIRMED, null);

        ReservationResponse response = reservationService.updateReservationStatus(doctorId, reservationId, request);

        assertEquals(ReservationStatus.CONFIRMED, response.status());
    }
}
