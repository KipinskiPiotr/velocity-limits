package io.github.kipinskipiotr.velocity.limits;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kipinskipiotr.velocity.money.Money;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VelocityLimitsTest {

    @ParameterizedTest
    @CsvSource({"0, 20000, 3", "5000, 0, 3", "5000, 20000, 0", "-1, 20000, 3"})
    void rejectsLimitsThatAreNotPositive(String dailyAmount, String weeklyAmount, int dailyCount) {
        assertThatThrownBy(() -> new VelocityLimits(Money.of(dailyAmount), Money.of(weeklyAmount), dailyCount))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("limits must be positive");
    }
}
