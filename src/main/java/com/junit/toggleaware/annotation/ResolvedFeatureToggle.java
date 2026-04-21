package com.junit.toggleaware.annotation;

public record ResolvedFeatureToggle(
    String name,
    boolean enabled,
    String introducedDate,
    String endOfLifeDate
) {
}
