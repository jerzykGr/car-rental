package com.carrental.payments.infrastructure.messaging;

import com.carrental.fleet.domain.FleetEvent;
import com.carrental.fleet.domain.StoredFleetEvent;
import com.carrental.payments.domain.port.inbound.SettlePayments;
import com.carrental.platform.SerialPerKeyExecutor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Settles each reservation's events off the committing thread, one at a time and in commit order.
 */
@Component
class FleetEventListener {

    private final SettlePayments settlePayments;
    private final SerialPerKeyExecutor executor = new SerialPerKeyExecutor("charges-and-refunds");

    FleetEventListener(SettlePayments settlePayments) {
        this.settlePayments = settlePayments;
    }

    @EventListener
    void on(StoredFleetEvent stored) {
        if (stored.event() instanceof FleetEvent.OfReservation event) {
            executor.submit(event.reservationId(), () -> settlePayments.settle(stored));
        }
    }
}
