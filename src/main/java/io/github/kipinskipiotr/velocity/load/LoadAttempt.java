package io.github.kipinskipiotr.velocity.load;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record LoadAttempt(String loadId, String customerId, BigDecimal amount, Instant time) {

    private static final int MAX_SCALE = 2;

    public LoadAttempt {
        Objects.requireNonNull(loadId, "loadId");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(time, "time");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive: " + amount);
        }
        if (amount.scale() > MAX_SCALE) {
            throw new IllegalArgumentException("amount must have at most 2 decimal places (USD cents): " + amount);
        }
    }
}
