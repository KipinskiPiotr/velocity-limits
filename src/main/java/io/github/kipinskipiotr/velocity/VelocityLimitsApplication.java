package io.github.kipinskipiotr.velocity;

import java.util.Arrays;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
@ConfigurationPropertiesScan
public class VelocityLimitsApplication {

    public static void main(String[] args) {
        boolean fileMode = isFileMode(args);
        ConfigurableApplicationContext context = new SpringApplicationBuilder(VelocityLimitsApplication.class)
                .web(fileMode ? WebApplicationType.NONE : WebApplicationType.SERVLET)
                .run(args);
        if (fileMode) {
            System.exit(SpringApplication.exit(context));
        }
    }

    static boolean isFileMode(String[] args) {
        return Arrays.stream(args).anyMatch(arg -> arg.startsWith("--input="));
    }
}
