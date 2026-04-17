package com.fintrack.userservice.controller;

import com.fintrack.userservice.dto.UserDtos.*;
import com.fintrack.userservice.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

/**
 * CONCEPT: Controller layer — only HTTP concerns here.
 * - Map URLs to methods
 * - Validate request bodies (@Valid)
 * - Return proper HTTP status codes
 * - NO business logic — that's the Service's job
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User registration, login, and password management")
public class AuthController {

    private final UserService userService;

    // ── PUBLIC ENDPOINTS (no token needed) ───────────────────────────

    @PostMapping("/auth/register")
    @Operation(summary = "Register a new user account")
    public ResponseEntity<ApiResponse<UserResponse>> register(
            @Valid @RequestBody RegisterRequest request) {

        var user = userService.register(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Account created successfully", user));
    }

    @PostMapping("/auth/login")
    @Operation(summary = "Login and receive JWT tokens")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request) {

        var authResponse = userService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", authResponse));
    }

    @PostMapping("/auth/forgot-password")
    @Operation(summary = "Request OTP for password reset")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        userService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.success(
                "OTP sent to your email. Check MailHog at http://localhost:8025", null));
    }

    @PostMapping("/auth/reset-password")
    @Operation(summary = "Reset password using OTP")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        userService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password reset successfully", null));
    }

    // ── PROTECTED ENDPOINTS (token required) ─────────────────────────

    @GetMapping("/users/me")
    @Operation(summary = "Get current user profile",
               security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("isAuthenticated()")  // any logged-in user
    public ResponseEntity<ApiResponse<UserResponse>> getMyProfile(
            @AuthenticationPrincipal UserDetails userDetails) {

        var profile = userService.getProfile(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Profile retrieved", profile));
    }

    @GetMapping("/admin/users")
    @Operation(summary = "List all users (Admin only)",
               security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasRole('ADMIN')")  // ADMIN role only — RBAC in action
    public ResponseEntity<ApiResponse<String>> adminOnly() {
        // Week 2 — we'll add full admin features here
        return ResponseEntity.ok(ApiResponse.success("Admin access granted", "Full user list coming in Week 2"));
    }
}
