package com.carrental.payments.domain;

import com.carrental.platform.CustomerId;
import com.carrental.platform.Money;
import com.carrental.platform.ReservationId;
import java.time.Instant;

public sealed interface PaymentEvent {

    ReservationId reservationId();

    CustomerId customerId();

    Money amount();

    Instant occurredAt();

    record PrepaymentCharged(ReservationId reservationId, CustomerId customerId, Purpose purpose, Money amount,
                             Instant occurredAt) implements PaymentEvent {
    }

    record PrepaymentDeclined(ReservationId reservationId, CustomerId customerId, Purpose purpose, Money amount,
                              Instant occurredAt) implements PaymentEvent {

        /**
         * Only a declined first Prepayment cancels the reservation; a declined change difference does not.
         */
        public boolean cancelsReservation() {
            return purpose == Purpose.PREPAYMENT;
        }
    }

    record PrepaymentRefunded(ReservationId reservationId, CustomerId customerId, Purpose purpose, Money amount,
                              Instant occurredAt) implements PaymentEvent {
    }

    record ReturnChargesPaid(ReservationId reservationId, CustomerId customerId, Money amount,
                             Instant occurredAt) implements PaymentEvent {
    }

    record ReturnChargesPaymentFailed(ReservationId reservationId, CustomerId customerId, Money amount,
                                      Instant occurredAt) implements PaymentEvent {
    }
}
