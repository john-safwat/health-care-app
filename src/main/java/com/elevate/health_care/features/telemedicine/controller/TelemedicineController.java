package com.elevate.health_care.features.telemedicine.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.telemedicine.dto.SendMessageRequest;
import com.elevate.health_care.features.telemedicine.dto.TelemedicineMessageResponse;
import com.elevate.health_care.features.telemedicine.dto.TelemedicineSessionResponse;
import com.elevate.health_care.features.telemedicine.service.TelemedicineService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Real-time telemedicine video consultation and in-session chat endpoints.
 * Gated to authenticated patients and doctors participating in the consultation.
 * Mapped at {@code /v1/telemedicine}.
 */
@RestController
@RequestMapping("/v1/telemedicine")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class TelemedicineController {

    private final TelemedicineService telemedicineService;

    @GetMapping("/sessions/reservation/{reservationId}")
    public ResponseEntity<BaseResponseBody<TelemedicineSessionResponse>> getOrInitSession(
            @AuthenticationPrincipal AppUser user,
            @PathVariable UUID reservationId) {
        TelemedicineSessionResponse response = telemedicineService.getOrInitSession(user.getId(), reservationId);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PostMapping("/sessions/{id}/start")
    public ResponseEntity<BaseResponseBody<TelemedicineSessionResponse>> startSession(
            @AuthenticationPrincipal AppUser user,
            @PathVariable UUID id) {
        TelemedicineSessionResponse response = telemedicineService.startSession(user.getId(), id);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "Telemedicine session started", HttpStatus.OK));
    }

    @PostMapping("/sessions/{id}/end")
    public ResponseEntity<BaseResponseBody<TelemedicineSessionResponse>> endSession(
            @AuthenticationPrincipal AppUser user,
            @PathVariable UUID id) {
        TelemedicineSessionResponse response = telemedicineService.endSession(user.getId(), id);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "Telemedicine session ended", HttpStatus.OK));
    }

    @GetMapping("/sessions/{id}/messages")
    public ResponseEntity<BaseResponseBody<org.springframework.data.domain.Page<TelemedicineMessageResponse>>> listMessages(
            @AuthenticationPrincipal AppUser user,
            @PathVariable UUID id,
            org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<TelemedicineMessageResponse> response = telemedicineService.listMessages(user.getId(), id, pageable);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PostMapping("/sessions/{id}/messages")
    public ResponseEntity<BaseResponseBody<TelemedicineMessageResponse>> sendMessage(
            @AuthenticationPrincipal AppUser user,
            @PathVariable UUID id,
            @Valid @RequestBody SendMessageRequest request) {
        TelemedicineMessageResponse response = telemedicineService.sendMessage(user.getId(), id, request);
        return ResponseEntity
                .created(URI.create("/api/v1/telemedicine/sessions/" + id + "/messages/" + response.id()))
                .body(BaseResponseBody.success(response, "Message sent", HttpStatus.CREATED));
    }
}
