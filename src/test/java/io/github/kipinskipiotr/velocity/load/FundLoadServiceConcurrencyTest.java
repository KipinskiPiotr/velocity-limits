package io.github.kipinskipiotr.velocity.load;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kipinskipiotr.velocity.money.Money;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class FundLoadServiceConcurrencyTest {

    private static final int THREADS = 10;
    private static final Instant TIME = Instant.parse("2000-01-03T10:00:00Z");

    private final String customerId = UUID.randomUUID().toString();

    @Autowired
    FundLoadService service;

    @Autowired
    JdbcClient jdbc;

    @AfterEach
    void deleteCustomerData() {
        jdbc.sql("DELETE FROM load_attempt WHERE customer_id = :id").param("id", customerId).update();
        jdbc.sql("DELETE FROM customer WHERE id = :id").param("id", customerId).update();
    }

    @Test
    void acceptsAtMostThreeConcurrentLoadsOfOneCustomer() throws Exception {
        List<ProcessingResult> results = runConcurrently(i ->
                new LoadAttempt("load-" + i, customerId, Money.of("100.00"), TIME));

        assertThat(results).filteredOn(result -> result.decision().accepted()).hasSize(3);
    }

    @Test
    void decidesConcurrentDuplicatesOnlyOnce() throws Exception {
        List<ProcessingResult> results = runConcurrently(i ->
                new LoadAttempt("same-load", customerId, Money.of("100.00"), TIME));

        assertThat(results).filteredOn(ProcessingResult.Decided.class::isInstance).hasSize(1);
        assertThat(results).filteredOn(ProcessingResult.Duplicate.class::isInstance).hasSize(THREADS - 1);
    }

    private List<ProcessingResult> runConcurrently(IntFunction<LoadAttempt> attempts) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(THREADS)) {
            List<Future<ProcessingResult>> futures = IntStream.range(0, THREADS)
                    .mapToObj(i -> executor.submit((Callable<ProcessingResult>) () -> {
                        start.await();
                        return service.process(attempts.apply(i));
                    }))
                    .toList();
            start.countDown();
            return futures.stream().map(FundLoadServiceConcurrencyTest::await).toList();
        }
    }

    private static ProcessingResult await(Future<ProcessingResult> future) {
        try {
            return future.get();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
