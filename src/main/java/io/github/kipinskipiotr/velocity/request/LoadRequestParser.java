package io.github.kipinskipiotr.velocity.request;

import io.github.kipinskipiotr.velocity.load.LoadAttempt;
import io.github.kipinskipiotr.velocity.money.Money;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class LoadRequestParser {

    private static final int MAX_ID_LENGTH = 64;
    private static final Pattern AMOUNT = Pattern.compile("^\\$(\\d{1,15}(\\.\\d{1,2})?)$");

    private final JsonMapper jsonMapper;

    public LoadRequestParser(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public LoadAttempt parse(String line) {
        return toAttempt(readJson(line));
    }

    public LoadAttempt toAttempt(LoadRequest request) {
        if (request == null) {
            throw new InvalidLoadRequestException("load request is missing");
        }
        return new LoadAttempt(
                requireId(request.id(), "id"),
                requireId(request.customerId(), "customer_id"),
                parseAmount(request.loadAmount()),
                parseTime(request.time()));
    }

    private LoadRequest readJson(String line) {
        try {
            return jsonMapper.readValue(line, LoadRequest.class);
        } catch (JacksonException e) {
            throw new InvalidLoadRequestException("malformed JSON: " + e.getOriginalMessage(), e);
        }
    }

    private static String requireId(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidLoadRequestException(field + " is missing");
        }
        if (value.length() > MAX_ID_LENGTH) {
            throw new InvalidLoadRequestException(field + " is longer than " + MAX_ID_LENGTH + " characters");
        }
        return value;
    }

    private static Money parseAmount(String value) {
        if (value == null) {
            throw new InvalidLoadRequestException("load_amount is missing");
        }
        Matcher matcher = AMOUNT.matcher(value);
        if (!matcher.matches()) {
            throw new InvalidLoadRequestException("load_amount is not a dollar amount like $123.45: " + value);
        }
        Money amount = Money.of(matcher.group(1));
        if (!amount.isPositive()) {
            throw new InvalidLoadRequestException("load_amount must be greater than zero");
        }
        return amount;
    }

    private static Instant parseTime(String value) {
        if (value == null) {
            throw new InvalidLoadRequestException("time is missing");
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            throw new InvalidLoadRequestException("time is not an ISO-8601 timestamp (e.g. 2000-01-01T00:00:00Z): " + value, e);
        }
    }
}
