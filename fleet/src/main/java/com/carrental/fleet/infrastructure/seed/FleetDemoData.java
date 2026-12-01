package com.carrental.fleet.infrastructure.seed;

import com.carrental.fleet.domain.Branch;
import com.carrental.fleet.domain.CarId;
import com.carrental.fleet.domain.CarType;
import com.carrental.fleet.domain.port.inbound.MaintainCars;
import com.carrental.fleet.domain.port.outbound.Catalog;
import java.time.ZoneId;
import java.util.Map;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Opens two branches with the three car types (Sedan, SUV, Van) and a limited number of cars each.
 */
@Component
@ConditionalOnProperty(name = "car-rental.seed-demo-data", havingValue = "true")
class FleetDemoData implements ApplicationRunner {

    private static final ZoneId POLAND = ZoneId.of("Europe/Warsaw");
    private static final Map<String, Map<String, Integer>> CARS_PER_BRANCH = Map.of(
            "GDN", Map.of("SEDAN", 3, "SUV", 2, "VAN", 2),
            "SOP", Map.of("SEDAN", 2, "SUV", 1, "VAN", 1));

    private final Catalog catalog;
    private final MaintainCars maintainCars;

    FleetDemoData(Catalog catalog, MaintainCars maintainCars) {
        this.catalog = catalog;
        this.maintainCars = maintainCars;
    }

    @Override
    public void run(ApplicationArguments args) {
        catalog.openBranch(new Branch("GDN", "Gdańsk", POLAND));
        catalog.openBranch(new Branch("SOP", "Sopot", POLAND));
        catalog.addCarType(new CarType("SEDAN", "Sedan"));
        catalog.addCarType(new CarType("SUV", "SUV"));
        catalog.addCarType(new CarType("VAN", "Van"));
        CARS_PER_BRANCH.forEach((branch, cars) -> cars.forEach((carType, count) -> {
            for (int number = 1; number <= count; number++) {
                maintainCars.addCar(branch, carType, new CarId("%s-%s-%d".formatted(branch, carType, number)));
            }
        }));
    }
}
