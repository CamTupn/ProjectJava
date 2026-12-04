package com.scentstation;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ScentstationBackendApplication {

    public static void main(String[] args) {

        // Standardize backend timezone to UTC
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));

        SpringApplication.run(
                ScentstationBackendApplication.class,
                args
        );
    }
}
