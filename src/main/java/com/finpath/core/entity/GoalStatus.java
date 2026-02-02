package com.finpath.core.entity;

/**
 * Status of a financial goal.
 */
public enum GoalStatus {
    ACTIVE("Active", "Currently working towards this goal"),
    COMPLETED("Completed", "Goal has been achieved"),
    PAUSED("Paused", "Temporarily paused"),
    CANCELLED("Cancelled", "Goal has been cancelled");

    private final String displayName;
    private final String description;

    GoalStatus(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }
}
