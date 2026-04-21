package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.annotation.ToggleValue;
import com.junit.toggleaware.jupiter.TestRunContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

@ToggleAwareTest
class EnumCatalogDirectExecutionTest {

    @Test
    @FeatureToggle(catalog = ExampleFeatureToggles.class, entry = "FT1", value = ToggleValue.OFF)
    void directExecutionResolvesEnumCatalogMetadata() {
        assertFalse(TestRunContext.currentToggleState().get("ft1"));
    }
}
