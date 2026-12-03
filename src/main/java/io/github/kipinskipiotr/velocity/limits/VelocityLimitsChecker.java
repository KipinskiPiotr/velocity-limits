package io.github.kipinskipiotr.velocity.limits;

import io.github.kipinskipiotr.velocity.money.Money;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class VelocityLimitsChecker {

    private final List<VelocityRule> rules;

    public VelocityLimitsChecker(List<VelocityRule> rules) {
        this.rules = List.copyOf(rules);
    }

    /** Returns the reason from the first rule, in {@code @Order}, that the load would break. */
    public Optional<DeclineReason> firstViolation(Money amount, CustomerActivity activity, VelocityLimits limits) {
        return rules.stream()
                .map(rule -> rule.check(amount, activity, limits))
                .flatMap(Optional::stream)
                .findFirst();
    }
}
