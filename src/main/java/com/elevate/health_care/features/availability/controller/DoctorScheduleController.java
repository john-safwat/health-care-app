package com.elevate.health_care.features.availability.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.availability.dto.CreateScheduleOverrideRequest;
import com.elevate.health_care.features.availability.dto.CreateScheduleRequest;
import com.elevate.health_care.features.availability.dto.ScheduleOverrideResponse;
import com.elevate.health_care.features.availability.dto.ScheduleResponse;
import com.elevate.health_care.features.availability.service.DoctorScheduleService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Doctor self-service schedule and availability override endpoints.
 * Gated to {@code DOCTOR} role. Mapped at {@code /v1/doctors/me/schedules}.
 */
@RestController
@RequestMapping("/v1/doctors/me/schedules")
@RequiredArgsConstructor
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorScheduleController {

    private final DoctorScheduleService doctorScheduleService;

    @GetMapping
    public ResponseEntity<BaseResponseBody<List<ScheduleResponse>>> listMySchedules(
            @AuthenticationPrincipal AppUser user) {
        List<ScheduleResponse> response = doctorScheduleService.listDoctorSchedules(user.getId());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PostMapping
    public ResponseEntity<BaseResponseBody<ScheduleResponse>> createSchedule(
            @AuthenticationPrincipal AppUser user,
            @Valid @RequestBody CreateScheduleRequest request) {
        ScheduleResponse response = doctorScheduleService.createSchedule(user.getId(), request);
        return ResponseEntity
                .created(URI.create("/api/v1/doctors/me/schedules/" + response.id()))
                .body(BaseResponseBody.success(response, "Schedule created", HttpStatus.CREATED));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<BaseResponseBody<Void>> deleteSchedule(
            @AuthenticationPrincipal AppUser user,
            @PathVariable UUID id) {
        doctorScheduleService.deleteSchedule(user.getId(), id);
        return BaseResponseBody.toResponseEntity(
                BaseResponseBody.success(null, "Schedule deleted successfully", HttpStatus.OK));
    }

    @GetMapping("/overrides")
    public ResponseEntity<BaseResponseBody<List<ScheduleOverrideResponse>>> listMyOverrides(
            @AuthenticationPrincipal AppUser user) {
        List<ScheduleOverrideResponse> response = doctorScheduleService.listDoctorOverrides(user.getId());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PostMapping("/overrides")
    public ResponseEntity<BaseResponseBody<ScheduleOverrideResponse>> createOverride(
            @AuthenticationPrincipal AppUser user,
            @Valid @RequestBody CreateScheduleOverrideRequest request) {
        ScheduleOverrideResponse response = doctorScheduleService.createOverride(user.getId(), request);
        return ResponseEntity
                .created(URI.create("/api/v1/doctors/me/schedules/overrides/" + response.id()))
                .body(BaseResponseBody.success(response, "Schedule override created", HttpStatus.CREATED));
    }

    @DeleteMapping("/overrides/{id}")
    public ResponseEntity<BaseResponseBody<Void>> deleteOverride(
            @AuthenticationPrincipal AppUser user,
            @PathVariable UUID id) {
        doctorScheduleService.deleteOverride(user.getId(), id);
        return BaseResponseBody.toResponseEntity(
                BaseResponseBody.success(null, "Schedule override deleted successfully", HttpStatus.OK));
    }
}
