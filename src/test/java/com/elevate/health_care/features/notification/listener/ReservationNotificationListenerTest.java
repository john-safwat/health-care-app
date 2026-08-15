package com.elevate.health_care.features.notification.listener;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.elevate.health_care.features.notification.entity.NotificationType;
import com.elevate.health_care.features.notification.event.AppointmentDomainEvent;
import com.elevate.health_care.features.notification.service.NotificationService;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReservationNotificationListenerTest {

    @Mock
    private NotificationService notificationService;

    private ReservationNotificationListener listener;

    @BeforeEach
    void setUp() {
        listener = new ReservationNotificationListener(notificationService);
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

        verify(notificationService).sendNotification(
                eq(doctorId),
                eq("New Appointment Request"),
                any(),
                eq(NotificationType.APPOINTMENT_BOOKED),
                eq(resId)
        );

        verify(notificationService).sendNotification(
                eq(patientId),
                eq("Appointment Requested"),
                any(),
                eq(NotificationType.APPOINTMENT_BOOKED),
                eq(resId)
        );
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

        verify(notificationService, times(1)).sendNotification(
                eq(patientId),
                eq("Appointment Confirmed"),
                any(),
                eq(NotificationType.APPOINTMENT_CONFIRMED),
                eq(resId)
        );
    }
}
