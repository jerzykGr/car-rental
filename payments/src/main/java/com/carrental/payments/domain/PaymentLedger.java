package com.carrental.payments.domain;

import com.carrental.fleet.domain.CancellationReason;
import com.carrental.fleet.domain.FleetEvent.CarReturned;
import com.carrental.fleet.domain.FleetEvent.ReservationCancelled;
import com.carrental.fleet.domain.FleetEvent.ReservationChanged;
import com.carrental.fleet.domain.FleetEvent.ReservationPlaced;
import com.carrental.fleet.domain.FleetEvent.ReservationTransferredIn;
import com.carrental.fleet.domain.StoredFleetEvent;
import com.carrental.payments.domain.PaymentEvent.PrepaymentCharged;
import com.carrental.payments.domain.PaymentEvent.PrepaymentDeclined;
import com.carrental.payments.domain.PaymentEvent.PrepaymentRefunded;
import com.carrental.payments.domain.PaymentEvent.ReturnChargesPaid;
import com.carrental.payments.domain.PaymentEvent.ReturnChargesPaymentFailed;
import com.carrental.payments.domain.PaymentInstruction.Kind;
import com.carrental.platform.CustomerId;
import com.carrental.platform.Money;
import com.carrental.platform.ReservationId;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * All charges and refunds of one reservation. It owns the money rules: what to charge or refund when the
 * reservation is placed, changed, transferred, cancelled or returned. Refunds never exceed what was charged.
 */
public final class PaymentLedger {

    private final ReservationId reservationId;
    private final CustomerId customerId;
    private final List<LedgerEntry> entries;
    private final List<LedgerEntry> newEntries = new ArrayList<>();

    private PaymentLedger(ReservationId reservationId, CustomerId customerId, List<LedgerEntry> entries) {
        this.reservationId = Objects.requireNonNull(reservationId, "reservationId");
        this.customerId = Objects.requireNonNull(customerId, "customerId");
        this.entries = new ArrayList<>(entries);
    }

    public static PaymentLedger restore(ReservationId reservationId, CustomerId customerId, List<LedgerEntry> entries) {
        return new PaymentLedger(reservationId, customerId, entries);
    }

    public ReservationId reservationId() {
        return reservationId;
    }

    public CustomerId customerId() {
        return customerId;
    }

    public List<LedgerEntry> newEntries() {
        return List.copyOf(newEntries);
    }

    public boolean hasHandled(String sourceEventKey) {
        return entries.stream().anyMatch(entry -> entry.sourceEventKey().equals(sourceEventKey));
    }

    /**
     * Successful charges minus refunds.
     */
    public Money netPaid() {
        return entries.stream()
                .filter(LedgerEntry::succeeded)
                .map(entry -> entry.kind() == Kind.CHARGE ? entry.amount() : entry.amount().negated())
                .reduce(Money.ZERO, Money::plus);
    }

    /**
     * The payment a Fleet event calls for. Without a Prepayment, nothing moves before the return, where the
     * rental price and the extras are charged together.
     */
    public Optional<PaymentInstruction> instructionFor(StoredFleetEvent stored) {
        String source = stored.key();
        return switch (stored.event()) {
            case ReservationPlaced placed when placed.prepaid() ->
                    instruction(Kind.CHARGE, Purpose.PREPAYMENT, placed.terms().quote().total(), source);
            case ReservationChanged changed -> differenceTo(changed.terms().quote().total(), source);
            case ReservationTransferredIn moved -> differenceTo(moved.terms().quote().total(), source);
            case ReservationCancelled cancelled when cancelled.reason() != CancellationReason.PAYMENT_DECLINED ->
                    instruction(Kind.REFUND, Purpose.CANCELLATION_REFUND, netPaid(), source);
            case CarReturned returned ->
                    instruction(Kind.CHARGE, Purpose.RETURN_CHARGES,
                            returned.quote().total().plus(returned.extras()).minus(netPaid()), source);
            default -> Optional.empty();
        };
    }

    public PaymentEvent record(PaymentInstruction instruction, PaymentOutcome outcome, Instant occurredAt) {
        if (instruction.kind() == Kind.REFUND && instruction.amount().compareTo(netPaid()) > 0) {
            throw new IllegalStateException("Refund of %s exceeds the %s paid for reservation %s"
                    .formatted(instruction.amount().amount(), netPaid().amount(), reservationId));
        }
        LedgerEntry entry = new LedgerEntry(entries.size() + 1, instruction.kind(), instruction.purpose(),
                instruction.amount(), outcome, instruction.idempotencyKey(), instruction.sourceEventKey(), occurredAt);
        entries.add(entry);
        newEntries.add(entry);
        return eventFor(entry);
    }

    private Optional<PaymentInstruction> differenceTo(Money newTotal, String source) {
        Money paid = netPaid();
        if (!paid.isPositive()) {
            return Optional.empty();
        }
        Money difference = newTotal.minus(paid);
        return difference.isNegative()
                ? instruction(Kind.REFUND, Purpose.CHANGE_DIFFERENCE, difference.negated(), source)
                : instruction(Kind.CHARGE, Purpose.CHANGE_DIFFERENCE, difference, source);
    }

    private Optional<PaymentInstruction> instruction(Kind kind, Purpose purpose, Money amount, String source) {
        if (!amount.isPositive()) {
            return Optional.empty();
        }
        String idempotencyKey = "%s/%s/%s".formatted(reservationId, source, purpose);
        return Optional.of(new PaymentInstruction(reservationId, customerId, kind, purpose, amount, idempotencyKey, source));
    }

    private PaymentEvent eventFor(LedgerEntry entry) {
        if (entry.kind() == Kind.REFUND) {
            return new PrepaymentRefunded(reservationId, customerId, entry.purpose(), entry.amount(), entry.occurredAt());
        }
        if (entry.purpose() == Purpose.RETURN_CHARGES) {
            return entry.succeeded()
                    ? new ReturnChargesPaid(reservationId, customerId, entry.amount(), entry.occurredAt())
                    : new ReturnChargesPaymentFailed(reservationId, customerId, entry.amount(), entry.occurredAt());
        }
        return entry.succeeded()
                ? new PrepaymentCharged(reservationId, customerId, entry.purpose(), entry.amount(), entry.occurredAt())
                : new PrepaymentDeclined(reservationId, customerId, entry.purpose(), entry.amount(), entry.occurredAt());
    }
}
