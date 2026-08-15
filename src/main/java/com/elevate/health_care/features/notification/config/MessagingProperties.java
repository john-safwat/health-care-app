package com.elevate.health_care.features.notification.config;

import com.elevate.health_care.features.notification.entity.NotificationType;
import com.elevate.health_care.features.notification.messaging.MessageChannel;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "app.messaging")
public class MessagingProperties {

    private String fromEmail = "no-reply@elevatehealthcare.com";
    private ChannelConfig email = new ChannelConfig(true);
    private ChannelConfig push = new ChannelConfig(false);
    private ChannelConfig sms = new ChannelConfig(false);

    private Map<NotificationType, List<MessageChannel>> routing = new EnumMap<>(NotificationType.class);

    public MessagingProperties() {
        // Default routing policy: appointment lifecycles notify via in-app and email; others default to in-app
        routing.put(NotificationType.APPOINTMENT_BOOKED, List.of(MessageChannel.IN_APP, MessageChannel.EMAIL));
        routing.put(NotificationType.APPOINTMENT_CONFIRMED, List.of(MessageChannel.IN_APP, MessageChannel.EMAIL));
        routing.put(NotificationType.APPOINTMENT_CANCELLED, List.of(MessageChannel.IN_APP, MessageChannel.EMAIL));
        routing.put(NotificationType.APPOINTMENT_COMPLETED, List.of(MessageChannel.IN_APP, MessageChannel.EMAIL));
        routing.put(NotificationType.CLINIC_INVITATION, List.of(MessageChannel.IN_APP, MessageChannel.EMAIL));
        routing.put(NotificationType.AUTH_LOGIN, List.of(MessageChannel.EMAIL));
        routing.put(NotificationType.AUTH_REGISTER, List.of(MessageChannel.IN_APP, MessageChannel.EMAIL));
        routing.put(NotificationType.AUTH_PASSWORD_RESET_OTP, List.of(MessageChannel.EMAIL));
        routing.put(NotificationType.AUTH_PASSWORD_RESET_SUCCESS, List.of(MessageChannel.IN_APP, MessageChannel.EMAIL));
        routing.put(NotificationType.GENERAL, List.of(MessageChannel.IN_APP));
    }

    @Getter
    @Setter
    public static class ChannelConfig {
        private boolean enabled;

        public ChannelConfig() {
            this.enabled = true;
        }

        public ChannelConfig(boolean enabled) {
            this.enabled = enabled;
        }
    }
}
