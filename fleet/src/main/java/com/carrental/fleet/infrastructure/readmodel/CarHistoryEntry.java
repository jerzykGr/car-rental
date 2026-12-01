package com.carrental.fleet.infrastructure.readmodel;

import java.time.Instant;

public record CarHistoryEntry(String carId, String eventType, Instant occurredAt, String details) {
}
