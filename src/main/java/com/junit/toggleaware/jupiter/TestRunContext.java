package com.junit.toggleaware.jupiter;

import java.util.Collections;
import java.util.Map;

public final class TestRunContext {

    private static final InheritableThreadLocal<Map<String, Boolean>> CURRENT_TOGGLE_STATE =
        new InheritableThreadLocal<>();
    private static final InheritableThreadLocal<Boolean> LAUNCHER_MANAGED =
        new InheritableThreadLocal<>();

    private TestRunContext() {
    }

    public static void setCurrentToggleState(Map<String, Boolean> toggleState) {
        setToggleState(toggleState, false);
    }

    public static void setScheduledToggleState(Map<String, Boolean> toggleState) {
        setToggleState(toggleState, true);
    }

    private static void setToggleState(Map<String, Boolean> toggleState, boolean launcherManaged) {
        CURRENT_TOGGLE_STATE.set(Map.copyOf(toggleState));
        LAUNCHER_MANAGED.set(launcherManaged);
    }

    public static boolean hasCurrentToggleState() {
        return CURRENT_TOGGLE_STATE.get() != null;
    }

    public static boolean isLauncherManaged() {
        return Boolean.TRUE.equals(LAUNCHER_MANAGED.get());
    }

    public static Map<String, Boolean> currentToggleState() {
        Map<String, Boolean> state = CURRENT_TOGGLE_STATE.get();
        return state == null ? Collections.emptyMap() : state;
    }

    public static void clear() {
        CURRENT_TOGGLE_STATE.remove();
        LAUNCHER_MANAGED.remove();
    }
}
