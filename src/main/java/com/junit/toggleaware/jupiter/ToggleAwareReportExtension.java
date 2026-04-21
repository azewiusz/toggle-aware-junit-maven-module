package com.junit.toggleaware.jupiter;

import com.junit.toggleaware.exec.TestExecutionStatus;
import com.junit.toggleaware.report.ToggleAwareHtmlReportWriter;
import com.junit.toggleaware.report.ToggleAwareReport;
import com.junit.toggleaware.report.ToggleAwareReport.ReportBatch;
import com.junit.toggleaware.report.ToggleAwareReport.ReportedTestExecution;
import com.junit.toggleaware.report.ToggleAwareReport.ReportedToggleUsage;
import com.junit.toggleaware.report.ToggleAwareReport.ReportLayout;
import com.junit.toggleaware.report.ToggleAwareReportFiles;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Store.CloseableResource;
import org.junit.jupiter.api.extension.ExtensionContextException;
import org.junit.jupiter.api.extension.TestWatcher;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class ToggleAwareReportExtension implements BeforeTestExecutionCallback, TestWatcher {

    private static final ExtensionContext.Namespace NAMESPACE =
        ExtensionContext.Namespace.create(ToggleAwareReportExtension.class);
    private static final String REPORT_SESSION = "report-session";

    @Override
    public void beforeTestExecution(ExtensionContext context) {
        if (TestRunContext.isLauncherManaged()) {
            return;
        }
        ReportSession session = session(context);
        session.markStarted(context.getUniqueId());
    }

    @Override
    public void testSuccessful(ExtensionContext context) {
        if (TestRunContext.isLauncherManaged()) {
            return;
        }
        session(context).record(context, TestExecutionStatus.SUCCESSFUL, null);
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        if (TestRunContext.isLauncherManaged()) {
            return;
        }
        session(context).record(context, TestExecutionStatus.FAILED, cause == null ? null : cause.getMessage());
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        if (TestRunContext.isLauncherManaged()) {
            return;
        }
        session(context).record(context, TestExecutionStatus.ABORTED, cause == null ? null : cause.getMessage());
    }

    @Override
    public void testDisabled(ExtensionContext context, Optional<String> reason) {
        if (TestRunContext.isLauncherManaged()) {
            return;
        }
        session(context).record(context, TestExecutionStatus.SKIPPED, reason.orElse(null));
    }

    private ReportSession session(ExtensionContext context) {
        return context.getRoot().getStore(NAMESPACE).getOrComputeIfAbsent(REPORT_SESSION, key -> new ReportSession(),
            ReportSession.class);
    }

    private static final class ReportSession implements CloseableResource, AutoCloseable {

        private final List<ReportedTestExecution> tests = new ArrayList<>();
        private final Map<String, Long> startedAt = new LinkedHashMap<>();

        void markStarted(String uniqueId) {
            startedAt.put(uniqueId, System.nanoTime());
        }

        void record(ExtensionContext context, TestExecutionStatus status, String failureMessage) {
            Map<String, Boolean> toggles = ToggleStateContextExtension.resolveRequiredToggles(context);
            Map<String, com.junit.toggleaware.plan.FeatureToggleMetadata> toggleMetadata =
                ToggleStateContextExtension.resolveToggleMetadata(context);
            Set<String> setupSteps = ToggleStateContextExtension.resolveSetupSteps(context);
            long durationMillis = 0L;
            Long started = startedAt.remove(context.getUniqueId());
            if (started != null) {
                durationMillis = Math.max(0L, (System.nanoTime() - started) / 1_000_000L);
            }

            tests.add(new ReportedTestExecution(
                context.getUniqueId(),
                context.getDisplayName(),
                context.getRequiredTestClass().getName(),
                toggles.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .map(entry -> {
                        var metadata = toggleMetadata.getOrDefault(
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
                    .toList(),
                status,
                durationMillis,
                failureMessage
            ));
        }

        @Override
        public void close() {
            if (tests.isEmpty()) {
                return;
            }
            ToggleAwareReport report = new ToggleAwareReport(
                ReportLayout.FLAT,
                List.of(new ReportBatch(1, Map.of(), Set.of(), List.copyOf(tests)))
            );
            try {
                new ToggleAwareHtmlReportWriter().write(report, ToggleAwareReportFiles.resolveReportPath());
            } catch (IOException exception) {
                throw new ExtensionContextException("Failed to write ToggleAware HTML report", exception);
            }
        }
    }
}
