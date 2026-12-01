package com.carrental.fleet.domain;

import com.carrental.platform.Money;
import java.util.Objects;

public record Quote(Money rental, Money insurance, Money dropOffFee) {

    public Quote {
        Objects.requireNonNull(rental, "rental");
        Objects.requireNonNull(insurance, "insurance");
        Objects.requireNonNull(dropOffFee, "dropOffFee");
    }

    public Money total() {
        return rental.plus(insurance).plus(dropOffFee);
    }
}
