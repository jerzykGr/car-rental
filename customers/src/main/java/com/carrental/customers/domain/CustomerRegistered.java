package com.carrental.customers.domain;

import com.carrental.platform.CustomerId;
import java.time.Instant;

public record CustomerRegistered(CustomerId customerId, Instant occurredAt) {
}
