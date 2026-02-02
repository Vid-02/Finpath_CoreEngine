package com.finpath.core.service;

import com.finpath.core.dto.FinancialGoalDTO;
import com.finpath.core.entity.FinancialGoal;
import com.finpath.core.entity.GoalStatus;
import com.finpath.core.entity.User;
import com.finpath.core.event.UserEventPublisher;
import com.finpath.core.exception.ResourceNotFoundException;
import com.finpath.core.exception.UnauthorizedException;
import com.finpath.core.repository.FinancialGoalRepository;
import com.finpath.core.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for managing financial goals.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FinancialGoalService {

    private final FinancialGoalRepository goalRepository;
    private final UserRepository userRepository;
    private final UserEventPublisher eventPublisher;
    private final AuditService auditService;

    /**
     * Create a new financial goal.
     */
    @Transactional
    public FinancialGoalDTO createGoal(UUID userId, String title, String description,
                                        BigDecimal targetAmount, BigDecimal currentAmount,
                                        String currency, LocalDate targetDate,
                                        Integer priority, String category) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        FinancialGoal goal = FinancialGoal.builder()
                .user(user)
                .title(title)
                .description(description)
                .targetAmount(targetAmount)
                .currentAmount(currentAmount != null ? currentAmount : BigDecimal.ZERO)
                .currency(currency != null ? currency : "USD")
                .targetDate(targetDate)
                .priority(priority != null ? priority : 1)
                .category(category)
                .status(GoalStatus.ACTIVE)
                .build();

        FinancialGoal saved = goalRepository.save(goal);
        
        eventPublisher.publishGoalCreated(saved);
        auditService.logCreate("goal", saved.getId(), saved);
        
        log.info("Created goal '{}' for user {}", title, userId);
        return FinancialGoalDTO.fromEntity(saved);
    }

    /**
     * Get goal by ID.
     */
    @Transactional(readOnly = true)
    public FinancialGoalDTO getGoalById(UUID goalId, UUID userId) {
        FinancialGoal goal = findGoalAndVerifyOwnership(goalId, userId);
        return FinancialGoalDTO.fromEntity(goal);
    }

    /**
     * Get all goals for a user.
     */
    @Transactional(readOnly = true)
    public List<FinancialGoalDTO> getGoalsByUserId(UUID userId) {
        List<FinancialGoal> goals = goalRepository.findByUserIdOrderByPriorityAscCreatedAtDesc(userId);
        return goals.stream()
                .map(FinancialGoalDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get goals by user ID with pagination.
     */
    @Transactional(readOnly = true)
    public Page<FinancialGoalDTO> getGoalsByUserId(UUID userId, Pageable pageable) {
        return goalRepository.findByUserId(userId, pageable)
                .map(FinancialGoalDTO::fromEntity);
    }

    /**
     * Get active goals for a user.
     */
    @Transactional(readOnly = true)
    public List<FinancialGoalDTO> getActiveGoals(UUID userId) {
        return goalRepository.findByUserIdAndStatus(userId, GoalStatus.ACTIVE)
                .stream()
                .map(FinancialGoalDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Update goal.
     */
    @Transactional
    public FinancialGoalDTO updateGoal(UUID goalId, UUID userId, String title, String description,
                                        BigDecimal targetAmount, LocalDate targetDate,
                                        Integer priority, String category) {
        FinancialGoal goal = findGoalAndVerifyOwnership(goalId, userId);

        if (title != null) goal.setTitle(title);
        if (description != null) goal.setDescription(description);
        if (targetAmount != null) goal.setTargetAmount(targetAmount);
        if (targetDate != null) goal.setTargetDate(targetDate);
        if (priority != null) goal.setPriority(priority);
        if (category != null) goal.setCategory(category);

        FinancialGoal saved = goalRepository.save(goal);
        
        eventPublisher.publishGoalUpdated(saved);
        auditService.logUpdate("goal", goalId, null, null);
        
        log.info("Updated goal: {}", goalId);
        return FinancialGoalDTO.fromEntity(saved);
    }

    /**
     * Update goal progress.
     */
    @Transactional
    public FinancialGoalDTO updateProgress(UUID goalId, UUID userId, BigDecimal currentAmount) {
        FinancialGoal goal = findGoalAndVerifyOwnership(goalId, userId);
        
        BigDecimal oldAmount = goal.getCurrentAmount();
        goal.updateProgress(currentAmount);
        
        FinancialGoal saved = goalRepository.save(goal);
        
        // Check if goal was completed
        if (saved.getStatus() == GoalStatus.COMPLETED && goal.getStatus() != GoalStatus.COMPLETED) {
            eventPublisher.publishGoalCompleted(saved);
            log.info("Goal completed: {}", goalId);
        }
        
        auditService.logUpdate("goal", goalId, "currentAmount", oldAmount, currentAmount);
        
        return FinancialGoalDTO.fromEntity(saved);
    }

    /**
     * Update goal status.
     */
    @Transactional
    public FinancialGoalDTO updateStatus(UUID goalId, UUID userId, GoalStatus status) {
        FinancialGoal goal = findGoalAndVerifyOwnership(goalId, userId);
        
        GoalStatus oldStatus = goal.getStatus();
        goal.setStatus(status);
        
        if (status == GoalStatus.COMPLETED) {
            goal.markCompleted();
            eventPublisher.publishGoalCompleted(goal);
        }
        
        FinancialGoal saved = goalRepository.save(goal);
        auditService.logUpdate("goal", goalId, "status", oldStatus, status);
        
        log.info("Updated goal {} status from {} to {}", goalId, oldStatus, status);
        return FinancialGoalDTO.fromEntity(saved);
    }

    /**
     * Delete goal.
     */
    @Transactional
    public void deleteGoal(UUID goalId, UUID userId) {
        FinancialGoal goal = findGoalAndVerifyOwnership(goalId, userId);
        
        goalRepository.delete(goal);
        auditService.logDelete("goal", goalId);
        
        log.info("Deleted goal: {}", goalId);
    }

    /**
     * Get goal summary for a user.
     */
    @Transactional(readOnly = true)
    public GoalSummary getGoalSummary(UUID userId) {
        long totalGoals = goalRepository.countByUserIdAndStatus(userId, null);
        long activeGoals = goalRepository.countByUserIdAndStatus(userId, GoalStatus.ACTIVE);
        long completedGoals = goalRepository.countByUserIdAndStatus(userId, GoalStatus.COMPLETED);
        
        BigDecimal totalTarget = goalRepository.sumTargetAmountByUserId(userId);
        BigDecimal totalCurrent = goalRepository.sumCurrentAmountByUserId(userId);
        
        BigDecimal overallProgress = BigDecimal.ZERO;
        if (totalTarget.compareTo(BigDecimal.ZERO) > 0) {
            overallProgress = totalCurrent.multiply(BigDecimal.valueOf(100))
                    .divide(totalTarget, 2, java.math.RoundingMode.HALF_UP);
        }
        
        long overdueGoals = goalRepository.findOverdueGoals(userId, LocalDate.now()).size();
        
        return GoalSummary.builder()
                .totalGoals(totalGoals)
                .activeGoals(activeGoals)
                .completedGoals(completedGoals)
                .totalTargetAmount(totalTarget)
                .totalCurrentAmount(totalCurrent)
                .overallProgressPercentage(overallProgress)
                .overdueGoals(overdueGoals)
                .build();
    }

    /**
     * Check if user has emergency fund goal.
     */
    @Transactional(readOnly = true)
    public boolean hasEmergencyFundGoal(UUID userId) {
        return goalRepository.hasActiveEmergencyFundGoal(userId);
    }

    /**
     * Get overdue goals for a user.
     */
    @Transactional(readOnly = true)
    public List<FinancialGoalDTO> getOverdueGoals(UUID userId) {
        return goalRepository.findOverdueGoals(userId, LocalDate.now())
                .stream()
                .map(FinancialGoalDTO::fromEntity)
                .collect(Collectors.toList());
    }

    // Helper methods

    private FinancialGoal findGoalAndVerifyOwnership(UUID goalId, UUID userId) {
        FinancialGoal goal = goalRepository.findById(goalId)
                .orElseThrow(() -> new ResourceNotFoundException("Goal", "id", goalId));
        
        if (!goal.getUser().getId().equals(userId)) {
            throw new UnauthorizedException("You don't have access to this goal");
        }
        
        return goal;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class GoalSummary {
        private long totalGoals;
        private long activeGoals;
        private long completedGoals;
        private BigDecimal totalTargetAmount;
        private BigDecimal totalCurrentAmount;
        private BigDecimal overallProgressPercentage;
        private long overdueGoals;
    }
}
