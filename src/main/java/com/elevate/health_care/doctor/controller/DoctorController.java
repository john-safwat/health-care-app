package com.elevate.health_care.doctor.controller;

import com.elevate.health_care.common.enums.Gender;
import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.doctor.dto.request.AvailabilitySlotRequest;
import com.elevate.health_care.doctor.dto.request.DoctorSearchCriteria;
import com.elevate.health_care.doctor.dto.request.UpdateDoctorRequest;
import com.elevate.health_care.doctor.dto.response.AvailabilitySlotResponse;
import com.elevate.health_care.doctor.dto.response.DoctorResponse;
import com.elevate.health_care.doctor.dto.response.DoctorSummaryResponse;
import com.elevate.health_care.doctor.service.DoctorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Doctor", description = "Doctor profiles, weekly availability and public search/browse")
@RestController
@RequestMapping("/v1/doctors")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorService doctorService;
    private final MessageSource messageSource;

    @Operation(summary = "Get the authenticated doctor's own profile")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Profile retrieved"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token"),
            @ApiResponse(responseCode = "403", description = "Not a DOCTOR account"),
            @ApiResponse(responseCode = "404", description = "No doctor profile yet")
    })
    @PreAuthorize("hasRole('DOCTOR')")
    @GetMapping("/me")
    public ResponseEntity<BaseResponseBody<DoctorResponse>> getMyProfile(Locale locale) {
        DoctorResponse response = doctorService.getMyProfile();
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(
                response,
                messageSource.getMessage(MessageKeys.DOCTOR_PROFILE_FETCHED, null, locale),
                HttpStatus.OK));
    }

    @Operation(summary = "Create/update the authenticated doctor's own profile",
            description = "Upsert + full-replace (PUT): omitted fields are cleared. Creates the profile on first call.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Profile created or updated"),
            @ApiResponse(responseCode = "400", description = "Validation failure"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token"),
            @ApiResponse(responseCode = "403", description = "Not a DOCTOR account")
    })
    @PreAuthorize("hasRole('DOCTOR')")
    @PutMapping("/me")
    public ResponseEntity<BaseResponseBody<DoctorResponse>> updateMyProfile(
            @Valid @RequestBody UpdateDoctorRequest request, Locale locale) {
        DoctorResponse response = doctorService.updateMyProfile(request);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(
                response,
                messageSource.getMessage(MessageKeys.DOCTOR_PROFILE_UPDATED, null, locale),
                HttpStatus.OK));
    }

    @Operation(summary = "Get the authenticated doctor's own weekly availability")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Availability retrieved"),
            @ApiResponse(responseCode = "403", description = "Not a DOCTOR account"),
            @ApiResponse(responseCode = "404", description = "No doctor profile yet")
    })
    @PreAuthorize("hasRole('DOCTOR')")
    @GetMapping("/me/availability")
    public ResponseEntity<BaseResponseBody<List<AvailabilitySlotResponse>>> getMyAvailability(Locale locale) {
        List<AvailabilitySlotResponse> response = doctorService.getMyAvailability();
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(
                response,
                messageSource.getMessage(MessageKeys.DOCTOR_AVAILABILITY_FETCHED, null, locale),
                HttpStatus.OK));
    }

    @Operation(summary = "Replace the authenticated doctor's weekly availability",
            description = "Full-replace of the whole slot list (idempotent): send the complete schedule; omitted slots are removed.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Availability replaced"),
            @ApiResponse(responseCode = "400", description = "Validation failure (incl. startTime after endTime)"),
            @ApiResponse(responseCode = "403", description = "Not a DOCTOR account"),
            @ApiResponse(responseCode = "404", description = "No doctor profile yet")
    })
    @PreAuthorize("hasRole('DOCTOR')")
    @PutMapping("/me/availability")
    public ResponseEntity<BaseResponseBody<List<AvailabilitySlotResponse>>> replaceMyAvailability(
            @Valid @RequestBody List<@Valid AvailabilitySlotRequest> slots, Locale locale) {
        List<AvailabilitySlotResponse> response = doctorService.replaceMyAvailability(slots);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(
                response,
                messageSource.getMessage(MessageKeys.DOCTOR_AVAILABILITY_UPDATED, null, locale),
                HttpStatus.OK));
    }

    @Operation(summary = "Search/browse doctors",
            description = "Public-read to any authenticated user. V1 filters: specialtyId, gender, minPrice, maxPrice. "
                    + "On-leave doctors are excluded by default (excludeOnLeave=false includes them).")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Paginated doctor list"),
            @ApiResponse(responseCode = "400", description = "Invalid filter value"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token")
    })
    @GetMapping
    public ResponseEntity<BaseResponseBody<Page<DoctorSummaryResponse>>> search(
            @RequestParam(required = false) UUID specialtyId,
            @RequestParam(required = false) Gender gender,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "true") boolean excludeOnLeave,
            @PageableDefault(sort = "user.name", direction = Sort.Direction.ASC, size = 20) Pageable pageable,
            Locale locale) {
        DoctorSearchCriteria criteria = new DoctorSearchCriteria(
                specialtyId, gender, minPrice, maxPrice, excludeOnLeave);
        Page<DoctorSummaryResponse> response = doctorService.search(criteria, pageable);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(
                response,
                messageSource.getMessage(MessageKeys.DOCTOR_SEARCH_RESULTS, null, locale),
                HttpStatus.OK));
    }

    @Operation(summary = "Get a doctor's public profile by id",
            description = "Public-read to any authenticated user. On-leave doctors are still visible here (onLeave flag).")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Doctor profile retrieved"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token"),
            @ApiResponse(responseCode = "404", description = "Doctor not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<BaseResponseBody<DoctorResponse>> getById(@PathVariable UUID id, Locale locale) {
        DoctorResponse response = doctorService.getDoctorById(id);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(
                response,
                messageSource.getMessage(MessageKeys.DOCTOR_FOUND, null, locale),
                HttpStatus.OK));
    }
}
