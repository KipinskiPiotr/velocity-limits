package io.github.kipinskipiotr.velocity.load;

import io.github.kipinskipiotr.velocity.money.Money;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/** {@code time} is truncated to microseconds, the precision of the database, so a stored attempt equals the one sent. */
public record LoadAttempt(String loadId, String customerId, Money amount, Instant time) {

    public LoadAttempt {
        Objects.requireNonNull(loadId, "loadId");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(time, "time");
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("amount must be positive: " + amount);
        }
        time = time.truncatedTo(ChronoUnit.MICROS);
    }
}
