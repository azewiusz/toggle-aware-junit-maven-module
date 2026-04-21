package com.junit.toggleaware.exec;

import com.junit.toggleaware.discovery.RequirementsExtractor;
import com.junit.toggleaware.jupiter.TestRunContext;
import com.junit.toggleaware.plan.BatchPlanner;
import com.junit.toggleaware.plan.MaxSatPlanner;
import com.junit.toggleaware.plan.PlannedBatch;
import com.junit.toggleaware.plan.TestRequirements;
import com.junit.toggleaware.report.ToggleAwareReportFiles;
import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.TestPlan;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class ToggleAwareLauncher {

    private final EnvironmentController environmentController;
    private final BatchPlanner batchPlanner;
    private final RequirementsExtractor requirementsExtractor;

    public ToggleAwareLauncher(EnvironmentController environmentController) {
        this(environmentController, new MaxSatPlanner(), new RequirementsExtractor());
    }

    public ToggleAwareLauncher(
        EnvironmentController environmentController,
        BatchPlanner batchPlanner,
        RequirementsExtractor requirementsExtractor
    ) {
        this.environmentController = Objects.requireNonNull(environmentController, "environmentController must not be null");
        this.batchPlanner = Objects.requireNonNull(batchPlanner, "batchPlanner must not be null");
        this.requirementsExtractor = Objects.requireNonNull(requirementsExtractor, "requirementsExtractor must not be null");
    }

    public List<TestRequirements> discoverRequirements(Collection<Class<?>> testClasses) {
        return discoverRequirements(buildClassRequest(testClasses));
    }

    public List<PlannedBatch> planClasses(Collection<Class<?>> testClasses) {
        return batchPlanner.plan(discoverRequirements(testClasses));
    }

    public List<TestRequirements> discoverRequirements(LauncherDiscoveryRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        try (LauncherSession session = LauncherFactory.openSession()) {
            Launcher launcher = session.getLauncher();
            TestPlan plan = launcher.discover(request);
            return requirementsExtractor.extract(plan);
        }
    }

    public List<TestRequirements> discoverPackageRequirements(String packageName) {
        return discoverRequirements(buildPackageRequest(packageName));
    }

    public List<TestRequirements> discoverPackageRequirements(Collection<String> packageNames) {
        return discoverRequirements(buildPackageRequest(packageNames));
    }

    public List<TestRequirements> discoverFeatureToggleTestsInPackage(String packageName) {
        return filterFeatureToggleTests(discoverPackageRequirements(packageName));
    }

    public List<TestRequirements> discoverFeatureToggleTestsInPackage(Collection<String> packageNames) {
        return filterFeatureToggleTests(discoverPackageRequirements(packageNames));
    }

    public List<PlannedBatch> planRequirements(Collection<TestRequirements> testRequirements) {
        Objects.requireNonNull(testRequirements, "testRequirements must not be null");
        return batchPlanner.plan(List.copyOf(testRequirements));
    }

    public List<PlannedBatch> planRequest(LauncherDiscoveryRequest request) {
        return planRequirements(discoverRequirements(request));
    }

    public List<PlannedBatch> planPackage(String packageName) {
        return planRequest(buildPackageRequest(packageName));
    }

    public List<PlannedBatch> planPackages(Collection<String> packageNames) {
        return planRequest(buildPackageRequest(packageNames));
    }

    public List<PlannedBatch> planFeatureToggleTestsInPackage(String packageName) {
        return planRequirements(discoverFeatureToggleTestsInPackage(packageName));
    }

    public List<PlannedBatch> planFeatureToggleTestsInPackage(Collection<String> packageNames) {
        return planRequirements(discoverFeatureToggleTestsInPackage(packageNames));
    }

    public ToggleAwareExecutionResult executeClasses(Collection<Class<?>> testClasses) {
        return executeRequirements(discoverRequirements(testClasses));
    }

    public ToggleAwareExecutionResult executeRequest(LauncherDiscoveryRequest request) {
        return executeRequirements(discoverRequirements(request));
    }

    public ToggleAwareExecutionResult executePackage(String packageName) {
        return executeRequest(buildPackageRequest(packageName));
    }

    public ToggleAwareExecutionResult executePackages(Collection<String> packageNames) {
        return executeRequest(buildPackageRequest(packageNames));
    }

    public ToggleAwareExecutionResult executeFeatureToggleTestsInPackage(String packageName) {
        return executeRequirements(discoverFeatureToggleTestsInPackage(packageName));
    }

    public ToggleAwareExecutionResult executeFeatureToggleTestsInPackage(Collection<String> packageNames) {
        return executeRequirements(discoverFeatureToggleTestsInPackage(packageNames));
    }

    public ToggleAwareExecutionResult executeFeatureToggleTests(
        LauncherDiscoveryRequest request,
        Predicate<TestRequirements> additionalFilter
    ) {
        Objects.requireNonNull(additionalFilter, "additionalFilter must not be null");
        return executeRequirements(filterFeatureToggleTests(discoverRequirements(request)).stream()
            .filter(additionalFilter)
            .toList());
    }

    private ToggleAwareExecutionResult executeRequirements(Collection<TestRequirements> testRequirements) {
        Objects.requireNonNull(testRequirements, "testRequirements must not be null");
        List<TestRequirements> tests = List.copyOf(testRequirements);
        List<PlannedBatch> plan = batchPlanner.plan(tests);
        List<BatchExecutionResult> batchResults = new ArrayList<>();
        Map<String, Boolean> previousToggleState = Map.of();

        for (PlannedBatch batch : plan) {
            logToggleStateChange(previousToggleState, batch.toggleState());
            environmentController.applyToggleState(batch.toggleState());
            environmentController.verifyToggleState(batch.toggleState());
            environmentController.runSetupSteps(batch.setupSteps());
            TestRunContext.setScheduledToggleState(batch.toggleState());

            SummaryGeneratingListener listener = new SummaryGeneratingListener();
            RecordingTestExecutionListener executionListener = new RecordingTestExecutionListener();
            try (LauncherSession executionSession = LauncherFactory.openSession()) {
                Launcher executionLauncher = executionSession.getLauncher();
                executionLauncher.registerTestExecutionListeners(listener, executionListener);
                LauncherDiscoveryRequest batchRequest = buildBatchRequest(batch);
                executionLauncher.execute(batchRequest);
            } finally {
                TestRunContext.clear();
                environmentController.resetTransientStateIfNeeded();
            }

            batchResults.add(new BatchExecutionResult(batch, listener.getSummary(), executionListener.executionDetails()));
            previousToggleState = batch.toggleState();
        }

        ToggleAwareExecutionResult result = new ToggleAwareExecutionResult(plan, batchResults);
        writeDefaultHtmlReport(result);
        return result;
    }

    public ToggleAwareExecutionResult executeClasses(Collection<Class<?>> testClasses, Path htmlReportOutput)
        throws IOException {
        ToggleAwareExecutionResult result = executeClasses(testClasses);
        result.writeHtmlReport(htmlReportOutput);
        return result;
    }

    public ToggleAwareExecutionResult executePackage(String packageName, Path htmlReportOutput) throws IOException {
        ToggleAwareExecutionResult result = executePackage(packageName);
        result.writeHtmlReport(htmlReportOutput);
        return result;
    }

    public ToggleAwareExecutionResult executeFeatureToggleTestsInPackage(String packageName, Path htmlReportOutput)
        throws IOException {
        ToggleAwareExecutionResult result = executeFeatureToggleTestsInPackage(packageName);
        result.writeHtmlReport(htmlReportOutput);
        return result;
    }

    private void writeDefaultHtmlReport(ToggleAwareExecutionResult result) {
        try {
            result.writeHtmlReport(ToggleAwareReportFiles.resolveReportPath());
        } catch (IOException exception) {
            throw new java.io.UncheckedIOException("Failed to write ToggleAware HTML report", exception);
        }
    }

    private LauncherDiscoveryRequest buildClassRequest(Collection<Class<?>> testClasses) {
        Objects.requireNonNull(testClasses, "testClasses must not be null");
        return LauncherDiscoveryRequestBuilder.request()
            .selectors(testClasses.stream().map(DiscoverySelectors::selectClass).toList())
            .configurationParameter("junit.jupiter.execution.parallel.enabled", "false")
            .build();
    }

    private LauncherDiscoveryRequest buildPackageRequest(String packageName) {
        return buildPackageRequest(List.of(packageName));
    }

    private LauncherDiscoveryRequest buildPackageRequest(Collection<String> packageNames) {
        Objects.requireNonNull(packageNames, "packageNames must not be null");
        return LauncherDiscoveryRequestBuilder.request()
            .selectors(packageNames.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .distinct()
                .map(DiscoverySelectors::selectPackage)
                .toList())
            .configurationParameter("junit.jupiter.execution.parallel.enabled", "false")
            .build();
    }

    private LauncherDiscoveryRequest buildBatchRequest(PlannedBatch batch) {
        return LauncherDiscoveryRequestBuilder.request()
            .selectors(batch.tests().stream()
                .map(TestRequirements::uniqueId)
                .map(DiscoverySelectors::selectUniqueId)
                .toList())
            .configurationParameter("junit.jupiter.execution.parallel.enabled", "false")
            .build();
    }

    private void logToggleStateChange(Map<String, Boolean> previousState, Map<String, Boolean> nextState) {
        System.out.println("[ToggleAware] applyToggleState " + formatState(nextState));
        System.out.println("[ToggleAware] stateChanges " + formatStateChanges(previousState, nextState));
    }

    private String formatState(Map<String, Boolean> state) {
        return state.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> entry.getKey() + "=" + entry.getValue())
            .collect(Collectors.joining(", ", "{", "}"));
    }

    private String formatStateChanges(Map<String, Boolean> previousState, Map<String, Boolean> nextState) {
        Set<String> toggleNames = new LinkedHashSet<>();
        toggleNames.addAll(previousState.keySet());
        toggleNames.addAll(nextState.keySet());

        return toggleNames.stream()
            .sorted()
            .filter(toggleName -> !Objects.equals(previousState.get(toggleName), nextState.get(toggleName)))
            .map(toggleName -> toggleName + ": " + formatValue(previousState.get(toggleName)) + " -> "
                + formatValue(nextState.get(toggleName)))
            .collect(Collectors.joining(", ", "[", "]"));
    }

    private String formatValue(Boolean value) {
        return value == null ? "<unset>" : value.toString();
    }

    private List<TestRequirements> filterFeatureToggleTests(Collection<TestRequirements> requirements) {
        return requirements.stream()
            .filter(test -> !test.requiredToggles().isEmpty())
            .sorted(Comparator.comparingInt(TestRequirements::suiteOrder)
                .thenComparing(TestRequirements::className)
                .thenComparing(TestRequirements::displayName))
            .toList();
    }
}
