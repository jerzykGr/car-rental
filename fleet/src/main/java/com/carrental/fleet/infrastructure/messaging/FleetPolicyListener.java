package com.carrental.fleet.infrastructure.messaging;

import com.carrental.fleet.domain.StoredFleetEvent;
import com.carrental.fleet.domain.port.inbound.ApplyFleetPolicies;
import com.carrental.platform.SerialPerKeyExecutor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Applies the policies off the committing thread, one Fleet's events at a time and in commit order.
 */
@Component
class FleetPolicyListener {

    private final ApplyFleetPolicies applyFleetPolicies;
    private final SerialPerKeyExecutor executor = new SerialPerKeyExecutor("fleet-policies");

    FleetPolicyListener(ApplyFleetPolicies applyFleetPolicies) {
        this.applyFleetPolicies = applyFleetPolicies;
    }

    @EventListener
    void on(StoredFleetEvent stored) {
        executor.submit(stored.fleetId(), () -> applyFleetPolicies.applyPolicies(stored));
    }
}
