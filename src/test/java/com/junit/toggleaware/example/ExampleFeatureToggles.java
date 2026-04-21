package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggleDefinition;

enum ExampleFeatureToggles implements FeatureToggleDefinition {
    CHECKOUT_V2("checkout.v2", "2023-01-15", "2027-12-31"),
    LOYALTY_POINTS("loyalty.points", "2025-09-01", "2026-03-01"),
    FT1("ft1", "", "2026-03-01");

    private final String toggleName;
    private final String introducedDate;
    private final String endOfLifeDate;

    ExampleFeatureToggles(String toggleName, String introducedDate, String endOfLifeDate) {
        this.toggleName = toggleName;
        this.introducedDate = introducedDate;
        this.endOfLifeDate = endOfLifeDate;
    }

    @Override
    public String toggleName() {
        return toggleName;
    }

    @Override
    public String introducedDate() {
        return introducedDate;
    }

    @Override
    public String endOfLifeDate() {
        return endOfLifeDate;
    }
}
