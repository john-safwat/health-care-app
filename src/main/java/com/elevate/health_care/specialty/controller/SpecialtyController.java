package com.elevate.health_care.specialty.controller;

import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.specialty.dto.request.SpecialtyRequest;
import com.elevate.health_care.specialty.dto.response.SpecialtyResponse;
import com.elevate.health_care.specialty.service.SpecialtyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Specialty", description = "Reference data for doctor search filters")
@RestController
@RequestMapping("/v1/specialties")
@RequiredArgsConstructor
public class SpecialtyController {

    private final SpecialtyService specialtyService;
    private final MessageSource messageSource;

    @Operation(summary = "List all medical specialties",
            description = "Reference data used to build the doctor-search specialty filter. "
                    + "Read-only, available to any authenticated user. Sorted by name.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Specialty list"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token")
    })
    @GetMapping
    public ResponseEntity<BaseResponseBody<List<SpecialtyResponse>>> list(Locale locale) {
        List<SpecialtyResponse> response = specialtyService.list();
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(
                response,
                messageSource.getMessage(MessageKeys.SPECIALTIES_FETCHED, null, locale),
                HttpStatus.OK));
    }

    @Operation(summary = "Create a specialty",
            description = "ADMIN-only. The name is trimmed and must be unique (case-sensitive match).")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Specialty created"),
            @ApiResponse(responseCode = "400", description = "Validation failure"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token"),
            @ApiResponse(responseCode = "403", description = "Not an ADMIN account"),
            @ApiResponse(responseCode = "409", description = "A specialty with this name already exists")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<BaseResponseBody<SpecialtyResponse>> create(
            @Valid @RequestBody SpecialtyRequest request, Locale locale) {
        SpecialtyResponse response = specialtyService.create(request);
        return ResponseEntity.created(URI.create("/v1/specialties/" + response.id()))
                .body(BaseResponseBody.success(
                        response,
                        messageSource.getMessage(MessageKeys.SPECIALTY_CREATED, null, locale),
                        HttpStatus.CREATED));
    }

    @Operation(summary = "Rename a specialty",
            description = "ADMIN-only. Full-replace (PUT) of the name; other fields do not exist yet.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Specialty updated"),
            @ApiResponse(responseCode = "400", description = "Validation failure"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token"),
            @ApiResponse(responseCode = "403", description = "Not an ADMIN account"),
            @ApiResponse(responseCode = "404", description = "Specialty not found"),
            @ApiResponse(responseCode = "409", description = "Another specialty already has this name")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<BaseResponseBody<SpecialtyResponse>> update(
            @PathVariable UUID id, @Valid @RequestBody SpecialtyRequest request, Locale locale) {
        SpecialtyResponse response = specialtyService.update(id, request);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(
                response,
                messageSource.getMessage(MessageKeys.SPECIALTY_UPDATED, null, locale),
                HttpStatus.OK));
    }

    @Operation(summary = "Delete a specialty",
            description = "ADMIN-only. Fails with 409 while the specialty is still referenced by a doctor.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Specialty deleted (no body)"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token"),
            @ApiResponse(responseCode = "403", description = "Not an ADMIN account"),
            @ApiResponse(responseCode = "404", description = "Specialty not found"),
            @ApiResponse(responseCode = "409", description = "Specialty is in use by one or more doctors")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        specialtyService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
