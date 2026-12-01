package com.carrental.fleet.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * A half-open time range [start, end): a period ending at 10:00 and one starting at 10:00 do not overlap.
 */
public record Period(Instant start, Instant end) {

    public Period {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("A period must end after it starts: %s .. %s".formatted(start, end));
        }
    }

    public boolean overlaps(Period other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    public boolean contains(Instant instant) {
        return !instant.isBefore(start) && instant.isBefore(end);
    }

    public Duration duration() {
        return Duration.between(start, end);
    }

    /**
     * Number of started 24-hour days; a 23-hour day across a daylight-saving switch counts as one.
     */
    public long dayCount() {
        long hours = (long) Math.ceil(duration().toMinutes() / 60.0);
        return Math.max(1, (hours + 23) / 24);
    }

    /**
     * The part of this period from the given instant on; empty when the period is already over.
     */
    public Optional<Period> from(Instant instant) {
        if (!end.isAfter(instant)) {
            return Optional.empty();
        }
        return Optional.of(new Period(start.isAfter(instant) ? start : instant, end));
    }

    /**
     * This period with a new end; empty when the new end is not after the start.
     */
    public Optional<Period> endingAt(Instant newEnd) {
        return newEnd.isAfter(start) ? Optional.of(new Period(start, newEnd)) : Optional.empty();
    }
}
