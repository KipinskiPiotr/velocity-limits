package io.github.kipinskipiotr.velocity.limits;

import io.github.kipinskipiotr.velocity.money.Money;
import java.util.Optional;

public interface VelocityRule {

    Optional<DeclineReason> check(Money amount, CustomerActivity activity, VelocityLimits limits);
}
