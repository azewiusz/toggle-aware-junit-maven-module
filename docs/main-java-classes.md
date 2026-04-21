# Main Java Class Guide

This document describes every production class under `src/main/java`, grouped by package, with an emphasis on:

- what external users are expected to use directly
- what each package contributes to the overall flow
- what each class does inside that package

## Overall Flow

At a high level, the module works in this order:

1. Test authors declare requirements with annotations from `com.junit.toggleaware.annotation`.
2. JUnit discovery is converted into `TestRequirements` by `com.junit.toggleaware.discovery`.
3. Compatible tests are grouped into `PlannedBatch` instances by `com.junit.toggleaware.plan`.
4. `com.junit.toggleaware.exec` applies toggle state, executes each batch, and collects results.
5. `com.junit.toggleaware.jupiter` makes direct JUnit and IDE runs behave consistently.
6. `com.junit.toggleaware.report` renders the final HTML report.

## Package `com.junit.toggleaware.annotation`

Purpose:
Public annotation and metadata layer. This is the package most test authors interact with directly.

### Typical usage

```java
@ToggleAwareTest
@FeatureToggle(name = "checkout.v2", value = ToggleValue.ON)
@ToggleSetup({"seed-users", "seed-catalog"})
class CheckoutV2SmokeIT {
}
```

### `FeatureToggle`
Role:
Main annotation for declaring that a test class or method requires a feature toggle to be `ON` or `OFF`.

Notes:
- supports direct toggle naming with `name`
- supports centralized enum catalogs via `catalog` + `entry`
- can carry optional lifecycle metadata with `introducedDate` and `endOfLifeDate`

Example:
```java
@FeatureToggle(
    name = "checkout.v2",
    value = ToggleValue.ON,
    introducedDate = "2025-01-15",
    endOfLifeDate = "2026-12-31"
)
```

### `FeatureToggles`
Role:
Container annotation used by Java for repeatable `@FeatureToggle` declarations.

Example:
```java
@FeatureToggle(name = "checkout.v2", value = ToggleValue.ON)
@FeatureToggle(name = "payments.v3", value = ToggleValue.OFF)
class CheckoutTest {
}
```

### `FeatureToggleDefinition`
Role:
Contract for enum-based toggle catalogs. Teams can centralize toggle names and optional lifecycle metadata in one enum instead of repeating literal strings.

Example:
```java
enum ProductToggleCatalog implements FeatureToggleDefinition {
    CHECKOUT_V2;

    @Override
    public String toggleName() {
        return "checkout.v2";
    }
}
```

### `NoFeatureToggleDefinition`
Role:
Internal placeholder enum used when `@FeatureToggle` is not using a catalog-based declaration.

Example:
```java
// internal placeholder; not used directly by consumers
```

### `ResolvedFeatureToggle`
Role:
Internal normalized representation of a feature-toggle declaration after annotation values have been validated and resolved.

Example:
```java
ResolvedFeatureToggle resolved = FeatureToggleResolver.resolve(featureToggle);
```

### `FeatureToggleResolver`
Role:
Internal helper that validates `@FeatureToggle` usage and resolves it into a single normalized toggle name, state, and metadata.

Notes:
- rejects invalid combinations such as using both `name` and `catalog`
- fills metadata from the catalog when annotation-level metadata is blank

Example:
```java
ResolvedFeatureToggle resolved = FeatureToggleResolver.resolve(featureToggle);
```

### `FeatureToggleIntrospector`
Role:
Internal helper that finds `@FeatureToggle` declarations on classes, methods, and meta-annotations.

Example:
```java
List<FeatureToggle> toggles = FeatureToggleIntrospector.findFeatureToggles(testClass);
```

### `SuiteOrder`
Role:
Assigns an execution priority number used during planning. Lower numbers are considered earlier.

Example:
```java
@SuiteOrder(10)
class CheckoutSmokeIT {
}
```

### `ToggleAwareTest`
Role:
Marks a test class as ToggleAware. It installs the Jupiter condition, direct-execution context extension, and HTML report extension.

Example:
```java
@ToggleAwareTest
class RefundIT {
}
```

### `ToggleSetup`
Role:
Associates named setup steps with a test class or method. Setup names are collected into the planned batch and passed to the environment controller.

Example:
```java
@ToggleSetup({"seed-users", "seed-catalog"})
```

### `ToggleValue`
Role:
Enum used by `@FeatureToggle` to express `ON` or `OFF`.

Example:
```java
@FeatureToggle(name = "checkout.v2", value = ToggleValue.ON)
```

## Package `com.junit.toggleaware.discovery`

Purpose:
Transforms JUnit discovery output into the internal requirement model used by planners and execution.

### `RequirementsExtractor`
Role:
Reads a JUnit `TestPlan` and converts discovered test methods into `TestRequirements` objects.

It collects:
- required toggle states from class and method annotations
- toggle lifecycle metadata
- setup steps from `@ToggleSetup`
- suite order from `@SuiteOrder` and JUnit `@Order`

Example:
```java
Launcher launcher = session.getLauncher();
TestPlan plan = launcher.discover(request);
List<TestRequirements> requirements = new RequirementsExtractor().extract(plan);
```

## Package `com.junit.toggleaware.exec`

Purpose:
Execution and integration layer. This is the main package for programmatic adoption.

### Typical usage

```java
ToggleAwareLauncher launcher = new ToggleAwareLauncher(new MyEnvironmentController());
ToggleAwareExecutionResult result = launcher.executePackage("com.example.tests");
```

### `BatchExecutionResult`
Role:
Holds the execution result for one planned batch: the `PlannedBatch`, the JUnit summary, and per-test execution details.

Example:
```java
BatchExecutionResult batch = result.batchResults().get(0);
System.out.println(batch.batch().toggleState());
```

### `DirectExecutionEnvironment`
Role:
Global direct-run hook for IDE/plain JUnit execution when you want to supply an `EnvironmentController` explicitly instead of using service loading.

Example:
```java
DirectExecutionEnvironment.set(new MyEnvironmentController());
```

### `EnvironmentController`
Role:
Main integration point with the real test environment.

The launcher and Jupiter direct-run support use it to:
- apply toggle state
- optionally verify toggle state
- run named setup steps
- reset transient state between tests or batches

Example:
```java
class MyEnvironmentController implements EnvironmentController {
    @Override
    public void applyToggleState(Map<String, Boolean> toggles) {
        // call remote feature toggle service
    }
}
```

### `EnvironmentControllerProvider`
Role:
Optional SPI for direct IDE/JUnit execution. Register one implementation in `META-INF/services` to provide an `EnvironmentController` outside `ToggleAwareLauncher`.

Example:
```java
public final class MyProvider implements EnvironmentControllerProvider {
    @Override
    public EnvironmentController getEnvironmentController() {
        return new MyEnvironmentController();
    }
}
```

### `RecordingTestExecutionListener`
Role:
Internal JUnit listener that records per-test status, duration, and failure message while a batch is executing.

Example:
```java
// internal listener used by ToggleAwareLauncher during execution
```

### `TestExecutionDetails`
Role:
Value object for one executed test in a batch. Used for execution summaries and reports.

Example:
```java
for (TestExecutionDetails test : batchResult.testExecutions()) {
    System.out.println(test.displayName() + " -> " + test.status());
}
```

### `TestExecutionStatus`
Role:
Enum representing normalized test result states: `SUCCESSFUL`, `FAILED`, `ABORTED`, and `SKIPPED`.

Example:
```java
if (details.status() == TestExecutionStatus.FAILED) {
    System.out.println(details.failureMessage());
}
```

### `ToggleAwareExecutionResult`
Role:
Top-level result of a launcher execution. Exposes the computed plan, batch results, aggregated counters, conversion to report objects, and HTML report generation.

Example:
```java
ToggleAwareExecutionResult result = launcher.executeClasses(testClasses);
System.out.println(result.totalFailures());
result.writeHtmlReport(Path.of("target", "toggle-aware-report.html"));
```

### `ToggleAwareLauncher`
Role:
Main scheduler/executor.

It can:
- discover requirements
- plan batches for classes, packages, or arbitrary requests
- execute only toggle-aware tests or all discovered tests
- automatically write the default HTML report

Example:
```java
ToggleAwareLauncher launcher = new ToggleAwareLauncher(new MyEnvironmentController());
ToggleAwareExecutionResult result = launcher.executeClasses(List.of(
    CheckoutV2SmokeIT.class,
    CheckoutV2RefundIT.class,
    LegacyCheckoutIT.class
));
```

## Package `com.junit.toggleaware.jupiter`

Purpose:
JUnit Jupiter extension layer that makes ToggleAware work during direct IDE/JUnit execution as well as launcher-managed execution.

### `DirectExecutionEnvironmentControllers`
Role:
Internal helper that locates the direct-execution `EnvironmentController`, either from `DirectExecutionEnvironment` or from the `EnvironmentControllerProvider` SPI.

Example:
```java
// internal usage from Jupiter extensions
```

### `TestRunContext`
Role:
Thread-local store for the current toggle state and whether the current execution is launcher-managed.

Example:
```java
Map<String, Boolean> state = TestRunContext.currentToggleState();
```

### `ToggleAwareReportExtension`
Role:
JUnit extension used during plain IDE/JUnit runs to collect executed tests and produce the automatic HTML report.

Notes:
- skipped when execution is already launcher-managed
- produces a flat report layout rather than batch-oriented output

Example:
```java
// installed automatically by @ToggleAwareTest
```

### `ToggleStateCondition`
Role:
JUnit `ExecutionCondition` that disables a test when the launcher-managed batch state does not satisfy its declared toggle requirements.

Notes:
- allows normal direct IDE/JUnit execution when there is no launcher-managed batch context

Example:
```java
// installed automatically by @ToggleAwareTest
```

### `ToggleStateContextExtension`
Role:
JUnit extension that resolves required toggles and setup steps from annotations and, for direct execution, applies them via the direct-execution environment controller.

Notes:
- installs fallback context for class-level and method-level direct runs
- restores previous state after method execution when needed

Example:
```java
// installed automatically by @ToggleAwareTest
```

## Package `com.junit.toggleaware.plan`

Purpose:
Planning layer that groups discovered tests into compatible execution batches.

### `BatchPlanner`
Role:
Strategy interface for building batches from `TestRequirements`.

Example:
```java
BatchPlanner planner = new MaxSatPlanner();
List<PlannedBatch> plan = planner.plan(requirements);
```

### `FeatureToggleMetadata`
Role:
Stores optional lifecycle metadata for one feature toggle and merges metadata seen across class-level and method-level declarations.

Example:
```java
FeatureToggleMetadata metadata = new FeatureToggleMetadata("2025-01-01", "2026-12-31");
```

### `GreedyPlanner`
Role:
Simple first-fit planner. It groups compatible tests quickly but is not guaranteed to minimize the number of batches.

Example:
```java
GreedyPlanner greedy = new GreedyPlanner();
List<PlannedBatch> approximatePlan = greedy.plan(requirements);
```

### `MaxSatPlanner`
Role:
Default exact planner. It solves the conflict graph as a minimum-coloring problem, which is equivalent to minimizing the number of batches for the declared toggle constraints.

Example:
```java
MaxSatPlanner planner = new MaxSatPlanner();
List<PlannedBatch> optimalPlan = planner.plan(requirements);
```

### `PlannedBatch`
Role:
Immutable planned execution unit containing batch order, merged toggle state, setup steps, and the tests assigned to the batch.

Example:
```java
PlannedBatch batch = result.plan().get(0);
System.out.println(batch.tests().size());
```

### `TestRequirements`
Role:
Immutable representation of one discovered test method: its identity, suite order, required toggles, toggle metadata, and setup steps.

It also exposes `conflictsWith(...)` to detect incompatible toggle requirements.

Example:
```java
boolean conflicts = requirementA.conflictsWith(requirementB);
```

## Package `com.junit.toggleaware.report`

Purpose:
Report model and HTML rendering layer.

### `ToggleAwareHtmlReportWriter`
Role:
Renders the interactive HTML report and writes it to disk.

The report supports filtering by:
- feature toggle name
- required ON/OFF state
- lifecycle age and expiry

Example:
```java
new ToggleAwareHtmlReportWriter().write(result, Path.of("target", "toggle-aware-report.html"));
```

### `ToggleAwareReport`
Role:
Neutral report model used by both launcher execution and plain JUnit/IDE reporting. It contains report batches, tests, and toggle usage metadata.

Notes:
- supports both `BATCHED` and `FLAT` layouts
- includes nested records for batches, test executions, and toggle usage

Example:
```java
ToggleAwareReport report = result.toReport();
System.out.println(report.totalTests());
```

### `ToggleAwareReportFiles`
Role:
Resolves the default HTML report location and the override JVM property `toggleaware.report.path`.

Defaults to:
```java
Path.of("target", "toggle-aware-report.html")
```

Example:
```java
Path reportPath = ToggleAwareReportFiles.resolveReportPath();
```

## Recommended Reading Order

If you are new to the module, read the production code in this order:

1. `FeatureToggle`, `ToggleAwareTest`, `ToggleSetup`, `SuiteOrder`
2. `FeatureToggleDefinition`, `FeatureToggleResolver`, `FeatureToggleIntrospector`
3. `RequirementsExtractor`
4. `TestRequirements`, `PlannedBatch`, `BatchPlanner`, `MaxSatPlanner`
5. `EnvironmentController`, `ToggleAwareLauncher`, `ToggleAwareExecutionResult`
6. `TestRunContext`, `ToggleStateCondition`, `ToggleStateContextExtension`
7. `ToggleAwareReport`, `ToggleAwareHtmlReportWriter`, `ToggleAwareReportExtension`
