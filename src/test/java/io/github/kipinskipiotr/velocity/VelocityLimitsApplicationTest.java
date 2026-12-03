package io.github.kipinskipiotr.velocity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class VelocityLimitsApplicationTest {

    @Autowired
    JdbcClient jdbc;

    @Test
    void startsWithMigratedSchema() {
        Long attempts = jdbc.sql("SELECT COUNT(*) FROM load_attempt").query(Long.class).single();

        assertThat(attempts).isZero();
    }
}
