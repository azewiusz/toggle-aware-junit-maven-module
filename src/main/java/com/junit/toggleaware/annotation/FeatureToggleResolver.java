package com.junit.toggleaware.annotation;

import java.util.Objects;

public final class FeatureToggleResolver {

    private FeatureToggleResolver() {
    }

    public static ResolvedFeatureToggle resolve(FeatureToggle featureToggle) {
        Objects.requireNonNull(featureToggle, "featureToggle must not be null");

        boolean directNameSpecified = !featureToggle.name().isBlank();
        boolean catalogSpecified = featureToggle.catalog() != NoFeatureToggleDefinition.class;
        boolean catalogEntrySpecified = !featureToggle.entry().isBlank();

        if (directNameSpecified && catalogSpecified) {
            throw new IllegalStateException("FeatureToggle cannot define both name() and catalog()/entry()");
        }
        if (!directNameSpecified && !catalogSpecified) {
            throw new IllegalStateException("FeatureToggle must define either name() or catalog()/entry()");
        }
        if (catalogSpecified && !catalogEntrySpecified) {
            throw new IllegalStateException("FeatureToggle catalog() requires entry()");
        }
        if (!catalogSpecified && catalogEntrySpecified) {
            throw new IllegalStateException("FeatureToggle entry() requires catalog()");
        }

        if (directNameSpecified) {
            return new ResolvedFeatureToggle(
                featureToggle.name(),
                featureToggle.value() == ToggleValue.ON,
                featureToggle.introducedDate(),
                featureToggle.endOfLifeDate()
            );
        }

        if (!FeatureToggleDefinition.class.isAssignableFrom(featureToggle.catalog())) {
            throw new IllegalStateException(
                "FeatureToggle catalog() must implement FeatureToggleDefinition: " + featureToggle.catalog().getName()
            );
        }

        @SuppressWarnings("unchecked")
        Class<? extends Enum<?>> enumClass = featureToggle.catalog();
        Enum<?> enumConstant = Enum.valueOf((Class) enumClass, featureToggle.entry());
        FeatureToggleDefinition definition = (FeatureToggleDefinition) enumConstant;

        return new ResolvedFeatureToggle(
            definition.toggleName(),
            featureToggle.value() == ToggleValue.ON,
            featureToggle.introducedDate().isBlank() ? definition.introducedDate() : featureToggle.introducedDate(),
            featureToggle.endOfLifeDate().isBlank() ? definition.endOfLifeDate() : featureToggle.endOfLifeDate()
        );
    }
}
