package com.makanlagi.model;

import java.time.Duration;
import java.time.LocalDateTime;

public abstract class FoodItem implements Perishable {
    private String itemId, name;
    private int portions;
    private LocalDateTime preparedAt;
    private boolean attached = false;

    public FoodItem(String itemId, String name, int portions, LocalDateTime preparedAt) {
        this.itemId = Validation.requireNonBlank(itemId, "itemId");
        this.name = Validation.requireNonBlank(name, "name");

        if (portions <= 0) {
            throw new IllegalArgumentException("portions must be positive");
        }

        this.preparedAt = Validation.requireNonNull(preparedAt, "preparedAt");
        this.portions = portions;
    }

    public String getItemId() {
        return itemId;
    }

    public String getName() {
        return name;
    }

    public int getPortions() {
        return portions;
    }

    public LocalDateTime getPreparedAt() {
        return preparedAt;
    }

    boolean isAttached() {
        return attached;
    }

    void markAttached() {
        attached = true;
    }

    @Override
    public abstract double hoursUntilUnsafe(LocalDateTime now);

    protected double remainingHours(double maxSafeHours, LocalDateTime now) {
        if (now == null) {
            throw new IllegalArgumentException("now must not be null");
        }

        double elapsedHours = Math.max(0L, Duration.between(preparedAt, now).getSeconds()) / 3600.0;

        return Math.max(0.0, maxSafeHours - elapsedHours);
    }

    @Override
    public String toString() {
        return "[" + itemId + "]" + " " + name + " " + "(" + portions + " portions)";
    }
}