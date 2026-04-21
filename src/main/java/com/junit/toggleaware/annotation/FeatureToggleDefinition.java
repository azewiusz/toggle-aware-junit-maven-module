package com.junit.toggleaware.annotation;

/**
 * Contract for centralized feature-toggle catalogs implemented as enums.
 */
public interface FeatureToggleDefinition {

    String toggleName();

    default String introducedDate() {
        return "";
    }

    default String endOfLifeDate() {
        return "";
    }
}
