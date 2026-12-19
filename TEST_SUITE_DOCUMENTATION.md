# Test Suite Documentation & Master Index

This document is the comprehensive index of all automated test suites in **Bikash AI Studio (ADYA Supreme Cinema Engine)**. It catalogs every test category across the repository (**61 Kotlin test classes / 343 `@Test` methods**, 1 shared Firestore test base class, and 1 Firebase Emulator rules suite), explains the purpose of each suite, and defines the recommended execution order from fast local feedback to full integration verification.

### Related Documentation
- [`README.md`](README.md) — Project overview, CI badge, and quickstart commands.
- [`TESTING_STRATEGY.md`](TESTING_STRATEGY.md) — Toolchain architecture, Hilt DI rules, `testCinemaEngine` parallel setup, and JaCoCo configuration.
- [`ENGINE_TEST_GUIDE.md`](ENGINE_TEST_GUIDE.md) — Step-by-step templates for adding new tests to `com.example.engines` and interpreting JaCoCo coverage reports.
- [`.github/workflows/ci.yml`](.github/workflows/ci.yml) — Automated CI workflow triggered on every push to `main`.

---

## 1. Recommended Execution Order (Pipeline Stages)

Execute test categories in progressive order of scope and runtime cost so contract or DI regressions fail fast before heavier integration suites run:

| Stage | Category | Scope & Purpose | Command | CI Automated |
| :---: | :--- | :--- | :--- | :---: |
| **1** | **Pure JVM Core & Editor Unit Tests** | Sub-second validation of engine contracts, registry/controller logic, LUTs, transitions, and export catalogs without booting Android/Robolectric. | `gradle :app:testDebugUnitTest --tests "com.example.engines.EngineContractsTest" --tests "com.example.editor.*"` | Via Stage 3 (engines) |
| **2** | **Hilt Dependency Injection Tests** | Verifies Dagger/Hilt multibindings for all 20 engines, `@Singleton` scoping, offline stubs, and `CinemaEnginesModule` secret providers. | `gradle :app:testDebugUnitTest --rerun --tests "com.example.engines.HiltEngineInjectionTest" --tests "com.example.EncryptedSecretManagerTest" --tests "com.example.security.SecurityEncryptedSecretManagerTest"` | Yes (Stage 3) |
| **3** | **`testCinemaEngine` Parallel Suite + JaCoCo** | Primary CinemaEngine verification gate (15 suites / 97 tests running across parallel JVM forks) followed by scoped JaCoCo HTML/XML/CSV coverage reporting. | `gradle :app:testCinemaEngine :app:jacocoCinemaEngineReport` | **Yes (`ci.yml` on `main`)** |
| **4** | **AI Services, Security, Workflow & Room Tests** | Validates Gemini/AI service adapters, API key sentinels, billing/credits, DAG workflow orchestration, and local Room DAO persistence. | `gradle :app:testDebugUnitTest --tests "com.example.ai.*" --tests "com.example.data.local.*"` | Manual / Pre-release |
| **5** | **End-to-End (E2E) Phase & Compose UI Tests** | Multi-engine studio workflows (`Phase10`–`Phase19`), security/navigation hardening, and Compose UI screen/component tests (`@Config(sdk = [34])`). | `gradle :app:testDebugUnitTest --tests "com.example.Phase19SupremeEditorAndRenderE2ETest"` | Manual / Pre-release |
| **6** | **Firestore Security Rules & Emulator Integration** | Zero-trust Firestore security rules and repository rule tests executed against the local Firebase Firestore Emulator. | `firebase emulators:exec --only firestore "node --test firestore.test.js"` | Manual / Rules changes |

> **Important:** Always run Gradle via `gradle <task>` (not `./gradlew`). Note that `app/build.gradle.kts` sets `failFast = true` and a 2-minute timeout per test task.

---

## 2. Category 1 — `testCinemaEngine` Parallel Verification Gate (15 Classes / 97 Tests)

Executed in parallel via `gradle :app:testCinemaEngine` (automatically scaled to 2–4 worker JVM forks via `maxParallelForks`, overridable with `-PcinemaEngineMaxParallelForks=<N>`). This suite is the authoritative CI gate in `.github/workflows/ci.yml` and feeds `:app:jacocoCinemaEngineReport`.

### 2.1 Hilt Dependency Injection Suite (1 Class / 7 Tests)
**Purpose:** Validates the real Dagger/Hilt production graph under `HiltTestApplication` (`@Config(sdk = [34])`), proving all 20 engines, singletons, provider adapters, and offline fail-fast stubs wire cleanly without simulated delays.

| Test Class | Tests | Runner / SDK | Primary Responsibility |
| :--- | :---: | :--- | :--- |
| `com.example.engines.HiltEngineInjectionTest` | 7 | Hilt + Robolectric (`sdk = 34`) | Multibinding of Engines 01–20, `@Singleton` `EngineRegistry`/`EngineController`/`EngineTelemetry`, lifecycle orchestration, `CinemaEngineProviderInterface` status honesty, `ErrorHandlingBackendStub`, `EngineState.ApiNotConfigured`, and `NotImplementedError` strict stubs. |

### 2.2 Core Engine Runtime, Contracts & Factory Tests (4 Classes / 27 Tests)
**Purpose:** Guarantees uniform `ProjectFactory`, `BaseEngine`, and domain contract (`Scripting`, `CharacterWorld`, `MotionAndVisual`, `Audio`, `Rendering`) state transitions and error trapping.

| Test Class | Tests | Runner / SDK | Primary Responsibility |
| :--- | :---: | :--- | :--- |
| `com.example.engines.BaseEngineTest` | 8 | Robolectric (`sdk = 34`) | `BaseEngine` init/task success & error trapping, state resets, and execution logs. |
| `com.example.engines.EngineContractsTest` | 4 | Pure JVM | Domain mapping across all 20 engines, uniform lifecycle states, blank-task rejection. |
| `com.example.engines.ProjectFactoryEnginesTest` | 8 | Pure JVM | Factory instantiation of 20 distinct engines, invalid index rejection, reflection contract parity. |
| `com.example.ProjectFactoryEngineContractTest` | 7 | Robolectric (`sdk = 34`) | `ProjectFactory` lifecycle state machine (uninitialized, ready, completed, error, disposed). |

### 2.3 Registry, Controller, Telemetry & Alerting Tests (4 Classes / 33 Tests)
**Purpose:** Verifies pipeline orchestration across all 20 engines, batch queueing, latency/memory telemetry collection, and threshold breach alerting.

| Test Class | Tests | Runner / SDK | Primary Responsibility |
| :--- | :---: | :--- | :--- |
| `com.example.engines.CinematicEngineRegistryTest` | 12 | Pure JVM | Singleton registry, lookup by number/name/type/phase, dynamic overrides, pipeline order. |
| `com.example.engines.EngineControllerTest` | 14 | Pure JVM | Studio-wide and routed task execution, pause/resume/stop, queue batching, health snapshots. |
| `com.example.engines.EngineTelemetryTest` | 4 | Pure JVM | Scoped telemetry handles, lifecycle event logging, execution time/memory capture, reset. |
| `com.example.engines.AlertingSystemTest` | 3 | Pure JVM | Latency/memory threshold breaches, warning/critical escalation, acknowledge/dismiss flows. |

### 2.4 Engine Diagnostics, Persistence & ViewModel State Tests (4 Classes / 20 Tests)
**Purpose:** Covers 20-engine readiness auditing, Room/Firestore project model mappings, status dashboard filtering, and cross-studio handoffs.

| Test Class | Tests | Runner / SDK | Primary Responsibility |
| :--- | :---: | :--- | :--- |
| `com.example.EngineDiagnosticUnitTest` | 4 | Robolectric (`sdk = 34`) | 20-engine audit completeness, health calculation, honest `NOT_IMPLEMENTED` markers. |
| `com.example.EnginePersistenceUnitTest` | 5 | Pure JVM | Unsynced defaults, Firestore conversion, `EngineProjectStateEntity` schema integrity. |
| `com.example.EngineStatusViewModelTest` | 7 | Robolectric (`sdk = 34`) | Search/status filtering, expandable engine rows, live execution state tracking. |
| `com.example.FiveEnginesCompletionTest` | 4 | Robolectric (`sdk = 34`) | Cinematography shot locks, tab handoffs, lip-sync QC callbacks, honest local muxer failures. |

### 2.5 DI Secret-Provider Security Tests (2 Classes / 10 Tests)
**Purpose:** Verifies `CinemaEnginesModule.provideSecurityEncryptedSecretManager` singleton delivery and encrypted-at-rest API key storage without plaintext leaks.

| Test Class | Tests | Runner / SDK | Primary Responsibility |
| :--- | :---: | :--- | :--- |
| `com.example.EncryptedSecretManagerTest` | 5 | Robolectric (`sdk = 34`) | Encrypted preferences storage, legacy migration, and `CinemaEnginesModule` singleton check. |
| `com.example.security.SecurityEncryptedSecretManagerTest` | 5 | Robolectric (`sdk = 34`) | Encrypt/decrypt round-trips, blank/token guards, and `CinemaEnginesModule` singleton check. |

---

## 3. Category 2 — Editor, Export & AI Service Unit Tests (9 Classes / 45 Tests)

**Purpose:** Verifies KineMaster Pro editor tools (LUTs, transitions, export presets), video rendering pipelines, Gemini AI service wrappers, and API key sentinel protections.

| Test Class | Tests | Runner / SDK | Primary Responsibility |
| :--- | :---: | :--- | :--- |
| `com.example.editor.CinematicLutLibraryTest` | 6 | Pure JVM | 12 cinematic LUT catalog integrity, color matrix blending, intensity/temperature math. |
| `com.example.editor.CinematicTransitionLibraryTest` | 7 | Pure JVM | 14 custom cinematic transitions, easing curves, category/search filtering, seam validation. |
| `com.example.editor.KineMasterExportPresetCatalogTest` | 5 | Pure JVM | 4K/1080p/social export preset defaults, bitrate calculations, custom profile building. |
| `com.example.VideoExportUnitTest` | 7 | Pure JVM | Video export service pipeline configuration, validation, and output state handling. |
| `com.example.Phase5EditorUnitTest` | 6 | Pure JVM | Multi-track timeline operations, clip editing, and post-production state rules. |
| `com.example.ai.AiCinematicColorGradeEngineTest` | 3 | Robolectric (`sdk = 34`) | AI cinematic frame grading engine parsing and preset application. |
| `com.example.ai.ScriptToCinemaServiceTest` | 4 | Robolectric (`sdk = 34`) | Screenplay generation service request/response handling and error mapping. |
| `com.example.ai.security.ApiKeySentinelVideoEngineTest` | 6 | Robolectric (`sdk = 34`) | API key sentinel enforcement preventing unconfigured/leaked video engine calls. |
| `com.example.ExampleUnitTest` | 1 | Pure JVM | Baseline JUnit 4 sanity check. |

---

## 4. Category 3 — Feature, Security, Billing & Workflow Unit Tests (9 Classes / 49 Tests)

**Purpose:** Tests studio-level orchestration, subscription/credit accounting, multi-agent routing, autonomous healing, secret vaults, and production ViewModels.

| Test Class | Tests | Runner / SDK | Primary Responsibility |
| :--- | :---: | :--- | :--- |
| `com.example.Phase2EnginesUnitTest` | 5 | Pure JVM | Early pipeline engine contract & workflow unit coverage. |
| `com.example.Phase3EnginesUnitTest` | 4 | Pure JVM | Intermediate engine pipeline and data transformation checks. |
| `com.example.Phase7SubscriptionCreditTest` | 7 | Robolectric (`sdk = 34`) | Credit balances, tier quotas, and deduction/refund invariants. |
| `com.example.Phase8MultiAgentCinemaIntelligenceTest` | 6 | Robolectric (`sdk = 34`) | Multi-agent director coordination and task routing rules. |
| `com.example.ApiUsageTrackerTest` | 7 | Pure JVM | Per-provider API call accounting, latency tracking, and usage summaries. |
| `com.example.AutonomousHealingAndStudioEngineTest` | 3 | Robolectric (`sdk = 34`) | Fault detection, autonomous recovery triggers, and studio adapter resilience. |
| `com.example.ProductionViewModelTest` | 7 | Robolectric (`sdk = 34`) | Production Control Center ViewModel state flows and user intents. |
| `com.example.SecureSecretManagerTest` | 7 | Robolectric (`sdk = 34`) | Secret storage encryption, key clearing, and vault isolation. |
| `com.example.WorkflowManagerUnitTest` | 3 | Robolectric (`sdk = 34`) | Persistent DAG workflow step transitions and provider registry integration. |

---

## 5. Category 4 — Local Persistence (Room) & Firestore Integration Tests (5 Kotlin Files + `firestore.test.js` / 22 Kotlin Tests)

**Purpose:** Validates on-device Room SQLite persistence and zero-trust Cloud Firestore security rules & repository boundaries.

| File / Test Class | Tests | Runtime Dependency | Primary Responsibility |
| :--- | :---: | :--- | :--- |
| `com.example.data.local.MovieProductionDataDaoTest` | 3 | Robolectric (`sdk = 34`) + In-Memory Room | Room DAO insert, query, update, and project retrieval integrity. |
| `com.example.base.FirestoreEmulatorTestBase` | — | Shared Base Class | Configures local Firestore Emulator connection and test auth contexts for rule tests. |
| `com.example.data.repository.ExportPresetRepositoryRuleTest` | 6 | Firebase Firestore Emulator | Owner-scoped CRUD and access-denial checks for export presets. |
| `com.example.data.repository.ProjectRepositoryRuleTest` | 6 | Firebase Firestore Emulator | Owner-scoped CRUD and schema validation for cinematic projects. |
| `com.example.data.repository.ScriptDraftRepositoryRuleTest` | 7 | Firebase Firestore Emulator | Owner-scoped CRUD and validation for AI screenplay drafts. |
| `firestore.test.js` (repo root) | JS Suite | Firebase Emulator + Node (`node --test`) | Direct verification of `firestore.rules` allow/deny matrices via `@firebase/rules-unit-testing`. |

---

## 6. Category 5 — End-to-End (E2E) Phase & Production Hardening Integration Tests (12 Classes / 85 Tests)

**Purpose:** Exercises full vertical slices across ViewModels, engines, persistence, navigation, and Compose UI for each production phase. All suites run on Robolectric `sdk = 34`.

| Test Class | Tests | Runner / SDK | Primary Responsibility |
| :--- | :---: | :--- | :--- |
| `com.example.Phase10AutonomousDirectorE2ETest` | 6 | Robolectric (`sdk = 34`) | Autonomous AI Film Director DAG execution and checkpointing. |
| `com.example.Phase11CinemaIntelligenceE2ETest` | 8 | Robolectric (`sdk = 34`) | Creative Control Room, shot regeneration, and review loop. |
| `com.example.Phase12MasterEcosystemE2ETest` | 13 | Robolectric (`sdk = 34`) | Master Control Ecosystem across 20 engines, providers, jobs, and credits. |
| `com.example.Phase13VisualProductionE2ETest` | 7 | Robolectric (`sdk = 34`) | Visual Production Studio realism, cinematography, and QC flows. |
| `com.example.Phase14CharacterConsistencyE2ETest` | 3 | Robolectric (`sdk = 34`) | Character DNA Hub multi-angle references, identity locks, and timeline sync. |
| `com.example.Phase15StoryToMovieE2ETest` | 4 | Robolectric (`sdk = 34`) | 16-step one-input Story-to-Movie pipeline and honest export status. |
| `com.example.Phase16VoiceAndLipSyncE2ETest` | 3 | Robolectric (`sdk = 34`) | Voice DNA, consent cloning gates, acting direction, and audio QC. |
| `com.example.Phase17MusicAndAudioE2ETest` | 3 | Robolectric (`sdk = 34`) | AI score, BGM/SFX layering, and 8-track mixing studio flow. |
| `com.example.Phase18VfxControlRoomE2ETest` | 3 | Robolectric (`sdk = 34`) | Supreme VFX Control Room FX library, CGI compositor, and render QC. |
| `com.example.Phase19SupremeEditorAndRenderE2ETest` | 4 | Robolectric (`sdk = 34`) | Supreme Post-Production Studio editor, color grading, audio/subs, and adaptive tablet layout. |
| `com.example.ProductionHardeningSecurityNavigationRenderTest` | 6 | Robolectric (`sdk = 34`) | Security hardening, navigation backstack integrity, and render safeguards. |
| `com.example.ExampleRobolectricTest` | 25 | Robolectric | Broad application-level Compose UI and studio repository integration coverage. |

---

## 7. Category 6 — Compose UI Screen & Component Tests (12 Classes / 45 Tests)

**Purpose:** Verifies Compose UI rendering, `testTag` interactivity, search/filter interactions, and visual state wiring for individual screens and reusable components.

### 7.1 SDK 34 Ready UI Tests (5 Classes / 16 Tests)
| Test Class | Tests | Runner / SDK | Primary Responsibility |
| :--- | :---: | :--- | :--- |
| `com.example.ui.screens.AiCinematicColorGradeScreenTest` | 2 | Robolectric (`sdk = 34`) | AI Frame Color Grader screen controls and preview comparison. |
| `com.example.ui.screens.CharacterDnaStudioScreenTest` | 3 | Robolectric (`sdk = 34`) | Character DNA Studio auth gate, profile creation, and lock badges. |
| `com.example.ui.screens.ProjectGalleryScreenTest` | 3 | Robolectric (`sdk = 34`) | Room Project Gallery search, genre filtering, and resume sheet. |
| `com.example.ui.screens.ScriptToCinemaScreenTest` | 5 | Robolectric (`sdk = 34`) | Script-to-Cinema AI screenplay generation and draft promotion UI. |
| `com.example.ui.components.SensorMotionEngineComponentTest` | 3 | Robolectric (`sdk = 34`) | 6-DoF sensor capture, calibration, and handheld simulator controls. |

### 7.2 UI & Control-Center Tests Pending `@Config(sdk = [34])` Migration (7 Classes / 29 Tests)
These suites currently declare `@Config(sdk = [36])`, which triggers an offline `MavenArtifactFetcher` `IOException` in containerized environments and causes unfiltered `:app:testDebugUnitTest` / `:app:jacocoTestReport` runs to abort due to `failFast = true`. They are intentionally excluded from `:app:testCinemaEngine` until migrated to `@Config(sdk = [34])`:

| Test Class | Tests | Current SDK Config | Primary Responsibility |
| :--- | :---: | :---: | :--- |
| `com.example.engines.EngineTelemetryDashboardScreenTest` | 3 | `sdk = [36]` | Engine Telemetry Dashboard charts and sweep triggers. |
| `com.example.CinemaEngineRegistryAndUiTest` | 5 | `sdk = [36]` | 20-Engine readiness registry UI integration. |
| `com.example.LiveAiProviderControlCenterTest` | 6 | `sdk = [36]` | Live AI Provider Control Center credential/connection probing. |
| `com.example.ui.screens.CinematicDashboardTest` | 4 | `sdk = [36]` | 20-Engine Cinematic Dashboard grid, connectivity dots, search, and favorites. |
| `com.example.ui.screens.ProjectDashboardScreenTest` | 3 | `sdk = [36]` | Firestore Project Dashboard listing and creation flow. |
| `com.example.ui.screens.CinemaExportPresetsScreenTest` | 4 | `sdk = [36]` | Cinema Export Presets Firestore screen CRUD controls. |
| `com.example.ui.components.ScriptToCinemaEditorComponentTest` | 4 | `sdk = [36]` | Fountain film script write/preview editor and auto-save indicator. |

---

## 8. Inventory Totals

| Category | Kotlin Test Classes | `@Test` Methods | Execution Status in Local/CI Environment |
| :--- | :---: | :---: | :--- |
| **1. `testCinemaEngine` (incl. Hilt DI & DI Security)** | 15 | 97 | **Verified Passing (Parallel CI Gate)** |
| **2. Editor, Export & AI Services** | 9 | 45 | SDK 34 / Pure JVM Ready |
| **3. Feature, Security, Billing & Workflows** | 9 | 49 | SDK 34 / Pure JVM Ready |
| **4. Room DAO & Firestore Rule Tests** | 4 *(+1 base, +`firestore.test.js`)* | 22 *(Kotlin)* | Room Ready; Firestore requires Emulator |
| **5. Phase E2E & Production Hardening** | 12 | 85 | SDK 34 Ready |
| **6a. Compose UI (SDK 34)** | 5 | 16 | SDK 34 Ready |
| **6b. Compose UI / Control Center (SDK 36)** | 7 | 29 | Blocked offline until migrated to `sdk = [34]` |
| **Total** | **61** *(62 Kotlin files + `firestore.test.js`)* | **343** | **97/97 gated on every `main` push** |
