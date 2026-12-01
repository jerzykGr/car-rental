package com.carrental.fleet.domain.port.outbound;

import com.carrental.fleet.domain.Fleet;
import com.carrental.fleet.domain.FleetId;
import com.carrental.platform.ReservationId;
import java.util.function.Consumer;

/**
 * The stored Fleets. {@link #change} is the only way to modify one: it runs the command under the Fleet's
 * lock in one transaction and publishes the new events after commit, in commit order.
 */
public interface Fleets {

    /**
     * The current state without a lock, for decisions made outside it (pricing, read-only checks).
     */
    Fleet read(FleetId fleetId);

    void change(FleetId fleetId, Consumer<Fleet> command);

    FleetId fleetOf(ReservationId reservationId);
}
