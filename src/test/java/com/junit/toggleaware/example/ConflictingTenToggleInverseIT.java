package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.SuiteOrder;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.annotation.ToggleValue;
import com.junit.toggleaware.jupiter.TestRunContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ToggleAwareTest
@SuiteOrder(50)
@FeatureToggle(name = "feature.0", value = ToggleValue.OFF,
    introducedDate = "2026-02-15", endOfLifeDate = "2026-12-31")
@FeatureToggle(name = "feature.1", value = ToggleValue.ON,
    introducedDate = "2026-01-01", endOfLifeDate = "2026-11-30")
@FeatureToggle(name = "feature.2", value = ToggleValue.OFF,
    introducedDate = "2025-09-15", endOfLifeDate = "2027-01-31")
@FeatureToggle(name = "feature.3", value = ToggleValue.ON,
    introducedDate = "2025-03-01", endOfLifeDate = "2026-02-15")
@FeatureToggle(name = "feature.4", value = ToggleValue.OFF,
    introducedDate = "2024-02-01", endOfLifeDate = "2028-01-01")
@FeatureToggle(name = "feature.5", value = ToggleValue.ON,
    introducedDate = "2023-03-01", endOfLifeDate = "2025-12-31")
@FeatureToggle(name = "feature.6", value = ToggleValue.OFF,
    introducedDate = "2026-03-20", endOfLifeDate = "2026-10-01")
@FeatureToggle(name = "feature.7", value = ToggleValue.ON,
    introducedDate = "2025-12-01", endOfLifeDate = "2027-05-01")
@FeatureToggle(name = "feature.8", value = ToggleValue.OFF,
    introducedDate = "2024-10-01", endOfLifeDate = "2026-08-01")
@FeatureToggle(name = "feature.9", value = ToggleValue.ON,
    introducedDate = "2022-12-31", endOfLifeDate = "2026-04-01")
class ConflictingTenToggleInverseIT {

    @Test
    void runsWithInverseTenToggleState() {
        assertEquals(Boolean.FALSE, TestRunContext.currentToggleState().get("feature.0"));
        assertEquals(Boolean.TRUE, TestRunContext.currentToggleState().get("feature.1"));
        assertEquals(Boolean.FALSE, TestRunContext.currentToggleState().get("feature.8"));
        assertEquals(Boolean.TRUE, TestRunContext.currentToggleState().get("feature.9"));
    }
}
