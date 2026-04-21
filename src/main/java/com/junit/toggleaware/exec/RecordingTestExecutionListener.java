package com.junit.toggleaware.exec;

import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class RecordingTestExecutionListener implements TestExecutionListener {

    private final Map<String, Long> startedAt = new LinkedHashMap<>();
    private final Map<String, TestExecutionDetails> completed = new LinkedHashMap<>();

    @Override
    public void executionStarted(TestIdentifier testIdentifier) {
        if (testIdentifier.isTest()) {
            startedAt.put(testIdentifier.getUniqueId(), System.nanoTime());
        }
    }

    @Override
    public void executionSkipped(TestIdentifier testIdentifier, String reason) {
        if (!testIdentifier.isTest()) {
            return;
        }
        completed.put(testIdentifier.getUniqueId(), new TestExecutionDetails(
            testIdentifier.getUniqueId(),
            testIdentifier.getDisplayName(),
            TestExecutionStatus.SKIPPED,
            0L,
            reason
        ));
    }

    @Override
    public void executionFinished(TestIdentifier testIdentifier, TestExecutionResult testExecutionResult) {
        if (!testIdentifier.isTest()) {
            return;
        }

        long endedAt = System.nanoTime();
        long durationMillis = 0L;
        Long started = startedAt.remove(testIdentifier.getUniqueId());
        if (started != null) {
            durationMillis = Math.max(0L, (endedAt - started) / 1_000_000L);
        }

        completed.put(testIdentifier.getUniqueId(), new TestExecutionDetails(
            testIdentifier.getUniqueId(),
            testIdentifier.getDisplayName(),
            toStatus(testExecutionResult.getStatus()),
            durationMillis,
            testExecutionResult.getThrowable().map(Throwable::getMessage).orElse(null)
        ));
    }

    List<TestExecutionDetails> executionDetails() {
        List<TestExecutionDetails> details = new ArrayList<>(completed.values());
        details.sort(Comparator.comparing(TestExecutionDetails::displayName));
        return details;
    }

    private TestExecutionStatus toStatus(TestExecutionResult.Status status) {
        return switch (status) {
            case SUCCESSFUL -> TestExecutionStatus.SUCCESSFUL;
            case FAILED -> TestExecutionStatus.FAILED;
            case ABORTED -> TestExecutionStatus.ABORTED;
        };
    }
}
