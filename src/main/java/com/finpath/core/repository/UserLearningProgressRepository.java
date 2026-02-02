package com.finpath.core.repository;

import com.finpath.core.entity.LearningStatus;
import com.finpath.core.entity.UserLearningProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for UserLearningProgress entity operations.
 */
@Repository
public interface UserLearningProgressRepository extends JpaRepository<UserLearningProgress, UUID> {

    /**
     * Find progress for a specific user and module.
     */
    Optional<UserLearningProgress> findByUserIdAndModuleId(UUID userId, UUID moduleId);

    /**
     * Find all progress for a user.
     */
    List<UserLearningProgress> findByUserIdOrderByLastAccessedAtDesc(UUID userId);

    /**
     * Find progress by status.
     */
    List<UserLearningProgress> findByUserIdAndStatus(UUID userId, LearningStatus status);

    /**
     * Find completed modules for a user.
     */
    @Query("SELECT p FROM UserLearningProgress p WHERE p.user.id = :userId AND p.status = 'COMPLETED' " +
           "ORDER BY p.completedAt DESC")
    List<UserLearningProgress> findCompletedByUserId(@Param("userId") UUID userId);

    /**
     * Find in-progress modules for a user.
     */
    @Query("SELECT p FROM UserLearningProgress p WHERE p.user.id = :userId AND p.status = 'IN_PROGRESS' " +
           "ORDER BY p.lastAccessedAt DESC")
    List<UserLearningProgress> findInProgressByUserId(@Param("userId") UUID userId);

    /**
     * Count completed modules for a user.
     */
    long countByUserIdAndStatus(UUID userId, LearningStatus status);

    /**
     * Calculate average progress for a user.
     */
    @Query("SELECT COALESCE(AVG(p.progressPercentage), 0) FROM UserLearningProgress p WHERE p.user.id = :userId")
    Double calculateAverageProgress(@Param("userId") UUID userId);

    /**
     * Calculate total time spent learning for a user.
     */
    @Query("SELECT COALESCE(SUM(p.timeSpentSeconds), 0) FROM UserLearningProgress p WHERE p.user.id = :userId")
    Long calculateTotalTimeSpent(@Param("userId") UUID userId);

    /**
     * Find bookmarked modules for a user.
     */
    List<UserLearningProgress> findByUserIdAndBookmarkedTrueOrderByLastAccessedAtDesc(UUID userId);

    /**
     * Get learning statistics for a user.
     */
    @Query("SELECT p.status, COUNT(p) FROM UserLearningProgress p WHERE p.user.id = :userId GROUP BY p.status")
    List<Object[]> getLearningStatsByUserId(@Param("userId") UUID userId);

    /**
     * Check if user has completed a specific module.
     */
    @Query("SELECT COUNT(p) > 0 FROM UserLearningProgress p WHERE p.user.id = :userId " +
           "AND p.module.id = :moduleId AND p.status = 'COMPLETED'")
    boolean hasCompletedModule(@Param("userId") UUID userId, @Param("moduleId") UUID moduleId);

    /**
     * Get recent activity for a user.
     */
    @Query("SELECT p FROM UserLearningProgress p WHERE p.user.id = :userId ORDER BY p.lastAccessedAt DESC")
    List<UserLearningProgress> findRecentActivity(@Param("userId") UUID userId, org.springframework.data.domain.Pageable pageable);
}
