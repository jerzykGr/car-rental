package com.carrental.fleet.domain.port.inbound;

import com.carrental.fleet.domain.ReturnReport;
import com.carrental.platform.ReservationId;
import java.util.Objects;

public interface ReturnCar {

    void returnCar(Command command);

    record Command(ReservationId reservationId, String returnBranch, ReturnReport report) {

        public Command {
            Objects.requireNonNull(reservationId, "reservationId");
            Objects.requireNonNull(returnBranch, "returnBranch");
            Objects.requireNonNull(report, "report");
        }
    }
}
