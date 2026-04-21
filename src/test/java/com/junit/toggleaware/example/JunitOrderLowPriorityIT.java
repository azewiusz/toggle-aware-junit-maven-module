package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.SuiteOrder;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.annotation.ToggleValue;
import org.junit.jupiter.api.Test;

@ToggleAwareTest
@SuiteOrder(50)
@FeatureToggle(name = "ordered.shared", value = ToggleValue.ON,
    introducedDate = "2025-01-01", endOfLifeDate = "2027-12-31")
class JunitOrderLowPriorityIT {

    @Test
    void orderedClassRunsAfterHigherPriorityFixtures() {
        OrderedExecutionRecorder.record("JunitOrderLowPriorityIT.orderedClassRunsAfterHigherPriorityFixtures");
    }
}
