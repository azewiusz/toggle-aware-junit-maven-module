package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.annotation.ToggleValue;
import com.junit.toggleaware.jupiter.TestRunContext;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.MethodOrderer;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ToggleAwareTest
@TestMethodOrder(MethodOrderer.MethodName.class)
@FeatureToggle(name = "checkout.v2", value = ToggleValue.ON,
    introducedDate = "2023-01-15", endOfLifeDate = "2027-12-31")
class IdeCompatibleDirectExecutionTest {

    private static Map<String, Boolean> beforeAllState;

    @BeforeAll
    static void captureClassLevelState() {
        beforeAllState = TestRunContext.currentToggleState();
        assertTrue(TestRunContext.hasCurrentToggleState());
        assertEquals(Map.of("checkout.v2", true), beforeAllState);
    }

    @BeforeEach
    void fallbackContextIsAvailableInLifecycleMethods() {
        assertTrue(TestRunContext.hasCurrentToggleState());
        assertTrue(TestRunContext.currentToggleState().get("checkout.v2"));
    }

    @Test
    void classLevelToggleIsAvailableDuringDirectExecution() {
        assertEquals(Map.of("checkout.v2", true), beforeAllState);
        assertEquals(Map.of("checkout.v2", true), TestRunContext.currentToggleState());
    }

    @Test
    @FeatureToggle(name = "loyalty.points", value = ToggleValue.OFF,
        introducedDate = "2025-09-01", endOfLifeDate = "2026-03-01")
    void methodLevelToggleIsMergedDuringDirectExecution() {
        assertEquals(Boolean.TRUE, TestRunContext.currentToggleState().get("checkout.v2"));
        assertEquals(Boolean.FALSE, TestRunContext.currentToggleState().get("loyalty.points"));
    }

    @Test
    void methodLevelFallbackIsClearedBetweenTests() {
        assertFalse(TestRunContext.currentToggleState().containsKey("loyalty.points"));
    }
}
