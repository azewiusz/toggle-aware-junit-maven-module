package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.SuiteOrder;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.annotation.ToggleValue;
import com.junit.toggleaware.jupiter.TestRunContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ToggleAwareTest
@SuiteOrder(10)
@FeatureToggle(name = "feature.0", value = ToggleValue.ON,
    introducedDate = "2026-02-15", endOfLifeDate = "2026-12-31")
class SingleToggleOnIT {

    @Test
    void runsWithOneToggleEnabled() {
        assertEquals(Boolean.TRUE, TestRunContext.currentToggleState().get("feature.0"));
    }
}
