package com.carrental.fleet.domain;

import org.apache.commons.lang3.StringUtils;

/**
 * A category of car customers reserve, e.g. Sedan, SUV, Van. Stored as data, so a new one needs no code change.
 */
public record CarType(String code, String name) {

    public CarType {
        if (StringUtils.isAnyBlank(code, name)) {
            throw new IllegalArgumentException("A car type needs a code and a name");
        }
    }
}
