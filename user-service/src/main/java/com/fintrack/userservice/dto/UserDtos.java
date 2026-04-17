package com.fintrack.userservice.dto;

import com.fintrack.userservice.model.User;
import jakarta.validation.constraints.*;

/**
 * DTOs as Java 21 Records — immutable, no boilerplate, perfect for API contracts.
 * This is a key Java 21 feature to show in interviews.
 */
public class UserDtos {

    // ── Request DTOs (what the client sends) ──────────────────────────────

    public record RegisterRequest(
            @NotBlank(message = "First name is required")
            String firstName,

            @NotBlank(message = "Last name is required")
            String lastName,

            @Email(message = "Invalid email format")
            @NotBlank(message = "Email is required")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, message = "Password must be at least 8 characters")
            String password,

            @Pattern(regexp = "^[0-9]{10}$", message = "Phone must be 10 digits")
            String phone
    ) {}

    public record LoginRequest(
            @Email @NotBlank String email,
            @NotBlank String password
    ) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8) String newPassword
    ) {}

    public record ForgotPasswordRequest(
            @Email @NotBlank String email
    ) {}

    public record ResetPasswordRequest(
            @Email @NotBlank String email,
            @NotBlank String otp,
            @NotBlank @Size(min = 8) String newPassword
    ) {}

    // ── Response DTOs (what the server returns) ───────────────────────────

    public record AuthResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresIn,
            UserResponse user
    ) {
        // Factory method — clean way to build a standard auth response
        public static AuthResponse of(String access, String refresh, long expiry, UserResponse user) {
            return new AuthResponse(access, refresh, "Bearer", expiry, user);
        }
    }

    public record UserResponse(
            Long id,
            String firstName,
            String lastName,
            String email,
            String phone,
            String status
    ) {
        // Factory method — converts entity to DTO without exposing password
        public static UserResponse from(User user) {
            return new UserResponse(
                    user.getId(),
                    user.getFirstName(),
                    user.getLastName(),
                    user.getEmail(),
                    user.getPhone(),
                    user.getStatus().name()
            );
        }
    }

    public record ApiResponse<T>(
            boolean success,
            String message,
            T data
    ) {
        public static <T> ApiResponse<T> success(String message, T data) {
            return new ApiResponse<>(true, message, data);
        }
        public static <T> ApiResponse<T> error(String message) {
            return new ApiResponse<>(false, message, null);
        }
    }
}
