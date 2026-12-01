package com.carrental.fleet.composition;

import com.carrental.fleet.domain.ApplyingFleetPolicies;
import com.carrental.fleet.domain.HandingOverCars;
import com.carrental.fleet.domain.MaintainingCars;
import com.carrental.fleet.domain.MarkingNoShowsAndOverdueRentals;
import com.carrental.fleet.domain.RentalRules;
import com.carrental.fleet.domain.ReservingCars;
import com.carrental.fleet.domain.port.outbound.CarRelocation;
import com.carrental.fleet.domain.port.outbound.Catalog;
import com.carrental.fleet.domain.port.outbound.DueReservations;
import com.carrental.fleet.domain.port.outbound.Fleets;
import com.carrental.fleet.domain.port.outbound.InsuranceProvider;
import com.carrental.fleet.domain.port.outbound.OneWayRentalPolicy;
import com.carrental.fleet.domain.port.outbound.PricingPolicy;
import com.carrental.fleet.domain.port.outbound.ReturnChargesPolicy;
import java.time.Clock;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Builds the Fleet domain from its outbound adapters; each bean is exposed under its inbound ports.
 */
@Configuration
public class FleetFactory {

    @Bean
    RentalRules rentalRules(Environment environment) {
        return Binder.get(environment).bind("car-rental.rules", RentalRules.class)
                .orElseThrow(() -> new IllegalStateException("car-rental.rules is not configured"));
    }

    @Bean
    ReservingCars reservingCars(Fleets fleets, Catalog catalog, PricingPolicy pricing, InsuranceProvider insurance,
                                OneWayRentalPolicy oneWayRentals, CarRelocation relocation, RentalRules rules, Clock clock) {
        return new ReservingCars(fleets, catalog, pricing, insurance, oneWayRentals, relocation, rules, clock);
    }

    @Bean
    HandingOverCars handingOverCars(Fleets fleets, Catalog catalog, ReturnChargesPolicy returnCharges,
                                    CarRelocation relocation, Clock clock) {
        return new HandingOverCars(fleets, catalog, returnCharges, relocation, clock);
    }

    @Bean
    MaintainingCars maintainingCars(Fleets fleets, Catalog catalog, Clock clock) {
        return new MaintainingCars(fleets, catalog, clock);
    }

    @Bean
    ApplyingFleetPolicies applyingFleetPolicies(Fleets fleets, CarRelocation relocation, Clock clock) {
        return new ApplyingFleetPolicies(fleets, relocation, clock);
    }

    @Bean
    MarkingNoShowsAndOverdueRentals markingNoShowsAndOverdueRentals(Fleets fleets, DueReservations dueReservations,
                                                                    RentalRules rules, Clock clock) {
        return new MarkingNoShowsAndOverdueRentals(fleets, dueReservations, rules, clock);
    }
}
