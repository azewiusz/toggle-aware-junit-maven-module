package com.junit.toggleaware.plan;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

public record TestRequirements(
    String uniqueId,
    String displayName,
    String className,
    int suiteOrder,
    Map<String, Boolean> requiredToggles,
    Map<String, FeatureToggleMetadata> toggleMetadata,
    Set<String> setupSteps
) {
    public TestRequirements(
        String uniqueId,
        String displayName,
        String className,
        int suiteOrder,
        Map<String, Boolean> requiredToggles,
        Set<String> setupSteps
    ) {
        this(uniqueId, displayName, className, suiteOrder, requiredToggles, Map.of(), setupSteps);
    }

    public TestRequirements {
        Objects.requireNonNull(uniqueId, "uniqueId must not be null");
        Objects.requireNonNull(displayName, "displayName must not be null");
        Objects.requireNonNull(className, "className must not be null");
        requiredToggles = Map.copyOf(requiredToggles);
        toggleMetadata = Map.copyOf(toggleMetadata);
        setupSteps = Set.copyOf(setupSteps);
    }

    public boolean conflictsWith(TestRequirements other) {
        for (Map.Entry<String, Boolean> entry : requiredToggles.entrySet()) {
            Boolean otherValue = other.requiredToggles().get(entry.getKey());
            if (otherValue != null && !otherValue.equals(entry.getValue())) {
                return true;
            }
        }
        return false;
    }
}
