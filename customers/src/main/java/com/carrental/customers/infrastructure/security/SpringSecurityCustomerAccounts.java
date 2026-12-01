package com.carrental.customers.infrastructure.security;

import com.carrental.customers.domain.port.outbound.CustomerAccounts;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.stereotype.Component;

@Component
class SpringSecurityCustomerAccounts implements CustomerAccounts {

    private final UserDetailsManager users;
    private final PasswordEncoder passwordEncoder;

    SpringSecurityCustomerAccounts(UserDetailsManager users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public boolean exists(String username) {
        return users.userExists(username);
    }

    @Override
    public void createCustomer(String username, String password) {
        users.createUser(User.withUsername(username).password(passwordEncoder.encode(password)).roles("CUSTOMER").build());
    }
}
