package com.junit.toggleaware.plan;

import java.util.Objects;

public record FeatureToggleMetadata(
    String introducedDate,
    String endOfLifeDate
) {
    public FeatureToggleMetadata {
        introducedDate = normalize(introducedDate);
        endOfLifeDate = normalize(endOfLifeDate);
    }

    public static FeatureToggleMetadata empty() {
        return new FeatureToggleMetadata("", "");
    }

    public FeatureToggleMetadata merge(FeatureToggleMetadata other) {
        Objects.requireNonNull(other, "other must not be null");
        return new FeatureToggleMetadata(
            mergeField("introducedDate", introducedDate, other.introducedDate),
            mergeField("endOfLifeDate", endOfLifeDate, other.endOfLifeDate)
        );
    }

    private static String mergeField(String field, String first, String second) {
        if (first.isEmpty()) {
            return second;
        }
        if (second.isEmpty() || first.equals(second)) {
            return first;
        }
        throw new IllegalStateException("Conflicting " + field + " metadata for feature toggle");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
