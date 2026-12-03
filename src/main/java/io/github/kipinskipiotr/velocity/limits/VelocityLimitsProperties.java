package io.github.kipinskipiotr.velocity.limits;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("velocity.limits")
record VelocityLimitsProperties(
        @NotNull @Positive BigDecimal dailyAmount,
        @NotNull @Positive BigDecimal weeklyAmount,
        @Positive int dailyCount) {
}
