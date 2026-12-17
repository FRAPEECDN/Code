package com.fp.resilientrest.model;

public enum Scenario {
    NORMAL,
    UNAVAILABLE,
    SLOW,
    MALFORMED;

    public static Scenario from(String value) {
        try {
            return Scenario.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "scenario must be one of: normal, unavailable, slow, malformed");
        }
    }
}
