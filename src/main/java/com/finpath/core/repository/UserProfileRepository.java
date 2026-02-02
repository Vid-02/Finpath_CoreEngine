package com.finpath.core.repository;

import com.finpath.core.entity.UserProfile;
import com.finpath.core.entity.VisaStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for UserProfile entity operations.
 */
@Repository
public interface UserProfileRepository extends JpaRepository<UserProfile, UUID> {

    /**
     * Find profile by user ID.
     */
    Optional<UserProfile> findByUserId(UUID userId);

    /**
     * Find profile by user's Auth0 ID.
     */
    @Query("SELECT p FROM UserProfile p JOIN p.user u WHERE u.auth0Id = :auth0Id")
    Optional<UserProfile> findByUserAuth0Id(@Param("auth0Id") String auth0Id);

    /**
     * Find profiles by visa status.
     */
    List<UserProfile> findByVisaStatus(VisaStatus visaStatus);

    /**
     * Find profiles with expiring visas (for notification purposes).
     */
    @Query("SELECT p FROM UserProfile p WHERE p.visaExpiryDate IS NOT NULL AND p.visaExpiryDate BETWEEN :today AND :threshold")
    List<UserProfile> findProfilesWithExpiringVisas(
        @Param("today") LocalDate today, 
        @Param("threshold") LocalDate threshold
    );

    /**
     * Find profiles by country.
     */
    List<UserProfile> findByCurrentCountryAndCurrentState(String country, String state);

    /**
     * Count profiles by visa status.
     */
    @Query("SELECT p.visaStatus, COUNT(p) FROM UserProfile p WHERE p.visaStatus IS NOT NULL GROUP BY p.visaStatus")
    List<Object[]> countByVisaStatus();

    /**
     * Check if profile exists for user.
     */
    boolean existsByUserId(UUID userId);

    /**
     * Find profiles needing visa-specific guidance.
     */
    @Query("SELECT p FROM UserProfile p WHERE p.visaStatus IS NOT NULL " +
           "AND p.visaStatus NOT IN ('US_CITIZEN', 'GREEN_CARD', 'NO_VISA_REQUIRED')")
    List<UserProfile> findProfilesNeedingVisaGuidance();
}
