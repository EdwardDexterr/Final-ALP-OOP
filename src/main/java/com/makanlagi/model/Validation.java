package com.makanlagi.model;

final class Validation {

    private Validation() {
    }

    static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    public static <T> T requireNonNull(T value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " must not be null");
        }
        return value;
    }

    static void requireValidThreshold(double hours) {
        if (Double.isNaN(hours) || hours < 0.0) {
            throw new IllegalArgumentException("thresholdHours must be >= 0 and not NaN");
        }
    }
}
