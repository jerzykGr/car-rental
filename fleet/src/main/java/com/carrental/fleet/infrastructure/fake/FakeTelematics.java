package com.carrental.fleet.infrastructure.fake;

import com.carrental.fleet.domain.CarId;
import com.carrental.fleet.domain.CarPosition;
import com.carrental.fleet.domain.port.outbound.CarLocator;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Stands in for the Telematics Provider: a parked car is at its branch; a rented car is somewhere nearby.
 */
@Component
public class FakeTelematics implements CarLocator {

    private static final CarPosition GDANSK = new CarPosition(54.3520, 18.6466);
    private static final Map<String, CarPosition> BRANCHES = Map.of(
            "GDN", GDANSK,
            "SOP", new CarPosition(54.4416, 18.5601));

    @Override
    public CarPosition positionOf(CarId carId, String homeBranch, boolean rented) {
        CarPosition branch = BRANCHES.getOrDefault(homeBranch, GDANSK);
        if (!rented) {
            return branch;
        }
        double offset = Math.floorMod(carId.value().hashCode(), 100) / 1000.0;
        return new CarPosition(branch.latitude() + offset, branch.longitude() - offset);
    }
}
