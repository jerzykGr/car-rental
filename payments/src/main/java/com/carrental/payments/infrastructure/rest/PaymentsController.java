package com.carrental.payments.infrastructure.rest;

import com.carrental.fleet.domain.Requester;
import com.carrental.payments.infrastructure.readmodel.PaymentReadModels;
import com.carrental.payments.infrastructure.readmodel.ReservationPaymentsView;
import com.carrental.platform.CustomerId;
import com.carrental.platform.ReservationId;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PaymentsController {

    private final PaymentReadModels readModels;

    PaymentsController(PaymentReadModels readModels) {
        this.readModels = readModels;
    }

    @GetMapping("/reservations/{id}/payments")
    ReservationPaymentsView payments(@PathVariable UUID id, Authentication authentication) {
        boolean staff = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_STAFF".equals(authority.getAuthority()));
        return readModels.reservationPayments(new ReservationId(id), Requester.of(authentication.getName(), staff));
    }

    @GetMapping("/customers/{customerId}/payments")
    @PreAuthorize("hasRole('STAFF') or #customerId == authentication.name")
    List<ReservationPaymentsView> paymentsOf(@PathVariable String customerId) {
        return readModels.paymentsOf(new CustomerId(customerId));
    }
}
