package com.junit.toggleaware.exec;

import com.junit.toggleaware.plan.PlannedBatch;
import org.junit.platform.launcher.listeners.TestExecutionSummary;

import java.util.List;
import java.util.Objects;

public record BatchExecutionResult(
    PlannedBatch batch,
    TestExecutionSummary summary,
    List<TestExecutionDetails> testExecutions
) {
    public BatchExecutionResult {
        batch = Objects.requireNonNull(batch, "batch must not be null");
        summary = Objects.requireNonNull(summary, "summary must not be null");
        testExecutions = List.copyOf(Objects.requireNonNull(testExecutions, "testExecutions must not be null"));
    }
}
