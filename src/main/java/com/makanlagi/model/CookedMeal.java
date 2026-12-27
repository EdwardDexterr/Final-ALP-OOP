package main.java.com.makanlagi.model;

import java.time.LocalDateTime;

public class CookedMeal extends FoodItem {
    private boolean keptRefrigerated;

    public CookedMeal (String itemId, String name, int portions, LocalDateTime preparedAt, boolean keptRefrigerated) {
        super(itemId, name, portions, preparedAt);
        this.keptRefrigerated = keptRefrigerated;
    }

    public CookedMeal (String itemId, String name, int portions, LocalDateTime preparedAt) {
        this(itemId, name, portions, preparedAt, false);
    }

    @Override
    public double hoursUntilUnsafe(LocalDateTime now) {
        if (keptRefrigerated) {
            return remainingHours(24.0, now);
        }
        return remainingHours(2.0, now);
    }

}