package main.java.com.makanlagi.model;

import java.time.LocalDateTime;

public class FreshProduce extends FoodItem {
    private boolean isCut;

    public FreshProduce (String itemId, String name, int portions, LocalDateTime preparedAt, boolean isCut) {
        super(itemId, name, portions, preparedAt);
        this.isCut = isCut;
    }

    @Override
    public double hoursUntilUnsafe(LocalDateTime now) {
        if (isCut) {
            return remainingHours(4.0, now);
        }
        return remainingHours(72.0,now);
    }

}