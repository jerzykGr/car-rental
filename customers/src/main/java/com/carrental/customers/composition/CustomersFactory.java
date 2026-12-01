package com.carrental.customers.composition;

import com.carrental.customers.domain.RegisteringCustomers;
import com.carrental.customers.domain.port.outbound.CustomerAccounts;
import com.carrental.customers.domain.port.outbound.CustomerEvents;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CustomersFactory {

    @Bean
    RegisteringCustomers registeringCustomers(CustomerAccounts accounts, CustomerEvents events, Clock clock) {
        return new RegisteringCustomers(accounts, events, clock);
    }
}
