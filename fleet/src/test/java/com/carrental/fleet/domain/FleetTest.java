package com.carrental.fleet.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.carrental.fleet.domain.FleetEvent.RentalOverdue;
import com.carrental.fleet.domain.FleetEvent.ReservationAtRisk;
import com.carrental.fleet.domain.FleetEvent.ReservationPlaced;
import com.carrental.fleet.domain.FleetEvent.ReservationRiskCleared;
import com.carrental.platform.CustomerId;
import com.carrental.platform.Money;
import com.carrental.platform.ReservationId;
import com.carrental.platform.RuleViolation;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

class FleetTest {

    private static final ZoneId WARSAW = ZoneId.of("Europe/Warsaw");
    private static final RentalRules RULES = new RentalRules(Duration.ofHours(2), Duration.ofHours(24), 30, 365);
    private static final Instant NOW = at(LocalDateTime.of(2026, 3, 1, 9, 0));
    private static final LocalDateTime MONDAY_10_00 = LocalDateTime.of(2026, 3, 2, 10, 0);
    private static final CustomerId ALICE = new CustomerId("alice");
    private static final CustomerId BOB = new CustomerId("bob");
    private static final Quote FREE = new Quote(Money.ZERO, Money.ZERO, Money.ZERO);

    @Test
    void placesAReservationForACarTypeAtTheDesiredDateAndTimeForTheGivenNumberOfDays() {
        Fleet suvs = fleetWithCars("SUV", 1);

        ReservationId reservationId = place(suvs, ALICE, MONDAY_10_00, 3);

        Period period = suvs.reservation(reservationId).terms().period();
        assertThat(period.start()).isEqualTo(at(MONDAY_10_00));
        assertThat(period.end()).isEqualTo(at(MONDAY_10_00.plusDays(3)));
        assertThat(events(suvs, ReservationPlaced.class)).singleElement()
                .extracting(ReservationPlaced::customerId).isEqualTo(ALICE);
    }

    @Test
    void rejectsAReservationWhenEveryCarOfTheTypeIsHeld() {
        Fleet suvs = fleetWithCars("SUV", 2);
        place(suvs, ALICE, MONDAY_10_00, 3);
        place(suvs, BOB, MONDAY_10_00.plusDays(1), 3);

        assertThatThrownBy(() -> place(suvs, ALICE, MONDAY_10_00.plusDays(2), 1))
                .isInstanceOf(RuleViolation.class)
                .hasMessageContaining("No SUV is free");
    }

    @Test
    void acceptsAReservationThatStartsWhenTheOnlyCarComesBack() {
        Fleet vans = fleetWithCars("VAN", 1);
        place(vans, ALICE, MONDAY_10_00, 3);

        assertThatThrownBy(() -> place(vans, BOB, MONDAY_10_00.plusDays(3).minusHours(1), 2))
                .isInstanceOf(RuleViolation.class);
        assertThatCode(() -> place(vans, BOB, MONDAY_10_00.plusDays(3), 2)).doesNotThrowAnyException();
    }

    @Test
    void eachOfTheThreeCarTypesHasItsOwnLimitedFleet() {
        Fleet sedans = fleetWithCars("SEDAN", 1);
        Fleet suvs = fleetWithCars("SUV", 1);
        Fleet vans = fleetWithCars("VAN", 1);
        place(sedans, ALICE, MONDAY_10_00, 2);

        assertThatThrownBy(() -> place(sedans, BOB, MONDAY_10_00, 2)).isInstanceOf(RuleViolation.class);
        assertThatCode(() -> place(suvs, BOB, MONDAY_10_00, 2)).doesNotThrowAnyException();
        assertThatCode(() -> place(vans, BOB, MONDAY_10_00, 2)).doesNotThrowAnyException();
    }

    @Test
    void cancellingAReservationFreesItsCar() {
        Fleet suvs = fleetWithCars("SUV", 1);
        ReservationId first = place(suvs, ALICE, MONDAY_10_00, 3);

        suvs.cancel(first, new Requester.Customer(ALICE), CancellationReason.BY_CUSTOMER, NOW);

        assertThatCode(() -> place(suvs, BOB, MONDAY_10_00, 3)).doesNotThrowAnyException();
    }

    @Test
    void aCustomerChangesOnlyTheirOwnReservationAndOnlyBeforeItStarts() {
        Fleet suvs = fleetWithCars("SUV", 1);
        ReservationId reservationId = place(suvs, ALICE, MONDAY_10_00, 3);
        ReservationTerms fourDays = terms(MONDAY_10_00, 4);

        assertThatThrownBy(() -> suvs.change(reservationId, new Requester.Customer(BOB), fourDays, NOW))
                .hasMessageContaining("another customer");
        assertThatThrownBy(() -> suvs.change(reservationId, new Requester.Customer(ALICE), fourDays, at(MONDAY_10_00)))
                .hasMessageContaining("has started");

        suvs.change(reservationId, new Requester.Customer(ALICE), fourDays, NOW);

        assertThat(suvs.reservation(reservationId).terms().period().end()).isEqualTo(at(MONDAY_10_00.plusDays(4)));
    }

    @Test
    void aCarIsHandedOverOnlyFromTheStartAndARentedCarCannotLeaveService() {
        Fleet suvs = fleetWithCars("SUV", 1);
        ReservationId reservationId = place(suvs, ALICE, MONDAY_10_00, 3);
        CarId car = new CarId("SUV-1");

        assertThatThrownBy(() -> suvs.pickUp(reservationId, car, at(MONDAY_10_00.minusMinutes(30))))
                .hasMessageContaining("change its start");

        suvs.pickUp(reservationId, car, at(MONDAY_10_00));

        assertThat(suvs.car(car)).get().extracting(Car::status).isEqualTo(Car.Status.RENTED);
        assertThatThrownBy(() -> suvs.takeCarOutOfService(car, at(MONDAY_10_00))).isInstanceOf(RuleViolation.class);
    }

    @Test
    void anEarlyReturnFreesTheCarFromTheReturnOn() {
        Fleet suvs = fleetWithCars("SUV", 1);
        ReservationId rental = place(suvs, ALICE, MONDAY_10_00, 4);
        suvs.pickUp(rental, new CarId("SUV-1"), at(MONDAY_10_00));

        suvs.returnCar(rental, "GDN", new ReturnReport(120, 0, ""), Money.ZERO, Duration.ZERO, at(MONDAY_10_00.plusDays(2)));

        assertThatCode(() -> place(suvs, BOB, MONDAY_10_00.plusDays(2), 1)).doesNotThrowAnyException();
    }

    @Test
    void takingACarOutOfServicePutsTheMostRecentlyPlacedReservationAtRiskAndReturningTheCarClearsIt() {
        Fleet suvs = fleetWithCars("SUV", 2);
        ReservationId first = place(suvs, ALICE, MONDAY_10_00, 2);
        ReservationId second = place(suvs, BOB, MONDAY_10_00, 2);

        suvs.takeCarOutOfService(new CarId("SUV-2"), NOW);

        assertThat(events(suvs, ReservationAtRisk.class)).extracting(ReservationAtRisk::reservationId).containsExactly(second);
        assertThat(suvs.reservation(first).atRisk()).isFalse();

        suvs.returnCarToService(new CarId("SUV-2"), NOW);

        assertThat(events(suvs, ReservationRiskCleared.class)).extracting(ReservationRiskCleared::reservationId)
                .containsExactly(second);
    }

    @Test
    void anOverdueRentalPutsTheNextReservationForItsCarAtRisk() {
        Fleet suvs = fleetWithCars("SUV", 1);
        ReservationId rental = place(suvs, ALICE, MONDAY_10_00, 1);
        ReservationId next = place(suvs, BOB, MONDAY_10_00.plusDays(1).plusHours(2), 2);
        suvs.pickUp(rental, new CarId("SUV-1"), at(MONDAY_10_00));

        suvs.markOverdue(rental, at(MONDAY_10_00.plusDays(1)));

        assertThat(events(suvs, RentalOverdue.class)).hasSize(1);
        assertThat(suvs.reservation(next).atRisk()).isTrue();
    }

    @Test
    void aReservationBecomesANoShowOnlyAfterTheGracePeriodAndThenFreesItsCar() {
        Fleet suvs = fleetWithCars("SUV", 1);
        ReservationId reservationId = place(suvs, ALICE, MONDAY_10_00, 2);

        assertThatThrownBy(() -> suvs.markNoShow(reservationId, at(MONDAY_10_00.plusHours(1)))).isInstanceOf(RuleViolation.class);

        suvs.markNoShow(reservationId, at(MONDAY_10_00.plusHours(2)));

        assertThatCode(() -> place(suvs, BOB, MONDAY_10_00.plusDays(1), 1)).doesNotThrowAnyException();
    }

    @Test
    void replayingItsEventsRebuildsTheSameFleet() {
        Fleet suvs = fleetWithCars("SUV", 2);
        ReservationId rental = place(suvs, ALICE, MONDAY_10_00, 2);
        place(suvs, BOB, MONDAY_10_00, 2);
        suvs.pickUp(rental, new CarId("SUV-1"), at(MONDAY_10_00));

        Fleet replayed = Fleet.empty(suvs.id(), RULES).replay(suvs.pendingEvents());

        assertThat(replayed.snapshot()).isEqualTo(suvs.snapshot());
    }

    private static Fleet fleetWithCars(String carType, int cars) {
        Fleet fleet = Fleet.empty(new FleetId("GDN", carType), RULES);
        for (int number = 1; number <= cars; number++) {
            fleet.addCar(new CarId(carType + "-" + number), NOW);
        }
        return fleet;
    }

    private static ReservationId place(Fleet fleet, CustomerId customer, LocalDateTime start, int days) {
        ReservationId reservationId = ReservationId.newId();
        fleet.place(reservationId, customer, terms(start, days), false, NOW);
        return reservationId;
    }

    private static ReservationTerms terms(LocalDateTime start, int days) {
        return new ReservationTerms(RULES.periodFor(start, days, WARSAW, NOW), "GDN", Duration.ZERO, false, FREE);
    }

    private static <T extends FleetEvent> List<T> events(Fleet fleet, Class<T> type) {
        return fleet.pendingEvents().stream().filter(type::isInstance).map(type::cast).toList();
    }

    private static Instant at(LocalDateTime local) {
        return local.atZone(WARSAW).toInstant();
    }
}
