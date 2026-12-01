package com.carrental.fleet.infrastructure.persistence;

import com.carrental.fleet.domain.Fleet;
import com.carrental.fleet.domain.FleetEvent;
import com.carrental.fleet.domain.FleetEvent.ReservationPlaced;
import com.carrental.fleet.domain.FleetEvent.ReservationTransferredIn;
import com.carrental.fleet.domain.FleetId;
import com.carrental.fleet.domain.FleetSnapshot;
import com.carrental.fleet.domain.RentalRules;
import com.carrental.fleet.domain.StoredFleetEvent;
import com.carrental.fleet.domain.port.outbound.Fleets;
import com.carrental.platform.NotFound;
import com.carrental.platform.ReservationId;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * One event stream per Fleet, with a snapshot every {@value #SNAPSHOT_EVERY} events and an index from
 * reservation to the Fleet that currently holds it.
 */
@Component
public class FleetEventStore implements Fleets {

    private static final int SNAPSHOT_EVERY = 50;

    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;
    private final ObjectMapper json;
    private final ApplicationEventPublisher publisher;
    private final RentalRules rules;
    private final Map<String, Class<? extends FleetEvent>> eventTypes = concreteEventTypes();
    private final ConcurrentHashMap<FleetId, ReentrantLock> locks = new ConcurrentHashMap<>();

    public FleetEventStore(JdbcClient jdbc, TransactionTemplate transactions, ObjectMapper json,
                           ApplicationEventPublisher publisher, RentalRules rules) {
        this.jdbc = jdbc;
        this.transactions = transactions;
        this.json = json;
        this.publisher = publisher;
        this.rules = rules;
    }

    @Override
    public Fleet read(FleetId fleetId) {
        return load(fleetId);
    }

    /**
     * The in-process lock stays held until the events are published, so listeners receive each Fleet's events
     * in commit order. The row lock on the stream protects the Fleet if a second instance ever runs.
     */
    @Override
    public void change(FleetId fleetId, Consumer<Fleet> command) {
        ReentrantLock lock = locks.computeIfAbsent(fleetId, key -> new ReentrantLock());
        lock.lock();
        try {
            List<StoredFleetEvent> stored = transactions.execute(status -> {
                long streamVersion = lockStream(fleetId);
                Fleet fleet = load(fleetId);
                if (fleet.version() != streamVersion) {
                    throw new IllegalStateException("Fleet %s is at version %d, its stream at %d"
                            .formatted(fleetId, fleet.version(), streamVersion));
                }
                command.accept(fleet);
                return append(streamVersion, fleet);
            });
            stored.forEach(publisher::publishEvent);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public FleetId fleetOf(ReservationId reservationId) {
        return jdbc.sql("select fleet_id from reservation_index where reservation_id = :id")
                .param("id", reservationId.value())
                .query(String.class)
                .optional()
                .map(FleetId::parse)
                .orElseThrow(() -> new NotFound("Reservation %s does not exist".formatted(reservationId)));
    }

    private long lockStream(FleetId fleetId) {
        Optional<Long> version = jdbc.sql("select version from fleet_stream where fleet_id = :id for update")
                .param("id", fleetId.toString())
                .query(Long.class)
                .optional();
        if (version.isPresent()) {
            return version.get();
        }
        jdbc.sql("insert into fleet_stream (fleet_id, version) values (:id, 0)").param("id", fleetId.toString()).update();
        return 0;
    }

    private Fleet load(FleetId fleetId) {
        Fleet fleet = jdbc.sql("select payload from fleet_snapshot where fleet_id = :id")
                .param("id", fleetId.toString())
                .query(String.class)
                .optional()
                .map(payload -> Fleet.restore(fleetId, rules, fromJson(payload, FleetSnapshot.class)))
                .orElseGet(() -> Fleet.empty(fleetId, rules));
        List<FleetEvent> newerEvents = jdbc.sql("""
                        select event_type, payload from fleet_event
                        where fleet_id = :id and version > :after order by version""")
                .param("id", fleetId.toString())
                .param("after", fleet.version())
                .query((rs, row) -> (FleetEvent) fromJson(rs.getString("payload"), eventType(rs.getString("event_type"))))
                .list();
        return fleet.replay(newerEvents);
    }

    private List<StoredFleetEvent> append(long baseVersion, Fleet fleet) {
        List<StoredFleetEvent> stored = new ArrayList<>();
        long version = baseVersion;
        for (FleetEvent event : fleet.pendingEvents()) {
            version++;
            jdbc.sql("""
                            insert into fleet_event (fleet_id, version, event_type, payload, occurred_at)
                            values (:fleet, :version, :type, :payload, :occurredAt)""")
                    .param("fleet", fleet.id().toString())
                    .param("version", version)
                    .param("type", event.getClass().getSimpleName())
                    .param("payload", toJson(event))
                    .param("occurredAt", event.occurredAt())
                    .update();
            indexReservation(fleet.id(), event);
            stored.add(new StoredFleetEvent(fleet.id(), version, event));
        }
        if (stored.isEmpty()) {
            return stored;
        }
        jdbc.sql("update fleet_stream set version = :version where fleet_id = :id")
                .param("version", version)
                .param("id", fleet.id().toString())
                .update();
        if (version / SNAPSHOT_EVERY > baseVersion / SNAPSHOT_EVERY) {
            jdbc.sql("merge into fleet_snapshot (fleet_id, version, payload) key (fleet_id) values (:id, :version, :payload)")
                    .param("id", fleet.id().toString())
                    .param("version", version)
                    .param("payload", toJson(fleet.snapshot()))
                    .update();
        }
        return stored;
    }

    private void indexReservation(FleetId fleetId, FleetEvent event) {
        switch (event) {
            case ReservationPlaced placed -> index(placed.reservationId(), fleetId);
            case ReservationTransferredIn moved -> index(moved.reservationId(), fleetId);
            default -> {
                // Other events leave the reservation where it is.
            }
        }
    }

    private void index(ReservationId reservationId, FleetId fleetId) {
        jdbc.sql("merge into reservation_index (reservation_id, fleet_id) key (reservation_id) values (:id, :fleet)")
                .param("id", reservationId.value())
                .param("fleet", fleetId.toString())
                .update();
    }

    private Class<? extends FleetEvent> eventType(String name) {
        Class<? extends FleetEvent> type = eventTypes.get(name);
        if (Objects.isNull(type)) {
            throw new IllegalStateException("Unknown Fleet event type " + name);
        }
        return type;
    }

    private String toJson(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("Cannot serialise " + value.getClass().getSimpleName(), failure);
        }
    }

    private <T> T fromJson(String payload, Class<T> type) {
        try {
            return json.readValue(payload, type);
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("Cannot read " + type.getSimpleName(), failure);
        }
    }

    private static Map<String, Class<? extends FleetEvent>> concreteEventTypes() {
        Map<String, Class<? extends FleetEvent>> types = new HashMap<>();
        Deque<Class<?>> pending = new ArrayDeque<>(List.of(FleetEvent.class));
        while (!pending.isEmpty()) {
            Class<?> type = pending.pop();
            if (type.isRecord()) {
                types.put(type.getSimpleName(), type.asSubclass(FleetEvent.class));
            } else {
                pending.addAll(Arrays.asList(type.getPermittedSubclasses()));
            }
        }
        return Map.copyOf(types);
    }
}
