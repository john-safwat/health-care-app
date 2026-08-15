package com.elevate.health_care.features.availability.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.availability.dto.AvailableSlotDto;
import com.elevate.health_care.features.availability.service.AvailabilityService;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public availability query endpoint for calculating doctor bookable time slots.
 * Mapped at {@code /v1/availability}.
 */
@RestController
@RequestMapping("/v1/availability")
@RequiredArgsConstructor
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    @GetMapping("/doctors/{doctorId}")
    public ResponseEntity<BaseResponseBody<List<AvailableSlotDto>>> getAvailableSlots(
            @PathVariable UUID doctorId,
            @RequestParam(required = false) UUID clinicId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        List<AvailableSlotDto> slots = availabilityService.getAvailableSlots(doctorId, clinicId, date);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(slots, "OK", HttpStatus.OK));
    }
}
