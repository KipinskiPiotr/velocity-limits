package io.github.kipinskipiotr.velocity.limits;

import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
class DailyAmountRule implements VelocityRule {

    @Override
    public Optional<DeclineReason> check(BigDecimal amount, CustomerActivity activity, VelocityLimits limits) {
        return activity.dailyAmount().add(amount).compareTo(limits.dailyAmount()) > 0
                ? Optional.of(DeclineReason.DAILY_AMOUNT_EXCEEDED)
                : Optional.empty();
    }
}
