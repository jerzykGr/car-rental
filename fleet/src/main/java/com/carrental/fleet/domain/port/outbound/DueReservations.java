package com.carrental.fleet.domain.port.outbound;

import com.carrental.platform.ReservationId;
import java.time.Instant;
import java.util.List;

/**
 * Reservations that may be due for a No-Show or an overdue mark. The answer comes from the read models and may
 * lag, so the Fleet checks each one again.
 */
public interface DueReservations {

    /**
     * Placed reservations that started at or before {@code cutoff} and are not picked up.
     */
    List<ReservationId> notPickedUpSince(Instant cutoff);

    /**
     * Rentals not marked overdue whose end is at or before {@code now}.
     */
    List<ReservationId> rentalsEndedBy(Instant now);
}
