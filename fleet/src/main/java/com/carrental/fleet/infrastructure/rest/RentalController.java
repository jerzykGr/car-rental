package com.carrental.fleet.infrastructure.rest;

import com.carrental.fleet.domain.CarId;
import com.carrental.fleet.domain.ReturnReport;
import com.carrental.fleet.domain.port.inbound.PickUpCar;
import com.carrental.fleet.domain.port.inbound.ReturnCar;
import com.carrental.platform.ReservationId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff hand cars over and take them back.
 */
@RestController
@PreAuthorize("hasRole('STAFF')")
class RentalController {

    private final PickUpCar pickUpCar;
    private final ReturnCar returnCar;

    RentalController(PickUpCar pickUpCar, ReturnCar returnCar) {
        this.pickUpCar = pickUpCar;
        this.returnCar = returnCar;
    }

    @PostMapping("/reservations/{id}/pickup")
    void pickUp(@PathVariable UUID id, @Valid @RequestBody Pickup pickup) {
        pickUpCar.pickUp(new PickUpCar.Command(new ReservationId(id), new CarId(pickup.carId())));
    }

    @PostMapping("/reservations/{id}/return")
    void returnCar(@PathVariable UUID id, @Valid @RequestBody Return request) {
        returnCar.returnCar(new ReturnCar.Command(new ReservationId(id), request.branch(),
                new ReturnReport(request.kilometresDriven(), request.fuelMissingPercent(), request.damage())));
    }

    record Pickup(@NotBlank String carId) {
    }

    record Return(@NotBlank String branch, @Min(0) int kilometresDriven, @Min(0) int fuelMissingPercent, String damage) {
    }
}
