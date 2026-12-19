# CinemaEngine Unit Testing & Coverage Guide

This guide explains how to author and register new unit tests in the `com.example.engines` package and how to read and act on JaCoCo coverage reports produced by `:app:jacocoCinemaEngineReport`.

For repository-wide testing policies, Hilt setup details, and CI architecture, see [`TESTING_STRATEGY.md`](TESTING_STRATEGY.md).

---

## 1. Adding a New Unit Test to `com.example.engines`

### 1.1 File Location & Naming
Place all new CinemaEngine unit tests under:

```text
app/src/test/java/com/example/engines/<Subject>Test.kt
```

Use `package com.example.engines` and name the test class after the production class or behavior under test (for example, `IndividualCinematicEngineTest.kt` or `ProviderBackedCinemaEngineTest.kt`).

### 1.2 Choose the Right Test Template

Select the lightest runner that satisfies your test's dependencies so the parallel suite stays fast.

#### Option A — Pure JVM Test (Preferred for Pure Kotlin Logic)
Use standard JUnit 4 when the class under test does not call Android framework APIs (`Context`, `android.util.Log`, `Looper`, etc.).

```kotlin
package com.example.engines

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ExampleEngineLogicTest {

    private lateinit var engine: SampleTestEngine

    private class SampleTestEngine :
        BaseEngine(engineNumber = 2, engineName = "Story Intelligence AI", category = "Narrative"),
        ScriptingEngineContract {
        override fun onInitialize() {}
        override fun onExecuteTask(task: String): String = "Executed: $task"
    }

    @Before
    fun setUp() {
        engine = SampleTestEngine()
    }

    @Test
    fun blankTaskInput_returnsErrorState() {
        val state = engine.executeTask("   ")

        assertTrue(state is EngineState.ERROR)
        assertTrue((state as EngineState.ERROR).message.contains("Invalid empty task input"))
    }

    @Test
    fun lifecycleTransitions_followContractStates() {
        assertEquals(EngineState.Paused, engine.pauseEngine())
        assertEquals(EngineState.Running, engine.resumeEngine())
        assertEquals(EngineState.Stopped, engine.stopEngine())
    }
}
```

#### Option B — Robolectric Test (When Android APIs Are Involved)
Use `RobolectricTestRunner` whenever production code touches Android APIs, `ApplicationProvider`, or Robolectric shadows. **Always annotate with `@Config(sdk = [34])`** — do not use `sdk = [36]`, which attempts offline Maven artifact downloads and fails fast in CI/containerized environments.

```kotlin
package com.example.engines

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricEngineTest {

    private lateinit var telemetry: EngineTelemetry

    @Before
    fun setUp() {
        telemetry = EngineTelemetry()
        telemetry.clearTelemetry()
    }

    @Test
    fun initialSummary_startsEmpty() {
        val summary = telemetry.getSummary()
        assertEquals(0, summary.totalExecutions)
    }
}
```

#### Option C — Hilt + Robolectric DI Test (When Verifying Bindings or Multibindings)
Use `@HiltAndroidTest` with `HiltTestApplication` when validating `@Provides`, `@Binds`, `@IntoMap`, or `@Singleton` behavior in `CinemaEnginesModule`.

```kotlin
package com.example.engines

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import javax.inject.Inject
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = HiltTestApplication::class)
class ExampleHiltBindingTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var engineRegistry: EngineRegistry

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    @Test
    fun registry_exposesAllTwentyEngines() {
        assertEquals(20, engineRegistry.getEngineCount())
    }
}
```

### 1.3 Register the Test in `:app:testCinemaEngine`
Adding a file in `app/src/test/java/com/example/engines/` is not enough by itself—register the class in `testCinemaEngineTask` inside `app/build.gradle.kts` so it executes in parallel, feeds `:app:jacocoCinemaEngineReport`, and runs automatically in `.github/workflows/ci.yml`:

```kotlin
val testCinemaEngineTask = tasks.register<Test>("testCinemaEngine") {
  // ...
  filter {
    // Existing suites...
    includeTestsMatching("com.example.engines.YourNewEngineTest")
  }
}
```

### 1.4 Parallel-Safety & Quality Rules
Because `:app:testCinemaEngine` runs across multiple isolated worker JVMs (`maxParallelForks`) and reuses forks (`forkEvery = 0L`):
- **Reset mutable state in `@Before` / `@After`:** Always call `engine.reset()`, `engine.clearLogs()`, or instantiate fresh `EngineRegistry` / `EngineController` / `EngineTelemetry` objects between test methods inside the same class.
- **Test failure and unconfigured paths explicitly:** Cover `EngineState.ERROR`, `EngineState.ApiNotConfigured`, `NotImplementedError` strict stubs, `ErrorHandlingBackendStub`, and blank/invalid inputs—not just happy paths.
- **Never introduce artificial sleeps or secrets:** Do not use `Thread.sleep` or simulated `delay()` loops, and never hardcode API keys in tests.
- **Never change production SDK settings:** Keep `compileSdk = 36.1` and `targetSdk = 36` untouched; keep Robolectric tests on `@Config(sdk = [34])`.

### 1.5 Running Your New Test Locally
> Always invoke `gradle` directly (do not use `./gradlew`).

```bash
# Run only your newly added test class
gradle :app:testCinemaEngine --tests "com.example.engines.YourNewEngineTest"

# Run a single test method
gradle :app:testCinemaEngine --tests "com.example.engines.YourNewEngineTest.blankTaskInput_returnsErrorState"

# Run the entire CinemaEngine suite in parallel
gradle :app:testCinemaEngine --rerun

# Debug a flaky test in a single worker process
gradle :app:testCinemaEngine --rerun -PcinemaEngineMaxParallelForks=1
```

---

## 2. Generating & Interpreting `jacocoCinemaEngineReport`

### 2.1 Generating the Report
Run a single Gradle command to execute `:app:testCinemaEngine` and generate coverage artifacts scoped strictly to `com.example.engines` (including `com.example.engines.di`):

```bash
gradle :app:jacocoCinemaEngineReport
```

To force fresh test execution even when Gradle considers inputs up to date:

```bash
gradle :app:testCinemaEngine --rerun :app:jacocoCinemaEngineReport
```

### 2.2 Output Formats & Locations

| Format | File Path | Best Used For |
| :--- | :--- | :--- |
| **HTML** | `app/build/reports/jacoco/jacocoCinemaEngineReport/html/index.html` | Interactive line-by-line and branch-by-branch visual inspection |
| **CSV** | `app/build/reports/jacoco/jacocoCinemaEngineReport/jacocoCinemaEngineReport.csv` | Fast sorting, diffing, and identifying lowest-coverage classes |
| **XML** | `app/build/reports/jacoco/jacocoCinemaEngineReport/jacocoCinemaEngineReport.xml` | CI coverage gates, IDE plugins, and automated tooling |

### 2.3 Understanding JaCoCo Metrics & CSV Columns

Each row in `jacocoCinemaEngineReport.csv` corresponds to one compiled class with the following columns:

```text
GROUP,PACKAGE,CLASS,INSTRUCTION_MISSED,INSTRUCTION_COVERED,BRANCH_MISSED,BRANCH_COVERED,LINE_MISSED,LINE_COVERED,COMPLEXITY_MISSED,COMPLEXITY_COVERED,METHOD_MISSED,METHOD_COVERED
```

Calculate percentage coverage for any metric using:

$$\text{Coverage \%} = \frac{\text{COVERED}}{\text{COVERED} + \text{MISSED}} \times 100$$

| Metric | What It Measures | How to Interpret It |
| :--- | :--- | :--- |
| **Instruction (`INSTRUCTION_*`)** | Smallest JVM bytecode units executed. | Most granular signal; unaffected by line formatting. |
| **Branch (`BRANCH_*`)** | Conditional edges (`if`/`else`, `when`, `&&`/`||`, `?.`, `?:`). | **Most valuable metric for finding untested edge cases** (error handlers, fallback paths, null guards). |
| **Line (`LINE_*`)** | Source lines with at least one executed instruction. | Easy high-level readability, though a covered line can still hide missed branches. |
| **Complexity (`COMPLEXITY_*`)** | Cyclomatic complexity paths through methods. | High `COMPLEXITY_MISSED` flags dense decision logic needing scenario tests. |
| **Method (`METHOD_*`)** | Functions/getters/constructors entered at least once. | Quickly reveals dead or completely untested API surface area. |

### 2.4 Reading the HTML Source Highlights
When you open `html/index.html` and drill down into `com.example.engines` -> a class -> a `.kt` source file:

- **Green highlight / green diamond:** Every instruction and every conditional branch on this line ran during `:app:testCinemaEngine`.
- **Yellow highlight / yellow diamond:** The line executed, but **at least one branch was never taken** (e.g., an `if` was always `true`, an `?.` receiver was never `null`, or a `when` arm was never hit). Hover over the yellow diamond in the HTML report to see the exact tooltip (such as `"1 of 2 branches missed"`).
- **Red highlight / red diamond:** Zero instructions on this line executed. This is a completely untested code path.

### 2.5 Interpreting Kotlin & Hilt Artifacts Correctly
Generated Android, Hilt (`*_Factory`, `*_HiltModules`, `Hilt_*`, `dagger/hilt/**`), Room (`*_Impl`), Moshi (`*JsonAdapter`), and Compose (`ComposableSingletons*`, `*$Lambda$*`) classes are already excluded in `app/build.gradle.kts`. When reading the remaining entries in `com.example.engines`, keep two Kotlin/Hilt nuances in mind:

1. **`*Contract.DefaultImpls` classes (e.g., `CinemaEngineContract.DefaultImpls`):** Kotlin generates static `DefaultImpls` bridge classes for interface methods with default bodies. If every concrete engine overrides a method, `DefaultImpls` can show `0%` even when the concrete implementations are well tested. Prioritize concrete classes (`EngineRegistry`, `EngineController`, `IndividualCinematicEngine`, `ProviderBackedCinemaEngine`) first.
2. **Abstract `@Binds` DI modules (e.g., `CinemaEngineBindingsModule`):** Hilt binds these at compile time without instantiating the abstract class, so a single missed default constructor instruction (`3 missed instructions / 1 missed line`) is expected and benign.
3. **Kotlin null-safety & `when` branches:** Expressions like `x?.let { ... } ?: fallback` generate 2+ bytecode branches. If your test only passes non-null inputs, JaCoCo marks the line **yellow** until you also test the `null`/fallback branch.

### 2.6 Practical Workflow for Closing Coverage Gaps

1. **Run the report:** `gradle :app:jacocoCinemaEngineReport`.
2. **Rank targets from `jacocoCinemaEngineReport.csv`:** Sort by `BRANCH_MISSED` and `LINE_MISSED` descending, ignoring `*DefaultImpls` and abstract `@Binds` stubs.
3. **Inspect the HTML source view:** Open `html/index.html` for the top target class and look for red blocks and yellow branch diamonds.
4. **Write focused tests for each missed branch:**
   - Example high-priority targets from the current baseline:
     - `IndividualCinematicEngine` (17.4% lines, 0% branches — 19 missed lines, 16 missed branches)
     - `EngineRegistry` (68.8% lines, 45.2% branches — 88 missed lines, 80 missed branches)
     - `EngineController` (82.2% lines, 52.8% branches — 57 missed lines, 67 missed branches)
     - `ProviderBackedCinemaEngine` (86.1% lines, 53.5% branches — 16 missed lines, 20 missed branches)
     - `AlertingSystem` (84.6% lines, 72.1% branches — 28 missed lines, 19 missed branches)
     - `ScopedEngineTelemetry` (60.4% lines, 0% branches — 19 missed lines)
     - `CinematicEngineType.Companion` (25.0% lines, 28.6% branches — lookup/fallback arms)
5. **Re-run and verify improvement:** Execute `gradle :app:testCinemaEngine --rerun :app:jacocoCinemaEngineReport` and confirm both all tests pass and `LINE_MISSED` / `BRANCH_MISSED` decreased as expected.
