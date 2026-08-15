package com.elevate.health_care.features.telemedicine.service;

import com.elevate.health_care.features.telemedicine.dto.SendMessageRequest;
import com.elevate.health_care.features.telemedicine.dto.TelemedicineMessageResponse;
import com.elevate.health_care.features.telemedicine.dto.TelemedicineSessionResponse;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TelemedicineService {

    TelemedicineSessionResponse getOrInitSession(UUID currentUserId, UUID reservationId);

    TelemedicineSessionResponse startSession(UUID currentUserId, UUID sessionId);

    TelemedicineSessionResponse endSession(UUID currentUserId, UUID sessionId);

    TelemedicineMessageResponse sendMessage(UUID currentUserId, UUID sessionId, SendMessageRequest request);

    Page<TelemedicineMessageResponse> listMessages(UUID currentUserId, UUID sessionId, Pageable pageable);
}
