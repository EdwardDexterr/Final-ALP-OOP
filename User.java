package com.makanlagi.model;

public abstract class User {
    private final String userId;
    private final String name;
    private final String contact;

    public User(String userId, String name, String contact) {
        this.userId = Validation.requireNonBlank(userId, "User ID");
        this.name = Validation.requireNonBlank(name, "Name");
        this.contact = Validation.requireNonBlank(contact, "Contact");
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getContact() {
        return contact;
    }

    public abstract String getRoleLabel();

    @Override
    public String toString() {
        return "[" + userId + "] " + name + " (" + getRoleLabel() + ")";
    }
}
