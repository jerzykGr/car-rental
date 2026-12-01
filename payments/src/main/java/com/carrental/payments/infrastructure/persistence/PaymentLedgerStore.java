package com.carrental.payments.infrastructure.persistence;

import com.carrental.payments.domain.LedgerEntry;
import com.carrental.payments.domain.PaymentInstruction.Kind;
import com.carrental.payments.domain.PaymentLedger;
import com.carrental.payments.domain.PaymentOutcome;
import com.carrental.payments.domain.Purpose;
import com.carrental.payments.domain.port.outbound.PaymentLedgers;
import com.carrental.platform.CustomerId;
import com.carrental.platform.Money;
import com.carrental.platform.ReservationId;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class PaymentLedgerStore implements PaymentLedgers {

    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;

    public PaymentLedgerStore(JdbcClient jdbc, TransactionTemplate transactions) {
        this.jdbc = jdbc;
        this.transactions = transactions;
    }

    @Override
    public PaymentLedger ledgerOf(ReservationId reservationId, CustomerId customerId) {
        List<LedgerEntry> entries = jdbc.sql("""
                        select sequence, kind, purpose, amount, outcome, idempotency_key, source_event_key, occurred_at
                        from ledger_entry where reservation_id = :id order by sequence""")
                .param("id", reservationId.value())
                .query((rs, row) -> new LedgerEntry(rs.getInt("sequence"), Kind.valueOf(rs.getString("kind")),
                        Purpose.valueOf(rs.getString("purpose")), Money.of(rs.getBigDecimal("amount")),
                        PaymentOutcome.valueOf(rs.getString("outcome")), rs.getString("idempotency_key"),
                        rs.getString("source_event_key"), rs.getObject("occurred_at", Instant.class)))
                .list();
        return PaymentLedger.restore(reservationId, customerId, entries);
    }

    @Override
    public void save(PaymentLedger ledger) {
        transactions.executeWithoutResult(status -> {
            jdbc.sql("merge into payment_ledger (reservation_id, customer_id) key (reservation_id) values (:id, :customer)")
                    .param("id", ledger.reservationId().value())
                    .param("customer", ledger.customerId().value())
                    .update();
            for (LedgerEntry entry : ledger.newEntries()) {
                jdbc.sql("""
                                insert into ledger_entry (reservation_id, sequence, kind, purpose, amount, outcome,
                                                          idempotency_key, source_event_key, occurred_at)
                                values (:id, :sequence, :kind, :purpose, :amount, :outcome, :key, :source, :at)""")
                        .param("id", ledger.reservationId().value())
                        .param("sequence", entry.sequence())
                        .param("kind", entry.kind().name())
                        .param("purpose", entry.purpose().name())
                        .param("amount", entry.amount().amount())
                        .param("outcome", entry.outcome().name())
                        .param("key", entry.idempotencyKey())
                        .param("source", entry.sourceEventKey())
                        .param("at", entry.occurredAt())
                        .update();
            }
        });
    }
}
