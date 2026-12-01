package com.carrental.fleet.domain;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;

/**
 * A rental location. Reservation times are local to the pickup branch's time zone.
 */
public record Branch(String code, String name, ZoneId zone) {

    public Branch {
        if (StringUtils.isAnyBlank(code, name)) {
            throw new IllegalArgumentException("A branch needs a code and a name");
        }
        Objects.requireNonNull(zone, "zone");
    }

    /**
     * From the start of {@code first} to the end of {@code last}, in the branch's local time.
     */
    public Period days(LocalDate first, LocalDate last) {
        return new Period(first.atStartOfDay(zone).toInstant(), last.plusDays(1).atStartOfDay(zone).toInstant());
    }
}
