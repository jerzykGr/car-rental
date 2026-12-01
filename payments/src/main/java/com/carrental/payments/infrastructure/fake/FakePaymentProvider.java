package com.carrental.payments.infrastructure.fake;

import com.carrental.payments.domain.PaymentInstruction;
import com.carrental.payments.domain.PaymentInstruction.Kind;
import com.carrental.payments.domain.PaymentOutcome;
import com.carrental.payments.domain.port.outbound.PaymentGateway;
import java.math.BigDecimal;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Stands in for the Payment Provider: approves every refund and every charge up to a configured amount.
 */
@Component
public class FakePaymentProvider implements PaymentGateway {

    private final BigDecimal declineAbove;
    private final ConcurrentHashMap<String, PaymentOutcome> outcomesByKey = new ConcurrentHashMap<>();

    public FakePaymentProvider(@Value("${car-rental.fake.payment-decline-above}") BigDecimal declineAbove) {
        this.declineAbove = declineAbove;
    }

    @Override
    public PaymentOutcome execute(PaymentInstruction instruction) {
        return outcomesByKey.computeIfAbsent(instruction.idempotencyKey(), key ->
                instruction.kind() == Kind.CHARGE && instruction.amount().amount().compareTo(declineAbove) > 0
                        ? PaymentOutcome.DECLINED
                        : PaymentOutcome.SUCCEEDED);
    }
}
