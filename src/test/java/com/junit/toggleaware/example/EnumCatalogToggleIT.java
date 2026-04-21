package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.SuiteOrder;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.annotation.ToggleValue;
import com.junit.toggleaware.jupiter.TestRunContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ToggleAwareTest
@SuiteOrder(12)
@FeatureToggle(catalog = ExampleFeatureToggles.class, entry = "CHECKOUT_V2", value = ToggleValue.ON)
@FeatureToggle(catalog = ExampleFeatureToggles.class, entry = "LOYALTY_POINTS", value = ToggleValue.OFF)
class EnumCatalogToggleIT {

    @Test
    void resolvesFeatureTogglesFromEnumCatalog() {
        assertTrue(TestRunContext.currentToggleState().get("checkout.v2"));
        assertEquals(Boolean.FALSE, TestRunContext.currentToggleState().get("loyalty.points"));
    }
}
