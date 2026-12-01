package com.carrental.fleet.domain.port.inbound;

/**
 * Marks every reservation past its grace period as a No-Show and every rental past its end as overdue.
 * Running it again is harmless.
 */
public interface MarkNoShowsAndOverdueRentals {

    void markNoShowsAndOverdueRentals();
}
