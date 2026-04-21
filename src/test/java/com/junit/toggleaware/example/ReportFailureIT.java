package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.SuiteOrder;
import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.annotation.ToggleValue;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.fail;

@ToggleAwareTest
@SuiteOrder(99)
@FeatureToggle(name = "report.failure", value = ToggleValue.ON,
    introducedDate = "2026-03-20", endOfLifeDate = "2026-10-01")
class ReportFailureIT {

    @Test
    void failsForReportCoverage() {
        fail("Intentional failure for HTML report coverage");
    }
}
