package com.finpath.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Financial goal entity for tracking user financial objectives.
 */
@Entity
@Table(name = "financial_goals", indexes = {
    @Index(name = "idx_financial_goals_user_id", columnList = "user_id"),
    @Index(name = "idx_financial_goals_status", columnList = "status")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancialGoal {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Goal Details
    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "target_amount", precision = 15, scale = 2)
    private BigDecimal targetAmount;

    @Column(name = "current_amount", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal currentAmount = BigDecimal.ZERO;

    @Column(length = 3)
    @Builder.Default
    private String currency = "USD";

    // Timeline
    @Column(name = "target_date")
    private LocalDate targetDate;

    @Column(name = "started_at")
    @Builder.Default
    private Instant startedAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    // Status
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private GoalStatus status = GoalStatus.ACTIVE;

    @Column
    @Builder.Default
    private Integer priority = 1;

    // Category
    @Column(length = 100)
    private String category;

    // Timestamps
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    // Helper methods
    public BigDecimal getProgressPercentage() {
        if (targetAmount == null || targetAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return currentAmount.multiply(BigDecimal.valueOf(100))
                .divide(targetAmount, 2, java.math.RoundingMode.HALF_UP);
    }

    public BigDecimal getRemainingAmount() {
        if (targetAmount == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal remaining = targetAmount.subtract(currentAmount);
        return remaining.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : remaining;
    }

    public boolean isOverdue() {
        return targetDate != null && 
               LocalDate.now().isAfter(targetDate) && 
               status == GoalStatus.ACTIVE;
    }

    public void markCompleted() {
        this.status = GoalStatus.COMPLETED;
        this.completedAt = Instant.now();
    }

    public void updateProgress(BigDecimal newAmount) {
        this.currentAmount = newAmount;
        if (targetAmount != null && currentAmount.compareTo(targetAmount) >= 0) {
            markCompleted();
        }
    }

    /**
     * Common financial goal categories.
     */
    public static class Categories {
        public static final String EMERGENCY_FUND = "emergency_fund";
        public static final String RETIREMENT = "retirement";
        public static final String EDUCATION = "education";
        public static final String HOUSE = "house";
        public static final String CAR = "car";
        public static final String TRAVEL = "travel";
        public static final String DEBT_PAYOFF = "debt_payoff";
        public static final String INVESTMENT = "investment";
        public static final String OTHER = "other";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FinancialGoal that)) return false;
        return id != null && id.equals(that.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "FinancialGoal{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", targetAmount=" + targetAmount +
                ", currentAmount=" + currentAmount +
                ", status=" + status +
                '}';
    }
}
