package com.carrental.payments.domain.port.inbound;

import com.carrental.fleet.domain.StoredFleetEvent;

/**
 * Payment Policy: moves the money a reservation's Payment Ledger calls for after a Fleet event. A declined first
 * Prepayment cancels the reservation.
 *
 * <p>Calls for one reservation must not overlap and must arrive in commit order: the ledger is read, charged and
 * saved without a lock. An event delivered twice is recognised and skipped.
 */
public interface SettlePayments {

    void settle(StoredFleetEvent stored);
}
