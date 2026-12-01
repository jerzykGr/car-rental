package com.carrental.fleet.domain;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

/**
 * For a car type at a branch and a date range: the periods with at least one free car, and the windows in
 * which an N-day reservation can start. A free period that reaches the end of the range is cut there, so
 * starts whose rental would run past the range are not listed.
 */
public record AvailabilityCalendar(String branch, String carType, int carsInService, List<Period> freePeriods,
                                   List<StartWindow> startWindows) {

    public static AvailabilityCalendar of(String branch, String carType, int carsInService, HoldTimeline holds,
                                          Period range, int days, ZoneId zone) {
        List<Period> free = holds.periodsBelow(carsInService, range);
        List<StartWindow> windows = free.stream()
                .flatMap(period -> StartWindow.within(period, days, zone).stream())
                .toList();
        return new AvailabilityCalendar(branch, carType, carsInService, free, windows);
    }

    /**
     * Any start from {@code earliest} to {@code latest} fits an N-day reservation.
     */
    public record StartWindow(Instant earliest, Instant latest) {

        static Optional<StartWindow> within(Period free, int days, ZoneId zone) {
            Instant latest = free.end().atZone(zone).minusDays(days).toInstant();
            return latest.isBefore(free.start()) ? Optional.empty() : Optional.of(new StartWindow(free.start(), latest));
        }
    }
}
