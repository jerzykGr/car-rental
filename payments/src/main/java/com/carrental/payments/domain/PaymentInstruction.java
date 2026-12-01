package com.carrental.payments.domain;

import com.carrental.platform.CustomerId;
import com.carrental.platform.Money;
import com.carrental.platform.ReservationId;
import java.util.Objects;

/**
 * One call to the payment provider.
 *
 * @param idempotencyKey the provider returns the first result for a repeated key, so a retry never charges twice
 * @param sourceEventKey the Fleet event that caused the call
 */
public record PaymentInstruction(ReservationId reservationId, CustomerId customerId, Kind kind, Purpose purpose,
                                 Money amount, String idempotencyKey, String sourceEventKey) {

    public enum Kind {
        CHARGE,
        REFUND
    }

    public PaymentInstruction {
        Objects.requireNonNull(reservationId, "reservationId");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(purpose, "purpose");
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("A payment moves a positive amount");
        }
    }
}
