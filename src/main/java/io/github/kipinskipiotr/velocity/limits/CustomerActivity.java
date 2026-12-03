package io.github.kipinskipiotr.velocity.limits;

import java.math.BigDecimal;

/** Accepted loads of a customer in the day and the week of the attempt being evaluated. */
public record CustomerActivity(BigDecimal dailyAmount, BigDecimal weeklyAmount, int dailyCount) {
}
