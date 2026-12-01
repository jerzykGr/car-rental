package com.carrental.fleet.domain.port.inbound;

import com.carrental.fleet.domain.CarId;
import com.carrental.platform.ReservationId;
import java.util.Objects;

/**
 * Staff hand a parked, in-service car of the Fleet to the customer, from the reservation's start on.
 */
public interface PickUpCar {

    void pickUp(Command command);

    record Command(ReservationId reservationId, CarId carId) {

        public Command {
            Objects.requireNonNull(reservationId, "reservationId");
            Objects.requireNonNull(carId, "carId");
        }
    }
}
