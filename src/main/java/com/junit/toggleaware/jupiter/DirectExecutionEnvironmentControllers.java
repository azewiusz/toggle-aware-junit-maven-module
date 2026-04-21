package com.junit.toggleaware.jupiter;

import com.junit.toggleaware.exec.DirectExecutionEnvironment;
import com.junit.toggleaware.exec.EnvironmentController;
import com.junit.toggleaware.exec.EnvironmentControllerProvider;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ServiceLoader;

final class DirectExecutionEnvironmentControllers {

    private DirectExecutionEnvironmentControllers() {
    }

    static Optional<EnvironmentController> find(ExtensionContext context) {
        Optional<EnvironmentController> registeredController = DirectExecutionEnvironment.get();
        if (registeredController.isPresent()) {
            return registeredController;
        }

        List<EnvironmentControllerProvider> providers = new ArrayList<>();
        ClassLoader testClassLoader = context.getRequiredTestClass().getClassLoader();
        ServiceLoader.load(EnvironmentControllerProvider.class, testClassLoader).forEach(providers::add);

        if (providers.isEmpty()) {
            ClassLoader contextClassLoader = Thread.currentThread().getContextClassLoader();
            if (contextClassLoader != testClassLoader) {
                ServiceLoader.load(EnvironmentControllerProvider.class, contextClassLoader).forEach(providers::add);
            }
        }

        if (providers.isEmpty()) {
            return Optional.empty();
        }
        if (providers.size() > 1) {
            throw new ExtensionConfigurationException(
                "Expected exactly one EnvironmentControllerProvider but found " + providers.size()
            );
        }

        return Optional.of(providers.get(0).getEnvironmentController());
    }
}
