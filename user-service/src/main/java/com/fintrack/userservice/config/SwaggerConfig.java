package com.fintrack.userservice.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI config — adds a padlock button to enter JWT token
 * Visit: http://localhost:8081/swagger-ui.html
 * Click "Authorize" → paste your token → all secured endpoints unlock
 */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "FinTrack User Service API",
        version = "1.0",
        description = "User registration, authentication, and profile management"
))
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT"
)
public class SwaggerConfig {
}
