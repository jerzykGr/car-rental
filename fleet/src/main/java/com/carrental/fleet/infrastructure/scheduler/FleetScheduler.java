package com.carrental.fleet.infrastructure.scheduler;

import com.carrental.fleet.domain.port.inbound.MarkNoShowsAndOverdueRentals;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class FleetScheduler {

    private final MarkNoShowsAndOverdueRentals markNoShowsAndOverdueRentals;

    FleetScheduler(MarkNoShowsAndOverdueRentals markNoShowsAndOverdueRentals) {
        this.markNoShowsAndOverdueRentals = markNoShowsAndOverdueRentals;
    }

    @Scheduled(fixedDelayString = "${car-rental.scheduler-interval}")
    void markNoShowsAndOverdueRentals() {
        markNoShowsAndOverdueRentals.markNoShowsAndOverdueRentals();
    }
}
