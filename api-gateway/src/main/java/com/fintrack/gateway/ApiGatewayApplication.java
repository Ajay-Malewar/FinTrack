package com.fintrack.gateway;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.util.Map;

/**
 * CONCEPT: API Gateway — single entry point
 *
 * ALL traffic from clients (Postman, React, mobile) comes to port 8080.
 * The gateway:
 *   1. Validates the JWT token (before forwarding)
 *   2. Routes the request to the right microservice
 *   3. Handles circuit breaking (fallback if a service is down)
 *   4. Adds CORS headers
 *
 * Clients NEVER call individual services directly (8081, 8082...).
 * They only know about port 8080.
 */
@SpringBootApplication
@EnableDiscoveryClient
public class ApiGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
        System.out.println("""
                
                ╔══════════════════════════════════════════════╗
                ║   API Gateway running!                       ║
                ║   All traffic → http://localhost:8080        ║
                ║   Routes:                                    ║
                ║     /api/auth/**    → user-service           ║
                ║     /api/accounts/** → account-service       ║
                ╚══════════════════════════════════════════════╝
                """);
    }
}

/**
 * CONCEPT: Gateway Filter — runs before every request is forwarded
 *
 * JwtAuthFilter validates the Bearer token.
 * If invalid → 401 Unauthorized (service never even sees the request)
 * If valid   → forward with user info added to headers
 */
@Component
@Slf4j
class JwtAuthFilter extends AbstractGatewayFilterFactory<JwtAuthFilter.Config> {

    @Value("${jwt.secret}")
    private String secret;

    // Public paths — skip JWT validation
    private static final java.util.List<String> PUBLIC_PATHS = java.util.List.of(
            "/api/auth/register",
            "/api/auth/login",
            "/api/auth/forgot-password",
            "/api/auth/reset-password",
            "/actuator"
    );

    public JwtAuthFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();
            String path = request.getPath().toString();

            // Skip auth for public endpoints
            boolean isPublic = PUBLIC_PATHS.stream().anyMatch(path::startsWith);
            if (isPublic) {
                return chain.filter(exchange);
            }

            // Check Authorization header
            String authHeader = request.getHeaders().getFirst("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }

            String token = authHeader.substring(7);

            try {
                // Validate and parse JWT
                var claims = Jwts.parser()
                        .verifyWith(getSigningKey())
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();

                String email = claims.getSubject();

                // Forward user info to downstream services via headers
                // Services can read X-User-Email without re-validating JWT
                ServerHttpRequest mutatedRequest = request.mutate()
                        .header("X-User-Email", email)
                        .header("X-User-Id", String.valueOf(claims.get("userId")))
                        .build();

                log.debug("JWT valid for: {}", email);
                return chain.filter(exchange.mutate().request(mutatedRequest).build());

            } catch (Exception e) {
                log.warn("JWT validation failed: {}", e.getMessage());
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }
        };
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(
                java.util.Base64.getEncoder().encodeToString(secret.getBytes())
        );
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public static class Config {}
}

/**
 * Fallback controller — called when a service is down (circuit breaker opens)
 * Instead of a confusing error, clients get a clear message
 */
@RestController
@RequestMapping("/fallback")
class FallbackController {

    @GetMapping("/user-service")
    public Mono<Map<String, Object>> userServiceFallback() {
        return Mono.just(Map.of(
                "success", false,
                "message", "User Service is temporarily unavailable. Please try again in a moment.",
                "code", "SERVICE_UNAVAILABLE"
        ));
    }

    @GetMapping("/account-service")
    public Mono<Map<String, Object>> accountServiceFallback() {
        return Mono.just(Map.of(
                "success", false,
                "message", "Account Service is temporarily unavailable. Please try again in a moment.",
                "code", "SERVICE_UNAVAILABLE"
        ));
    }
}
