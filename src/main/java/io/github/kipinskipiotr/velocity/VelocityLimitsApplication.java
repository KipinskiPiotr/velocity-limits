package io.github.kipinskipiotr.velocity;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class VelocityLimitsApplication {

    public static void main(String[] args) {
        SpringApplication.run(VelocityLimitsApplication.class, args);
    }
}
