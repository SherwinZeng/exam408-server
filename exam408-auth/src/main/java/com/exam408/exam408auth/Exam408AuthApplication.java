package com.exam408.exam408auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@EnableDiscoveryClient
@SpringBootApplication
public class Exam408AuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(Exam408AuthApplication.class, args);
    }
}
