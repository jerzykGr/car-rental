package com.carrental.platform;

import org.apache.commons.lang3.StringUtils;

/**
 * The customer's login name.
 */
public record CustomerId(String value) {

    public CustomerId {
        if (StringUtils.isBlank(value)) {
            throw new IllegalArgumentException("A customer needs an id");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
