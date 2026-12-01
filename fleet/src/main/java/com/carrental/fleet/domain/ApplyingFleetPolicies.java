package com.carrental.fleet.domain;

import com.carrental.fleet.domain.FleetEvent.CarReturned;
import com.carrental.fleet.domain.FleetEvent.ReservationTransferredIn;
import com.carrental.fleet.domain.port.inbound.ApplyFleetPolicies;
import com.carrental.fleet.domain.port.outbound.CarRelocation;
import com.carrental.fleet.domain.port.outbound.Fleets;
import com.carrental.platform.ReservationId;
import com.carrental.platform.RuleViolation;
import java.time.Clock;

/**
 * Home Branch Policy: a car returned at another branch is relocated to its home branch.
 * Transfer Policy: a reservation accepted by another Fleet is released in the Fleet it came from.
 */
public class ApplyingFleetPolicies implements ApplyFleetPolicies {

    private final Fleets fleets;
    private final CarRelocation relocation;
    private final Clock clock;

    public ApplyingFleetPolicies(Fleets fleets, CarRelocation relocation, Clock clock) {
        this.fleets = fleets;
        this.relocation = relocation;
        this.clock = clock;
    }

    @Override
    public void applyPolicies(StoredFleetEvent stored) {
        switch (stored.event()) {
            case CarReturned returned when stored.fleetId().isOneWayTo(returned.returnBranch()) ->
                    relocate(stored.fleetId(), returned.carId(), returned.returnBranch());
            case ReservationTransferredIn moved -> releaseTransferred(moved.from(), moved.reservationId(), stored.fleetId());
            default -> {
                // No policy reacts to other events.
            }
        }
    }

    private void relocate(FleetId fleetId, CarId carId, String fromBranch) {
        relocation.relocate(fleetId, carId, fromBranch);
        fleets.change(fleetId, fleet -> fleet.relocate(carId, clock.instant()));
    }

    /**
     * If the source Fleet cancelled the reservation in the meantime, the transferred copy is cancelled too.
     */
    private void releaseTransferred(FleetId source, ReservationId reservationId, FleetId target) {
        try {
            fleets.change(source, fleet -> fleet.releaseTransferred(reservationId, target, clock.instant()));
        } catch (RuleViolation sourceNoLongerOpen) {
            fleets.change(target, fleet -> fleet.cancel(reservationId, Requester.platform(),
                    CancellationReason.TRANSFER_FAILED, clock.instant()));
        }
    }
}
