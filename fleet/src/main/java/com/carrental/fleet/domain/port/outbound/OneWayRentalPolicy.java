package com.carrental.fleet.domain.port.outbound;

import com.carrental.fleet.domain.FleetId;
import com.carrental.platform.Money;
import java.util.Optional;

public interface OneWayRentalPolicy {

    /**
     * The drop-off fee for returning a car of this Fleet at another branch; empty when that is not allowed.
     */
    Optional<Money> dropOffFee(FleetId fleetId, String returnBranch);
}
