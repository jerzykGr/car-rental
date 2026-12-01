package com.carrental.fleet.infrastructure.readmodel;

import com.carrental.fleet.domain.AvailabilityCalendar;
import com.carrental.fleet.domain.Branch;
import com.carrental.fleet.domain.CarId;
import com.carrental.fleet.domain.FleetEvent;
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
import com.carrental.fleet.domain.FleetId;
import com.carrental.fleet.domain.HoldTimeline;
import com.carrental.fleet.domain.Period;
import com.carrental.fleet.domain.RentalRules;
import com.carrental.fleet.domain.Requester;
import com.carrental.fleet.domain.ReservationTerms;
import com.carrental.fleet.domain.StoredFleetEvent;
import com.carrental.fleet.domain.port.outbound.CarLocator;
import com.carrental.fleet.domain.port.outbound.Catalog;
import com.carrental.fleet.domain.port.outbound.DueReservations;
import com.carrental.platform.CustomerId;
import com.carrental.platform.NotFound;
import com.carrental.platform.ReservationId;
import com.carrental.platform.SerialPerKeyExecutor;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Projects Fleet events into query tables and answers the queries of customers, staff and the scheduler.
 * Events of one Fleet are projected in commit order; the views may lag the Fleets by a few milliseconds.
 */
@Component
public class FleetReadModels implements DueReservations {

    private static final String RESERVATION_COLUMNS = """
            reservation_id, customer_id, branch, car_type, start_at, end_at, hold_end, status, at_risk, overdue,
            return_branch, insured, prepaid, total, car_id""";

    private final JdbcClient jdbc;
    private final Catalog catalog;
    private final CarLocator locator;
    private final RentalRules rules;
    private final SerialPerKeyExecutor executor = new SerialPerKeyExecutor("fleet-read-models");

    public FleetReadModels(JdbcClient jdbc, Catalog catalog, CarLocator locator, RentalRules rules) {
        this.jdbc = jdbc;
        this.catalog = catalog;
        this.locator = locator;
        this.rules = rules;
    }

    @EventListener
    public void on(StoredFleetEvent stored) {
        executor.submit(stored.fleetId(), () -> project(stored));
    }

    public AvailabilityCalendar availability(String branchCode, String carType, LocalDate from, LocalDate to, int days) {
        FleetId fleetId = catalog.fleet(branchCode, carType);
        Branch branch = catalog.branch(fleetId.branch());
        Period range = branch.days(from, to);
        int carsInService = jdbc.sql("""
                        select count(*) from car_view
                        where branch = :branch and car_type = :carType and status in ('PARKED', 'RENTED', 'IN_TRANSIT')""")
                .param("branch", fleetId.branch())
                .param("carType", fleetId.carType())
                .query(Integer.class)
                .single();
        List<Period> holds = jdbc.sql("""
                        select start_at, hold_end from reservation_view
                        where branch = :branch and car_type = :carType and not at_risk and hold_end > :from
                          and status in ('PLACED', 'PICKED_UP', 'RETURNED')""")
                .param("branch", fleetId.branch())
                .param("carType", fleetId.carType())
                .param("from", range.start())
                .query((rs, row) -> new Period(rs.getObject("start_at", Instant.class), rs.getObject("hold_end", Instant.class)))
                .list();
        return AvailabilityCalendar.of(fleetId.branch(), fleetId.carType(), carsInService, new HoldTimeline(holds), range,
                days, branch.zone());
    }

    /**
     * @throws NotFound also when the reservation belongs to another customer
     */
    public ReservationView reservation(ReservationId reservationId, Requester requester) {
        return jdbc.sql("select " + RESERVATION_COLUMNS + " from reservation_view where reservation_id = :id")
                .param("id", reservationId.value())
                .query(ReservationView.class)
                .optional()
                .filter(view -> requester.mayActFor(new CustomerId(view.customerId())))
                .orElseThrow(() -> new NotFound("Reservation %s does not exist".formatted(reservationId)));
    }

    public List<ReservationView> reservationsOf(CustomerId customerId) {
        return jdbc.sql("select " + RESERVATION_COLUMNS + " from reservation_view where customer_id = :customer order by start_at")
                .param("customer", customerId.value())
                .query(ReservationView.class)
                .list();
    }

    public List<ReservationView> atRiskReservations() {
        return jdbc.sql("select " + RESERVATION_COLUMNS + " from reservation_view where at_risk and status = 'PLACED' order by start_at")
                .query(ReservationView.class)
                .list();
    }

    public PickupsAndReturns pickupsAndReturns(String branchCode, LocalDate date) {
        Branch branch = catalog.branch(branchCode);
        Period day = branch.days(date, date);
        List<ReservationView> pickups = jdbc.sql("select " + RESERVATION_COLUMNS + """
                         from reservation_view
                        where branch = :branch and status = 'PLACED' and start_at >= :from and start_at < :to
                        order by start_at""")
                .param("branch", branch.code())
                .param("from", day.start())
                .param("to", day.end())
                .query(ReservationView.class)
                .list();
        List<ReservationView> returns = jdbc.sql("select " + RESERVATION_COLUMNS + """
                         from reservation_view
                        where return_branch = :branch and status = 'PICKED_UP' and end_at < :to
                        order by end_at""")
                .param("branch", branch.code())
                .param("to", day.end())
                .query(ReservationView.class)
                .list();
        List<CarView> parked = jdbc.sql("select * from car_view where branch = :branch and status = 'PARKED' order by car_type, car_id")
                .param("branch", branch.code())
                .query(CarView.class)
                .list();
        return new PickupsAndReturns(pickups, returns, parked);
    }

    public List<FleetMonitorEntry> fleetMonitor() {
        return jdbc.sql("select * from car_view where status <> 'REMOVED' order by branch, car_type, car_id")
                .query(CarView.class)
                .list()
                .stream()
                .map(car -> FleetMonitorEntry.of(car, locator.positionOf(new CarId(car.carId()), car.branch(), car.isRented())))
                .toList();
    }

    public List<CarHistoryEntry> carHistory(CarId carId) {
        return jdbc.sql("""
                        select car_id, event_type, occurred_at, details from car_history
                        where car_id = :car order by occurred_at, version""")
                .param("car", carId.value())
                .query(CarHistoryEntry.class)
                .list();
    }

    @Override
    public List<ReservationId> notPickedUpSince(Instant cutoff) {
        return jdbc.sql("select reservation_id from reservation_view where status = 'PLACED' and start_at <= :cutoff")
                .param("cutoff", cutoff)
                .query((rs, row) -> new ReservationId(rs.getObject("reservation_id", UUID.class)))
                .list();
    }

    @Override
    public List<ReservationId> rentalsEndedBy(Instant now) {
        return jdbc.sql("select reservation_id from reservation_view where status = 'PICKED_UP' and not overdue and end_at <= :now")
                .param("now", now)
                .query((rs, row) -> new ReservationId(rs.getObject("reservation_id", UUID.class)))
                .list();
    }

    private void project(StoredFleetEvent stored) {
        FleetId fleetId = stored.fleetId();
        switch (stored.event()) {
            case CarAddedToFleet added -> jdbc.sql("""
                            merge into car_view (car_id, branch, car_type, status, damaged, updated_at) key (car_id)
                            values (:car, :branch, :carType, 'PARKED', false, :at)""")
                    .param("car", added.carId().value())
                    .param("branch", fleetId.branch())
                    .param("carType", fleetId.carType())
                    .param("at", added.occurredAt())
                    .update();
            case CarTakenOutOfService taken -> updateCar(taken.carId(), "OUT_OF_SERVICE", taken.occurredAt());
            case CarReturnedToService back -> {
                updateCar(back.carId(), "PARKED", back.occurredAt());
                jdbc.sql("update car_view set damaged = false where car_id = :car").param("car", back.carId().value()).update();
            }
            case CarRemovedFromFleet removed -> updateCar(removed.carId(), "REMOVED", removed.occurredAt());
            case CarRelocated relocated -> updateCar(relocated.carId(), "PARKED", relocated.occurredAt());
            case ReservationPlaced placed -> insertReservation(fleetId, placed.reservationId(), placed.customerId(),
                    placed.terms(), placed.prepaid());
            case ReservationTransferredIn moved -> insertReservation(fleetId, moved.reservationId(), moved.customerId(),
                    moved.terms(), moved.prepaid());
            case ReservationChanged changed -> jdbc.sql("""
                            update reservation_view
                            set start_at = :start, end_at = :end, hold_end = :holdEnd, return_branch = :returnBranch,
                                insured = :insured, total = :total
                            where reservation_id = :id and branch = :branch and car_type = :carType""")
                    .param("start", changed.terms().period().start())
                    .param("end", changed.terms().period().end())
                    .param("holdEnd", changed.terms().holdEnd())
                    .param("returnBranch", changed.terms().returnBranch())
                    .param("insured", changed.terms().insured())
                    .param("total", changed.terms().quote().total().amount())
                    .param("id", changed.reservationId().value())
                    .param("branch", fleetId.branch())
                    .param("carType", fleetId.carType())
                    .update();
            case ReservationTransferredOut out -> updateReservation(fleetId, out.reservationId(), "status = 'TRANSFERRED_OUT'");
            case ReservationCancelled cancelled -> updateReservation(fleetId, cancelled.reservationId(), "status = 'CANCELLED'");
            case ReservationMarkedNoShow noShow -> updateReservation(fleetId, noShow.reservationId(), "status = 'NO_SHOW'");
            case ReservationAtRisk atRisk -> updateReservation(fleetId, atRisk.reservationId(), "at_risk = true");
            case ReservationRiskCleared cleared -> updateReservation(fleetId, cleared.reservationId(), "at_risk = false");
            case CarPickedUp pickedUp -> {
                jdbc.sql("update reservation_view set status = 'PICKED_UP', at_risk = false, car_id = :car where reservation_id = :id")
                        .param("car", pickedUp.carId().value())
                        .param("id", pickedUp.reservationId().value())
                        .update();
                updateCar(pickedUp.carId(), "RENTED", pickedUp.occurredAt());
            }
            case RentalOverdue overdue -> jdbc.sql("""
                            update reservation_view set overdue = true, hold_end = greatest(hold_end, :overdueEnd)
                            where reservation_id = :id""")
                    .param("overdueEnd", rules.overdueHoldEnd(overdue.occurredAt()))
                    .param("id", overdue.reservationId().value())
                    .update();
            case CarReturned returned -> {
                jdbc.sql("update reservation_view set status = 'RETURNED', hold_end = :holdEnd where reservation_id = :id")
                        .param("holdEnd", returned.holdEndsAt())
                        .param("id", returned.reservationId().value())
                        .update();
                updateCar(returned.carId(), fleetId.isOneWayTo(returned.returnBranch()) ? "IN_TRANSIT" : "PARKED",
                        returned.occurredAt());
            }
            case DamageReported damage ->
                    jdbc.sql("update car_view set damaged = true where car_id = :car").param("car", damage.carId().value()).update();
        }
        if (stored.event() instanceof FleetEvent.OfCar carEvent) {
            recordHistory(stored, carEvent);
        }
    }

    private void insertReservation(FleetId fleetId, ReservationId reservationId, CustomerId customerId,
                                   ReservationTerms terms, boolean prepaid) {
        jdbc.sql("merge into reservation_view (" + RESERVATION_COLUMNS + """
                        ) key (reservation_id)
                        values (:id, :customer, :branch, :carType, :start, :end, :holdEnd, 'PLACED', false, false,
                                :returnBranch, :insured, :prepaid, :total, null)""")
                .param("id", reservationId.value())
                .param("customer", customerId.value())
                .param("branch", fleetId.branch())
                .param("carType", fleetId.carType())
                .param("start", terms.period().start())
                .param("end", terms.period().end())
                .param("holdEnd", terms.holdEnd())
                .param("returnBranch", terms.returnBranch())
                .param("insured", terms.insured())
                .param("prepaid", prepaid)
                .param("total", terms.quote().total().amount())
                .update();
    }

    /**
     * Guarded by the Fleet: after a transfer, a late event of the source Fleet must not touch the row the
     * target Fleet now owns.
     */
    private void updateReservation(FleetId fleetId, ReservationId reservationId, String assignment) {
        jdbc.sql("update reservation_view set " + assignment + " where reservation_id = :id and branch = :branch and car_type = :carType")
                .param("id", reservationId.value())
                .param("branch", fleetId.branch())
                .param("carType", fleetId.carType())
                .update();
    }

    private void updateCar(CarId carId, String status, Instant at) {
        jdbc.sql("update car_view set status = :status, updated_at = :at where car_id = :car")
                .param("status", status)
                .param("at", at)
                .param("car", carId.value())
                .update();
    }

    private void recordHistory(StoredFleetEvent stored, FleetEvent.OfCar event) {
        String details = switch (event) {
            case CarPickedUp pickedUp -> "picked up for reservation " + pickedUp.reservationId();
            case CarReturned returned -> "returned at %s after %d km, %d%% fuel missing"
                    .formatted(returned.returnBranch(), returned.report().kilometresDriven(),
                            returned.report().fuelMissingPercent());
            case DamageReported damage -> damage.description();
            case RentalOverdue overdue -> "overdue for reservation " + overdue.reservationId();
            default -> "";
        };
        jdbc.sql("""
                        insert into car_history (fleet_id, version, car_id, event_type, occurred_at, details)
                        values (:fleet, :version, :car, :type, :at, :details)""")
                .param("fleet", stored.fleetId().toString())
                .param("version", stored.version())
                .param("car", event.carId().value())
                .param("type", event.getClass().getSimpleName())
                .param("at", event.occurredAt())
                .param("details", details)
                .update();
    }
}
