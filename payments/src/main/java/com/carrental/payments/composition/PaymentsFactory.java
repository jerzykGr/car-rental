package com.carrental.payments.composition;

import com.carrental.fleet.domain.port.inbound.CancelReservation;
import com.carrental.payments.domain.SettlingPayments;
import com.carrental.payments.domain.port.outbound.PaymentEvents;
import com.carrental.payments.domain.port.outbound.PaymentGateway;
import com.carrental.payments.domain.port.outbound.PaymentLedgers;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentsFactory {

    @Bean
    SettlingPayments settlingPayments(PaymentLedgers ledgers, PaymentGateway gateway, PaymentEvents events,
                                      CancelReservation cancelReservation, Clock clock) {
        return new SettlingPayments(ledgers, gateway, events, cancelReservation, clock);
    }
}
