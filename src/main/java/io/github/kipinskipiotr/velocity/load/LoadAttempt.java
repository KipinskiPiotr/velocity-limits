package io.github.kipinskipiotr.velocity.load;

import io.github.kipinskipiotr.velocity.money.Money;
import java.time.Instant;
import java.util.Objects;

public record LoadAttempt(String loadId, String customerId, Money amount, Instant time) {

    public LoadAttempt {
        Objects.requireNonNull(loadId, "loadId");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(time, "time");
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("amount must be positive: " + amount);
        }
    }
}
