package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.annotation.ToggleSetup;
import com.junit.toggleaware.annotation.ToggleValue;
import com.junit.toggleaware.exec.DirectExecutionEnvironment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ToggleAwareTest
@TestMethodOrder(MethodOrderer.MethodName.class)
@FeatureToggle(name = "checkout.v2", value = ToggleValue.ON,
    introducedDate = "2023-01-15", endOfLifeDate = "2027-12-31")
@ToggleSetup("seed-users")
class IdeDirectExecutionEnvironmentTest {

    static {
        DirectExecutionEnvironmentController.INSTANCE.reset();
        DirectExecutionEnvironment.set(DirectExecutionEnvironmentController.INSTANCE);
    }

    @BeforeEach
    void environmentMatchesMethodLevelState() {
        assertEquals(
            Map.of("checkout.v2", true, "loyalty.points", false),
            DirectExecutionEnvironmentController.INSTANCE.currentState()
        );
    }

    @Test
    @FeatureToggle(name = "loyalty.points", value = ToggleValue.OFF,
        introducedDate = "2025-09-01", endOfLifeDate = "2026-03-01")
    @ToggleSetup("seed-loyalty")
    void methodLevelStateTriggersDirectEnvironmentUpdate() {
        assertEquals(
            1,
            DirectExecutionEnvironmentController.INSTANCE.appliedToggleStates().size()
        );
        assertEquals(
            Set.of("seed-users", "seed-loyalty"),
            DirectExecutionEnvironmentController.INSTANCE.setupSteps().get(0)
        );
    }
}
