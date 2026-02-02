package com.finpath.core.dto;

import com.finpath.core.entity.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * DTO for UserProfile responses.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileDTO {
    private UUID id;
    private UUID userId;
    
    // Basic Info
    private String firstName;
    private String lastName;
    private String displayName;
    private String fullName;
    
    // Location
    private String countryOfOrigin;
    private String currentCountry;
    private String currentState;
    
    // Visa Information
    private VisaStatus visaStatus;
    private String visaStatusDisplayName;
    private LocalDate visaExpiryDate;
    private LocalDate workAuthorizationExpiry;
    private Boolean canInvestLegally;
    private String investmentNote;
    private Boolean isVisaExpiringSoon;
    private Boolean needsVisaGuidance;
    
    // Financial Situation
    private String annualIncomeRange;
    private String savingsAmountRange;
    private Boolean hasEmergencyFund;
    private Boolean hasStudentLoans;
    private String studentLoanAmountRange;
    
    // Investment Profile
    private RiskTolerance riskTolerance;
    private InvestmentTimeline investmentTimeline;
    private Integer investmentExperienceYears;
    private Boolean hasRetirementAccount;
    
    // Preferences
    private String preferredLanguage;
    private String timezone;
    private Boolean emailNotificationsEnabled;
    private Boolean marketingEmailsEnabled;
    
    // Timestamps
    private Instant createdAt;
    private Instant updatedAt;

    public static UserProfileDTO fromEntity(UserProfile profile) {
        if (profile == null) return null;
        
        return UserProfileDTO.builder()
                .id(profile.getId())
                .userId(profile.getUser() != null ? profile.getUser().getId() : null)
                .firstName(profile.getFirstName())
                .lastName(profile.getLastName())
                .displayName(profile.getDisplayName())
                .fullName(profile.getFullName())
                .countryOfOrigin(profile.getCountryOfOrigin())
                .currentCountry(profile.getCurrentCountry())
                .currentState(profile.getCurrentState())
                .visaStatus(profile.getVisaStatus())
                .visaStatusDisplayName(profile.getVisaStatus() != null ? profile.getVisaStatus().getDisplayName() : null)
                .visaExpiryDate(profile.getVisaExpiryDate())
                .workAuthorizationExpiry(profile.getWorkAuthorizationExpiry())
                .canInvestLegally(profile.getCanInvestLegally())
                .investmentNote(profile.getVisaStatus() != null ? profile.getVisaStatus().getInvestmentNote() : null)
                .isVisaExpiringSoon(profile.isVisaExpiringSoon())
                .needsVisaGuidance(profile.needsVisaGuidance())
                .annualIncomeRange(profile.getAnnualIncomeRange())
                .savingsAmountRange(profile.getSavingsAmountRange())
                .hasEmergencyFund(profile.getHasEmergencyFund())
                .hasStudentLoans(profile.getHasStudentLoans())
                .studentLoanAmountRange(profile.getStudentLoanAmountRange())
                .riskTolerance(profile.getRiskTolerance())
                .investmentTimeline(profile.getInvestmentTimeline())
                .investmentExperienceYears(profile.getInvestmentExperienceYears())
                .hasRetirementAccount(profile.getHasRetirementAccount())
                .preferredLanguage(profile.getPreferredLanguage())
                .timezone(profile.getTimezone())
                .emailNotificationsEnabled(profile.getEmailNotificationsEnabled())
                .marketingEmailsEnabled(profile.getMarketingEmailsEnabled())
                .createdAt(profile.getCreatedAt())
                .updatedAt(profile.getUpdatedAt())
                .build();
    }
}

/**
 * Request DTO for creating/updating user profile.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class CreateProfileRequest {
    @Size(max = 100, message = "First name must be less than 100 characters")
    private String firstName;

    @Size(max = 100, message = "Last name must be less than 100 characters")
    private String lastName;

    @Size(max = 100, message = "Display name must be less than 100 characters")
    private String displayName;

    @Size(max = 100)
    private String countryOfOrigin;

    @Size(max = 100)
    private String currentCountry;

    @Size(max = 100)
    private String currentState;

    private VisaStatus visaStatus;
    private LocalDate visaExpiryDate;
    private LocalDate workAuthorizationExpiry;

    private String annualIncomeRange;
    private String savingsAmountRange;
    private Boolean hasEmergencyFund;
    private Boolean hasStudentLoans;
    private String studentLoanAmountRange;

    private RiskTolerance riskTolerance;
    private InvestmentTimeline investmentTimeline;
    
    @Min(value = 0, message = "Investment experience years must be non-negative")
    @Max(value = 100, message = "Investment experience years must be reasonable")
    private Integer investmentExperienceYears;
    
    private Boolean hasRetirementAccount;

    @Size(max = 10)
    private String preferredLanguage;
    
    @Size(max = 50)
    private String timezone;
    
    private Boolean emailNotificationsEnabled;
    private Boolean marketingEmailsEnabled;
}

/**
 * Request DTO for updating profile partially.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class UpdateProfileRequest {
    private String firstName;
    private String lastName;
    private String displayName;
    private String countryOfOrigin;
    private String currentCountry;
    private String currentState;
    private VisaStatus visaStatus;
    private LocalDate visaExpiryDate;
    private LocalDate workAuthorizationExpiry;
    private String annualIncomeRange;
    private String savingsAmountRange;
    private Boolean hasEmergencyFund;
    private Boolean hasStudentLoans;
    private String studentLoanAmountRange;
    private RiskTolerance riskTolerance;
    private InvestmentTimeline investmentTimeline;
    private Integer investmentExperienceYears;
    private Boolean hasRetirementAccount;
    private String preferredLanguage;
    private String timezone;
    private Boolean emailNotificationsEnabled;
    private Boolean marketingEmailsEnabled;
}
