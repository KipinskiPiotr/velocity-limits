package io.github.kipinskipiotr.velocity.load;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import io.github.kipinskipiotr.velocity.limits.CustomerLimitsProvider;
import io.github.kipinskipiotr.velocity.limits.VelocityLimits;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class FundLoadServiceCustomerLimitsTest {

    @Autowired
    FundLoadService service;

    @MockitoBean
    CustomerLimitsProvider limitsProvider;

    @Test
    void appliesLimitsOfTheCustomer() {
        given(limitsProvider.limitsFor("premium"))
                .willReturn(new VelocityLimits(new BigDecimal("10000"), new BigDecimal("50000"), 5));
        given(limitsProvider.limitsFor("basic"))
                .willReturn(new VelocityLimits(new BigDecimal("1000"), new BigDecimal("2000"), 1));

        assertThat(service.process(load("premium", "8000.00")).decision().accepted()).isTrue();
        assertThat(service.process(load("basic", "8000.00")).decision().accepted()).isFalse();
    }

    private static LoadAttempt load(String customerId, String amount) {
        return new LoadAttempt("1", customerId, new BigDecimal(amount), Instant.parse("2000-01-03T10:00:00Z"));
    }
}
