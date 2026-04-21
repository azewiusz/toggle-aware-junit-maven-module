package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.SuiteOrder;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.annotation.ToggleSetup;
import com.junit.toggleaware.annotation.ToggleValue;
import com.junit.toggleaware.jupiter.TestRunContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ToggleAwareTest
@SuiteOrder(30)
@FeatureToggle(name = "checkout.v2", value = ToggleValue.OFF,
    introducedDate = "2023-01-15", endOfLifeDate = "2027-12-31")
@ToggleSetup("seed-legacy")
class LegacyCheckoutIT {

    @Test
    void createsLegacyOrder() {
        assertEquals(Boolean.FALSE, TestRunContext.currentToggleState().get("checkout.v2"));
    }
}
