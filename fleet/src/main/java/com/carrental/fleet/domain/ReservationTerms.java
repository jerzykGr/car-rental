package com.carrental.fleet.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;

/**
 * What a customer agreed to: when, where the car comes back, insurance and the price.
 *
 * @param relocationTime time the car needs to get back to its home branch after a one-way rental; zero otherwise
 */
public record ReservationTerms(Period period, String returnBranch, Duration relocationTime, boolean insured, Quote quote) {

    public ReservationTerms {
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(relocationTime, "relocationTime");
        Objects.requireNonNull(quote, "quote");
        if (StringUtils.isBlank(returnBranch)) {
            throw new IllegalArgumentException("A reservation needs a return branch");
        }
        if (relocationTime.isNegative()) {
            throw new IllegalArgumentException("Relocation time cannot be negative");
        }
    }

    public Instant holdEnd() {
        return period.end().plus(relocationTime);
    }

    public Period hold() {
        return new Period(period.start(), holdEnd());
    }
}
