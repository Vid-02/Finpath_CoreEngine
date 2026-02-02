package com.finpath.core.dto;

import com.finpath.core.entity.FinancialGoal;
import com.finpath.core.entity.GoalStatus;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * DTO for FinancialGoal responses.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinancialGoalDTO {
    private UUID id;
    private UUID userId;
    private String title;
    private String description;
    private BigDecimal targetAmount;
    private BigDecimal currentAmount;
    private String currency;
    private LocalDate targetDate;
    private Instant startedAt;
    private Instant completedAt;
    private GoalStatus status;
    private Integer priority;
    private String category;
    private BigDecimal progressPercentage;
    private BigDecimal remainingAmount;
    private Boolean isOverdue;
    private Instant createdAt;
    private Instant updatedAt;

    public static FinancialGoalDTO fromEntity(FinancialGoal goal) {
        if (goal == null) return null;
        
        return FinancialGoalDTO.builder()
                .id(goal.getId())
                .userId(goal.getUser() != null ? goal.getUser().getId() : null)
                .title(goal.getTitle())
                .description(goal.getDescription())
                .targetAmount(goal.getTargetAmount())
                .currentAmount(goal.getCurrentAmount())
                .currency(goal.getCurrency())
                .targetDate(goal.getTargetDate())
                .startedAt(goal.getStartedAt())
                .completedAt(goal.getCompletedAt())
                .status(goal.getStatus())
                .priority(goal.getPriority())
                .category(goal.getCategory())
                .progressPercentage(goal.getProgressPercentage())
                .remainingAmount(goal.getRemainingAmount())
                .isOverdue(goal.isOverdue())
                .createdAt(goal.getCreatedAt())
                .updatedAt(goal.getUpdatedAt())
                .build();
    }
}

/**
 * Request DTO for creating a financial goal.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class CreateGoalRequest {
    @NotBlank(message = "Title is required")
    @Size(max = 255, message = "Title must be less than 255 characters")
    private String title;

    @Size(max = 2000, message = "Description must be less than 2000 characters")
    private String description;

    @DecimalMin(value = "0.01", message = "Target amount must be positive")
    @Digits(integer = 13, fraction = 2, message = "Target amount format is invalid")
    private BigDecimal targetAmount;

    @DecimalMin(value = "0.00", message = "Current amount must be non-negative")
    @Digits(integer = 13, fraction = 2, message = "Current amount format is invalid")
    private BigDecimal currentAmount;

    @Size(max = 3, message = "Currency code must be 3 characters")
    private String currency;

    @Future(message = "Target date must be in the future")
    private LocalDate targetDate;

    @Min(value = 1, message = "Priority must be at least 1")
    @Max(value = 10, message = "Priority must be at most 10")
    private Integer priority;

    @Size(max = 100, message = "Category must be less than 100 characters")
    private String category;
}

/**
 * Request DTO for updating a financial goal.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class UpdateGoalRequest {
    @Size(max = 255, message = "Title must be less than 255 characters")
    private String title;

    @Size(max = 2000, message = "Description must be less than 2000 characters")
    private String description;

    @DecimalMin(value = "0.01", message = "Target amount must be positive")
    @Digits(integer = 13, fraction = 2, message = "Target amount format is invalid")
    private BigDecimal targetAmount;

    @DecimalMin(value = "0.00", message = "Current amount must be non-negative")
    @Digits(integer = 13, fraction = 2, message = "Current amount format is invalid")
    private BigDecimal currentAmount;

    private LocalDate targetDate;
    private GoalStatus status;
    private Integer priority;
    private String category;
}

/**
 * Request DTO for updating goal progress.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class UpdateGoalProgressRequest {
    @NotNull(message = "Current amount is required")
    @DecimalMin(value = "0.00", message = "Current amount must be non-negative")
    @Digits(integer = 13, fraction = 2, message = "Current amount format is invalid")
    private BigDecimal currentAmount;
}

/**
 * DTO for goal summary statistics.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class GoalSummaryDTO {
    private long totalGoals;
    private long activeGoals;
    private long completedGoals;
    private BigDecimal totalTargetAmount;
    private BigDecimal totalCurrentAmount;
    private BigDecimal overallProgressPercentage;
    private long overdueGoals;
}
