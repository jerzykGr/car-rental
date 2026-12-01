package com.carrental.fleet.domain;

import com.carrental.fleet.domain.port.inbound.PickUpCar;
import com.carrental.fleet.domain.port.inbound.ReturnCar;
import com.carrental.fleet.domain.port.outbound.CarRelocation;
import com.carrental.fleet.domain.port.outbound.Catalog;
import com.carrental.fleet.domain.port.outbound.Fleets;
import com.carrental.fleet.domain.port.outbound.ReturnChargesPolicy;
import com.carrental.platform.Money;
import com.carrental.platform.ReservationId;
import java.time.Clock;
import java.time.Duration;

/**
 * Return Charges and the relocation estimate are priced before the Fleet is locked.
 */
public class HandingOverCars implements PickUpCar, ReturnCar {

    private final Fleets fleets;
    private final Catalog catalog;
    private final ReturnChargesPolicy returnCharges;
    private final CarRelocation relocation;
    private final Clock clock;

    public HandingOverCars(Fleets fleets, Catalog catalog, ReturnChargesPolicy returnCharges, CarRelocation relocation,
                           Clock clock) {
        this.fleets = fleets;
        this.catalog = catalog;
        this.returnCharges = returnCharges;
        this.relocation = relocation;
        this.clock = clock;
    }

    @Override
    public void pickUp(PickUpCar.Command command) {
        fleets.change(fleets.fleetOf(command.reservationId()),
                fleet -> fleet.pickUp(command.reservationId(), command.carId(), clock.instant()));
    }

    @Override
    public void returnCar(ReturnCar.Command command) {
        ReservationId reservationId = command.reservationId();
        String returnBranch = catalog.branch(command.returnBranch()).code();
        FleetId fleetId = fleets.fleetOf(reservationId);
        Reservation rental = fleets.read(fleetId).rental(reservationId);
        Money extras = returnCharges.extras(fleetId, rental, returnBranch, command.report(), clock.instant());
        Duration relocationTime = fleetId.isOneWayTo(returnBranch) ? relocation.estimate(fleetId, returnBranch) : Duration.ZERO;
        fleets.change(fleetId, fleet -> fleet.returnCar(reservationId, returnBranch, command.report(), extras,
                relocationTime, clock.instant()));
    }
}
