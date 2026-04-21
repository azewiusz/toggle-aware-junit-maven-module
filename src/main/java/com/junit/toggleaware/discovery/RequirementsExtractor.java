package com.junit.toggleaware.discovery;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.FeatureToggleIntrospector;
import com.junit.toggleaware.annotation.FeatureToggleResolver;
import com.junit.toggleaware.annotation.ResolvedFeatureToggle;
import com.junit.toggleaware.annotation.SuiteOrder;
import com.junit.toggleaware.annotation.ToggleSetup;
import com.junit.toggleaware.plan.FeatureToggleMetadata;
import com.junit.toggleaware.plan.TestRequirements;
import org.junit.jupiter.api.Order;
import org.junit.platform.engine.TestSource;
import org.junit.platform.engine.support.descriptor.MethodSource;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class RequirementsExtractor {

    public List<TestRequirements> extract(TestPlan testPlan) {
        List<TestRequirements> out = new ArrayList<>();
        for (TestIdentifier root : testPlan.getRoots()) {
            walk(testPlan, root, out);
        }
        return out;
    }

    private void walk(TestPlan testPlan, TestIdentifier node, List<TestRequirements> out) {
        if (node.isTest()) {
            toRequirements(node).ifPresent(out::add);
        }
        for (TestIdentifier child : testPlan.getChildren(node)) {
            walk(testPlan, child, out);
        }
    }

    private Optional<TestRequirements> toRequirements(TestIdentifier id) {
        Optional<TestSource> source = id.getSource();
        if (source.isEmpty() || !(source.get() instanceof MethodSource methodSource)) {
            return Optional.empty();
        }

        Class<?> javaClass = methodSource.getJavaClass();
        Method javaMethod = methodSource.getJavaMethod();

        Map<String, Boolean> requiredToggles = new LinkedHashMap<>();
        Map<String, FeatureToggleMetadata> toggleMetadata = new LinkedHashMap<>();
        mergeToggles(javaClass, requiredToggles, toggleMetadata);
        mergeToggles(javaMethod, requiredToggles, toggleMetadata);

        Set<String> setupSteps = new LinkedHashSet<>();
        collectSetup(javaClass, setupSteps);
        collectSetup(javaMethod, setupSteps);

        int suiteOrder = readSuiteOrder(javaClass, javaMethod);

        return Optional.of(new TestRequirements(
            id.getUniqueId(),
            id.getDisplayName(),
            javaClass.getName(),
            suiteOrder,
            requiredToggles,
            toggleMetadata,
            setupSteps
        ));
    }

    private int readSuiteOrder(Class<?> javaClass, Method javaMethod) {
        int order = Integer.MAX_VALUE;
        SuiteOrder classOrder = javaClass.getAnnotation(SuiteOrder.class);
        SuiteOrder methodOrder = javaMethod.getAnnotation(SuiteOrder.class);
        Order junitMethodOrder = javaMethod.getAnnotation(Order.class);
        if (classOrder != null) {
            order = Math.min(order, classOrder.value());
        }
        if (methodOrder != null) {
            order = Math.min(order, methodOrder.value());
        }
        if (junitMethodOrder != null) {
            order = Math.min(order, junitMethodOrder.value());
        }
        return order;
    }

    private void mergeToggles(
        AnnotatedElement element,
        Map<String, Boolean> into,
        Map<String, FeatureToggleMetadata> metadataInto
    ) {
        for (FeatureToggle featureToggle : FeatureToggleIntrospector.findFeatureToggles(element)) {
            ResolvedFeatureToggle resolved = FeatureToggleResolver.resolve(featureToggle);
            Boolean previous = into.putIfAbsent(resolved.name(), resolved.enabled());
            if (previous != null && !previous.equals(resolved.enabled())) {
                throw new IllegalStateException(
                    "Conflicting toggle requirement for '" + resolved.name() + "' on " + element
                );
            }
            FeatureToggleMetadata metadata = new FeatureToggleMetadata(
                resolved.introducedDate(),
                resolved.endOfLifeDate()
            );
            metadataInto.merge(resolved.name(), metadata, FeatureToggleMetadata::merge);
        }
    }

    private void collectSetup(AnnotatedElement element, Set<String> into) {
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
}
