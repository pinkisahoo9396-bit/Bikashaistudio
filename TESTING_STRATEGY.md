# Testing Strategy — BIKASH AI STUDIO (Adya Supreme Cinema Engine)

This document defines the unit testing architecture, Hilt dependency injection verification procedures, the `testCinemaEngine` Gradle task workflow, and the JaCoCo code coverage setup for the Android project.

---

## 1. Testing Stack & Environment Alignment

| Component | Configuration |
| :--- | :--- |
| **Build Toolchain** | Android Gradle Plugin `9.1.1` (built-in Kotlin), Gradle `9.3.1`, JDK `21` |
| **Android SDK (Production)** | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1` |
| **Local Test Runner** | JUnit 4 + Robolectric `4.16.1` (`isIncludeAndroidResources = true`) |
| **DI Testing** | Dagger Hilt `2.59.2` (`hilt-android-testing` + `kspTest(libs.hilt.compiler)`) |
| **Coverage Tooling** | Gradle `jacoco` plugin with Robolectric JDK 21 `JacocoTaskExtension` flags |
| **Test Task Policy** | `failFast = true`, `timeout = 2 minutes`, `events("passed", "failed", "skipped")` |

### Robolectric SDK Policy
Production builds target SDK 36 (`compileSdk = 36.1`, `targetSdk = 36`). Do **not** downgrade production SDK values to fix unit tests. Instead, configure Robolectric unit tests with `@Config(sdk = [34])` so they execute reliably in offline/containerized CI environments without triggering `MavenArtifactFetcher` HTTP downloads for SDK 36 runtime jars.

> **Command Convention:** Run Gradle using `gradle <task>` (do not use `./gradlew`).

---

## 2. Hilt Dependency Injection Testing Procedures

### 2.1 Required Configuration & Boilerplate
All Hilt-backed Robolectric unit tests must follow the pattern established in `app/src/test/java/com/example/engines/HiltEngineInjectionTest.kt`:

```kotlin
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = HiltTestApplication::class)
class ExampleHiltTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var engineRegistry: EngineRegistry

    @Before
    fun setUp() {
        hiltRule.inject()
    }
}
```

Key requirements:
1. **`@HiltAndroidTest`** triggers KSP test component generation via `"kspTest"(libs.hilt.compiler)`.
2. **`application = HiltTestApplication::class`** replaces the production `@HiltAndroidApp` Application class during local Robolectric execution.
3. **`sdk = [34]`** ensures compatibility with cached Robolectric Android runtime artifacts while remaining within the app's `minSdk = 24`–`targetSdk = 36` range.
4. **`hiltRule.inject()`** must run in `@Before` prior to accessing any `@Inject` fields.

### 2.2 Verified Hilt Test Suite (`HiltEngineInjectionTest`)
`app/src/test/java/com/example/engines/HiltEngineInjectionTest.kt` validates the full Dagger/Hilt production graph for the CinemaEngine module across 7 test cases:

1. **`testHiltMultibindsAllTwentyCinematicEngines`** — Confirms `CinemaEnginesModule` multibinds all 20 distinct engines (Engines 01–20) with their domain contracts.
2. **`testHiltInjectsSingletonRegistryAndControllerWithSharedTelemetry`** — Verifies `@Singleton` scoping across `EngineRegistry`, `EngineController`, and shared `EngineTelemetry`.
3. **`testHiltInjectedEngineRegistryManagesLifecycleOfAll20Engines`** — Validates batch lifecycle orchestration (`initialize`, `pause`, `resume`, `stop`, `reset`) across all 20 Hilt-injected engines.
4. **`testHiltInjectedEngineControllerExecutesFullPipelineWithTelemetry`** — Exercises end-to-end controller pipeline execution and telemetry capture.
5. **`testRefactoredProviderAdaptersExposeHonestBackendStatusWithoutFakeOutputs`** — Ensures all 18 refactored domain engines implement `CinemaEngineProviderInterface` and report truthful `EngineProviderStatus` / `ProviderExecutionOutcome` states without simulated results.
6. **`testBackendGatewayStubFailsExplicitlyForUnconfiguredEnginesWithoutDelay`** — Validates `ErrorHandlingBackendStub` injection, fail-fast offline error handling (no simulated `delay()` loops), and local-only fallback receipts where applicable.
7. **`testUnifiedCinemaEngineInterfaceReturnsApiNotConfiguredAndThrowsNotImplementedError`** — Verifies unified `CinemaEngine` contract behavior: unconfigured engines return `EngineState.ApiNotConfigured` and strict unimplemented stubs throw `NotImplementedError`.

### 2.3 Companion DI Provider Verification
In addition to full Hilt graph injection, direct `@Provides` singleton verification for `CinemaEnginesModule.provideSecurityEncryptedSecretManager` is enforced by:
- `app/src/test/java/com/example/EncryptedSecretManagerTest.kt` (`diModuleProvidesSingletonAndGeminiKeyMigratesWithoutPlaintext`)
- `app/src/test/java/com/example/security/SecurityEncryptedSecretManagerTest.kt` (`diModuleProvidesSingletonSecurityEncryptedSecretManager`)

### 2.4 Running Hilt Tests Standalone
```bash
gradle :app:testDebugUnitTest --rerun --tests "com.example.engines.HiltEngineInjectionTest"
```

---

## 3. Running the `testCinemaEngine` Gradle Task

The custom `:app:testCinemaEngine` task (registered in `app/build.gradle.kts` under the `verification` group) runs all verified CinemaEngine (`com.example.engines`), Hilt DI, engine contract, telemetry, and secret-provider DI unit tests in parallel across isolated JVM forks with JaCoCo instrumentation enabled.

### 3.1 Parallel Execution Configuration
- **Worker Forks (`maxParallelForks`):** Automatically scales to `(availableProcessors / 2).coerceIn(2, 4)` on multi-core machines (or `1` on single-core hosts), maximizing throughput for `com.example.engines` test classes without starving memory.
- **Process Isolation & Warm Reuse (`forkEvery = 0L`, `maxHeapSize = "1024m"`):** Each worker JVM runs in its own memory space—eliminating static singleton races across `EngineRegistry`, `CinematicRegistry`, `EngineTelemetry`, and Robolectric `RuntimeEnvironment`—while keeping Robolectric warm across classes within a fork.
- **CLI Override:** Override worker count on constrained or high-core CI runners via `-PcinemaEngineMaxParallelForks=<N>`.

### 3.2 Commands
- **Run the CinemaEngine verification suite in parallel:**
  ```bash
  gradle :app:testCinemaEngine
  ```
- **Force re-execution with a custom parallel worker count:**
  ```bash
  gradle :app:testCinemaEngine --rerun -PcinemaEngineMaxParallelForks=4
  ```
- **Run a single test class or method through the task:**
  ```bash
  gradle :app:testCinemaEngine --tests "com.example.engines.EngineControllerTest"
  gradle :app:testCinemaEngine --tests "com.example.engines.HiltEngineInjectionTest.testHiltMultibindsAllTwentyCinematicEngines"
  ```

### 3.3 Included Test Suites (15 Classes / 97 Unit Tests)

| Category | Test Classes | Test Count |
| :--- | :--- | :---: |
| **Hilt DI Injection** | `com.example.engines.HiltEngineInjectionTest` | 7 |
| **Core Engine Runtime** | `BaseEngineTest` (8), `EngineContractsTest` (4), `ProjectFactoryEnginesTest` (8), `ProjectFactoryEngineContractTest` (7) | 27 |
| **Registry & Orchestration** | `CinematicEngineRegistryTest` (12), `EngineControllerTest` (14) | 26 |
| **Telemetry & Alerting** | `EngineTelemetryTest` (4), `AlertingSystemTest` (3) | 7 |
| **Engine Diagnostics & State** | `EngineDiagnosticUnitTest` (4), `EnginePersistenceUnitTest` (5), `EngineStatusViewModelTest` (7), `FiveEnginesCompletionTest` (4) | 20 |
| **DI Provider Security** | `EncryptedSecretManagerTest` (5), `SecurityEncryptedSecretManagerTest` (5) | 10 |
| **Total** | **15 test classes** | **97** |

### 3.4 Maintaining `testCinemaEngine`
Because AGP creates `:app:testDebugUnitTest` during variant finalization, `:app:testCinemaEngine` inherits `testClassesDirs` and `classpath` inside `afterEvaluate` and depends on all debug unit-test compilation, Hilt KSP/Java compilation, ASM transform, and Robolectric config generation tasks.

When adding a new CinemaEngine unit test class:
1. Annotate Robolectric tests with `@Config(sdk = [34])`.
2. Add an `includeTestsMatching("com.example.engines.<NewTestClass>")` entry to `testCinemaEngineTask`'s `filter` block in `app/build.gradle.kts`.
3. Run `gradle :app:jacocoCinemaEngineReport` to verify both test execution and updated coverage metrics.

---

## 4. JaCoCo Test Coverage Setup & Usage

### 4.1 Gradle Configuration (`app/build.gradle.kts`)
1. **Plugin:** Built-in Gradle `jacoco` plugin is applied in `app/build.gradle.kts`.
2. **Robolectric + JDK 21 Instrumentation:** Every `Test` task configures:
   ```kotlin
   extensions.configure<JacocoTaskExtension> {
     isIncludeNoLocationClasses = true
     excludes = listOf("jdk.internal.*")
   }
   ```
   This prevents `ClassNotFoundException` / probe errors on JDK 21 internal classes while capturing Robolectric-instrumented classes without instrumenting debug APKs.
3. **AGP 9 Compiled Class Directories:**
   - Kotlin classes: `app/build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes`
   - Java classes: `app/build/intermediates/javac/debug/compileDebugJavaWithJavac/classes`
4. **Generated Code Exclusions:** Filters out Android `R`/`BuildConfig`/`Manifest`, Hilt/Dagger (`*_HiltModules*`, `Hilt_*`, `*_Factory*`, `*_MembersInjector*`, `*_Provide*Factory*`, `dagger/hilt/**`, `hilt_aggregated_deps/**`), Room (`*_Impl*`), Moshi (`*JsonAdapter*`), and Compose (`ComposableSingletons*`, `*$Lambda$*`).

### 4.2 Coverage Tasks & Output Paths

| Task | Command | Scope | Report Output Directory |
| :--- | :--- | :--- | :--- |
| **CinemaEngine Report** | `gradle :app:jacocoCinemaEngineReport` | Runs `:app:testCinemaEngine` and reports on `com/example/engines/**` (including `di/**`) | `app/build/reports/jacoco/jacocoCinemaEngineReport/` (`html/index.html`, `jacocoCinemaEngineReport.xml`, `jacocoCinemaEngineReport.csv`) |
| **Full Project Report** | `gradle :app:jacocoTestReport` | Depends on `:app:testDebugUnitTest` and reports on all app classes | `app/build/reports/jacoco/jacocoTestReport/` (`html/index.html`, `jacocoTestReport.xml`, `jacocoTestReport.csv`) |

### 4.3 Baseline CinemaEngine Coverage & Priority Gaps
Measured from `jacocoCinemaEngineReport.csv` after executing `:app:testCinemaEngine` (97/97 tests passing):

| Class (`com.example.engines`) | Line Coverage | Branch Coverage | Priority Notes |
| :--- | :---: | :---: | :--- |
| `CinemaEnginesModule` (`di`) | 100.0% (25/25) | 100.0% (4/4) | Fully verified via Hilt + DI tests |
| `ErrorHandlingBackendStub` | 100.0% (15/15) | 100.0% (2/2) | Fully verified |
| `EngineTelemetry` | 96.9% (94/97) | 70.6% (24/34) | Minor branch edge cases remaining |
| `BaseEngine` | 87.3% (117/134) | 73.1% (19/26) | 17 missed lines in error/reset paths |
| `ProviderBackedCinemaEngine` | 86.1% (99/115) | 53.5% (23/43) | 20 missed branches across dispatch outcomes |
| `AlertingSystem` | 84.6% (154/182) | 72.1% (49/68) | 28 missed lines in alert management flows |
| `EngineController` | 82.2% (263/320) | 52.8% (75/142) | 57 missed lines, 67 missed branches |
| `StandardCinemaEngine` | 75.0% (18/24) | 56.3% (9/16) | 7 missed branches |
| `EngineRegistry` | 68.8% (194/282) | 45.2% (66/146) | **High priority:** 88 missed lines, 80 missed branches |
| `ScopedEngineTelemetry` | 60.4% (29/48) | 0.0% (0/2) | 19 missed lines |
| `CinematicEngineType.Companion` | 25.0% (1/4) | 28.6% (4/14) | Lookup/fallback branches untested |
| `IndividualCinematicEngine` | 17.4% (4/23) | 0.0% (0/16) | **High priority:** 19 missed lines, 16 missed branches |
| `FirestoreModule`, `CinematicColorGradeModule`, `ScriptToCinemaModule` (`di`) | 0.0% | N/A | Not yet exercised by engine unit tests |

---

## 5. Known Constraints & Maintenance Checklist

### Known `@Config(sdk = [36])` UI/Control-Center Tests
Running unfiltered `:app:testDebugUnitTest` (or `:app:jacocoTestReport` without `--tests`) currently fails fast in offline environments on 7 UI/control-center Robolectric test classes that still specify `@Config(sdk = [36])`:
- `app/src/test/java/com/example/engines/EngineTelemetryDashboardScreenTest.kt`
- `app/src/test/java/com/example/CinemaEngineRegistryAndUiTest.kt`
- `app/src/test/java/com/example/LiveAiProviderControlCenterTest.kt`
- `app/src/test/java/com/example/ui/screens/CinematicDashboardTest.kt`
- `app/src/test/java/com/example/ui/screens/ProjectDashboardScreenTest.kt`
- `app/src/test/java/com/example/ui/screens/CinemaExportPresetsScreenTest.kt`
- `app/src/test/java/com/example/ui/components/ScriptToCinemaEditorComponentTest.kt`

`:app:testCinemaEngine` intentionally isolates CinemaEngine and DI verification from these UI tests until their `@Config` annotations are migrated to `sdk = [34]`.

### Maintenance Checklist Before Merging Engine Changes
1. Run `gradle :app:testCinemaEngine` and confirm all included suites pass.
2. Run `gradle :app:jacocoCinemaEngineReport` and review `app/build/reports/jacoco/jacocoCinemaEngineReport/html/index.html` or `.csv` to ensure new engine branches are covered.
3. Keep `compileSdk`, `targetSdk`, `minSdk`, and `signingConfigs` unchanged in `app/build.gradle.kts`.
4. Never use `signInAnonymously()` or hardcoded API secrets in tests; mock or inject credentials via `EncryptedSecretManager` / Robolectric test contexts.
