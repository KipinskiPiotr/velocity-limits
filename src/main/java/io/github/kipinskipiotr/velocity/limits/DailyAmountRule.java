package io.github.kipinskipiotr.velocity.limits;

import io.github.kipinskipiotr.velocity.money.Money;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
class DailyAmountRule implements VelocityRule {

    @Override
    public Optional<DeclineReason> check(Money amount, CustomerActivity activity, VelocityLimits limits) {
        return activity.dailyAmount().plus(amount).isGreaterThan(limits.dailyAmount())
                ? Optional.of(DeclineReason.DAILY_AMOUNT_EXCEEDED)
                : Optional.empty();
    }
}
