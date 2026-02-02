package com.finpath.core.repository;

import com.finpath.core.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for User entity operations.
 */
@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    /**
     * Find user by Auth0 ID.
     */
    Optional<User> findByAuth0Id(String auth0Id);

    /**
     * Find user by email (case-insensitive).
     */
    @Query("SELECT u FROM User u WHERE LOWER(u.email) = LOWER(:email) AND u.isActive = true")
    Optional<User> findByEmailIgnoreCase(@Param("email") String email);

    /**
     * Check if email exists.
     */
    boolean existsByEmailIgnoreCase(String email);

    /**
     * Check if Auth0 ID exists.
     */
    boolean existsByAuth0Id(String auth0Id);

    /**
     * Find active user by ID.
     */
    @Query("SELECT u FROM User u WHERE u.id = :id AND u.isActive = true AND u.deletedAt IS NULL")
    Optional<User> findActiveById(@Param("id") UUID id);

    /**
     * Find active user by Auth0 ID.
     */
    @Query("SELECT u FROM User u WHERE u.auth0Id = :auth0Id AND u.isActive = true AND u.deletedAt IS NULL")
    Optional<User> findActiveByAuth0Id(@Param("auth0Id") String auth0Id);

    /**
     * Update last login timestamp.
     */
    @Modifying
    @Query("UPDATE User u SET u.lastLoginAt = :loginAt WHERE u.id = :userId")
    void updateLastLoginAt(@Param("userId") UUID userId, @Param("loginAt") Instant loginAt);

    /**
     * Soft delete user.
     */
    @Modifying
    @Query("UPDATE User u SET u.deletedAt = :deletedAt, u.isActive = false WHERE u.id = :userId")
    void softDelete(@Param("userId") UUID userId, @Param("deletedAt") Instant deletedAt);

    /**
     * Count active users.
     */
    @Query("SELECT COUNT(u) FROM User u WHERE u.isActive = true AND u.deletedAt IS NULL")
    long countActiveUsers();

    /**
     * Find users who haven't logged in for a period (for re-engagement).
     */
    @Query("SELECT u FROM User u WHERE u.isActive = true AND u.lastLoginAt < :threshold")
    java.util.List<User> findInactiveUsers(@Param("threshold") Instant threshold);
}
