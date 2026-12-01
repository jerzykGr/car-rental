package com.carrental.payments.domain;

import com.carrental.payments.domain.PaymentInstruction.Kind;
import com.carrental.platform.Money;
import java.time.Instant;

public record LedgerEntry(int sequence, Kind kind, Purpose purpose, Money amount, PaymentOutcome outcome,
                          String idempotencyKey, String sourceEventKey, Instant occurredAt) {

    boolean succeeded() {
        return outcome == PaymentOutcome.SUCCEEDED;
    }
}
