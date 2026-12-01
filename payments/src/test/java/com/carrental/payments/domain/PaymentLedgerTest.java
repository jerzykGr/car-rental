package com.carrental.payments.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.carrental.fleet.domain.CancellationReason;
import com.carrental.fleet.domain.CarId;
import com.carrental.fleet.domain.FleetEvent;
import com.carrental.fleet.domain.FleetEvent.CarReturned;
import com.carrental.fleet.domain.FleetEvent.ReservationCancelled;
import com.carrental.fleet.domain.FleetEvent.ReservationChanged;
import com.carrental.fleet.domain.FleetEvent.ReservationPlaced;
import com.carrental.fleet.domain.FleetId;
import com.carrental.fleet.domain.Period;
import com.carrental.fleet.domain.Quote;
import com.carrental.fleet.domain.ReservationTerms;
import com.carrental.fleet.domain.ReturnReport;
import com.carrental.fleet.domain.StoredFleetEvent;
import com.carrental.payments.domain.PaymentEvent.PrepaymentDeclined;
import com.carrental.payments.domain.PaymentInstruction.Kind;
import com.carrental.platform.CustomerId;
import com.carrental.platform.Money;
import com.carrental.platform.ReservationId;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class PaymentLedgerTest {

    private static final FleetId FLEET = new FleetId("GDN", "SUV");
    private static final ReservationId RESERVATION = ReservationId.newId();
    private static final CustomerId ALICE = new CustomerId("alice");
    private static final Instant NOW = Instant.parse("2026-03-01T08:00:00Z");

    private final PaymentLedger ledger = PaymentLedger.restore(RESERVATION, ALICE, List.of());

    @Test
    void refundsEverySuccessfulChargeWhenAPrepaidReservationIsCancelledAfterAChange() {
        settle(1, new ReservationPlaced(RESERVATION, ALICE, termsCosting("300"), true, 1, NOW));
        settle(2, new ReservationChanged(RESERVATION, ALICE, termsCosting("500"), NOW));

        PaymentInstruction refund = instructionFor(3,
                new ReservationCancelled(RESERVATION, ALICE, CancellationReason.BY_CUSTOMER, NOW));

        assertThat(refund.kind()).isEqualTo(Kind.REFUND);
        assertThat(refund.amount()).isEqualTo(Money.of("500"));
    }

    @Test
    void withoutPrepaymentTheRentalPriceAndTheExtrasAreChargedAtReturn() {
        PaymentInstruction charge = instructionFor(1, returned("300", "40"));

        assertThat(charge.purpose()).isEqualTo(Purpose.RETURN_CHARGES);
        assertThat(charge.amount()).isEqualTo(Money.of("340"));
    }

    @Test
    void withPrepaymentOnlyTheExtrasAreChargedAtReturn() {
        settle(1, new ReservationPlaced(RESERVATION, ALICE, termsCosting("300"), true, 1, NOW));

        assertThat(instructionFor(2, returned("300", "40")).amount()).isEqualTo(Money.of("40"));
    }

    @Test
    void aDeclinedPrepaymentCancelsTheReservationAndTriggersNoRefund() {
        StoredFleetEvent placed = stored(1, new ReservationPlaced(RESERVATION, ALICE, termsCosting("300"), true, 1, NOW));

        PaymentEvent declined = ledger.record(ledger.instructionFor(placed).orElseThrow(), PaymentOutcome.DECLINED, NOW);

        assertThat(declined).isInstanceOfSatisfying(PrepaymentDeclined.class,
                event -> assertThat(event.cancelsReservation()).isTrue());
        assertThat(ledger.instructionFor(stored(2,
                new ReservationCancelled(RESERVATION, ALICE, CancellationReason.PAYMENT_DECLINED, NOW)))).isEmpty();
    }

    @Test
    void recognisesAnEventDeliveredTwice() {
        StoredFleetEvent placed = stored(1, new ReservationPlaced(RESERVATION, ALICE, termsCosting("300"), true, 1, NOW));
        ledger.record(ledger.instructionFor(placed).orElseThrow(), PaymentOutcome.SUCCEEDED, NOW);

        assertThat(ledger.hasHandled(placed.key())).isTrue();
    }

    @Test
    void aRefundNeverExceedsWhatWasPaid() {
        PaymentInstruction tooMuch = new PaymentInstruction(RESERVATION, ALICE, Kind.REFUND, Purpose.CANCELLATION_REFUND,
                Money.of("10"), "key", "GDN/SUV@1");

        assertThatThrownBy(() -> ledger.record(tooMuch, PaymentOutcome.SUCCEEDED, NOW)).isInstanceOf(IllegalStateException.class);
    }

    private void settle(long version, FleetEvent event) {
        ledger.record(instructionFor(version, event), PaymentOutcome.SUCCEEDED, NOW);
    }

    private PaymentInstruction instructionFor(long version, FleetEvent event) {
        return ledger.instructionFor(stored(version, event)).orElseThrow();
    }

    private static StoredFleetEvent stored(long version, FleetEvent event) {
        return new StoredFleetEvent(FLEET, version, event);
    }

    private static CarReturned returned(String rentalPrice, String extras) {
        Quote quote = new Quote(Money.of(rentalPrice), Money.ZERO, Money.ZERO);
        return new CarReturned(RESERVATION, ALICE, new CarId("SUV-1"), "GDN", new ReturnReport(100, 0, ""), quote,
                Money.of(extras), NOW, NOW);
    }

    private static ReservationTerms termsCosting(String total) {
        Period period = new Period(NOW.plus(Duration.ofDays(1)), NOW.plus(Duration.ofDays(3)));
        return new ReservationTerms(period, "GDN", Duration.ZERO, false, new Quote(Money.of(total), Money.ZERO, Money.ZERO));
    }
}
