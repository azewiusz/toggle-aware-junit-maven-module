package com.junit.toggleaware.plan;

import java.util.List;

public interface BatchPlanner {
    List<PlannedBatch> plan(List<TestRequirements> tests);
}
