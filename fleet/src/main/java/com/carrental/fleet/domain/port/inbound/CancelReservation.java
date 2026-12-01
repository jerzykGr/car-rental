package com.carrental.fleet.domain.port.inbound;

import com.carrental.fleet.domain.CancellationReason;
import com.carrental.fleet.domain.Requester;
import com.carrental.platform.ReservationId;
import java.util.Objects;

public interface CancelReservation {

    void cancel(Command command);

    record Command(Requester requester, ReservationId reservationId, CancellationReason reason) {

        public Command {
            Objects.requireNonNull(requester, "requester");
            Objects.requireNonNull(reservationId, "reservationId");
            Objects.requireNonNull(reason, "reason");
        }

        /**
         * A cancellation asked for by a customer or by staff.
         */
        public static Command requestedBy(Requester requester, ReservationId reservationId) {
            return new Command(requester, reservationId,
                    requester instanceof Requester.Staff ? CancellationReason.BY_STAFF : CancellationReason.BY_CUSTOMER);
        }
    }
}
