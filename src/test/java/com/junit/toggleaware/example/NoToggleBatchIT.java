package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.SuiteOrder;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.jupiter.TestRunContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@ToggleAwareTest
@SuiteOrder(5)
class NoToggleBatchIT {

    @Test
    void runsInsideAnyCompatibleBatchState() {
        assertNotNull(TestRunContext.currentToggleState());
    }
}
