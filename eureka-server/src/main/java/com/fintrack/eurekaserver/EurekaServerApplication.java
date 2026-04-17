package com.fintrack.eurekaserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * CONCEPT: Eureka Server — Service Registry
 *
 * Problem it solves:
 * Without Eureka, every microservice needs to HARDCODE the URLs of other services.
 * e.g. Account Service hardcodes "http://localhost:8081" to call User Service.
 * This breaks in production where IPs change dynamically.
 *
 * With Eureka:
 * 1. Every service REGISTERS itself on startup → "I am user-service, I am at 8081"
 * 2. Services DISCOVER each other by name → "Give me the address of account-service"
 * 3. Eureka handles load balancing if multiple instances run
 *
 * Dashboard: http://localhost:8761
 */
@SpringBootApplication
@EnableEurekaServer   // This ONE annotation turns this into a full service registry
public class EurekaServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(EurekaServerApplication.class, args);
        System.out.println("""
                
                ╔══════════════════════════════════════╗
                ║   Eureka Server running!             ║
                ║   Dashboard → http://localhost:8761  ║
                ╚══════════════════════════════════════╝
                """);
    }
}
