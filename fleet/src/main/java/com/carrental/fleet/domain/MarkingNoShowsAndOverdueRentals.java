package com.carrental.fleet.domain;

import com.carrental.fleet.domain.port.inbound.MarkNoShowsAndOverdueRentals;
import com.carrental.fleet.domain.port.outbound.DueReservations;
import com.carrental.fleet.domain.port.outbound.Fleets;
import com.carrental.platform.RuleViolation;
import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Finds candidates in the read models and lets each Fleet decide. The read models lag, so a candidate may no
 * longer be due (for example, its car was picked up a moment ago); its Fleet rejects it and it is skipped.
 */
public class MarkingNoShowsAndOverdueRentals implements MarkNoShowsAndOverdueRentals {

    private static final Logger log = LoggerFactory.getLogger(MarkingNoShowsAndOverdueRentals.class);

    private final Fleets fleets;
    private final DueReservations dueReservations;
    private final RentalRules rules;
    private final Clock clock;

    public MarkingNoShowsAndOverdueRentals(Fleets fleets, DueReservations dueReservations, RentalRules rules, Clock clock) {
        this.fleets = fleets;
        this.dueReservations = dueReservations;
        this.rules = rules;
        this.clock = clock;
    }

    @Override
    public void markNoShowsAndOverdueRentals() {
        Instant now = clock.instant();
        dueReservations.notPickedUpSince(now.minus(rules.gracePeriod())).forEach(reservationId -> skipIfNoLongerDue(
                () -> fleets.change(fleets.fleetOf(reservationId), fleet -> fleet.markNoShow(reservationId, clock.instant()))));
        dueReservations.rentalsEndedBy(now).forEach(reservationId -> skipIfNoLongerDue(
                () -> fleets.change(fleets.fleetOf(reservationId), fleet -> fleet.markOverdue(reservationId, clock.instant()))));
    }

    private static void skipIfNoLongerDue(Runnable change) {
        try {
            change.run();
        } catch (RuleViolation noLongerDue) {
            log.debug("Skipped: {}", noLongerDue.getMessage());
        }
    }
}
