package com.finpath.core.controller;

import com.finpath.core.dto.ApiResponse;
import com.finpath.core.dto.LearningModuleDTO;
import com.finpath.core.entity.User;
import com.finpath.core.entity.UserLearningProgress;
import com.finpath.core.service.LearningService;
import com.finpath.core.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for learning module operations.
 */
@RestController
@RequestMapping("/api/v1/learning")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Learning", description = "Learning module and progress endpoints")
public class LearningController {

    private final LearningService learningService;
    private final UserService userService;

    // ==================== Public Endpoints (No Auth Required) ====================

    /**
     * Get all published modules.
     */
    @GetMapping("/modules")
    @Operation(summary = "Get all published learning modules")
    public ResponseEntity<ApiResponse<List<LearningModuleDTO>>> getAllModules() {
        List<LearningModuleDTO> modules = learningService.getAllPublishedModules();
        return ResponseEntity.ok(ApiResponse.success(modules));
    }

    /**
     * Get modules by category.
     */
    @GetMapping("/modules/category/{category}")
    @Operation(summary = "Get modules by category")
    public ResponseEntity<ApiResponse<List<LearningModuleDTO>>> getModulesByCategory(@PathVariable String category) {
        List<LearningModuleDTO> modules = learningService.getModulesByCategory(category);
        return ResponseEntity.ok(ApiResponse.success(modules));
    }

    /**
     * Get a module by slug.
     */
    @GetMapping("/modules/{slug}")
    @Operation(summary = "Get a module by slug")
    public ResponseEntity<ApiResponse<LearningModuleDTO>> getModuleBySlug(@PathVariable String slug) {
        LearningModuleDTO module = learningService.getModuleBySlug(slug);
        return ResponseEntity.ok(ApiResponse.success(module));
    }

    /**
     * Search modules.
     */
    @GetMapping("/modules/search")
    @Operation(summary = "Search modules")
    public ResponseEntity<ApiResponse<List<LearningModuleDTO>>> searchModules(@RequestParam String q) {
        List<LearningModuleDTO> modules = learningService.searchModules(q);
        return ResponseEntity.ok(ApiResponse.success(modules));
    }

    /**
     * Get all categories.
     */
    @GetMapping("/categories")
    @Operation(summary = "Get all learning categories")
    public ResponseEntity<ApiResponse<List<String>>> getAllCategories() {
        List<String> categories = learningService.getAllCategories();
        return ResponseEntity.ok(ApiResponse.success(categories));
    }

    // ==================== Authenticated Endpoints ====================

    /**
     * Get all modules with user's progress.
     */
    @GetMapping("/modules/with-progress")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get all modules with user's progress")
    public ResponseEntity<ApiResponse<List<LearningModuleDTO>>> getAllModulesWithProgress(
            @AuthenticationPrincipal Jwt jwt) {
        UUID userId = getUserId(jwt);
        List<LearningModuleDTO> modules = learningService.getAllModulesWithProgress(userId);
        return ResponseEntity.ok(ApiResponse.success(modules));
    }

    /**
     * Get module by slug with user's progress.
     */
    @GetMapping("/modules/{slug}/with-progress")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get module by slug with user's progress")
    public ResponseEntity<ApiResponse<LearningModuleDTO>> getModuleWithProgress(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String slug) {
        UUID userId = getUserId(jwt);
        LearningModuleDTO module = learningService.getModuleBySlugWithProgress(slug, userId);
        return ResponseEntity.ok(ApiResponse.success(module));
    }

    /**
     * Start a learning module.
     */
    @PostMapping("/modules/{slug}/start")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Start a learning module")
    public ResponseEntity<ApiResponse<ProgressResponse>> startModule(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String slug) {
        UUID userId = getUserId(jwt);
        UserLearningProgress progress = learningService.startModule(userId, slug);
        return ResponseEntity.ok(ApiResponse.success(ProgressResponse.from(progress), "Module started"));
    }

    /**
     * Update progress on a module.
     */
    @PatchMapping("/modules/{slug}/progress")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Update progress on a module")
    public ResponseEntity<ApiResponse<ProgressResponse>> updateProgress(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String slug,
            @Valid @RequestBody UpdateProgressRequest request) {
        UUID userId = getUserId(jwt);
        UserLearningProgress progress = learningService.updateProgress(userId, slug, request.getProgressPercentage());
        return ResponseEntity.ok(ApiResponse.success(ProgressResponse.from(progress), "Progress updated"));
    }

    /**
     * Complete a module.
     */
    @PostMapping("/modules/{slug}/complete")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Mark a module as complete")
    public ResponseEntity<ApiResponse<ProgressResponse>> completeModule(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String slug) {
        UUID userId = getUserId(jwt);
        UserLearningProgress progress = learningService.completeModule(userId, slug);
        return ResponseEntity.ok(ApiResponse.success(ProgressResponse.from(progress), "Module completed!"));
    }

    /**
     * Submit quiz result.
     */
    @PostMapping("/modules/{slug}/quiz")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Submit quiz result")
    public ResponseEntity<ApiResponse<ProgressResponse>> submitQuiz(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String slug,
            @Valid @RequestBody SubmitQuizRequest request) {
        UUID userId = getUserId(jwt);
        UserLearningProgress progress = learningService.submitQuizResult(userId, slug, request.getScore());
        return ResponseEntity.ok(ApiResponse.success(ProgressResponse.from(progress), "Quiz submitted"));
    }

    /**
     * Add time spent on a module.
     */
    @PostMapping("/modules/{slug}/time")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Record time spent on a module")
    public ResponseEntity<ApiResponse<ProgressResponse>> addTimeSpent(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String slug,
            @Valid @RequestBody AddTimeRequest request) {
        UUID userId = getUserId(jwt);
        UserLearningProgress progress = learningService.addTimeSpent(userId, slug, request.getSeconds());
        return ResponseEntity.ok(ApiResponse.success(ProgressResponse.from(progress)));
    }

    /**
     * Toggle bookmark on a module.
     */
    @PostMapping("/modules/{slug}/bookmark")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Toggle bookmark on a module")
    public ResponseEntity<ApiResponse<ProgressResponse>> toggleBookmark(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String slug) {
        UUID userId = getUserId(jwt);
        UserLearningProgress progress = learningService.toggleBookmark(userId, slug);
        String message = progress.getBookmarked() ? "Module bookmarked" : "Bookmark removed";
        return ResponseEntity.ok(ApiResponse.success(ProgressResponse.from(progress), message));
    }

    /**
     * Update notes on a module.
     */
    @PatchMapping("/modules/{slug}/notes")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Update notes on a module")
    public ResponseEntity<ApiResponse<ProgressResponse>> updateNotes(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String slug,
            @Valid @RequestBody UpdateNotesRequest request) {
        UUID userId = getUserId(jwt);
        UserLearningProgress progress = learningService.updateNotes(userId, slug, request.getNotes());
        return ResponseEntity.ok(ApiResponse.success(ProgressResponse.from(progress), "Notes saved"));
    }

    /**
     * Get learning summary for current user.
     */
    @GetMapping("/summary")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get learning summary for current user")
    public ResponseEntity<ApiResponse<LearningService.LearningSummary>> getLearningSummary(
            @AuthenticationPrincipal Jwt jwt) {
        UUID userId = getUserId(jwt);
        LearningService.LearningSummary summary = learningService.getLearningSummary(userId);
        return ResponseEntity.ok(ApiResponse.success(summary));
    }

    /**
     * Get bookmarked modules.
     */
    @GetMapping("/bookmarks")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get bookmarked modules")
    public ResponseEntity<ApiResponse<List<ProgressResponse>>> getBookmarkedModules(
            @AuthenticationPrincipal Jwt jwt) {
        UUID userId = getUserId(jwt);
        List<UserLearningProgress> bookmarks = learningService.getBookmarkedModules(userId);
        List<ProgressResponse> response = bookmarks.stream().map(ProgressResponse::from).toList();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * Get recent activity.
     */
    @GetMapping("/activity")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get recent learning activity")
    public ResponseEntity<ApiResponse<List<ProgressResponse>>> getRecentActivity(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "5") int limit) {
        UUID userId = getUserId(jwt);
        List<UserLearningProgress> activity = learningService.getRecentActivity(userId, limit);
        List<ProgressResponse> response = activity.stream().map(ProgressResponse::from).toList();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // Helper method
    private UUID getUserId(Jwt jwt) {
        String auth0Id = jwt.getSubject();
        User user = userService.getUserByAuth0Id(auth0Id);
        return user.getId();
    }

    // Request/Response DTOs
    @Data
    static class UpdateProgressRequest {
        @NotNull @Min(0) @Max(100)
        private Integer progressPercentage;
    }

    @Data
    static class SubmitQuizRequest {
        @NotNull @Min(0) @Max(100)
        private Integer score;
    }

    @Data
    static class AddTimeRequest {
        @NotNull @Min(0)
        private Integer seconds;
    }

    @Data
    static class UpdateNotesRequest {
        @Size(max = 10000)
        private String notes;
    }

    @Data
    static class ProgressResponse {
        private UUID id;
        private String moduleSlug;
        private String moduleTitle;
        private String status;
        private Integer progressPercentage;
        private Integer quizScore;
        private Integer timeSpentMinutes;
        private Boolean bookmarked;
        private String notes;

        static ProgressResponse from(UserLearningProgress p) {
            ProgressResponse r = new ProgressResponse();
            r.id = p.getId();
            r.moduleSlug = p.getModule() != null ? p.getModule().getSlug() : null;
            r.moduleTitle = p.getModule() != null ? p.getModule().getTitle() : null;
            r.status = p.getStatus() != null ? p.getStatus().name() : null;
            r.progressPercentage = p.getProgressPercentage();
            r.quizScore = p.getQuizScore();
            r.timeSpentMinutes = p.getTimeSpentSeconds() != null ? p.getTimeSpentSeconds() / 60 : 0;
            r.bookmarked = p.getBookmarked();
            r.notes = p.getNotes();
            return r;
        }
    }
}
