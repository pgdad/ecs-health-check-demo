package com.demo.ecshealthcheck;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties
public class EcsHealthCheckApplication {

    public static void main(String[] args) {
        SpringApplication.run(EcsHealthCheckApplication.class, args);
    }
}
