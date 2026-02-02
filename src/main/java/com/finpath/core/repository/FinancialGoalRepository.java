package com.finpath.core.repository;

import com.finpath.core.entity.FinancialGoal;
import com.finpath.core.entity.GoalStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Repository for FinancialGoal entity operations.
 */
@Repository
public interface FinancialGoalRepository extends JpaRepository<FinancialGoal, UUID> {

    /**
     * Find all goals for a user.
     */
    List<FinancialGoal> findByUserIdOrderByPriorityAscCreatedAtDesc(UUID userId);

    /**
     * Find goals by user ID with pagination.
     */
    Page<FinancialGoal> findByUserId(UUID userId, Pageable pageable);

    /**
     * Find active goals for a user.
     */
    List<FinancialGoal> findByUserIdAndStatus(UUID userId, GoalStatus status);

    /**
     * Find goals by category.
     */
    List<FinancialGoal> findByUserIdAndCategory(UUID userId, String category);

    /**
     * Count active goals for a user.
     */
    long countByUserIdAndStatus(UUID userId, GoalStatus status);

    /**
     * Find overdue goals.
     */
    @Query("SELECT g FROM FinancialGoal g WHERE g.userId = :userId AND g.status = 'ACTIVE' " +
           "AND g.targetDate IS NOT NULL AND g.targetDate < :today")
    List<FinancialGoal> findOverdueGoals(@Param("userId") UUID userId, @Param("today") LocalDate today);

    /**
     * Calculate total target amount for active goals.
     */
    @Query("SELECT COALESCE(SUM(g.targetAmount), 0) FROM FinancialGoal g " +
           "WHERE g.user.id = :userId AND g.status = 'ACTIVE'")
    BigDecimal sumTargetAmountByUserId(@Param("userId") UUID userId);

    /**
     * Calculate total current amount for active goals.
     */
    @Query("SELECT COALESCE(SUM(g.currentAmount), 0) FROM FinancialGoal g " +
           "WHERE g.user.id = :userId AND g.status = 'ACTIVE'")
    BigDecimal sumCurrentAmountByUserId(@Param("userId") UUID userId);

    /**
     * Find goals approaching target date.
     */
    @Query("SELECT g FROM FinancialGoal g WHERE g.status = 'ACTIVE' " +
           "AND g.targetDate BETWEEN :today AND :threshold")
    List<FinancialGoal> findGoalsApproachingDeadline(
        @Param("today") LocalDate today, 
        @Param("threshold") LocalDate threshold
    );

    /**
     * Get goal statistics by category for a user.
     */
    @Query("SELECT g.category, COUNT(g), SUM(g.targetAmount), SUM(g.currentAmount) " +
           "FROM FinancialGoal g WHERE g.user.id = :userId GROUP BY g.category")
    List<Object[]> getGoalStatsByCategory(@Param("userId") UUID userId);

    /**
     * Check if user has emergency fund goal.
     */
    @Query("SELECT COUNT(g) > 0 FROM FinancialGoal g WHERE g.user.id = :userId " +
           "AND g.category = 'emergency_fund' AND g.status = 'ACTIVE'")
    boolean hasActiveEmergencyFundGoal(@Param("userId") UUID userId);
}
