package org.fibb.adapters;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FibbApplication {

    public static void main(String[] args) {
        SpringApplication.run(FibbApplication.class, args);
    }
}
