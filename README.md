# Bikash AI Studio — ADYA Supreme Cinema Engine

[![CinemaEngine CI](https://github.com/<OWNER>/<REPO>/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/<OWNER>/<REPO>/actions/workflows/ci.yml)
[![CinemaEngine Line Coverage](docs/badges/cinema-engine-coverage.svg)](ENGINE_TEST_GUIDE.md)

> **Badge Setup:** Replace `<OWNER>/<REPO>` in the CI badge URL above with your GitHub organization/username and repository name to render live build status from [`.github/workflows/ci.yml`](.github/workflows/ci.yml). Regenerate the local coverage badge at any time with `gradle :app:generateCoverageBadge`.

An Android AI film production suite built with Kotlin, Jetpack Compose (Material 3), Dagger Hilt, Room, Cloud Firestore, and Firebase AI Logic.

---

## Key Capabilities

- **Cinematic Dashboard (20 Production Engines):** Card-based production hub with real-time connectivity status indicators, instant search, and starred favorite filtering across Engines 01–20.
- **KineMaster Pro Video Editor:** Multi-track timeline featuring a custom cinematic transitions library, an Export Presets panel (4K, 1080p, social media formats, and Firestore-backed custom profiles), and a Color Grading tab with 12 cinematic LUTs.
- **Script-to-Cinema & Character DNA:** Multi-act screenplay architecture, shot breakdowns, cross-scene visual identity locks, and 6-DoF sensor motion capture.
- **Engine Telemetry & Alerting:** Live latency and memory diagnostics across all 20 engines with Hilt-injected registry and controller orchestration.

---

## Toolchain & Requirements

- **Android Gradle Plugin:** `9.1.1` (built-in Kotlin `2.2.10`)
- **Gradle:** `9.3.1`
- **JDK:** `21` (Temurin)
- **Android SDK:** `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1`

---

## Testing & Code Coverage

Unit testing, Hilt DI verification, parallel test execution, and JaCoCo coverage setup are documented in full in [`TESTING_STRATEGY.md`](TESTING_STRATEGY.md).

### Common Gradle Commands

```bash
# Run the CinemaEngine, Hilt DI, and engine contract suites in parallel
gradle :app:testCinemaEngine

# Run CinemaEngine tests and generate HTML/XML/CSV JaCoCo coverage reports
gradle :app:jacocoCinemaEngineReport

# Extract total line coverage from the JaCoCo HTML report and generate the README SVG badge
gradle :app:generateCoverageBadge

# Run PITest mutation testing on com.example.engines (generates HTML/XML/CSV reports)
gradle :app:pitestCinemaEngine

# Run CinemaEngine performance benchmarks and output JSON artifact for CI tracking
gradle :app:benchmarkCinemaEngine

# Compare cinema-engine-benchmark.json against docs/benchmarks/cinema-engine-benchmark-baseline.json (fails on >10% slowdown)
gradle :app:analyzeTestPerformance

# Aggregate historical cinema-engine-benchmark.json artifacts and generate an interactive D3.js performance trend chart
gradle :app:generateBenchmarkTrendReport

# Identify and delete stale files in build/reports older than 7 days (supports -PstaleArtifactMaxAgeDays=<N> and -PdryRun=true)
gradle deleteStaleCIArtifacts

# Clean stale test, coverage, PITest, and benchmark artifacts from build/reports
gradle cleanCIArtifacts

# Clear Gradle caches for test-related dependencies (supports -PdryRun=true)
gradle clearTestDependencyCaches

# Clean app/build/intermediates and app/build/generated for CI build purity (supports -PdryRun=true)
gradle cleanDependencyCache

# Audit test-related dependencies for known CVEs via OWASP Dependency-Check
gradle auditTestDependencies

# Build the debug APK
gradle :app:assembleDebug
```

### Continuous Integration

Every push to `main`, pull request targeting `main`, and manual `workflow_dispatch` run triggers [`.github/workflows/ci.yml`](.github/workflows/ci.yml), which:
1. Provisions Temurin JDK 21 and Gradle 9.3.1 with `actions/cache@v4` caching for `~/.gradle/caches` and `~/.gradle/wrapper`, then runs `deleteStaleCIArtifacts` (>7 days), `cleanCIArtifacts`, `clearTestDependencyCaches`, and `cleanDependencyCache` (`app/build/intermediates` and `app/build/generated`) as pre-build steps to prune stale reports and guarantee build purity before testing.
2. Runs `:app:testCinemaEngine` in parallel, generates `:app:jacocoCinemaEngineReport`, builds the SVG badge via `:app:generateCoverageBadge`, runs `:app:benchmarkCinemaEngine` performance benchmarks, enforces the `:app:analyzeTestPerformance` >10% regression gate, downloads prior `cinema-engine-benchmark-json` CI artifacts to render the interactive D3.js trend chart via `:app:generateBenchmarkTrendReport`, and executes `:app:pitestCinemaEngine` mutation testing.
3. Runs a parallel `audit-test-dependencies` job executing `gradle deleteStaleCIArtifacts` and `gradle auditTestDependencies` (OWASP Dependency-Check scoped to test-related configurations; configure optional `NVD_API_KEY` repository secret for faster NVD API updates), uploads the HTML/JSON/SARIF reports as the `owasp-dependency-check-report` artifact (90 days), and publishes a vulnerability breakdown to the workflow job summary.
4. Archives JUnit test reports, JaCoCo HTML/XML/CSV coverage reports, the `cinema-engine-coverage.svg` badge, PITest HTML/XML/CSV mutation reports (30 days), `cinema-engine-benchmark.json` (90 days), `cinema-engine-performance-analysis.json` (90 days), and the interactive D3.js `cinema-engine-benchmark-trend-report` (HTML + aggregated JSON, 90 days) as GitHub Actions artifacts.
5. Posts or updates pull request comments displaying:
   - The live CinemaEngine line coverage badge, artifact links, and generated `cinema-engine-coverage.svg` markup.
   - A performance benchmark summary table parsed from `cinema-engine-benchmark.json`, comparing mean latency against the latest base branch baseline artifact to flag regressions.
6. Sends failure notifications via Slack and/or email whenever `testCinemaEngine` or `pitestCinemaEngine` fails:
   - **Slack:** Configure the `SLACK_WEBHOOK_URL` repository secret.
   - **Email (SMTP):** Configure `SMTP_SERVER`, `SMTP_USERNAME`, `SMTP_PASSWORD`, and `ALERT_EMAIL_TO` (plus optional `SMTP_PORT` defaulting to `465`, and `ALERT_EMAIL_FROM`).
