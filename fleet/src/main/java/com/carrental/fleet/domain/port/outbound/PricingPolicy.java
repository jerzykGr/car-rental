package com.carrental.fleet.domain.port.outbound;

import com.carrental.fleet.domain.FleetId;
import com.carrental.fleet.domain.Period;
import com.carrental.platform.Money;

public interface PricingPolicy {

    Money rentalPrice(FleetId fleetId, Period period);
}
