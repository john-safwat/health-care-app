package com.elevate.health_care.features.telemedicine.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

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
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TelemedicineServiceImplTest {

    @Mock
    private TelemedicineSessionRepository sessionRepository;
    @Mock
    private TelemedicineMessageRepository messageRepository;
    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private AuthRepository authRepository;

    private TelemedicineMapper mapper;
    private TelemedicineServiceImpl telemedicineService;

    @BeforeEach
    void setUp() {
        mapper = Mappers.getMapper(TelemedicineMapper.class);
        telemedicineService = new TelemedicineServiceImpl(
                sessionRepository,
                messageRepository,
                reservationRepository,
                authRepository,
                mapper
        );
    }

    @Test
    void getOrInitSession_createsWhenNotExists() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation();
        reservation.setId(reservationId);
        reservation.setPatientId(patientId);
        reservation.setDoctorId(doctorId);
        reservation.setReservationType(ReservationType.TELEMEDICINE);

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));
        when(sessionRepository.findByReservationId(reservationId)).thenReturn(Optional.empty());
        when(sessionRepository.save(any(TelemedicineSession.class))).thenAnswer(i -> {
            TelemedicineSession s = i.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });

        TelemedicineSessionResponse response = telemedicineService.getOrInitSession(patientId, reservationId);

        assertNotNull(response.id());
        assertNotNull(response.roomId());
        assertEquals(SessionStatus.SCHEDULED, response.sessionStatus());
        assertEquals(patientId, response.patientId());
        assertEquals(doctorId, response.doctorId());
    }

    @Test
    void getOrInitSession_whenNotTelemedicine_throwsIllegalStateException() {
        UUID patientId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation();
        reservation.setId(reservationId);
        reservation.setPatientId(patientId);
        reservation.setDoctorId(UUID.randomUUID());
        reservation.setReservationType(ReservationType.IN_PERSON);

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

        assertThrows(IllegalStateException.class, () -> telemedicineService.getOrInitSession(patientId, reservationId));
    }

    @Test
    void getOrInitSession_whenUnauthorizedUser_throwsEntityNotFoundException() {
        UUID patientId = UUID.randomUUID();
        UUID foreignUserId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation();
        reservation.setId(reservationId);
        reservation.setPatientId(patientId);
        reservation.setDoctorId(UUID.randomUUID());
        reservation.setReservationType(ReservationType.TELEMEDICINE);

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

        assertThrows(EntityNotFoundException.class, () -> telemedicineService.getOrInitSession(foreignUserId, reservationId));
    }

    @Test
    void startSession_transitionsToActive() {
        UUID doctorId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        TelemedicineSession session = new TelemedicineSession();
        session.setId(sessionId);
        session.setDoctorId(doctorId);
        session.setPatientId(UUID.randomUUID());
        session.setSessionStatus(SessionStatus.SCHEDULED);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        when(sessionRepository.save(any(TelemedicineSession.class))).thenAnswer(i -> i.getArgument(0));

        TelemedicineSessionResponse response = telemedicineService.startSession(doctorId, sessionId);

        assertEquals(SessionStatus.ACTIVE, response.sessionStatus());
        assertNotNull(response.startedAt());
    }

    @Test
    void endSession_transitionsToEnded() {
        UUID doctorId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        TelemedicineSession session = new TelemedicineSession();
        session.setId(sessionId);
        session.setDoctorId(doctorId);
        session.setPatientId(UUID.randomUUID());
        session.setSessionStatus(SessionStatus.ACTIVE);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        when(sessionRepository.save(any(TelemedicineSession.class))).thenAnswer(i -> i.getArgument(0));

        TelemedicineSessionResponse response = telemedicineService.endSession(doctorId, sessionId);

        assertEquals(SessionStatus.ENDED, response.sessionStatus());
        assertNotNull(response.endedAt());
    }

    @Test
    void sendMessage_savesAndReturnsMessage() {
        UUID senderId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        TelemedicineSession session = new TelemedicineSession();
        session.setId(sessionId);
        session.setDoctorId(UUID.randomUUID());
        session.setPatientId(senderId);

        AppUser user = new AppUser();
        user.setId(senderId);
        user.setName("Patient John");

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        when(authRepository.findById(senderId)).thenReturn(Optional.of(user));
        when(messageRepository.save(any(TelemedicineMessage.class))).thenAnswer(i -> {
            TelemedicineMessage m = i.getArgument(0);
            m.setId(UUID.randomUUID());
            return m;
        });

        SendMessageRequest request = new SendMessageRequest("Hello doctor", null);
        TelemedicineMessageResponse response = telemedicineService.sendMessage(senderId, sessionId, request);

        assertNotNull(response.id());
        assertEquals("Hello doctor", response.content());
        assertEquals("Patient John", response.senderName());
    }

    @Test
    void listMessages_returnsOrderedHistory() {
        UUID callerId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        TelemedicineSession session = new TelemedicineSession();
        session.setId(sessionId);
        session.setDoctorId(callerId);
        session.setPatientId(UUID.randomUUID());

        TelemedicineMessage msg = new TelemedicineMessage();
        msg.setId(UUID.randomUUID());
        msg.setSessionId(sessionId);
        msg.setSenderId(callerId);
        msg.setContent("Test msg");

        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(0, 10);
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        when(messageRepository.findBySessionIdOrderBySentAtAsc(sessionId, pageable))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(msg)));

        org.springframework.data.domain.Page<TelemedicineMessageResponse> list =
                telemedicineService.listMessages(callerId, sessionId, pageable);

        assertEquals(1, list.getContent().size());
        assertEquals("Test msg", list.getContent().get(0).content());
    }
}
