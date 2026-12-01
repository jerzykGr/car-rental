package com.carrental.notifications.domain;

import com.carrental.customers.domain.CustomerRegistered;
import com.carrental.fleet.domain.FleetEvent.RentalOverdue;
import com.carrental.fleet.domain.FleetEvent.ReservationAtRisk;
import com.carrental.fleet.domain.FleetEvent.ReservationCancelled;
import com.carrental.fleet.domain.FleetEvent.ReservationChanged;
import com.carrental.fleet.domain.FleetEvent.ReservationMarkedNoShow;
import com.carrental.fleet.domain.FleetEvent.ReservationPlaced;
import com.carrental.fleet.domain.FleetEvent.ReservationRiskCleared;
import com.carrental.fleet.domain.FleetEvent.ReservationTransferredIn;
import com.carrental.fleet.domain.StoredFleetEvent;
import com.carrental.payments.domain.PaymentEvent;
import com.carrental.payments.domain.PaymentEvent.PrepaymentCharged;
import com.carrental.payments.domain.PaymentEvent.PrepaymentDeclined;
import com.carrental.payments.domain.PaymentEvent.PrepaymentRefunded;
import com.carrental.payments.domain.PaymentEvent.ReturnChargesPaid;
import com.carrental.payments.domain.PaymentEvent.ReturnChargesPaymentFailed;
import com.carrental.platform.CustomerId;
import java.util.Optional;

public record Notification(CustomerId recipient, String text) {

    public static Notification welcome(CustomerRegistered registered) {
        return new Notification(registered.customerId(),
                "Welcome, %s. You can now reserve a car.".formatted(registered.customerId().value()));
    }

    /**
     * Empty for the Fleet events a customer does not hear about, such as car events.
     */
    public static Optional<Notification> about(StoredFleetEvent stored) {
        String carType = stored.fleetId().carType();
        String branch = stored.fleetId().branch();
        return switch (stored.event()) {
            case ReservationPlaced placed -> Optional.of(new Notification(placed.customerId(),
                    "Reservation %s for a %s at %s is confirmed.".formatted(placed.reservationId(), carType, branch)));
            case ReservationChanged changed -> Optional.of(new Notification(changed.customerId(),
                    "Reservation %s is changed.".formatted(changed.reservationId())));
            case ReservationTransferredIn moved -> Optional.of(new Notification(moved.customerId(),
                    "Reservation %s is now for a %s at %s.".formatted(moved.reservationId(), carType, branch)));
            case ReservationCancelled cancelled -> Optional.of(new Notification(cancelled.customerId(),
                    "Reservation %s is cancelled.".formatted(cancelled.reservationId())));
            case ReservationMarkedNoShow noShow -> Optional.of(new Notification(noShow.customerId(),
                    "You did not pick up reservation %s; it is closed.".formatted(noShow.reservationId())));
            case ReservationAtRisk atRisk -> Optional.of(new Notification(atRisk.customerId(),
                    "We may not have a car for reservation %s; our staff will contact you.".formatted(atRisk.reservationId())));
            case ReservationRiskCleared cleared -> Optional.of(new Notification(cleared.customerId(),
                    "Your car for reservation %s is secured again.".formatted(cleared.reservationId())));
            case RentalOverdue overdue -> Optional.of(new Notification(overdue.customerId(),
                    "Your rental %s is overdue; please return the car.".formatted(overdue.reservationId())));
            default -> Optional.empty();
        };
    }

    public static Notification about(PaymentEvent event) {
        String text = switch (event) {
            case PrepaymentCharged charged -> "We charged %s for reservation %s.".formatted(charged.amount().amount(), charged.reservationId());
            case PrepaymentDeclined declined -> "Your payment of %s for reservation %s was declined.".formatted(declined.amount().amount(), declined.reservationId());
            case PrepaymentRefunded refunded -> "We refunded %s for reservation %s.".formatted(refunded.amount().amount(), refunded.reservationId());
            case ReturnChargesPaid paid -> "We charged %s at return for reservation %s.".formatted(paid.amount().amount(), paid.reservationId());
            case ReturnChargesPaymentFailed failed -> "Your payment of %s at return for reservation %s failed; we will collect it at your next pickup."
                    .formatted(failed.amount().amount(), failed.reservationId());
        };
        return new Notification(event.customerId(), text);
    }
}
