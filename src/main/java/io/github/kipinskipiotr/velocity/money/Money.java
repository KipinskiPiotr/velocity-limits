package io.github.kipinskipiotr.velocity.money;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * An amount in USD, kept at a scale of 2, so equal amounts are {@code equals} regardless of how they were written
 * ({@code 5000}, {@code 5000.0} and {@code 5000.00}). Amounts with more than 2 decimal places are rejected.
 */
public record Money(BigDecimal value) implements Comparable<Money> {

    private static final int SCALE = 2;

    public static final Money ZERO = new Money(BigDecimal.ZERO);

    public Money {
        Objects.requireNonNull(value, "value");
        if (value.stripTrailingZeros().scale() > SCALE) {
            throw new IllegalArgumentException("amount must have at most 2 decimal places (USD cents): " + value);
        }
        value = value.setScale(SCALE);
    }

    public static Money of(String value) {
        return new Money(new BigDecimal(value));
    }

    public Money plus(Money other) {
        return new Money(value.add(other.value));
    }

    public boolean isPositive() {
        return value.signum() > 0;
    }

    public boolean isGreaterThan(Money other) {
        return compareTo(other) > 0;
    }

    @Override
    public int compareTo(Money other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return "$" + value.toPlainString();
    }
}
