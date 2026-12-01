package com.carrental.notifications.infrastructure.fake;

import com.carrental.notifications.domain.Notification;
import com.carrental.notifications.domain.port.outbound.NotificationSender;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Stands in for the Notification Service (email, SMS): keeps every message and logs it.
 */
@Component
public class InMemoryNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(InMemoryNotificationSender.class);

    private final List<Notification> sent = new CopyOnWriteArrayList<>();

    @Override
    public void send(Notification notification) {
        sent.add(notification);
        log.info("To {}: {}", notification.recipient(), notification.text());
    }

    public List<Notification> sent() {
        return List.copyOf(sent);
    }
}
