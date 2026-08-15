package com.elevate.health_care.features.notification.messaging;

import com.elevate.health_care.features.notification.config.MessagingProperties;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class MessageDispatcher {

    private final Map<MessageChannel, MessageSender> senderMap = new EnumMap<>(MessageChannel.class);
    private final MessagingProperties messagingProperties;

    public MessageDispatcher(List<MessageSender> senders, MessagingProperties messagingProperties) {
        this.messagingProperties = messagingProperties;
        if (senders != null) {
            for (MessageSender sender : senders) {
                this.senderMap.put(sender.channel(), sender);
            }
        }
    }

    /**
     * Dispatches the notification message to all channels mapped to this notification type.
     */
    public void dispatch(MessageContext context) {
        if (context == null) {
            return;
        }

        List<MessageChannel> channels = (context.type() != null && messagingProperties.getRouting() != null)
                ? messagingProperties.getRouting().getOrDefault(context.type(), List.of(MessageChannel.IN_APP))
                : List.of(MessageChannel.IN_APP);

        for (MessageChannel channel : channels) {
            MessageSender sender = senderMap.get(channel);
            if (sender == null) {
                log.warn("No sender registered for channel [{}]", channel);
                continue;
            }

            try {
                sender.send(context);
            } catch (Exception ex) {
                log.error("Failed to send message via channel [{}]: {}", channel, ex.getMessage(), ex);
                // Isolated failure: do not interrupt dispatching to other channels
            }
        }
    }
}
