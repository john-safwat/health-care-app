package com.elevate.health_care.features.availability.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.availability.dto.CreateScheduleRequest;
import com.elevate.health_care.features.availability.dto.ScheduleResponse;
import com.elevate.health_care.features.availability.entity.DoctorSchedule;
import com.elevate.health_care.features.availability.mapper.ScheduleMapper;
import com.elevate.health_care.features.availability.repository.DoctorScheduleOverrideRepository;
import com.elevate.health_care.features.availability.repository.DoctorScheduleRepository;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DoctorScheduleServiceImplTest {

    @Mock
    private DoctorScheduleRepository doctorScheduleRepository;

    @Mock
    private DoctorScheduleOverrideRepository doctorScheduleOverrideRepository;

    private ScheduleMapper scheduleMapper;
    private DoctorScheduleServiceImpl doctorScheduleService;

    @BeforeEach
    void setUp() {
        scheduleMapper = Mappers.getMapper(ScheduleMapper.class);
        doctorScheduleService = new DoctorScheduleServiceImpl(
                doctorScheduleRepository,
                doctorScheduleOverrideRepository,
                scheduleMapper
        );
    }

    @Test
    void createSchedule_valid_createsSuccessfully() {
        UUID doctorId = UUID.randomUUID();
        CreateScheduleRequest request = new CreateScheduleRequest(
                null,
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.of(17, 0),
                30
        );

        when(doctorScheduleRepository.save(any(DoctorSchedule.class))).thenAnswer(i -> {
            DoctorSchedule s = i.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });

        ScheduleResponse response = doctorScheduleService.createSchedule(doctorId, request);

        assertNotNull(response.id());
        assertEquals(doctorId, response.doctorId());
        assertEquals(DayOfWeek.MONDAY, response.dayOfWeek());
        assertEquals(30, response.slotDurationMinutes());
    }

    @Test
    void createSchedule_invalidTimes_throwsException() {
        UUID doctorId = UUID.randomUUID();
        CreateScheduleRequest request = new CreateScheduleRequest(
                null,
                DayOfWeek.MONDAY,
                LocalTime.of(17, 0),
                LocalTime.of(9, 0),
                30
        );

        assertThrows(IllegalArgumentException.class, () -> doctorScheduleService.createSchedule(doctorId, request));
    }

    @Test
    void deleteSchedule_whenNotOwner_throwsEntityNotFoundException() {
        UUID doctorId = UUID.randomUUID();
        UUID otherDoctorId = UUID.randomUUID();
        UUID scheduleId = UUID.randomUUID();

        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setId(scheduleId);
        schedule.setDoctorId(otherDoctorId);

        when(doctorScheduleRepository.findById(scheduleId)).thenReturn(Optional.of(schedule));

        assertThrows(EntityNotFoundException.class, () -> doctorScheduleService.deleteSchedule(doctorId, scheduleId));
    }
}
