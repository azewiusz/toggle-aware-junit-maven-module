package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.SuiteOrder;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.annotation.ToggleValue;
import com.junit.toggleaware.jupiter.TestRunContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ToggleAwareTest
@SuiteOrder(20)
@FeatureToggle(name = "feature.0", value = ToggleValue.ON,
    introducedDate = "2026-02-15", endOfLifeDate = "2026-12-31")
@FeatureToggle(name = "feature.1", value = ToggleValue.OFF,
    introducedDate = "2026-01-01", endOfLifeDate = "2026-11-30")
@FeatureToggle(name = "feature.2", value = ToggleValue.ON,
    introducedDate = "2025-09-15", endOfLifeDate = "2027-01-31")
@FeatureToggle(name = "feature.3", value = ToggleValue.OFF,
    introducedDate = "2025-03-01", endOfLifeDate = "2026-02-15")
@FeatureToggle(name = "feature.4", value = ToggleValue.ON,
    introducedDate = "2024-02-01", endOfLifeDate = "2028-01-01")
class FiveToggleMixedIT {

    @Test
    void runsWithFiveConfiguredToggles() {
        assertEquals(Boolean.TRUE, TestRunContext.currentToggleState().get("feature.0"));
        assertEquals(Boolean.FALSE, TestRunContext.currentToggleState().get("feature.1"));
        assertEquals(Boolean.TRUE, TestRunContext.currentToggleState().get("feature.2"));
        assertEquals(Boolean.FALSE, TestRunContext.currentToggleState().get("feature.3"));
        assertEquals(Boolean.TRUE, TestRunContext.currentToggleState().get("feature.4"));
    }
}
