package com.carrental.fleet.domain;

import com.carrental.fleet.domain.port.inbound.MaintainCars;
import com.carrental.fleet.domain.port.outbound.Catalog;
import com.carrental.fleet.domain.port.outbound.Fleets;
import java.time.Clock;

public class MaintainingCars implements MaintainCars {

    private final Fleets fleets;
    private final Catalog catalog;
    private final Clock clock;

    public MaintainingCars(Fleets fleets, Catalog catalog, Clock clock) {
        this.fleets = fleets;
        this.catalog = catalog;
        this.clock = clock;
    }

    @Override
    public void addCar(String branch, String carType, CarId carId) {
        fleets.change(catalog.fleet(branch, carType), fleet -> fleet.addCar(carId, clock.instant()));
    }

    @Override
    public void takeCarOutOfService(String branch, String carType, CarId carId) {
        fleets.change(catalog.fleet(branch, carType), fleet -> fleet.takeCarOutOfService(carId, clock.instant()));
    }

    @Override
    public void returnCarToService(String branch, String carType, CarId carId) {
        fleets.change(catalog.fleet(branch, carType), fleet -> fleet.returnCarToService(carId, clock.instant()));
    }

    @Override
    public void removeCar(String branch, String carType, CarId carId) {
        fleets.change(catalog.fleet(branch, carType), fleet -> fleet.removeCar(carId, clock.instant()));
    }
}
