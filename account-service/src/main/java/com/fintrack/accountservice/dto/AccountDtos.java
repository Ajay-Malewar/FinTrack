package com.fintrack.accountservice.dto;

import com.fintrack.accountservice.model.Account;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class AccountDtos {

    // ── Request DTOs ──────────────────────────────────────────────────

    public record CreateAccountRequest(
            @NotNull(message = "Account type is required")
            Account.AccountType accountType,

            String branchName
    ) {}

    public record DepositRequest(
            @NotNull @Positive(message = "Amount must be positive")
            BigDecimal amount,
            String description
    ) {}

    // ── Response DTOs ─────────────────────────────────────────────────

    public record AccountResponse(
            Long id,
            String accountNumber,
            Long userId,
            String ownerName,          // fetched from User Service via Feign
            Account.AccountType accountType,
            Account.AccountStatus status,
            BigDecimal balance,
            BigDecimal minimumBalance,
            String ifscCode,
            String branchName,
            LocalDateTime createdAt
    ) {
        public static AccountResponse from(Account account, String ownerName) {
            return new AccountResponse(
                    account.getId(),
                    account.getAccountNumber(),
                    account.getUserId(),
                    ownerName,
                    account.getAccountType(),
                    account.getStatus(),
                    account.getBalance(),
                    account.getMinimumBalance(),
                    account.getIfscCode(),
                    account.getBranchName(),
                    account.getCreatedAt()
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

    // DTO for receiving user info FROM User Service via Feign
    public record UserInfo(
            Long id,
            String firstName,
            String lastName,
            String email
    ) {
        public String fullName() {
            return firstName + " " + lastName;
        }
    }
}
