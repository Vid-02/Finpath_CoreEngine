package com.finpath.core.dto;

import com.finpath.core.entity.LearningModule;
import com.finpath.core.entity.LearningStatus;
import com.finpath.core.entity.UserLearningProgress;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for LearningModule responses.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearningModuleDTO {
    private UUID id;
    private String slug;
    private String title;
    private String description;
    private String category;
    private Integer estimatedMinutes;
    private Integer difficultyLevel;
    private Boolean isPublished;
    private Integer sortOrder;
    private Instant publishedAt;
    
    // User-specific progress (optional)
    private LearningStatus userStatus;
    private Integer userProgressPercentage;
    private Boolean isCompleted;
    private Boolean isBookmarked;

    public static LearningModuleDTO fromEntity(LearningModule module) {
        if (module == null) return null;
        
        return LearningModuleDTO.builder()
                .id(module.getId())
                .slug(module.getSlug())
                .title(module.getTitle())
                .description(module.getDescription())
                .category(module.getCategory())
                .estimatedMinutes(module.getEstimatedMinutes())
                .difficultyLevel(module.getDifficultyLevel())
                .isPublished(module.getIsPublished())
                .sortOrder(module.getSortOrder())
                .publishedAt(module.getPublishedAt())
                .build();
    }

    public static LearningModuleDTO fromEntityWithProgress(LearningModule module, UserLearningProgress progress) {
        LearningModuleDTO dto = fromEntity(module);
        if (dto != null && progress != null) {
            dto.setUserStatus(progress.getStatus());
            dto.setUserProgressPercentage(progress.getProgressPercentage());
            dto.setIsCompleted(progress.getStatus() == LearningStatus.COMPLETED);
            dto.setIsBookmarked(progress.getBookmarked());
        }
        return dto;
    }
}

/**
 * DTO for UserLearningProgress responses.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class LearningProgressDTO {
    private UUID id;
    private UUID userId;
    private UUID moduleId;
    private String moduleSlug;
    private String moduleTitle;
    private String moduleCategory;
    private LearningStatus status;
    private Integer progressPercentage;
    private Instant startedAt;
    private Instant completedAt;
    private Instant lastAccessedAt;
    private Integer quizScore;
    private Integer quizAttempts;
    private Integer timeSpentSeconds;
    private Integer timeSpentMinutes;
    private Boolean bookmarked;
    private String notes;

    public static LearningProgressDTO fromEntity(UserLearningProgress progress) {
        if (progress == null) return null;
        
        LearningModule module = progress.getModule();
        
        return LearningProgressDTO.builder()
                .id(progress.getId())
                .userId(progress.getUser() != null ? progress.getUser().getId() : null)
                .moduleId(module != null ? module.getId() : null)
                .moduleSlug(module != null ? module.getSlug() : null)
                .moduleTitle(module != null ? module.getTitle() : null)
                .moduleCategory(module != null ? module.getCategory() : null)
                .status(progress.getStatus())
                .progressPercentage(progress.getProgressPercentage())
                .startedAt(progress.getStartedAt())
                .completedAt(progress.getCompletedAt())
                .lastAccessedAt(progress.getLastAccessedAt())
                .quizScore(progress.getQuizScore())
                .quizAttempts(progress.getQuizAttempts())
                .timeSpentSeconds(progress.getTimeSpentSeconds())
                .timeSpentMinutes(progress.getTimeSpentSeconds() != null ? progress.getTimeSpentSeconds() / 60 : 0)
                .bookmarked(progress.getBookmarked())
                .notes(progress.getNotes())
                .build();
    }
}

/**
 * Request DTO for updating learning progress.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class UpdateProgressRequest {
    @Min(value = 0, message = "Progress must be at least 0")
    @Max(value = 100, message = "Progress must be at most 100")
    private Integer progressPercentage;

    @Min(value = 0, message = "Time spent must be non-negative")
    private Integer additionalTimeSpentSeconds;
}

/**
 * Request DTO for submitting quiz result.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class SubmitQuizRequest {
    @NotNull(message = "Quiz score is required")
    @Min(value = 0, message = "Score must be at least 0")
    @Max(value = 100, message = "Score must be at most 100")
    private Integer score;
}

/**
 * Request DTO for updating notes.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class UpdateNotesRequest {
    @Size(max = 10000, message = "Notes must be less than 10000 characters")
    private String notes;
}

/**
 * DTO for learning summary statistics.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class LearningSummaryDTO {
    private long totalModules;
    private long completedModules;
    private long inProgressModules;
    private long notStartedModules;
    private Double averageProgress;
    private Long totalTimeSpentMinutes;
    private Double averageQuizScore;
    private long bookmarkedModules;
}
