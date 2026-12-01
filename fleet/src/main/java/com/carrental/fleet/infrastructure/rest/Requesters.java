package com.carrental.fleet.infrastructure.rest;

import com.carrental.fleet.domain.Requester;
import com.carrental.platform.CustomerId;
import org.springframework.security.core.Authentication;

/**
 * Turns the authenticated user into a Requester; the login name is the customer id.
 */
final class Requesters {

    private Requesters() {
    }

    static Requester of(Authentication authentication) {
        boolean staff = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_STAFF".equals(authority.getAuthority()));
        return Requester.of(authentication.getName(), staff);
    }

    static Requester.Customer customer(Authentication authentication) {
        return new Requester.Customer(new CustomerId(authentication.getName()));
    }
}
