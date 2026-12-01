package com.carrental.fleet.domain;

import com.carrental.platform.RuleViolation;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * The configurable terms every reservation follows.
 *
 * @param gracePeriod   how long after the start a customer may still pick up before the reservation is a No-Show
 * @param overdueBuffer how long ahead an overdue car counts as busy; recomputed at every check
 */
public record RentalRules(Duration gracePeriod, Duration overdueBuffer, int maxDays, int maxDaysAhead) {

    public RentalRules {
        Objects.requireNonNull(gracePeriod, "gracePeriod");
        Objects.requireNonNull(overdueBuffer, "overdueBuffer");
        if (gracePeriod.isNegative() || overdueBuffer.isNegative() || maxDays < 1 || maxDaysAhead < 1) {
            throw new IllegalArgumentException("Rental rules need positive limits");
        }
    }

    /**
     * The period from a local start at the pickup branch to the same local time {@code days} later, so a day
     * across a daylight-saving switch lasts 23 or 25 hours. The start is compared at minute precision.
     */
    public Period periodFor(LocalDateTime start, int days, ZoneId zone, Instant now) {
        if (days < 1 || days > maxDays) {
            throw new RuleViolation("A reservation lasts 1 to %d days".formatted(maxDays));
        }
        ZonedDateTime begin = start.atZone(zone);
        Instant firstInstant = begin.toInstant();
        if (firstInstant.isBefore(now.truncatedTo(ChronoUnit.MINUTES))) {
            throw new RuleViolation("Start is in the past");
        }
        if (firstInstant.isAfter(now.plus(Duration.ofDays(maxDaysAhead)))) {
            throw new RuleViolation("Start is more than %d days ahead".formatted(maxDaysAhead));
        }
        return new Period(firstInstant, begin.plusDays(days).toInstant());
    }

    public Instant noShowAt(Period period) {
        return period.start().plus(gracePeriod);
    }

    public Instant overdueHoldEnd(Instant now) {
        return now.plus(overdueBuffer);
    }
}
