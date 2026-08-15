package com.elevate.health_care.features.telemedicine.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.reservation.dto.ReservationResponse;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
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
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class TelemedicineServiceImplTest {

    @Mock
    private TelemedicineSessionRepository sessionRepository;
    @Mock
    private TelemedicineMessageRepository messageRepository;
    @Mock
    private ReservationService reservationService;
    @Mock
    private UserDirectoryService userDirectoryService;

    private TelemedicineMapper mapper;
    private TelemedicineServiceImpl telemedicineService;

    @BeforeEach
    void setUp() {
        mapper = Mappers.getMapper(TelemedicineMapper.class);
        telemedicineService = new TelemedicineServiceImpl(
                sessionRepository,
                messageRepository,
                reservationService,
                userDirectoryService,
                mapper
        );
    }

    @Test
    void getOrInitSession_createsWhenNotExists() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        ReservationResponse reservation = new ReservationResponse(
                reservationId, patientId, "Patient", "+201000000000",
                null, null, doctorId, "Doctor", null, null,
                ReservationType.TELEMEDICINE, ReservationStatus.CONFIRMED,
                LocalDate.now(), LocalTime.of(10, 0), LocalTime.of(10, 30),
                BigDecimal.valueOf(300), null, null, null, Instant.now(), Instant.now()
        );

        when(reservationService.getReservationDirect(reservationId)).thenReturn(reservation);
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

        ReservationResponse reservation = new ReservationResponse(
                reservationId, patientId, "Patient", "+201000000000",
                null, null, UUID.randomUUID(), "Doctor", null, null,
                ReservationType.IN_PERSON, ReservationStatus.CONFIRMED,
                LocalDate.now(), LocalTime.of(10, 0), LocalTime.of(10, 30),
                BigDecimal.valueOf(300), null, null, null, Instant.now(), Instant.now()
        );

        when(reservationService.getReservationDirect(reservationId)).thenReturn(reservation);

        assertThrows(IllegalStateException.class, () -> telemedicineService.getOrInitSession(patientId, reservationId));
    }

    @Test
    void getOrInitSession_whenUnauthorizedUser_throwsEntityNotFoundException() {
        UUID patientId = UUID.randomUUID();
        UUID foreignUserId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        ReservationResponse reservation = new ReservationResponse(
                reservationId, patientId, "Patient", "+201000000000",
                null, null, UUID.randomUUID(), "Doctor", null, null,
                ReservationType.TELEMEDICINE, ReservationStatus.CONFIRMED,
                LocalDate.now(), LocalTime.of(10, 0), LocalTime.of(10, 30),
                BigDecimal.valueOf(300), null, null, null, Instant.now(), Instant.now()
        );

        when(reservationService.getReservationDirect(reservationId)).thenReturn(reservation);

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

        UserSummaryResponse user = new UserSummaryResponse(
                senderId, "Patient John", "john@example.com", "+201000000000", "PATIENT", Instant.now()
        );

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        when(userDirectoryService.getUserSummary(senderId)).thenReturn(Optional.of(user));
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

        Pageable pageable = PageRequest.of(0, 10);
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        when(messageRepository.findBySessionIdOrderBySentAtAsc(sessionId, pageable))
                .thenReturn(new PageImpl<>(List.of(msg), pageable, 1));

        Page<TelemedicineMessageResponse> list =
                telemedicineService.listMessages(callerId, sessionId, pageable);

        assertEquals(1, list.getContent().size());
        assertEquals("Test msg", list.getContent().get(0).content());
    }
}
