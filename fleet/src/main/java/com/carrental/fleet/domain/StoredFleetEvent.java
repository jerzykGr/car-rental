package com.carrental.fleet.domain;

/**
 * A Fleet event after its transaction committed, as published to listeners in commit order.
 */
public record StoredFleetEvent(FleetId fleetId, long version, FleetEvent event) {

    /**
     * Unique across all Fleets; consumers use it to recognise an event delivered twice.
     */
    public String key() {
        return fleetId + "@" + version;
    }
}
