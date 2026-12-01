package com.carrental.payments.infrastructure.readmodel;

import com.carrental.fleet.domain.Requester;
import com.carrental.payments.domain.PaymentEvent;
import com.carrental.payments.domain.PaymentEvent.PrepaymentCharged;
import com.carrental.payments.domain.PaymentEvent.PrepaymentDeclined;
import com.carrental.payments.domain.PaymentEvent.PrepaymentRefunded;
import com.carrental.payments.domain.PaymentEvent.ReturnChargesPaid;
import com.carrental.payments.domain.PaymentEvent.ReturnChargesPaymentFailed;
import com.carrental.platform.CustomerId;
import com.carrental.platform.NotFound;
import com.carrental.platform.ReservationId;
import com.carrental.platform.SerialPerKeyExecutor;
import java.util.List;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Reservation Payments: per reservation, what was charged, refunded and is still due.
 */
@Component
public class PaymentReadModels {

    private final JdbcClient jdbc;
    private final SerialPerKeyExecutor executor = new SerialPerKeyExecutor("payment-read-models");

    public PaymentReadModels(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @EventListener
    public void on(PaymentEvent event) {
        executor.submit(event.reservationId(), () -> project(event));
    }

    /**
     * @throws NotFound when nothing was charged yet or the reservation belongs to another customer
     */
    public ReservationPaymentsView reservationPayments(ReservationId reservationId, Requester requester) {
        return jdbc.sql("select * from reservation_payment where reservation_id = :id")
                .param("id", reservationId.value())
                .query(ReservationPaymentsView.class)
                .optional()
                .filter(view -> requester.mayActFor(new CustomerId(view.customerId())))
                .orElseThrow(() -> new NotFound("No payments for reservation %s".formatted(reservationId)));
    }

    public List<ReservationPaymentsView> paymentsOf(CustomerId customerId) {
        return jdbc.sql("select * from reservation_payment where customer_id = :customer order by reservation_id")
                .param("customer", customerId.value())
                .query(ReservationPaymentsView.class)
                .list();
    }

    private void project(PaymentEvent event) {
        jdbc.sql("""
                        insert into reservation_payment (reservation_id, customer_id, charged, refunded, outstanding)
                        select :id, :customer, 0, 0, 0
                        where not exists (select 1 from reservation_payment where reservation_id = :id)""")
                .param("id", event.reservationId().value())
                .param("customer", event.customerId().value())
                .update();
        switch (event) {
            case PrepaymentCharged charged -> add("charged", charged);
            case ReturnChargesPaid paid -> add("charged", paid);
            case PrepaymentRefunded refunded -> add("refunded", refunded);
            case ReturnChargesPaymentFailed failed -> add("outstanding", failed);
            case PrepaymentDeclined declined -> {
                // No money moved.
            }
        }
    }

    private void add(String column, PaymentEvent event) {
        jdbc.sql("update reservation_payment set " + column + " = " + column + " + :amount where reservation_id = :id")
                .param("amount", event.amount().amount())
                .param("id", event.reservationId().value())
                .update();
    }
}
