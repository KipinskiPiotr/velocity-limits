package io.github.kipinskipiotr.velocity.load;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LoadAttemptTest {

    private static final Instant TIME = Instant.parse("2000-01-03T10:00:00Z");

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "100", "100.5", "4999.99"})
    void acceptsPositiveAmountWithUpToTwoDecimals(String amount) {
        assertThatNoException().isThrownBy(() -> new LoadAttempt("1", "1", new BigDecimal(amount), TIME));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-1.00"})
    void rejectsNonPositiveAmount(String amount) {
        assertThatThrownBy(() -> new LoadAttempt("1", "1", new BigDecimal(amount), TIME))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("positive");
    }

    @Test
    void rejectsFractionsOfACent() {
        assertThatThrownBy(() -> new LoadAttempt("1", "1", new BigDecimal("4999.995"), TIME))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at most 2 decimal places");
    }
}
