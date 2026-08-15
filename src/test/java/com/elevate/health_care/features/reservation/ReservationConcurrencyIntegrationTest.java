package com.elevate.health_care.features.reservation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.elevate.health_care.common.exception.SlotAlreadyBookedException;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.enitity.UserRoles;
import com.elevate.health_care.features.auth.repository.AuthRepository;
import com.elevate.health_care.features.doctor.entity.DoctorProfile;
import com.elevate.health_care.features.doctor.repository.DoctorProfileRepository;
import com.elevate.health_care.features.patient.entity.PatientProfile;
import com.elevate.health_care.features.patient.repository.PatientProfileRepository;
import com.elevate.health_care.features.reservation.dto.CreateReservationRequest;
import com.elevate.health_care.features.reservation.dto.ReservationResponse;
import com.elevate.health_care.features.reservation.entity.ReservationType;
import com.elevate.health_care.features.reservation.repository.ReservationRepository;
import com.elevate.health_care.features.reservation.service.ReservationService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class ReservationConcurrencyIntegrationTest {

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private DoctorProfileRepository doctorProfileRepository;

    @Autowired
    private PatientProfileRepository patientProfileRepository;

    @Autowired
    private AuthRepository authRepository;

    private UUID doctorId;
    private UUID patient1Id;
    private UUID patient2Id;

    @BeforeEach
    void setUp() {
        reservationRepository.deleteAll();

        // Create Doctor
        AppUser doctorUser = new AppUser();
        doctorUser.setName("Dr. Concurrency");
        doctorUser.setEmail("dr.concurrency." + UUID.randomUUID() + "@elevate.com");
        doctorUser.setPhone("+2010" + (System.currentTimeMillis() % 100000000));
        doctorUser.setPassword("Password123!");
        doctorUser.setRoles(Set.of(UserRoles.DOCTOR));
        AppUser savedDoctorUser = authRepository.save(doctorUser);
        doctorId = savedDoctorUser.getId();

        DoctorProfile doctorProfile = new DoctorProfile();
        doctorProfile.setUser(savedDoctorUser);
        doctorProfile.setPricePerVisit(BigDecimal.valueOf(400));
        doctorProfileRepository.save(doctorProfile);

        // Create Patient 1
        AppUser patient1User = new AppUser();
        patient1User.setName("Patient One");
        patient1User.setEmail("patient1." + UUID.randomUUID() + "@elevate.com");
        patient1User.setPhone("+2011" + (System.currentTimeMillis() % 100000000));
        patient1User.setPassword("Password123!");
        patient1User.setRoles(Set.of(UserRoles.PATIENT));
        AppUser savedPatient1 = authRepository.save(patient1User);
        patient1Id = savedPatient1.getId();

        PatientProfile patient1Profile = new PatientProfile();
        patient1Profile.setUser(savedPatient1);
        patientProfileRepository.save(patient1Profile);

        // Create Patient 2
        AppUser patient2User = new AppUser();
        patient2User.setName("Patient Two");
        patient2User.setEmail("patient2." + UUID.randomUUID() + "@elevate.com");
        patient2User.setPhone("+2012" + (System.currentTimeMillis() % 100000000));
        patient2User.setPassword("Password123!");
        patient2User.setRoles(Set.of(UserRoles.PATIENT));
        AppUser savedPatient2 = authRepository.save(patient2User);
        patient2Id = savedPatient2.getId();

        PatientProfile patient2Profile = new PatientProfile();
        patient2Profile.setUser(savedPatient2);
        patientProfileRepository.save(patient2Profile);
    }

    @AfterEach
    void tearDown() {
        reservationRepository.deleteAll();
        doctorProfileRepository.deleteAll();
        patientProfileRepository.deleteAll();
        authRepository.deleteAll();
    }

    @Test
    void bookReservation_concurrentSameSlot_exactlyOneSucceedsAndOneFails() throws Exception {
        LocalDate appointmentDate = LocalDate.now().plusDays(5);
        LocalTime startTime = LocalTime.of(14, 0);
        LocalTime endTime = LocalTime.of(14, 30);

        CreateReservationRequest request1 = new CreateReservationRequest(
                doctorId,
                null,
                null,
                ReservationType.IN_PERSON,
                appointmentDate,
                startTime,
                endTime,
                "Patient 1 booking"
        );

        CreateReservationRequest request2 = new CreateReservationRequest(
                doctorId,
                null,
                null,
                ReservationType.IN_PERSON,
                appointmentDate,
                startTime,
                endTime,
                "Patient 2 booking"
        );

        int threadCount = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(threadCount);

        List<ReservationResponse> successes = Collections.synchronizedList(new ArrayList<>());
        List<Throwable> failures = Collections.synchronizedList(new ArrayList<>());

        executor.submit(() -> {
            try {
                startLatch.await();
                ReservationResponse res = reservationService.bookReservation(patient1Id, request1);
                successes.add(res);
            } catch (Throwable t) {
                failures.add(t);
            } finally {
                finishLatch.countDown();
            }
        });

        executor.submit(() -> {
            try {
                startLatch.await();
                ReservationResponse res = reservationService.bookReservation(patient2Id, request2);
                successes.add(res);
            } catch (Throwable t) {
                failures.add(t);
            } finally {
                finishLatch.countDown();
            }
        });

        // Release both threads at once
        startLatch.countDown();
        boolean completed = finishLatch.await(5, TimeUnit.SECONDS);
        executor.shutdown();

        assertTrue(completed, "Concurrent booking threads should complete within timeout");
        assertEquals(1, successes.size(), "Exactly one concurrent booking must succeed");
        assertEquals(1, failures.size(), "Exactly one concurrent booking must fail");
        assertTrue(
                failures.get(0) instanceof SlotAlreadyBookedException
                        || (failures.get(0).getCause() != null && failures.get(0).getCause() instanceof SlotAlreadyBookedException),
                "Failure must be SlotAlreadyBookedException"
        );
        assertEquals(1, reservationRepository.count(), "Exactly one reservation row must exist in the database");
    }
}
