package com.junit.toggleaware.example;

import com.junit.toggleaware.exec.EnvironmentController;
import com.junit.toggleaware.jupiter.TestRunContext;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static java.lang.String.format;

final class RecordingEnvironmentController implements EnvironmentController {

    private final List<Map<String, Boolean>> appliedToggleStates = new ArrayList<>();
    private final List<Set<String>> setupSteps = new ArrayList<>();
    private Map<String, Boolean> currentState = Map.of();

    @Override
    public void applyToggleState(Map<String, Boolean> toggles) {
        currentState = Map.copyOf(toggles);
        appliedToggleStates.add(new LinkedHashMap<>(toggles));

    }

    @Override
    public void verifyToggleState(Map<String, Boolean> expected) {
        if (!currentState.equals(expected)) {
            throw new IllegalStateException("Environment verification failed");
        }
    }

    @Override
    public void runSetupSteps(Set<String> steps) {
        setupSteps.add(new LinkedHashSet<>(steps));
    }

    List<Map<String, Boolean>> appliedToggleStates() {
        return appliedToggleStates;
    }

    List<Set<String>> setupSteps() {
        return setupSteps;
    }
}
