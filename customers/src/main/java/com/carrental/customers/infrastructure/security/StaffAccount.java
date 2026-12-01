package com.carrental.customers.infrastructure.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.stereotype.Component;

/**
 * Creates the staff account from configuration at startup.
 */
@Component
class StaffAccount implements ApplicationRunner {

    private final UserDetailsManager users;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;

    StaffAccount(UserDetailsManager users, PasswordEncoder passwordEncoder,
                 @Value("${car-rental.staff.username}") String username,
                 @Value("${car-rental.staff.password}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!users.userExists(username)) {
            users.createUser(User.withUsername(username).password(passwordEncoder.encode(password)).roles("STAFF").build());
        }
    }
}
