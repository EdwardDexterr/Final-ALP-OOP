package com.makanlagi.model;

public class FoodProvider extends User {
    private final String businessType;
    private final String address;
    private int donationsPosted;

    public FoodProvider(String userId, String name, String contact, String businessType, String address) {
        super(userId, name, contact);
        this.businessType = Validation.requireNonBlank(businessType, "Business type");
        this.address = Validation.requireNonBlank(address, "Address");
        this.donationsPosted = 0;
    }

    public FoodProvider(String userId, String name, String contact, String address) {
        this(userId, name, contact, "General", address);
    }

    public String getBusinessType() {
        return businessType;
    }

    public String getAddress() {
        return address;
    }

    public int getDonationsPosted() {
        return donationsPosted;
    }

    void recordPosted() {
        this.donationsPosted++;
    }

    @Override
    public String getRoleLabel() {
        return "Provider (" + businessType + ")";
    }
