package com.finpath.core.entity;

/**
 * Investment timeline for goal-based recommendations.
 */
public enum InvestmentTimeline {
    SHORT_TERM("Short Term", "Less than 1 year", 1, "Focus on savings accounts, CDs, money market funds"),
    MEDIUM_TERM("Medium Term", "1-5 years", 5, "Consider bonds, balanced funds, some stock exposure"),
    LONG_TERM("Long Term", "More than 5 years", 10, "Can take more risk with stocks, index funds, growth investments");

    private final String displayName;
    private final String description;
    private final int maxYears;
    private final String recommendationHint;

    InvestmentTimeline(String displayName, String description, int maxYears, String recommendationHint) {
        this.displayName = displayName;
        this.description = description;
        this.maxYears = maxYears;
        this.recommendationHint = recommendationHint;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public int getMaxYears() {
        return maxYears;
    }

    public String getRecommendationHint() {
        return recommendationHint;
    }
}
