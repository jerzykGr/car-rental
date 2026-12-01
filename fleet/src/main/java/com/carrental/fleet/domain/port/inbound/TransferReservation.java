package com.carrental.fleet.domain.port.inbound;

import com.carrental.fleet.domain.Requester;
import com.carrental.fleet.domain.ReservationTerms;
import com.carrental.platform.ReservationId;
import java.time.LocalDateTime;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;

/**
 * New terms at another pickup branch or car type; every field is replaced. The target Fleet accepts the
 * reservation here; the Transfer Policy then releases it in its source Fleet.
 */
public interface TransferReservation {

    ReservationTerms transfer(Command command);

    /**
     * @param returnBranch blank for a return at the new pickup branch
     */
    record Command(Requester requester, ReservationId reservationId, String branch, String carType,
                   LocalDateTime start, int days, String returnBranch, boolean insured) {

        public Command {
            Objects.requireNonNull(requester, "requester");
            Objects.requireNonNull(reservationId, "reservationId");
            Objects.requireNonNull(start, "start");
            returnBranch = StringUtils.defaultIfBlank(returnBranch, branch);
        }
    }
}
