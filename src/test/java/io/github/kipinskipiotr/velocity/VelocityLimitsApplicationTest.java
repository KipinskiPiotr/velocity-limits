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
    void startsWithDatabaseConnection() {
        Integer result = jdbc.sql("SELECT 1").query(Integer.class).single();

        assertThat(result).isEqualTo(1);
    }
}
