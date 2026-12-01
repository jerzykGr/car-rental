package com.carrental.fleet.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * How many cars a set of holds occupies over time. The Fleet uses it to decide whether a reservation fits;
 * the Availability Calendar uses it to show free periods.
 */
public record HoldTimeline(List<Period> holds) {

    public HoldTimeline {
        holds = List.copyOf(holds);
    }

    /**
     * The largest number of holds that overlap at any instant of the window.
     */
    public int peakWithin(Period window) {
        int current = 0;
        int peak = 0;
        for (Change change : changesWithin(window)) {
            current += change.delta();
            peak = Math.max(peak, current);
        }
        return peak;
    }

    /**
     * The maximal periods inside the range in which fewer than {@code capacity} holds overlap.
     */
    public List<Period> periodsBelow(int capacity, Period range) {
        List<Change> changes = changesWithin(range);
        List<Period> free = new ArrayList<>();
        int held = 0;
        Instant freeSince = capacity > 0 ? range.start() : null;
        int index = 0;
        while (index < changes.size()) {
            Instant at = changes.get(index).at();
            while (index < changes.size() && changes.get(index).at().equals(at)) {
                held += changes.get(index).delta();
                index++;
            }
            boolean freeNow = held < capacity;
            if (freeNow && Objects.isNull(freeSince)) {
                freeSince = at;
            } else if (!freeNow && Objects.nonNull(freeSince)) {
                if (at.isAfter(freeSince)) {
                    free.add(new Period(freeSince, at));
                }
                freeSince = null;
            }
        }
        if (Objects.nonNull(freeSince) && range.end().isAfter(freeSince)) {
            free.add(new Period(freeSince, range.end()));
        }
        return free;
    }

    private List<Change> changesWithin(Period window) {
        List<Change> changes = new ArrayList<>();
        for (Period hold : holds) {
            if (hold.overlaps(window)) {
                changes.add(new Change(later(hold.start(), window.start()), 1));
                changes.add(new Change(earlier(hold.end(), window.end()), -1));
            }
        }
        // A hold ending at the instant another starts frees its car first.
        changes.sort(Comparator.comparing(Change::at).thenComparingInt(Change::delta));
        return changes;
    }

    private static Instant later(Instant first, Instant second) {
        return first.isAfter(second) ? first : second;
    }

    private static Instant earlier(Instant first, Instant second) {
        return first.isBefore(second) ? first : second;
    }

    private record Change(Instant at, int delta) {
    }
}
