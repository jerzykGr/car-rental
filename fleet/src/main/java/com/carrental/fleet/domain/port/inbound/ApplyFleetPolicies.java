package com.carrental.fleet.domain.port.inbound;

import com.carrental.fleet.domain.StoredFleetEvent;

/**
 * Home Branch Policy and Transfer Policy: the Fleet changes that follow a committed Fleet event.
 */
public interface ApplyFleetPolicies {

    void applyPolicies(StoredFleetEvent stored);
}
