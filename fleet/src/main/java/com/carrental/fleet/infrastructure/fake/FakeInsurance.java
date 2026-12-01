package com.carrental.fleet.infrastructure.fake;

import com.carrental.fleet.domain.FleetId;
import com.carrental.fleet.domain.Period;
import com.carrental.fleet.domain.port.outbound.InsuranceProvider;
import com.carrental.platform.Money;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Stands in for the Insurance Provider with a flat premium per started day.
 */
@Component
public class FakeInsurance implements InsuranceProvider {

    private final Money dailyPremium;

    public FakeInsurance(@Value("${car-rental.fake.insurance-daily-premium}") BigDecimal dailyPremium) {
        this.dailyPremium = Money.of(dailyPremium);
    }

    @Override
    public Money premium(FleetId fleetId, Period period) {
        return dailyPremium.times(period.dayCount());
    }
}
