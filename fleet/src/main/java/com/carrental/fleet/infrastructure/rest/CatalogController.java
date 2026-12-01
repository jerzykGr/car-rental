package com.carrental.fleet.infrastructure.rest;

import com.carrental.fleet.domain.Branch;
import com.carrental.fleet.domain.CarType;
import com.carrental.fleet.domain.port.outbound.Catalog;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.ZoneId;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CatalogController {

    private final Catalog catalog;

    CatalogController(Catalog catalog) {
        this.catalog = catalog;
    }

    @PostMapping("/branches")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STAFF')")
    void openBranch(@Valid @RequestBody NewBranch branch) {
        catalog.openBranch(new Branch(branch.code(), branch.name(), ZoneId.of(branch.zoneId())));
    }

    @PostMapping("/car-types")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STAFF')")
    void addCarType(@Valid @RequestBody CarType carType) {
        catalog.addCarType(carType);
    }

    @GetMapping("/branches")
    List<Branch> branches() {
        return catalog.branches();
    }

    @GetMapping("/car-types")
    List<CarType> carTypes() {
        return catalog.carTypes();
    }

    record NewBranch(@NotBlank String code, @NotBlank String name, @NotBlank String zoneId) {
    }
}
