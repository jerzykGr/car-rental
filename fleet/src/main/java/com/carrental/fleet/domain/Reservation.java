package com.carrental.fleet.domain;

import com.carrental.platform.CustomerId;
import com.carrental.platform.ReservationId;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * A reservation inside its Fleet while it still holds a car. Cancelled, no-show, transferred-out and
 * finished reservations leave the Fleet's state; their history stays in the events.
 *
 * @param sequence    placement order inside the Fleet; the most recently placed reservation goes At Risk first
 * @param carId       the car handed over at pickup; null before
 * @param holdEndsAt  set at return when the car travels back to its home branch; null otherwise
 */
public record Reservation(ReservationId id, CustomerId customerId, ReservationTerms terms, boolean prepaid, long sequence,
                          Status status, CarId carId, boolean atRisk, boolean overdue, Instant holdEndsAt) {

    public enum Status {
        PLACED,
        PICKED_UP,
        RETURNED
    }

    public Reservation {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(terms, "terms");
        Objects.requireNonNull(status, "status");
    }

    static Reservation placed(ReservationId id, CustomerId customerId, ReservationTerms terms, boolean prepaid, long sequence) {
        return new Reservation(id, customerId, terms, prepaid, sequence, Status.PLACED, null, false, false, null);
    }

    /**
     * The part of this reservation's hold still ahead of {@code now}. An overdue rental holds its car until
     * {@code now} plus the overdue buffer, because its return time is unknown.
     */
    public Optional<Period> remainingHold(Instant now, RentalRules rules) {
        Instant end = switch (status) {
            case PLACED -> terms.holdEnd();
            case PICKED_UP -> overdue
                    ? latest(terms.period().end(), rules.overdueHoldEnd(now)).plus(terms.relocationTime())
                    : terms.holdEnd();
            case RETURNED -> holdEndsAt;
        };
        return terms.period().endingAt(end).flatMap(hold -> hold.from(now));
    }

    /**
     * A reservation whose customer has the car cannot be put At Risk: the car is physically taken.
     */
    public boolean holdsCar() {
        return status != Status.PLACED;
    }

    Reservation withTerms(ReservationTerms newTerms) {
        return new Reservation(id, customerId, newTerms, prepaid, sequence, status, carId, atRisk, overdue, holdEndsAt);
    }

    Reservation withAtRisk(boolean newAtRisk) {
        return new Reservation(id, customerId, terms, prepaid, sequence, status, carId, newAtRisk, overdue, holdEndsAt);
    }

    Reservation pickedUp(CarId car) {
        return new Reservation(id, customerId, terms, prepaid, sequence, Status.PICKED_UP, car, false, false, null);
    }

    Reservation markedOverdue() {
        return new Reservation(id, customerId, terms, prepaid, sequence, status, carId, atRisk, true, holdEndsAt);
    }

    Reservation returnedWithHoldUntil(Instant newHoldEnd) {
        return new Reservation(id, customerId, terms, prepaid, sequence, Status.RETURNED, carId, false, overdue, newHoldEnd);
    }

    private static Instant latest(Instant first, Instant second) {
        return first.isAfter(second) ? first : second;
    }
}
