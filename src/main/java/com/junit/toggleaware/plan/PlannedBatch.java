package com.junit.toggleaware.plan;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;

public record PlannedBatch(
    int batchOrder,
    Map<String, Boolean> toggleState,
    Set<String> setupSteps,
    List<TestRequirements> tests
) {
    public PlannedBatch {
        if (batchOrder < 1) {
            throw new IllegalArgumentException("batchOrder must be >= 1");
        }
        toggleState = Collections.unmodifiableMap(new LinkedHashMap<>(
            Objects.requireNonNull(toggleState, "toggleState must not be null")
        ));
        setupSteps = Collections.unmodifiableSet(new LinkedHashSet<>(
            Objects.requireNonNull(setupSteps, "setupSteps must not be null")
        ));
        tests = Collections.unmodifiableList(new ArrayList<>(
            Objects.requireNonNull(tests, "tests must not be null")
        ));
    }
}
