package com.junit.toggleaware.report;

import com.junit.toggleaware.exec.TestExecutionStatus;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public record ToggleAwareReport(ReportLayout layout, List<ReportBatch> batches) {

    public ToggleAwareReport {
        layout = Objects.requireNonNull(layout, "layout must not be null");
        batches = List.copyOf(Objects.requireNonNull(batches, "batches must not be null"));
    }

    public ToggleAwareReport(List<ReportBatch> batches) {
        this(ReportLayout.BATCHED, batches);
    }

    public int totalTests() {
        return batches.stream().mapToInt(batch -> batch.tests().size()).sum();
    }

    public long totalSucceeded() {
        return batches.stream()
            .flatMap(batch -> batch.tests().stream())
            .filter(test -> test.status() == TestExecutionStatus.SUCCESSFUL)
            .count();
    }

    public long totalFailures() {
        return batches.stream()
            .flatMap(batch -> batch.tests().stream())
            .filter(test -> test.status() == TestExecutionStatus.FAILED)
            .count();
    }

    public List<ReportedTestExecution> allTests() {
        return batches.stream()
            .flatMap(batch -> batch.tests().stream())
            .toList();
    }

    public enum ReportLayout {
        BATCHED,
        FLAT
    }

    public record ReportBatch(
        int batchOrder,
        Map<String, Boolean> toggleState,
        Set<String> setupSteps,
        List<ReportedTestExecution> tests
    ) {
        public ReportBatch {
            toggleState = Map.copyOf(Objects.requireNonNull(toggleState, "toggleState must not be null"));
            setupSteps = Set.copyOf(Objects.requireNonNull(setupSteps, "setupSteps must not be null"));
            tests = List.copyOf(Objects.requireNonNull(tests, "tests must not be null"));
        }
    }

    public record ReportedTestExecution(
        String uniqueId,
        String displayName,
        String className,
        List<ReportedToggleUsage> toggles,
        TestExecutionStatus status,
        long durationMillis,
        String failureMessage
    ) {
        public ReportedTestExecution {
            Objects.requireNonNull(uniqueId, "uniqueId must not be null");
            Objects.requireNonNull(displayName, "displayName must not be null");
            Objects.requireNonNull(className, "className must not be null");
            toggles = List.copyOf(Objects.requireNonNull(toggles, "toggles must not be null"));
            Objects.requireNonNull(status, "status must not be null");
        }
    }

    public record ReportedToggleUsage(
        String name,
        boolean state,
        String introducedDate,
        String endOfLifeDate
    ) {
        public ReportedToggleUsage {
            Objects.requireNonNull(name, "name must not be null");
            introducedDate = introducedDate == null ? "" : introducedDate;
            endOfLifeDate = endOfLifeDate == null ? "" : endOfLifeDate;
        }
    }
}
