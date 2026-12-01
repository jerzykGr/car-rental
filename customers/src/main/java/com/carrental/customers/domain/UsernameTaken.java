package com.carrental.customers.domain;

public class UsernameTaken extends RuntimeException {

    public UsernameTaken(String username) {
        super("Username %s is taken".formatted(username));
    }
}
