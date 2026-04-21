package com.junit.toggleaware.report;

import java.nio.file.Path;

public final class ToggleAwareReportFiles {

    public static final String REPORT_PATH_PROPERTY = "toggleaware.report.path";
    public static final Path DEFAULT_REPORT_PATH = Path.of("target", "toggle-aware-report.html");

    private ToggleAwareReportFiles() {
    }

    public static Path resolveReportPath() {
        String configured = System.getProperty(REPORT_PATH_PROPERTY);
        if (configured == null || configured.isBlank()) {
            return DEFAULT_REPORT_PATH;
        }
        return Path.of(configured);
    }
}
