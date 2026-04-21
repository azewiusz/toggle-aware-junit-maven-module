package com.junit.toggleaware.example;

import com.junit.toggleaware.exec.EnvironmentController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class DirectExecutionEnvironmentController implements EnvironmentController {

    static final DirectExecutionEnvironmentController INSTANCE = new DirectExecutionEnvironmentController();

    private final List<Map<String, Boolean>> appliedToggleStates = new ArrayList<>();
    private final List<Set<String>> setupSteps = new ArrayList<>();
    private Map<String, Boolean> currentState = Map.of();
    private int transientResetCount;

    private DirectExecutionEnvironmentController() {
    }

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

    @Override
    public void resetTransientStateIfNeeded() {
        transientResetCount++;
    }

    void reset() {
        appliedToggleStates.clear();
        setupSteps.clear();
        currentState = Map.of();
        transientResetCount = 0;
    }

    List<Map<String, Boolean>> appliedToggleStates() {
        return List.copyOf(appliedToggleStates);
    }

    List<Set<String>> setupSteps() {
        return List.copyOf(setupSteps);
    }

    Map<String, Boolean> currentState() {
        return currentState;
    }

    int transientResetCount() {
        return transientResetCount;
    }
}
