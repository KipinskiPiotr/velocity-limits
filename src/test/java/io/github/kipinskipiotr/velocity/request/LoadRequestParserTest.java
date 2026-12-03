package io.github.kipinskipiotr.velocity.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kipinskipiotr.velocity.load.LoadAttempt;
import io.github.kipinskipiotr.velocity.money.Money;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

class LoadRequestParserTest {

    private final LoadRequestParser parser = new LoadRequestParser(JsonMapper.builder().build());

    @Test
    void parsesValidLine() {
        LoadAttempt attempt = parser.parse(
                "{\"id\":\"15887\",\"customer_id\":\"528\",\"load_amount\":\"$3318.47\",\"time\":\"2000-01-01T00:00:00Z\"}");

        assertThat(attempt.loadId()).isEqualTo("15887");
        assertThat(attempt.customerId()).isEqualTo("528");
        assertThat(attempt.amount()).isEqualTo(Money.of("3318.47"));
        assertThat(attempt.time()).isEqualTo(Instant.parse("2000-01-01T00:00:00Z"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"$100", "$100.5", "$0.01"})
    void acceptsAmountsWithUpToTwoDecimals(String amount) {
        assertThat(parser.parse(line("1", "1", amount, "2000-01-01T00:00:00Z")).amount().isPositive()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"100.00", "-$5.00", "$-5.00", "$1.234", "$0.00", "$abc", "$", "$1,000.00"})
    void rejectsInvalidAmount(String amount) {
        assertThatThrownBy(() -> parser.parse(line("1", "1", amount, "2000-01-01T00:00:00Z")))
                .isInstanceOf(InvalidLoadRequestException.class)
                .hasMessageContaining("load_amount");
    }

    @Test
    void rejectsMalformedJson() {
        assertThatThrownBy(() -> parser.parse("{\"id\":\"1\","))
                .isInstanceOf(InvalidLoadRequestException.class)
                .hasMessageStartingWith("malformed JSON");
    }

    @Test
    void rejectsJsonNull() {
        assertThatThrownBy(() -> parser.parse("null"))
                .isInstanceOf(InvalidLoadRequestException.class)
                .hasMessage("load request is missing");
    }

    @Test
    void rejectsMissingCustomerId() {
        assertThatThrownBy(() -> parser.parse("{\"id\":\"1\",\"load_amount\":\"$1.00\",\"time\":\"2000-01-01T00:00:00Z\"}"))
                .isInstanceOf(InvalidLoadRequestException.class)
                .hasMessage("customer_id is missing");
    }

    @Test
    void rejectsTooLongId() {
        assertThatThrownBy(() -> parser.parse(line("x".repeat(65), "1", "$1.00", "2000-01-01T00:00:00Z")))
                .isInstanceOf(InvalidLoadRequestException.class)
                .hasMessageContaining("id is longer than 64");
    }

    @ParameterizedTest
    @ValueSource(strings = {"2000-01-01", "2000-01-01T00:00:00", "yesterday"})
    void rejectsInvalidTime(String time) {
        assertThatThrownBy(() -> parser.parse(line("1", "1", "$1.00", time)))
                .isInstanceOf(InvalidLoadRequestException.class)
                .hasMessageContaining("time");
    }

    private static String line(String id, String customerId, String amount, String time) {
        return "{\"id\":\"%s\",\"customer_id\":\"%s\",\"load_amount\":\"%s\",\"time\":\"%s\"}"
                .formatted(id, customerId, amount, time);
    }
}
