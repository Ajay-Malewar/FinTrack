package com.fintrack.accountservice.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * CONCEPT: Each microservice owns its OWN database tables.
 * Account Service has NO access to user-service's MySQL schema.
 * It only stores userId (a reference) — not the full User object.
 * To get user details, it calls User Service via Feign client.
 *
 * This is called "database-per-service" pattern — a key microservice principle.
 */
@Entity
@Table(name = "accounts")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 16)
    private String accountNumber;   // e.g. "FT2024000001"

    // Only the userId is stored — NOT a foreign key to users table (different DB!)
    @Column(nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountType accountType;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private AccountStatus status = AccountStatus.ACTIVE;

    // BigDecimal for money — NEVER use float/double for currency (precision loss)
    @Column(nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal balance = BigDecimal.ZERO;

    @Column(nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal minimumBalance = new BigDecimal("500.00");

    private String ifscCode;

    private String branchName;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    public enum AccountType {
        SAVINGS,    // interest-bearing, withdrawal limits
        CURRENT,    // no interest, unlimited transactions
        SALARY      // salary credited accounts
    }

    public enum AccountStatus {
        ACTIVE,
        INACTIVE,
        FROZEN,     // temporarily blocked
        CLOSED
    }
}
