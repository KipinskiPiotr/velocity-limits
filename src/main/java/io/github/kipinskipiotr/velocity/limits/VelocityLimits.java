package io.github.kipinskipiotr.velocity.limits;

import io.github.kipinskipiotr.velocity.money.Money;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("velocity.limits")
public record VelocityLimits(Money dailyAmount, Money weeklyAmount, int dailyCount) {

    public VelocityLimits {
        Objects.requireNonNull(dailyAmount, "dailyAmount");
        Objects.requireNonNull(weeklyAmount, "weeklyAmount");
        if (!dailyAmount.isPositive() || !weeklyAmount.isPositive() || dailyCount <= 0) {
            throw new IllegalArgumentException("limits must be positive: daily amount %s, weekly amount %s, daily count %d"
                    .formatted(dailyAmount, weeklyAmount, dailyCount));
        }
    }
}
