package com.finpath.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

/**
 * Tracks user progress through learning modules.
 */
@Entity
@Table(name = "user_learning_progress", 
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "module_id"}),
    indexes = {
        @Index(name = "idx_user_learning_progress_user_id", columnList = "user_id"),
        @Index(name = "idx_user_learning_progress_module_id", columnList = "module_id"),
        @Index(name = "idx_user_learning_progress_status", columnList = "status")
    })
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserLearningProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "module_id", nullable = false)
    private LearningModule module;

    // Progress
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private LearningStatus status = LearningStatus.NOT_STARTED;

    @Column(name = "progress_percentage")
    @Builder.Default
    private Integer progressPercentage = 0;

    // Timestamps
    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "last_accessed_at")
    @Builder.Default
    private Instant lastAccessedAt = Instant.now();

    // Quiz/Assessment
    @Column(name = "quiz_score")
    private Integer quizScore;

    @Column(name = "quiz_attempts")
    @Builder.Default
    private Integer quizAttempts = 0;

    // Time spent
    @Column(name = "time_spent_seconds")
    @Builder.Default
    private Integer timeSpentSeconds = 0;

    // Bookmarks and notes
    @Column(name = "bookmarked")
    @Builder.Default
    private Boolean bookmarked = false;

    @Column(columnDefinition = "TEXT")
    private String notes;

    // Timestamps
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    // Helper methods
    public void startLearning() {
        if (this.status == LearningStatus.NOT_STARTED) {
            this.status = LearningStatus.IN_PROGRESS;
            this.startedAt = Instant.now();
        }
        this.lastAccessedAt = Instant.now();
    }

    public void updateProgress(int percentage) {
        this.progressPercentage = Math.min(100, Math.max(0, percentage));
        this.lastAccessedAt = Instant.now();
        
        if (this.status == LearningStatus.NOT_STARTED) {
            startLearning();
        }
        
        if (this.progressPercentage >= 100) {
            complete();
        }
    }

    public void complete() {
        this.status = LearningStatus.COMPLETED;
        this.progressPercentage = 100;
        this.completedAt = Instant.now();
    }

    public void recordQuizAttempt(int score) {
        this.quizAttempts++;
        if (this.quizScore == null || score > this.quizScore) {
            this.quizScore = score;
        }
    }

    public void addTimeSpent(int seconds) {
        this.timeSpentSeconds += seconds;
        this.lastAccessedAt = Instant.now();
    }

    public void toggleBookmark() {
        this.bookmarked = !this.bookmarked;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserLearningProgress that)) return false;
        return id != null && id.equals(that.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "UserLearningProgress{" +
                "id=" + id +
                ", status=" + status +
                ", progressPercentage=" + progressPercentage +
                '}';
    }
}
