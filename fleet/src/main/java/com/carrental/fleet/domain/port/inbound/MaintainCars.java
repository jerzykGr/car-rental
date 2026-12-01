package com.carrental.fleet.domain.port.inbound;

import com.carrental.fleet.domain.CarId;

public interface MaintainCars {

    void addCar(String branch, String carType, CarId carId);

    void takeCarOutOfService(String branch, String carType, CarId carId);

    void returnCarToService(String branch, String carType, CarId carId);

    void removeCar(String branch, String carType, CarId carId);
}
