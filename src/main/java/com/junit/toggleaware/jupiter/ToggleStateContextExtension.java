package com.junit.toggleaware.jupiter;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.FeatureToggleIntrospector;
import com.junit.toggleaware.annotation.FeatureToggleResolver;
import com.junit.toggleaware.annotation.ResolvedFeatureToggle;
import com.junit.toggleaware.annotation.ToggleSetup;
import com.junit.toggleaware.plan.FeatureToggleMetadata;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.BeforeEachCallback;

import java.lang.reflect.AnnotatedElement;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class ToggleStateContextExtension
    implements BeforeAllCallback, AfterAllCallback, BeforeEachCallback, AfterEachCallback {

    private static final ExtensionContext.Namespace NAMESPACE =
        ExtensionContext.Namespace.create(ToggleStateContextExtension.class);
    private static final String FALLBACK_CLASS_CONTEXT_INSTALLED = "fallback-class-context-installed";
    private static final String FALLBACK_METHOD_CONTEXT_INSTALLED = "fallback-method-context-installed";
    private static final String PREVIOUS_CONTEXT = "previous-context";

    @Override
    public void beforeAll(ExtensionContext context) {
        if (TestRunContext.hasCurrentToggleState()) {
            return;
        }

        Map<String, Boolean> classLevel = resolveRequiredToggles(context.getRequiredTestClass());
        Set<String> classSetupSteps = resolveSetupSteps(context.getRequiredTestClass());
        if (classLevel.isEmpty() && classSetupSteps.isEmpty()) {
            return;
        }

        applyDirectExecutionEnvironment(context, classLevel, classSetupSteps);
        TestRunContext.setCurrentToggleState(classLevel);
        context.getStore(NAMESPACE).put(FALLBACK_CLASS_CONTEXT_INSTALLED, Boolean.TRUE);
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        boolean fallbackClassContextInstalled = Boolean.TRUE.equals(
            context.getStore(NAMESPACE).get(FALLBACK_CLASS_CONTEXT_INSTALLED, Boolean.class)
        );
        if (TestRunContext.hasCurrentToggleState() && !fallbackClassContextInstalled) {
            return;
        }

        Map<String, Boolean> required = resolveRequiredToggles(context);
        Set<String> mergedSetupSteps = resolveSetupSteps(context);
        Set<String> methodSetupSteps = context.getTestMethod()
            .map(ToggleStateContextExtension::resolveSetupSteps)
            .orElseGet(Set::of);
        if (required.isEmpty() && mergedSetupSteps.isEmpty()) {
            return;
        }

        Map<String, Boolean> currentState = TestRunContext.currentToggleState();
        boolean stateChanged = !currentState.equals(required);
        if (!stateChanged && methodSetupSteps.isEmpty()) {
            return;
        }

        context.getStore(NAMESPACE).put(
            PREVIOUS_CONTEXT,
            new PreviousContext(TestRunContext.hasCurrentToggleState(), TestRunContext.currentToggleState())
        );

        applyDirectExecutionEnvironment(context, required, stateChanged ? mergedSetupSteps : methodSetupSteps);
        TestRunContext.setCurrentToggleState(required);
        context.getStore(NAMESPACE).put(FALLBACK_METHOD_CONTEXT_INSTALLED, Boolean.TRUE);
    }

    @Override
    public void afterEach(ExtensionContext context) {
        Boolean installed = context.getStore(NAMESPACE).remove(FALLBACK_METHOD_CONTEXT_INSTALLED, Boolean.class);
        if (!Boolean.TRUE.equals(installed)) {
            return;
        }

        PreviousContext previousContext = context.getStore(NAMESPACE).remove(PREVIOUS_CONTEXT, PreviousContext.class);

        if (previousContext != null && previousContext.present()) {
            TestRunContext.setCurrentToggleState(previousContext.state());
        } else {
            TestRunContext.clear();
        }
        DirectExecutionEnvironmentControllers.find(context)
            .ifPresent(environment -> environment.resetTransientStateIfNeeded());
    }

    @Override
    public void afterAll(ExtensionContext context) {
        Boolean installed = context.getStore(NAMESPACE).remove(FALLBACK_CLASS_CONTEXT_INSTALLED, Boolean.class);
        if (Boolean.TRUE.equals(installed)) {
            TestRunContext.clear();
            DirectExecutionEnvironmentControllers.find(context)
                .ifPresent(environment -> environment.resetTransientStateIfNeeded());
        }
    }

    static Map<String, Boolean> resolveRequiredToggles(ExtensionContext context) {
        Map<String, Boolean> required = new LinkedHashMap<>();
        context.getTestClass().ifPresent(clazz -> merge(clazz, required));
        context.getTestMethod().ifPresent(method -> merge(method, required));
        return required;
    }

    static Set<String> resolveSetupSteps(ExtensionContext context) {
        Set<String> setupSteps = new LinkedHashSet<>();
        context.getTestClass().ifPresent(clazz -> collectSetupSteps(clazz, setupSteps));
        context.getTestMethod().ifPresent(method -> collectSetupSteps(method, setupSteps));
        return setupSteps;
    }

    static Map<String, FeatureToggleMetadata> resolveToggleMetadata(ExtensionContext context) {
        Map<String, FeatureToggleMetadata> metadata = new LinkedHashMap<>();
        context.getTestClass().ifPresent(clazz -> collectToggleMetadata(clazz, metadata));
        context.getTestMethod().ifPresent(method -> collectToggleMetadata(method, metadata));
        return metadata;
    }

    static Map<String, Boolean> resolveRequiredToggles(AnnotatedElement element) {
        Map<String, Boolean> required = new LinkedHashMap<>();
        merge(element, required);
        return required;
    }

    static Set<String> resolveSetupSteps(AnnotatedElement element) {
        Set<String> setupSteps = new LinkedHashSet<>();
        collectSetupSteps(element, setupSteps);
        return setupSteps;
    }

    static Map<String, FeatureToggleMetadata> resolveToggleMetadata(AnnotatedElement element) {
        Map<String, FeatureToggleMetadata> metadata = new LinkedHashMap<>();
        collectToggleMetadata(element, metadata);
        return metadata;
    }

    private static void merge(AnnotatedElement element, Map<String, Boolean> into) {
        for (FeatureToggle featureToggle : FeatureToggleIntrospector.findFeatureToggles(element)) {
            ResolvedFeatureToggle resolved = FeatureToggleResolver.resolve(featureToggle);
            Boolean previous = into.putIfAbsent(resolved.name(), resolved.enabled());
            if (previous != null && !previous.equals(resolved.enabled())) {
                throw new ExtensionConfigurationException(
                    "Conflicting FeatureToggle annotation for '" + resolved.name() + "' on " + element
                );
            }
        }
    }

    private static void collectSetupSteps(AnnotatedElement element, Set<String> into) {
        ToggleSetup setup = element.getAnnotation(ToggleSetup.class);
        if (setup == null) {
            return;
        }
        for (String step : setup.value()) {
            if (!step.isBlank()) {
                into.add(step);
            }
        }
    }

    private static void collectToggleMetadata(AnnotatedElement element, Map<String, FeatureToggleMetadata> into) {
        for (FeatureToggle featureToggle : FeatureToggleIntrospector.findFeatureToggles(element)) {
            ResolvedFeatureToggle resolved = FeatureToggleResolver.resolve(featureToggle);
            FeatureToggleMetadata metadata = new FeatureToggleMetadata(
                resolved.introducedDate(),
                resolved.endOfLifeDate()
            );
            into.merge(resolved.name(), metadata, FeatureToggleMetadata::merge);
        }
    }

    private static void applyDirectExecutionEnvironment(
        ExtensionContext context,
        Map<String, Boolean> toggles,
        Set<String> setupSteps
    ) {
        DirectExecutionEnvironmentControllers.find(context).ifPresent(environment -> {
            environment.applyToggleState(toggles);
            environment.verifyToggleState(toggles);
            environment.runSetupSteps(setupSteps);
        });
    }

    private record PreviousContext(boolean present, Map<String, Boolean> state) {
    }
}
