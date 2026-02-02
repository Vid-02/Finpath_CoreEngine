package com.finpath.core.controller;

import com.finpath.core.dto.ApiResponse;
import com.finpath.core.dto.UserDTO;
import com.finpath.core.dto.UserProfileDTO;
import com.finpath.core.entity.User;
import com.finpath.core.service.UserService;
import com.finpath.core.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 * REST controller for user operations.
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Users", description = "User management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;
    private final UserProfileService profileService;

    /**
     * Get current authenticated user.
     */
    @GetMapping("/me")
    @Operation(summary = "Get current user", description = "Returns the currently authenticated user")
    public ResponseEntity<ApiResponse<UserDTO>> getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        String auth0Id = jwt.getSubject();
        User user = userService.getUserByAuth0Id(auth0Id);
        return ResponseEntity.ok(ApiResponse.success(UserDTO.fromEntity(user)));
    }

    /**
     * Get current user's profile.
     */
    @GetMapping("/me/profile")
    @Operation(summary = "Get current user's profile", description = "Returns the profile of the currently authenticated user")
    public ResponseEntity<ApiResponse<UserProfileDTO>> getCurrentUserProfile(@AuthenticationPrincipal Jwt jwt) {
        String auth0Id = jwt.getSubject();
        UserProfileDTO profile = profileService.getProfileByAuth0Id(auth0Id);
        return ResponseEntity.ok(ApiResponse.success(profile));
    }

    /**
     * Update current user's profile.
     */
    @PatchMapping("/me/profile")
    @Operation(summary = "Update current user's profile", description = "Partially updates the current user's profile")
    public ResponseEntity<ApiResponse<UserProfileDTO>> updateProfile(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody Map<String, Object> updates) {
        String auth0Id = jwt.getSubject();
        User user = userService.getUserByAuth0Id(auth0Id);
        UserProfileDTO updated = profileService.updateProfile(user.getId(), updates);
        return ResponseEntity.ok(ApiResponse.success(updated, "Profile updated successfully"));
    }

    /**
     * Check if profile is complete.
     */
    @GetMapping("/me/profile/status")
    @Operation(summary = "Check profile completion status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getProfileStatus(@AuthenticationPrincipal Jwt jwt) {
        String auth0Id = jwt.getSubject();
        User user = userService.getUserByAuth0Id(auth0Id);
        boolean incomplete = profileService.isProfileIncomplete(user.getId());
        
        return ResponseEntity.ok(ApiResponse.success(Map.of(
            "isComplete", !incomplete,
            "needsCompletion", incomplete
        )));
    }

    /**
     * Delete current user (soft delete).
     */
    @DeleteMapping("/me")
    @Operation(summary = "Delete current user", description = "Soft deletes the current user's account")
    public ResponseEntity<ApiResponse<Void>> deleteCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        String auth0Id = jwt.getSubject();
        User user = userService.getUserByAuth0Id(auth0Id);
        userService.deleteUser(user.getId());
        return ResponseEntity.ok(ApiResponse.success(null, "Account deleted successfully"));
    }

    /**
     * Get user by ID (admin only in production).
     */
    @GetMapping("/{userId}")
    @Operation(summary = "Get user by ID", description = "Returns a user by their ID")
    public ResponseEntity<ApiResponse<UserDTO>> getUserById(@PathVariable UUID userId) {
        UserDTO user = userService.getUserDTOById(userId);
        return ResponseEntity.ok(ApiResponse.success(user));
    }
}
