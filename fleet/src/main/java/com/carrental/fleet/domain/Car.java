package com.carrental.fleet.domain;

import com.carrental.platform.ReservationId;
import java.util.Objects;

/**
 * A car inside a Fleet, with only what the Fleet's rules need. Mileage, fuel, damage and position live in
 * events and projections.
 *
 * @param reservationId the rental that has the car while it is rented or travelling home; null otherwise
 */
public record Car(CarId id, Status status, ReservationId reservationId) {

    public enum Status {
        PARKED,
        RENTED,
        IN_TRANSIT,
        OUT_OF_SERVICE
    }

    public Car {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(status, "status");
    }

    static Car parkedAtHome(CarId id) {
        return new Car(id, Status.PARKED, null);
    }

    public boolean inService() {
        return status != Status.OUT_OF_SERVICE;
    }

    Car parked() {
        return new Car(id, Status.PARKED, null);
    }

    Car rentedFor(ReservationId rental) {
        return new Car(id, Status.RENTED, rental);
    }

    Car inTransit() {
        return new Car(id, Status.IN_TRANSIT, reservationId);
    }

    Car outOfService() {
        return new Car(id, Status.OUT_OF_SERVICE, null);
    }
}
