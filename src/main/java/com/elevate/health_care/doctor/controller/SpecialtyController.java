package com.elevate.health_care.doctor.controller;

import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.doctor.dto.response.SpecialtyResponse;
import com.elevate.health_care.doctor.mapper.SpecialtyMapper;
import com.elevate.health_care.doctor.repository.SpecialtyRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Specialty", description = "Reference data for doctor search filters")
@RestController
@RequestMapping("/v1/specialties")
@RequiredArgsConstructor
public class SpecialtyController {

    private final SpecialtyRepository specialtyRepository;
    private final SpecialtyMapper specialtyMapper;
    private final MessageSource messageSource;

    @Operation(summary = "List all medical specialties",
            description = "Reference data used to build the doctor-search specialty filter. "
                    + "Read-only, available to any authenticated user.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Specialty list"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token")
    })
    @GetMapping
    public ResponseEntity<BaseResponseBody<List<SpecialtyResponse>>> list(Locale locale) {
        List<SpecialtyResponse> response = specialtyRepository.findAll().stream()
                .map(specialtyMapper::toResponse)
                .sorted(Comparator.comparing(SpecialtyResponse::name))
                .toList();
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(
                response,
                messageSource.getMessage(MessageKeys.SPECIALTIES_FETCHED, null, locale),
                HttpStatus.OK));
    }
}
