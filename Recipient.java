package com.makanlagi.model;

public class Recipient extends User {
    private final String organizationType;
    private final String address;
    private int pickupsReceived;

    public Recipient(String userId, String name, String contact, String organizationType, String address) {
        super(userId, name, contact);
        this.organizationType = Validation.requireNonBlank(organizationType, "Organization type");
        this.address = Validation.requireNonBlank(address, "Address");
        this.pickupsReceived = 0;
    }

    public String getOrganizationType() {
        return organizationType;
    }

    public String getAddress() {
        return address;
    }

    public int getPickupsReceived() {
        return pickupsReceived;
    }

    void recordReceived() {
        this.pickupsReceived++;
    }

    @Override
    public String getRoleLabel() {
        return "Recipient (" + organizationType + ")";
    }
}
