package com.carrental;

import static org.assertj.core.api.Assertions.assertThat;

import com.carrental.fleet.domain.Branch;
import com.carrental.fleet.domain.CarId;
import com.carrental.fleet.domain.Requester;
import com.carrental.fleet.domain.port.inbound.MaintainCars;
import com.carrental.fleet.domain.port.inbound.PlaceReservation;
import com.carrental.fleet.domain.port.outbound.Catalog;
import com.carrental.platform.CustomerId;
import com.carrental.platform.RuleViolation;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class ConcurrentReservationsTest {

    private static final ZoneId WARSAW = ZoneId.of("Europe/Warsaw");
    private static final int CUSTOMERS = 200;

    @Autowired
    private Catalog catalog;
    @Autowired
    private MaintainCars maintainCars;
    @Autowired
    private PlaceReservation placeReservation;
    @Autowired
    private MutableClock clock;

    @ParameterizedTest
    @ValueSource(ints = {1, 3})
    void parallelRequestsForTheSamePeriodPlaceExactlyAsManyReservationsAsThereAreCars(int cars) throws Exception {
        String branch = "T" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        catalog.openBranch(new Branch(branch, "Test " + branch, WARSAW));
        for (int number = 1; number <= cars; number++) {
            maintainCars.addCar(branch, "SUV", new CarId(branch + "-" + number));
        }
        LocalDateTime tomorrow = LocalDateTime.ofInstant(clock.instant(), WARSAW).plusDays(1).truncatedTo(ChronoUnit.HOURS);
        AtomicInteger placed = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService virtualThreads = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int customer = 0; customer < CUSTOMERS; customer++) {
                Requester.Customer requester = new Requester.Customer(new CustomerId("customer-" + customer));
                virtualThreads.submit(() -> {
                    start.await();
                    try {
                        placeReservation.place(new PlaceReservation.Command(requester, branch, "SUV", tomorrow, 2, null,
                                false, false));
                        placed.incrementAndGet();
                    } catch (RuleViolation noCarLeft) {
                        rejected.incrementAndGet();
                    }
                    return null;
                });
            }
            start.countDown();
        }

        assertThat(placed).hasValue(cars);
        assertThat(rejected).hasValue(CUSTOMERS - cars);
    }
}
