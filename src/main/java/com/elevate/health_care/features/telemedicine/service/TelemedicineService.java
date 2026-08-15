package com.elevate.health_care.features.telemedicine.service;

import com.elevate.health_care.features.telemedicine.dto.SendMessageRequest;
import com.elevate.health_care.features.telemedicine.dto.TelemedicineMessageResponse;
import com.elevate.health_care.features.telemedicine.dto.TelemedicineSessionResponse;
import java.util.List;
import java.util.UUID;

public interface TelemedicineService {

    TelemedicineSessionResponse getOrInitSession(UUID currentUserId, UUID reservationId);

    TelemedicineSessionResponse startSession(UUID currentUserId, UUID sessionId);

    TelemedicineSessionResponse endSession(UUID currentUserId, UUID sessionId);

    TelemedicineMessageResponse sendMessage(UUID currentUserId, UUID sessionId, SendMessageRequest request);

    List<TelemedicineMessageResponse> listMessages(UUID currentUserId, UUID sessionId);
}
