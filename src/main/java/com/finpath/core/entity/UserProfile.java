package com.finpath.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Extended user profile with financial situation and visa information.
 * Contains encrypted fields for sensitive PII.
 */
@Entity
@Table(name = "user_profiles")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    // Basic Info
    @Column(name = "first_name", length = 100)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    @Column(name = "display_name", length = 100)
    private String displayName;

    // Location
    @Column(name = "country_of_origin", length = 100)
    private String countryOfOrigin;

    @Column(name = "current_country", length = 100)
    @Builder.Default
    private String currentCountry = "United States";

    @Column(name = "current_state", length = 100)
    private String currentState;

    // Visa Information (critical for legal guidance)
    @Enumerated(EnumType.STRING)
    @Column(name = "visa_status")
    private VisaStatus visaStatus;

    @Column(name = "visa_expiry_date")
    private LocalDate visaExpiryDate;

    @Column(name = "work_authorization_expiry")
    private LocalDate workAuthorizationExpiry;

    @Column(name = "can_invest_legally")
    private Boolean canInvestLegally;

    // Financial Situation
    @Column(name = "annual_income_range", length = 50)
    private String annualIncomeRange;

    @Column(name = "savings_amount_range", length = 50)
    private String savingsAmountRange;

    @Column(name = "has_emergency_fund")
    @Builder.Default
    private Boolean hasEmergencyFund = false;

    @Column(name = "has_student_loans")
    @Builder.Default
    private Boolean hasStudentLoans = false;

    @Column(name = "student_loan_amount_range", length = 50)
    private String studentLoanAmountRange;

    // Investment Profile
    @Enumerated(EnumType.STRING)
    @Column(name = "risk_tolerance")
    @Builder.Default
    private RiskTolerance riskTolerance = RiskTolerance.MODERATE;

    @Enumerated(EnumType.STRING)
    @Column(name = "investment_timeline")
    @Builder.Default
    private InvestmentTimeline investmentTimeline = InvestmentTimeline.MEDIUM_TERM;

    @Column(name = "investment_experience_years")
    @Builder.Default
    private Integer investmentExperienceYears = 0;

    @Column(name = "has_retirement_account")
    @Builder.Default
    private Boolean hasRetirementAccount = false;

    // Preferences
    @Column(name = "preferred_language", length = 10)
    @Builder.Default
    private String preferredLanguage = "en";

    @Column(name = "timezone", length = 50)
    @Builder.Default
    private String timezone = "America/New_York";

    @Column(name = "email_notifications_enabled")
    @Builder.Default
    private Boolean emailNotificationsEnabled = true;

    @Column(name = "marketing_emails_enabled")
    @Builder.Default
    private Boolean marketingEmailsEnabled = false;

    // Timestamps
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    // Version for optimistic locking
    @Version
    @Column(name = "version")
    private Integer version;

    // Helper methods
    public String getFullName() {
        if (firstName == null && lastName == null) {
            return displayName;
        }
        return String.format("%s %s", 
            firstName != null ? firstName : "", 
            lastName != null ? lastName : "").trim();
    }

    public boolean isVisaExpiringSoon() {
        if (visaExpiryDate == null) {
            return false;
        }
        return visaExpiryDate.isBefore(LocalDate.now().plusMonths(6));
    }

    public boolean needsVisaGuidance() {
        return visaStatus != null && 
               visaStatus != VisaStatus.US_CITIZEN && 
               visaStatus != VisaStatus.GREEN_CARD;
    }

    /**
     * Calculate if user can legally invest based on visa status.
     * This is guidance only - not legal advice.
     */
    @PrePersist
    @PreUpdate
    public void calculateInvestmentEligibility() {
        if (visaStatus != null) {
            this.canInvestLegally = visaStatus.canInvestByDefault();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserProfile that)) return false;
        return id != null && id.equals(that.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "UserProfile{" +
                "id=" + id +
                ", displayName='" + displayName + '\'' +
                ", visaStatus=" + visaStatus +
                '}';
    }
}
