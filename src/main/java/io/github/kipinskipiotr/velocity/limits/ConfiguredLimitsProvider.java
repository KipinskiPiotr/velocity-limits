package io.github.kipinskipiotr.velocity.limits;

import org.springframework.stereotype.Component;

@Component
class ConfiguredLimitsProvider implements CustomerLimitsProvider {

    private final VelocityLimits limits;

    ConfiguredLimitsProvider(VelocityLimits limits) {
        this.limits = limits;
    }

    @Override
    public VelocityLimits limitsFor(String customerId) {
        return limits;
    }
}
