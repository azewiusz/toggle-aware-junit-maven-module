package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.jupiter.TestRunContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ToggleAwareTest
class ZeroToggleDirectExecutionTest {

    @Test
    void directExecutionSupportsZeroToggles() {
        assertEquals(0, TestRunContext.currentToggleState().size());
    }
}
