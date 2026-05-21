package com.exam408.exam408gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@EnableDiscoveryClient
@SpringBootApplication
public class Exam408GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(Exam408GatewayApplication.class, args);
    }

}
