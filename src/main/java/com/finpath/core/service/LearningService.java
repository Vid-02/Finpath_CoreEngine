package com.finpath.core.service;

import com.finpath.core.dto.LearningModuleDTO;
import com.finpath.core.entity.*;
import com.finpath.core.event.UserEventPublisher;
import com.finpath.core.exception.ResourceNotFoundException;
import com.finpath.core.repository.LearningModuleRepository;
import com.finpath.core.repository.UserLearningProgressRepository;
import com.finpath.core.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for learning modules and progress tracking.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LearningService {

    private final LearningModuleRepository moduleRepository;
    private final UserLearningProgressRepository progressRepository;
    private final UserRepository userRepository;
    private final UserEventPublisher eventPublisher;
    private final AuditService auditService;

    // ==================== Module Methods ====================

    /**
     * Get all published modules.
     */
    @Transactional(readOnly = true)
    public List<LearningModuleDTO> getAllPublishedModules() {
        return moduleRepository.findByIsPublishedTrueOrderBySortOrderAsc()
                .stream()
                .map(LearningModuleDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get all modules with user progress.
     */
    @Transactional(readOnly = true)
    public List<LearningModuleDTO> getAllModulesWithProgress(UUID userId) {
        List<LearningModule> modules = moduleRepository.findByIsPublishedTrueOrderBySortOrderAsc();
        
        return modules.stream()
                .map(module -> {
                    Optional<UserLearningProgress> progress = 
                            progressRepository.findByUserIdAndModuleId(userId, module.getId());
                    return LearningModuleDTO.fromEntityWithProgress(module, progress.orElse(null));
                })
                .collect(Collectors.toList());
    }

    /**
     * Get modules by category.
     */
    @Transactional(readOnly = true)
    public List<LearningModuleDTO> getModulesByCategory(String category) {
        return moduleRepository.findByCategoryAndIsPublishedTrueOrderBySortOrderAsc(category)
                .stream()
                .map(LearningModuleDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get modules by category with user progress.
     */
    @Transactional(readOnly = true)
    public List<LearningModuleDTO> getModulesByCategoryWithProgress(String category, UUID userId) {
        List<LearningModule> modules = moduleRepository.findByCategoryAndIsPublishedTrueOrderBySortOrderAsc(category);
        
        return modules.stream()
                .map(module -> {
                    Optional<UserLearningProgress> progress = 
                            progressRepository.findByUserIdAndModuleId(userId, module.getId());
                    return LearningModuleDTO.fromEntityWithProgress(module, progress.orElse(null));
                })
                .collect(Collectors.toList());
    }

    /**
     * Get module by slug.
     */
    @Transactional(readOnly = true)
    public LearningModuleDTO getModuleBySlug(String slug) {
        LearningModule module = moduleRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Module", "slug", slug));
        return LearningModuleDTO.fromEntity(module);
    }

    /**
     * Get module by slug with user progress.
     */
    @Transactional(readOnly = true)
    public LearningModuleDTO getModuleBySlugWithProgress(String slug, UUID userId) {
        LearningModule module = moduleRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Module", "slug", slug));
        
        Optional<UserLearningProgress> progress = 
                progressRepository.findByUserIdAndModuleId(userId, module.getId());
        
        return LearningModuleDTO.fromEntityWithProgress(module, progress.orElse(null));
    }

    /**
     * Search modules.
     */
    @Transactional(readOnly = true)
    public List<LearningModuleDTO> searchModules(String query) {
        return moduleRepository.searchModules(query)
                .stream()
                .map(LearningModuleDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get all categories.
     */
    @Transactional(readOnly = true)
    public List<String> getAllCategories() {
        return moduleRepository.findAllCategories();
    }

    // ==================== Progress Methods ====================

    /**
     * Start learning a module.
     */
    @Transactional
    public UserLearningProgress startModule(UUID userId, String moduleSlug) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        
        LearningModule module = moduleRepository.findBySlug(moduleSlug)
                .orElseThrow(() -> new ResourceNotFoundException("Module", "slug", moduleSlug));

        // Check if progress already exists
        Optional<UserLearningProgress> existing = 
                progressRepository.findByUserIdAndModuleId(userId, module.getId());
        
        if (existing.isPresent()) {
            UserLearningProgress progress = existing.get();
            progress.startLearning();
            return progressRepository.save(progress);
        }

        // Create new progress
        UserLearningProgress progress = UserLearningProgress.builder()
                .user(user)
                .module(module)
                .status(LearningStatus.IN_PROGRESS)
                .progressPercentage(0)
                .build();
        progress.startLearning();

        UserLearningProgress saved = progressRepository.save(progress);
        
        eventPublisher.publishLearningStarted(saved);
        auditService.logCreate("learning_progress", saved.getId(), saved);
        
        log.info("User {} started module {}", userId, moduleSlug);
        return saved;
    }

    /**
     * Update progress on a module.
     */
    @Transactional
    public UserLearningProgress updateProgress(UUID userId, String moduleSlug, int progressPercentage) {
        UserLearningProgress progress = getOrCreateProgress(userId, moduleSlug);
        
        int oldProgress = progress.getProgressPercentage();
        progress.updateProgress(progressPercentage);
        
        UserLearningProgress saved = progressRepository.save(progress);
        
        // Check if just completed
        if (saved.getStatus() == LearningStatus.COMPLETED && oldProgress < 100) {
            eventPublisher.publishLearningCompleted(saved);
            log.info("User {} completed module {}", userId, moduleSlug);
        }
        
        return saved;
    }

    /**
     * Complete a module.
     */
    @Transactional
    public UserLearningProgress completeModule(UUID userId, String moduleSlug) {
        UserLearningProgress progress = getOrCreateProgress(userId, moduleSlug);
        
        progress.complete();
        UserLearningProgress saved = progressRepository.save(progress);
        
        eventPublisher.publishLearningCompleted(saved);
        auditService.logUpdate("learning_progress", saved.getId(), "status", LearningStatus.IN_PROGRESS, LearningStatus.COMPLETED);
        
        log.info("User {} completed module {}", userId, moduleSlug);
        return saved;
    }

    /**
     * Submit quiz result.
     */
    @Transactional
    public UserLearningProgress submitQuizResult(UUID userId, String moduleSlug, int score) {
        UserLearningProgress progress = getOrCreateProgress(userId, moduleSlug);
        
        progress.recordQuizAttempt(score);
        
        // Auto-complete if score is high enough
        if (score >= 70 && progress.getStatus() != LearningStatus.COMPLETED) {
            progress.complete();
        }
        
        return progressRepository.save(progress);
    }

    /**
     * Add time spent.
     */
    @Transactional
    public UserLearningProgress addTimeSpent(UUID userId, String moduleSlug, int seconds) {
        UserLearningProgress progress = getOrCreateProgress(userId, moduleSlug);
        progress.addTimeSpent(seconds);
        return progressRepository.save(progress);
    }

    /**
     * Toggle bookmark.
     */
    @Transactional
    public UserLearningProgress toggleBookmark(UUID userId, String moduleSlug) {
        UserLearningProgress progress = getOrCreateProgress(userId, moduleSlug);
        progress.toggleBookmark();
        return progressRepository.save(progress);
    }

    /**
     * Update notes.
     */
    @Transactional
    public UserLearningProgress updateNotes(UUID userId, String moduleSlug, String notes) {
        UserLearningProgress progress = getOrCreateProgress(userId, moduleSlug);
        progress.setNotes(notes);
        return progressRepository.save(progress);
    }

    /**
     * Get user's learning summary.
     */
    @Transactional(readOnly = true)
    public LearningSummary getLearningSummary(UUID userId) {
        long totalModules = moduleRepository.count();
        long completedModules = progressRepository.countByUserIdAndStatus(userId, LearningStatus.COMPLETED);
        long inProgressModules = progressRepository.countByUserIdAndStatus(userId, LearningStatus.IN_PROGRESS);
        
        Double averageProgress = progressRepository.calculateAverageProgress(userId);
        Long totalTimeSpent = progressRepository.calculateTotalTimeSpent(userId);
        
        List<UserLearningProgress> completed = progressRepository.findCompletedByUserId(userId);
        Double averageQuizScore = completed.stream()
                .filter(p -> p.getQuizScore() != null)
                .mapToInt(UserLearningProgress::getQuizScore)
                .average()
                .orElse(0.0);
        
        long bookmarked = progressRepository.findByUserIdAndBookmarkedTrueOrderByLastAccessedAtDesc(userId).size();
        
        return LearningSummary.builder()
                .totalModules(totalModules)
                .completedModules(completedModules)
                .inProgressModules(inProgressModules)
                .notStartedModules(totalModules - completedModules - inProgressModules)
                .averageProgress(averageProgress != null ? averageProgress : 0.0)
                .totalTimeSpentMinutes(totalTimeSpent != null ? totalTimeSpent / 60 : 0)
                .averageQuizScore(averageQuizScore)
                .bookmarkedModules(bookmarked)
                .build();
    }

    /**
     * Get user's recent activity.
     */
    @Transactional(readOnly = true)
    public List<UserLearningProgress> getRecentActivity(UUID userId, int limit) {
        return progressRepository.findRecentActivity(userId, PageRequest.of(0, limit));
    }

    /**
     * Get user's bookmarked modules.
     */
    @Transactional(readOnly = true)
    public List<UserLearningProgress> getBookmarkedModules(UUID userId) {
        return progressRepository.findByUserIdAndBookmarkedTrueOrderByLastAccessedAtDesc(userId);
    }

    // Helper methods

    private UserLearningProgress getOrCreateProgress(UUID userId, String moduleSlug) {
        LearningModule module = moduleRepository.findBySlug(moduleSlug)
                .orElseThrow(() -> new ResourceNotFoundException("Module", "slug", moduleSlug));
        
        return progressRepository.findByUserIdAndModuleId(userId, module.getId())
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
                    
                    UserLearningProgress progress = UserLearningProgress.builder()
                            .user(user)
                            .module(module)
                            .build();
                    return progressRepository.save(progress);
                });
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class LearningSummary {
        private long totalModules;
        private long completedModules;
        private long inProgressModules;
        private long notStartedModules;
        private Double averageProgress;
        private Long totalTimeSpentMinutes;
        private Double averageQuizScore;
        private long bookmarkedModules;
    }
}
