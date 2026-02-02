package com.finpath.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

/**
 * Learning module entity representing educational content.
 */
@Entity
@Table(name = "learning_modules", indexes = {
    @Index(name = "idx_learning_modules_slug", columnList = "slug"),
    @Index(name = "idx_learning_modules_category", columnList = "category")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LearningModule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true, nullable = false, length = 100)
    private String slug;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(name = "estimated_minutes")
    @Builder.Default
    private Integer estimatedMinutes = 10;

    @Column(name = "difficulty_level")
    @Builder.Default
    private Integer difficultyLevel = 1;

    @Column(name = "is_published")
    @Builder.Default
    private Boolean isPublished = false;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "sort_order")
    @Builder.Default
    private Integer sortOrder = 0;

    // Timestamps
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    /**
     * Common learning module categories.
     */
    public static class Categories {
        public static final String BASICS = "basics";
        public static final String INTERMEDIATE = "intermediate";
        public static final String ADVANCED = "advanced";
        public static final String VISA_SPECIFIC = "visa_specific";
        public static final String TAX = "tax";
        public static final String RETIREMENT = "retirement";
    }

    public void publish() {
        this.isPublished = true;
        this.publishedAt = Instant.now();
    }

    public void unpublish() {
        this.isPublished = false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LearningModule that)) return false;
        return id != null && id.equals(that.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "LearningModule{" +
                "id=" + id +
                ", slug='" + slug + '\'' +
                ", title='" + title + '\'' +
                ", category='" + category + '\'' +
                '}';
    }
}
