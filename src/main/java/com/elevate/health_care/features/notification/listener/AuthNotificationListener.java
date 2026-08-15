package com.elevate.health_care.features.notification.listener;

import com.elevate.health_care.features.notification.event.AuthDomainEvent;
import com.elevate.health_care.features.notification.messaging.MessageContext;
import com.elevate.health_care.features.notification.messaging.MessageDispatcher;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class AuthNotificationListener {

    private final MessageDispatcher messageDispatcher;

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAuthEvent(AuthDomainEvent event) {
        if (event == null) return;

        messageDispatcher.dispatch(new MessageContext(
                event.userId(),
                event.email(),
                event.subject(),
                event.message(),
                event.eventType(),
                null
        ));
    }
}
