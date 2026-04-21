package com.junit.toggleaware.report;

import com.junit.toggleaware.exec.TestExecutionStatus;
import com.junit.toggleaware.exec.ToggleAwareExecutionResult;
import com.junit.toggleaware.report.ToggleAwareReport.ReportBatch;
import com.junit.toggleaware.report.ToggleAwareReport.ReportLayout;
import com.junit.toggleaware.report.ToggleAwareReport.ReportedTestExecution;
import com.junit.toggleaware.report.ToggleAwareReport.ReportedToggleUsage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public final class ToggleAwareHtmlReportWriter {

    public Path write(ToggleAwareExecutionResult result, Path outputFile) throws IOException {
        return write(result.toReport(), outputFile);
    }

    public Path write(ToggleAwareReport report, Path outputFile) throws IOException {
        Objects.requireNonNull(report, "report must not be null");
        Objects.requireNonNull(outputFile, "outputFile must not be null");

        Path parent = outputFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(outputFile, render(report), StandardCharsets.UTF_8);
        return outputFile;
    }

    public String render(ToggleAwareExecutionResult result) {
        return render(result.toReport());
    }

    public String render(ToggleAwareReport report) {
        Objects.requireNonNull(report, "report must not be null");

        boolean batched = report.layout() == ReportLayout.BATCHED;
        String toggleOptions = report.allTests().stream()
            .flatMap(test -> test.toggles().stream())
            .map(ReportedToggleUsage::name)
            .distinct()
            .sorted()
            .map(toggleName -> "<option value=\"" + escapeHtml(toggleName) + "\"></option>")
            .collect(Collectors.joining());
        String content = batched
            ? report.batches().stream().map(this::renderBatch).collect(Collectors.joining())
            : renderFlatReport(report);

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>ToggleAware Report</title>
              <style>
                :root {
                  --bg: #f4efe6;
                  --panel: #fffdf8;
                  --ink: #1e2430;
                  --muted: #6f7786;
                  --line: #ddd4c8;
                  --ok: #1d7a46;
                  --fail: #b33a3a;
                  --abort: #9a6a13;
                  --skip: #68707f;
                  --accent: #204b57;
                }
                * { box-sizing: border-box; }
                body {
                  margin: 0;
                  font-family: "Segoe UI", "Helvetica Neue", sans-serif;
                  color: var(--ink);
                  background:
                    radial-gradient(circle at top left, #f9f1e4 0, transparent 32%%),
                    linear-gradient(180deg, #fbf8f2 0%%, var(--bg) 100%%);
                }
                .page {
                  max-width: min(1600px, calc(100vw - 32px));
                  margin: 0 auto;
                  padding: 32px 20px 56px;
                }
                .hero {
                  background: linear-gradient(135deg, #17303b 0%%, #2e5d69 100%%);
                  color: white;
                  border-radius: 24px;
                  padding: 28px;
                  box-shadow: 0 18px 45px rgba(23, 48, 59, 0.18);
                }
                .hero h1 {
                  margin: 0;
                  font-size: 32px;
                  line-height: 1.1;
                }
                .subtitle {
                  margin: 10px 0 0;
                  color: rgba(255,255,255,0.82);
                }
                .summary {
                  display: grid;
                  grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
                  gap: 12px;
                  margin-top: 22px;
                }
                .summary-card, .batch, .flat-panel {
                  background: var(--panel);
                  border: 1px solid var(--line);
                  border-radius: 20px;
                }
                .summary-card {
                  padding: 16px 18px;
                  color: var(--ink);
                }
                .summary-card .label {
                  display: block;
                  color: var(--muted);
                  font-size: 12px;
                  text-transform: uppercase;
                  letter-spacing: 0.08em;
                }
                .summary-card .value {
                  display: block;
                  margin-top: 6px;
                  font-size: 28px;
                  font-weight: 700;
                }
                .batches {
                  display: grid;
                  gap: 18px;
                  margin-top: 24px;
                }
                .tests {
                  margin-top: 24px;
                }
                .filters {
                  margin-top: 24px;
                  padding: 18px;
                  background: var(--panel);
                  border: 1px solid var(--line);
                  border-radius: 20px;
                  box-shadow: 0 8px 24px rgba(32, 75, 87, 0.08);
                }
                .filters h2 {
                  margin: 0 0 14px;
                  font-size: 18px;
                }
                .filter-grid {
                  display: grid;
                  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
                  gap: 12px;
                }
                .filter-field label {
                  display: block;
                  margin-bottom: 6px;
                  color: var(--muted);
                  font-size: 12px;
                  text-transform: uppercase;
                  letter-spacing: 0.08em;
                }
                .filter-field input,
                .filter-field select {
                  width: 100%%;
                  padding: 11px 12px;
                  border: 1px solid var(--line);
                  border-radius: 12px;
                  background: #fff;
                  color: var(--ink);
                  font: inherit;
                }
                .filter-hint {
                  margin: 12px 0 0;
                  color: var(--muted);
                  font-size: 13px;
                }
                .batch, .flat-panel {
                  overflow: hidden;
                  box-shadow: 0 8px 24px rgba(32, 75, 87, 0.08);
                }
                .is-hidden {
                  display: none;
                }
                .toggle-match td {
                  background: #fff1c9;
                }
                .batch-head {
                  padding: 18px 22px 14px;
                  border-bottom: 1px solid var(--line);
                  background: linear-gradient(180deg, #fffdf8 0%%, #f9f5ee 100%%);
                }
                .batch-title {
                  display: flex;
                  align-items: center;
                  justify-content: space-between;
                  gap: 12px;
                }
                .batch-title h2 {
                  margin: 0;
                  font-size: 22px;
                }
                .chip {
                  display: inline-flex;
                  align-items: center;
                  padding: 6px 10px;
                  border-radius: 999px;
                  background: #eaf1f3;
                  color: var(--accent);
                  font-size: 12px;
                  font-weight: 700;
                }
                .meta {
                  margin-top: 12px;
                  color: var(--muted);
                  font-size: 14px;
                }
                .meta code {
                  color: var(--ink);
                  background: #f2ece3;
                  padding: 2px 6px;
                  border-radius: 8px;
                }
                table {
                  width: 100%%;
                  border-collapse: collapse;
                  table-layout: fixed;
                }
                th, td {
                  text-align: left;
                  padding: 14px 22px;
                  border-bottom: 1px solid #efe6da;
                  vertical-align: top;
                  overflow-wrap: anywhere;
                  word-break: break-word;
                }
                th {
                  font-size: 12px;
                  text-transform: uppercase;
                  letter-spacing: 0.08em;
                  color: var(--muted);
                }
                tr:last-child td {
                  border-bottom: 0;
                }
                .status {
                  display: inline-flex;
                  align-items: center;
                  gap: 8px;
                  font-weight: 700;
                }
                .status::before {
                  content: "";
                  width: 10px;
                  height: 10px;
                  border-radius: 999px;
                  background: currentColor;
                }
                .SUCCESSFUL { color: var(--ok); }
                .FAILED { color: var(--fail); }
                .ABORTED { color: var(--abort); }
                .SKIPPED { color: var(--skip); }
                .failure {
                  margin-top: 4px;
                  color: var(--fail);
                  font-size: 13px;
                }
                .toggle-table {
                  table-layout: auto;
                }
                .toggle-table th,
                .toggle-table td {
                  padding: 8px 10px;
                  font-size: 13px;
                }
                .toggle-cell {
                  width: 44%%;
                }
                .result-table th:nth-child(1),
                .result-table td:nth-child(1) {
                  width: 40%%;
                }
                .result-table th:nth-child(2),
                .result-table td:nth-child(2) {
                  width: 26%%;
                }
                .result-table th:nth-child(3),
                .result-table td:nth-child(3) {
                  width: 18%%;
                }
                .result-table th:nth-child(4),
                .result-table td:nth-child(4) {
                  width: 16%%;
                }
                .flat-result-table th:nth-child(1),
                .flat-result-table td:nth-child(1) {
                  width: 20%%;
                }
                .flat-result-table th:nth-child(2),
                .flat-result-table td:nth-child(2) {
                  width: 16%%;
                }
                .flat-result-table th:nth-child(3),
                .flat-result-table td:nth-child(3) {
                  width: 46%%;
                }
                .flat-result-table th:nth-child(4),
                .flat-result-table td:nth-child(4) {
                  width: 10%%;
                }
                .flat-result-table th:nth-child(5),
                .flat-result-table td:nth-child(5) {
                  width: 8%%;
                }
                @media (max-width: 720px) {
                  .page { padding: 18px 12px 36px; }
                  .hero { padding: 22px 18px; border-radius: 20px; }
                  th, td { padding: 12px 14px; }
                  .filters { padding: 16px 14px; }
                  .batch-head { padding: 16px 14px 12px; }
                  .batch-title { align-items: flex-start; flex-direction: column; }
                  table, .toggle-table {
                    table-layout: auto;
                  }
                  th, td {
                    font-size: 13px;
                  }
                  .toggle-table th,
                  .toggle-table td { padding: 7px 8px; font-size: 12px; }
                }
              </style>
            </head>
            <body>
              <main class="page">
                <section class="hero">
                  <h1>ToggleAware Execution Report</h1>
                  <p class="subtitle">%s</p>
                  <section class="summary">
                    <article class="summary-card">
                      <span class="label">%s</span>
                      <span class="value">%d</span>
                    </article>
                    <article class="summary-card">
                      <span class="label">Tests</span>
                      <span class="value">%d</span>
                    </article>
                    <article class="summary-card">
                      <span class="label">Succeeded</span>
                      <span class="value">%d</span>
                    </article>
                    <article class="summary-card">
                      <span class="label">Failures</span>
                      <span class="value">%d</span>
                    </article>
                  </section>
                </section>
                <section class="filters">
                  <h2>%s</h2>
                  <div class="filter-grid">
                    <div class="filter-field">
                      <label for="toggle-name-filter">Feature Toggle</label>
                      <input id="toggle-name-filter" type="text" list="toggle-name-options"
                        placeholder="e.g. checkout.v2">
                      <datalist id="toggle-name-options">%s</datalist>
                    </div>
                    <div class="filter-field">
                      <label for="toggle-state-filter">Required State</label>
                      <select id="toggle-state-filter">
                        <option value="">Any</option>
                        <option value="true">ON</option>
                        <option value="false">OFF</option>
                      </select>
                    </div>
                    <div class="filter-field">
                      <label for="toggle-age-filter">Lifecycle</label>
                      <select id="toggle-age-filter">
                        <option value="">Any</option>
                        <option value="expired">Expired</option>
                        <option value="older-1m">Older than 1 month</option>
                        <option value="older-3m">Older than 3 months</option>
                        <option value="older-6m">Older than 6 months</option>
                        <option value="older-1y">Older than 1 year</option>
                        <option value="older-2y">Older than 2 years</option>
                        <option value="older-3y">Older than 3 years</option>
                      </select>
                    </div>
                  </div>
                  <p class="filter-hint">%s</p>
                </section>
                <section class="%s">%s</section>
              </main>
              <script>
                (function () {
                  const nameFilter = document.getElementById('toggle-name-filter');
                  const stateFilter = document.getElementById('toggle-state-filter');
                  const ageFilter = document.getElementById('toggle-age-filter');
                  const batches = Array.from(document.querySelectorAll('[data-batch]'));
                  const testRows = Array.from(document.querySelectorAll('[data-test-row]'));

                  function parseDate(value) {
                    if (!value) {
                      return null;
                    }
                    const parsed = new Date(value + 'T00:00:00');
                    return Number.isNaN(parsed.getTime()) ? null : parsed;
                  }

                  function isOlderThan(introducedDate, months, years) {
                    const introduced = parseDate(introducedDate);
                    if (!introduced) {
                      return false;
                    }
                    const threshold = new Date();
                    if (years) {
                      threshold.setFullYear(threshold.getFullYear() - years);
                    }
                    if (months) {
                      threshold.setMonth(threshold.getMonth() - months);
                    }
                    return introduced <= threshold;
                  }

                  function matchesLifecycle(toggle, lifecycle) {
                    if (!lifecycle) {
                      return true;
                    }
                    if (lifecycle === 'expired') {
                      const endOfLife = parseDate(toggle.endOfLifeDate);
                      return endOfLife && endOfLife < new Date();
                    }
                    if (lifecycle === 'older-1m') return isOlderThan(toggle.introducedDate, 1, 0);
                    if (lifecycle === 'older-3m') return isOlderThan(toggle.introducedDate, 3, 0);
                    if (lifecycle === 'older-6m') return isOlderThan(toggle.introducedDate, 6, 0);
                    if (lifecycle === 'older-1y') return isOlderThan(toggle.introducedDate, 0, 1);
                    if (lifecycle === 'older-2y') return isOlderThan(toggle.introducedDate, 0, 2);
                    if (lifecycle === 'older-3y') return isOlderThan(toggle.introducedDate, 0, 3);
                    return true;
                  }

                  function matchesToggle(row, toggleName, toggleState, lifecycle) {
                    const toggles = (row.dataset.toggles || '')
                      .split(';;')
                      .filter(Boolean)
                      .map(function (entry) {
                        const parts = entry.split('|').map(decodeURIComponent);
                        return {
                          name: parts[0],
                          state: parts[1],
                          introducedDate: parts[2] || '',
                          endOfLifeDate: parts[3] || ''
                        };
                      });

                    return toggles.some(function (toggle) {
                      const sameName = !toggleName || toggle.name.toLowerCase().includes(toggleName);
                      const sameState = !toggleState || toggle.state === toggleState;
                      const sameLifecycle = matchesLifecycle(toggle, lifecycle);
                      return sameName && sameState && sameLifecycle;
                    });
                  }

                  function toggleRowMatches(row, toggleName, toggleState, lifecycle) {
                    const toggle = {
                      name: (row.dataset.toggleName || '').toLowerCase(),
                      state: row.dataset.toggleState || '',
                      introducedDate: row.dataset.introducedDate || '',
                      endOfLifeDate: row.dataset.endOfLifeDate || ''
                    };
                    const sameName = !toggleName || toggle.name.includes(toggleName);
                    const sameState = !toggleState || toggle.state === toggleState;
                    const sameLifecycle = matchesLifecycle(toggle, lifecycle);
                    return sameName && sameState && sameLifecycle;
                  }

                  function applyFlatFilters(toggleName, toggleState, lifecycle) {
                    testRows.forEach(function (row) {
                      const visible = (!toggleName && !toggleState && !lifecycle)
                        ? true
                        : matchesToggle(row, toggleName, toggleState, lifecycle);
                      row.classList.toggle('is-hidden', !visible);
                      Array.from(row.querySelectorAll('[data-toggle-row]')).forEach(function (toggleRow) {
                        const highlight = toggleRowMatches(toggleRow, toggleName, toggleState, lifecycle)
                          && (!!toggleName || !!toggleState || !!lifecycle);
                        toggleRow.classList.toggle('toggle-match', highlight);
                      });
                    });
                  }

                  function applyBatchedFilters(toggleName, toggleState, lifecycle) {
                    const hasFilter = !!toggleName || !!toggleState || !!lifecycle;
                    batches.forEach(function (batch) {
                      const toggleRows = Array.from(batch.querySelectorAll('[data-toggle-row]'));
                      const rows = Array.from(batch.querySelectorAll('[data-test-row]'));
                      const matchingToggleRows = toggleRows.filter(function (row) {
                        return toggleRowMatches(row, toggleName, toggleState, lifecycle);
                      });
                      const batchMatches = matchingToggleRows.length > 0;
                      let visibleRows = 0;

                      toggleRows.forEach(function (row) {
                        const highlight = matchingToggleRows.includes(row) && hasFilter;
                        row.classList.toggle('toggle-match', highlight);
                      });

                      rows.forEach(function (row) {
                        const visible = !hasFilter
                          ? true
                          : batchMatches
                          ? true
                          : matchesToggle(row, toggleName, toggleState, lifecycle);
                        row.classList.toggle('is-hidden', !visible);
                        if (visible) {
                          visibleRows++;
                        }
                      });

                      batch.classList.toggle('is-hidden', hasFilter && visibleRows === 0);
                    });
                  }

                  function applyFilters() {
                    const toggleName = nameFilter.value.trim().toLowerCase();
                    const toggleState = stateFilter.value;
                    const lifecycle = ageFilter.value;
                    if (batches.length === 0) {
                      applyFlatFilters(toggleName, toggleState, lifecycle);
                      return;
                    }
                    applyBatchedFilters(toggleName, toggleState, lifecycle);
                  }

                  nameFilter.addEventListener('input', applyFilters);
                  stateFilter.addEventListener('change', applyFilters);
                  ageFilter.addEventListener('change', applyFilters);
                }());
              </script>
            </body>
            </html>
            """.formatted(
            batched
                ? "Batches, test assignments, and per-test results for a single launcher run."
                : "Executed tests and per-test toggle requirements for a plain JUnit or IDE run.",
            batched ? "Batches" : "Executed Tests",
            batched ? report.batches().size() : report.totalTests(),
            report.totalTests(),
            report.totalSucceeded(),
            report.totalFailures(),
            batched ? "Filter Tests" : "Filter Executed Tests",
            toggleOptions,
            batched
                ? "Show only tests that use a given feature toggle. Add a state or lifecycle rule to narrow results."
                : "Show only executed tests that use a given feature toggle. Add a state or lifecycle rule to narrow results.",
            batched ? "batches" : "tests",
            content
        );
    }

    private String renderFlatReport(ToggleAwareReport report) {
        String rows = report.allTests().stream()
            .map(this::renderFlatRow)
            .collect(Collectors.joining());
        return """
            <section class="flat-panel">
                <table class="result-table flat-result-table">
                  <thead>
                    <tr>
                      <th>Test</th>
                      <th>Class</th>
                      <th>Feature Toggles</th>
                      <th>Status</th>
                      <th>Duration</th>
                    </tr>
                  </thead>
                  <tbody>%s</tbody>
                </table>
            </section>
            """.formatted(rows);
    }

    private String renderBatch(ReportBatch batch) {
        String toggleRows = renderToggleRows(batch);
        String rows = batch.tests().stream()
            .map(testExecution -> renderBatchRow(testExecution))
            .collect(Collectors.joining());

        return """
            <article class="batch" data-batch>
              <header class="batch-head">
                <div class="batch-title">
                  <h2>Batch %d</h2>
                  <span class="chip">%d tests</span>
                </div>
                <div class="meta">Setup steps: <code>%s</code></div>
                <table class="toggle-table">
                  <thead>
                    <tr>
                      <th>Feature Toggle</th>
                      <th>State</th>
                      <th>Introduced</th>
                      <th>End Of Life</th>
                    </tr>
                  </thead>
                  <tbody>%s</tbody>
                </table>
              </header>
              <table class="result-table">
                <thead>
                  <tr>
                    <th>Test</th>
                    <th>Class</th>
                    <th>Status</th>
                    <th>Duration</th>
                  </tr>
                </thead>
                <tbody>%s</tbody>
              </table>
            </article>
            """.formatted(
            batch.batchOrder(),
            batch.tests().size(),
            escapeHtml(formatSetup(batch.setupSteps().stream().sorted().toList())),
            toggleRows,
            rows
        );
    }

    private String renderBatchRow(ReportedTestExecution testExecution) {
        String failure = optionalFailureMessage(testExecution)
            .filter(message -> !message.isBlank())
            .map(message -> "<div class=\"failure\">" + escapeHtml(message) + "</div>")
            .orElse("");
        String toggleData = encodeToggleData(testExecution);

        return """
            <tr data-test-row data-toggles="%s">
              <td>%s%s</td>
              <td>%s</td>
              <td><span class="status %s">%s</span></td>
              <td>%d ms</td>
            </tr>
            """.formatted(
            toggleData,
            escapeHtml(testExecution.displayName()),
            failure,
            escapeHtml(shortClassName(testExecution.className())),
            testExecution.status().name(),
            escapeHtml(prettyStatus(testExecution.status())),
            testExecution.durationMillis()
        );
    }

    private String renderFlatRow(ReportedTestExecution testExecution) {
        String failure = optionalFailureMessage(testExecution)
            .filter(message -> !message.isBlank())
            .map(message -> "<div class=\"failure\">" + escapeHtml(message) + "</div>")
            .orElse("");
        return """
            <tr data-test-row data-toggles="%s">
              <td>%s%s</td>
              <td>%s</td>
              <td class="toggle-cell">%s</td>
              <td><span class="status %s">%s</span></td>
              <td>%d ms</td>
            </tr>
            """.formatted(
            encodeToggleData(testExecution),
            escapeHtml(testExecution.displayName()),
            failure,
            escapeHtml(shortClassName(testExecution.className())),
            renderToggleTable(testExecution.toggles()),
            testExecution.status().name(),
            escapeHtml(prettyStatus(testExecution.status())),
            testExecution.durationMillis()
        );
    }

    private String encodeToggleData(ReportedTestExecution testExecution) {
        return testExecution.toggles().stream()
            .map(toggle -> encodeData(toggle.name())
                + "|" + encodeData(Boolean.toString(toggle.state()))
                + "|" + encodeData(toggle.introducedDate())
                + "|" + encodeData(toggle.endOfLifeDate()))
            .collect(Collectors.joining(";;"));
    }

    private java.util.Optional<String> optionalFailureMessage(ReportedTestExecution testExecution) {
        return java.util.Optional.ofNullable(testExecution.failureMessage());
    }

    private String shortClassName(String className) {
        int separator = className.lastIndexOf('.');
        return separator >= 0 ? className.substring(separator + 1) : className;
    }

    private String prettyStatus(TestExecutionStatus status) {
        return switch (status) {
            case SUCCESSFUL -> "Passed";
            case FAILED -> "Failed";
            case ABORTED -> "Aborted";
            case SKIPPED -> "Skipped";
        };
    }

    private String renderToggleRows(ReportBatch batch) {
        if (batch.toggleState().isEmpty()) {
            return """
                <tr>
                  <td colspan="4">(none)</td>
                </tr>
                """;
        }
        Map<String, ReportedToggleUsage> metadataByName = batch.tests().stream()
            .flatMap(test -> test.toggles().stream())
            .collect(Collectors.toMap(
                ReportedToggleUsage::name,
                toggle -> toggle,
                this::mergeToggleUsage,
                java.util.LinkedHashMap::new
            ));

        return batch.toggleState().entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> renderToggleRow(metadataByName.getOrDefault(entry.getKey(), emptyToggle(entry))))
            .collect(Collectors.joining());
    }

    private String renderToggleTable(java.util.List<ReportedToggleUsage> toggles) {
        if (toggles.isEmpty()) {
            return "(none)";
        }
        String rows = toggles.stream()
            .sorted(java.util.Comparator.comparing(ReportedToggleUsage::name))
            .map(this::renderToggleRow)
            .collect(Collectors.joining());
        return """
            <table class="toggle-table">
              <thead>
                <tr>
                  <th>Feature Toggle</th>
                  <th>State</th>
                  <th>Introduced</th>
                  <th>End Of Life</th>
                </tr>
              </thead>
              <tbody>%s</tbody>
            </table>
            """.formatted(rows);
    }

    private String renderToggleRow(ReportedToggleUsage toggle) {
        return """
            <tr data-toggle-row data-toggle-name="%s" data-toggle-state="%s"
              data-introduced-date="%s" data-end-of-life-date="%s">
              <td>%s</td>
              <td>%s</td>
              <td>%s</td>
              <td>%s</td>
            </tr>
            """.formatted(
            escapeHtml(toggle.name()),
            toggle.state(),
            escapeHtml(toggle.introducedDate()),
            escapeHtml(toggle.endOfLifeDate()),
            escapeHtml(toggle.name()),
            toggle.state() ? "ON" : "OFF",
            escapeHtml(toggle.introducedDate()),
            escapeHtml(toggle.endOfLifeDate())
        );
    }

    private ReportedToggleUsage emptyToggle(Map.Entry<String, Boolean> entry) {
        return new ReportedToggleUsage(entry.getKey(), entry.getValue(), "", "");
    }

    private ReportedToggleUsage mergeToggleUsage(ReportedToggleUsage left, ReportedToggleUsage right) {
        return new ReportedToggleUsage(
            left.name(),
            left.state(),
            preferNonBlank(left.introducedDate(), right.introducedDate()),
            preferNonBlank(left.endOfLifeDate(), right.endOfLifeDate())
        );
    }

    private String preferNonBlank(String first, String second) {
        return first != null && !first.isBlank() ? first : (second == null ? "" : second);
    }

    private String formatSetup(Iterable<String> setupSteps) {
        String joined = "";
        for (String step : setupSteps) {
            if (!joined.isEmpty()) {
                joined += ", ";
            }
            joined += step;
        }
        return joined.isEmpty() ? "(none)" : joined;
    }

    private String escapeHtml(String value) {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;");
    }

    private String encodeData(String value) {
        return java.net.URLEncoder.encode(value == null ? "" : value, java.nio.charset.StandardCharsets.UTF_8);
    }
}
