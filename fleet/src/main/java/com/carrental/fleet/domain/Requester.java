package com.carrental.fleet.domain;

import com.carrental.platform.CustomerId;

/**
 * Who asks for a change to a reservation. Customers act only on their own reservations; staff and the
 * platform act on any.
 */
public sealed interface Requester {

    static Requester platform() {
        return Platform.INSTANCE;
    }

    /**
     * @param staff whether the login has the staff role; otherwise the login name is the customer id
     */
    static Requester of(String username, boolean staff) {
        return staff ? new Staff(username) : new Customer(new CustomerId(username));
    }

    default boolean mayActOn(Reservation reservation) {
        return mayActFor(reservation.customerId());
    }

    default boolean mayActFor(CustomerId customerId) {
        return !(this instanceof Customer customer) || customer.id().equals(customerId);
    }

    /**
     * Only the platform may cancel a reservation whose start has passed, e.g. after a declined Prepayment.
     */
    default boolean mayActAfterStart() {
        return this instanceof Platform;
    }

    record Customer(CustomerId id) implements Requester {
    }

    record Staff(String username) implements Requester {
    }

    enum Platform implements Requester {
        INSTANCE
    }
}
