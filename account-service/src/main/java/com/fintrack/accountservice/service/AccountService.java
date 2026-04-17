package com.fintrack.accountservice.service;

import com.fintrack.accountservice.client.UserServiceClient;
import com.fintrack.accountservice.dto.AccountDtos.*;
import com.fintrack.accountservice.model.Account;
import com.fintrack.accountservice.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * CONCEPT: Service communicating with another microservice
 *
 * This service needs user details (name) to include in account responses.
 * It calls User Service via Feign — completely transparent, just a method call.
 * If User Service is down, the Feign fallback kicks in automatically.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserServiceClient userServiceClient;

    private static final AtomicLong accountCounter = new AtomicLong(1);

    // ── CREATE ACCOUNT ───────────────────────────────────────────────

    @Transactional
    public AccountResponse createAccount(Long userId, String userEmail, CreateAccountRequest request) {

        // Max 3 active accounts per user — business rule
        long activeAccounts = accountRepository.countActiveAccountsByUserId(userId);
        if (activeAccounts >= 3) {
            throw new IllegalStateException("Maximum 3 active accounts allowed per customer");
        }

        // Generate unique account number: FT + year + 6-digit sequence
        String accountNumber = generateAccountNumber();

        var account = Account.builder()
                .accountNumber(accountNumber)
                .userId(userId)
                .accountType(request.accountType())
                .branchName(request.branchName() != null ? request.branchName() : "Main Branch")
                .ifscCode("FTRK0001")
                .minimumBalance(request.accountType() == Account.AccountType.SAVINGS
                        ? new BigDecimal("500.00")
                        : new BigDecimal("1000.00"))
                .build();

        var saved = accountRepository.save(account);

        // Call User Service to get owner name (via Feign)
        String ownerName = getUserName(userEmail);

        log.info("Account created: {} for userId: {}", accountNumber, userId);
        return AccountResponse.from(saved, ownerName);
    }

    // ── GET MY ACCOUNTS ──────────────────────────────────────────────

    public List<AccountResponse> getMyAccounts(Long userId, String userEmail) {
        String ownerName = getUserName(userEmail);
        return accountRepository.findByUserId(userId)
                .stream()
                .map(acc -> AccountResponse.from(acc, ownerName))
                .toList();
    }

    // ── GET SINGLE ACCOUNT ───────────────────────────────────────────

    public AccountResponse getAccount(String accountNumber, Long userId) {
        var account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + accountNumber));

        // Security: users can only see their OWN accounts
        if (!account.getUserId().equals(userId)) {
            throw new SecurityException("Access denied to account: " + accountNumber);
        }

        String ownerName = getUserName(null); // will use fallback name
        return AccountResponse.from(account, ownerName);
    }

    // ── CLOSE ACCOUNT ────────────────────────────────────────────────

    @Transactional
    public AccountResponse closeAccount(String accountNumber, Long userId) {
        var account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));

        if (!account.getUserId().equals(userId)) {
            throw new SecurityException("Access denied");
        }

        if (account.getBalance().compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalStateException(
                    "Cannot close account with balance ₹" + account.getBalance() +
                    ". Please withdraw all funds first.");
        }

        account.setStatus(Account.AccountStatus.CLOSED);
        var saved = accountRepository.save(account);
        log.info("Account closed: {}", accountNumber);
        return AccountResponse.from(saved, "N/A");
    }

    // ── INTERNAL: called by Transaction Service ───────────────────────

    public AccountResponse getAccountByNumber(String accountNumber) {
        var account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + accountNumber));
        return AccountResponse.from(account, "");
    }

    // ── HELPER METHODS ───────────────────────────────────────────────

    private String generateAccountNumber() {
        String year = String.valueOf(LocalDateTime.now().getYear()).substring(2);
        String seq = String.format("%06d", accountCounter.getAndIncrement());
        String candidate = "FT" + year + seq;

        // Ensure uniqueness
        while (accountRepository.existsByAccountNumber(candidate)) {
            seq = String.format("%06d", accountCounter.getAndIncrement());
            candidate = "FT" + year + seq;
        }
        return candidate;
    }

    private String getUserName(String email) {
        try {
            if (email == null) return "Account Holder";
            var response = userServiceClient.getUserByEmail(email);
            if (response.success() && response.data() != null) {
                return response.data().fullName();
            }
        } catch (Exception e) {
            log.warn("Could not fetch user name for email {}: {}", email, e.getMessage());
        }
        return "Account Holder"; // graceful fallback
    }
}
