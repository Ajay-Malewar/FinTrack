package com.fintrack.userservice.controller;

import com.fintrack.userservice.dto.UserDtos.ApiResponse;
import com.fintrack.userservice.dto.UserDtos.UserResponse;
import com.fintrack.userservice.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal endpoints — called by OTHER microservices, not by clients.
 * These bypass the gateway's JWT filter (internal service-to-service calls).
 * In production, secure with service mesh (Istio) or internal network rules.
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "Internal", description = "Internal endpoints for service-to-service communication")
public class InternalUserController {

    private final UserService userService;

    @GetMapping("/internal")
    @Operation(summary = "Get user by email — called by Account/Transaction services")
    public ResponseEntity<ApiResponse<UserResponse>> getUserByEmail(
            @RequestParam String email) {
        var user = userService.getProfile(email);
        return ResponseEntity.ok(ApiResponse.success("OK", user));
    }
}
