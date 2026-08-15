package com.elevate.health_care.features.reservation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.admin.repository.ClinicAdminProfileRepository;
import com.elevate.health_care.features.auth.repository.AuthRepository;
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
import com.elevate.health_care.features.reservation.entity.ReservationType;
import com.elevate.health_care.features.reservation.mapper.ReservationMapper;
import com.elevate.health_care.features.reservation.repository.ReservationRepository;
import java.math.BigDecimal;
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

@ExtendWith(MockitoExtension.class)
class ReservationServiceImplTest {

    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private DoctorProfileRepository doctorProfileRepository;
    @Mock
    private PatientProfileRepository patientProfileRepository;
    @Mock
    private ClinicRepository clinicRepository;
    @Mock
    private ClinicAdminProfileRepository clinicAdminProfileRepository;
    @Mock
    private AuthRepository authRepository;
    @Mock
    private org.springframework.context.ApplicationEventPublisher eventPublisher;

    private ReservationMapper reservationMapper;
    private ReservationServiceImpl reservationService;

    @BeforeEach
    void setUp() {
        reservationMapper = Mappers.getMapper(ReservationMapper.class);
        reservationService = new ReservationServiceImpl(
                reservationRepository,
                reservationMapper,
                doctorProfileRepository,
                patientProfileRepository,
                clinicRepository,
                clinicAdminProfileRepository,
                authRepository,
                eventPublisher
        );
    }

    @Test
    void bookReservation_valid_createsSuccessfully() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        LocalDate futureDate = LocalDate.now().plusDays(2);

        DoctorProfile doctor = new DoctorProfile();
        doctor.setId(doctorId);
        doctor.setPricePerVisit(BigDecimal.valueOf(350));

        when(doctorProfileRepository.findById(doctorId)).thenReturn(Optional.of(doctor));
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

        DoctorProfile doctor = new DoctorProfile();
        doctor.setId(doctorId);
        doctor.setPricePerVisit(BigDecimal.valueOf(350));

        when(doctorProfileRepository.findById(doctorId)).thenReturn(Optional.of(doctor));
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

        assertThrows(com.elevate.health_care.common.exception.SlotAlreadyBookedException.class,
                () -> reservationService.bookReservation(patientId, request));
    }

    @Test
    void bookReservation_whenDataIntegrityViolationOccurs_throwsSlotAlreadyBookedException() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        LocalDate futureDate = LocalDate.now().plusDays(2);

        DoctorProfile doctor = new DoctorProfile();
        doctor.setId(doctorId);
        doctor.setPricePerVisit(BigDecimal.valueOf(350));

        when(doctorProfileRepository.findById(doctorId)).thenReturn(Optional.of(doctor));
        when(reservationRepository.existsByDoctorIdAndAppointmentDateAndStartTimeAndStatusIn(
                eq(doctorId), eq(futureDate), eq(LocalTime.of(10, 0)), anyCollection()))
                .thenReturn(false);
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("Duplicate slot"));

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

        assertThrows(com.elevate.health_care.common.exception.SlotAlreadyBookedException.class,
                () -> reservationService.bookReservation(patientId, request));
    }

    @Test
    void bookReservation_whenDependentNotBelongingToPatient_throwsEntityNotFoundException() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID foreignDependentId = UUID.randomUUID();
        LocalDate futureDate = LocalDate.now().plusDays(2);

        DoctorProfile doctor = new DoctorProfile();
        doctor.setId(doctorId);
        doctor.setPricePerVisit(BigDecimal.valueOf(350));

        PatientProfile patient = new PatientProfile();
        patient.setId(patientId);
        patient.setDependents(List.of());

        when(doctorProfileRepository.findById(doctorId)).thenReturn(Optional.of(doctor));
        when(patientProfileRepository.findById(patientId)).thenReturn(Optional.of(patient));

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
