package com.stockwise.model;

public enum DemandStatus {
    PENDING("Pending"),
    ISSUED("Issued"),
    REJECTED("Rejected");

    private final String displayName;

    DemandStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
