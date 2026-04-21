package com.junit.toggleaware.annotation;

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class FeatureToggleIntrospector {

    private FeatureToggleIntrospector() {
    }

    public static List<FeatureToggle> findFeatureToggles(AnnotatedElement element) {
        Objects.requireNonNull(element, "element must not be null");
        List<FeatureToggle> toggles = new ArrayList<>();
        collect(element, toggles, new LinkedHashSet<>());
        return List.copyOf(toggles);
    }

    private static void collect(AnnotatedElement element, List<FeatureToggle> toggles, Set<Class<?>> visited) {
        for (FeatureToggle featureToggle : element.getAnnotationsByType(FeatureToggle.class)) {
            toggles.add(featureToggle);
        }
        for (Annotation annotation : element.getAnnotations()) {
            Class<? extends Annotation> annotationType = annotation.annotationType();
            if (!visited.add(annotationType)) {
                continue;
            }
            if (annotationType == FeatureToggle.class || annotationType == FeatureToggles.class) {
                continue;
            }
            collect(annotationType, toggles, visited);
        }
    }
}
