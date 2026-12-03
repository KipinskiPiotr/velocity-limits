package io.github.kipinskipiotr.velocity.limits;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VelocityLimitsCheckerTest {

    private static final VelocityLimits LIMITS = new VelocityLimits(new BigDecimal("5000.00"), new BigDecimal("20000.00"), 3);

    private final VelocityLimitsChecker checker = new VelocityLimitsChecker(
            List.of(new DailyCountRule(), new DailyAmountRule(), new WeeklyAmountRule()));

    @ParameterizedTest
    @CsvSource({
            "0.00,    0.00,     0, 5000.00",
            "4999.99, 4999.99,  2, 0.01",
            "0.00,    15000.00, 0, 5000.00",
    })
    void acceptsLoadThatReachesLimitsExactly(String dailyAmount, String weeklyAmount, int dailyCount, String amount) {
        var activity = activity(dailyAmount, weeklyAmount, dailyCount);

        assertThat(checker.firstViolation(new BigDecimal(amount), activity, LIMITS)).isEmpty();
    }

    @Test
    void declinesWhenDailyAmountWouldBeExceeded() {
        var activity = activity("3000.00", "3000.00", 1);

        assertThat(checker.firstViolation(new BigDecimal("2000.01"), activity, LIMITS))
                .contains(DeclineReason.DAILY_AMOUNT_EXCEEDED);
    }

    @Test
    void declinesWhenWeeklyAmountWouldBeExceeded() {
        var activity = activity("0.00", "18000.00", 0);

        assertThat(checker.firstViolation(new BigDecimal("2000.01"), activity, LIMITS))
                .contains(DeclineReason.WEEKLY_AMOUNT_EXCEEDED);
    }

    @Test
    void declinesFourthLoadOfTheDayRegardlessOfAmount() {
        var activity = activity("1200.00", "1200.00", 3);

        assertThat(checker.firstViolation(new BigDecimal("0.01"), activity, LIMITS))
                .contains(DeclineReason.DAILY_COUNT_EXCEEDED);
    }

    @Test
    void reportsFirstBrokenRuleInOrder() {
        var activity = activity("5000.00", "20000.00", 3);

        assertThat(checker.firstViolation(new BigDecimal("100.00"), activity, LIMITS))
                .contains(DeclineReason.DAILY_COUNT_EXCEEDED);
    }

    @Test
    void appliesCustomerSpecificLimits() {
        var premium = new VelocityLimits(new BigDecimal("10000.00"), new BigDecimal("50000.00"), 5);
        var activity = activity("6000.00", "6000.00", 3);

        assertThat(checker.firstViolation(new BigDecimal("1000.00"), activity, premium)).isEmpty();
    }

    private static CustomerActivity activity(String dailyAmount, String weeklyAmount, int dailyCount) {
        return new CustomerActivity(new BigDecimal(dailyAmount), new BigDecimal(weeklyAmount), dailyCount);
    }
}
