package com.carrental.payments.domain.port.outbound;

import com.carrental.payments.domain.PaymentInstruction;
import com.carrental.payments.domain.PaymentOutcome;

public interface PaymentGateway {

    /**
     * Charges or refunds; a repeated idempotency key returns the first outcome without moving money again.
     */
    PaymentOutcome execute(PaymentInstruction instruction);
}
