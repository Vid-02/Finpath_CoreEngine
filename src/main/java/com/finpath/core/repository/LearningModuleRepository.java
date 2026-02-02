package com.finpath.core.repository;

import com.finpath.core.entity.LearningModule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for LearningModule entity operations.
 */
@Repository
public interface LearningModuleRepository extends JpaRepository<LearningModule, UUID> {

    /**
     * Find module by slug.
     */
    Optional<LearningModule> findBySlug(String slug);

    /**
     * Find all published modules.
     */
    List<LearningModule> findByIsPublishedTrueOrderBySortOrderAsc();

    /**
     * Find published modules by category.
     */
    List<LearningModule> findByCategoryAndIsPublishedTrueOrderBySortOrderAsc(String category);

    /**
     * Find modules by difficulty level.
     */
    List<LearningModule> findByDifficultyLevelLessThanEqualAndIsPublishedTrueOrderBySortOrderAsc(Integer maxLevel);

    /**
     * Search modules by title or description.
     */
    @Query("SELECT m FROM LearningModule m WHERE m.isPublished = true AND " +
           "(LOWER(m.title) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(m.description) LIKE LOWER(CONCAT('%', :query, '%')))")
    List<LearningModule> searchModules(@Param("query") String query);

    /**
     * Get all categories.
     */
    @Query("SELECT DISTINCT m.category FROM LearningModule m WHERE m.isPublished = true ORDER BY m.category")
    List<String> findAllCategories();

    /**
     * Count modules by category.
     */
    @Query("SELECT m.category, COUNT(m) FROM LearningModule m WHERE m.isPublished = true GROUP BY m.category")
    List<Object[]> countByCategory();

    /**
     * Check if slug exists.
     */
    boolean existsBySlug(String slug);
}
