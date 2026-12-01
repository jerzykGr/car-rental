package com.carrental.customers.domain.port.outbound;

/**
 * Login accounts. A customer account gets the CUSTOMER role.
 */
public interface CustomerAccounts {

    boolean exists(String username);

    /**
     * @param password the raw password; the adapter stores only its hash
     */
    void createCustomer(String username, String password);
}
