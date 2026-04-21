# Toggle-aware JUnit scheduler

A ready-to-use Maven module that adds a **launcher-side test scheduler** for JUnit 6 / Jupiter.

It lets you:

- declare required feature-toggle states on test classes or methods,
- batch compatible tests together against a single environment state,
- attach setup steps to a batch,
- validate at execution time that the launched batch matches the expected toggle state,
- keep `@ToggleAwareTest` classes directly runnable from an IDE or plain Jupiter execution.

## What is in this module?

- An annotation model: `@FeatureToggle`, `@ToggleSetup`, `@SuiteOrder`, `@ToggleAwareTest`
- A discovery layer that extracts toggle requirements from a JUnit `TestPlan`
- A `MaxSatPlanner` that computes a minimum-batch execution plan for conflicting toggle requirements
- A `ToggleAwareLauncher` that applies environment state and executes one batch at a time
- A JUnit `ExecutionCondition` safety net (`ToggleStateCondition`)
- Example test classes and an integration test showing end-to-end batch execution

## Add to another project

Install/deploy this artifact first, then use it as a **test-scoped** dependency in the consuming project.
Your consuming project still needs a JUnit Jupiter engine on the test runtime classpath.

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.junit</groupId>
            <artifactId>junit-bom</artifactId>
            <version>6.0.3</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>

<dependencies>
    <dependency>
    <groupId>com.junit.toggleaware</groupId>
        <artifactId>toggle-aware-junit-scheduler</artifactId>
        <version>0.1.0-SNAPSHOT</version>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.junit.jupiter</groupId>
        <artifactId>junit-jupiter</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.junit.platform</groupId>
        <artifactId>junit-platform-launcher</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

## Basic usage

```java
EnvironmentController env = new MyEnvironmentController();
ToggleAwareLauncher launcher = new ToggleAwareLauncher(env);

ToggleAwareExecutionResult result = launcher.executeClasses(List.of(
    CheckoutV2SmokeIT.class,
    CheckoutV2RefundIT.class,
    LegacyCheckoutIT.class
));

System.out.println("Batches: " + result.plan().size());
System.out.println("Failures: " + result.totalFailures());
result.writeHtmlReport(Path.of("target", "toggle-aware-report.html"));
```

Or write the report directly during execution:

```java
ToggleAwareExecutionResult result = launcher.executeClasses(
    List.of(CheckoutV2SmokeIT.class, CheckoutV2RefundIT.class, LegacyCheckoutIT.class),
    Path.of("target", "toggle-aware-report.html")
);
```

You can also discover tests by package instead of hardcoding a class list:

```java
ToggleAwareExecutionResult result = launcher.executePackage("com.mycompany.checkout");
```

Or select only tests that actually declare `@FeatureToggle` requirements:

```java
ToggleAwareExecutionResult result = launcher.executeFeatureToggleTestsInPackage("com.mycompany.checkout");
```

If you need finer control, execute from a JUnit discovery request and add your own filter:

```java
ToggleAwareExecutionResult result = launcher.executeFeatureToggleTests(
    LauncherDiscoveryRequestBuilder.request()
        .selectors(selectPackage("com.mycompany.checkout"))
        .build(),
    test -> test.className().endsWith("IT") && !test.className().endsWith("ReportFailureIT")
);
```

## Recommended suite entrypoint

If you want Maven and the IDE to use the same ToggleAware scheduling path, create one
regular JUnit test class that delegates to `ToggleAwareLauncher` and run that class as
your suite entrypoint.

```java
class ToggleAwareScheduledSuiteTest {

    @Test
    void runAllToggleAwareTests() {
        ToggleAwareLauncher launcher = new ToggleAwareLauncher(new MyEnvironmentController());
        launcher.executeFeatureToggleTests(
            LauncherDiscoveryRequestBuilder.request()
                .selectors(selectPackage("com.mycompany.checkout"))
                .build(),
            test -> test.className().endsWith("IT")
        );
    }
}
```

In this project, the example suite entrypoint is
`com.junit.toggleaware.example.ToggleAwareScheduledSuiteTest`.
Run that class from IntelliJ, and `mvn test` will also execute it.

The generated HTML report includes:

- each batch number,
- the applied toggle state and setup steps for that batch,
- the tests executed in that batch,
- the per-test result (`Passed`, `Failed`, `Aborted`, `Skipped`),
- failure messages when a test fails.

## Automatic report output

The module now writes an HTML report automatically to:

```text
target/toggle-aware-report.html
```

This happens for:

- `mvn test` / plain JUnit Platform execution of `@ToggleAwareTest` classes,
- direct IDE runs of `@ToggleAwareTest` classes,
- `ToggleAwareLauncher.executeClasses(...)`.

If you need a different location, set the JVM system property:

```text
toggleaware.report.path
```

## IDE / direct JUnit execution

`@ToggleAwareTest` is launcher-aware, but it no longer depends on `ToggleAwareLauncher` just to run.

- When launched through `ToggleAwareLauncher`, the scheduled batch toggle state is enforced.
- Each scheduled batch writes a test-run line showing the `applyToggleState(...)` target state and the delta from the previous batch.
- For direct IDE/JUnit runs, you can register an environment bridge explicitly with `DirectExecutionEnvironment.set(...)`.
- When launched directly from IntelliJ or another JUnit runner, the extension installs a fallback context from the test's own `@FeatureToggle` annotations.
- If you register a single `EnvironmentControllerProvider` via `META-INF/services/com.junit.toggleaware.exec.EnvironmentControllerProvider`, direct IDE/JUnit runs also call `applyToggleState(...)`, `verifyToggleState(...)`, and `runSetupSteps(...)` for the selected test's effective toggle state.
- Class-level lifecycle callbacks such as `@BeforeAll` see class-level toggles, and each test method sees the merged class + method toggle state.
- Full batch planning across multiple classes still requires `ToggleAwareLauncher`, because plain IDE/JUnit runs do not expose the whole test selection early enough for this module to regroup execution globally.

## Example annotation usage

```java
@ToggleAwareTest
@SuiteOrder(10)
@FeatureToggle(
    name = "checkout.v2",
    value = ToggleValue.ON,
    introducedDate = "2025-01-15",
    endOfLifeDate = "2026-12-31"
)
@FeatureToggle(name = "loyalty.points", value = ToggleValue.OFF)
@ToggleSetup({"seed-users", "seed-catalog"})
class CheckoutSmokeIT {

    @Test
    void createsOrder() {
        assertTrue(TestRunContext.currentToggleState().get("checkout.v2"));
    }
}
```

`introducedDate` and `endOfLifeDate` are optional metadata fields on `@FeatureToggle`.
When present, they should use the `yyyy-MM-dd` format.

## Centralized toggle catalogs

You can centralize toggle definitions in an enum that implements `FeatureToggleDefinition`:

```java
enum CheckoutToggles implements FeatureToggleDefinition {
    CHECKOUT_V2("checkout.v2", "2025-01-15", "2026-12-31"),
    LOYALTY_POINTS("loyalty.points", "2025-09-01", "2026-03-01");

    private final String toggleName;
    private final String introducedDate;
    private final String endOfLifeDate;

    CheckoutToggles(String toggleName, String introducedDate, String endOfLifeDate) {
        this.toggleName = toggleName;
        this.introducedDate = introducedDate;
        this.endOfLifeDate = endOfLifeDate;
    }

    @Override
    public String toggleName() {
        return toggleName;
    }

    @Override
    public String introducedDate() {
        return introducedDate;
    }

    @Override
    public String endOfLifeDate() {
        return endOfLifeDate;
    }
}
```

Then reference the catalog from `@FeatureToggle`:

```java
@FeatureToggle(catalog = CheckoutToggles.class, entry = "CHECKOUT_V2", value = ToggleValue.ON)
@FeatureToggle(catalog = CheckoutToggles.class, entry = "LOYALTY_POINTS", value = ToggleValue.OFF)
```

Java annotations cannot express an arbitrary enum constant type as a single generic annotation attribute,
so the reusable form is `catalog = ...` plus `entry = ...`. The older `name = ...` form still works.

## IDE-friendly wrapper annotations

If you want IDE completion while writing tests, define small wrapper annotations in your project:

```java
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@FeatureToggle(catalog = CheckoutToggles.class, entry = "CHECKOUT_V2", value = ToggleValue.ON)
public @interface CheckoutV2On {
}
```

Then use those wrappers in tests:

```java
@ToggleAwareTest
@CheckoutV2On
class CheckoutSmokeIT {
}
```

`ToggleAware` now resolves `@FeatureToggle` both directly and when it is meta-present on another annotation,
so this wrapper style works for launcher execution, direct IDE runs, and HTML reporting.

## Design notes

- This module intentionally keeps the scheduler **outside** Jupiter extensions.
- `ExecutionCondition` is used as a **guard**, not as the scheduler itself.
- Direct IDE/JUnit execution is a supported fallback mode, not an error case.
- `MaxSatPlanner` is now the default planner and solves the conflict graph exactly for minimum batch count.
- Parallel execution is intentionally disabled in the launcher request for scheduled batches.
