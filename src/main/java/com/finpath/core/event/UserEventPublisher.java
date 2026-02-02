package com.finpath.core.event;

import com.finpath.core.entity.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Publishes domain events to Kafka topics.
 * Events are used by other services (GrowthLoop, AskFinPath) for:
 * - Analytics and tracking
 * - Personalization
 * - Notifications
 * - AI model improvement
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class UserEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${finpath.kafka.topics.user-events:finpath-user-events}")
    private String userEventsTopic;

    @Value("${finpath.kafka.topics.audit-events:finpath-audit-events}")
    private String auditEventsTopic;

    // ==================== User Events ====================

    @Async
    public void publishUserCreated(User user) {
        UserEvent event = UserEvent.builder()
                .eventType("USER_CREATED")
                .userId(user.getId())
                .email(user.getEmail())
                .timestamp(Instant.now())
                .build();
        
        sendEvent(userEventsTopic, user.getId().toString(), event);
        log.info("Published USER_CREATED event for user: {}", user.getId());
    }

    @Async
    public void publishUserLogin(User user) {
        UserEvent event = UserEvent.builder()
                .eventType("USER_LOGIN")
                .userId(user.getId())
                .email(user.getEmail())
                .timestamp(Instant.now())
                .build();
        
        sendEvent(userEventsTopic, user.getId().toString(), event);
        log.debug("Published USER_LOGIN event for user: {}", user.getId());
    }

    @Async
    public void publishUserDeleted(User user) {
        UserEvent event = UserEvent.builder()
                .eventType("USER_DELETED")
                .userId(user.getId())
                .timestamp(Instant.now())
                .build();
        
        sendEvent(userEventsTopic, user.getId().toString(), event);
        log.info("Published USER_DELETED event for user: {}", user.getId());
    }

    // ==================== Profile Events ====================

    @Async
    public void publishProfileUpdated(UserProfile profile) {
        ProfileEvent event = ProfileEvent.builder()
                .eventType("PROFILE_UPDATED")
                .userId(profile.getUser().getId())
                .profileId(profile.getId())
                .visaStatus(profile.getVisaStatus() != null ? profile.getVisaStatus().name() : null)
                .riskTolerance(profile.getRiskTolerance() != null ? profile.getRiskTolerance().name() : null)
                .timestamp(Instant.now())
                .build();
        
        sendEvent(userEventsTopic, profile.getUser().getId().toString(), event);
        log.debug("Published PROFILE_UPDATED event for user: {}", profile.getUser().getId());
    }

    // ==================== Goal Events ====================

    @Async
    public void publishGoalCreated(FinancialGoal goal) {
        GoalEvent event = GoalEvent.builder()
                .eventType("GOAL_CREATED")
                .userId(goal.getUser().getId())
                .goalId(goal.getId())
                .category(goal.getCategory())
                .targetAmount(goal.getTargetAmount() != null ? goal.getTargetAmount().doubleValue() : null)
                .timestamp(Instant.now())
                .build();
        
        sendEvent(userEventsTopic, goal.getUser().getId().toString(), event);
        log.debug("Published GOAL_CREATED event: {}", goal.getId());
    }

    @Async
    public void publishGoalUpdated(FinancialGoal goal) {
        GoalEvent event = GoalEvent.builder()
                .eventType("GOAL_UPDATED")
                .userId(goal.getUser().getId())
                .goalId(goal.getId())
                .category(goal.getCategory())
                .status(goal.getStatus().name())
                .progressPercentage(goal.getProgressPercentage() != null ? goal.getProgressPercentage().doubleValue() : null)
                .timestamp(Instant.now())
                .build();
        
        sendEvent(userEventsTopic, goal.getUser().getId().toString(), event);
        log.debug("Published GOAL_UPDATED event: {}", goal.getId());
    }

    @Async
    public void publishGoalCompleted(FinancialGoal goal) {
        GoalEvent event = GoalEvent.builder()
                .eventType("GOAL_COMPLETED")
                .userId(goal.getUser().getId())
                .goalId(goal.getId())
                .category(goal.getCategory())
                .targetAmount(goal.getTargetAmount() != null ? goal.getTargetAmount().doubleValue() : null)
                .timestamp(Instant.now())
                .build();
        
        sendEvent(userEventsTopic, goal.getUser().getId().toString(), event);
        log.info("Published GOAL_COMPLETED event: {}", goal.getId());
    }

    // ==================== Learning Events ====================

    @Async
    public void publishLearningStarted(UserLearningProgress progress) {
        LearningEvent event = LearningEvent.builder()
                .eventType("LEARNING_STARTED")
                .userId(progress.getUser().getId())
                .moduleId(progress.getModule().getId())
                .moduleSlug(progress.getModule().getSlug())
                .moduleCategory(progress.getModule().getCategory())
                .timestamp(Instant.now())
                .build();
        
        sendEvent(userEventsTopic, progress.getUser().getId().toString(), event);
        log.debug("Published LEARNING_STARTED event for module: {}", progress.getModule().getSlug());
    }

    @Async
    public void publishLearningCompleted(UserLearningProgress progress) {
        LearningEvent event = LearningEvent.builder()
                .eventType("LEARNING_COMPLETED")
                .userId(progress.getUser().getId())
                .moduleId(progress.getModule().getId())
                .moduleSlug(progress.getModule().getSlug())
                .moduleCategory(progress.getModule().getCategory())
                .quizScore(progress.getQuizScore())
                .timeSpentSeconds(progress.getTimeSpentSeconds())
                .timestamp(Instant.now())
                .build();
        
        sendEvent(userEventsTopic, progress.getUser().getId().toString(), event);
        log.info("Published LEARNING_COMPLETED event for module: {}", progress.getModule().getSlug());
    }

    // ==================== Helper Methods ====================

    private void sendEvent(String topic, String key, Object event) {
        try {
            CompletableFuture<SendResult<String, Object>> future = 
                    kafkaTemplate.send(topic, key, event);
            
            future.whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Failed to send event to topic {}: {}", topic, ex.getMessage());
                } else {
                    log.trace("Event sent to topic {} partition {} offset {}", 
                            topic, 
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                }
            });
        } catch (Exception e) {
            // Don't let event publishing failures break the main flow
            log.error("Error publishing event to {}: {}", topic, e.getMessage());
        }
    }

    // ==================== Event Classes ====================

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class UserEvent {
        private String eventType;
        private UUID userId;
        private String email;
        private Instant timestamp;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ProfileEvent {
        private String eventType;
        private UUID userId;
        private UUID profileId;
        private String visaStatus;
        private String riskTolerance;
        private Instant timestamp;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class GoalEvent {
        private String eventType;
        private UUID userId;
        private UUID goalId;
        private String category;
        private String status;
        private Double targetAmount;
        private Double progressPercentage;
        private Instant timestamp;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class LearningEvent {
        private String eventType;
        private UUID userId;
        private UUID moduleId;
        private String moduleSlug;
        private String moduleCategory;
        private Integer quizScore;
        private Integer timeSpentSeconds;
        private Instant timestamp;
    }
}
