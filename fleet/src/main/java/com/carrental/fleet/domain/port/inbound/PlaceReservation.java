package com.carrental.fleet.domain.port.inbound;

import com.carrental.fleet.domain.Requester;
import com.carrental.fleet.domain.ReservationTerms;
import com.carrental.platform.ReservationId;
import java.time.LocalDateTime;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;

public interface PlaceReservation {

    Result place(Command command);

    /**
     * @param start        local date-time at the pickup branch
     * @param returnBranch blank for a return at the pickup branch
     */
    record Command(Requester.Customer customer, String branch, String carType, LocalDateTime start, int days,
                   String returnBranch, boolean insured, boolean prepaid) {

        public Command {
            Objects.requireNonNull(customer, "customer");
            Objects.requireNonNull(start, "start");
            returnBranch = StringUtils.defaultIfBlank(returnBranch, branch);
        }
    }

    record Result(ReservationId reservationId, ReservationTerms terms) {
    }
}
