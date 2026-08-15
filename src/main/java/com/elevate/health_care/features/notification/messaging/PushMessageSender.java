package com.elevate.health_care.features.notification.messaging;

import com.elevate.health_care.features.notification.config.MessagingProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PushMessageSender implements MessageSender {

    private final MessagingProperties messagingProperties;

    @Override
    public MessageChannel channel() {
        return MessageChannel.PUSH;
    }

    @Override
    public void send(MessageContext context) {
        if (!messagingProperties.getPush().isEnabled()) {
            log.debug("Push messaging channel is disabled. Stub no-op for recipient [{}]", context.recipientId());
            return;
        }

        log.info("Push notification stub dispatched for recipient [{}]: subject='{}'", context.recipientId(), context.subject());
    }
}
