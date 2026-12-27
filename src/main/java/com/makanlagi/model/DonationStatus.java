package main.java.com.makanlagi.model;

public enum DonationStatus {
    AVAILABLE("Available"),
    CLAIMED("Claimed"),
    PICKED_UP("Picked Up"),
    EXPIRED("Expired");

    private final String label;

    DonationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isActive() {
        return this == AVAILABLE || this == CLAIMED;
    }
}