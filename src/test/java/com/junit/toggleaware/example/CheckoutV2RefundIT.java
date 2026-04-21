package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.SuiteOrder;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.annotation.ToggleValue;
import com.junit.toggleaware.jupiter.TestRunContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

@ToggleAwareTest
@SuiteOrder(20)
@FeatureToggle(name = "checkout.v2", value = ToggleValue.ON,
    introducedDate = "2023-01-15", endOfLifeDate = "2027-12-31")
@FeatureToggle(name = "loyalty.points", value = ToggleValue.OFF,
    introducedDate = "2025-09-01", endOfLifeDate = "2026-03-01")
class CheckoutV2RefundIT {

    @Test
    void refundsOrder() {
        assertTrue(TestRunContext.currentToggleState().get("checkout.v2"));
    }
}
