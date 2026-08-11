package com.elevate.health_care.patient.controller;

import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.patient.dto.request.UpdatePatientRequest;
import com.elevate.health_care.patient.dto.response.PatientResponse;
import com.elevate.health_care.patient.service.PatientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Patient", description = "The authenticated patient's own profile (self-only)")
@RestController
@RequestMapping("/v1/patients")
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;
    private final MessageSource messageSource;

    @Operation(summary = "Get the authenticated patient's own profile")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Profile retrieved"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token")
    })
    @GetMapping("/me")
    public ResponseEntity<BaseResponseBody<PatientResponse>> getMyProfile(Locale locale) {
        PatientResponse response = patientService.getMyProfile();
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(
                response,
                messageSource.getMessage(MessageKeys.PATIENT_PROFILE_FETCHED, null, locale),
                HttpStatus.OK));
    }

    @Operation(summary = "Create/update the authenticated patient's own profile",
            description = "Full-replace (PUT): omitted fields are cleared. medicalHistory is encrypted at rest.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Profile updated"),
            @ApiResponse(responseCode = "400", description = "Validation failure"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token")
    })
    @PutMapping("/me")
    public ResponseEntity<BaseResponseBody<PatientResponse>> updateMyProfile(
            @Valid @RequestBody UpdatePatientRequest request, Locale locale) {
        PatientResponse response = patientService.updateMyProfile(request);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(
                response,
                messageSource.getMessage(MessageKeys.PATIENT_PROFILE_UPDATED, null, locale),
                HttpStatus.OK));
    }
}
