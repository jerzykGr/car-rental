package com.carrental.fleet.infrastructure.readmodel;

import java.time.Instant;

/**
 * @param status PARKED, RENTED, IN_TRANSIT, OUT_OF_SERVICE or REMOVED
 */
public record CarView(String carId, String branch, String carType, String status, boolean damaged, Instant updatedAt) {

    public boolean isRented() {
        return "RENTED".equals(status);
    }
}
