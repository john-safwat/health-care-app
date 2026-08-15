package com.elevate.health_care.features.telemedicine.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.reservation.dto.ReservationResponse;
import com.elevate.health_care.features.reservation.entity.ReservationType;
import com.elevate.health_care.features.reservation.service.ReservationService;
import com.elevate.health_care.features.telemedicine.dto.SendMessageRequest;
import com.elevate.health_care.features.telemedicine.dto.TelemedicineMessageResponse;
import com.elevate.health_care.features.telemedicine.dto.TelemedicineSessionResponse;
import com.elevate.health_care.features.telemedicine.entity.SessionStatus;
import com.elevate.health_care.features.telemedicine.entity.TelemedicineMessage;
import com.elevate.health_care.features.telemedicine.entity.TelemedicineSession;
import com.elevate.health_care.features.telemedicine.mapper.TelemedicineMapper;
import com.elevate.health_care.features.telemedicine.repository.TelemedicineMessageRepository;
import com.elevate.health_care.features.telemedicine.repository.TelemedicineSessionRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TelemedicineServiceImpl implements TelemedicineService {

    private final TelemedicineSessionRepository sessionRepository;
    private final TelemedicineMessageRepository messageRepository;
    private final ReservationService reservationService;
    private final UserDirectoryService userDirectoryService;
    private final TelemedicineMapper mapper;

    @Override
    @Transactional
    public TelemedicineSessionResponse getOrInitSession(UUID currentUserId, UUID reservationId) {
        ReservationResponse reservation = reservationService.getReservationDirect(reservationId);

        if (reservation.reservationType() != ReservationType.TELEMEDICINE) {
            throw new IllegalStateException("Reservation is not a telemedicine appointment.");
        }

        boolean isPatient = reservation.patientId().equals(currentUserId);
        boolean isDoctor = reservation.doctorId().equals(currentUserId);
        if (!isPatient && !isDoctor) {
            throw new EntityNotFoundException();
        }

        TelemedicineSession session = sessionRepository.findByReservationId(reservationId)
                .orElseGet(() -> {
                    TelemedicineSession newSession = new TelemedicineSession();
                    newSession.setReservationId(reservationId);
                    newSession.setDoctorId(reservation.doctorId());
                    newSession.setPatientId(reservation.patientId());
                    newSession.setRoomId("room_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16));
                    newSession.setSessionStatus(SessionStatus.SCHEDULED);
                    return sessionRepository.save(newSession);
                });

        return buildSessionResponse(session);
    }

    @Override
    @Transactional
    public TelemedicineSessionResponse startSession(UUID currentUserId, UUID sessionId) {
        TelemedicineSession session = getAuthorizedSession(currentUserId, sessionId);

        if (session.getSessionStatus() == SessionStatus.ENDED) {
            throw new IllegalStateException("Cannot start an already ended telemedicine session.");
        }

        session.setSessionStatus(SessionStatus.ACTIVE);
        if (session.getStartedAt() == null) {
            session.setStartedAt(Instant.now());
        }

        TelemedicineSession saved = sessionRepository.save(session);
        return buildSessionResponse(saved);
    }

    @Override
    @Transactional
    public TelemedicineSessionResponse endSession(UUID currentUserId, UUID sessionId) {
        TelemedicineSession session = getAuthorizedSession(currentUserId, sessionId);

        session.setSessionStatus(SessionStatus.ENDED);
        session.setEndedAt(Instant.now());

        TelemedicineSession saved = sessionRepository.save(session);
        return buildSessionResponse(saved);
    }

    @Override
    @Transactional
    public TelemedicineMessageResponse sendMessage(UUID currentUserId, UUID sessionId, SendMessageRequest request) {
        TelemedicineSession session = getAuthorizedSession(currentUserId, sessionId);

        TelemedicineMessage message = new TelemedicineMessage();
        message.setSessionId(session.getId());
        message.setSenderId(currentUserId);
        message.setContent(request.content());
        message.setAttachmentUrl(request.attachmentUrl());
        message.setSentAt(Instant.now());
        message.setRead(false);

        TelemedicineMessage saved = messageRepository.save(message);
        return buildMessageResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TelemedicineMessageResponse> listMessages(
            UUID currentUserId, UUID sessionId, Pageable pageable) {
        getAuthorizedSession(currentUserId, sessionId);
        Page<TelemedicineMessage> messages =
                messageRepository.findBySessionIdOrderBySentAtAsc(sessionId, pageable);
        return messages.map(this::buildMessageResponse);
    }

    private TelemedicineSession getAuthorizedSession(UUID currentUserId, UUID sessionId) {
        TelemedicineSession session = sessionRepository.findById(sessionId)
                .orElseThrow(EntityNotFoundException::new);

        boolean isPatient = session.getPatientId().equals(currentUserId);
        boolean isDoctor = session.getDoctorId().equals(currentUserId);
        if (!isPatient && !isDoctor) {
            throw new EntityNotFoundException();
        }
        return session;
    }

    private TelemedicineSessionResponse buildSessionResponse(TelemedicineSession session) {
        UserSummaryResponse doctorUser = userDirectoryService.getUserSummary(session.getDoctorId()).orElse(null);
        String doctorName = (doctorUser != null) ? doctorUser.name() : null;

        UserSummaryResponse patientUser = userDirectoryService.getUserSummary(session.getPatientId()).orElse(null);
        String patientName = (patientUser != null) ? patientUser.name() : null;

        return new TelemedicineSessionResponse(
                session.getId(),
                session.getReservationId(),
                session.getDoctorId(),
                doctorName,
                session.getPatientId(),
                patientName,
                session.getRoomId(),
                session.getSessionStatus(),
                session.getStartedAt(),
                session.getEndedAt(),
                session.getCreatedAt()
        );
    }

    private TelemedicineMessageResponse buildMessageResponse(TelemedicineMessage message) {
        UserSummaryResponse sender = userDirectoryService.getUserSummary(message.getSenderId()).orElse(null);
        String senderName = (sender != null) ? sender.name() : "User";

        return new TelemedicineMessageResponse(
                message.getId(),
                message.getSessionId(),
                message.getSenderId(),
                senderName,
                message.getContent(),
                message.getAttachmentUrl(),
                message.getSentAt(),
                message.isRead()
        );
    }
}
