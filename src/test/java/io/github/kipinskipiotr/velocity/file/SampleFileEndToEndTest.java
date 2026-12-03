package io.github.kipinskipiotr.velocity.file;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kipinskipiotr.velocity.VelocityLimitsApplication;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

class SampleFileEndToEndTest {

    @Test
    void producesExpectedOutputForSampleInput(@TempDir Path tempDir) throws Exception {
        Path output = tempDir.resolve("output.txt");

        try (ConfigurableApplicationContext ignored = new SpringApplicationBuilder(VelocityLimitsApplication.class)
                .web(WebApplicationType.NONE)
                .run("--input=samples/input.txt",
                        "--output=" + output,
                        "--spring.datasource.url=jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")) {

            assertThat(Files.readAllLines(output))
                    .containsExactlyElementsOf(Files.readAllLines(Path.of("samples/expected-output.txt")));
        }
    }
}
