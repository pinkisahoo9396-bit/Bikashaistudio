# BIKASH AI STUDIO — CINEMAENGINE QUALITY GATE REPORT

- **Package ID:** `com.aistudio.bikashcinema.kmp`
- **Firebase Project:** `gen-lang-client-0423243904`
- **Cost Cap / Actual Spend:** `ZERO_COST_CAP = ₹0.00` | Actual: `₹0.00`
- **Preservation:** Modules 1–69 intact, Room Database v40 unmodified, genuine Mission 69 MP4 intact (`3,107,654 B`, SHA-256 `2a0272f04153d5d58d2b759e4d5da48d0d8786066620641957115c9a3d181ea4`), Mission 70 MP4 embedded.
- **Android Live Status:** **`LIVE_VERIFIED = 0`** (`mission_69_complete = false`) — JVM, Robolectric, JaCoCo, PITest, and benchmark tasks are NOT physical-device or emulator verification.

## 1. Gradle Configuration Verification (Phase A)
- **Git status:** `.git` directory is absent in this container (`not a git repository`).
- **Parallel execution confirmed:** `:app:testCinemaEngine` (`app/build.gradle.kts:297-345`) configures `maxParallelForks = (availableCores / 2).coerceIn(2, 4)` (`2` forks on this 4-core host) and includes 18 suites covering `com.example.engines`, Hilt DI (`HiltEngineInjectionTest`), and engine contracts (`EngineContractsTest`, `ProjectFactoryEngineContractTest`, `FiveEnginesCompletionTest`).
- **Benchmark baseline verified:** `docs/benchmarks/cinema-engine-benchmark-baseline.json` exists (`9` benchmarks).
- **Baseline APKs (pre-Phase F):** `app-debug.apk` (`60,892,172 B`, SHA-256 `2cbad79572da33883a0958a1d476c29491ace9d337b5da94a5d5d9d9cdb9`), `app-debug-androidTest.apk` (`961,478 B`, SHA-256 `173ff29b8f270cf3519798d00ea3d8bd7d20b62525fb3507a1ab789a53cb2740`).

## 2. Actual Task Execution Results (Phases B–F)
| Task | Status | Verified Result |
|---|---|---|
| `:app:testCinemaEngine` | `PASS` | **18 suites, 131 tests, 0 failures, 0 errors, 0 skipped** |
| `:app:jacocoCinemaEngineReport` | `PASS` | **Line: 83.51% (1858/2225)**, Branch: 60.69% (582/959), Instruction: 76.81% (9165/11932), Method: 63.86%, Class: 82.42% |
| `:app:generateCoverageBadge` | `PASS` | `docs/badges/cinema-engine-coverage.svg` (`83.5%`) |
| `:app:pitestCinemaEngine` | `PASS` | **Mutation score: 26% (349/1338 killed)**, Test strength: **48%**, No coverage: 615, Line coverage (mutated): 56% (1370/2449), 4242 test runs in 119s |
| `:app:benchmarkCinemaEngine` | `PASS` | **9/9 benchmarks passed** (`cinema-engine-benchmark.json`) |
| `:app:analyzeTestPerformance` | `PASS` | **0 critical regressions**, 0 budget failures, **5 improved**, 4 pass (threshold: `>10.0%` slowdown & `>=0.50 ms`) |
| `:app:generateBenchmarkTrendReport` | `PASS` | Aggregated 2 runs / 9 series (`cinema-engine-benchmark-trend.html`) |
| `:app:auditTestDependencies` | `NOT_FOUND` | Does not exist in `:app`; registered at root as `:auditTestDependencies` |
| `:auditTestDependencies` | `BLOCKED` | (1) Default parallel config-cache mode fails on configuration lock (`:app:debugAndroidTestCompileClasspath`); (2) `--no-configuration-cache --no-parallel --offline -PowaspAutoUpdate=false` fails with `NoDataException: Autoupdate is disabled and the database does not exist` (`NVD_API_KEY` unset, no cached NVD DB) |
| `:deleteStaleCIArtifacts -PdryRun=true` | `PASS` (dry-run only) | 0 stale files (>7d) of 241 scanned; live delete skipped |
| `:clearTestDependencyCaches -PdryRun=true` | `PASS` (live **SKIPPED**) | Unsafe: would delete 166.69 MB of offline Gradle caches (`org.robolectric` 157.37 MB, PITest, JaCoCo, JUnit) + `app/build/test-results` & `app/build/jacoco` |
| `:cleanDependencyCache -PdryRun=true` | `PASS` (live **SKIPPED**) | Would delete 401.68 MB (`intermediates`/`generated`); skipped to preserve build outputs |
| `:app:assembleDebug` | `PASS` | `app/build/outputs/apk/debug/app-debug.apk` (`60,910,951 B`, SHA-256 `32aa844d08919ae57f7d0744a2b41853a3df81f41e24afcb7d3c1a214aab1d01`) |

## 3. Benchmark Regression Summary (vs Baseline)
- **Improved (5):** `registry_concurrent_registration_and_lookup` (`-43.9%`), `controller_full_20_engine_pipeline_execution` (`-23.6%`), `controller_fifo_queue_batch_processing` (`-36.3%`), `telemetry_metric_logging_and_summary` (`-36.5%`), `alerting_threshold_evaluation_burst` (`-37.0%`).
- **Pass within noise floor (4):** `registry_full_20_engine_instantiation` (`+0.238 ms`), `registry_lookup_and_resolution_batch` (`+0.039 ms`), `registry_lifecycle_orchestration_cycle` (`+0.086 ms`), `controller_dashboard_and_health_snapshot` (`+0.016 ms`).

## 4. Final APK Integrity
- **Path:** `app/build/outputs/apk/debug/app-debug.apk`
- **Package ID:** `com.aistudio.bikashcinema.kmp` (`minSdk=24`, `targetSdk=36`)
- **Size / SHA-256:** `60,910,951 B` / `32aa844d08919ae57f7d0744a2b41853a3df81f41e24afcb7d3c1a214aab1d01` *(updated from baseline `60,892,172 B` because `syncDebugReadmeAndCoverageAssets` repackaged the refreshed JaCoCo coverage report/badge into assets; V2 signing cert `d5e5130c3bfe0fad904dfad73b444321a9c75ae33ca8d4408dbffa82d8ce5b97` still matches `app-debug-androidTest.apk`)*
- **Embedded Mission 69 MP4:** Exact SHA-256 match (`2a0272f04153d5d58d2b759e4d5da48d0d8786066620641957115c9a3d181ea4`).
- **Security Findings:** Not available locally (`:auditTestDependencies` blocked by missing offline NVD database; no CVEs fabricated).

## 5. Next Priority (Mission 69 Live Verification)
Continue prioritizing genuine Android playback and independent MediaStore Gallery export verification through GitHub Actions (`phase57-supreme-cloud-android-lab.yml`, default `ftl_test_mode=instrumentation`) on Firebase Test Lab Spark free quota (`billingEnabled == False`, keyless WIF secrets).
