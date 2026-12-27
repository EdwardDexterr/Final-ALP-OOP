package main.java.com.makanlagi.model;

import java.time.LocalDateTime;

public class BakeryItem extends FoodItem {
    private boolean hasCreamFilling;

    public BakeryItem (String itemId, String name, int portions, LocalDateTime preparedAt, boolean hasCreamFilling) {
        super(itemId, name, portions, preparedAt);
        this.hasCreamFilling = hasCreamFilling;
    }

    @Override
    public double hoursUntilUnsafe(LocalDateTime now) {
        if (hasCreamFilling) {
            return remainingHours(4.0, now);
        }
        return remainingHours(48.0, now);
    }

}