package com.junit.toggleaware.exec;

import java.util.Map;
import java.util.Set;

public interface EnvironmentController {

    void applyToggleState(Map<String, Boolean> toggles);

    default void verifyToggleState(Map<String, Boolean> expected) {
        // optional override
    }

    default void runSetupSteps(Set<String> setupSteps) {
        // optional override
    }

    default void resetTransientStateIfNeeded() {
        // optional override
    }
}
