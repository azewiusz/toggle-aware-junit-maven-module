package com.junit.toggleaware.example;

import com.junit.toggleaware.exec.ToggleAwareExecutionResult;
import com.junit.toggleaware.report.ToggleAwareReportFiles;
import com.junit.toggleaware.exec.ToggleAwareLauncher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectPackage;

class ToggleAwareLauncherIntegrationTest {

    @Test
    void executesCompatibleTestsInSharedBatches() {
        RecordingEnvironmentController environmentController = new RecordingEnvironmentController();
        ToggleAwareLauncher launcher = new ToggleAwareLauncher(environmentController);

        ToggleAwareExecutionResult result = launcher.executeClasses(List.of(
            CheckoutV2SmokeIT.class,
            MetaAnnotationToggleIT.class,
            EnumCatalogToggleIT.class,
            CheckoutV2RefundIT.class,
            LegacyCheckoutIT.class
        ));

        assertEquals(2, result.plan().size());
        assertEquals(6, result.totalFound());
        assertEquals(6, result.totalSucceeded());
        assertEquals(0, result.totalFailures());

        assertEquals(List.of(
            Map.of("checkout.v2", true, "loyalty.points", false),
            Map.of("checkout.v2", false)
        ), environmentController.appliedToggleStates());

        assertEquals(Set.of("seed-users", "seed-catalog"), environmentController.setupSteps().get(0));
        assertEquals(Set.of("seed-legacy"), environmentController.setupSteps().get(1));
    }

    @Test
    void printsAppliedToggleStatesAndDeltas() {
        RecordingEnvironmentController environmentController = new RecordingEnvironmentController();
        ToggleAwareLauncher launcher = new ToggleAwareLauncher(environmentController);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;

        try {
            System.setOut(new PrintStream(output));

            launcher.executeClasses(List.of(
                CheckoutV2SmokeIT.class,
                CheckoutV2RefundIT.class,
                LegacyCheckoutIT.class
            ));
        } finally {
            System.setOut(originalOut);
        }

        String console = output.toString();
        assertTrue(console.contains("[ToggleAware] applyToggleState {checkout.v2=true, loyalty.points=false}"));
        assertTrue(console.contains(
            "[ToggleAware] stateChanges [checkout.v2: <unset> -> true, loyalty.points: <unset> -> false]"
        ));
        assertTrue(console.contains("[ToggleAware] applyToggleState {checkout.v2=false}"));
        assertTrue(console.contains(
            "[ToggleAware] stateChanges [checkout.v2: true -> false, loyalty.points: false -> <unset>]"
        ));
    }

    @Test
    void executesConflictingClassesAcrossZeroToTenToggleStatesInSeparateBatches() {
        RecordingEnvironmentController environmentController = new RecordingEnvironmentController();
        ToggleAwareLauncher launcher = new ToggleAwareLauncher(environmentController);

        ToggleAwareExecutionResult result = launcher.executeClasses(List.of(
            NoToggleBatchIT.class,
            SingleToggleOnIT.class,
            FiveToggleMixedIT.class,
            TenToggleMixedIT.class,
            ConflictingSingleToggleOffIT.class,
            ConflictingTenToggleInverseIT.class
        ));

        assertEquals(2, result.plan().size());
        assertEquals(6, result.plan().stream().mapToInt(batch -> batch.tests().size()).sum());
        assertEquals(0, result.totalFailures());

        assertEquals(List.of(
            Map.of(
                "feature.0", true,
                "feature.1", false,
                "feature.2", true,
                "feature.3", false,
                "feature.4", true,
                "feature.5", false,
                "feature.6", true,
                "feature.7", false,
                "feature.8", true,
                "feature.9", false
            ),
            Map.of(
                "feature.0", false,
                "feature.1", true,
                "feature.2", false,
                "feature.3", true,
                "feature.4", false,
                "feature.5", true,
                "feature.6", false,
                "feature.7", true,
                "feature.8", false,
                "feature.9", true
            )
        ), environmentController.appliedToggleStates());

        assertEquals(List.of(
            "NoToggleBatchIT",
            "SingleToggleOnIT",
            "FiveToggleMixedIT",
            "TenToggleMixedIT"
        ), result.plan().get(0).tests().stream().map(test -> test.className()
            .substring(test.className().lastIndexOf('.') + 1)).toList());
        assertEquals(List.of("ConflictingSingleToggleOffIT", "ConflictingTenToggleInverseIT"), result.plan().get(1)
            .tests().stream().map(test -> test.className().substring(test.className().lastIndexOf('.') + 1)).toList());
    }

    @Test
    void discoversFeatureToggleTestsFromPackageWithoutZeroToggleClasses() {
        ToggleAwareLauncher launcher = new ToggleAwareLauncher(new RecordingEnvironmentController());

        List<String> discoveredClasses = launcher.discoverFeatureToggleTestsInPackage("com.junit.toggleaware.example")
            .stream()
            .map(test -> test.className().substring(test.className().lastIndexOf('.') + 1))
            .distinct()
            .toList();

        assertTrue(discoveredClasses.contains("CheckoutV2SmokeIT"));
        assertTrue(discoveredClasses.contains("TenToggleDirectExecutionTest"));
        assertFalse(discoveredClasses.contains("ZeroToggleDirectExecutionTest"));
        assertFalse(discoveredClasses.contains("NoToggleBatchIT"));
    }

    @Test
    void executesFeatureToggleTestsFromPackageWithAdditionalSelectionFilter() {
        RecordingEnvironmentController environmentController = new RecordingEnvironmentController();
        ToggleAwareLauncher launcher = new ToggleAwareLauncher(environmentController);

        ToggleAwareExecutionResult result = launcher.executeFeatureToggleTests(
            LauncherDiscoveryRequestBuilder.request()
                .selectors(selectPackage("com.junit.toggleaware.example"))
                .build(),
            test -> test.className().endsWith("IT")
        );

        List<String> executedClasses = result.plan().stream()
            .flatMap(batch -> batch.tests().stream())
            .map(test -> test.className().substring(test.className().lastIndexOf('.') + 1))
            .distinct()
            .toList();

        assertTrue(executedClasses.contains("CheckoutV2SmokeIT"));
        assertTrue(executedClasses.contains("ConflictingTenToggleInverseIT"));
        assertFalse(executedClasses.contains("IdeCompatibleDirectExecutionTest"));
        assertFalse(executedClasses.contains("TenToggleDirectExecutionTest"));
        assertFalse(executedClasses.contains("ZeroToggleDirectExecutionTest"));
    }

    @Test
    void respectsJunitOrderAnnotationsInBatchedRuns() {
        OrderedExecutionRecorder.reset();
        RecordingEnvironmentController environmentController = new RecordingEnvironmentController();
        ToggleAwareLauncher launcher = new ToggleAwareLauncher(environmentController);

        ToggleAwareExecutionResult result = launcher.executeClasses(List.of(
            JunitOrderLowPriorityIT.class,
            JunitOrderMethodPriorityIT.class
        ));

        assertEquals(1, result.plan().size());
        assertEquals(List.of(
            "firstOrderedMethodRunsFirst()",
            "secondOrderedMethodRunsSecond()",
            "orderedClassRunsAfterHigherPriorityFixtures()"
        ), result.plan().get(0).tests().stream().map(test -> test.displayName()).toList());
        assertEquals(List.of(
            "JunitOrderMethodPriorityIT.firstOrderedMethodRunsFirst",
            "JunitOrderMethodPriorityIT.secondOrderedMethodRunsSecond",
            "JunitOrderLowPriorityIT.orderedClassRunsAfterHigherPriorityFixtures"
        ), OrderedExecutionRecorder.events());
    }

    @Test
    void writesHtmlReportWithBatchesAndResults(@TempDir Path tempDir) throws Exception {
        RecordingEnvironmentController environmentController = new RecordingEnvironmentController();
        ToggleAwareLauncher launcher = new ToggleAwareLauncher(environmentController);
        Path reportFile = tempDir.resolve("reports").resolve("toggle-aware-report.html");

        ToggleAwareExecutionResult result = launcher.executeClasses(
            List.of(CheckoutV2SmokeIT.class, LegacyCheckoutIT.class, ReportFailureIT.class),
            reportFile
        );

        assertEquals(1, result.totalFailures());
        assertEquals(reportFile, result.writeHtmlReport(reportFile));

        String html = Files.readString(reportFile);
        assertTrue(html.contains("ToggleAware Execution Report"));
        assertTrue(html.contains("Batch 1"));
        assertTrue(html.contains("Batch 2"));
        assertTrue(html.contains("CheckoutV2SmokeIT"));
        assertTrue(html.contains("LegacyCheckoutIT"));
        assertTrue(html.contains("ReportFailureIT"));
        assertTrue(html.contains("Passed"));
        assertTrue(html.contains("Failed"));
        assertTrue(html.contains("Intentional failure for HTML report coverage"));
    }

    @Test
    void writesHtmlReportForPlainJunitRuns(@TempDir Path tempDir) throws Exception {
        Path reportFile = tempDir.resolve("direct").resolve("toggle-aware-report.html");
        String previous = System.getProperty(ToggleAwareReportFiles.REPORT_PATH_PROPERTY);
        System.setProperty(ToggleAwareReportFiles.REPORT_PATH_PROPERTY, reportFile.toString());

        try (LauncherSession session = LauncherFactory.openSession()) {
            Launcher launcher = session.getLauncher();
            LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
                .selectors(
                    selectClass(ZeroToggleDirectExecutionTest.class),
                    selectClass(TenToggleDirectExecutionTest.class),
                    selectClass(EnumCatalogDirectExecutionTest.class),
                    selectClass(MetaAnnotationDirectExecutionTest.class)
                )
                .build();
            launcher.execute(request);
        } finally {
            if (previous == null) {
                System.clearProperty(ToggleAwareReportFiles.REPORT_PATH_PROPERTY);
            } else {
                System.setProperty(ToggleAwareReportFiles.REPORT_PATH_PROPERTY, previous);
            }
        }

        String html = Files.readString(reportFile);
        assertTrue(html.contains("ZeroToggleDirectExecutionTest"));
        assertTrue(html.contains("TenToggleDirectExecutionTest"));
        assertTrue(html.contains("EnumCatalogDirectExecutionTest"));
        assertTrue(html.contains("MetaAnnotationDirectExecutionTest"));
        assertTrue(html.contains("2026-03-01"));
        assertTrue(html.contains("Passed"));
        assertTrue(html.contains("Executed Tests"));
        assertFalse(html.contains("Batch 1"));
    }
}
