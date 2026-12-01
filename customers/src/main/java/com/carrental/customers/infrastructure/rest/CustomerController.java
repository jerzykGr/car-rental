package com.carrental.customers.infrastructure.rest;

import com.carrental.customers.domain.UsernameTaken;
import com.carrental.customers.domain.port.inbound.RegisterCustomer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CustomerController {

    private final RegisterCustomer registerCustomer;

    CustomerController(RegisterCustomer registerCustomer) {
        this.registerCustomer = registerCustomer;
    }

    @PostMapping("/customers")
    @ResponseStatus(HttpStatus.CREATED)
    Registered register(@Valid @RequestBody Registration registration) {
        return new Registered(registerCustomer.register(
                new RegisterCustomer.Command(registration.username(), registration.password())).value());
    }

    @ExceptionHandler(UsernameTaken.class)
    ResponseEntity<ProblemDetail> usernameTaken(UsernameTaken taken) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, taken.getMessage()));
    }

    record Registration(@NotBlank String username, @NotBlank String password) {
    }

    record Registered(String customerId) {
    }
}
