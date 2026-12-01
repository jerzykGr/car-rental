package com.carrental.fleet.domain;

import org.apache.commons.lang3.StringUtils;

public record CarId(String value) {

    public CarId {
        if (StringUtils.isBlank(value)) {
            throw new IllegalArgumentException("A car needs an id");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
