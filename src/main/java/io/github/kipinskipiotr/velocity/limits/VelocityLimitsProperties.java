package io.github.kipinskipiotr.velocity.limits;

import io.github.kipinskipiotr.velocity.money.Money;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("velocity.limits")
record VelocityLimitsProperties(
        @NotNull Money dailyAmount,
        @NotNull Money weeklyAmount,
        @Positive int dailyCount) {
}
