package com.carrental.fleet.infrastructure.rest;

import com.carrental.fleet.domain.CarId;
import com.carrental.fleet.domain.port.inbound.MaintainCars;
import com.carrental.fleet.infrastructure.readmodel.CarHistoryEntry;
import com.carrental.fleet.infrastructure.readmodel.FleetMonitorEntry;
import com.carrental.fleet.infrastructure.readmodel.FleetReadModels;
import com.carrental.fleet.infrastructure.readmodel.PickupsAndReturns;
import com.carrental.fleet.infrastructure.readmodel.ReservationView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff manage the cars of each Fleet and watch the fleet.
 */
@RestController
@PreAuthorize("hasRole('STAFF')")
class FleetController {

    private final MaintainCars maintainCars;
    private final FleetReadModels readModels;

    FleetController(MaintainCars maintainCars, FleetReadModels readModels) {
        this.maintainCars = maintainCars;
        this.readModels = readModels;
    }

    @PostMapping("/fleets/{branch}/{carType}/cars")
    @ResponseStatus(HttpStatus.CREATED)
    void addCar(@PathVariable String branch, @PathVariable String carType, @Valid @RequestBody NewCar car) {
        maintainCars.addCar(branch, carType, new CarId(car.carId()));
    }

    @PostMapping("/fleets/{branch}/{carType}/cars/{carId}/out-of-service")
    void takeOutOfService(@PathVariable String branch, @PathVariable String carType, @PathVariable String carId) {
        maintainCars.takeCarOutOfService(branch, carType, new CarId(carId));
    }

    @PostMapping("/fleets/{branch}/{carType}/cars/{carId}/back-in-service")
    void returnToService(@PathVariable String branch, @PathVariable String carType, @PathVariable String carId) {
        maintainCars.returnCarToService(branch, carType, new CarId(carId));
    }

    @DeleteMapping("/fleets/{branch}/{carType}/cars/{carId}")
    void removeCar(@PathVariable String branch, @PathVariable String carType, @PathVariable String carId) {
        maintainCars.removeCar(branch, carType, new CarId(carId));
    }

    @GetMapping("/fleet-monitor")
    List<FleetMonitorEntry> fleetMonitor() {
        return readModels.fleetMonitor();
    }

    @GetMapping("/cars/{carId}/history")
    List<CarHistoryEntry> carHistory(@PathVariable String carId) {
        return readModels.carHistory(new CarId(carId));
    }

    @GetMapping("/branches/{branch}/pickups-and-returns")
    PickupsAndReturns pickupsAndReturns(@PathVariable String branch,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return readModels.pickupsAndReturns(branch, date);
    }

    @GetMapping("/reservations/at-risk")
    List<ReservationView> atRiskReservations() {
        return readModels.atRiskReservations();
    }

    record NewCar(@NotBlank String carId) {
    }
}
