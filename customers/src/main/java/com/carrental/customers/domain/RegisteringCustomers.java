package com.carrental.customers.domain;

import com.carrental.customers.domain.port.inbound.RegisterCustomer;
import com.carrental.customers.domain.port.outbound.CustomerAccounts;
import com.carrental.customers.domain.port.outbound.CustomerEvents;
import com.carrental.platform.CustomerId;
import java.time.Clock;

public class RegisteringCustomers implements RegisterCustomer {

    private final CustomerAccounts accounts;
    private final CustomerEvents events;
    private final Clock clock;

    public RegisteringCustomers(CustomerAccounts accounts, CustomerEvents events, Clock clock) {
        this.accounts = accounts;
        this.events = events;
        this.clock = clock;
    }

    @Override
    public CustomerId register(RegisterCustomer.Command command) {
        if (accounts.exists(command.username())) {
            throw new UsernameTaken(command.username());
        }
        accounts.createCustomer(command.username(), command.password());
        CustomerId customerId = new CustomerId(command.username());
        events.publish(new CustomerRegistered(customerId, clock.instant()));
        return customerId;
    }
}
