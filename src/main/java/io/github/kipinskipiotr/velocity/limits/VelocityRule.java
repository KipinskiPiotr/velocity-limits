package io.github.kipinskipiotr.velocity.limits;

import java.math.BigDecimal;
import java.util.Optional;

public interface VelocityRule {

    Optional<DeclineReason> check(BigDecimal amount, CustomerActivity activity, VelocityLimits limits);
}
