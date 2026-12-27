package makanlagi.model;

import java.time.LocalDateTime;

public interface Perishable {
    double hoursUntilUnsafe(LocalDateTime now);

    default double hoursUntilUnsafe() {
        return hoursUntilUnsafe(LocalDateTime.now());
    }

    default boolean isNearUnsafe(double thresholdHours, LocalDateTime now) {
        Validation.requireValidThreshold(thresholdHours);
        return hoursUntilUnsafe(now) <= thresholdHours;
    }

    default boolean isNearUnsafe(double thresholdHours) {
        return isNearUnsafe(thresholdHours, LocalDateTime.now());
    }
}