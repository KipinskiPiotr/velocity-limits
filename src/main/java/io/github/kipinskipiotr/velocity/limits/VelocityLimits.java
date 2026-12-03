package io.github.kipinskipiotr.velocity.limits;

import java.math.BigDecimal;

public record VelocityLimits(BigDecimal dailyAmount, BigDecimal weeklyAmount, int dailyCount) {
}
