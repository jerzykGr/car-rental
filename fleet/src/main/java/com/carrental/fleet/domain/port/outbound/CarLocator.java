package com.carrental.fleet.domain.port.outbound;

import com.carrental.fleet.domain.CarId;
import com.carrental.fleet.domain.CarPosition;

public interface CarLocator {

    CarPosition positionOf(CarId carId, String homeBranch, boolean rented);
}
