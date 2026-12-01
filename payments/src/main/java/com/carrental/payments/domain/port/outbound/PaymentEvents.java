package com.carrental.payments.domain.port.outbound;

import com.carrental.payments.domain.PaymentEvent;

public interface PaymentEvents {

    void publish(PaymentEvent event);
}
