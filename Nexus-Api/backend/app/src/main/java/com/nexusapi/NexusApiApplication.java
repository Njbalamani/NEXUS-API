package com.nexusapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication(scanBasePackages = "com.nexusapi")
@EnableConfigurationProperties
public class NexusApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(NexusApiApplication.class, args);
    }
}
