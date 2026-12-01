package com.carrental.fleet.infrastructure.rest;

import com.carrental.fleet.domain.AvailabilityCalendar;
import com.carrental.fleet.domain.ReservationTerms;
import com.carrental.fleet.domain.port.inbound.CancelReservation;
import com.carrental.fleet.domain.port.inbound.ChangeReservation;
import com.carrental.fleet.domain.port.inbound.PlaceReservation;
import com.carrental.fleet.domain.port.inbound.TransferReservation;
import com.carrental.fleet.infrastructure.readmodel.FleetReadModels;
import com.carrental.fleet.infrastructure.readmodel.ReservationView;
import com.carrental.platform.ReservationId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReservationController {

    private final PlaceReservation placeReservation;
    private final ChangeReservation changeReservation;
    private final TransferReservation transferReservation;
    private final CancelReservation cancelReservation;
    private final FleetReadModels readModels;

    ReservationController(PlaceReservation placeReservation, ChangeReservation changeReservation,
                          TransferReservation transferReservation, CancelReservation cancelReservation,
                          FleetReadModels readModels) {
        this.placeReservation = placeReservation;
        this.changeReservation = changeReservation;
        this.transferReservation = transferReservation;
        this.cancelReservation = cancelReservation;
        this.readModels = readModels;
    }

    @GetMapping("/fleets/{branch}/{carType}/availability")
    AvailabilityCalendar availability(@PathVariable String branch, @PathVariable String carType,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                      @RequestParam int days) {
        return readModels.availability(branch, carType, from, to, days);
    }

    @PostMapping("/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    TermsResponse place(@Valid @RequestBody NewReservation request, Authentication authentication) {
        PlaceReservation.Result placed = placeReservation.place(new PlaceReservation.Command(
                Requesters.customer(authentication), request.branch(), request.carType(), request.start(), request.days(),
                request.returnBranch(), request.insured(), request.prepaid()));
        return TermsResponse.of(placed.reservationId(), placed.terms());
    }

    @GetMapping("/reservations")
    @PreAuthorize("hasRole('CUSTOMER')")
    List<ReservationView> myReservations(Authentication authentication) {
        return readModels.reservationsOf(Requesters.customer(authentication).id());
    }

    @GetMapping("/reservations/{id}")
    ReservationView reservation(@PathVariable UUID id, Authentication authentication) {
        return readModels.reservation(new ReservationId(id), Requesters.of(authentication));
    }

    @PutMapping("/reservations/{id}")
    TermsResponse change(@PathVariable UUID id, @Valid @RequestBody NewTerms request, Authentication authentication) {
        ReservationId reservationId = new ReservationId(id);
        ReservationTerms terms = changeReservation.change(new ChangeReservation.Command(Requesters.of(authentication),
                reservationId, request.start(), request.days(), request.returnBranch(), request.insured()));
        return TermsResponse.of(reservationId, terms);
    }

    @PostMapping("/reservations/{id}/transfer")
    TermsResponse transfer(@PathVariable UUID id, @Valid @RequestBody NewReservation request, Authentication authentication) {
        ReservationId reservationId = new ReservationId(id);
        ReservationTerms terms = transferReservation.transfer(new TransferReservation.Command(Requesters.of(authentication),
                reservationId, request.branch(), request.carType(), request.start(), request.days(), request.returnBranch(),
                request.insured()));
        return TermsResponse.of(reservationId, terms);
    }

    @DeleteMapping("/reservations/{id}")
    void cancel(@PathVariable UUID id, Authentication authentication) {
        cancelReservation.cancel(CancelReservation.Command.requestedBy(Requesters.of(authentication), new ReservationId(id)));
    }

    /**
     * @param start local date-time at the pickup branch
     */
    record NewReservation(@NotBlank String branch, @NotBlank String carType, @NotNull LocalDateTime start,
                          @Min(1) int days, String returnBranch, boolean insured, boolean prepaid) {
    }

    record NewTerms(@NotNull LocalDateTime start, @Min(1) int days, String returnBranch, boolean insured) {
    }

    record TermsResponse(UUID reservationId, Instant start, Instant end, String returnBranch, boolean insured,
                         BigDecimal total) {

        static TermsResponse of(ReservationId reservationId, ReservationTerms terms) {
            return new TermsResponse(reservationId.value(), terms.period().start(), terms.period().end(),
                    terms.returnBranch(), terms.insured(), terms.quote().total().amount());
        }
    }
}
