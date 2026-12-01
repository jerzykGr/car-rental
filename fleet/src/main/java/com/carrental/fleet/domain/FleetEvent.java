package com.carrental.fleet.domain;

import com.carrental.platform.CustomerId;
import com.carrental.platform.Money;
import com.carrental.platform.ReservationId;
import java.time.Instant;

/**
 * Everything that happens to a Fleet. The Fleet's event stream is its only stored state; other contexts read
 * these events as Fleet Operations' published language.
 */
public sealed interface FleetEvent {

    Instant occurredAt();

    sealed interface OfReservation extends FleetEvent {

        ReservationId reservationId();

        CustomerId customerId();
    }

    sealed interface OfCar extends FleetEvent {

        CarId carId();
    }

    record CarAddedToFleet(CarId carId, Instant occurredAt) implements OfCar {
    }

    record CarTakenOutOfService(CarId carId, Instant occurredAt) implements OfCar {
    }

    record CarReturnedToService(CarId carId, Instant occurredAt) implements OfCar {
    }

    record CarRemovedFromFleet(CarId carId, Instant occurredAt) implements OfCar {
    }

    record CarRelocated(CarId carId, Instant occurredAt) implements OfCar {
    }

    record ReservationPlaced(ReservationId reservationId, CustomerId customerId, ReservationTerms terms, boolean prepaid,
                             long sequence, Instant occurredAt) implements OfReservation {
    }

    record ReservationChanged(ReservationId reservationId, CustomerId customerId, ReservationTerms terms,
                              Instant occurredAt) implements OfReservation {
    }

    record ReservationTransferredIn(ReservationId reservationId, CustomerId customerId, FleetId from,
                                    ReservationTerms terms, boolean prepaid, long sequence,
                                    Instant occurredAt) implements OfReservation {
    }

    record ReservationTransferredOut(ReservationId reservationId, CustomerId customerId, FleetId to,
                                     Instant occurredAt) implements OfReservation {
    }

    record ReservationCancelled(ReservationId reservationId, CustomerId customerId, CancellationReason reason,
                                Instant occurredAt) implements OfReservation {
    }

    record ReservationMarkedNoShow(ReservationId reservationId, CustomerId customerId,
                                   Instant occurredAt) implements OfReservation {
    }

    record ReservationAtRisk(ReservationId reservationId, CustomerId customerId,
                             Instant occurredAt) implements OfReservation {
    }

    record ReservationRiskCleared(ReservationId reservationId, CustomerId customerId,
                                  Instant occurredAt) implements OfReservation {
    }

    record CarPickedUp(ReservationId reservationId, CustomerId customerId, CarId carId,
                       Instant occurredAt) implements OfReservation, OfCar {
    }

    record RentalOverdue(ReservationId reservationId, CustomerId customerId, CarId carId,
                         Instant occurredAt) implements OfReservation, OfCar {
    }

    /**
     * @param quote      the reservation's agreed price
     * @param extras     late return, fuel, mileage and damage, priced through ReturnChargesPolicy
     * @param holdEndsAt when the car is back at its home branch; equals {@code occurredAt} for a round trip
     */
    record CarReturned(ReservationId reservationId, CustomerId customerId, CarId carId, String returnBranch,
                       ReturnReport report, Quote quote, Money extras, Instant holdEndsAt,
                       Instant occurredAt) implements OfReservation, OfCar {
    }

    record DamageReported(ReservationId reservationId, CustomerId customerId, CarId carId, String description,
                          Instant occurredAt) implements OfReservation, OfCar {
    }
}
