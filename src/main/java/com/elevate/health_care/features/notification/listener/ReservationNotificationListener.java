package com.elevate.health_care.features.notification.listener;

import com.elevate.health_care.features.notification.entity.NotificationType;
import com.elevate.health_care.features.notification.event.AppointmentDomainEvent;
import com.elevate.health_care.features.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReservationNotificationListener {

    private final NotificationService notificationService;

    @EventListener
    public void onAppointmentEvent(AppointmentDomainEvent event) {
        if (event == null) return;

        switch (event.eventType()) {
            case APPOINTMENT_BOOKED -> {
                // Notify Doctor
                notificationService.sendNotification(
                        event.doctorId(),
                        "New Appointment Request",
                        "A patient booked an appointment with you: " + event.message(),
                        NotificationType.APPOINTMENT_BOOKED,
                        event.reservationId()
                );
                // Notify Patient
                notificationService.sendNotification(
                        event.patientId(),
                        "Appointment Requested",
                        "Your appointment has been submitted and is pending confirmation: " + event.message(),
                        NotificationType.APPOINTMENT_BOOKED,
                        event.reservationId()
                );
            }
            case APPOINTMENT_CONFIRMED -> {
                // Notify Patient
                notificationService.sendNotification(
                        event.patientId(),
                        "Appointment Confirmed",
                        "Your appointment has been confirmed by the doctor: " + event.message(),
                        NotificationType.APPOINTMENT_CONFIRMED,
                        event.reservationId()
                );
            }
            case APPOINTMENT_CANCELLED -> {
                // Notify Doctor
                notificationService.sendNotification(
                        event.doctorId(),
                        "Appointment Cancelled",
                        "An appointment was cancelled: " + event.message(),
                        NotificationType.APPOINTMENT_CANCELLED,
                        event.reservationId()
                );
                // Notify Patient
                notificationService.sendNotification(
                        event.patientId(),
                        "Appointment Cancelled",
                        "Your appointment was cancelled: " + event.message(),
                        NotificationType.APPOINTMENT_CANCELLED,
                        event.reservationId()
                );
            }
            case APPOINTMENT_COMPLETED -> {
                // Notify Patient
                notificationService.sendNotification(
                        event.patientId(),
                        "Appointment Completed",
                        "Your appointment is completed. Please consider leaving a review!",
                        NotificationType.APPOINTMENT_COMPLETED,
                        event.reservationId()
                );
            }
            default -> {}
        }
    }
}
