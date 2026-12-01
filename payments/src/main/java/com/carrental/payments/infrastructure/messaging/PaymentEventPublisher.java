package com.carrental.payments.infrastructure.messaging;

import com.carrental.payments.domain.PaymentEvent;
import com.carrental.payments.domain.port.outbound.PaymentEvents;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
class PaymentEventPublisher implements PaymentEvents {

    private final ApplicationEventPublisher publisher;

    PaymentEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publish(PaymentEvent event) {
        publisher.publishEvent(event);
    }
}
