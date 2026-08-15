package com.elevate.health_care.features.telemedicine.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.repository.AuthRepository;
import com.elevate.health_care.features.reservation.entity.Reservation;
import com.elevate.health_care.features.reservation.entity.ReservationType;
import com.elevate.health_care.features.reservation.repository.ReservationRepository;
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
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TelemedicineServiceImpl implements TelemedicineService {

    private final TelemedicineSessionRepository sessionRepository;
    private final TelemedicineMessageRepository messageRepository;
    private final ReservationRepository reservationRepository;
    private final AuthRepository authRepository;
    private final TelemedicineMapper mapper;

    @Override
    @Transactional
    public TelemedicineSessionResponse getOrInitSession(UUID currentUserId, UUID reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(EntityNotFoundException::new);

        if (reservation.getReservationType() != ReservationType.TELEMEDICINE) {
            throw new IllegalStateException("Reservation is not a telemedicine appointment.");
        }

        boolean isPatient = reservation.getPatientId().equals(currentUserId);
        boolean isDoctor = reservation.getDoctorId().equals(currentUserId);
        if (!isPatient && !isDoctor) {
            throw new EntityNotFoundException();
        }

        TelemedicineSession session = sessionRepository.findByReservationId(reservationId)
                .orElseGet(() -> {
                    TelemedicineSession newSession = new TelemedicineSession();
                    newSession.setReservationId(reservationId);
                    newSession.setDoctorId(reservation.getDoctorId());
                    newSession.setPatientId(reservation.getPatientId());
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
    public org.springframework.data.domain.Page<TelemedicineMessageResponse> listMessages(
            UUID currentUserId, UUID sessionId, org.springframework.data.domain.Pageable pageable) {
        getAuthorizedSession(currentUserId, sessionId);
        org.springframework.data.domain.Page<TelemedicineMessage> messages =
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
        AppUser doctorUser = authRepository.findById(session.getDoctorId()).orElse(null);
        String doctorName = (doctorUser != null) ? doctorUser.getName() : null;

        AppUser patientUser = authRepository.findById(session.getPatientId()).orElse(null);
        String patientName = (patientUser != null) ? patientUser.getName() : null;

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
        AppUser sender = authRepository.findById(message.getSenderId()).orElse(null);
        String senderName = (sender != null) ? sender.getName() : "User";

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
