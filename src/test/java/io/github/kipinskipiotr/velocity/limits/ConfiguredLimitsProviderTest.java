package io.github.kipinskipiotr.velocity.limits;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ConfiguredLimitsProviderTest {

    @Autowired
    CustomerLimitsProvider provider;

    @Test
    void providesLimitsFromConfiguration() {
        VelocityLimits limits = provider.limitsFor("any-customer");

        assertThat(limits.dailyAmount()).isEqualByComparingTo("5000");
        assertThat(limits.weeklyAmount()).isEqualByComparingTo("20000");
        assertThat(limits.dailyCount()).isEqualTo(3);
    }
}
