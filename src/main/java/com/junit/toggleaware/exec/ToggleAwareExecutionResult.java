package com.junit.toggleaware.exec;

import com.junit.toggleaware.plan.PlannedBatch;
import com.junit.toggleaware.report.ToggleAwareHtmlReportWriter;
import com.junit.toggleaware.report.ToggleAwareReport;
import com.junit.toggleaware.report.ToggleAwareReport.ReportBatch;
import com.junit.toggleaware.report.ToggleAwareReport.ReportedTestExecution;
import com.junit.toggleaware.report.ToggleAwareReport.ReportedToggleUsage;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record ToggleAwareExecutionResult(
    List<PlannedBatch> plan,
    List<BatchExecutionResult> batchResults
) {
    public ToggleAwareExecutionResult {
        plan = List.copyOf(Objects.requireNonNull(plan, "plan must not be null"));
        batchResults = List.copyOf(Objects.requireNonNull(batchResults, "batchResults must not be null"));
    }

    public long totalFailures() {
        return batchResults.stream()
            .flatMap(result -> result.testExecutions().stream())
            .filter(test -> test.status() == TestExecutionStatus.FAILED)
            .count();
    }

    public long totalSucceeded() {
        return batchResults.stream()
            .flatMap(result -> result.testExecutions().stream())
            .filter(test -> test.status() == TestExecutionStatus.SUCCESSFUL)
            .count();
    }

    public long totalFound() {
        return totalTests();
    }

    public int totalTests() {
        return batchResults.stream().mapToInt(result -> result.testExecutions().size()).sum();
    }

    public ToggleAwareReport toReport() {
        List<ReportBatch> batches = new ArrayList<>();
        for (BatchExecutionResult batchResult : batchResults) {
            List<ReportedTestExecution> tests = batchResult.testExecutions().stream()
                .map(testExecution -> new ReportedTestExecution(
                    testExecution.uniqueId(),
                    testExecution.displayName(),
                    resolveClassName(batchResult, testExecution.uniqueId()),
                    resolveToggleUsages(batchResult, testExecution.uniqueId()),
                    testExecution.status(),
                    testExecution.durationMillis(),
                    testExecution.failureMessage()
                ))
                .toList();
            batches.add(new ReportBatch(
                batchResult.batch().batchOrder(),
                batchResult.batch().toggleState(),
                batchResult.batch().setupSteps(),
                tests
            ));
        }
        return new ToggleAwareReport(batches);
    }

    public Path writeHtmlReport(Path outputFile) throws IOException {
        return new ToggleAwareHtmlReportWriter().write(this, outputFile);
    }

    private String resolveClassName(BatchExecutionResult batchResult, String uniqueId) {
        return batchResult.batch().tests().stream()
            .filter(test -> test.uniqueId().equals(uniqueId))
            .map(PlannedBatchTest -> PlannedBatchTest.className())
            .findFirst()
            .orElse("Unknown");
    }

    private List<ReportedToggleUsage> resolveToggleUsages(BatchExecutionResult batchResult, String uniqueId) {
        return batchResult.batch().tests().stream()
            .filter(test -> test.uniqueId().equals(uniqueId))
            .findFirst()
            .map(test -> test.requiredToggles().entrySet().stream()
                .sorted(java.util.Map.Entry.comparingByKey())
                .map(entry -> {
                    var metadata = test.toggleMetadata().getOrDefault(
                        entry.getKey(),
                        com.junit.toggleaware.plan.FeatureToggleMetadata.empty()
                    );
                    return new ReportedToggleUsage(
                        entry.getKey(),
                        entry.getValue(),
                        metadata.introducedDate(),
                        metadata.endOfLifeDate()
                    );
                })
                .toList())
            .orElse(List.of());
    }
}
