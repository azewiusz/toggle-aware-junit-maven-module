package com.junit.toggleaware.exec;

import java.util.Objects;
import java.util.Optional;

/**
 * Optional direct-execution hook for IDE/JUnit runs that are not launched via
 * {@link ToggleAwareLauncher}.
 */
public final class DirectExecutionEnvironment {

    private static volatile EnvironmentController environmentController;

    private DirectExecutionEnvironment() {
    }

    public static void set(EnvironmentController controller) {
        environmentController = Objects.requireNonNull(controller, "controller must not be null");
    }

    public static void clear() {
        environmentController = null;
    }

    public static Optional<EnvironmentController> get() {
        return Optional.ofNullable(environmentController);
    }
}
