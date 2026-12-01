package com.carrental.fleet.domain.port.outbound;

import com.carrental.fleet.domain.CarId;
import com.carrental.fleet.domain.FleetId;
import java.time.Duration;

public interface CarRelocation {

    Duration estimate(FleetId fleetId, String fromBranch);

    /**
     * Returns once the car is back at its home branch.
     */
    void relocate(FleetId fleetId, CarId carId, String fromBranch);
}
