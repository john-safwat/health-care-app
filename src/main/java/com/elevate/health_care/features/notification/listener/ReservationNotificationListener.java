package com.elevate.health_care.features.notification.listener;

import com.elevate.health_care.features.notification.entity.NotificationType;
import com.elevate.health_care.features.notification.event.AppointmentDomainEvent;
import com.elevate.health_care.features.notification.messaging.MessageContext;
import com.elevate.health_care.features.notification.messaging.MessageDispatcher;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class ReservationNotificationListener {

    private final MessageDispatcher messageDispatcher;

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAppointmentEvent(AppointmentDomainEvent event) {
        if (event == null) return;

        switch (event.eventType()) {
            case APPOINTMENT_BOOKED -> {
                // Notify Doctor
                messageDispatcher.dispatch(new MessageContext(
                        event.doctorId(),
                        "New Appointment Request",
                        "A patient booked an appointment with you: " + event.message(),
                        NotificationType.APPOINTMENT_BOOKED,
                        event.reservationId()
                ));
                // Notify Patient
                messageDispatcher.dispatch(new MessageContext(
                        event.patientId(),
                        "Appointment Requested",
                        "Your appointment has been submitted and is pending confirmation: " + event.message(),
                        NotificationType.APPOINTMENT_BOOKED,
                        event.reservationId()
                ));
            }
            case APPOINTMENT_CONFIRMED -> {
                // Notify Patient
                messageDispatcher.dispatch(new MessageContext(
                        event.patientId(),
                        "Appointment Confirmed",
                        "Your appointment has been confirmed by the doctor: " + event.message(),
                        NotificationType.APPOINTMENT_CONFIRMED,
                        event.reservationId()
                ));
            }
            case APPOINTMENT_CANCELLED -> {
                // Notify Doctor
                messageDispatcher.dispatch(new MessageContext(
                        event.doctorId(),
                        "Appointment Cancelled",
                        "An appointment was cancelled: " + event.message(),
                        NotificationType.APPOINTMENT_CANCELLED,
                        event.reservationId()
                ));
                // Notify Patient
                messageDispatcher.dispatch(new MessageContext(
                        event.patientId(),
                        "Appointment Cancelled",
                        "Your appointment was cancelled: " + event.message(),
                        NotificationType.APPOINTMENT_CANCELLED,
                        event.reservationId()
                ));
            }
            case APPOINTMENT_COMPLETED -> {
                // Notify Patient
                messageDispatcher.dispatch(new MessageContext(
                        event.patientId(),
                        "Appointment Completed",
                        "Your appointment is completed. Please consider leaving a review!",
                        NotificationType.APPOINTMENT_COMPLETED,
                        event.reservationId()
                ));
            }
            default -> {}
        }
    }
}
