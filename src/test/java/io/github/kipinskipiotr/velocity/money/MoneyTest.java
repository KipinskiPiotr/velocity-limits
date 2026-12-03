package io.github.kipinskipiotr.velocity.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MoneyTest {

    @ParameterizedTest
    @ValueSource(strings = {"5000", "5000.0", "5000.00", "5000.000", "5E+3"})
    void equalAmountsAreEqualRegardlessOfScale(String value) {
        assertThat(Money.of(value)).isEqualTo(Money.of("5000.00")).hasSameHashCodeAs(Money.of("5000.00"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.001", "4999.995"})
    void rejectsFractionsOfCents(String value) {
        assertThatThrownBy(() -> Money.of(value))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at most 2 decimal places");
    }

    @Test
    void addsAndCompares() {
        Money sum = Money.of("4999.99").plus(Money.of("0.01"));

        assertThat(sum).isEqualTo(Money.of("5000"));
        assertThat(sum.isGreaterThan(Money.of("5000"))).isFalse();
        assertThat(sum.plus(Money.of("0.01")).isGreaterThan(Money.of("5000"))).isTrue();
    }

    @Test
    void knowsWhetherItIsPositive() {
        assertThat(Money.of("0.01").isPositive()).isTrue();
        assertThat(Money.of("0").isPositive()).isFalse();
        assertThat(Money.of("-1").isPositive()).isFalse();
    }

    @Test
    void printsAsDollars() {
        assertThat(Money.of("3318.5")).hasToString("$3318.50");
        assertThat(new Money(new BigDecimal("1E+3"))).hasToString("$1000.00");
    }
}
