package com.carrental.fleet.domain;

import com.carrental.fleet.domain.FleetEvent.CarAddedToFleet;
import com.carrental.fleet.domain.FleetEvent.CarPickedUp;
import com.carrental.fleet.domain.FleetEvent.CarRelocated;
import com.carrental.fleet.domain.FleetEvent.CarRemovedFromFleet;
import com.carrental.fleet.domain.FleetEvent.CarReturned;
import com.carrental.fleet.domain.FleetEvent.CarReturnedToService;
import com.carrental.fleet.domain.FleetEvent.CarTakenOutOfService;
import com.carrental.fleet.domain.FleetEvent.DamageReported;
import com.carrental.fleet.domain.FleetEvent.RentalOverdue;
import com.carrental.fleet.domain.FleetEvent.ReservationAtRisk;
import com.carrental.fleet.domain.FleetEvent.ReservationCancelled;
import com.carrental.fleet.domain.FleetEvent.ReservationChanged;
import com.carrental.fleet.domain.FleetEvent.ReservationMarkedNoShow;
import com.carrental.fleet.domain.FleetEvent.ReservationPlaced;
import com.carrental.fleet.domain.FleetEvent.ReservationRiskCleared;
import com.carrental.fleet.domain.FleetEvent.ReservationTransferredIn;
import com.carrental.fleet.domain.FleetEvent.ReservationTransferredOut;
import com.carrental.fleet.domain.Reservation.Status;
import com.carrental.platform.CustomerId;
import com.carrental.platform.Money;
import com.carrental.platform.NotFound;
import com.carrental.platform.ReservationId;
import com.carrental.platform.RuleViolation;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The cars of one car type at one branch and the reservations that hold them. It is the consistency boundary
 * for the availability rule: at every instant the reservations holding a car never outnumber the cars in
 * service, except reservations marked At Risk.
 *
 * <p>Event-sourced: every command checks its rule, raises events and applies them to its own state.
 * Not thread-safe; the store loads one instance per command under the Fleet's lock.
 */
public final class Fleet {

    private static final Comparator<Reservation> ADMISSION_ORDER = Comparator
            .comparing((Reservation reservation) -> !reservation.holdsCar())
            .thenComparing(Reservation::atRisk)
            .thenComparingLong(Reservation::sequence);

    private final FleetId id;
    private final RentalRules rules;
    private final Map<CarId, Car> cars = new LinkedHashMap<>();
    private final Map<ReservationId, Reservation> reservations = new LinkedHashMap<>();
    private final List<FleetEvent> pendingEvents = new ArrayList<>();
    private long version;
    private long lastSequence;

    private Fleet(FleetId id, RentalRules rules) {
        this.id = Objects.requireNonNull(id, "id");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    public static Fleet empty(FleetId id, RentalRules rules) {
        return new Fleet(id, rules);
    }

    public static Fleet restore(FleetId id, RentalRules rules, FleetSnapshot snapshot) {
        Fleet fleet = new Fleet(id, rules);
        snapshot.cars().forEach(car -> fleet.cars.put(car.id(), car));
        snapshot.reservations().forEach(reservation -> fleet.reservations.put(reservation.id(), reservation));
        fleet.version = snapshot.version();
        fleet.lastSequence = snapshot.lastSequence();
        return fleet;
    }

    public Fleet replay(List<FleetEvent> history) {
        history.forEach(this::apply);
        return this;
    }

    public FleetSnapshot snapshot() {
        return new FleetSnapshot(version, lastSequence, List.copyOf(cars.values()), List.copyOf(reservations.values()));
    }

    public FleetId id() {
        return id;
    }

    /**
     * Number of events applied, including events raised by the current command.
     */
    public long version() {
        return version;
    }

    public List<FleetEvent> pendingEvents() {
        return List.copyOf(pendingEvents);
    }

    public int carsInService() {
        return (int) cars.values().stream().filter(Car::inService).count();
    }

    public Optional<Car> car(CarId carId) {
        return Optional.ofNullable(cars.get(carId));
    }

    public Reservation reservation(ReservationId reservationId) {
        Reservation reservation = reservations.get(reservationId);
        if (Objects.isNull(reservation)) {
            throw new RuleViolation("Reservation %s is not open in fleet %s".formatted(reservationId, id));
        }
        return reservation;
    }

    /**
     * The reservation, when the requester may still change, transfer or cancel it: it is theirs, not picked up,
     * and its start has not passed.
     */
    public Reservation changeableReservation(ReservationId reservationId, Requester requester, Instant now) {
        Reservation reservation = reservation(reservationId);
        if (!requester.mayActOn(reservation)) {
            throw new RuleViolation("Reservation %s belongs to another customer".formatted(reservationId));
        }
        if (reservation.status() != Status.PLACED) {
            throw new RuleViolation("Reservation %s is already picked up".formatted(reservationId));
        }
        if (!now.isBefore(reservation.terms().period().start()) && !requester.mayActAfterStart()) {
            throw new RuleViolation("Reservation %s has started and can no longer be changed or cancelled"
                    .formatted(reservationId));
        }
        return reservation;
    }

    public Reservation rental(ReservationId reservationId) {
        Reservation reservation = reservation(reservationId);
        if (reservation.status() != Status.PICKED_UP) {
            throw new RuleViolation("Reservation %s has no car picked up".formatted(reservationId));
        }
        return reservation;
    }

    public void addCar(CarId carId, Instant now) {
        if (cars.containsKey(carId)) {
            throw new RuleViolation("Car %s is already in fleet %s".formatted(carId, id));
        }
        raise(new CarAddedToFleet(carId, now));
        rebalance(now);
    }

    public void takeCarOutOfService(CarId carId, Instant now) {
        requireStatus(existingCar(carId), Car.Status.PARKED);
        raise(new CarTakenOutOfService(carId, now));
        rebalance(now);
    }

    public void returnCarToService(CarId carId, Instant now) {
        requireStatus(existingCar(carId), Car.Status.OUT_OF_SERVICE);
        raise(new CarReturnedToService(carId, now));
        rebalance(now);
    }

    public void removeCar(CarId carId, Instant now) {
        Car car = existingCar(carId);
        if (car.status() != Car.Status.PARKED && car.status() != Car.Status.OUT_OF_SERVICE) {
            throw new RuleViolation("Car %s is %s and cannot leave the fleet".formatted(carId, car.status()));
        }
        raise(new CarRemovedFromFleet(carId, now));
        rebalance(now);
    }

    public void place(ReservationId reservationId, CustomerId customerId, ReservationTerms terms, boolean prepaid,
                      Instant now) {
        requireNew(reservationId);
        requireFits(terms.hold(), reservationId, now);
        raise(new ReservationPlaced(reservationId, customerId, terms, prepaid, lastSequence + 1, now));
    }

    public void change(ReservationId reservationId, Requester requester, ReservationTerms terms, Instant now) {
        Reservation reservation = changeableReservation(reservationId, requester, now);
        requireFits(terms.hold(), reservationId, now);
        raise(new ReservationChanged(reservationId, reservation.customerId(), terms, now));
        rebalance(now);
    }

    /**
     * Accepts a reservation moving here from another Fleet. It counts as the most recently placed reservation.
     */
    public void transferIn(ReservationId reservationId, CustomerId customerId, FleetId from, ReservationTerms terms,
                           boolean prepaid, Instant now) {
        requireNew(reservationId);
        requireFits(terms.hold(), reservationId, now);
        raise(new ReservationTransferredIn(reservationId, customerId, from, terms, prepaid, lastSequence + 1, now));
    }

    public void releaseTransferred(ReservationId reservationId, FleetId to, Instant now) {
        Reservation reservation = changeableReservation(reservationId, Requester.platform(), now);
        raise(new ReservationTransferredOut(reservationId, reservation.customerId(), to, now));
        rebalance(now);
    }

    public void cancel(ReservationId reservationId, Requester requester, CancellationReason reason, Instant now) {
        Reservation reservation = changeableReservation(reservationId, requester, now);
        raise(new ReservationCancelled(reservationId, reservation.customerId(), reason, now));
        rebalance(now);
    }

    public void markNoShow(ReservationId reservationId, Instant now) {
        Reservation reservation = reservation(reservationId);
        if (reservation.status() != Status.PLACED) {
            throw new RuleViolation("Reservation %s is already picked up".formatted(reservationId));
        }
        Instant noShowAt = rules.noShowAt(reservation.terms().period());
        if (now.isBefore(noShowAt)) {
            throw new RuleViolation("Reservation %s can be marked as a no-show from %s".formatted(reservationId, noShowAt));
        }
        raise(new ReservationMarkedNoShow(reservationId, reservation.customerId(), now));
        rebalance(now);
    }

    /**
     * Hands a parked car over. A pickup before the start would hold a car the Fleet never checked, so an early
     * customer needs the start changed first.
     */
    public void pickUp(ReservationId reservationId, CarId carId, Instant now) {
        Reservation reservation = reservation(reservationId);
        if (reservation.status() != Status.PLACED) {
            throw new RuleViolation("Reservation %s is already picked up".formatted(reservationId));
        }
        if (now.isBefore(reservation.terms().period().start())) {
            throw new RuleViolation("Reservation %s starts at %s; change its start to hand the car over earlier"
                    .formatted(reservationId, reservation.terms().period().start()));
        }
        Car car = existingCar(carId);
        if (car.status() != Car.Status.PARKED) {
            throw new RuleViolation("Car %s is %s, not parked at the branch".formatted(carId, car.status()));
        }
        raise(new CarPickedUp(reservationId, reservation.customerId(), carId, now));
        rebalance(now);
    }

    public void markOverdue(ReservationId reservationId, Instant now) {
        Reservation rental = rental(reservationId);
        if (rental.overdue()) {
            throw new RuleViolation("Rental %s is already overdue".formatted(reservationId));
        }
        if (now.isBefore(rental.terms().period().end())) {
            throw new RuleViolation("Rental %s is due at %s".formatted(reservationId, rental.terms().period().end()));
        }
        raise(new RentalOverdue(reservationId, rental.customerId(), rental.carId(), now));
        rebalance(now);
    }

    /**
     * Takes a car back. A car returned at another branch keeps its hold until it is expected home.
     *
     * @param extras         Return Charges extras priced outside the Fleet's lock
     * @param relocationTime expected travel time home; ignored for a return at the home branch
     */
    public void returnCar(ReservationId reservationId, String returnBranch, ReturnReport report, Money extras,
                          Duration relocationTime, Instant now) {
        Reservation rental = rental(reservationId);
        Instant holdEndsAt = id.isOneWayTo(returnBranch) ? now.plus(relocationTime) : now;
        raise(new CarReturned(reservationId, rental.customerId(), rental.carId(), returnBranch, report,
                rental.terms().quote(), extras, holdEndsAt, now));
        if (report.hasDamage()) {
            raise(new DamageReported(reservationId, rental.customerId(), rental.carId(), report.damage(), now));
        }
        rebalance(now);
    }

    public void relocate(CarId carId, Instant now) {
        requireStatus(existingCar(carId), Car.Status.IN_TRANSIT);
        raise(new CarRelocated(carId, now));
        rebalance(now);
    }

    private void requireNew(ReservationId reservationId) {
        if (reservations.containsKey(reservationId)) {
            throw new RuleViolation("Reservation %s already exists in fleet %s".formatted(reservationId, id));
        }
    }

    private void requireFits(Period hold, ReservationId excluded, Instant now) {
        Optional<Period> ahead = hold.from(now);
        if (ahead.isEmpty()) {
            return;
        }
        List<Period> others = reservations.values().stream()
                .filter(reservation -> !reservation.id().equals(excluded) && !reservation.atRisk())
                .flatMap(reservation -> reservation.remainingHold(now, rules).stream())
                .toList();
        if (new HoldTimeline(others).peakWithin(ahead.get()) >= carsInService()) {
            throw new RuleViolation("No %s is free at %s for the whole period".formatted(id.carType(), id.branch()));
        }
    }

    /**
     * Admits holds in order (rentals with a car first, then by placement) while they fit the cars in service.
     * A hold that no longer fits goes At Risk; an At Risk hold that fits again is cleared.
     */
    private void rebalance(Instant now) {
        int capacity = carsInService();
        List<Period> admitted = new ArrayList<>();
        List<Reservation> candidates = reservations.values().stream().sorted(ADMISSION_ORDER).toList();
        for (Reservation reservation : candidates) {
            Optional<Period> hold = reservation.remainingHold(now, rules);
            if (hold.isEmpty()) {
                continue;
            }
            boolean fits = reservation.holdsCar() || new HoldTimeline(admitted).peakWithin(hold.get()) < capacity;
            if (fits) {
                admitted.add(hold.get());
            }
            if (fits && reservation.atRisk()) {
                raise(new ReservationRiskCleared(reservation.id(), reservation.customerId(), now));
            } else if (!fits && !reservation.atRisk()) {
                raise(new ReservationAtRisk(reservation.id(), reservation.customerId(), now));
            }
        }
    }

    private Car existingCar(CarId carId) {
        return car(carId).orElseThrow(() -> new NotFound("Car %s is not in fleet %s".formatted(carId, id)));
    }

    private static void requireStatus(Car car, Car.Status expected) {
        if (car.status() != expected) {
            throw new RuleViolation("Car %s is %s, expected %s".formatted(car.id(), car.status(), expected));
        }
    }

    private void raise(FleetEvent event) {
        apply(event);
        pendingEvents.add(event);
    }

    private void apply(FleetEvent event) {
        switch (event) {
            case CarAddedToFleet added -> cars.put(added.carId(), Car.parkedAtHome(added.carId()));
            case CarTakenOutOfService taken -> cars.computeIfPresent(taken.carId(), (carId, car) -> car.outOfService());
            case CarReturnedToService back -> cars.computeIfPresent(back.carId(), (carId, car) -> car.parked());
            case CarRemovedFromFleet removed -> cars.remove(removed.carId());
            case CarRelocated relocated -> {
                Car car = cars.get(relocated.carId());
                if (Objects.nonNull(car) && Objects.nonNull(car.reservationId())) {
                    reservations.remove(car.reservationId());
                }
                cars.computeIfPresent(relocated.carId(), (carId, current) -> current.parked());
            }
            case ReservationPlaced placed -> admit(Reservation.placed(placed.reservationId(), placed.customerId(),
                    placed.terms(), placed.prepaid(), placed.sequence()));
            case ReservationTransferredIn moved -> admit(Reservation.placed(moved.reservationId(), moved.customerId(),
                    moved.terms(), moved.prepaid(), moved.sequence()));
            case ReservationChanged changed ->
                    reservations.computeIfPresent(changed.reservationId(), (key, current) -> current.withTerms(changed.terms()));
            case ReservationTransferredOut out -> reservations.remove(out.reservationId());
            case ReservationCancelled cancelled -> reservations.remove(cancelled.reservationId());
            case ReservationMarkedNoShow noShow -> reservations.remove(noShow.reservationId());
            case ReservationAtRisk atRisk ->
                    reservations.computeIfPresent(atRisk.reservationId(), (key, current) -> current.withAtRisk(true));
            case ReservationRiskCleared cleared ->
                    reservations.computeIfPresent(cleared.reservationId(), (key, current) -> current.withAtRisk(false));
            case CarPickedUp pickedUp -> {
                reservations.computeIfPresent(pickedUp.reservationId(), (key, current) -> current.pickedUp(pickedUp.carId()));
                cars.computeIfPresent(pickedUp.carId(), (key, car) -> car.rentedFor(pickedUp.reservationId()));
            }
            case RentalOverdue overdue ->
                    reservations.computeIfPresent(overdue.reservationId(), (key, current) -> current.markedOverdue());
            case CarReturned returned -> {
                if (id.isOneWayTo(returned.returnBranch())) {
                    reservations.computeIfPresent(returned.reservationId(),
                            (key, current) -> current.returnedWithHoldUntil(returned.holdEndsAt()));
                    cars.computeIfPresent(returned.carId(), (key, car) -> car.inTransit());
                } else {
                    reservations.remove(returned.reservationId());
                    cars.computeIfPresent(returned.carId(), (key, car) -> car.parked());
                }
            }
            case DamageReported ignored -> {
                // Damage changes no rule here; staff decide whether the car leaves service.
            }
        }
        version++;
    }

    private void admit(Reservation reservation) {
        reservations.put(reservation.id(), reservation);
        lastSequence = Math.max(lastSequence, reservation.sequence());
    }
}
