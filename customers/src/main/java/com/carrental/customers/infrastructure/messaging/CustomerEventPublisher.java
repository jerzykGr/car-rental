package com.carrental.customers.infrastructure.messaging;

import com.carrental.customers.domain.CustomerRegistered;
import com.carrental.customers.domain.port.outbound.CustomerEvents;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
class CustomerEventPublisher implements CustomerEvents {

    private final ApplicationEventPublisher publisher;

    CustomerEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publish(CustomerRegistered event) {
        publisher.publishEvent(event);
    }
}
