package com.finpath.core.entity;

/**
 * Status of learning module progress.
 */
public enum LearningStatus {
    NOT_STARTED("Not Started", 0),
    IN_PROGRESS("In Progress", 50),
    COMPLETED("Completed", 100);

    private final String displayName;
    private final int defaultProgress;

    LearningStatus(String displayName, int defaultProgress) {
        this.displayName = displayName;
        this.defaultProgress = defaultProgress;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getDefaultProgress() {
        return defaultProgress;
    }
}
