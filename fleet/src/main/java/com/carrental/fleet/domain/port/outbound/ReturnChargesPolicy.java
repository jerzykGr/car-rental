package com.carrental.fleet.domain.port.outbound;

import com.carrental.fleet.domain.FleetId;
import com.carrental.fleet.domain.Reservation;
import com.carrental.fleet.domain.ReturnReport;
import com.carrental.platform.Money;
import java.time.Instant;

public interface ReturnChargesPolicy {

    /**
     * Late return, fuel, mileage, damage (waived with insurance cover) and an unplanned drop-off fee. The
     * rental price itself is not included.
     */
    Money extras(FleetId fleetId, Reservation rental, String returnBranch, ReturnReport report, Instant returnedAt);
}
