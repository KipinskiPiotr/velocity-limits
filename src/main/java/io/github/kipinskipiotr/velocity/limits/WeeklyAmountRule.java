package io.github.kipinskipiotr.velocity.limits;

import io.github.kipinskipiotr.velocity.money.Money;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(3)
class WeeklyAmountRule implements VelocityRule {

    @Override
    public Optional<DeclineReason> check(Money amount, CustomerActivity activity, VelocityLimits limits) {
        return activity.weeklyAmount().plus(amount).isGreaterThan(limits.weeklyAmount())
                ? Optional.of(DeclineReason.WEEKLY_AMOUNT_EXCEEDED)
                : Optional.empty();
    }
}
