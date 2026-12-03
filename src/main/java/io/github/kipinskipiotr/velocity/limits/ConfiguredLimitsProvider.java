package io.github.kipinskipiotr.velocity.limits;

import org.springframework.stereotype.Component;

@Component
class ConfiguredLimitsProvider implements CustomerLimitsProvider {

    private final VelocityLimits limits;

    ConfiguredLimitsProvider(VelocityLimitsProperties properties) {
        this.limits = new VelocityLimits(properties.dailyAmount(), properties.weeklyAmount(), properties.dailyCount());
    }

    @Override
    public VelocityLimits limitsFor(String customerId) {
        return limits;
    }
}
