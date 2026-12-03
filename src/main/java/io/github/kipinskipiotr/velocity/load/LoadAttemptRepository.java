package io.github.kipinskipiotr.velocity.load;

import io.github.kipinskipiotr.velocity.limits.CustomerActivity;
import io.github.kipinskipiotr.velocity.limits.DeclineReason;
import io.github.kipinskipiotr.velocity.money.Money;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class LoadAttemptRepository {

    private final JdbcClient jdbc;

    LoadAttemptRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    void createCustomerIfMissing(String customerId) {
        jdbc.sql("INSERT INTO customer (id) VALUES (:id) ON CONFLICT DO NOTHING")
                .param("id", customerId)
                .update();
    }

    /** Blocks until other transactions holding the lock of this customer commit or roll back. */
    void lockCustomer(String customerId) {
        jdbc.sql("SELECT id FROM customer WHERE id = :id FOR UPDATE")
                .param("id", customerId)
                .query(String.class)
                .single();
    }

    Optional<RecordedAttempt> findAttempt(String customerId, String loadId) {
        return jdbc.sql("""
                        SELECT load_id, customer_id, amount, attempted_at, accepted, decline_reason
                        FROM load_attempt
                        WHERE customer_id = :customerId AND load_id = :loadId
                        """)
                .param("customerId", customerId)
                .param("loadId", loadId)
                .query((rs, rowNum) -> new RecordedAttempt(
                        new LoadAttempt(
                                rs.getString("load_id"),
                                rs.getString("customer_id"),
                                new Money(rs.getBigDecimal("amount")),
                                rs.getObject("attempted_at", OffsetDateTime.class).toInstant()),
                        new LoadDecision(
                                rs.getString("load_id"),
                                rs.getString("customer_id"),
                                rs.getBoolean("accepted"),
                                Optional.ofNullable(rs.getString("decline_reason")).map(DeclineReason::valueOf).orElse(null))))
                .optional();
    }

    CustomerActivity findAcceptedActivity(String customerId, UtcWindows windows) {
        return jdbc.sql("""
                        SELECT
                            COALESCE(SUM(CASE WHEN attempted_at >= :dayStart AND attempted_at < :dayEnd
                                              THEN amount END), 0) AS daily_amount,
                            COALESCE(SUM(amount), 0)               AS weekly_amount,
                            COUNT(CASE WHEN attempted_at >= :dayStart AND attempted_at < :dayEnd
                                       THEN 1 END)                 AS daily_count
                        FROM load_attempt
                        WHERE customer_id = :customerId
                          AND accepted = TRUE
                          AND attempted_at >= :weekStart
                          AND attempted_at < :weekEnd
                        """)
                .param("customerId", customerId)
                .param("dayStart", utc(windows.dayStart()))
                .param("dayEnd", utc(windows.dayEnd()))
                .param("weekStart", utc(windows.weekStart()))
                .param("weekEnd", utc(windows.weekEnd()))
                .query((rs, rowNum) -> new CustomerActivity(
                        new Money(rs.getBigDecimal("daily_amount")),
                        new Money(rs.getBigDecimal("weekly_amount")),
                        rs.getInt("daily_count")))
                .single();
    }

    void save(LoadAttempt attempt, LoadDecision decision) {
        jdbc.sql("""
                        INSERT INTO load_attempt (load_id, customer_id, amount, attempted_at, accepted, decline_reason)
                        VALUES (:loadId, :customerId, :amount, :attemptedAt, :accepted, :declineReason)
                        """)
                .param("loadId", attempt.loadId())
                .param("customerId", attempt.customerId())
                .param("amount", attempt.amount().value())
                .param("attemptedAt", utc(attempt.time()))
                .param("accepted", decision.accepted())
                .param("declineReason", decision.declineReason() == null ? null : decision.declineReason().name())
                .update();
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
