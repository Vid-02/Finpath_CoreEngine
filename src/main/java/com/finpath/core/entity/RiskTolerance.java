package com.finpath.core.entity;

/**
 * Risk tolerance levels for investment recommendations.
 */
public enum RiskTolerance {
    CONSERVATIVE("Conservative", "Prefer stability over growth, lower risk investments", 0.3),
    MODERATE("Moderate", "Balance between growth and stability", 0.6),
    AGGRESSIVE("Aggressive", "Prioritize growth, comfortable with volatility", 0.9);

    private final String displayName;
    private final String description;
    private final double stockAllocationSuggestion;

    RiskTolerance(String displayName, String description, double stockAllocationSuggestion) {
        this.displayName = displayName;
        this.description = description;
        this.stockAllocationSuggestion = stockAllocationSuggestion;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public double getStockAllocationSuggestion() {
        return stockAllocationSuggestion;
    }
}
