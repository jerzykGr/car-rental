package com.carrental.notifications.infrastructure.messaging;

import com.carrental.customers.domain.CustomerRegistered;
import com.carrental.fleet.domain.FleetEvent;
import com.carrental.fleet.domain.StoredFleetEvent;
import com.carrental.notifications.domain.Notification;
import com.carrental.notifications.domain.port.outbound.NotificationSender;
import com.carrental.payments.domain.PaymentEvent;
import com.carrental.platform.SerialPerKeyExecutor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Sends notifications off the publishing thread, one customer's messages at a time and in order. A message may
 * be sent twice; that is acceptable.
 */
@Component
class NotificationListener {

    private final NotificationSender sender;
    private final SerialPerKeyExecutor executor = new SerialPerKeyExecutor("customer-notifier");

    NotificationListener(NotificationSender sender) {
        this.sender = sender;
    }

    @EventListener
    void on(CustomerRegistered registered) {
        executor.submit(registered.customerId(), () -> sender.send(Notification.welcome(registered)));
    }

    @EventListener
    void on(StoredFleetEvent stored) {
        if (stored.event() instanceof FleetEvent.OfReservation event) {
            executor.submit(event.customerId(), () -> Notification.about(stored).ifPresent(sender::send));
        }
    }

    @EventListener
    void on(PaymentEvent event) {
        executor.submit(event.customerId(), () -> sender.send(Notification.about(event)));
    }
}
