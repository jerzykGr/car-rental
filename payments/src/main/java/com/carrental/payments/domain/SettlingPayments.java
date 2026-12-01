package com.carrental.payments.domain;

import com.carrental.fleet.domain.CancellationReason;
import com.carrental.fleet.domain.FleetEvent;
import com.carrental.fleet.domain.Requester;
import com.carrental.fleet.domain.StoredFleetEvent;
import com.carrental.fleet.domain.port.inbound.CancelReservation;
import com.carrental.payments.domain.PaymentEvent.PrepaymentDeclined;
import com.carrental.payments.domain.port.inbound.SettlePayments;
import com.carrental.payments.domain.port.outbound.PaymentEvents;
import com.carrental.payments.domain.port.outbound.PaymentGateway;
import com.carrental.payments.domain.port.outbound.PaymentLedgers;
import java.time.Clock;
import java.util.Optional;

public class SettlingPayments implements SettlePayments {

    private final PaymentLedgers ledgers;
    private final PaymentGateway gateway;
    private final PaymentEvents events;
    private final CancelReservation cancelReservation;
    private final Clock clock;

    public SettlingPayments(PaymentLedgers ledgers, PaymentGateway gateway, PaymentEvents events,
                            CancelReservation cancelReservation, Clock clock) {
        this.ledgers = ledgers;
        this.gateway = gateway;
        this.events = events;
        this.cancelReservation = cancelReservation;
        this.clock = clock;
    }

    @Override
    public void settle(StoredFleetEvent stored) {
        if (!(stored.event() instanceof FleetEvent.OfReservation event)) {
            return;
        }
        PaymentLedger ledger = ledgers.ledgerOf(event.reservationId(), event.customerId());
        if (ledger.hasHandled(stored.key())) {
            return;
        }
        Optional<PaymentInstruction> instruction = ledger.instructionFor(stored);
        if (instruction.isEmpty()) {
            return;
        }
        PaymentOutcome outcome = gateway.execute(instruction.get());
        PaymentEvent recorded = ledger.record(instruction.get(), outcome, clock.instant());
        ledgers.save(ledger);
        events.publish(recorded);
        if (recorded instanceof PrepaymentDeclined declined && declined.cancelsReservation()) {
            cancelReservation.cancel(new CancelReservation.Command(Requester.platform(), declined.reservationId(),
                    CancellationReason.PAYMENT_DECLINED));
        }
    }
}
