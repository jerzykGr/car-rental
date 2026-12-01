package com.carrental.customers.domain.port.outbound;

import com.carrental.customers.domain.CustomerRegistered;

public interface CustomerEvents {

    void publish(CustomerRegistered event);
}
