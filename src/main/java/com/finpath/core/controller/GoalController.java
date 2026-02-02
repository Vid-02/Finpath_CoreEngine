package com.finpath.core.controller;

import com.finpath.core.dto.ApiResponse;
import com.finpath.core.dto.FinancialGoalDTO;
import com.finpath.core.entity.GoalStatus;
import com.finpath.core.entity.User;
import com.finpath.core.service.FinancialGoalService;
import com.finpath.core.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * REST controller for financial goal operations.
 */
@RestController
@RequestMapping("/api/v1/goals")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Financial Goals", description = "Financial goal management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class GoalController {

    private final FinancialGoalService goalService;
    private final UserService userService;

    /**
     * Create a new financial goal.
     */
    @PostMapping
    @Operation(summary = "Create a new financial goal")
    public ResponseEntity<ApiResponse<FinancialGoalDTO>> createGoal(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateGoalRequest request) {
        UUID userId = getUserId(jwt);
        
        FinancialGoalDTO goal = goalService.createGoal(
                userId,
                request.getTitle(),
                request.getDescription(),
                request.getTargetAmount(),
                request.getCurrentAmount(),
                request.getCurrency(),
                request.getTargetDate(),
                request.getPriority(),
                request.getCategory()
        );
        
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(goal, "Goal created successfully"));
    }

    /**
     * Get all goals for current user.
     */
    @GetMapping
    @Operation(summary = "Get all goals for current user")
    public ResponseEntity<ApiResponse<List<FinancialGoalDTO>>> getAllGoals(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = getUserId(jwt);
        List<FinancialGoalDTO> goals = goalService.getGoalsByUserId(userId);
        return ResponseEntity.ok(ApiResponse.success(goals));
    }

    /**
     * Get goals with pagination.
     */
    @GetMapping("/paginated")
    @Operation(summary = "Get goals with pagination")
    public ResponseEntity<ApiResponse<Page<FinancialGoalDTO>>> getGoalsPaginated(
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 10) Pageable pageable) {
        UUID userId = getUserId(jwt);
        Page<FinancialGoalDTO> goals = goalService.getGoalsByUserId(userId, pageable);
        return ResponseEntity.ok(ApiResponse.success(goals));
    }

    /**
     * Get active goals only.
     */
    @GetMapping("/active")
    @Operation(summary = "Get active goals only")
    public ResponseEntity<ApiResponse<List<FinancialGoalDTO>>> getActiveGoals(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = getUserId(jwt);
        List<FinancialGoalDTO> goals = goalService.getActiveGoals(userId);
        return ResponseEntity.ok(ApiResponse.success(goals));
    }

    /**
     * Get overdue goals.
     */
    @GetMapping("/overdue")
    @Operation(summary = "Get overdue goals")
    public ResponseEntity<ApiResponse<List<FinancialGoalDTO>>> getOverdueGoals(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = getUserId(jwt);
        List<FinancialGoalDTO> goals = goalService.getOverdueGoals(userId);
        return ResponseEntity.ok(ApiResponse.success(goals));
    }

    /**
     * Get goal summary statistics.
     */
    @GetMapping("/summary")
    @Operation(summary = "Get goal summary statistics")
    public ResponseEntity<ApiResponse<FinancialGoalService.GoalSummary>> getGoalSummary(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = getUserId(jwt);
        FinancialGoalService.GoalSummary summary = goalService.getGoalSummary(userId);
        return ResponseEntity.ok(ApiResponse.success(summary));
    }

    /**
     * Get a specific goal by ID.
     */
    @GetMapping("/{goalId}")
    @Operation(summary = "Get a specific goal by ID")
    public ResponseEntity<ApiResponse<FinancialGoalDTO>> getGoalById(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID goalId) {
        UUID userId = getUserId(jwt);
        FinancialGoalDTO goal = goalService.getGoalById(goalId, userId);
        return ResponseEntity.ok(ApiResponse.success(goal));
    }

    /**
     * Update a goal.
     */
    @PatchMapping("/{goalId}")
    @Operation(summary = "Update a goal")
    public ResponseEntity<ApiResponse<FinancialGoalDTO>> updateGoal(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID goalId,
            @Valid @RequestBody UpdateGoalRequest request) {
        UUID userId = getUserId(jwt);
        
        FinancialGoalDTO updated = goalService.updateGoal(
                goalId,
                userId,
                request.getTitle(),
                request.getDescription(),
                request.getTargetAmount(),
                request.getTargetDate(),
                request.getPriority(),
                request.getCategory()
        );
        
        return ResponseEntity.ok(ApiResponse.success(updated, "Goal updated successfully"));
    }

    /**
     * Update goal progress.
     */
    @PatchMapping("/{goalId}/progress")
    @Operation(summary = "Update goal progress")
    public ResponseEntity<ApiResponse<FinancialGoalDTO>> updateProgress(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID goalId,
            @Valid @RequestBody UpdateProgressRequest request) {
        UUID userId = getUserId(jwt);
        FinancialGoalDTO updated = goalService.updateProgress(goalId, userId, request.getCurrentAmount());
        return ResponseEntity.ok(ApiResponse.success(updated, "Progress updated successfully"));
    }

    /**
     * Update goal status.
     */
    @PatchMapping("/{goalId}/status")
    @Operation(summary = "Update goal status")
    public ResponseEntity<ApiResponse<FinancialGoalDTO>> updateStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID goalId,
            @RequestBody UpdateStatusRequest request) {
        UUID userId = getUserId(jwt);
        FinancialGoalDTO updated = goalService.updateStatus(goalId, userId, request.getStatus());
        return ResponseEntity.ok(ApiResponse.success(updated, "Status updated successfully"));
    }

    /**
     * Delete a goal.
     */
    @DeleteMapping("/{goalId}")
    @Operation(summary = "Delete a goal")
    public ResponseEntity<ApiResponse<Void>> deleteGoal(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID goalId) {
        UUID userId = getUserId(jwt);
        goalService.deleteGoal(goalId, userId);
        return ResponseEntity.ok(ApiResponse.success(null, "Goal deleted successfully"));
    }

    // Helper method
    private UUID getUserId(Jwt jwt) {
        String auth0Id = jwt.getSubject();
        User user = userService.getUserByAuth0Id(auth0Id);
        return user.getId();
    }

    // Request DTOs
    @Data
    static class CreateGoalRequest {
        @NotBlank(message = "Title is required")
        @Size(max = 255)
        private String title;
        
        @Size(max = 2000)
        private String description;
        
        @DecimalMin(value = "0.01")
        private BigDecimal targetAmount;
        
        @DecimalMin(value = "0.00")
        private BigDecimal currentAmount;
        
        @Size(max = 3)
        private String currency;
        
        private LocalDate targetDate;
        
        @Min(1) @Max(10)
        private Integer priority;
        
        @Size(max = 100)
        private String category;
    }

    @Data
    static class UpdateGoalRequest {
        @Size(max = 255)
        private String title;
        
        @Size(max = 2000)
        private String description;
        
        @DecimalMin(value = "0.01")
        private BigDecimal targetAmount;
        
        private LocalDate targetDate;
        
        @Min(1) @Max(10)
        private Integer priority;
        
        @Size(max = 100)
        private String category;
    }

    @Data
    static class UpdateProgressRequest {
        @NotNull
        @DecimalMin(value = "0.00")
        private BigDecimal currentAmount;
    }

    @Data
    static class UpdateStatusRequest {
        @NotNull
        private GoalStatus status;
    }
}
