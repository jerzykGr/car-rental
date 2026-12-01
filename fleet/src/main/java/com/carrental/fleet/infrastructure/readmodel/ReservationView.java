package com.carrental.fleet.infrastructure.readmodel;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * @param status PLACED, PICKED_UP, RETURNED, CANCELLED, NO_SHOW or TRANSFERRED_OUT
 */
public record ReservationView(UUID reservationId, String customerId, String branch, String carType, Instant startAt,
                              Instant endAt, Instant holdEnd, String status, boolean atRisk, boolean overdue,
                              String returnBranch, boolean insured, boolean prepaid, BigDecimal total, String carId) {
}
