package com.carrental.fleet.domain;

import org.apache.commons.lang3.StringUtils;

/**
 * What staff record when a car comes back.
 *
 * @param damage description of new damage; blank when there is none
 */
public record ReturnReport(int kilometresDriven, int fuelMissingPercent, String damage) {

    public ReturnReport {
        if (kilometresDriven < 0) {
            throw new IllegalArgumentException("Kilometres driven cannot be negative");
        }
        if (fuelMissingPercent < 0 || fuelMissingPercent > 100) {
            throw new IllegalArgumentException("Missing fuel is a percentage from 0 to 100");
        }
        damage = StringUtils.trimToEmpty(damage);
    }

    public boolean hasDamage() {
        return !damage.isEmpty();
    }
}
