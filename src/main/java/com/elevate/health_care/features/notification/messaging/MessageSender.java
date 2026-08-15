package com.elevate.health_care.features.notification.messaging;

public interface MessageSender {

    /**
     * The delivery channel this sender implements.
     */
    MessageChannel channel();

    /**
     * Sends the message to the target recipient.
     */
    void send(MessageContext context);
}
