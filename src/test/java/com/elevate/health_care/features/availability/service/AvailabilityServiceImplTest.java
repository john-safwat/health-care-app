package com.elevate.health_care.features.availability.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.elevate.health_care.features.availability.dto.AvailableSlotDto;
import com.elevate.health_care.features.availability.entity.DoctorSchedule;
import com.elevate.health_care.features.availability.entity.DoctorScheduleOverride;
import com.elevate.health_care.features.availability.repository.DoctorScheduleOverrideRepository;
import com.elevate.health_care.features.availability.repository.DoctorScheduleRepository;
import com.elevate.health_care.features.reservation.service.ReservationService;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceImplTest {

    @Mock
    private DoctorScheduleRepository doctorScheduleRepository;

    @Mock
    private DoctorScheduleOverrideRepository doctorScheduleOverrideRepository;

    @Mock
    private ReservationService reservationService;

    private AvailabilityServiceImpl availabilityService;

    @BeforeEach
    void setUp() {
        availabilityService = new AvailabilityServiceImpl(
                doctorScheduleRepository,
                doctorScheduleOverrideRepository,
                reservationService
        );
    }

    @Test
    void getAvailableSlots_regularSchedule_slicesIntoSlots() {
        UUID doctorId = UUID.randomUUID();
        UUID clinicId = UUID.randomUUID();
        LocalDate monday = LocalDate.of(2026, 8, 17); // 2026-08-17 is Monday

        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setId(UUID.randomUUID());
        schedule.setDoctorId(doctorId);
        schedule.setClinicId(clinicId);
        schedule.setDayOfWeek(DayOfWeek.MONDAY);
        schedule.setStartTime(LocalTime.of(9, 0));
        schedule.setEndTime(LocalTime.of(11, 0));
        schedule.setSlotDurationMinutes(30);
        schedule.setActive(true);

        when(doctorScheduleOverrideRepository.findByDoctorIdAndClinicIdAndOverrideDate(doctorId, clinicId, monday))
                .thenReturn(Collections.emptyList());
        when(doctorScheduleRepository.findByDoctorIdAndClinicIdAndDayOfWeekAndIsActiveTrue(doctorId, clinicId, DayOfWeek.MONDAY))
                .thenReturn(List.of(schedule));
        when(reservationService.findActiveSlotStartTimes(doctorId, monday))
                .thenReturn(List.of());

        List<AvailableSlotDto> slots = availabilityService.getAvailableSlots(doctorId, clinicId, monday);

        // 9:00-9:30, 9:30-10:00, 10:00-10:30, 10:30-11:00 -> 4 slots
        assertEquals(4, slots.size());
        assertEquals(LocalTime.of(9, 0), slots.get(0).startTime());
        assertEquals(LocalTime.of(9, 30), slots.get(0).endTime());
        assertEquals(LocalTime.of(10, 30), slots.get(3).startTime());
        assertEquals(LocalTime.of(11, 0), slots.get(3).endTime());
    }

    @Test
    void getAvailableSlots_whenDoctorHasDayOffOverride_returnsEmptyList() {
        UUID doctorId = UUID.randomUUID();
        LocalDate monday = LocalDate.of(2026, 8, 17);

        DoctorScheduleOverride override = new DoctorScheduleOverride();
        override.setDoctorId(doctorId);
        override.setOverrideDate(monday);
        override.setUnavailable(true);

        when(doctorScheduleOverrideRepository.findByDoctorIdAndOverrideDate(doctorId, monday))
                .thenReturn(List.of(override));

        List<AvailableSlotDto> slots = availabilityService.getAvailableSlots(doctorId, null, monday);

        assertTrue(slots.isEmpty());
    }

    @Test
    void getAvailableSlots_whenDoctorHasCustomHoursOverride_usesCustomHours() {
        UUID doctorId = UUID.randomUUID();
        LocalDate monday = LocalDate.of(2026, 8, 17);

        DoctorScheduleOverride override = new DoctorScheduleOverride();
        override.setDoctorId(doctorId);
        override.setOverrideDate(monday);
        override.setUnavailable(false);
        override.setCustomStartTime(LocalTime.of(14, 0));
        override.setCustomEndTime(LocalTime.of(15, 0));

        when(doctorScheduleOverrideRepository.findByDoctorIdAndOverrideDate(doctorId, monday))
                .thenReturn(List.of(override));
        when(reservationService.findActiveSlotStartTimes(doctorId, monday))
                .thenReturn(List.of());

        List<AvailableSlotDto> slots = availabilityService.getAvailableSlots(doctorId, null, monday);

        // 14:00-14:30, 14:30-15:00 -> 2 slots
        assertEquals(2, slots.size());
        assertEquals(LocalTime.of(14, 0), slots.get(0).startTime());
        assertEquals(LocalTime.of(14, 30), slots.get(0).endTime());
    }
}
