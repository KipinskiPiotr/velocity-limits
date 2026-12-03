package io.github.kipinskipiotr.velocity.config;

import java.sql.SQLException;
import org.h2.tools.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Exposes the in-memory database to external tools (e.g. an IDE) at jdbc:h2:tcp://localhost:{port}/mem:velocity. */
@Configuration
@Profile("local")
class H2TcpServerConfig {

    @Bean(initMethod = "start", destroyMethod = "stop")
    Server h2TcpServer(@Value("${h2.tcp-port:9092}") int port) throws SQLException {
        return Server.createTcpServer("-tcp", "-tcpPort", String.valueOf(port));
    }
}
