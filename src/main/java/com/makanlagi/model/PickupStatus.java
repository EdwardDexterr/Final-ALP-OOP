package com.makanlagi.model;

public enum PickupStatus {
    PENDING("Pending"),
    ASSIGNED("Assigned"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String label;

    PickupStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
