package com.junit.toggleaware.exec;

/**
 * Supplies the environment controller used for direct IDE/JUnit execution.
 *
 * <p>Register exactly one implementation via {@code META-INF/services} when you
 * want {@code @ToggleAwareTest} to apply toggle state outside
 * {@link ToggleAwareLauncher}.
 */
public interface EnvironmentControllerProvider {

    EnvironmentController getEnvironmentController();
}
