package com.finpath.core.entity;

/**
 * Visa status enum matching database enum type.
 * Critical for determining legal investment options.
 */
public enum VisaStatus {
    F1_STUDENT("F1 Student Visa", true, "Limited investment options, no employment income restriction for capital gains"),
    H1B_WORKER("H1B Work Visa", true, "Full investment access, subject to US tax on worldwide income"),
    H4_DEPENDENT("H4 Dependent Visa", true, "Investment allowed, tax treatment depends on employment authorization"),
    L1_TRANSFER("L1 Intracompany Transfer", true, "Full investment access similar to H1B"),
    O1_EXTRAORDINARY("O1 Extraordinary Ability", true, "Full investment access"),
    GREEN_CARD("Permanent Resident", true, "Full investment access, taxed as US resident"),
    US_CITIZEN("US Citizen", true, "Full investment access"),
    OTHER_VISA("Other Visa Type", false, "Consult immigration attorney for investment eligibility"),
    NO_VISA_REQUIRED("No Visa Required", true, "Typically US citizen or permanent resident");

    private final String displayName;
    private final boolean canInvestByDefault;
    private final String investmentNote;

    VisaStatus(String displayName, boolean canInvestByDefault, String investmentNote) {
        this.displayName = displayName;
        this.canInvestByDefault = canInvestByDefault;
        this.investmentNote = investmentNote;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean canInvestByDefault() {
        return canInvestByDefault;
    }

    public String getInvestmentNote() {
        return investmentNote;
    }
}
