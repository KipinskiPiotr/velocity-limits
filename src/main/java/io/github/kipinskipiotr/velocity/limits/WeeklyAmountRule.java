package io.github.kipinskipiotr.velocity.limits;

import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(3)
class WeeklyAmountRule implements VelocityRule {

    @Override
    public Optional<DeclineReason> check(BigDecimal amount, CustomerActivity activity, VelocityLimits limits) {
        return activity.weeklyAmount().add(amount).compareTo(limits.weeklyAmount()) > 0
                ? Optional.of(DeclineReason.WEEKLY_AMOUNT_EXCEEDED)
                : Optional.empty();
    }
}
