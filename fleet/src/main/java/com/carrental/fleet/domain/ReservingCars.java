package com.carrental.fleet.domain;

import com.carrental.fleet.domain.port.inbound.CancelReservation;
import com.carrental.fleet.domain.port.inbound.ChangeReservation;
import com.carrental.fleet.domain.port.inbound.PlaceReservation;
import com.carrental.fleet.domain.port.inbound.TransferReservation;
import com.carrental.fleet.domain.port.outbound.CarRelocation;
import com.carrental.fleet.domain.port.outbound.Catalog;
import com.carrental.fleet.domain.port.outbound.Fleets;
import com.carrental.fleet.domain.port.outbound.InsuranceProvider;
import com.carrental.fleet.domain.port.outbound.OneWayRentalPolicy;
import com.carrental.fleet.domain.port.outbound.PricingPolicy;
import com.carrental.platform.Money;
import com.carrental.platform.ReservationId;
import com.carrental.platform.RuleViolation;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import org.apache.commons.lang3.StringUtils;

/**
 * Calls to outside systems (pricing, insurance, one-way approval, relocation estimate) run before the Fleet is
 * locked; each command then changes exactly one Fleet.
 */
public class ReservingCars implements PlaceReservation, ChangeReservation, TransferReservation, CancelReservation {

    private final Fleets fleets;
    private final Catalog catalog;
    private final PricingPolicy pricing;
    private final InsuranceProvider insurance;
    private final OneWayRentalPolicy oneWayRentals;
    private final CarRelocation relocation;
    private final RentalRules rules;
    private final Clock clock;

    public ReservingCars(Fleets fleets, Catalog catalog, PricingPolicy pricing, InsuranceProvider insurance,
                         OneWayRentalPolicy oneWayRentals, CarRelocation relocation, RentalRules rules, Clock clock) {
        this.fleets = fleets;
        this.catalog = catalog;
        this.pricing = pricing;
        this.insurance = insurance;
        this.oneWayRentals = oneWayRentals;
        this.relocation = relocation;
        this.rules = rules;
        this.clock = clock;
    }

    @Override
    public PlaceReservation.Result place(PlaceReservation.Command command) {
        FleetId fleetId = catalog.fleet(command.branch(), command.carType());
        ReservationTerms terms = termsFor(fleetId, command.start(), command.days(), command.returnBranch(),
                command.insured());
        ReservationId reservationId = ReservationId.newId();
        fleets.change(fleetId, fleet -> fleet.place(reservationId, command.customer().id(), terms, command.prepaid(),
                clock.instant()));
        return new PlaceReservation.Result(reservationId, terms);
    }

    @Override
    public ReservationTerms change(ChangeReservation.Command command) {
        ReservationId reservationId = command.reservationId();
        FleetId fleetId = fleets.fleetOf(reservationId);
        fleets.read(fleetId).changeableReservation(reservationId, command.requester(), clock.instant());
        ReservationTerms terms = termsFor(fleetId, command.start(), command.days(),
                StringUtils.defaultIfBlank(command.returnBranch(), fleetId.branch()), command.insured());
        fleets.change(fleetId, fleet -> fleet.change(reservationId, command.requester(), terms, clock.instant()));
        return terms;
    }

    @Override
    public ReservationTerms transfer(TransferReservation.Command command) {
        ReservationId reservationId = command.reservationId();
        FleetId source = fleets.fleetOf(reservationId);
        FleetId target = catalog.fleet(command.branch(), command.carType());
        if (source.equals(target)) {
            throw new RuleViolation("Reservation %s is already at %s; change it instead".formatted(reservationId, target));
        }
        Reservation current = fleets.read(source).changeableReservation(reservationId, command.requester(), clock.instant());
        ReservationTerms terms = termsFor(target, command.start(), command.days(), command.returnBranch(),
                command.insured());
        fleets.change(target, fleet -> fleet.transferIn(reservationId, current.customerId(), source, terms,
                current.prepaid(), clock.instant()));
        return terms;
    }

    @Override
    public void cancel(CancelReservation.Command command) {
        fleets.change(fleets.fleetOf(command.reservationId()), fleet -> fleet.cancel(command.reservationId(),
                command.requester(), command.reason(), clock.instant()));
    }

    /**
     * Period rules first, then the one-way approval, then the prices: a request with a bad period never calls
     * an outside system.
     */
    private ReservationTerms termsFor(FleetId fleetId, LocalDateTime start, int days, String returnBranch, boolean insured) {
        Period period = rules.periodFor(start, days, catalog.branch(fleetId.branch()).zone(), clock.instant());
        catalog.branch(returnBranch);
        Money dropOffFee = Money.ZERO;
        Duration relocationTime = Duration.ZERO;
        if (fleetId.isOneWayTo(returnBranch)) {
            dropOffFee = oneWayRentals.dropOffFee(fleetId, returnBranch)
                    .orElseThrow(() -> new RuleViolation("A one-way rental from %s to %s is not available"
                            .formatted(fleetId.branch(), returnBranch)));
            relocationTime = relocation.estimate(fleetId, returnBranch);
        }
        Money premium = insured ? insurance.premium(fleetId, period) : Money.ZERO;
        Quote quote = new Quote(pricing.rentalPrice(fleetId, period), premium, dropOffFee);
        return new ReservationTerms(period, returnBranch, relocationTime, insured, quote);
    }
}
