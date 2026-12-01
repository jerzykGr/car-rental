package com.carrental.fleet.domain;

import java.util.List;

public record FleetSnapshot(long version, long lastSequence, List<Car> cars, List<Reservation> reservations) {

    public FleetSnapshot {
        cars = List.copyOf(cars);
        reservations = List.copyOf(reservations);
    }
}
