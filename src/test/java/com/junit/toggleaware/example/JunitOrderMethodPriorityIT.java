package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.SuiteOrder;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.annotation.ToggleValue;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

@ToggleAwareTest
@SuiteOrder(10)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@FeatureToggle(name = "ordered.shared", value = ToggleValue.ON,
    introducedDate = "2025-01-01", endOfLifeDate = "2027-12-31")
class JunitOrderMethodPriorityIT {

    @Test
    @Order(1)
    void firstOrderedMethodRunsFirst() {
        OrderedExecutionRecorder.record("JunitOrderMethodPriorityIT.firstOrderedMethodRunsFirst");
    }

    @Test
    @Order(2)
    void secondOrderedMethodRunsSecond() {
        OrderedExecutionRecorder.record("JunitOrderMethodPriorityIT.secondOrderedMethodRunsSecond");
    }
}
