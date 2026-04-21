package com.junit.toggleaware.example;

import com.junit.toggleaware.exec.ToggleAwareExecutionResult;
import com.junit.toggleaware.exec.ToggleAwareLauncher;
import org.junit.jupiter.api.Test;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectPackage;

/**
 * Single entrypoint for running the example ToggleAware suite through
 * {@link ToggleAwareLauncher}. Use this class from Maven or the IDE when you
 * want scheduled batch execution instead of plain JUnit execution.
 */
class ToggleAwareScheduledSuiteTest {

    @Test
    void runsExampleToggleAwareSuiteThroughTheLauncher() throws Exception {
        RecordingEnvironmentController environmentController = new RecordingEnvironmentController();
        ToggleAwareLauncher launcher = new ToggleAwareLauncher(environmentController);

        ToggleAwareExecutionResult result = launcher.executeFeatureToggleTests(
            LauncherDiscoveryRequestBuilder.request()
                .selectors(selectPackage("com.junit.toggleaware.example"))
                .build(),
            test -> test.className().endsWith("IT") && !test.className().endsWith("ReportFailureIT")
        );

        assertEquals(0, result.totalFailures());
        assertTrue(result.plan().size() >= 2);

        Path report = Path.of("target", "toggle-aware-report.html");
        assertTrue(Files.exists(report));
        String html = Files.readString(report);
        assertTrue(html.contains("ToggleAware Execution Report"));
        assertTrue(html.contains("CheckoutV2SmokeIT"));
        assertTrue(html.contains("ConflictingTenToggleInverseIT"));
    }
}
