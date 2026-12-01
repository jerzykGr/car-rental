package com.carrental.payments.domain.port.outbound;

import com.carrental.payments.domain.PaymentLedger;
import com.carrental.platform.CustomerId;
import com.carrental.platform.ReservationId;

public interface PaymentLedgers {

    /**
     * The reservation's ledger; an empty one when nothing has been charged yet.
     */
    PaymentLedger ledgerOf(ReservationId reservationId, CustomerId customerId);

    void save(PaymentLedger ledger);
}
