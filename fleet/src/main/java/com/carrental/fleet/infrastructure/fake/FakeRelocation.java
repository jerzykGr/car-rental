package com.carrental.fleet.infrastructure.fake;

import com.carrental.fleet.domain.CarId;
import com.carrental.fleet.domain.FleetId;
import com.carrental.fleet.domain.port.outbound.CarRelocation;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Stands in for the Relocation Service: every car is home at once.
 */
@Component
public class FakeRelocation implements CarRelocation {

    private static final Logger log = LoggerFactory.getLogger(FakeRelocation.class);

    @Override
    public Duration estimate(FleetId fleetId, String fromBranch) {
        return Duration.ZERO;
    }

    @Override
    public void relocate(FleetId fleetId, CarId carId, String fromBranch) {
        log.info("Relocated car {} from {} to {}", carId, fromBranch, fleetId.branch());
    }
}
