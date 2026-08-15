package com.elevate.health_care.features.notification.messaging;

import com.elevate.health_care.features.notification.config.MessagingProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SmsMessageSender implements MessageSender {

    private final MessagingProperties messagingProperties;

    @Override
    public MessageChannel channel() {
        return MessageChannel.SMS;
    }

    @Override
    public void send(MessageContext context) {
        if (!messagingProperties.getSms().isEnabled()) {
            log.debug("SMS messaging channel is disabled. Stub no-op for recipient [{}]", context.recipientId());
            return;
        }

        log.info("SMS notification stub dispatched for recipient [{}]: subject='{}'", context.recipientId(), context.subject());
    }
}
