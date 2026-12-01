package com.carrental.fleet.domain;

import org.apache.commons.lang3.StringUtils;

/**
 * Identifies the Fleet of one car type at one branch.
 */
public record FleetId(String branch, String carType) {

    public FleetId {
        if (StringUtils.isBlank(branch) || StringUtils.isBlank(carType)) {
            throw new IllegalArgumentException("A fleet needs a branch and a car type");
        }
    }

    public static FleetId parse(String value) {
        String[] parts = value.split("/", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Not a fleet id: " + value);
        }
        return new FleetId(parts[0], parts[1]);
    }

    public boolean isOneWayTo(String returnBranch) {
        return !branch.equals(returnBranch);
    }

    @Override
    public String toString() {
        return branch + "/" + carType;
    }
}
