package io.github.kipinskipiotr.velocity.limits;

import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
class DailyCountRule implements VelocityRule {

    @Override
    public Optional<DeclineReason> check(BigDecimal amount, CustomerActivity activity, VelocityLimits limits) {
        return activity.dailyCount() >= limits.dailyCount()
                ? Optional.of(DeclineReason.DAILY_COUNT_EXCEEDED)
                : Optional.empty();
    }
}
