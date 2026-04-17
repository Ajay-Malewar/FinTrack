package com.fintrack.accountservice.controller;

import com.fintrack.accountservice.dto.AccountDtos.*;
import com.fintrack.accountservice.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CONCEPT: In microservices, the gateway injects user info into headers.
 * Controllers extract userId and email from those headers —
 * NO need to re-validate JWT here (gateway already did it).
 *
 * Header X-User-Id    → injected by API Gateway after JWT validation
 * Header X-User-Email → injected by API Gateway after JWT validation
 */
@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
@Tag(name = "Accounts", description = "Bank account management")
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    @Operation(summary = "Open a new bank account")
    public ResponseEntity<ApiResponse<AccountResponse>> createAccount(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Email") String userEmail,
            @Valid @RequestBody CreateAccountRequest request) {

        var account = accountService.createAccount(userId, userEmail, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Account opened successfully", account));
    }

    @GetMapping
    @Operation(summary = "Get all my bank accounts")
    public ResponseEntity<ApiResponse<List<AccountResponse>>> getMyAccounts(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Email") String userEmail) {

        var accounts = accountService.getMyAccounts(userId, userEmail);
        return ResponseEntity.ok(ApiResponse.success("Accounts retrieved", accounts));
    }

    @GetMapping("/{accountNumber}")
    @Operation(summary = "Get a specific account by account number")
    public ResponseEntity<ApiResponse<AccountResponse>> getAccount(
            @PathVariable String accountNumber,
            @RequestHeader("X-User-Id") Long userId) {

        var account = accountService.getAccount(accountNumber, userId);
        return ResponseEntity.ok(ApiResponse.success("Account retrieved", account));
    }

    @DeleteMapping("/{accountNumber}")
    @Operation(summary = "Close a bank account")
    public ResponseEntity<ApiResponse<AccountResponse>> closeAccount(
            @PathVariable String accountNumber,
            @RequestHeader("X-User-Id") Long userId) {

        var account = accountService.closeAccount(accountNumber, userId);
        return ResponseEntity.ok(ApiResponse.success("Account closed successfully", account));
    }

    // Internal endpoint — called by Transaction Service (not exposed via gateway)
    @GetMapping("/internal/{accountNumber}")
    public ResponseEntity<ApiResponse<AccountResponse>> getAccountInternal(
            @PathVariable String accountNumber) {
        var account = accountService.getAccountByNumber(accountNumber);
        return ResponseEntity.ok(ApiResponse.success("OK", account));
    }
}
