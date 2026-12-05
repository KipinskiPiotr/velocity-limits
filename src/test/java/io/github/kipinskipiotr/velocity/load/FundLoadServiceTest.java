package io.github.kipinskipiotr.velocity.load;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kipinskipiotr.velocity.limits.DeclineReason;
import io.github.kipinskipiotr.velocity.money.Money;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class FundLoadServiceTest {

    private static final String MONDAY = "2000-01-03";

    @Autowired
    FundLoadService service;

    @Autowired
    JdbcClient jdbc;

    @Test
    void acceptsLoadWithinLimits() {
        ProcessingResult result = service.process(load("1", "100", "123.45", MONDAY + "T10:00:00Z"));

        assertThat(result).isInstanceOf(ProcessingResult.Decided.class);
        assertThat(result.decision()).isEqualTo(new LoadDecision("1", "100", true, null));
    }

    @Test
    void declinesSecondLoadOf3000InOneDay() {
        accept(load("1", "100", "3000.00", MONDAY + "T10:00:00Z"));

        assertDeclined(load("2", "100", "3000.00", MONDAY + "T11:00:00Z"), DeclineReason.DAILY_AMOUNT_EXCEEDED);
    }

    @Test
    void declinesFourthLoadOf400InOneDay() {
        accept(load("1", "100", "400.00", MONDAY + "T10:00:00Z"));
        accept(load("2", "100", "400.00", MONDAY + "T11:00:00Z"));
        accept(load("3", "100", "400.00", MONDAY + "T12:00:00Z"));

        assertDeclined(load("4", "100", "400.00", MONDAY + "T13:00:00Z"), DeclineReason.DAILY_COUNT_EXCEEDED);
    }

    @Test
    void reportsDailyCountFirstWhenSeveralLimitsAreBroken() {
        accept(load("1", "100", "2000.00", MONDAY + "T10:00:00Z"));
        accept(load("2", "100", "2000.00", MONDAY + "T11:00:00Z"));
        accept(load("3", "100", "1000.00", MONDAY + "T12:00:00Z"));

        assertDeclined(load("4", "100", "100.00", MONDAY + "T13:00:00Z"), DeclineReason.DAILY_COUNT_EXCEEDED);
    }

    @Test
    void declinedLoadsDoNotCountTowardsLimits() {
        accept(load("1", "100", "3000.00", MONDAY + "T10:00:00Z"));
        assertDeclined(load("2", "100", "3000.00", MONDAY + "T11:00:00Z"), DeclineReason.DAILY_AMOUNT_EXCEEDED);

        accept(load("3", "100", "2000.00", MONDAY + "T12:00:00Z"));
    }

    @Test
    void declinedLoadsDoNotCountTowardsDailyLoadCount() {
        accept(load("1", "100", "3000.00", MONDAY + "T10:00:00Z"));
        assertDeclined(load("2", "100", "3000.00", MONDAY + "T11:00:00Z"), DeclineReason.DAILY_AMOUNT_EXCEEDED);
        accept(load("3", "100", "100.00", MONDAY + "T12:00:00Z"));

        accept(load("4", "100", "100.00", MONDAY + "T13:00:00Z"));
    }

    @Test
    void dailyLimitsResetAtMidnightUtc() {
        accept(load("1", "100", "5000.00", MONDAY + "T23:59:59Z"));

        accept(load("2", "100", "5000.00", "2000-01-04T00:00:00Z"));
    }

    @Test
    void weeklyLimitAppliesUntilSundayAndResetsOnMonday() {
        accept(load("1", "100", "5000.00", "2000-01-03T10:00:00Z"));
        accept(load("2", "100", "5000.00", "2000-01-04T10:00:00Z"));
        accept(load("3", "100", "5000.00", "2000-01-05T10:00:00Z"));
        accept(load("4", "100", "5000.00", "2000-01-06T10:00:00Z"));
        assertDeclined(load("5", "100", "0.01", "2000-01-09T23:59:59Z"), DeclineReason.WEEKLY_AMOUNT_EXCEEDED);

        accept(load("6", "100", "5000.00", "2000-01-10T00:00:00Z"));
    }

    @Test
    void duplicateLoadIsIgnoredAndReturnsFirstDecision() {
        accept(load("1", "100", "100.00", MONDAY + "T10:00:00Z"));

        ProcessingResult result = service.process(load("1", "100", "100.00", MONDAY + "T10:00:00Z"));

        assertThat(result).isInstanceOf(ProcessingResult.Duplicate.class);
        assertThat(result.decision().accepted()).isTrue();
        assertThat(storedAttempts("100")).isEqualTo(1);
    }

    @Test
    void duplicateWithSubMicrosecondTimeIsNotAConflict() {
        accept(load("1", "100", "100.00", MONDAY + "T10:00:00.123456789Z"));

        ProcessingResult result = service.process(load("1", "100", "100.00", MONDAY + "T10:00:00.123456789Z"));

        assertThat(result).isInstanceOf(ProcessingResult.Duplicate.class);
    }

    @Test
    void reportsConflictingDuplicateWhenPayloadDiffersFromFirstAttempt(CapturedOutput output) {
        accept(load("1", "100", "100.00", MONDAY + "T10:00:00Z"));

        ProcessingResult result = service.process(load("1", "100", "250.00", MONDAY + "T10:00:00Z"));

        assertThat(result).isInstanceOf(ProcessingResult.ConflictingDuplicate.class);
        assertThat(result.decision().accepted()).isTrue();
        assertThat(storedAttempts("100")).isEqualTo(1);
        assertThat(output).contains("WARN").contains("payload different from the first attempt");
    }

    @Test
    void sameLoadIdOfDifferentCustomersIsNotADuplicate() {
        accept(load("1", "100", "100.00", MONDAY + "T10:00:00Z"));

        ProcessingResult result = service.process(load("1", "200", "100.00", MONDAY + "T11:00:00Z"));

        assertThat(result).isInstanceOf(ProcessingResult.Decided.class);
    }

    @Test
    void customersHaveIndependentLimits() {
        accept(load("1", "100", "5000.00", MONDAY + "T10:00:00Z"));

        accept(load("2", "200", "5000.00", MONDAY + "T11:00:00Z"));
    }

    @Test
    void storesDeclineReason() {
        accept(load("1", "100", "3000.00", MONDAY + "T10:00:00Z"));
        service.process(load("2", "100", "3000.00", MONDAY + "T11:00:00Z"));

        String reason = jdbc.sql("SELECT decline_reason FROM load_attempt WHERE customer_id = '100' AND load_id = '2'")
                .query(String.class)
                .single();
        assertThat(reason).isEqualTo("DAILY_AMOUNT_EXCEEDED");
    }

    private void accept(LoadAttempt attempt) {
        assertThat(service.process(attempt).decision().accepted())
                .as("load %s should be accepted", attempt.loadId())
                .isTrue();
    }

    private void assertDeclined(LoadAttempt attempt, DeclineReason reason) {
        LoadDecision decision = service.process(attempt).decision();
        assertThat(decision.accepted()).isFalse();
        assertThat(decision.declineReason()).isEqualTo(reason);
    }

    private long storedAttempts(String customerId) {
        return jdbc.sql("SELECT COUNT(*) FROM load_attempt WHERE customer_id = :id")
                .param("id", customerId)
                .query(Long.class)
                .single();
    }

    private static LoadAttempt load(String loadId, String customerId, String amount, String time) {
        return new LoadAttempt(loadId, customerId, Money.of(amount), Instant.parse(time));
    }
}
