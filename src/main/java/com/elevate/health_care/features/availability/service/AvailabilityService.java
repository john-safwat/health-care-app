package com.elevate.health_care.features.availability.service;

import com.elevate.health_care.features.availability.dto.AvailableSlotDto;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AvailabilityService {

    List<AvailableSlotDto> getAvailableSlots(UUID doctorId, UUID clinicId, LocalDate date);
}
