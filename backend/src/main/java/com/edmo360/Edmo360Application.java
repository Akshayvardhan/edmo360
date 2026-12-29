package com.edmo360;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class Edmo360Application {

    public static void main(String[] args) {
        SpringApplication.run(Edmo360Application.class, args);
    }
}
