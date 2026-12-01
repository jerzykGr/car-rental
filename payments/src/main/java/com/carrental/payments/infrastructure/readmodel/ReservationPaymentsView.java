package com.carrental.payments.infrastructure.readmodel;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * @param outstanding Return Charges whose payment failed; staff collect them at the customer's next pickup
 */
public record ReservationPaymentsView(UUID reservationId, String customerId, BigDecimal charged, BigDecimal refunded,
                                      BigDecimal outstanding) {
}
