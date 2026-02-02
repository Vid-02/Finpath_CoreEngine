package com.finpath.core.entity;

/**
 * Actions tracked in audit log.
 */
public enum AuditAction {
    CREATE("Create", "New entity created"),
    UPDATE("Update", "Entity updated"),
    DELETE("Delete", "Entity deleted"),
    VIEW("View", "Entity viewed"),
    LOGIN("Login", "User logged in"),
    LOGOUT("Logout", "User logged out"),
    EXPORT("Export", "Data exported");

    private final String displayName;
    private final String description;

    AuditAction(String displayName, String description) {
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
