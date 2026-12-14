package com.stockwise.model;

public enum PredictionStatus {
    SUFFICIENT("Sufficient History"),
    INSUFFICIENT_HISTORY("Insufficient History");

    private final String displayName;

    PredictionStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
