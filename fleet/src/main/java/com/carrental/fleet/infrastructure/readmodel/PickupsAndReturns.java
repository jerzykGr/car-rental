package com.carrental.fleet.infrastructure.readmodel;

import java.util.List;

/**
 * @param returns rentals due back at the branch that day, including overdue ones
 */
public record PickupsAndReturns(List<ReservationView> pickups, List<ReservationView> returns, List<CarView> parkedCars) {
}
