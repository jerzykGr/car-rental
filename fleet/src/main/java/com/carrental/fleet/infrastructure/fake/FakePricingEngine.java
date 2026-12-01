package com.carrental.fleet.infrastructure.fake;

import com.carrental.fleet.domain.FleetId;
import com.carrental.fleet.domain.Period;
import com.carrental.fleet.domain.Reservation;
import com.carrental.fleet.domain.ReturnReport;
import com.carrental.fleet.domain.port.outbound.OneWayRentalPolicy;
import com.carrental.fleet.domain.port.outbound.PricingPolicy;
import com.carrental.fleet.domain.port.outbound.ReturnChargesPolicy;
import com.carrental.platform.Money;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Stands in for the Pricing Engine with flat rates; approves every one-way rental.
 */
@Component
public class FakePricingEngine implements PricingPolicy, OneWayRentalPolicy, ReturnChargesPolicy {

    private final FakePricingProperties prices;

    public FakePricingEngine(FakePricingProperties prices) {
        this.prices = prices;
    }

    @Override
    public Money rentalPrice(FleetId fleetId, Period period) {
        BigDecimal dailyRate = prices.dailyRates().getOrDefault(fleetId.carType(), prices.defaultDailyRate());
        return Money.of(dailyRate).times(period.dayCount());
    }

    @Override
    public Optional<Money> dropOffFee(FleetId fleetId, String returnBranch) {
        return Optional.of(Money.of(prices.dropOffFee()));
    }

    @Override
    public Money extras(FleetId fleetId, Reservation rental, String returnBranch, ReturnReport report, Instant returnedAt) {
        Period agreed = rental.terms().period();
        long lateHours = returnedAt.isAfter(agreed.end())
                ? (long) Math.ceil(Duration.between(agreed.end(), returnedAt).toMinutes() / 60.0)
                : 0;
        long extraKilometres = Math.max(0, report.kilometresDriven() - prices.includedKilometresPerDay() * agreed.dayCount());
        boolean unplannedDropOff = !returnBranch.equals(rental.terms().returnBranch()) && fleetId.isOneWayTo(returnBranch);
        return Money.of(prices.lateFeePerHour()).times(lateHours)
                .plus(Money.of(prices.fuelPerPercent().multiply(BigDecimal.valueOf(report.fuelMissingPercent()))))
                .plus(Money.of(prices.pricePerExtraKilometre().multiply(BigDecimal.valueOf(extraKilometres))))
                .plus(report.hasDamage() && !rental.terms().insured() ? Money.of(prices.damageFee()) : Money.ZERO)
                .plus(unplannedDropOff ? Money.of(prices.dropOffFee()) : Money.ZERO);
    }
}
