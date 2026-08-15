package com.elevate.health_care.features.notification.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.elevate.health_care.features.notification.entity.NotificationType;
import com.elevate.health_care.features.notification.event.AppointmentDomainEvent;
import com.elevate.health_care.features.notification.messaging.MessageContext;
import com.elevate.health_care.features.notification.messaging.MessageDispatcher;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReservationNotificationListenerTest {

    @Mock
    private MessageDispatcher messageDispatcher;

    private ReservationNotificationListener listener;

    @BeforeEach
    void setUp() {
        listener = new ReservationNotificationListener(messageDispatcher);
    }

    @Test
    void onAppointmentEvent_booked_notifiesBothDoctorAndPatient() {
        UUID resId = UUID.randomUUID();
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();

        AppointmentDomainEvent event = new AppointmentDomainEvent(
                resId,
                patientId,
                doctorId,
                null,
                NotificationType.APPOINTMENT_BOOKED,
                "2026-08-20 at 10:00"
        );

        listener.onAppointmentEvent(event);

        ArgumentCaptor<MessageContext> captor = ArgumentCaptor.forClass(MessageContext.class);
        verify(messageDispatcher, times(2)).dispatch(captor.capture());

        List<MessageContext> dispatched = captor.getAllValues();
        assertEquals(doctorId, dispatched.get(0).recipientId());
        assertEquals("New Appointment Request", dispatched.get(0).subject());
        assertEquals(NotificationType.APPOINTMENT_BOOKED, dispatched.get(0).type());

        assertEquals(patientId, dispatched.get(1).recipientId());
        assertEquals("Appointment Requested", dispatched.get(1).subject());
        assertEquals(NotificationType.APPOINTMENT_BOOKED, dispatched.get(1).type());
    }

    @Test
    void onAppointmentEvent_confirmed_notifiesPatient() {
        UUID resId = UUID.randomUUID();
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();

        AppointmentDomainEvent event = new AppointmentDomainEvent(
                resId,
                patientId,
                doctorId,
                null,
                NotificationType.APPOINTMENT_CONFIRMED,
                "Status updated to CONFIRMED"
        );

        listener.onAppointmentEvent(event);

        ArgumentCaptor<MessageContext> captor = ArgumentCaptor.forClass(MessageContext.class);
        verify(messageDispatcher, times(1)).dispatch(captor.capture());

        MessageContext ctx = captor.getValue();
        assertEquals(patientId, ctx.recipientId());
        assertEquals("Appointment Confirmed", ctx.subject());
        assertEquals(NotificationType.APPOINTMENT_CONFIRMED, ctx.type());
    }
}
