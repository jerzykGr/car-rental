package com.carrental.fleet.infrastructure.fake;

import java.math.BigDecimal;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param dailyRates rental price per started day, by car type code
 */
@ConfigurationProperties("car-rental.fake.pricing")
public record FakePricingProperties(Map<String, BigDecimal> dailyRates, BigDecimal defaultDailyRate,
                                    BigDecimal dropOffFee, BigDecimal lateFeePerHour, BigDecimal fuelPerPercent,
                                    int includedKilometresPerDay, BigDecimal pricePerExtraKilometre,
                                    BigDecimal damageFee) {

    public FakePricingProperties {
        dailyRates = Map.copyOf(dailyRates);
    }
}
