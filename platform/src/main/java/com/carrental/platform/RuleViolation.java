package com.carrental.platform;

/**
 * A request that breaks a business rule, e.g. no free car for the period. Nothing was changed.
 */
public class RuleViolation extends RuntimeException {

    public RuleViolation(String message) {
        super(message);
    }
}
