package com.finpath.core.service;

import com.finpath.core.dto.UserDTO;
import com.finpath.core.entity.User;
import com.finpath.core.entity.UserProfile;
import com.finpath.core.event.UserEventPublisher;
import com.finpath.core.exception.ResourceNotFoundException;
import com.finpath.core.exception.DuplicateResourceException;
import com.finpath.core.repository.UserRepository;
import com.finpath.core.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Service for user management operations.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserEventPublisher eventPublisher;
    private final AuditService auditService;

    /**
     * Find or create user from Auth0 authentication.
     * Called when user logs in via Auth0.
     */
    @Transactional
    public User findOrCreateFromAuth0(String auth0Id, String email, boolean emailVerified) {
        return userRepository.findByAuth0Id(auth0Id)
                .map(user -> {
                    // Update last login
                    user.recordLogin();
                    if (emailVerified && !user.getEmailVerified()) {
                        user.setEmailVerified(true);
                    }
                    User saved = userRepository.save(user);
                    eventPublisher.publishUserLogin(saved);
                    auditService.logLogin(saved);
                    return saved;
                })
                .orElseGet(() -> createNewUser(auth0Id, email, emailVerified));
    }

    /**
     * Create a new user.
     */
    @Transactional
    public User createNewUser(String auth0Id, String email, boolean emailVerified) {
        // Check for duplicates
        if (userRepository.existsByAuth0Id(auth0Id)) {
            throw new DuplicateResourceException("User with Auth0 ID already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("User with email already exists");
        }

        User user = User.builder()
                .auth0Id(auth0Id)
                .email(email.toLowerCase())
                .emailVerified(emailVerified)
                .isActive(true)
                .build();

        User savedUser = userRepository.save(user);
        log.info("Created new user: {}", savedUser.getId());

        // Create empty profile
        UserProfile profile = UserProfile.builder()
                .user(savedUser)
                .build();
        userProfileRepository.save(profile);

        // Publish event
        eventPublisher.publishUserCreated(savedUser);
        auditService.logCreate("user", savedUser.getId(), savedUser);

        return savedUser;
    }

    /**
     * Get user by ID.
     */
    @Cacheable(value = "users", key = "#userId")
    @Transactional(readOnly = true)
    public User getUserById(UUID userId) {
        return userRepository.findActiveById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
    }

    /**
     * Get user by Auth0 ID.
     */
    @Transactional(readOnly = true)
    public User getUserByAuth0Id(String auth0Id) {
        return userRepository.findActiveByAuth0Id(auth0Id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "auth0Id", auth0Id));
    }

    /**
     * Get user DTO by ID.
     */
    @Transactional(readOnly = true)
    public UserDTO getUserDTOById(UUID userId) {
        User user = getUserById(userId);
        return UserDTO.fromEntity(user);
    }

    /**
     * Update user email verification status.
     */
    @Transactional
    @CacheEvict(value = "users", key = "#userId")
    public User updateEmailVerified(UUID userId, boolean verified) {
        User user = getUserById(userId);
        user.setEmailVerified(verified);
        User saved = userRepository.save(user);
        auditService.logUpdate("user", userId, "emailVerified", !verified, verified);
        return saved;
    }

    /**
     * Soft delete user.
     */
    @Transactional
    @CacheEvict(value = "users", key = "#userId")
    public void deleteUser(UUID userId) {
        User user = getUserById(userId);
        user.softDelete();
        userRepository.save(user);
        
        eventPublisher.publishUserDeleted(user);
        auditService.logDelete("user", userId);
        
        log.info("Soft deleted user: {}", userId);
    }

    /**
     * Check if user exists.
     */
    @Transactional(readOnly = true)
    public boolean existsByAuth0Id(String auth0Id) {
        return userRepository.existsByAuth0Id(auth0Id);
    }

    /**
     * Count total active users.
     */
    @Transactional(readOnly = true)
    public long countActiveUsers() {
        return userRepository.countActiveUsers();
    }
}
