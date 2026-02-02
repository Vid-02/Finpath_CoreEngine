package com.finpath.core.service;

import com.finpath.core.dto.UserProfileDTO;
import com.finpath.core.entity.User;
import com.finpath.core.entity.UserProfile;
import com.finpath.core.entity.VisaStatus;
import com.finpath.core.entity.RiskTolerance;
import com.finpath.core.entity.InvestmentTimeline;
import com.finpath.core.event.UserEventPublisher;
import com.finpath.core.exception.ResourceNotFoundException;
import com.finpath.core.repository.UserProfileRepository;
import com.finpath.core.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service for user profile management.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserProfileService {

    private final UserProfileRepository profileRepository;
    private final UserRepository userRepository;
    private final UserEventPublisher eventPublisher;
    private final AuditService auditService;

    /**
     * Get profile by user ID.
     */
    @Cacheable(value = "profiles", key = "#userId")
    @Transactional(readOnly = true)
    public UserProfile getProfileByUserId(UUID userId) {
        return profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile", "userId", userId));
    }

    /**
     * Get profile DTO by user ID.
     */
    @Transactional(readOnly = true)
    public UserProfileDTO getProfileDTOByUserId(UUID userId) {
        UserProfile profile = getProfileByUserId(userId);
        return UserProfileDTO.fromEntity(profile);
    }

    /**
     * Get profile by Auth0 ID.
     */
    @Transactional(readOnly = true)
    public UserProfileDTO getProfileByAuth0Id(String auth0Id) {
        UserProfile profile = profileRepository.findByUserAuth0Id(auth0Id)
                .orElseThrow(() -> new ResourceNotFoundException("Profile", "auth0Id", auth0Id));
        return UserProfileDTO.fromEntity(profile);
    }

    /**
     * Update user profile.
     */
    @Transactional
    @CacheEvict(value = "profiles", key = "#userId")
    public UserProfileDTO updateProfile(UUID userId, Map<String, Object> updates) {
        UserProfile profile = getProfileByUserId(userId);
        
        // Track changes for audit
        Map<String, Object> oldValues = captureCurrentValues(profile);
        
        // Apply updates
        applyUpdates(profile, updates);
        
        UserProfile saved = profileRepository.save(profile);
        
        // Publish event and audit
        eventPublisher.publishProfileUpdated(saved);
        auditService.logUpdate("profile", profile.getId(), oldValues, updates);
        
        log.info("Updated profile for user: {}", userId);
        return UserProfileDTO.fromEntity(saved);
    }

    /**
     * Update visa status.
     */
    @Transactional
    @CacheEvict(value = "profiles", key = "#userId")
    public UserProfileDTO updateVisaStatus(UUID userId, VisaStatus visaStatus, 
                                           LocalDate expiryDate, LocalDate workAuthExpiry) {
        UserProfile profile = getProfileByUserId(userId);
        
        VisaStatus oldStatus = profile.getVisaStatus();
        
        profile.setVisaStatus(visaStatus);
        profile.setVisaExpiryDate(expiryDate);
        profile.setWorkAuthorizationExpiry(workAuthExpiry);
        
        UserProfile saved = profileRepository.save(profile);
        
        auditService.logUpdate("profile", profile.getId(), "visaStatus", oldStatus, visaStatus);
        log.info("Updated visa status for user {} to {}", userId, visaStatus);
        
        return UserProfileDTO.fromEntity(saved);
    }

    /**
     * Update financial situation.
     */
    @Transactional
    @CacheEvict(value = "profiles", key = "#userId")
    public UserProfileDTO updateFinancialSituation(UUID userId, String incomeRange, 
                                                    String savingsRange, Boolean hasEmergencyFund,
                                                    Boolean hasStudentLoans, String loanAmountRange) {
        UserProfile profile = getProfileByUserId(userId);
        
        profile.setAnnualIncomeRange(incomeRange);
        profile.setSavingsAmountRange(savingsRange);
        profile.setHasEmergencyFund(hasEmergencyFund);
        profile.setHasStudentLoans(hasStudentLoans);
        profile.setStudentLoanAmountRange(loanAmountRange);
        
        UserProfile saved = profileRepository.save(profile);
        
        eventPublisher.publishProfileUpdated(saved);
        log.info("Updated financial situation for user: {}", userId);
        
        return UserProfileDTO.fromEntity(saved);
    }

    /**
     * Update investment profile.
     */
    @Transactional
    @CacheEvict(value = "profiles", key = "#userId")
    public UserProfileDTO updateInvestmentProfile(UUID userId, RiskTolerance riskTolerance,
                                                   InvestmentTimeline timeline, Integer experienceYears,
                                                   Boolean hasRetirementAccount) {
        UserProfile profile = getProfileByUserId(userId);
        
        profile.setRiskTolerance(riskTolerance);
        profile.setInvestmentTimeline(timeline);
        profile.setInvestmentExperienceYears(experienceYears);
        profile.setHasRetirementAccount(hasRetirementAccount);
        
        UserProfile saved = profileRepository.save(profile);
        
        eventPublisher.publishProfileUpdated(saved);
        log.info("Updated investment profile for user: {}", userId);
        
        return UserProfileDTO.fromEntity(saved);
    }

    /**
     * Update notification preferences.
     */
    @Transactional
    @CacheEvict(value = "profiles", key = "#userId")
    public UserProfileDTO updateNotificationPreferences(UUID userId, Boolean emailNotifications,
                                                         Boolean marketingEmails) {
        UserProfile profile = getProfileByUserId(userId);
        
        profile.setEmailNotificationsEnabled(emailNotifications);
        profile.setMarketingEmailsEnabled(marketingEmails);
        
        UserProfile saved = profileRepository.save(profile);
        
        log.info("Updated notification preferences for user: {}", userId);
        return UserProfileDTO.fromEntity(saved);
    }

    /**
     * Find profiles with expiring visas.
     */
    @Transactional(readOnly = true)
    public List<UserProfile> findProfilesWithExpiringVisas(int monthsAhead) {
        LocalDate today = LocalDate.now();
        LocalDate threshold = today.plusMonths(monthsAhead);
        return profileRepository.findProfilesWithExpiringVisas(today, threshold);
    }

    /**
     * Find profiles needing visa guidance.
     */
    @Transactional(readOnly = true)
    public List<UserProfile> findProfilesNeedingVisaGuidance() {
        return profileRepository.findProfilesNeedingVisaGuidance();
    }

    /**
     * Check if profile needs completion.
     */
    @Transactional(readOnly = true)
    public boolean isProfileIncomplete(UUID userId) {
        UserProfile profile = getProfileByUserId(userId);
        return profile.getVisaStatus() == null || 
               profile.getAnnualIncomeRange() == null ||
               profile.getRiskTolerance() == null;
    }

    // Helper methods
    
    private Map<String, Object> captureCurrentValues(UserProfile profile) {
        return Map.of(
            "firstName", profile.getFirstName() != null ? profile.getFirstName() : "",
            "lastName", profile.getLastName() != null ? profile.getLastName() : "",
            "visaStatus", profile.getVisaStatus() != null ? profile.getVisaStatus().name() : "",
            "riskTolerance", profile.getRiskTolerance() != null ? profile.getRiskTolerance().name() : ""
        );
    }

    private void applyUpdates(UserProfile profile, Map<String, Object> updates) {
        updates.forEach((key, value) -> {
            switch (key) {
                case "firstName" -> profile.setFirstName((String) value);
                case "lastName" -> profile.setLastName((String) value);
                case "displayName" -> profile.setDisplayName((String) value);
                case "countryOfOrigin" -> profile.setCountryOfOrigin((String) value);
                case "currentCountry" -> profile.setCurrentCountry((String) value);
                case "currentState" -> profile.setCurrentState((String) value);
                case "visaStatus" -> profile.setVisaStatus(VisaStatus.valueOf((String) value));
                case "visaExpiryDate" -> profile.setVisaExpiryDate(LocalDate.parse((String) value));
                case "annualIncomeRange" -> profile.setAnnualIncomeRange((String) value);
                case "savingsAmountRange" -> profile.setSavingsAmountRange((String) value);
                case "hasEmergencyFund" -> profile.setHasEmergencyFund((Boolean) value);
                case "hasStudentLoans" -> profile.setHasStudentLoans((Boolean) value);
                case "riskTolerance" -> profile.setRiskTolerance(RiskTolerance.valueOf((String) value));
                case "investmentTimeline" -> profile.setInvestmentTimeline(InvestmentTimeline.valueOf((String) value));
                case "investmentExperienceYears" -> profile.setInvestmentExperienceYears((Integer) value);
                case "preferredLanguage" -> profile.setPreferredLanguage((String) value);
                case "timezone" -> profile.setTimezone((String) value);
                case "emailNotificationsEnabled" -> profile.setEmailNotificationsEnabled((Boolean) value);
                case "marketingEmailsEnabled" -> profile.setMarketingEmailsEnabled((Boolean) value);
            }
        });
    }
}
