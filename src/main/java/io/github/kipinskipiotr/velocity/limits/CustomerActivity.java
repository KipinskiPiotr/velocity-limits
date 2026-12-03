package io.github.kipinskipiotr.velocity.limits;

import io.github.kipinskipiotr.velocity.money.Money;


/** Accepted loads of a customer in the day and the week of the attempt being evaluated. */
public record CustomerActivity(Money dailyAmount, Money weeklyAmount, int dailyCount) {
}
