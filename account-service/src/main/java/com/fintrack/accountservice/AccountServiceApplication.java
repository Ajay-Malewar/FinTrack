package com.fintrack.accountservice;

import com.fintrack.accountservice.dto.AccountDtos.ApiResponse;
import com.fintrack.accountservice.dto.AccountDtos.UserInfo;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@SpringBootApplication
@EnableDiscoveryClient   // registers with Eureka
@EnableFeignClients      // scans for @FeignClient interfaces
public class AccountServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AccountServiceApplication.class, args);
        System.out.println("""
                
                ╔══════════════════════════════════════════════╗
                ║   Account Service running!                   ║
                ║   Port    → http://localhost:8082            ║
                ║   Swagger → http://localhost:8082/swagger-ui.html ║
                ║   Registered with Eureka at :8761            ║
                ╚══════════════════════════════════════════════╝
                """);
    }
}

@Configuration
@EnableJpaAuditing
class AccountConfig {}

@OpenAPIDefinition(info = @Info(
        title = "FinTrack Account Service API",
        version = "1.0",
        description = "Bank account management — open, view, close accounts"
))
@Configuration
class SwaggerConfig {}

// Global exception handler
@RestControllerAdvice
@Slf4j
class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Object>> handleIllegal(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiResponse<Object>> handleIllegalState(IllegalStateException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<ApiResponse<Object>> handleSecurity(SecurityException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleGeneral(Exception ex) {
        log.error("Unexpected error: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("Something went wrong"));
    }
}
