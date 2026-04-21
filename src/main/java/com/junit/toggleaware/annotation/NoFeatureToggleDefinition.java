package com.junit.toggleaware.annotation;

enum NoFeatureToggleDefinition implements FeatureToggleDefinition {
    NONE;

    @Override
    public String toggleName() {
        return "";
    }
}
