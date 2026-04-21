package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.SuiteOrder;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.jupiter.TestRunContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ToggleAwareTest
@SuiteOrder(11)
@CheckoutV2On
@LoyaltyPointsOff
class MetaAnnotationToggleIT {

    @Test
    void resolvesFeatureTogglesFromMetaAnnotations() {
        assertTrue(TestRunContext.currentToggleState().get("checkout.v2"));
        assertEquals(Boolean.FALSE, TestRunContext.currentToggleState().get("loyalty.points"));
    }
}
