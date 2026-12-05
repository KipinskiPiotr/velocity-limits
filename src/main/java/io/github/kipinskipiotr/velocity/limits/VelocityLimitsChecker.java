package io.github.kipinskipiotr.velocity.limits;

import io.github.kipinskipiotr.velocity.money.Money;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class VelocityLimitsChecker {

    /** The order decides which decline reason is stored when a load breaks several limits. */
    private static final List<VelocityRule> RULES = List.of(
            new DailyCountRule(),
            new DailyAmountRule(),
            new WeeklyAmountRule());

    public Optional<DeclineReason> firstViolation(Money amount, CustomerActivity activity, VelocityLimits limits) {
        return RULES.stream()
                .map(rule -> rule.check(amount, activity, limits))
                .flatMap(Optional::stream)
                .findFirst();
    }
}
