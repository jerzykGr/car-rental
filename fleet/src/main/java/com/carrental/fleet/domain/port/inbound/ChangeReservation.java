package com.carrental.fleet.domain.port.inbound;

import com.carrental.fleet.domain.Requester;
import com.carrental.fleet.domain.ReservationTerms;
import com.carrental.platform.ReservationId;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * New terms at the same branch and car type, before the start; every field is replaced.
 */
public interface ChangeReservation {

    ReservationTerms change(Command command);

    /**
     * @param returnBranch blank for a return at the pickup branch
     */
    record Command(Requester requester, ReservationId reservationId, LocalDateTime start, int days,
                   String returnBranch, boolean insured) {

        public Command {
            Objects.requireNonNull(requester, "requester");
            Objects.requireNonNull(reservationId, "reservationId");
            Objects.requireNonNull(start, "start");
        }
    }
}
