package com.carrental.fleet.infrastructure.readmodel;

import com.carrental.fleet.domain.CarPosition;

public record FleetMonitorEntry(String carId, String branch, String carType, String status, boolean damaged,
                                CarPosition position) {

    public static FleetMonitorEntry of(CarView car, CarPosition position) {
        return new FleetMonitorEntry(car.carId(), car.branch(), car.carType(), car.status(), car.damaged(), position);
    }
}
