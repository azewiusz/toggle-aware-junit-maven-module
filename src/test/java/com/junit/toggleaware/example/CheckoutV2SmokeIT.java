package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.SuiteOrder;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.annotation.ToggleSetup;
import com.junit.toggleaware.annotation.ToggleValue;
import com.junit.toggleaware.jupiter.TestRunContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ToggleAwareTest
@SuiteOrder(10)
@FeatureToggle(name = "checkout.v2", value = ToggleValue.ON,
    introducedDate = "2023-01-15", endOfLifeDate = "2027-12-31")
@FeatureToggle(name = "loyalty.points", value = ToggleValue.OFF,
    introducedDate = "2025-09-01", endOfLifeDate = "2026-03-01")
@ToggleSetup({"seed-users", "seed-catalog"})
class CheckoutV2SmokeIT {

    @Test
    void createsOrder() {
        assertTrue(TestRunContext.currentToggleState().get("checkout.v2"));
        assertEquals(Boolean.FALSE, TestRunContext.currentToggleState().get("loyalty.points"));
    }

    @Test
    void appliesDiscount() {
        assertTrue(TestRunContext.currentToggleState().get("checkout.v2"));
    }
}
