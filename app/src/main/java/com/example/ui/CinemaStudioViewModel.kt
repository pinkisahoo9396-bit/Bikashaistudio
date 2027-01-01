package com.example.ui

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthManager
import com.example.data.CinemaStudioRepository
import com.example.data.local.EngineProjectStateEntity
import com.example.ai.*
import com.example.ai.providers.*
import com.example.media.render.*
import com.example.data.local.*
import com.example.data.models.*
import com.example.data.firestore.FirestoreCharacterDnaProfile
import com.example.data.firestore.FirestoreExportPreset
import com.example.data.firestore.FirestoreMovieProject
import com.example.data.firestore.FirestoreScriptDraft
import com.example.data.repository.CharacterDnaRepository
import com.example.data.repository.EngineProjectSyncRepository
import com.example.data.repository.ExportPresetRepository
import com.example.data.repository.MovieProductionDataRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.ScriptDraftRepository
import com.example.data.repository.SyncState
import com.example.data.repository.WorldBuildingRepository
import com.example.sensors.MotionSensorManager
import com.example.sensors.SensorHardwareCapabilities
import com.example.sensors.SensorMotionConfigCodec
import com.example.sensors.SensorMotionKeyframe
import com.example.sensors.SensorMotionProjectConfig
import com.example.ui.components.ScriptAutoSaveState
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.example.editor.*
import com.example.model.*
import com.example.diagnostic.*
import com.example.engines.EngineController
import com.example.engines.EngineRegistry
import com.example.workflow.*
import com.example.intelligence2.*
import com.example.ecosystem.*
import com.example.production13.*
import com.example.character14.*
import com.example.automation15.*
import com.example.voice16.*
import com.example.music17.*
import com.example.vfx18.*
import com.example.editor19.*
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject

enum class AppScreen(val title: String, val iconRes: String) {
    DASHBOARD("Studio Dashboard", "dashboard"),
    SUPREME_ENGINES("Supreme Cinema Engine", "hub"),
    ONE_CLICK_STUDIO("1-Click Movie Studio", "auto_awesome_motion"),
    PRODUCTION_MANAGER("Production Manager", "precision_manufacturing"),
    AI_STUDIO("AI Movie Director", "auto_awesome"),
    EDITOR("Professional Film Editor", "movie_filter"),
    TIMELINE_EDITOR("Multi-Track Timeline Editor", "view_timeline"),
    COMMAND_CENTER("AI Command Center", "analytics"),
    AI_MODELS_HUB("AI Models Hub", "integration_instructions"),
    CHARACTERS("Character DNA & Swap", "face"),
    MY_PROJECTS("My Film Projects", "video_library"),
    CENSOR("Censor Certificate", "verified"),
    DISTRIBUTION("PaAbStream & Publish", "publish"),
    SHIELD("Sensor & Self-Heal", "security"),

    // Phase 2 Dedicated Engines
    STORY_GENERATOR("AI Story Intelligence", "auto_stories"),
    SCREENPLAY_EDITOR("Screenplay Engine", "description"),
    DIALOGUE_STUDIO("Hindi Dialogue Studio", "forum"),
    CHARACTER_DNA_STUDIO("Character DNA Studio", "fingerprint"),
    STORYBOARD_STUDIO("Storyboard Studio", "photo_library"),

    // Phase 3 Dedicated AI Image & Video Studio Workspaces
    IMAGE_STUDIO("AI Image Studio", "image"),
    VIDEO_STUDIO("AI Video Studio", "movie_creation"),
    MODEL_SELECTION("Model Selection", "hub"),
    PROVIDER_CONFIGURATION("Provider Configuration", "settings"),
    GENERATION_QUEUE("Generation Queue", "schedule"),
    GENERATION_HISTORY("Generation History", "history"),
    SCENE_GENERATION_WORKSPACE("Scene Workspace", "theaters"),
    GENERATED_ASSETS_GALLERY("Asset Gallery", "photo_library"),
    DIAGNOSTIC_REPORT("Engine Diagnostics", "analytics"),
    PRODUCTION_DASHBOARD("Production Dashboard", "speed"),
    API_DASHBOARD("API Usage Telemetry", "bar_chart"),

    // Phase 7 Production Launch, Auth & Subscriptions
    ONBOARDING("Onboarding", "auto_awesome_motion"),
    AUTH("Account & Sign In", "lock"),
    USER_DASHBOARD("User Profile & Tiers", "account_circle"),
    SUBSCRIPTION("Subscriptions & Credits", "stars"),
    ADMIN_DASHBOARD("Admin Console", "admin_panel_settings"),
    PRIVACY_TERMS("Privacy & Legal", "privacy_tip"),
    ABOUT_APP("About Cinema Studio", "info"),

    // Phase 8 Supreme Cinema AI Intelligence & Orchestration Console
    AI_DIRECTOR_CONSOLE("Supreme Director Console", "auto_awesome"),

    // API Key Sentinel & Auto-Detect Direct Video Generation System Engine
    API_KEY_SENTINEL_VIDEO("Key Guardian & Direct Video", "vpn_key"),

    // Engine Telemetry & Real-Time Performance Dashboard
    ENGINE_TELEMETRY("Engine Telemetry", "monitoring"),

    // Cinema Export Presets Configuration (Cloud Firestore)
    EXPORT_PRESETS("Export Presets", "tune"),

    // Recent Cinematic Projects Dashboard (Cloud Firestore)
    PROJECT_DASHBOARD("Project Dashboard", "folder_special"),

    // Gemini Script-to-Cinema Screenplay Architect (Firebase AI Logic + Firestore Drafts)
    SCRIPT_TO_CINEMA("Script-to-Cinema", "auto_stories"),

    // Phase 10 Supreme Autonomous AI Film Director & Production Control Center
    PRODUCTION_CONTROL_CENTER("Control Center", "precision_manufacturing"),

    // Phase 11 Director's Creative Control Room (Intelligence 2.0)
    CREATIVE_CONTROL_ROOM("Creative Control Room", "auto_fix_high"),

    // Phase 12 Adya Supreme Cinema Master Control & Global Production Ecosystem
    MASTER_CONTROL_ECOSYSTEM("Master Control Ecosystem", "hub"),

    // Phase 12 20-Engine Readiness Registry
    CINEMA_ENGINE_REGISTRY("20-Engine Registry", "verified"),

    // Phase 13 Adya Supreme Cinema 4K Visual Production & Realism Studio
    VISUAL_PRODUCTION_STUDIO("Visual Production Studio", "movie_creation"),

    // Phase 14 Supreme Character DNA & Multi-Scene Consistency Hub
    CHARACTER_CONSISTENCY_HUB("Character DNA Hub", "fingerprint"),

    // Phase 15 Supreme Story-to-Full-Movie Automation Engine
    STORY_TO_MOVIE_STUDIO("Story-to-Movie Studio", "theaters"),

    // Phase 16 Supreme AI Acting, Dialogue, Voice & Lip-Sync Engine
    VOICE_LIPSYNC_CONTROL_ROOM("Voice & Lip-Sync Studio", "record_voice_over"),

    // Phase 17 Supreme AI Music Composer, Sound Design & Cinematic Audio Engine
    MUSIC_SOUND_STUDIO("Music & Sound Studio", "library_music"),

    // Phase 18 Supreme VFX, CGI, Special Effects & Cinematic Visual Effects Engine
    VFX_CONTROL_ROOM("Supreme VFX Control Room", "blur_on"),

    // Phase 19 Supreme Automatic Film Editor, AI Director & Post-Production Studio
    POST_PRODUCTION_STUDIO("Post-Production Studio", "movie_filter"),

    // Dedicated World Building Engine Workspace (Engine 07)
    ENGINE_07_WORLD_BUILDING("World Building Studio", "public"),

    // AI Cinematic Color Grade Engine (Gemini Vision Frame Analysis)
    AI_COLOR_GRADE("AI Color Grade", "palette"),

    // Room-Backed Cinematic Project Gallery UI
    PROJECT_GALLERY("Project Gallery", "photo_library"),

    // Pre-Defined Cinematic Project Template Gallery
    TEMPLATE_GALLERY("Template Gallery", "dashboard_customize"),

    // Phase 23: Real AI Video Generation Engine Control Center
    PHASE23_VIDEO_ENGINE("Real Video Engine", "movie_creation"),

    // Phase 24: Supreme AI Voice, Music, Sound Design & Lip-Sync Engine
    PHASE24_AUDIO_ENGINE("Supreme Audio Engine", "record_voice_over"),

    // Phase 25: Supreme One-Click Full Movie Production Orchestrator
    PHASE25_MOVIE_ORCHESTRATOR("One-Click Orchestrator", "movie_creation"),

    // Phases 26–28: Global AI Technology Partnership Center, Autonomous Agent & Architecture Monitor
    GLOBAL_PARTNERSHIP_CENTER("Global Partnerships", "public"),

    // Phase 29: Autonomous Global Marketing, Customer Acquisition & Revenue Generation Engine
    MARKETING_REVENUE_CENTER("Marketing & Revenue", "campaign"),

    // Phases 32–33: BIKASH AI CEO – Supreme Command Center & Autonomous Company OS
    AI_CEO_COMMAND_CENTER("AI CEO Command", "auto_awesome"),

    // Phase 34: Real-World Integration & Autonomous Operations Engine
    REAL_WORLD_OPERATIONS_CENTER("Real-World Ops", "hub"),

    // Phase 35: Supreme Mayavi Cinema Intelligence & Autonomous Multi-Agent Production Ecosystem
    MAYAVI_CINEMA_ECOSYSTEM("Mayavi Cinema AI", "movie_creation"),

    // Phase 36: Supreme Self-Evolving AI Intelligence & Autonomous Software Development Engine
    SELF_EVOLVING_INTELLIGENCE("Self-Evolving AI", "build"),

    // Phase 38: Mayavi Supreme Digital Intelligence (Global AI Research, Ethical Security & Clean-Room Innovation)
    MAYAVI_DIGITAL_INTELLIGENCE("Mayavi Digital Intel", "public"),

    // Phase 39: Supreme Autonomous World-Class Movie Production System (Digital Hollywood + Bollywood Studio)
    SUPREME_MOVIE_STUDIO("Supreme Film Studio", "movie_creation"),

    // Phase 40: PAABXSTREEM – Global Autonomous AI OTT Streaming & Entertainment Network
    PAABXSTREEM_OTT("PAABXSTREEM OTT", "live_tv"),

    // Phase 41: BIKASH AI STUDIO – Global Autonomous Entertainment Empire Operating System
    EMPIRE_OS("Empire OS", "public"),

    // Phase 42: BIKASH AI STUDIO – Supreme Autonomous AI CEO & Self-Managing Global Filmmaking System
    SUPREME_AI_CEO("Supreme AI CEO", "auto_awesome"),

    // Phase 43: PAABXSTREEM – Supreme Autonomous Global Serial Television Network
    SERIAL_TV_NETWORK("Serial TV Network", "live_tv"),

    // Phase 45: Supreme Autonomous Free GPU Discovery, Cloud Grants & Zero-Cost Infrastructure Engine
    GPU_GRANTS_CENTER("Free GPU & Grants", "memory"),

    // Phases 46–47: Supreme AI Finance CEO, Payment Collection & Bank Settlement System
    FINANCE_CEO_CENTER("Finance CEO", "account_balance"),

    // Phase 48: One-Click Supreme Autonomous AI Company Brain
    AI_COMPANY_BRAIN("AI Company Brain", "hub"),

    // Phase 49: World Class Global Premiere, Big-Screen Distribution & Autonomous Worldwide OTT Promotion Engine
    GLOBAL_PREMIERE_CENTER("Global Premiere & TV", "public"),

    // Phase 50: Supreme Autonomous Global Infrastructure, Technology Development & Resource Acquisition Engine
    GLOBAL_INFRA_CENTER("Global Infra & Tech", "dns"),

    // Phase 51: Supreme Legal Intelligence, Mayavi AI Creative Transformation & Full-Body Character Reconstruction Engine
    LEGAL_MAYAVI_STUDIO("Legal & Mayavi AI", "gavel"),

    // Phase 52: Zero-Cost Supreme Genius Autonomous Resource Discovery, Technology Innovation & Self-Managing AI System
    ZERO_COST_GENIUS("Zero-Cost Genius", "bolt"),

    // Phase 54.3: Supreme Autonomous Multi-Device Testing, Device Farm & QA Engine
    AUTONOMOUS_QA_CENTER("Autonomous QA", "devices"),

    // Phase 55: Supreme Mayavi Autonomous World-Class Testing, Live Monitoring & Self-Repair Ecosystem
    MAYAVI_TESTING_ECOSYSTEM("Mayavi QA CEO", "verified_user"),

    // MISS U TOO X: Integrated 18+ Mature Entertainment OTT Business Division
    MISS_U_TOO_X_OTT("MISS U TOO X (18+)", "live_tv"),

    // Mission 73: Adya Supreme Movie Transformation & Character Replacement Studio
    MOVIE_TRANSFORMATION_STUDIO("Movie Transformation Studio", "auto_fix_high"),

    // Supreme Samyam Brain & Genius Super Brain (15 brains, 20 agents, 7 principles)
    SUPREME_SAMYAM_BRAIN("Supreme Samyam Brain", "psychology"),

    // Module 78: ADYA Supreme AI Songs Studio & Music Intelligence Engine
    ADYA_SONGS_STUDIO("AI Songs Studio", "music_note"),

    // Module 77: Supreme Multilingual Caption & AI Performance Engine
    MULTILINGUAL_CAPTION_ENGINE("Multilingual Captions & AI", "subtitles"),

    // Android Supreme AI Workstation (Hardware-Adaptive Telemetry Dashboard)
    ANDROID_WORKSTATION("AI Workstation", "memory"),

    // Supreme AI CEO 24-Engineer Autonomous Coordinator
    SUPREME_CEO_24_HUB("CEO 24 Agents", "hub"),

    // Drama Maker Studio (Series, Tension Arc, TTS Table Read & Screenplay/SRT Export)
    DRAMA_MAKER_STUDIO("Drama Maker Studio", "theater_comedy")
}

@HiltViewModel
class CinemaStudioViewModel @Inject constructor(
    application: Application,
    val engineController: EngineController,
    val exportPresetRepository: ExportPresetRepository,
    val projectRepository: ProjectRepository,
    val scriptDraftRepository: ScriptDraftRepository,
    val characterDnaRepository: CharacterDnaRepository,
    val scriptToCinemaGenerator: ScriptToCinemaGenerator,
    val cinematicColorGradeAnalyzer: CinematicColorGradeAnalyzer,
    val encryptedSecretManager: com.example.security.EncryptedSecretManager
) : AndroidViewModel(application) {

    val engineRegistry: EngineRegistry
        get() = engineController.registry

    val engineTelemetrySummary: StateFlow<com.example.engines.EngineTelemetrySummary> =
        engineController.telemetrySummaryFlow
    val engineTelemetryMetrics: StateFlow<List<com.example.engines.EnginePerformanceMetric>> =
        engineController.telemetryMetricsFlow
    val engineLifecycleEvents: StateFlow<List<com.example.engines.EngineLifecycleTelemetryEvent>> =
        engineController.telemetryLifecycleEventsFlow
    val alertingSystem: com.example.engines.AlertingSystem
        get() = engineController.alertingSystem
    val engineAlertUiState: StateFlow<com.example.engines.AlertingUiState> =
        engineController.alertUiState
    val engineHealthSnapshots = MutableStateFlow(engineController.getHealthSnapshots())

    private val repository = CinemaStudioRepository()
    private val sensorManager = MotionSensorManager(application)
    val authManager = AuthManager(application)
    val syncRepository = EngineProjectSyncRepository(application)
    private val geminiAiService = CinemaGeminiAiService()

    // Phase 7: Subscription & Credit Accounting and Notification Services
    val subscriptionCreditManager = com.example.billing.SubscriptionCreditManager(application)
    val notificationManager = com.example.service.CinemaNotificationManager(application)

    // Phase 3: AI Image & Video Studio Architecture (initialized before init blocks that access it)
    private val appDatabase = CinemaAppDatabase.getDatabase(application)

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                com.example.util.ProviderSecretVault.migrateAllLegacyConfigs(
                    getApplication(),
                    appDatabase.providerConfigDao()
                )
            }
        }
        engineController.alertingSystem.setNotificationDispatcher { alert ->
            notificationManager.notifyEngineThresholdAlert(
                engineNumber = alert.engineNumber,
                engineName = alert.engineName,
                message = alert.message,
                isCritical = alert.severity == com.example.engines.AlertSeverity.CRITICAL
            )
        }
    }

    // Autonomous Bug-Fixing, Self-Healing & Thermal Cooling System Engine
    val autonomousHealingEngine = com.example.healing.AutonomousSelfHealingEngine(application)
    val systemDiagnostics = autonomousHealingEngine.diagnostics

    private val _currentProjectId = MutableStateFlow("proj-mayaavi-01")
    val currentProjectId: StateFlow<String> = _currentProjectId.asStateFlow()

    val currentUser: StateFlow<FirebaseUser?> = authManager.currentUser
    private val _isGoogleSignInLoading = MutableStateFlow(false)
    val isGoogleSignInLoading: StateFlow<Boolean> = _isGoogleSignInLoading.asStateFlow()
    private val _googleSignInError = MutableStateFlow<String?>(null)
    val googleSignInError: StateFlow<String?> = _googleSignInError.asStateFlow()
    private val _googleSignInStatusMessage = MutableStateFlow<String?>(null)
    val googleSignInStatusMessage: StateFlow<String?> = _googleSignInStatusMessage.asStateFlow()
    val syncState: StateFlow<SyncState> = syncRepository.syncState

    val movieProductionDataRepository = MovieProductionDataRepository(appDatabase.movieProductionDataDao())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeMovieProductionData: StateFlow<MovieProductionDataEntity?> = _currentProjectId
        .flatMapLatest { pid -> movieProductionDataRepository.observeProjectProductionData(pid) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val allMovieProductionData: StateFlow<List<MovieProductionDataEntity>> =
        movieProductionDataRepository.allProductionData
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    sealed interface ProjectGalleryUiState {
        data object Loading : ProjectGalleryUiState
        data class Ready(val projects: List<com.example.data.repository.ProjectGalleryItem>) : ProjectGalleryUiState
    }

    val projectGalleryRepository = com.example.data.repository.ProjectGalleryRepository(
        movieProjectDao = appDatabase.movieProjectDao(),
        productionDataDao = appDatabase.movieProductionDataDao(),
        generatedAssetDao = appDatabase.generatedAssetDao(),
        visualAssetVersionDao = appDatabase.visualAssetVersionDao()
    )

    val projectGalleryUiState: StateFlow<ProjectGalleryUiState> =
        projectGalleryRepository.observeGalleryProjects()
            .map<List<com.example.data.repository.ProjectGalleryItem>, ProjectGalleryUiState> { items ->
                ProjectGalleryUiState.Ready(items)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = ProjectGalleryUiState.Loading
            )

    val providerRegistry = GenerationProviderRegistry(appDatabase.providerConfigDao(), application)
    val providerControlCenter = AiProviderControlCenter(application, appDatabase.providerConfigDao())
    val providerAvailabilityManager = com.example.ai.providers.ProviderAvailabilityManager(
        context = application,
        providerConfigDao = appDatabase.providerConfigDao()
    )
    val geminiSixEngineCoordinator = GeminiSixEngineFilmPrepCoordinator(
        context = application,
        database = appDatabase,
        gateway = FirebaseAiLogicFilmPrepGateway(application, geminiAiService)
    )
    val geminiSixEnginePrepState: StateFlow<GeminiSixEnginePrepState> =
        geminiSixEngineCoordinator.state
    val phase22Workflow = Phase22MovieIntelligenceWorkflow(
        context = application,
        database = appDatabase,
        gateway = FirebaseAiLogicPhase22Gateway(application, geminiAiService)
    )
    val pendingDirectorProposal: StateFlow<DirectorSceneAnalysisProposal?> =
        phase22Workflow.pendingDirectorProposal
    private val _isPhase22Busy = MutableStateFlow(false)
    val isPhase22Busy: StateFlow<Boolean> = _isPhase22Busy.asStateFlow()
    private val _phase22Feedback = MutableStateFlow<String?>(null)
    val phase22Feedback: StateFlow<String?> = _phase22Feedback.asStateFlow()
    private val _phase22Error = MutableStateFlow<String?>(null)
    val phase22Error: StateFlow<String?> = _phase22Error.asStateFlow()
    val providerControlCatalog: StateFlow<List<ManagedProviderEntry>> = providerControlCenter.catalog
    val providerAvailability: StateFlow<List<com.example.ai.providers.ProviderAvailabilityEntry>> =
        providerAvailabilityManager.availability
    val noKeyModeSummary: StateFlow<com.example.ai.providers.NoKeyModeSummary> =
        providerAvailabilityManager.noKeySummary
    val noKeyDevelopmentCapabilities: List<com.example.ai.providers.StudioFeatureCapability> =
        providerAvailabilityManager.noKeyDevelopmentCapabilities()
    val categoryDefaultProviders: StateFlow<Map<ProviderCategory, String>> = providerControlCenter.categoryDefaults
    val budgetProtectionConfig: StateFlow<BudgetProtectionConfig> = ApiUsageTracker.getInstance().budgetConfig
    val apiUsageSummary: StateFlow<ApiUsageSummary> = ApiUsageTracker.getInstance().usageSummary

    private val _providerControlFeedback = MutableStateFlow<String?>(null)
    val providerControlFeedback: StateFlow<String?> = _providerControlFeedback.asStateFlow()

    private val _geminiProbeDiagnostic = MutableStateFlow<com.example.ai.providers.GeminiProbeDiagnosticReport?>(null)
    val geminiProbeDiagnostic: StateFlow<com.example.ai.providers.GeminiProbeDiagnosticReport?> =
        _geminiProbeDiagnostic.asStateFlow()

    private val _isTestingGeminiProvider = MutableStateFlow(false)
    val isTestingGeminiProvider: StateFlow<Boolean> = _isTestingGeminiProvider.asStateFlow()

    private var activeGeminiProbeJob: Job? = null

    fun cancelGeminiProbe() {
        activeGeminiProbeJob?.cancel()
        activeGeminiProbeJob = null
        _isTestingGeminiProvider.value = false
        _providerControlFeedback.value = "Gemini connection test cancelled."
        viewModelScope.launch {
            providerControlCenter.refreshCatalog()
            providerAvailabilityManager.refreshAvailability()
        }
    }

    fun clearGeminiProbeDiagnostic() {
        _geminiProbeDiagnostic.value = null
        providerAvailabilityManager.clearGeminiDiagnostic()
        providerControlCenter.clearGeminiDiagnostic()
    }

    private val _isGeminiToolBusy = MutableStateFlow(false)
    val isGeminiToolBusy: StateFlow<Boolean> = _isGeminiToolBusy.asStateFlow()

    private val _geminiToolError = MutableStateFlow<String?>(null)
    val geminiToolError: StateFlow<String?> = _geminiToolError.asStateFlow()

    private val _geminiToolStatus = MutableStateFlow<String?>(null)
    val geminiToolStatus: StateFlow<String?> = _geminiToolStatus.asStateFlow()

    private val _lastSceneBreakdowns = MutableStateFlow<List<SceneBreakdownItem>>(emptyList())
    val lastSceneBreakdowns: StateFlow<List<SceneBreakdownItem>> = _lastSceneBreakdowns.asStateFlow()

    private val _lastMediaPromptBundle = MutableStateFlow<MediaPromptBundle?>(null)
    val lastMediaPromptBundle: StateFlow<MediaPromptBundle?> = _lastMediaPromptBundle.asStateFlow()

    private val _lastAiProductionPlan = MutableStateFlow<AiProductionPlanSummary?>(null)
    val lastAiProductionPlan: StateFlow<AiProductionPlanSummary?> = _lastAiProductionPlan.asStateFlow()

    val worldBuildingRepository: WorldBuildingRepository = WorldBuildingRepository(
        worldBuildingDao = appDatabase.worldBuildingDao(),
        movieProjectDao = appDatabase.movieProjectDao(),
        storyIntelligenceDao = appDatabase.storyIntelligenceDao(),
        characterDnaDao = appDatabase.characterDnaDao(),
        screenplayDao = appDatabase.screenplayDao(),
        engineProjectDao = appDatabase.engineProjectDao()
    )

    internal var worldBuildingAiProvider: WorldBuildingAiProvider =
        FirebaseWorldBuildingAiProvider(
            appContext = application,
            geminiAiService = geminiAiService
        )

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeWorldBuildingBible: StateFlow<WorldBuildingBible?> = _currentProjectId
        .flatMapLatest { pid -> worldBuildingRepository.observeWorldBuilding(pid) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    sealed interface WorldBuildingUiState {
        data object Idle : WorldBuildingUiState
        data object Generating : WorldBuildingUiState
        data class Ready(val bible: WorldBuildingBible, val persistedAtEpochMs: Long = System.currentTimeMillis()) : WorldBuildingUiState
        data class Blocked(val statusCode: String, val reason: String) : WorldBuildingUiState
    }

    private val _worldBuildingUiState = MutableStateFlow<WorldBuildingUiState>(WorldBuildingUiState.Idle)
    val worldBuildingUiState: StateFlow<WorldBuildingUiState> = _worldBuildingUiState.asStateFlow()

    fun isGeminiAiConfigured(): Boolean = worldBuildingAiProvider.isConfigured()

    /**
     * Loads any Room-persisted World Building bible for the active project into [worldBuildingUiState].
     */
    fun refreshWorldBuildingForCurrentProject(projectId: String = _currentProjectId.value): Job =
        viewModelScope.launch {
            val saved = worldBuildingRepository.getWorldBuilding(projectId)
            _worldBuildingUiState.value = if (saved != null) {
                WorldBuildingUiState.Ready(bible = saved, persistedAtEpochMs = saved.generatedAtEpochMs)
            } else {
                WorldBuildingUiState.Idle
            }
        }

    /**
     * Engine 07 – World Building:
     * Loads the active movie project's actual Room-persisted story, characters, and screenplay scenes,
     * executes real Gemini 3.8 Flash world architecture synthesis via [worldBuildingAiProvider],
     * and persists the structured World Building Bible into Room (`project_world_building` + `engine_project_states`).
     * Never falls back to simulated or fake lore if the provider is unavailable or errors.
     */
    fun generateWorldBuildingForCurrentProject(
        locationPrompt: String,
        atmosphere: String = "Naturalistic",
        genre: String = projectMetadata.value.genreTags.getOrNull(0) ?: "Cinematic Drama"
    ): Job {
        val cleanPrompt = locationPrompt.trim()
        if (cleanPrompt.isEmpty()) {
            _worldBuildingUiState.value = WorldBuildingUiState.Blocked(
                statusCode = "BLOCKED",
                reason = "Enter a location or world premise before generating."
            )
            return viewModelScope.launch { }
        }

        if (!worldBuildingAiProvider.isConfigured()) {
            val reason = "API NOT CONFIGURED: Firebase AI Logic (${worldBuildingAiProvider.modelId}) is unavailable in this environment. No simulated world lore was generated."
            _worldBuildingUiState.value = WorldBuildingUiState.Blocked(
                statusCode = "API NOT CONFIGURED",
                reason = reason
            )
            saveEngineState(
                engineNumber = 7,
                prompt = cleanPrompt,
                outputLog = reason,
                progress = 0f,
                status = "API NOT CONFIGURED"
            )
            return viewModelScope.launch { }
        }

        val targetProjectId = _currentProjectId.value
        val fallbackTitle = projectMetadata.value.projectTitle
        val fallbackChars = characters.value
            .filter { it.isReplaced }
            .map { "${it.customName} (${it.role.roleName}; Wardrobe: ${it.wardrobe})" }

        return viewModelScope.launch {
            _worldBuildingUiState.value = WorldBuildingUiState.Generating
            val projectContext = worldBuildingRepository.buildProjectContext(
                projectId = targetProjectId,
                locationPrompt = cleanPrompt,
                atmosphere = atmosphere,
                genreOverride = genre.takeIf { it.isNotBlank() },
                fallbackMovieTitle = fallbackTitle,
                fallbackCharacters = fallbackChars
            )
            val result = worldBuildingAiProvider.generateWorldBuilding(projectContext)
            result.onSuccess { rawBible ->
                val bible = rawBible.copy(
                    projectId = targetProjectId,
                    sourcePrompt = cleanPrompt,
                    atmosphere = atmosphere,
                    genre = projectContext.genre,
                    modelId = rawBible.modelId.ifBlank { worldBuildingAiProvider.modelId }
                )
                val savedEntity = worldBuildingRepository.saveWorldBuilding(bible, status = "Completed")
                val persistedBible = WorldBuildingCodec.toBible(savedEntity)
                _worldBuildingUiState.value = WorldBuildingUiState.Ready(
                    bible = persistedBible,
                    persistedAtEpochMs = savedEntity.updatedAt
                )
            }.onFailure { err ->
                val detail = err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Gemini (${worldBuildingAiProvider.modelId}) request failed."
                val isConfigFailure = err is WorldBuildingApiNotConfiguredException ||
                    detail.contains("API NOT CONFIGURED", ignoreCase = true) ||
                    detail.contains("Firebase", ignoreCase = true) ||
                    detail.contains("AppCheck", ignoreCase = true) ||
                    detail.contains("PERMISSION_DENIED", ignoreCase = true)
                val isNetworkFailure = err is java.io.IOException ||
                    err is kotlinx.coroutines.TimeoutCancellationException ||
                    detail.contains("network", ignoreCase = true) ||
                    detail.contains("timed out", ignoreCase = true) ||
                    detail.contains("Unable to resolve host", ignoreCase = true) ||
                    detail.contains("offline", ignoreCase = true)
                val statusCode = when {
                    isConfigFailure -> "API NOT CONFIGURED"
                    isNetworkFailure -> "NETWORK ERROR"
                    else -> "BLOCKED"
                }
                val message = if (detail.startsWith(statusCode, ignoreCase = true)) detail else "$statusCode: $detail"
                _worldBuildingUiState.value = WorldBuildingUiState.Blocked(
                    statusCode = statusCode,
                    reason = message
                )
                saveEngineState(
                    engineNumber = 7,
                    prompt = cleanPrompt,
                    outputLog = message,
                    progress = 0f,
                    status = statusCode
                )
            }
        }
    }

    fun updateWorldBuildingForCurrentProject(updatedBible: WorldBuildingBible): Job =
        viewModelScope.launch {
            val scoped = updatedBible.copy(projectId = _currentProjectId.value)
            val entity = worldBuildingRepository.updateWorldBuilding(scoped, status = "Completed")
            _worldBuildingUiState.value = WorldBuildingUiState.Ready(
                bible = WorldBuildingCodec.toBible(entity),
                persistedAtEpochMs = entity.updatedAt
            )
        }

    fun deleteWorldBuildingForCurrentProject(): Job =
        viewModelScope.launch {
            val pid = _currentProjectId.value
            worldBuildingRepository.deleteWorldBuilding(pid)
            _worldBuildingUiState.value = WorldBuildingUiState.Idle
        }

    val jobManager = GenerationJobManager(
        context = application,
        jobDao = appDatabase.generationJobDao(),
        assetDao = appDatabase.generatedAssetDao(),
        providerRegistry = providerRegistry
    )

    // Hardware MediaCodec & MediaMuxer Video Rendering Service
    val videoExportService = VideoExportService(application, database = appDatabase)
    val videoExportState: StateFlow<ExportState> = videoExportService.exportState

    // Phase 5: Automatic Film Assembly & Supreme Film Editor Engines
    val autoAssemblyEngine = AutomaticFilmAssemblyEngine(application, database = appDatabase)
    val cinemaRenderingEngine = CinemaRenderingEngine(application)

    // Phase 6: Continuity & 20-Stage Hollywood Production Workflow Engine
    val continuityAuditManager = ContinuityAuditManager(appDatabase)
    val continuityReport = MutableStateFlow<ContinuityAuditReport?>(null)
    val productionWorkflowSteps = MutableStateFlow<List<ProductionWorkflowStep>>(STANDARD_20_PRODUCTION_STEPS)
    val isWorkflowRunning = MutableStateFlow(false)

    // Phase 8: Supreme Cinema AI Intelligence & Multi-Agent Coordinator
    val multiAgentCoordinator = com.example.ai.agents.MultiAgentCinemaCoordinator(
        context = application,
        database = appDatabase,
        geminiService = geminiAiService,
        providerRegistry = providerRegistry,
        continuityManager = continuityAuditManager,
        autoAssemblyEngine = autoAssemblyEngine,
        videoExportService = videoExportService
    )
    val workflowOverallProgress = MutableStateFlow(0)
    val workflowStatusMessage = MutableStateFlow("Ready to begin 20-Stage Production")
    val approvedSceneNumbers = MutableStateFlow<Set<Int>>(setOf(1))

    // Phase 10: Supreme Autonomous AI Film Director & Production Management System
    private val phase10ProviderRouter = com.example.director.IntelligentProviderRouter(
        context = application,
        providerRegistry = providerRegistry,
        providerConfigDao = appDatabase.providerConfigDao()
    )
    private val phase10ErrorRecovery = com.example.director.AutonomousErrorRecoveryEngine()
    private val phase10ShotDirector = com.example.director.IntelligentShotDirector(
        shotSelectionDao = appDatabase.sceneShotSelectionDao()
    )
    private val phase10WorldSupervisor = com.example.director.CharacterWorldSupervisor(
        database = appDatabase,
        continuityAuditManager = continuityAuditManager
    )
    private val phase10SceneDirector = com.example.director.AutonomousSceneDirector(
        context = application,
        database = appDatabase,
        geminiService = geminiAiService,
        shotDirector = phase10ShotDirector,
        characterWorldSupervisor = phase10WorldSupervisor,
        providerRouter = phase10ProviderRouter,
        errorRecovery = phase10ErrorRecovery
    )
    private val phase10QcAndDoctor = com.example.director.ProductionQualityControlAndScriptDoctor(
        context = application,
        database = appDatabase,
        geminiService = geminiAiService,
        continuityAuditManager = continuityAuditManager,
        providerRouter = phase10ProviderRouter
    )
    val phase10Orchestrator = com.example.director.AutonomousProductionOrchestrator(
        context = application,
        database = appDatabase,
        geminiService = geminiAiService,
        providerRouter = phase10ProviderRouter,
        shotDirector = phase10ShotDirector,
        characterWorldSupervisor = phase10WorldSupervisor,
        sceneDirector = phase10SceneDirector,
        qcAndDoctor = phase10QcAndDoctor,
        errorRecovery = phase10ErrorRecovery,
        continuityAuditManager = continuityAuditManager,
        autoAssemblyEngine = autoAssemblyEngine
    )

    val phase10Plan: StateFlow<com.example.director.AutonomousProductionPlan?> =
        phase10Orchestrator.activePlan
    val phase10Snapshot: StateFlow<com.example.director.ProductionControlSnapshot?> =
        phase10Orchestrator.controlSnapshot
    val phase10QcReport: StateFlow<com.example.director.ComprehensiveQcReport?> =
        phase10Orchestrator.latestQcReport
    val phase10ScriptDoctor: StateFlow<com.example.director.ComprehensiveScriptDoctorReport?> =
        phase10Orchestrator.latestScriptDoctor
    val phase10FinalReport: StateFlow<com.example.director.FinalMovieProductionReport?> =
        phase10Orchestrator.latestFinalReport
    val phase10LastMessage: StateFlow<String?> =
        phase10Orchestrator.lastActionMessage

    private val _phase10ActionFeedback = MutableStateFlow<String?>(null)
    val phase10ActionFeedback: StateFlow<String?> = _phase10ActionFeedback.asStateFlow()

    private val _isPhase10Busy = MutableStateFlow(false)
    val isPhase10Busy: StateFlow<Boolean> = _isPhase10Busy.asStateFlow()

    private val _phase10WorldAudit = MutableStateFlow<com.example.director.WorldConsistencyAudit?>(null)
    val phase10WorldAudit: StateFlow<com.example.director.WorldConsistencyAudit?> = _phase10WorldAudit.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase10Tasks: StateFlow<List<ProductionTaskEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.productionTaskDao().observeTasksForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase10SceneOps: StateFlow<List<SceneOperationStateEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.sceneOperationDao().observeForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase10Shots: StateFlow<List<SceneShotSelectionEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.sceneShotSelectionDao().observeForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase10Approvals: StateFlow<List<CreativeAssetApprovalEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.creativeApprovalDao().observeForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Phase 11: ADYA SUPREME CINEMA INTELLIGENCE 2.0 Engines & Control Room State
    val directorIntelligenceEngine = StoryAndDirectorIntelligenceEngine(
        context = application,
        database = appDatabase,
        geminiService = geminiAiService,
        providerRouter = phase10ProviderRouter
    )
    val cinematographyPerformanceEngine = CinematographyAndPerformanceEngine(
        database = appDatabase,
        providerRouter = phase10ProviderRouter
    )
    val regenerationContinuityEngine = SceneRegenerationAndContinuityEngine(
        context = application,
        database = appDatabase,
        geminiService = geminiAiService,
        providerRouter = phase10ProviderRouter
    )

    private val _phase11DirectorRecommendations = MutableStateFlow<List<DirectorSceneRecommendation>>(emptyList())
    val phase11DirectorRecommendations: StateFlow<List<DirectorSceneRecommendation>> = _phase11DirectorRecommendations.asStateFlow()

    private val _phase11StoryReport = MutableStateFlow<StoryIntelligence2Report?>(null)
    val phase11StoryReport: StateFlow<StoryIntelligence2Report?> = _phase11StoryReport.asStateFlow()

    private val _phase11HollywoodShots = MutableStateFlow<List<HollywoodShotRecommendation>>(emptyList())
    val phase11HollywoodShots: StateFlow<List<HollywoodShotRecommendation>> = _phase11HollywoodShots.asStateFlow()

    private val _phase11CharacterPerformances = MutableStateFlow<List<CharacterPerformanceDirection>>(emptyList())
    val phase11CharacterPerformances: StateFlow<List<CharacterPerformanceDirection>> = _phase11CharacterPerformances.asStateFlow()

    private val _phase11PendingProposal = MutableStateFlow<SceneRegenerationProposal?>(null)
    val phase11PendingProposal: StateFlow<SceneRegenerationProposal?> = _phase11PendingProposal.asStateFlow()

    private val _phase11CollaborationAgents = MutableStateFlow<List<CollaborativeAgentResult>>(emptyList())
    val phase11CollaborationAgents: StateFlow<List<CollaborativeAgentResult>> = _phase11CollaborationAgents.asStateFlow()

    private val _phase11QualityReport = MutableStateFlow<CinematicQualityAnalysisReport?>(null)
    val phase11QualityReport: StateFlow<CinematicQualityAnalysisReport?> = _phase11QualityReport.asStateFlow()

    private val _phase11OptimizationReport = MutableStateFlow<ProductionOptimizationReport?>(null)
    val phase11OptimizationReport: StateFlow<ProductionOptimizationReport?> = _phase11OptimizationReport.asStateFlow()

    private val _phase11ContinuityFindings = MutableStateFlow<List<ContinuityTrackingFinding>>(emptyList())
    val phase11ContinuityFindings: StateFlow<List<ContinuityTrackingFinding>> = _phase11ContinuityFindings.asStateFlow()

    private val _phase11MovieReview = MutableStateFlow<AdvancedMovieReviewReport?>(null)
    val phase11MovieReview: StateFlow<AdvancedMovieReviewReport?> = _phase11MovieReview.asStateFlow()

    private val _phase11ActionFeedback = MutableStateFlow<String?>(null)
    val phase11ActionFeedback: StateFlow<String?> = _phase11ActionFeedback.asStateFlow()

    private val _isPhase11Busy = MutableStateFlow(false)
    val isPhase11Busy: StateFlow<Boolean> = _isPhase11Busy.asStateFlow()

    private val _creativeControlRoomInitialTab = MutableStateFlow(0)
    val creativeControlRoomInitialTab: StateFlow<Int> = _creativeControlRoomInitialTab.asStateFlow()

    private val _pendingImageHandoff = MutableStateFlow<PendingImageHandoff?>(null)
    val pendingImageHandoff: StateFlow<PendingImageHandoff?> = _pendingImageHandoff.asStateFlow()

    private val _pendingVideoHandoff = MutableStateFlow<PendingVideoHandoff?>(null)
    val pendingVideoHandoff: StateFlow<PendingVideoHandoff?> = _pendingVideoHandoff.asStateFlow()

    private val _studioActionMessage = MutableStateFlow<String?>(null)
    val studioActionMessage: StateFlow<String?> = _studioActionMessage.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase11RevisionHistory: StateFlow<List<SceneRevisionHistoryEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.sceneRevisionHistoryDao().observeForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase11SavedPrompts: StateFlow<List<CinematicPromptTemplateEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.cinematicPromptStudioDao().observeForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Phase 12: Master Control & Global Production Ecosystem Managers
    val securityAndAccountManager = AccountCreditSecurityAndNotificationManager(
        context = application,
        database = appDatabase,
        authManager = authManager,
        creditManager = subscriptionCreditManager,
        notificationManager = notificationManager,
        providerRouter = phase10ProviderRouter
    )
    val providerJobAssetManager = GlobalProviderJobAndAssetManager(
        context = application,
        database = appDatabase,
        providerRegistry = providerRegistry,
        providerRouter = phase10ProviderRouter,
        generationJobManager = jobManager,
        securityManager = securityAndAccountManager
    )
    val masterControlEcosystemManager = MasterControlEcosystemManager(
        context = application,
        database = appDatabase,
        engineController = engineController,
        providerRegistry = providerRegistry,
        providerRouter = phase10ProviderRouter,
        providerJobAssetManager = providerJobAssetManager,
        securityAndAccountManager = securityAndAccountManager
    )

    private val _masterControlSnapshot = MutableStateFlow(MasterControlSnapshot())
    val masterControlSnapshot: StateFlow<MasterControlSnapshot> = _masterControlSnapshot.asStateFlow()

    private val _unified20Engines = MutableStateFlow<List<UnifiedEngineEntry>>(emptyList())
    val unified20Engines: StateFlow<List<UnifiedEngineEntry>> = _unified20Engines.asStateFlow()

    private val _unifiedProviders = MutableStateFlow<List<UnifiedProviderAudit>>(emptyList())
    val unifiedProviders: StateFlow<List<UnifiedProviderAudit>> = _unifiedProviders.asStateFlow()

    private val _unifiedJobs = MutableStateFlow<List<UnifiedProductionJob>>(emptyList())
    val unifiedJobs: StateFlow<List<UnifiedProductionJob>> = _unifiedJobs.asStateFlow()

    private val _masterAssets = MutableStateFlow<List<MasterAssetItem>>(emptyList())
    val masterAssets: StateFlow<List<MasterAssetItem>> = _masterAssets.asStateFlow()

    private val _isolatedProjects = MutableStateFlow<List<ProjectIsolationSummary>>(emptyList())
    val isolatedProjects: StateFlow<List<ProjectIsolationSummary>> = _isolatedProjects.asStateFlow()

    private val _creditUsageSummary = MutableStateFlow<CreditUsageSummary?>(null)
    val creditUsageSummary: StateFlow<CreditUsageSummary?> = _creditUsageSummary.asStateFlow()

    private val _adminTelemetrySummary = MutableStateFlow<AdminTelemetrySummary?>(null)
    val adminTelemetrySummary: StateFlow<AdminTelemetrySummary?> = _adminTelemetrySummary.asStateFlow()

    private val _master20StepWorkflow = MutableStateFlow<List<MasterPipelineStage>>(emptyList())
    val master20StepWorkflow: StateFlow<List<MasterPipelineStage>> = _master20StepWorkflow.asStateFlow()

    private val _systemHealthDiagnostics = MutableStateFlow<SystemHealthDiagnosticsReport?>(null)
    val systemHealthDiagnostics: StateFlow<SystemHealthDiagnosticsReport?> = _systemHealthDiagnostics.asStateFlow()

    val studioNotifications: StateFlow<List<StudioNotificationEntity>> =
        securityAndAccountManager.observeNotifications()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val securityAuditLogs: StateFlow<List<SecurityAuditLogEntity>> =
        securityAndAccountManager.observeAuditLogs()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _phase12Feedback = MutableStateFlow<String?>(null)
    val phase12Feedback: StateFlow<String?> = _phase12Feedback.asStateFlow()

    private val _isPhase12Busy = MutableStateFlow(false)
    val isPhase12Busy: StateFlow<Boolean> = _isPhase12Busy.asStateFlow()

    // Phase 20 & Phase 21: Master Release Package & Live Phase 1–21 Verification Hub
    val phaseReadinessAuditEngine = PhaseReadinessAuditEngine(
        context = application,
        database = appDatabase,
        providerRegistry = providerRegistry
    )
    private val _phase1To21Report = MutableStateFlow<Phase1To21AuditReport?>(null)
    val phase1To21Report: StateFlow<Phase1To21AuditReport?> = _phase1To21Report.asStateFlow()

    private val _latestPhase20ReleasePackage = MutableStateFlow<Phase20ReleasePackageResult?>(null)
    val latestPhase20ReleasePackage: StateFlow<Phase20ReleasePackageResult?> = _latestPhase20ReleasePackage.asStateFlow()

    private val _phase20ReleaseFeedback = MutableStateFlow<String?>(null)
    val phase20ReleaseFeedback: StateFlow<String?> = _phase20ReleaseFeedback.asStateFlow()

    // Phase 13 & Phase 14: Visual Production Realism & Supreme Character Consistency Engines
    val characterConsistencyEngine = SupremeCharacterConsistencyEngine(
        context = application,
        database = appDatabase,
        providerRegistry = providerRegistry,
        providerRouter = phase10ProviderRouter
    )
    val visualRealismEngine = VisualRealismAndEnhancementEngine(
        context = application,
        versionDao = appDatabase.visualAssetVersionDao(),
        qcDao = appDatabase.visualQualityControlDao()
    )
    val visualProductionManager = SupremeVisualProductionManager(
        context = application,
        database = appDatabase,
        providerRegistry = providerRegistry,
        providerRouter = phase10ProviderRouter,
        jobManager = jobManager,
        continuityAuditManager = continuityAuditManager,
        characterEngine = characterConsistencyEngine,
        realismAndEnhancementEngine = visualRealismEngine
    )

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase13StylePresets: StateFlow<List<VisualStylePresetEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.visualStylePresetDao().observePresetsForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase13AssetVersions: StateFlow<List<VisualAssetVersionEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.visualAssetVersionDao().observeVersionsForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase13QcReports: StateFlow<List<VisualQualityControlEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.visualQualityControlDao().observeQcForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _phase13ProviderCapabilities = MutableStateFlow<List<ProviderVisualCapabilities>>(emptyList())
    val phase13ProviderCapabilities: StateFlow<List<ProviderVisualCapabilities>> = _phase13ProviderCapabilities.asStateFlow()

    private val _phase13LatestRealismReport = MutableStateFlow<VisualRealismReport?>(null)
    val phase13LatestRealismReport: StateFlow<VisualRealismReport?> = _phase13LatestRealismReport.asStateFlow()

    private val _phase13LatestContinuity = MutableStateFlow<VisualContinuityInspection?>(null)
    val phase13LatestContinuity: StateFlow<VisualContinuityInspection?> = _phase13LatestContinuity.asStateFlow()

    private val _phase13ClipPlan = MutableStateFlow<MultiSceneClipPlan?>(null)
    val phase13ClipPlan: StateFlow<MultiSceneClipPlan?> = _phase13ClipPlan.asStateFlow()

    private val _phase13Feedback = MutableStateFlow<String?>(null)
    val phase13Feedback: StateFlow<String?> = _phase13Feedback.asStateFlow()

    private val _isPhase13Busy = MutableStateFlow(false)
    val isPhase13Busy: StateFlow<Boolean> = _isPhase13Busy.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase14Profiles: StateFlow<List<SupremeCharacterProfileEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.supremeCharacterProfileDao().observeProfiles(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase14References: StateFlow<List<CharacterReferenceAssetEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.characterReferenceAssetDao().observeReferencesForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase14SceneMemories: StateFlow<List<CharacterSceneMemoryEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.characterSceneMemoryDao().observeMemoriesForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase14Costumes: StateFlow<List<CharacterCostumeTimelineEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.characterCostumeTimelineDao().observeCostumesForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase14Voices: StateFlow<List<CharacterVoiceDnaEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.characterVoiceDnaDao().observeVoicesForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase14SceneMappings: StateFlow<List<CharacterSceneMappingEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.characterSceneMappingDao().observeMappingsForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val phase14Versions: StateFlow<List<CharacterVersionHistoryEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.characterVersionHistoryDao().observeVersionsForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _phase14AuditResult = MutableStateFlow<CharacterConsistencyAuditResult?>(null)
    val phase14AuditResult: StateFlow<CharacterConsistencyAuditResult?> = _phase14AuditResult.asStateFlow()

    private val _phase14DashboardSummary = MutableStateFlow<CharacterDashboardSummary?>(null)
    val phase14DashboardSummary: StateFlow<CharacterDashboardSummary?> = _phase14DashboardSummary.asStateFlow()

    private val _phase14Feedback = MutableStateFlow<String?>(null)
    val phase14Feedback: StateFlow<String?> = _phase14Feedback.asStateFlow()

    private val _isPhase14Busy = MutableStateFlow(false)
    val isPhase14Busy: StateFlow<Boolean> = _isPhase14Busy.asStateFlow()

    // Phase 15: Supreme Story-to-Full-Movie Automation Engine
    val honestMovieExporter = HonestMovieExporter(
        context = application,
        database = appDatabase,
        providerRegistry = providerRegistry,
        providerRouter = phase10ProviderRouter,
        autoAssemblyEngine = autoAssemblyEngine,
        qcAndDoctor = phase10QcAndDoctor,
        characterEngine = characterConsistencyEngine
    )
    val storyToMovieEngine = SupremeStoryToMovieEngine(
        context = application,
        database = appDatabase,
        geminiService = geminiAiService,
        providerRegistry = providerRegistry,
        providerRouter = phase10ProviderRouter,
        characterEngine = characterConsistencyEngine,
        visualManager = visualProductionManager,
        exporter = honestMovieExporter
    )

    private val _phase15Workspace = MutableStateFlow(StoryToMovieWorkspaceSnapshot())
    val phase15Workspace: StateFlow<StoryToMovieWorkspaceSnapshot> = _phase15Workspace.asStateFlow()

    private val _phase15Feedback = MutableStateFlow<String?>(null)
    val phase15Feedback: StateFlow<String?> = _phase15Feedback.asStateFlow()

    private val _isPhase15Busy = MutableStateFlow(false)
    val isPhase15Busy: StateFlow<Boolean> = _isPhase15Busy.asStateFlow()

    private val _phase15ExportProgress = MutableStateFlow<Pair<Int, String>>(0 to "")
    val phase15ExportProgress: StateFlow<Pair<Int, String>> = _phase15ExportProgress.asStateFlow()

    // Phase 16: Supreme AI Acting, Dialogue, Voice & Lip-Sync Engine
    val phase16AudioService = RealAudioSynthesisAndQcService(application)
    val phase16Director = ActingDialogueAndMultilingualDirector(
        context = application,
        database = appDatabase,
        geminiService = geminiAiService,
        providerRouter = phase10ProviderRouter,
        characterEngine = characterConsistencyEngine
    )
    val voiceLipSyncEngine = VoiceLipSyncAndAudioContinuityEngine(
        context = application,
        database = appDatabase,
        providerRouter = phase10ProviderRouter,
        characterEngine = characterConsistencyEngine,
        director = phase16Director,
        audioService = phase16AudioService
    )
    private val _phase16Workspace = MutableStateFlow(VoiceLipSyncWorkspaceSnapshot())
    val phase16Workspace: StateFlow<VoiceLipSyncWorkspaceSnapshot> = _phase16Workspace.asStateFlow()

    private val _phase16MultilingualPreview = MutableStateFlow<DialogueMultilingualAdaptationResult?>(null)
    val phase16MultilingualPreview: StateFlow<DialogueMultilingualAdaptationResult?> = _phase16MultilingualPreview.asStateFlow()

    private val _phase16Feedback = MutableStateFlow<String?>(null)
    val phase16Feedback: StateFlow<String?> = _phase16Feedback.asStateFlow()

    private val _isPhase16Busy = MutableStateFlow(false)
    val isPhase16Busy: StateFlow<Boolean> = _isPhase16Busy.asStateFlow()

    private val _phase16PlayingAudioUri = MutableStateFlow<String?>(null)
    val phase16PlayingAudioUri: StateFlow<String?> = _phase16PlayingAudioUri.asStateFlow()

    private val _voiceLipSyncInitialTab = MutableStateFlow(0)
    val voiceLipSyncInitialTab: StateFlow<Int> = _voiceLipSyncInitialTab.asStateFlow()

    private val localAudioVideoMuxer = LocalAudioVideoMuxer(application)

    private var phase16MediaPlayer: android.media.MediaPlayer? = null

    // Phase 17: Supreme AI Music Composer, Sound Design & Cinematic Audio Engine
    val phase17DspService = AudioDspAndExportService(application)
    val musicAndSoundEngine = MusicAndSoundDesignEngine(
        context = application,
        database = appDatabase,
        geminiService = geminiAiService,
        dspService = phase17DspService
    )
    val audioTimelineMixEngine = AudioTimelineMixAndQcEngine(
        context = application,
        database = appDatabase,
        musicEngine = musicAndSoundEngine,
        dspService = phase17DspService
    )
    private val _phase17Workspace = MutableStateFlow(MusicSoundWorkspaceSnapshot())
    val phase17Workspace: StateFlow<MusicSoundWorkspaceSnapshot> = _phase17Workspace.asStateFlow()

    private val _phase17Feedback = MutableStateFlow<String?>(null)
    val phase17Feedback: StateFlow<String?> = _phase17Feedback.asStateFlow()

    private val _isPhase17Busy = MutableStateFlow(false)
    val isPhase17Busy: StateFlow<Boolean> = _isPhase17Busy.asStateFlow()

    // Phase 18: Supreme VFX, CGI, Special Effects & Cinematic Visual Effects Engine
    val vfxCompositorService = LocalVfxCompositorAndRenderService(application)
    val vfxDirectorEngine = VfxDirectorAndConsistencyEngine(
        context = application,
        database = appDatabase,
        localService = vfxCompositorService,
        continuityEngine = regenerationContinuityEngine
    )
    val vfxRenderManager = VfxRenderAndProviderManager(
        context = application,
        database = appDatabase,
        localService = vfxCompositorService,
        directorEngine = vfxDirectorEngine
    )
    private val _phase18Workspace = MutableStateFlow(VfxControlRoomSnapshot())
    val phase18Workspace: StateFlow<VfxControlRoomSnapshot> = _phase18Workspace.asStateFlow()

    private val _phase18Feedback = MutableStateFlow<String?>(null)
    val phase18Feedback: StateFlow<String?> = _phase18Feedback.asStateFlow()

    private val _isPhase18Busy = MutableStateFlow(false)
    val isPhase18Busy: StateFlow<Boolean> = _isPhase18Busy.asStateFlow()

    // Phase 19: Supreme Automatic Film Editor, AI Director Editing & Post-Production Studio
    val phase19TimelineEngine = FilmEditorTimelineAndSyncEngine(
        context = application,
        database = appDatabase,
        dspService = phase17DspService
    )
    val phase19DirectorEngine = AiDirectorEditingAndContinuityEngine(
        context = application,
        database = appDatabase,
        timelineEngine = phase19TimelineEngine
    )
    val phase19RenderManager = SupremeMovieAssemblerAndRenderManager(
        context = application,
        database = appDatabase,
        timelineEngine = phase19TimelineEngine,
        directorEngine = phase19DirectorEngine,
        providerRegistry = providerRegistry,
        providerRouter = phase10ProviderRouter
    )

    private val _phase19Workspace = MutableStateFlow(PostProductionStudioSnapshot())
    val phase19Workspace: StateFlow<PostProductionStudioSnapshot> = _phase19Workspace.asStateFlow()

    private val _phase19Feedback = MutableStateFlow<String?>(null)
    val phase19Feedback: StateFlow<String?> = _phase19Feedback.asStateFlow()

    private val _isPhase19Busy = MutableStateFlow(false)
    val isPhase19Busy: StateFlow<Boolean> = _isPhase19Busy.asStateFlow()

    private val _phase19LastSrtPath = MutableStateFlow<String?>(null)
    val phase19LastSrtPath: StateFlow<String?> = _phase19LastSrtPath.asStateFlow()

    // 20-Engine Sequential Workflow Orchestrator
    val workflowManager = WorkflowManager(
        context = application,
        database = appDatabase,
        geminiService = geminiAiService,
        providerRegistry = providerRegistry,
        continuityAuditManager = continuityAuditManager,
        autoAssemblyEngine = autoAssemblyEngine,
        videoExportService = videoExportService
    )

    // Phase 6: 20-Engine Diagnostic Report Module
    val engineDiagnosticManager = EngineDiagnosticManager(application, appDatabase, providerRegistry)
    val diagnosticReport = MutableStateFlow<EngineDiagnosticReport?>(null)
    val isDiagnosticRunning = MutableStateFlow(false)

    // API Key Sentinel & Autonomous Direct Video Generation Engine
    val apiKeySentinelEngine = com.example.ai.security.ApiKeySentinelVideoEngine(application, appDatabase)

    val screenplayScenes: StateFlow<List<ScreenplaySceneEntity>> get() = currentScreenplayScenes

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val editorTimelineClips: StateFlow<List<EditorTimelineClip>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.editorTimelineDao().observeClipsForProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val missingAssetsReport = MutableStateFlow<MissingAssetsReport?>(null)
    val isAuditingAssets = MutableStateFlow(false)
    val isAssemblingFilm = MutableStateFlow(false)

    val activeColorGradingPreset = MutableStateFlow(ColorGradingPreset.HOLLYWOOD_CINEMATIC)
    val masterRenderProgress = MutableStateFlow<CinemaRenderProgress?>(null)
    val isMasterRendering = MutableStateFlow(false)
    val masterRenderError = MutableStateFlow<String?>(null)
    val lastExportedMasterFile = MutableStateFlow<File?>(null)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeJobs: StateFlow<List<GenerationJobEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.generationJobDao().getActiveJobsFlow(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val generationHistory: StateFlow<List<GenerationJobEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.generationJobDao().getRecentHistoryFlow(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val projectAssets: StateFlow<List<GeneratedAssetEntity>> = _currentProjectId
        .flatMapLatest { pid -> appDatabase.generatedAssetDao().getAssetsByProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedCharacterForGeneration = MutableStateFlow<CharacterDnaProfile?>(null)
    val selectedSceneForWorkspace = MutableStateFlow<Int>(1)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeProject: StateFlow<MovieProject> = _currentProjectId
        .flatMapLatest { pid ->
            syncRepository.observeMovieProjects().map { list ->
                list.find { it.id == pid } ?: MovieProject(
                    id = pid,
                    title = "MAYAAVI: THE ULTRA CINEMA",
                    genre = "Science Fiction",
                    language = "Hindi + Multi-Lang",
                    durationMinutes = 154,
                    visualStyle = "Hollywood Nolan IMAX 70mm",
                    videoQuality = "4K UHD Master",
                    status = "Active Production (Post-VFX)",
                    scenesCount = 42,
                    completionPercent = 92,
                    lastEdited = "Just now",
                    synopsis = "A legendary all-rounder warrior emerges across dimensions to safeguard universal consciousness using futuristic sensor motion technology."
                )
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            MovieProject(
                id = "proj-mayaavi-01",
                title = "MAYAAVI: THE ULTRA CINEMA",
                genre = "Science Fiction",
                language = "Hindi + Multi-Lang",
                durationMinutes = 154,
                visualStyle = "Hollywood Nolan IMAX 70mm",
                videoQuality = "4K UHD Master",
                status = "Active Production (Post-VFX)",
                scenesCount = 42,
                completionPercent = 92,
                lastEdited = "Just now",
                synopsis = "A legendary all-rounder warrior emerges across dimensions to safeguard universal consciousness using futuristic sensor motion technology."
            )
        )

    // Phase 2: Active Story Intelligence
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val currentStory: StateFlow<StoryIntelligenceEntity?> = _currentProjectId
        .flatMapLatest { pid -> syncRepository.observeStory(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _isStoryGenerating = MutableStateFlow(false)
    val isStoryGenerating: StateFlow<Boolean> = _isStoryGenerating.asStateFlow()

    private val _storyGenerationError = MutableStateFlow<String?>(null)
    val storyGenerationError: StateFlow<String?> = _storyGenerationError.asStateFlow()

    private val _storyGenerationStatus = MutableStateFlow<String?>(null)
    val storyGenerationStatus: StateFlow<String?> = _storyGenerationStatus.asStateFlow()

    // Phase 2: Screenplay Scenes
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val currentScreenplayScenes: StateFlow<List<ScreenplaySceneEntity>> = _currentProjectId
        .flatMapLatest { pid -> syncRepository.observeScreenplayScenes(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isScreenplayGenerating = MutableStateFlow(false)
    val isScreenplayGenerating: StateFlow<Boolean> = _isScreenplayGenerating.asStateFlow()

    private val _screenplayGenerationError = MutableStateFlow<String?>(null)
    val screenplayGenerationError: StateFlow<String?> = _screenplayGenerationError.asStateFlow()

    // Phase 2: Hindi Dialogue Engine
    private val _activeHindiDialogue = MutableStateFlow<HindiDialogueResult?>(null)
    val activeHindiDialogue: StateFlow<HindiDialogueResult?> = _activeHindiDialogue.asStateFlow()

    private val _isDialogueGenerating = MutableStateFlow(false)
    val isDialogueGenerating: StateFlow<Boolean> = _isDialogueGenerating.asStateFlow()

    private val _dialogueGenerationError = MutableStateFlow<String?>(null)
    val dialogueGenerationError: StateFlow<String?> = _dialogueGenerationError.asStateFlow()

    // Phase 2: Character DNA Registry
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val currentCharacterDnaList: StateFlow<List<CharacterDnaEntity>> = _currentProjectId
        .flatMapLatest { pid -> syncRepository.observeCharacterDna(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isCharacterDnaGenerating = MutableStateFlow(false)
    val isCharacterDnaGenerating: StateFlow<Boolean> = _isCharacterDnaGenerating.asStateFlow()

    private val _characterDnaGenerationError = MutableStateFlow<String?>(null)
    val characterDnaGenerationError: StateFlow<String?> = _characterDnaGenerationError.asStateFlow()

    // Phase 2: Storyboard Shots
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val currentStoryboardShots: StateFlow<List<StoryboardShotEntity>> = _currentProjectId
        .flatMapLatest { pid -> syncRepository.observeStoryboardShots(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isStoryboardGenerating = MutableStateFlow(false)
    val isStoryboardGenerating: StateFlow<Boolean> = _isStoryboardGenerating.asStateFlow()

    private val _storyboardGenerationError = MutableStateFlow<String?>(null)
    val storyboardGenerationError: StateFlow<String?> = _storyboardGenerationError.asStateFlow()

    // Phase 22: Reactive Story/Scene Approvals & Enriched Room Character Intelligence
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val isCurrentStoryApproved: StateFlow<Boolean> = _currentProjectId
        .flatMapLatest { pid ->
            appDatabase.creativeApprovalDao().observeForProject(pid).map { list ->
                list.any {
                    it.assetCategory == Phase22MovieIntelligenceWorkflow.CATEGORY_STORY &&
                        it.assetKey == Phase22MovieIntelligenceWorkflow.KEY_PRIMARY_STORY &&
                        it.approvalStatus == Phase22MovieIntelligenceWorkflow.APPROVAL_APPROVED
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val approvedScreenplayScenes: StateFlow<Set<Int>> = _currentProjectId
        .flatMapLatest { pid ->
            appDatabase.creativeApprovalDao().observeForProject(pid).map { list ->
                list.filter {
                    it.assetCategory == Phase22MovieIntelligenceWorkflow.CATEGORY_SCREENPLAY_SCENE &&
                        it.approvalStatus == Phase22MovieIntelligenceWorkflow.APPROVAL_APPROVED
                }.mapNotNull { it.assetKey.removePrefix("SCENE_").toIntOrNull() }.toSet()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val enrichedProjectCharacters: StateFlow<List<CharacterDnaProfile>> = _currentProjectId
        .flatMapLatest { pid ->
            combine(
                appDatabase.characterDnaDao().observeCharacters(pid),
                appDatabase.supremeCharacterProfileDao().observeProfiles(pid),
                appDatabase.screenplayDao().observeScenes(pid)
            ) { dnaList, supremeList, scenes ->
                val supremeById = supremeList.associateBy { it.characterId }
                val sceneCharSets = scenes.map { sc ->
                    val names = runCatching {
                        val arr = org.json.JSONArray(sc.characterNamesJson)
                        (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).trim().takeIf { it.isNotEmpty() } }
                    }.getOrDefault(emptyList())
                    sc.sceneNumber to names
                }
                val merged = linkedMapOf<String, CharacterDnaProfile>()
                for (entity in dnaList) {
                    val sup = supremeById[entity.characterId]
                    val linked = sceneCharSets.filter { (_, names) ->
                        names.any { it.equals(entity.name, ignoreCase = true) }
                    }.map { it.first }.sorted()
                    merged[entity.characterId] = CharacterDnaProfile(
                        characterId = entity.characterId,
                        projectId = entity.projectId,
                        name = entity.name,
                        ageDescription = entity.ageDescription.ifBlank { sup?.ageAppearance.orEmpty() },
                        facialAppearance = entity.facialAppearance.ifBlank { sup?.faceDescription.orEmpty() },
                        hairstyle = entity.hairstyle.ifBlank { sup?.hairStyle.orEmpty() },
                        clothing = entity.clothing.ifBlank { sup?.clothing.orEmpty() },
                        bodyAppearance = entity.bodyAppearance.ifBlank { sup?.bodyProportions.orEmpty() },
                        personality = entity.personality.ifBlank { sup?.personality.orEmpty() },
                        voiceDescription = entity.voiceDescription.ifBlank { sup?.voiceDescription.orEmpty() },
                        referenceImageUri = entity.referenceImageUri,
                        consistencyDisclaimer = entity.consistencyDisclaimer,
                        relationships = sup?.relationshipsSummary.orEmpty(),
                        backstory = sup?.biography.orEmpty(),
                        speakingStyle = sup?.dialogueStyle.orEmpty(),
                        connectedSceneNumbers = linked
                    )
                }
                for (sup in supremeList) {
                    if (sup.characterId !in merged) {
                        val linked = sceneCharSets.filter { (_, names) ->
                            names.any { it.equals(sup.characterName, ignoreCase = true) }
                        }.map { it.first }.sorted()
                        merged[sup.characterId] = CharacterDnaProfile(
                            characterId = sup.characterId,
                            projectId = sup.projectId,
                            name = sup.characterName,
                            ageDescription = sup.ageAppearance,
                            facialAppearance = sup.faceDescription,
                            hairstyle = sup.hairStyle,
                            clothing = sup.clothing,
                            bodyAppearance = sup.bodyProportions,
                            personality = sup.personality,
                            voiceDescription = sup.voiceDescription,
                            relationships = sup.relationshipsSummary,
                            backstory = sup.biography,
                            speakingStyle = sup.dialogueStyle,
                            connectedSceneNumbers = linked
                        )
                    }
                }
                merged.values.sortedBy { it.name.lowercase() }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val engineStates: StateFlow<List<EngineProjectStateEntity>> = _currentProjectId
        .flatMapLatest { pid -> syncRepository.observeEngineStates(pid) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            try {
                authManager.attemptAutoSignIn(viewModelScope)
                syncRepository.initializeProjectEngines(_currentProjectId.value, viewModelScope)
                syncRepository.initializeProjects(viewModelScope)
                phase10Orchestrator.restoreAndRefresh(_currentProjectId.value)
                runEngineDiagnostics()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("CinemaStudioVM", "Startup initialization failed", e)
            }
        }

        viewModelScope.launch {
            authManager.currentUser.collect { user ->
                try {
                    securityAndAccountManager.syncCreditAccountWithAuthSession()
                    if (user != null) {
                        syncRepository.syncPendingOfflineStates()
                        syncRepository.startProjectsFirestoreSync(viewModelScope)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.e("CinemaStudioVM", "Auth state sync failed", e)
                }
            }
        }
    }

    // Current screen navigation (starts at Studio Dashboard for Hollywood Studio command)
    private val _currentScreen = MutableStateFlow(AppScreen.DASHBOARD)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    // Timeline clips and characters
    val timelineClips: StateFlow<List<TimelineClip>> = repository.timelineClips
    val canUndoTimeline: StateFlow<Boolean> = repository.canUndoTimeline
    val canRedoTimeline: StateFlow<Boolean> = repository.canRedoTimeline
    val characters: StateFlow<List<CharacterProfile>> = repository.characters
    val censorCertificate: StateFlow<CensorCertificate> = repository.censorCertificate
    val selfHealingStatus: StateFlow<SelfHealingStatus> = repository.selfHealingStatus
    val sensorData: StateFlow<SensorMotionData> = sensorManager.sensorData
    val sensorHardwareCapabilities: StateFlow<SensorHardwareCapabilities> = sensorManager.hardwareCapabilities
    val isSensorMotionRecording: StateFlow<Boolean> = sensorManager.isRecording
    val recordedSensorKeyframes: StateFlow<List<SensorMotionKeyframe>> = sensorManager.recordedTake
    val sensorRecordingDurationMs: StateFlow<Long> = sensorManager.recordingDurationMs

    private val _sensorMotionLocalOverride = MutableStateFlow<Pair<String, SensorMotionProjectConfig>?>(null)
    val projectSensorMotionConfig: StateFlow<SensorMotionProjectConfig> = combine(
        _currentProjectId,
        engineStates,
        _sensorMotionLocalOverride
    ) { pid, states, override ->
        val persisted = states.find { it.engineNumber == 10 }?.let {
            SensorMotionConfigCodec.fromJson(it.parametersJson)
        }
        val local = override?.takeIf { it.first == pid }?.second
        when {
            local != null && persisted != null ->
                if (local.savedAtEpochMs >= persisted.savedAtEpochMs) local else persisted
            persisted != null -> persisted
            local != null -> local
            else -> SensorMotionProjectConfig(sceneNumber = selectedSceneForWorkspace.value)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SensorMotionProjectConfig()
    )

    private val _sensorMotionSaveMessage = MutableStateFlow<String?>(null)
    val sensorMotionSaveMessage: StateFlow<String?> = _sensorMotionSaveMessage.asStateFlow()

    // Automated processes & Command Center telemetry
    val automatedProcesses: StateFlow<List<AutomatedProcess>> = repository.automatedProcesses
    val commandTelemetry: StateFlow<CommandTelemetry> = repository.commandTelemetry

    // World Class AI Movie Studio Engine StateFlows
    val activeFilmStyle: StateFlow<FilmStylePreset> = repository.activeFilmStyle
    val storyboardShots: StateFlow<List<StoryboardShot>> = repository.storyboardShots
    val lockedCharacters: StateFlow<List<CharacterConsistencyLock>> = repository.lockedCharacters
    val backgroundEnvironments: StateFlow<List<BackgroundEnvironment>> = repository.backgroundEnvironments
    val wardrobeCatalog: StateFlow<List<WardrobeItem>> = repository.wardrobeCatalog
    val voiceCloneProfiles: StateFlow<List<VoiceCloneProfile>> = repository.voiceCloneProfiles
    val musicScore: StateFlow<MusicScoreState> = repository.musicScore
    val deepFakeState: StateFlow<DeepFakeStudioState> = repository.deepFakeState
    val availableLightingStyles: StateFlow<List<LightingStyle>> = repository.availableLightingStyles
    val activeLightingStyle: StateFlow<LightingStyle> = repository.activeLightingStyle
    val motionBlurState: StateFlow<CinematicMotionBlurState> = repository.motionBlurState
    val audioMixingState: StateFlow<AudioMixingEngineState> = repository.audioMixingState
    val projectMetadata: StateFlow<CinematicProjectMetadata> = repository.projectMetadata
    val exportTemplates: StateFlow<List<CinematicExportTemplate>> = repository.exportTemplates
    val activeExportTemplateId: StateFlow<String?> = repository.activeExportTemplateId
    val aiPartnerAgreements: StateFlow<List<AiVideoPartnerAgreement>> = repository.aiPartnerAgreements
    val supremeEngines: StateFlow<List<EngineModule>> = repository.supremeEngines
    val selectedEngineNumber: StateFlow<Int> = repository.selectedEngineNumber

    // Recent Movie Projects observed directly from Firestore with Room local cache
    val movieProjects: StateFlow<List<MovieProject>> = syncRepository.observeMovieProjects()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DEFAULT_MOVIE_PROJECTS
        )

    val oneClickPipeline: StateFlow<OneClickProductionPipeline> = repository.oneClickPipeline
    val aiModelProviders: StateFlow<List<AiModelProviderInfo>> = repository.aiModelProviders

    // Playback state
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _aspectRatio = MutableStateFlow(AspectRatioMode.CINEMATIC_16_9)
    val aspectRatio: StateFlow<AspectRatioMode> = _aspectRatio.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>("c1")
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    // Owner vs Creator mode (Bikash Kumar Naik has master access to all platforms)
    private val _isOwnerMode = MutableStateFlow(true)
    val isOwnerMode: StateFlow<Boolean> = _isOwnerMode.asStateFlow()

    // Offline / Low internet mode
    private val _isOfflineMode = MutableStateFlow(false)
    val isOfflineMode: StateFlow<Boolean> = _isOfflineMode.asStateFlow()

    // Starred / Favorite Production Engines (persisted locally via SharedPreferences)
    private val dashboardPrefs by lazy {
        getApplication<Application>().getSharedPreferences(
            "cinematic_dashboard_prefs",
            android.content.Context.MODE_PRIVATE
        )
    }

    private val _starredEngines = MutableStateFlow<Set<Int>>(loadStarredEngines())
    val starredEngines: StateFlow<Set<Int>> = _starredEngines.asStateFlow()

    private fun loadStarredEngines(): Set<Int> {
        return runCatching {
            dashboardPrefs.getStringSet("starred_engine_numbers", emptySet())
                .orEmpty()
                .mapNotNull { it.toIntOrNull() }
                .filter { it in 1..20 }
                .toSet()
        }.getOrDefault(emptySet())
    }

    fun toggleFavoriteEngine(engineNumber: Int) {
        if (engineNumber !in 1..20) return
        val updated = if (_starredEngines.value.contains(engineNumber)) {
            _starredEngines.value - engineNumber
        } else {
            _starredEngines.value + engineNumber
        }
        _starredEngines.value = updated
        runCatching {
            dashboardPrefs.edit()
                .putStringSet("starred_engine_numbers", updated.map { it.toString() }.toSet())
                .apply()
        }
    }

    // AI Generation Status
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _generationProgress = MutableStateFlow(0f)
    val generationProgress: StateFlow<Float> = _generationProgress.asStateFlow()

    private val _generationStatusMessage = MutableStateFlow("")
    val generationStatusMessage: StateFlow<String> = _generationStatusMessage.asStateFlow()

    private var playbackJob: Job? = null
    private var processLoopJob: Job? = null

    init {
        sensorManager.startListening()
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { providerControlCenter.refreshCatalog() }
        }
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager.stopListening()
        playbackJob?.cancel()
        processLoopJob?.cancel()
        runCatching {
            phase16MediaPlayer?.stop()
            phase16MediaPlayer?.release()
            phase16MediaPlayer = null
        }
    }

    // Command Center actions
    fun toggleTurboMode() {
        repository.toggleTurboMode()
    }

    fun toggleProcess(id: String) {
        repository.toggleProcessStatus(id)
    }

    fun pauseAllProcesses() {
        repository.pauseAllProcesses()
    }

    fun resumeAllProcesses() {
        repository.resumeAllProcesses()
    }

    fun queueNewJob(
        name: String,
        category: ProcessCategory,
        description: String,
        targetAsset: String
    ) {
        repository.queueNewProcess(name, category, description, targetAsset)
    }


    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    fun setAspectRatio(mode: AspectRatioMode) {
        _aspectRatio.value = mode
    }

    fun selectClip(clipId: String?) {
        _selectedClipId.value = clipId
    }

    fun togglePlayPause() {
        if (_isPlaying.value) {
            pausePlayback()
        } else {
            startPlayback()
        }
    }

    private fun startPlayback() {
        _isPlaying.value = true
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            val totalDuration = getMaxDuration()
            while (isActive && _isPlaying.value) {
                delay(50)
                val next = _playheadMs.value + 50
                if (next > totalDuration) {
                    _playheadMs.value = 0L // Loop around
                } else {
                    _playheadMs.value = next
                }
            }
        }
    }

    fun pausePlayback() {
        _isPlaying.value = false
        playbackJob?.cancel()
    }

    fun seekTo(timeMs: Long) {
        val total = getMaxDuration()
        _playheadMs.value = timeMs.coerceIn(0L, total)
    }

    fun getMaxDuration(): Long {
        return timelineClips.value.maxOfOrNull { it.startMs + it.durationMs } ?: 21000L
    }

    // Clip manipulation
    fun addClip(trackType: TrackType, title: String) {
        repository.addClip(trackType, title)
    }

    fun splitSelectedClip() {
        val selectedId = _selectedClipId.value ?: return
        repository.splitClipAtTime(selectedId, _playheadMs.value)
    }

    fun deleteSelectedClip() {
        val selectedId = _selectedClipId.value ?: return
        repository.deleteClip(selectedId)
        _selectedClipId.value = null
    }

    fun undoTimelineEdit(): Boolean {
        val undone = repository.undoTimelineEdit()
        if (undone && _selectedClipId.value != null && timelineClips.value.none { it.id == _selectedClipId.value }) {
            _selectedClipId.value = null
        }
        return undone
    }

    fun redoTimelineEdit(): Boolean {
        val redone = repository.redoTimelineEdit()
        if (redone && _selectedClipId.value != null && timelineClips.value.none { it.id == _selectedClipId.value }) {
            _selectedClipId.value = null
        }
        return redone
    }

    fun updateSelectedVolume(volume: Float) {
        val selectedId = _selectedClipId.value ?: return
        repository.updateClipVolume(selectedId, volume)
    }

    fun updateSelectedSpeed(speed: Float) {
        val selectedId = _selectedClipId.value ?: return
        repository.updateClipSpeed(selectedId, speed)
    }

    fun toggleSelectedChromaKey() {
        val selectedId = _selectedClipId.value ?: return
        repository.toggleChromaKey(selectedId)
    }

    fun updateSelectedFilter(filterName: String) {
        val selectedId = _selectedClipId.value ?: return
        repository.updateClipFilter(selectedId, filterName)
    }

    fun updateKineMasterClipColorGrade(
        clipId: String,
        lutId: String,
        intensity: Float = 1.0f,
        contrastDelta: Float = 0f,
        saturationDelta: Float = 0f,
        warmthDelta: Float = 0f
    ) {
        repository.updateClipColorGrade(
            clipId = clipId,
            lutId = lutId,
            intensity = intensity,
            contrastDelta = contrastDelta,
            saturationDelta = saturationDelta,
            warmthDelta = warmthDelta
        )
    }

    fun applyKineMasterColorGradeToAllVideo(
        lutId: String,
        intensity: Float = 1.0f,
        contrastDelta: Float = 0f,
        saturationDelta: Float = 0f,
        warmthDelta: Float = 0f
    ) {
        repository.applyColorGradeToAllVideoClips(
            lutId = lutId,
            intensity = intensity,
            contrastDelta = contrastDelta,
            saturationDelta = saturationDelta,
            warmthDelta = warmthDelta
        )
    }

    fun resetKineMasterClipColorGrade(clipId: String) {
        repository.resetClipColorGrade(clipId)
    }

    fun updateKineMasterClipTransition(
        clipId: String,
        transitionId: String,
        durationMs: Long,
        easing: com.example.editor.TransitionEasing
    ) {
        repository.updateClipTransition(
            clipId = clipId,
            transitionId = transitionId,
            durationMs = durationMs,
            easingName = easing.name
        )
    }

    fun applyKineMasterTransitionToAll(
        transitionId: String,
        durationMs: Long,
        easing: com.example.editor.TransitionEasing
    ) {
        repository.applyTransitionToAllVideoClips(
            transitionId = transitionId,
            durationMs = durationMs,
            easingName = easing.name
        )
    }

    fun clearKineMasterClipTransition(clipId: String) {
        repository.clearClipTransition(clipId)
    }

    // Character swap
    fun updateCharacter(
        role: CharacterRole,
        newName: String,
        wardrobe: String,
        voiceType: String,
        language: String
    ) {
        repository.updateCharacterProfile(role, newName, wardrobe, voiceType, language)
    }

    fun resetCharacters() {
        repository.resetAllCharacters()
    }

    // Certificate
    fun updateCensorCertificate(title: String, rating: CensorRating, director: String) {
        repository.updateCertificate(title, rating, director)
    }

    // Self-healing run
    fun triggerSelfHealing() {
        repository.runAutoSelfHealing()
    }

    // Offline mode toggle
    fun toggleOfflineMode() {
        _isOfflineMode.value = !_isOfflineMode.value
    }

    // Owner mode toggle
    fun toggleOwnerMode() {
        _isOwnerMode.value = !_isOwnerMode.value
    }

    private var activeGenerationJob: kotlinx.coroutines.Job? = null

    fun cancelAiGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _isGenerating.value = false
        _generationProgress.value = 0.0f
        _generationStatusMessage.value = "Generation cancelled."
    }

    // AI Generation Trigger — routes directly without simulated delay() loops
    fun startAiCinemaGeneration(taskTitle: String, totalSteps: Int = 5) {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _isGenerating.value = false
        _generationProgress.value = 0.0f
        if (!isGeminiAiConfigured()) {
            _generationStatusMessage.value =
                "API NOT CONFIGURED: '$taskTitle' requires a configured AI provider. Opening Editor for local timeline work."
            _currentScreen.value = AppScreen.EDITOR
        } else {
            _generationStatusMessage.value =
                "Routed '$taskTitle' to Story-to-Movie Studio for real Gemini 3.8 Flash execution."
            _currentScreen.value = AppScreen.STORY_TO_MOVIE_STUDIO
        }
    }

    // Adya Pro Local Timeline Enhancement — immediate real preset application, no simulated delay() loops
    fun runAdyaAutoFullMovieEdit() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _isGenerating.value = false
        repository.applyAdyaAutoEditEnhancements()
        _generationProgress.value = 1.0f
        _generationStatusMessage.value =
            "Applied local Adya Pro timeline enhancements. Cloud voice-clone & remote VFX require configured providers."
        _currentScreen.value = AppScreen.EDITOR
    }

    // World Class AI Movie Studio Engine Delegations & Actions

    fun applyOneClickFilmStyle(style: FilmStylePreset) {
        repository.applyOneClickFilmStyle(style)
    }

    fun lockCharacterPhoto(role: CharacterRole, photoSource: String, customName: String) {
        repository.lockCharacterPhoto(role, photoSource, customName)
    }

    fun toggleCharacterFullMovieLock(characterId: String) {
        repository.toggleCharacterFullMovieLock(characterId)
    }

    fun generateFullMovieStoryboard(scriptPrompt: String, style: FilmStylePreset) {
        repository.generateFullMovieStoryboard(scriptPrompt, style)
    }

    fun selectBackgroundEnvironment(sceneIndex: Int, bgId: String) {
        repository.selectBackgroundEnvironment(sceneIndex, bgId)
    }

    fun selectWardrobe(characterRole: CharacterRole, wardrobeItem: WardrobeItem) {
        repository.selectWardrobe(characterRole, wardrobeItem)
    }

    fun updateMusicStem(stemName: String, volume: Float) {
        repository.updateMusicStem(stemName, volume)
    }

    fun toggleMusicPreview() {
        repository.toggleMusicPreview()
    }

    fun updateVoiceClone(profileId: String, emotion: String, lang: String) {
        repository.updateVoiceClone(profileId, emotion, lang)
    }

    fun toggleDeepFakeFeature(feature: String) {
        repository.toggleDeepFakeFeature(feature)
    }

    fun selectLightingStyle(style: LightingStyle) {
        repository.applyLightingStyle(style)
    }

    fun selectLightingStyleById(styleId: String) {
        repository.applyLightingStyle(styleId)
    }

    fun updateLightingVolumetric(density: Float) {
        repository.updateLightingVolumetric(density)
    }

    fun updateLightingKelvin(kelvin: Int) {
        repository.updateLightingKelvin(kelvin)
    }

    fun toggleCinematicMotionBlur() {
        repository.toggleCinematicMotionBlur()
    }

    fun updateMotionBlurIntensity(intensity: Float) {
        repository.updateMotionBlurIntensity(intensity)
    }

    fun setMotionBlurShutterAngle(degrees: Int) {
        repository.setMotionBlurShutterAngle(degrees)
    }

    fun updateBgmVolume(volume: Float) {
        repository.updateBgmVolume(volume)
    }

    fun updateDialogueVolume(volume: Float) {
        repository.updateDialogueVolume(volume)
    }

    fun updateSfxVolume(volume: Float) {
        repository.updateSfxVolume(volume)
    }

    fun updateMasterVolume(volume: Float) {
        repository.updateMasterVolume(volume)
    }

    fun toggleChannelMute(channel: AudioChannelType) {
        repository.toggleChannelMute(channel)
    }

    fun toggleAutoDucking() {
        repository.toggleAutoDucking()
    }

    fun toggleDolbyAtmos() {
        repository.toggleDolbyAtmos()
    }

    fun toggleVocalClarity() {
        repository.toggleVocalClarity()
    }

    fun applyAudioSoundscapePreset(presetName: String) {
        repository.applyAudioSoundscapePreset(presetName)
    }

    fun updateProjectMetadata(
        title: String,
        director: String,
        productionDate: String,
        productionCompany: String = projectMetadata.value.productionCompany,
        synopsis: String = projectMetadata.value.synopsis,
        libraryCategory: String = projectMetadata.value.libraryCategory
    ) {
        repository.updateProjectMetadata(title, director, productionDate, productionCompany, synopsis, libraryCategory)
    }

    fun addGenreTag(tag: String) {
        repository.addGenreTag(tag)
    }

    fun removeGenreTag(tag: String) {
        repository.removeGenreTag(tag)
    }

    // Cinematic Export Templates / Preset Manager
    fun applyExportTemplate(templateId: String) {
        repository.applyExportTemplate(templateId)
    }

    fun saveCurrentAsExportTemplate(name: String, description: String, category: String = "Custom Master") {
        repository.saveCurrentAsExportTemplate(name, description, category)
    }

    fun deleteExportTemplate(templateId: String) {
        repository.deleteExportTemplate(templateId)
    }

    // AI Video Generation Company Partnership & 10% Revenue Share Hub
    fun updateAiPartnerRevenueShare(partnerId: String, sharePercent: Float) {
        repository.updateAiPartnerRevenueShare(partnerId, sharePercent)
    }

    fun signAiPartnerAgreement(partnerId: String) {
        repository.signAiPartnerAgreement(partnerId)
    }

    fun requestFreeAccessKey(partnerId: String) {
        repository.requestFreeAccessKey(partnerId)
    }

    fun addCustomAiPartner(companyName: String, engineModel: String, revenueShare: Float = 10.0f) {
        repository.addCustomAiPartner(companyName, engineModel, revenueShare)
    }

    // Supreme Cinema 20 Engine Navigation & Control
    fun targetScreenForEngine(engineNumber: Int): AppScreen = when (engineNumber) {
        1 -> AppScreen.PRODUCTION_CONTROL_CENTER
        2 -> AppScreen.STORY_GENERATOR
        3 -> AppScreen.SCREENPLAY_EDITOR
        4 -> AppScreen.DIALOGUE_STUDIO
        5 -> AppScreen.CHARACTER_DNA_STUDIO
        6 -> AppScreen.CHARACTER_CONSISTENCY_HUB
        7 -> AppScreen.ENGINE_07_WORLD_BUILDING
        8 -> AppScreen.SCENE_GENERATION_WORKSPACE
        9 -> AppScreen.STORYBOARD_STUDIO
        10 -> AppScreen.CREATIVE_CONTROL_ROOM
        11 -> AppScreen.IMAGE_STUDIO
        12 -> AppScreen.VIDEO_STUDIO
        13 -> AppScreen.VOICE_LIPSYNC_CONTROL_ROOM
        14 -> AppScreen.VOICE_LIPSYNC_CONTROL_ROOM
        15 -> AppScreen.MUSIC_SOUND_STUDIO
        16 -> AppScreen.MUSIC_SOUND_STUDIO
        17 -> AppScreen.VFX_CONTROL_ROOM
        18 -> AppScreen.CREATIVE_CONTROL_ROOM
        19 -> AppScreen.POST_PRODUCTION_STUDIO
        20 -> AppScreen.POST_PRODUCTION_STUDIO
        else -> AppScreen.SUPREME_ENGINES
    }

    fun navigateToEngine(engineNumber: Int) {
        repository.selectEngine(engineNumber)
        when (engineNumber) {
            10 -> _creativeControlRoomInitialTab.value = 1
            18 -> _creativeControlRoomInitialTab.value = 4
            13 -> _voiceLipSyncInitialTab.value = 0
            14 -> _voiceLipSyncInitialTab.value = 4
        }
        _currentScreen.value = targetScreenForEngine(engineNumber)
    }

    fun openCreativeControlRoom(initialTab: Int = 0) {
        _creativeControlRoomInitialTab.value = initialTab.coerceIn(0, 5)
        _currentScreen.value = AppScreen.CREATIVE_CONTROL_ROOM
    }

    fun openVoiceLipSyncControlRoom(initialTab: Int = 0) {
        _voiceLipSyncInitialTab.value = initialTab.coerceIn(0, 4)
        _currentScreen.value = AppScreen.VOICE_LIPSYNC_CONTROL_ROOM
    }

    fun navigateToEngine(name: String) {
        val clean = name.trim()
        val matched = com.example.ecosystem.CinemaEngine.fromName(clean)
            ?: com.example.ecosystem.CinemaEngine.entries.firstOrNull {
                it.displayName.contains(clean, ignoreCase = true) ||
                    clean.contains(it.displayName, ignoreCase = true)
            }
        if (matched != null) {
            navigateToEngine(matched.engineNumber)
        } else {
            _currentScreen.value = AppScreen.SUPREME_ENGINES
        }
    }

    fun selectEngine(engineNumber: Int) {
        repository.selectEngine(engineNumber)
    }

    fun createMovieProject(
        title: String,
        genre: String,
        language: String,
        durationMinutes: Int,
        visualStyle: String,
        videoQuality: String,
        synopsis: String
    ): MovieProject {
        val created = repository.createMovieProject(title, genre, language, durationMinutes, visualStyle, videoQuality, synopsis)
        _currentProjectId.value = created.id
        viewModelScope.launch {
            syncRepository.saveProject(created)
            syncRepository.initializeProjectEngines(created.id, viewModelScope)
        }
        return created
    }

    val templatePresets: List<ProjectTemplatePreset> = ProjectTemplateCatalog.presets
    val templateEngineConfigs: Map<String, TemplateEngineConfiguration>
        get() = TemplateEngineConfigMapper.presetConfigurations

    private val _lastTemplateInitialization = MutableStateFlow<TemplateInitializationResult?>(null)
    val lastTemplateInitialization: StateFlow<TemplateInitializationResult?> =
        _lastTemplateInitialization.asStateFlow()

    fun clearLastTemplateInitialization() {
        _lastTemplateInitialization.value = null
    }

    /**
     * Initializes a new Room cinematic project from a pre-defined [ProjectTemplatePreset],
     * persisting project metadata, all 20 mapped default engine settings, starter script beats,
     * calibrated color-grade LUT matrix, and camera sensor motion physics.
     */
    fun createProjectFromTemplate(
        preset: ProjectTemplatePreset,
        customTitle: String = "",
        customLanguage: String = "",
        customSynopsis: String = "",
        launchDestination: AppScreen? = AppScreen.EDITOR
    ): Pair<MovieProject, Job> {
        val resolvedTitle = customTitle.trim().ifBlank { preset.name }
        val resolvedLanguage = customLanguage.trim().ifBlank { preset.defaultLanguage }
        val resolvedSynopsis = customSynopsis.trim().ifBlank { preset.defaultSynopsis }
        val created = repository.createMovieProject(
            title = resolvedTitle,
            genre = preset.genre,
            language = resolvedLanguage,
            durationMinutes = preset.durationMinutes,
            visualStyle = preset.visualStyle,
            videoQuality = preset.videoQuality,
            synopsis = resolvedSynopsis
        ).copy(
            scenesCount = preset.scenesCount,
            status = "Template Ready (${preset.name})"
        )
        _currentProjectId.value = created.id
        _worldBuildingUiState.value = WorldBuildingUiState.Idle

        val job = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            initializeProjectFromTemplateInternal(created, preset)
        }
        if (launchDestination != null) {
            _currentScreen.value = launchDestination
        }
        return created to job
    }

    private suspend fun initializeProjectFromTemplateInternal(
        project: MovieProject,
        preset: ProjectTemplatePreset
    ) {
        val mappedConfig = TemplateEngineConfigMapper.mapPresetToEngineConfiguration(
            preset = preset,
            projectId = project.id
        )
        syncRepository.saveProject(project)
        val seededEngines = syncRepository.initializeProjectEnginesWithPreset(
            projectId = project.id,
            preset = preset,
            scope = viewModelScope
        )
        movieProductionDataRepository.saveScriptContent(
            projectId = project.id,
            projectTitle = project.title,
            scriptTitle = preset.starterScriptTitle,
            scriptContent = preset.starterScriptExcerpt
        )
        movieProductionDataRepository.saveColorGradeData(
            projectId = project.id,
            projectTitle = project.title,
            activeGrade = mappedConfig.colorGradeConfig,
            activePresetName = preset.colorGradeLutName,
            activeGenre = preset.genre
        )
        movieProductionDataRepository.saveSensorMotionConfig(
            projectId = project.id,
            projectTitle = project.title,
            config = mappedConfig.sensorMotionConfig
        )
        _sensorMotionLocalOverride.value = project.id to mappedConfig.sensorMotionConfig
        _lastTemplateInitialization.value = TemplateInitializationResult(
            projectId = project.id,
            projectTitle = project.title,
            presetId = preset.id,
            presetName = preset.name,
            configuredEngineCount = seededEngines.size
        )
    }

    fun updateOneClickParams(
        title: String,
        genre: String,
        language: String,
        duration: Int,
        idea: String,
        style: String,
        quality: String
    ) {
        repository.updateOneClickParams(title, genre, language, duration, idea, style, quality)
    }

    fun startOneClickProduction() {
        repository.startOneClickProduction()
    }

    fun advanceOneClickStep() {
        repository.advanceOneClickStep()
    }

    fun resetOneClickPipeline() {
        repository.resetOneClickPipeline()
    }


    // Master Film Style Preset Applier — applies real local film preset without simulated delay() loops
    fun runWorldClassOneClickFullMovieDirector(scriptTitle: String, style: FilmStylePreset) {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _isGenerating.value = false
        repository.applyOneClickFilmStyle(style)
        _generationProgress.value = 1.0f
        _generationStatusMessage.value = if (isGeminiAiConfigured()) {
            "Applied '${style.title}' preset for '$scriptTitle'. Use Story/Image/Video Studios for live AI synthesis."
        } else {
            "Applied '${style.title}' preset locally. Cloud AI generation is API NOT CONFIGURED."
        }
        _currentScreen.value = AppScreen.AI_STUDIO
    }

    // Room-to-Firestore Engine Project Persistence Methods
    fun setProject(projectId: String) {
        _currentProjectId.value = projectId
        viewModelScope.launch {
            syncRepository.initializeProjectEngines(projectId, viewModelScope)
            phase10Orchestrator.restoreAndRefresh(projectId)
            refreshCreativeControlRoomInternal(projectId, 1)
            refreshPhase18Workspace(projectId, 1)
            val savedWorld = worldBuildingRepository.getWorldBuilding(projectId)
            _worldBuildingUiState.value = if (savedWorld != null) {
                WorldBuildingUiState.Ready(bible = savedWorld, persistedAtEpochMs = savedWorld.generatedAtEpochMs)
            } else {
                WorldBuildingUiState.Idle
            }
            val savedProd = movieProductionDataRepository.getProjectProductionData(projectId)
            if (savedProd != null) {
                com.example.data.local.MovieProductionDataCodec
                    .decodeSensorMotion(savedProd.sensorMotionConfigJson)
                    ?.let { restoredMotion ->
                        _sensorMotionLocalOverride.value = projectId to restoredMotion
                    }
            }
        }
    }

    /**
     * Selects a Room-stored cinematic project from the Project Gallery, restores its
     * per-project editing state (engine configs, timeline, sensor motion, color grade),
     * and navigates directly into the chosen editing workspace.
     */
    fun resumeProjectWorkflow(
        projectId: String,
        destination: AppScreen = AppScreen.EDITOR
    ) {
        setProject(projectId)
        navigateTo(destination)
    }

    /**
     * Deletes a project from both Room (`movie_projects` and `movie_production_data`)
     * and the synchronized project repository.
     */
    fun deleteGalleryProject(projectId: String) {
        viewModelScope.launch {
            projectGalleryRepository.deleteProjectFromRoom(projectId)
        }
        deleteProject(projectId)
    }

    fun saveEngineState(
        engineNumber: Int,
        prompt: String,
        outputLog: String,
        progress: Float,
        status: String,
        parametersJson: String? = null
    ) {
        val module = supremeEngines.value.find { it.engineNumber == engineNumber }
        val title = module?.title ?: "Engine $engineNumber"
        val existing = engineStates.value.find { it.engineNumber == engineNumber }
        val count = (existing?.executionCount ?: 0) + 1
        val resolvedParams = parametersJson ?: existing?.parametersJson?.ifBlank { "{}" } ?: "{}"

        viewModelScope.launch {
            syncRepository.saveEngineState(
                projectId = _currentProjectId.value,
                engineNumber = engineNumber,
                engineTitle = title,
                status = status,
                inputPrompt = prompt,
                outputLog = outputLog,
                parametersJson = resolvedParams,
                progress = progress,
                executionCount = count
            )
        }
    }

    fun calibrateSensorMotionZero() {
        sensorManager.calibrateZeroPoint()
        _sensorMotionSaveMessage.value = "Sensor zero-point calibrated (Pitch/Roll/Yaw tared to 0°)."
    }

    fun startSensorMotionRecording() {
        sensorManager.startRecording()
        _sensorMotionSaveMessage.value = null
    }

    fun stopSensorMotionRecording() {
        val frames = sensorManager.stopRecording()
        val durationSec = (sensorManager.recordingDurationMs.value / 1000f)
        _sensorMotionSaveMessage.value = "Captured ${frames.size} motion keyframes (${"%.1f".format(durationSec)}s). Tap Save Motion to Project to persist."
    }

    fun clearSensorMotionRecording() {
        sensorManager.clearRecordedTake()
        _sensorMotionSaveMessage.value = "Cleared active motion take buffer."
    }

    fun replaceSensorMotionTake(frames: List<SensorMotionKeyframe>, durationMs: Long) {
        sensorManager.replaceRecordedTake(frames, durationMs)
    }

    fun saveSensorMotionConfigToProject(config: SensorMotionProjectConfig) {
        val now = System.currentTimeMillis()
        val compiledDirective = SensorMotionConfigCodec.compileCameraDirective(config)
        val finalized = config.copy(
            cameraDirectiveSummary = compiledDirective,
            savedAtEpochMs = now
        )
        val pid = _currentProjectId.value
        _sensorMotionLocalOverride.value = pid to finalized
        if (finalized.recordedKeyframes.isNotEmpty()) {
            sensorManager.replaceRecordedTake(finalized.recordedKeyframes, finalized.recordedDurationMs)
        }

        val existingParams = engineStates.value.find { it.engineNumber == 10 }?.parametersJson.orEmpty()
        val mergedParamsJson = SensorMotionConfigCodec.toJson(finalized, existingParams)
        saveEngineState(
            engineNumber = 10,
            prompt = compiledDirective,
            outputLog = "Saved Sensor Motion Engine configuration for Scene #${finalized.sceneNumber}: $compiledDirective",
            progress = 1.0f,
            status = "Active",
            parametersJson = mergedParamsJson
        )
        viewModelScope.launch {
            movieProductionDataRepository.saveSensorMotionConfig(
                projectId = pid,
                projectTitle = activeProject.value.title,
                config = finalized
            )
        }
        _sensorMotionSaveMessage.value = "Saved camera motion for Scene #${finalized.sceneNumber} to project \"${activeProject.value.title}\"."
    }

    fun applySensorMotionToVideoStudio(config: SensorMotionProjectConfig) {
        saveSensorMotionConfigToProject(config)
        val directive = SensorMotionConfigCodec.compileCameraDirective(config)
        val scene = screenplayScenes.value.find { it.sceneNumber == config.sceneNumber }
        val basePrompt = scene?.let {
            "${it.intExt} ${it.location} (${it.timeOfDay}), ${it.actionDescription}. Camera Motion: $directive"
        } ?: "Cinematic scene #${config.sceneNumber} shot with $directive"

        openVideoStudioWithHandoff(
            prompt = basePrompt,
            cameraMovement = directive,
            motionDescription = directive,
            sceneNumber = config.sceneNumber,
            sourceLabel = "Sensor Motion Engine"
        )
    }

    fun clearSensorMotionSaveMessage() {
        _sensorMotionSaveMessage.value = null
    }

    fun syncPendingStatesNow() {
        viewModelScope.launch {
            syncRepository.syncPendingOfflineStates()
        }
    }

    fun clearGoogleAuthFeedback() {
        _googleSignInError.value = null
        _googleSignInStatusMessage.value = null
    }

    fun attemptSilentGoogleSignIn(activity: Activity? = null) {
        if (authManager.currentUser.value != null) return
        authManager.attemptAutoSignIn(
            scope = viewModelScope,
            activity = activity,
            onSuccess = { user ->
                _googleSignInError.value = null
                _googleSignInStatusMessage.value = "Signed in as ${user.email ?: user.displayName ?: "Google User"}"
                syncPendingStatesNow()
            }
        )
    }

    fun signInWithGoogle(
        activity: Activity,
        onSuccess: (FirebaseUser) -> Unit = {},
        onError: (String) -> Unit = {},
        onCancelled: () -> Unit = {}
    ) {
        if (_isGoogleSignInLoading.value) return
        _isGoogleSignInLoading.value = true
        _googleSignInError.value = null
        _googleSignInStatusMessage.value = null
        authManager.signInWithGoogle(
            activity = activity,
            scope = viewModelScope,
            onSuccess = { user ->
                _isGoogleSignInLoading.value = false
                _googleSignInError.value = null
                _googleSignInStatusMessage.value = "Signed in with Google as ${user.email ?: user.displayName ?: "Creator"}."
                syncPendingStatesNow()
                onSuccess(user)
            },
            onError = { message ->
                _isGoogleSignInLoading.value = false
                _googleSignInError.value = message
                onError(message)
            },
            onCancelled = {
                _isGoogleSignInLoading.value = false
                _googleSignInStatusMessage.value = "Google Sign-In was cancelled."
                onCancelled()
            }
        )
    }

    fun signOut(onComplete: () -> Unit = {}) {
        _isGoogleSignInLoading.value = false
        _googleSignInError.value = null
        authManager.signOut(viewModelScope) {
            _googleSignInStatusMessage.value = "Signed out of Google account."
            onComplete()
        }
    }

    fun deleteAccount(
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        _isGoogleSignInLoading.value = true
        _googleSignInError.value = null
        authManager.deleteAccount(
            scope = viewModelScope,
            onSuccess = {
                _isGoogleSignInLoading.value = false
                _googleSignInStatusMessage.value = "Account permanently deleted and credentials cleared."
                onSuccess()
            },
            onError = { message ->
                _isGoogleSignInLoading.value = false
                _googleSignInError.value = message
                onError(message)
            }
        )
    }

    // ==========================================
    // PHASE 2: AI STORY INTELLIGENCE METHODS
    // ==========================================
    fun generateStory(
        movieTitle: String,
        genre: String,
        language: String,
        durationMinutes: Int,
        storyConcept: String,
        targetAudience: String,
        visualStyle: String
    ) {
        if (_isStoryGenerating.value) return
        val cleanConcept = storyConcept.trim()
        if (cleanConcept.isBlank()) {
            _storyGenerationError.value = "Please enter a story concept before generating."
            _storyGenerationStatus.value = null
            return
        }
        val cleanTitle = movieTitle.trim().ifBlank { "Untitled Film Project" }
        val targetProjectId = _currentProjectId.value
        viewModelScope.launch {
            _isStoryGenerating.value = true
            _storyGenerationError.value = null
            _storyGenerationStatus.value = null
            try {
                val result = geminiAiService.generateStory(
                    projectId = targetProjectId,
                    movieTitle = cleanTitle,
                    genre = genre,
                    language = language,
                    durationMinutes = durationMinutes,
                    storyConcept = cleanConcept,
                    targetAudience = targetAudience,
                    visualStyle = visualStyle
                )
                result.onSuccess { story ->
                    syncRepository.saveStory(story)
                    phase22Workflow.setStoryApproved(targetProjectId, approved = false)
                    saveEngineState(
                        engineNumber = 2,
                        prompt = "Story architecture for $cleanTitle ($genre, $language)",
                        outputLog = "Logline: ${story.logline}\n\nBeginning Act I: ${story.beginning.take(100)}...",
                        progress = 1.0f,
                        status = "Completed"
                    )
                    _storyGenerationStatus.value =
                        "Gemini story saved in Room DB (v40) for project '$targetProjectId'. Reopen the app anytime to restore it."
                }.onFailure { err ->
                    android.util.Log.e("CinemaStudioVM", "Gemini story generation failed", err)
                    val info = CinemaGeminiAiService.classifyGeminiFailure(err)
                    _storyGenerationError.value = info.userMessage
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("CinemaStudioVM", "Story generation or Room DB save failed", e)
                _storyGenerationError.value = e.localizedMessage
                    ?: "Failed to generate or save story to Room DB."
            } finally {
                _isStoryGenerating.value = false
            }
        }
    }

    /**
     * Runs the unified 6-engine Gemini film pre-production pipeline from a single story idea:
     * Story Intelligence -> Character Intelligence -> World Building -> Screenplay Generator ->
     * Dialogue Generator -> AI Film Director.
     */
    fun autoPrepareFilmFromStory(
        movieTitle: String,
        genre: String,
        language: String,
        durationMinutes: Int,
        storyConcept: String,
        targetAudience: String,
        visualStyle: String,
        sceneCount: Int = 2,
        maxCharacters: Int = 2
    ) {
        viewModelScope.launch {
            val resultState = geminiSixEngineCoordinator.prepareFilmFromStory(
                GeminiFilmPrepRequest(
                    projectId = _currentProjectId.value,
                    movieTitle = movieTitle,
                    genre = genre,
                    language = language,
                    durationMinutes = durationMinutes,
                    storyConcept = storyConcept,
                    targetAudience = targetAudience,
                    visualStyle = visualStyle,
                    sceneCount = sceneCount,
                    maxCharacters = maxCharacters
                )
            )
            resultState.featuredDialogue?.let { _activeHindiDialogue.value = it }
            resultState.productionPlan?.let { _lastAiProductionPlan.value = it }
            resultState.worldBible?.let { bible ->
                _worldBuildingUiState.value = WorldBuildingUiState.Ready(bible)
            }
        }
    }

    fun resetSixEngineFilmPrep() {
        geminiSixEngineCoordinator.reset()
    }

    // ==========================================
    // PHASE 22: GEMINI MOVIE INTELLIGENCE WORKFLOW METHODS
    // ==========================================
    fun clearPhase22Messages() {
        _phase22Feedback.value = null
        _phase22Error.value = null
    }

    fun brainstormOriginalMovieConcept(
        genre: String,
        language: String,
        visualStyle: String,
        seedPrompt: String = "",
        onConceptReady: (OriginalMovieConcept) -> Unit
    ) {
        viewModelScope.launch {
            _isPhase22Busy.value = true
            _phase22Error.value = null
            _phase22Feedback.value = null
            when (val outcome = phase22Workflow.brainstormOriginalConcept(genre, language, visualStyle, seedPrompt)) {
                is Phase22Outcome.Success -> {
                    _phase22Feedback.value = outcome.message
                    onConceptReady(outcome.data)
                }
                is Phase22Outcome.Failure -> {
                    _phase22Error.value = outcome.failure.userMessage
                }
            }
            _isPhase22Busy.value = false
        }
    }

    fun approveCurrentStoryForScreenplay(approved: Boolean) {
        viewModelScope.launch {
            phase22Workflow.setStoryApproved(_currentProjectId.value, approved)
            _phase22Feedback.value = if (approved) {
                "Story approved. Screenplay Generator can now convert it into continuous scenes."
            } else {
                "Story returned to draft status."
            }
            _phase22Error.value = null
        }
    }

    fun convertApprovedStoryToScreenplay(sceneCount: Int = 3) {
        viewModelScope.launch {
            _isScreenplayGenerating.value = true
            _screenplayGenerationError.value = null
            _phase22Feedback.value = null
            when (val outcome = phase22Workflow.convertApprovedStoryToScreenplay(_currentProjectId.value, sceneCount)) {
                is Phase22Outcome.Success -> {
                    _phase22Feedback.value = outcome.message
                }
                is Phase22Outcome.Failure -> {
                    _screenplayGenerationError.value = outcome.failure.userMessage
                    _phase22Error.value = outcome.failure.userMessage
                }
            }
            _isScreenplayGenerating.value = false
        }
    }

    fun regenerateScreenplaySceneWithContinuity(sceneNumber: Int, customInstruction: String = "") {
        viewModelScope.launch {
            _isScreenplayGenerating.value = true
            _screenplayGenerationError.value = null
            _phase22Feedback.value = null
            when (val outcome = phase22Workflow.regenerateIndividualScene(_currentProjectId.value, sceneNumber, customInstruction)) {
                is Phase22Outcome.Success -> {
                    _phase22Feedback.value = outcome.message
                }
                is Phase22Outcome.Failure -> {
                    _screenplayGenerationError.value = outcome.failure.userMessage
                    _phase22Error.value = outcome.failure.userMessage
                }
            }
            _isScreenplayGenerating.value = false
        }
    }

    fun toggleScreenplaySceneApproval(sceneNumber: Int, approved: Boolean) {
        viewModelScope.launch {
            phase22Workflow.setSceneApproved(_currentProjectId.value, sceneNumber, approved)
            _phase22Feedback.value = if (approved) {
                "Scene $sceneNumber approved for AI Film Director analysis."
            } else {
                "Scene $sceneNumber moved back to draft."
            }
            _phase22Error.value = null
        }
    }

    fun reviseActiveDialogue(revisionInstruction: String, targetLanguage: String) {
        val current = _activeHindiDialogue.value ?: run {
            _dialogueGenerationError.value = "Generate a dialogue first before revising it."
            return
        }
        viewModelScope.launch {
            _isDialogueGenerating.value = true
            _dialogueGenerationError.value = null
            _phase22Feedback.value = null
            when (val outcome = phase22Workflow.reviseCurrentDialogue(
                projectId = _currentProjectId.value,
                existingDialogue = current,
                revisionInstruction = revisionInstruction,
                targetLanguage = targetLanguage
            )) {
                is Phase22Outcome.Success -> {
                    _activeHindiDialogue.value = outcome.data
                    _phase22Feedback.value = outcome.message
                }
                is Phase22Outcome.Failure -> {
                    _dialogueGenerationError.value = outcome.failure.userMessage
                    _phase22Error.value = outcome.failure.userMessage
                }
            }
            _isDialogueGenerating.value = false
        }
    }

    fun generateLocalProjectCharacterWithGemini(name: String, conceptOrRole: String) {
        viewModelScope.launch {
            _isCharacterDnaGenerating.value = true
            _characterDnaGenerationError.value = null
            _phase22Feedback.value = null
            when (val outcome = phase22Workflow.generateAndPersistCharacterProfile(
                projectId = _currentProjectId.value,
                name = name,
                conceptOrRole = conceptOrRole
            )) {
                is Phase22Outcome.Success -> {
                    _phase22Feedback.value = outcome.message
                }
                is Phase22Outcome.Failure -> {
                    _characterDnaGenerationError.value = outcome.failure.userMessage
                    _phase22Error.value = outcome.failure.userMessage
                }
            }
            _isCharacterDnaGenerating.value = false
        }
    }

    fun linkCharacterToScreenplayScene(characterName: String, sceneNumber: Int) {
        viewModelScope.launch {
            when (val outcome = phase22Workflow.linkCharacterToScene(_currentProjectId.value, characterName, sceneNumber)) {
                is Phase22Outcome.Success -> {
                    _phase22Feedback.value = outcome.message
                    _phase22Error.value = null
                }
                is Phase22Outcome.Failure -> {
                    _phase22Error.value = outcome.failure.userMessage
                }
            }
        }
    }

    fun analyzeApprovedSceneWithAiDirector(sceneNumber: Int) {
        viewModelScope.launch {
            _isPhase22Busy.value = true
            _phase22Error.value = null
            _phase22Feedback.value = null
            when (val outcome = phase22Workflow.analyzeApprovedSceneForDirection(_currentProjectId.value, sceneNumber)) {
                is Phase22Outcome.Success -> {
                    _phase22Feedback.value = outcome.message
                }
                is Phase22Outcome.Failure -> {
                    _phase22Error.value = outcome.failure.userMessage
                }
            }
            _isPhase22Busy.value = false
        }
    }

    fun approveAndApplyAiDirectorProposal() {
        viewModelScope.launch {
            _isPhase22Busy.value = true
            _phase22Error.value = null
            when (val outcome = phase22Workflow.approveAndApplyDirectorProposal()) {
                is Phase22Outcome.Success -> {
                    _phase22Feedback.value = outcome.message
                }
                is Phase22Outcome.Failure -> {
                    _phase22Error.value = outcome.failure.userMessage
                }
            }
            _isPhase22Busy.value = false
        }
    }

    fun rejectAiDirectorProposal() {
        phase22Workflow.rejectDirectorProposal()
        _phase22Feedback.value = "Discarded pending AI Film Director proposal without modifying project data."
        _phase22Error.value = null
    }

    // ==========================================
    // PHASE 2: SCREENPLAY ENGINE METHODS
    // ==========================================
    fun generateScreenplayScene(
        sceneNumber: Int,
        scenePremise: String,
        movieTitle: String,
        genre: String,
        language: String
    ) {
        viewModelScope.launch {
            _isScreenplayGenerating.value = true
            _screenplayGenerationError.value = null
            val charNames = currentCharacterDnaList.value.map { it.name }
            val result = geminiAiService.generateScreenplayScene(
                projectId = _currentProjectId.value,
                sceneNumber = sceneNumber,
                scenePremise = scenePremise,
                movieTitle = movieTitle,
                genre = genre,
                language = language,
                existingCharacters = charNames
            )
            result.onSuccess { scene ->
                syncRepository.saveScreenplayScene(scene)
                saveEngineState(
                    engineNumber = 3,
                    prompt = "Screenplay Scene $sceneNumber: $scenePremise",
                    outputLog = "${scene.intExt} ${scene.location} - ${scene.timeOfDay}\n${scene.actionDescription.take(120)}...",
                    progress = 1.0f,
                    status = "Ready"
                )
                _isScreenplayGenerating.value = false
            }.onFailure { err ->
                _screenplayGenerationError.value = err.localizedMessage ?: "Failed generating scene."
                _isScreenplayGenerating.value = false
            }
        }
    }

    fun saveScreenplayScene(scene: ScreenplayScene) {
        viewModelScope.launch {
            syncRepository.saveScreenplayScene(scene)
        }
    }

    fun deleteScreenplayScene(sceneNumber: Int) {
        viewModelScope.launch {
            syncRepository.deleteScreenplayScene(_currentProjectId.value, sceneNumber)
        }
    }

    fun exportScreenplayText(projectId: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val script = syncRepository.exportScreenplayAsText(projectId)
            onResult(script)
        }
    }

    // ==========================================
    // PHASE 2: HINDI DIALOGUE ENGINE METHODS
    // ==========================================
    fun generateHindiDialogue(
        characterName: String,
        sceneContext: String,
        emotion: String,
        targetLanguage: String
    ) {
        viewModelScope.launch {
            _isDialogueGenerating.value = true
            _dialogueGenerationError.value = null
            when (val outcome = phase22Workflow.generateCharacterDialogue(
                projectId = _currentProjectId.value,
                characterName = characterName,
                sceneContext = sceneContext,
                emotion = emotion,
                targetLanguage = targetLanguage
            )) {
                is Phase22Outcome.Success -> {
                    _activeHindiDialogue.value = outcome.data
                    _phase22Feedback.value = outcome.message
                }
                is Phase22Outcome.Failure -> {
                    _dialogueGenerationError.value = outcome.failure.userMessage
                    _phase22Error.value = outcome.failure.userMessage
                }
            }
            _isDialogueGenerating.value = false
        }
    }

    // ==========================================
    // PHASE 2 + FIRESTORE: CHARACTER DNA VISUAL PROFILE STUDIO
    // ==========================================
    sealed interface CharacterDnaUiState {
        data object Unauthenticated : CharacterDnaUiState
        data object Loading : CharacterDnaUiState
        data class Ready(val profiles: List<FirestoreCharacterDnaProfile>) : CharacterDnaUiState
        data class Error(val message: String) : CharacterDnaUiState
    }

    private val _characterDnaStatusMessage = MutableStateFlow<String?>(null)
    val characterDnaStatusMessage: StateFlow<String?> = _characterDnaStatusMessage.asStateFlow()

    private val _characterDnaFirestoreError = MutableStateFlow<String?>(null)
    val characterDnaFirestoreError: StateFlow<String?> = _characterDnaFirestoreError.asStateFlow()

    private val _isCharacterDnaSaving = MutableStateFlow(false)
    val isCharacterDnaSaving: StateFlow<Boolean> = _isCharacterDnaSaving.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val characterDnaUiState: StateFlow<CharacterDnaUiState> = currentUser
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(CharacterDnaUiState.Unauthenticated)
            } else {
                characterDnaRepository.observeProfiles(user.uid)
                    .map<List<FirestoreCharacterDnaProfile>, CharacterDnaUiState> { profiles ->
                        CharacterDnaUiState.Ready(profiles)
                    }
                    .onStart { emit(CharacterDnaUiState.Loading) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        emit(
                            CharacterDnaUiState.Error(
                                rootError.message ?: "Failed synchronizing Character DNA profiles from Cloud Firestore."
                            )
                        )
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CharacterDnaUiState.Unauthenticated
        )

    /**
     * Locked Firestore Character DNA visual profiles ready for automatic injection across scenes.
     */
    val lockedFirestoreCharacterDna: StateFlow<List<FirestoreCharacterDnaProfile>> = characterDnaUiState
        .map { state ->
            when (state) {
                is CharacterDnaUiState.Ready -> state.profiles.filter { it.identityLocked }
                else -> emptyList()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    /**
     * Compiles locked Firestore Character DNA visual profiles into a unified cross-scene consistency
     * prompt block used by Storyboard, Image, and Video scene generators.
     */
    fun buildActiveCastConsistencyBlock(maxCharacters: Int = 4): String {
        val locked = lockedFirestoreCharacterDna.value
        if (locked.isNotEmpty()) {
            return locked.take(maxCharacters).joinToString("\n") { it.compiledPromptAnchor() }
        }
        val ready = (characterDnaUiState.value as? CharacterDnaUiState.Ready)?.profiles.orEmpty()
        if (ready.isNotEmpty()) {
            return ready.take(maxCharacters).joinToString("\n") { it.compiledPromptAnchor() }
        }
        return currentCharacterDnaList.value.take(maxCharacters).joinToString("; ") {
            "${it.name}: ${it.facialAppearance}, ${it.clothing}"
        }
    }

    fun saveFirestoreCharacterDna(profile: FirestoreCharacterDnaProfile) {
        viewModelScope.launch {
            _isCharacterDnaSaving.value = true
            _characterDnaFirestoreError.value = null
            _characterDnaStatusMessage.value = null
            val scoped = if (profile.projectId.isBlank()) {
                profile.copy(projectId = _currentProjectId.value)
            } else {
                profile
            }
            val result = characterDnaRepository.saveProfile(scoped)
            _isCharacterDnaSaving.value = false
            result.onSuccess { saved ->
                syncRepository.saveCharacterDna(saved.toLocalCharacterDnaProfile(_currentProjectId.value))
                _characterDnaStatusMessage.value =
                    "Saved Character DNA \"${saved.name}\" (Seed #${saved.consistencySeed}) to Cloud Firestore."
            }.onFailure { err ->
                _characterDnaFirestoreError.value =
                    err.localizedMessage ?: "Failed saving Character DNA profile to Cloud Firestore."
            }
        }
    }

    fun toggleCharacterDnaIdentityLock(profileId: String, locked: Boolean) {
        viewModelScope.launch {
            _characterDnaFirestoreError.value = null
            val result = characterDnaRepository.toggleIdentityLock(profileId, locked)
            result.onSuccess {
                _characterDnaStatusMessage.value = if (locked) {
                    "Character DNA locked for automatic cross-scene visual consistency."
                } else {
                    "Character DNA unlocked from automatic scene injection."
                }
            }.onFailure { err ->
                _characterDnaFirestoreError.value =
                    err.localizedMessage ?: "Failed updating Character DNA lock status."
            }
        }
    }

    fun deleteFirestoreCharacterDna(profileId: String) {
        viewModelScope.launch {
            _characterDnaFirestoreError.value = null
            val result = characterDnaRepository.deleteProfile(profileId)
            result.onSuccess {
                syncRepository.deleteCharacterDna(_currentProjectId.value, profileId)
                _characterDnaStatusMessage.value = "Deleted Character DNA profile from Cloud Firestore."
            }.onFailure { err ->
                _characterDnaFirestoreError.value =
                    err.localizedMessage ?: "Failed deleting Character DNA profile."
            }
        }
    }

    fun seedStarterCharacterDnaProfiles() {
        viewModelScope.launch {
            _isCharacterDnaSaving.value = true
            _characterDnaFirestoreError.value = null
            val result = characterDnaRepository.seedStarterProfiles(_currentProjectId.value)
            _isCharacterDnaSaving.value = false
            result.onSuccess { seeded ->
                seeded.forEach { profile ->
                    syncRepository.saveCharacterDna(profile.toLocalCharacterDnaProfile(_currentProjectId.value))
                }
                _characterDnaStatusMessage.value =
                    "Loaded ${seeded.size} cinematic Character DNA profiles into Cloud Firestore."
            }.onFailure { err ->
                _characterDnaFirestoreError.value =
                    err.localizedMessage ?: "Failed seeding starter Character DNA profiles."
            }
        }
    }

    fun applyCharacterDnaToSceneStudio(profile: FirestoreCharacterDnaProfile, openImageStudio: Boolean = true) {
        viewModelScope.launch {
            if (currentUser.value != null && profile.resolvedId().isNotBlank()) {
                characterDnaRepository.incrementSceneUsage(profile.resolvedId())
            }
            val anchorPrompt = profile.compiledPromptAnchor()
            _characterDnaStatusMessage.value =
                "Applied \"${profile.name}\" DNA anchor (Seed #${profile.consistencySeed}) to scene pipeline."
            if (openImageStudio) {
                openImageStudioWithHandoff(
                    prompt = anchorPrompt,
                    lightingAndCamera = profile.lightingStyle,
                    visualStyle = activeProject.value.visualStyle,
                    aspectRatio = "16:9",
                    referenceImageUri = profile.referenceImageUri,
                    sourceLabel = "Character DNA • ${profile.name}"
                )
            }
        }
    }

    fun clearCharacterDnaFeedback() {
        _characterDnaStatusMessage.value = null
        _characterDnaFirestoreError.value = null
        _characterDnaGenerationError.value = null
    }

    fun generateCharacterDna(
        name: String,
        concept: String,
        referenceBitmap: android.graphics.Bitmap? = null
    ) {
        viewModelScope.launch {
            _isCharacterDnaGenerating.value = true
            _characterDnaGenerationError.value = null
            val result = geminiAiService.generateCharacterDna(
                projectId = _currentProjectId.value,
                name = name,
                conceptOrRole = concept,
                referenceBitmap = referenceBitmap
            )
            result.onSuccess { profile ->
                syncRepository.saveCharacterDna(profile)
                if (currentUser.value != null) {
                    val firestoreProfile = FirestoreCharacterDnaProfile(
                        profileId = profile.characterId,
                        projectId = _currentProjectId.value,
                        name = profile.name,
                        role = "AI Synthesized Cast",
                        ageAppearance = profile.ageDescription,
                        facialFeatures = profile.facialAppearance,
                        hairStyle = profile.hairstyle,
                        buildAndHeight = profile.bodyAppearance,
                        signatureWardrobe = profile.clothing,
                        personality = profile.personality,
                        voiceTimbre = profile.voiceDescription,
                        consistencySeed = CharacterDnaRepository.generateDeterministicSeed(profile.name),
                        identityLocked = true,
                        styleTags = listOf("Photorealistic", "Face Lock", "Wardrobe Lock"),
                        referenceImageUri = profile.referenceImageUri
                    )
                    characterDnaRepository.saveProfile(firestoreProfile).onSuccess { saved ->
                        _characterDnaStatusMessage.value =
                            "Synthesized & synced \"${saved.name}\" DNA profile to Cloud Firestore."
                    }
                }
                saveEngineState(
                    engineNumber = 5,
                    prompt = "Character DNA profile for $name ($concept)",
                    outputLog = "Physical: ${profile.facialAppearance}\nWardrobe: ${profile.clothing}\nVoice: ${profile.voiceDescription}",
                    progress = 1.0f,
                    status = "Locked"
                )
                _isCharacterDnaGenerating.value = false
            }.onFailure { err ->
                _characterDnaGenerationError.value = err.localizedMessage ?: "Failed generating character DNA."
                _isCharacterDnaGenerating.value = false
            }
        }
    }

    fun saveCharacterDna(profile: CharacterDnaProfile) {
        viewModelScope.launch {
            syncRepository.saveCharacterDna(profile)
            if (currentUser.value != null) {
                characterDnaRepository.saveProfile(
                    FirestoreCharacterDnaProfile(
                        profileId = profile.characterId,
                        projectId = profile.projectId.ifBlank { _currentProjectId.value },
                        name = profile.name,
                        ageAppearance = profile.ageDescription,
                        facialFeatures = profile.facialAppearance,
                        hairStyle = profile.hairstyle,
                        buildAndHeight = profile.bodyAppearance,
                        signatureWardrobe = profile.clothing,
                        personality = profile.personality,
                        voiceTimbre = profile.voiceDescription,
                        consistencySeed = CharacterDnaRepository.generateDeterministicSeed(profile.name),
                        identityLocked = true,
                        referenceImageUri = profile.referenceImageUri
                    )
                )
            }
        }
    }

    fun deleteCharacterDna(characterId: String) {
        viewModelScope.launch {
            syncRepository.deleteCharacterDna(_currentProjectId.value, characterId)
            if (currentUser.value != null) {
                characterDnaRepository.deleteProfile(characterId)
            }
        }
    }

    // ==========================================
    // PHASE 2: STORYBOARD ENGINE METHODS
    // ==========================================
    fun generateStoryboardShot(
        sceneNumber: Int,
        shotNumber: Int,
        sceneContext: String,
        characterNames: List<String>,
        visualStyle: String
    ) {
        viewModelScope.launch {
            _isStoryboardGenerating.value = true
            _storyboardGenerationError.value = null
            val result = geminiAiService.generateStoryboardShot(
                projectId = _currentProjectId.value,
                sceneNumber = sceneNumber,
                shotNumber = shotNumber,
                sceneContext = sceneContext,
                characterNames = characterNames,
                visualStyle = visualStyle
            )
            result.onSuccess { shot ->
                syncRepository.saveStoryboardShot(shot)
                saveEngineState(
                    engineNumber = 9,
                    prompt = "Storyboard S${sceneNumber} Sh${shotNumber}: $sceneContext",
                    outputLog = "Camera: ${shot.cameraAngle} (${shot.cameraMovement})\nLighting: ${shot.lighting}\nImage Prompt: ${shot.imageGenerationPrompt.take(80)}...",
                    progress = 1.0f,
                    status = "Storyboarding"
                )
                _isStoryboardGenerating.value = false
            }.onFailure { err ->
                _storyboardGenerationError.value = err.localizedMessage ?: "Failed generating storyboard shot."
                _isStoryboardGenerating.value = false
            }
        }
    }

    fun saveStoryboardShot(shot: StoryboardShotEntry) {
        viewModelScope.launch {
            syncRepository.saveStoryboardShot(shot)
        }
    }

    fun updateStoryboardShot(shot: StoryboardShotEntity) {
        saveStoryboardShot(
            StoryboardShotEntry(
                id = shot.id,
                projectId = shot.projectId,
                sceneNumber = shot.sceneNumber,
                shotNumber = shot.shotNumber,
                visualDescription = shot.visualDescription,
                characterPositioning = shot.characterPositioning,
                cameraAngle = shot.cameraAngle,
                cameraMovement = shot.cameraMovement,
                lighting = shot.lighting,
                environment = shot.environment,
                imageGenerationPrompt = shot.imageGenerationPrompt,
                videoGenerationPrompt = shot.videoGenerationPrompt
            )
        )
    }

    fun generateStoryboardSceneCoverage(
        sceneNumber: Int,
        visualStyle: String = "Hollywood Nolan IMAX 70mm"
    ) {
        viewModelScope.launch {
            _isStoryboardGenerating.value = true
            _storyboardGenerationError.value = null
            val pid = _currentProjectId.value
            val scene = currentScreenplayScenes.value.find { it.sceneNumber == sceneNumber }
            val existingMaxShot = currentStoryboardShots.value
                .filter { it.sceneNumber == sceneNumber }
                .maxOfOrNull { it.shotNumber } ?: 0
            val charNames = currentCharacterDnaList.value.map { it.name }.takeIf { it.isNotEmpty() } ?: listOf("Lead Protagonist")
            val loc = scene?.location?.ifBlank { "Main Set" } ?: "Cinematic Set"
            val mood = scene?.emotionalDirection?.ifBlank { "High dramatic tension" } ?: "High dramatic tension"
            val action = scene?.actionDescription?.ifBlank { "Key dramatic beat unfolds in $loc" } ?: "Key dramatic beat unfolds in $loc"

            val coverageBeats = listOf(
                Triple(existingMaxShot + 1, "Wide Establishing Shot (18mm Anamorphic)", "Establish full geography of $loc as ${charNames.joinToString(" & ")} enter: $action"),
                Triple(existingMaxShot + 2, "Hero Medium Tracking Shot (35mm Prime)", "Follow protagonist movement and spatial blocking during $action"),
                Triple(existingMaxShot + 3, "Over-The-Shoulder Counterpoint (50mm T1.5)", "Capture confrontation tension, eye-line reaction, and subtle micro-gestures"),
                Triple(existingMaxShot + 4, "Dramatic Close-Up Hero Frame (85mm f/1.4)", "Isolate emotional resolve ($mood) with shallow depth of field and rim lighting")
            )

            var successCount = 0
            coverageBeats.forEach { (shotNo, angleLabel, beatContext) ->
                val aiRes = geminiAiService.generateStoryboardShot(
                    projectId = pid,
                    sceneNumber = sceneNumber,
                    shotNumber = shotNo,
                    sceneContext = beatContext,
                    characterNames = charNames,
                    visualStyle = visualStyle
                )
                val entry = aiRes.getOrElse {
                    StoryboardShotEntry(
                        id = "shot-$pid-s$sceneNumber-sh$shotNo",
                        projectId = pid,
                        sceneNumber = sceneNumber,
                        shotNumber = shotNo,
                        visualDescription = "$angleLabel in $loc ($mood): $beatContext",
                        characterPositioning = "${charNames.first()} positioned on rule-of-thirds hero mark",
                        cameraAngle = angleLabel,
                        cameraMovement = if (shotNo == 1) "Slow Aerial Push-In" else if (shotNo == 2) "Steadicam Follow Track" else "Controlled Micro Dolly-In",
                        lighting = "${scene?.timeOfDay ?: "NIGHT"} high-contrast chiaroscuro 6:1 rim light",
                        environment = "$loc, atmospheric haze & cinema practicals",
                        imageGenerationPrompt = "$visualStyle, $angleLabel, $loc, $beatContext, featuring ${charNames.joinToString()}, anamorphic flare, 8K cinema still",
                        videoGenerationPrompt = "$visualStyle 24fps motion, $angleLabel, $beatContext, smooth gimbal trajectory, naturalistic physics"
                    )
                }
                syncRepository.saveStoryboardShot(entry)
                successCount++
            }
            saveEngineState(
                engineNumber = 9,
                prompt = "Batch Scene #$sceneNumber Coverage ($visualStyle)",
                outputLog = "Synthesized $successCount coverage shots for Scene #$sceneNumber ($loc).",
                progress = 1.0f,
                status = "Coverage Ready"
            )
            _isStoryboardGenerating.value = false
        }
    }

    fun generateStoryboardShotImage(
        shot: StoryboardShotEntity,
        visualStyle: String = activeProject.value.visualStyle
    ): String {
        return submitImageJob(
            prompt = shot.imageGenerationPrompt.ifBlank { shot.visualDescription },
            negativePrompt = "blurry, distorted anatomy, text overlay, watermark",
            aspectRatio = "16:9",
            resolution = "1K",
            visualStyle = visualStyle,
            lightingAndCamera = "${shot.cameraAngle} • ${shot.lighting}",
            sceneId = "scene-${shot.sceneNumber}",
            sceneNumber = shot.sceneNumber,
            shotNumber = shot.shotNumber
        )
    }

    fun deleteStoryboardShot(sceneNumber: Int, shotNumber: Int) {
        viewModelScope.launch {
            syncRepository.deleteStoryboardShot(_currentProjectId.value, sceneNumber, shotNumber)
        }
    }

    // ==========================================
    // PHASE 2: PROJECT MANAGEMENT ENHANCEMENTS
    // ==========================================
    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            syncRepository.deleteProject(projectId)
            if (_currentProjectId.value == projectId) {
                val remaining = movieProjects.value.firstOrNull { it.id != projectId }
                if (remaining != null) {
                    setProject(remaining.id)
                }
            }
        }
    }

    fun updateProjectDetails(
        projectId: String,
        title: String,
        synopsis: String,
        genre: String,
        language: String,
        durationMinutes: Int,
        visualStyle: String
    ) {
        val existing = movieProjects.value.find { it.id == projectId }
        val updated = existing?.copy(
            title = title,
            synopsis = synopsis,
            genre = genre,
            language = language,
            durationMinutes = durationMinutes,
            visualStyle = visualStyle
        ) ?: MovieProject(
            id = projectId,
            title = title,
            synopsis = synopsis,
            genre = genre,
            language = language,
            durationMinutes = durationMinutes,
            visualStyle = visualStyle,
            videoQuality = "4K UHD Master",
            status = "Pre-Production",
            scenesCount = 0,
            completionPercent = 25,
            lastEdited = "Just now"
        )
        viewModelScope.launch {
            syncRepository.saveProject(updated)
        }
    }

    // ==========================================
    // PHASE 3: AI IMAGE & VIDEO STUDIO METHODS
    // ==========================================

    fun submitImageJob(
        prompt: String,
        negativePrompt: String? = null,
        character: CharacterDnaProfile? = null,
        referenceImageUri: String? = null,
        aspectRatio: String = "16:9",
        resolution: String = "1K",
        visualStyle: String = "Hollywood Nolan IMAX 70mm",
        lightingAndCamera: String = "Low-Angle 24mm Anamorphic, Chiaroscuro 8:1",
        sceneId: String? = null,
        providerId: String? = null,
        sceneNumber: Int? = null,
        shotNumber: Int? = null
    ): String {
        return jobManager.submitImageJob(
            projectId = _currentProjectId.value,
            sceneId = sceneId,
            prompt = prompt,
            negativePrompt = negativePrompt,
            characterId = character?.characterId,
            characterName = character?.name,
            characterVisualSummary = character?.let { "${it.ageDescription}, ${it.facialAppearance}, ${it.clothing}, ${it.bodyAppearance}" },
            referenceImageUri = referenceImageUri ?: character?.referenceImageUri,
            aspectRatio = aspectRatio,
            resolution = resolution,
            visualStyle = visualStyle,
            lightingAndCamera = lightingAndCamera,
            providerId = providerId ?: providerControlCenter.getDefaultProviderId(ProviderCategory.IMAGE)
                .ifBlank { providerRegistry.selectedImageProviderId.value },
            sceneNumber = sceneNumber,
            shotNumber = shotNumber
        )
    }

    fun submitVideoJob(
        prompt: String,
        firstFrameUri: String? = null,
        lastFrameUri: String? = null,
        character: CharacterDnaProfile? = null,
        cameraMovement: String = "Slow creeping push-in on 3-axis gimbal",
        motionDescription: String = "24fps motion vectors, volumetric atmospheric rain",
        lightingAndAtmosphere: String = "Amber rim light, volumetric steam, anamorphic flares",
        durationSeconds: Int = 5,
        aspectRatio: String = "16:9",
        resolution: String = "1080p",
        sceneId: String? = null,
        shotId: String? = null,
        providerId: String? = null,
        sceneNumber: Int? = null,
        shotNumber: Int? = null
    ): String {
        return jobManager.submitVideoJob(
            projectId = _currentProjectId.value,
            sceneId = sceneId,
            shotId = shotId,
            prompt = prompt,
            firstFrameUri = firstFrameUri,
            lastFrameUri = lastFrameUri,
            characterId = character?.characterId,
            characterName = character?.name,
            characterVisualSummary = character?.let { "${it.ageDescription}, ${it.facialAppearance}, ${it.clothing}" },
            cameraMovement = cameraMovement,
            motionDescription = motionDescription,
            lightingAndAtmosphere = lightingAndAtmosphere,
            durationSeconds = durationSeconds,
            aspectRatio = aspectRatio,
            resolution = resolution,
            providerId = providerId ?: providerControlCenter.getDefaultProviderId(ProviderCategory.VIDEO)
                .ifBlank { providerRegistry.selectedVideoProviderId.value },
            sceneNumber = sceneNumber,
            shotNumber = shotNumber
        )
    }

    fun openImageStudioWithHandoff(
        prompt: String,
        negativePrompt: String? = null,
        lightingAndCamera: String? = null,
        visualStyle: String? = null,
        aspectRatio: String? = null,
        referenceImageUri: String? = null,
        sceneNumber: Int? = null,
        shotNumber: Int? = null,
        sourceLabel: String = "Pipeline Handoff"
    ) {
        _pendingImageHandoff.value = PendingImageHandoff(
            prompt = prompt,
            negativePrompt = negativePrompt,
            lightingAndCamera = lightingAndCamera,
            visualStyle = visualStyle,
            aspectRatio = aspectRatio,
            referenceImageUri = referenceImageUri,
            sceneNumber = sceneNumber,
            shotNumber = shotNumber,
            sourceLabel = sourceLabel
        )
        navigateTo(AppScreen.IMAGE_STUDIO)
    }

    fun consumeImageHandoff(): PendingImageHandoff? {
        val current = _pendingImageHandoff.value
        _pendingImageHandoff.value = null
        return current
    }

    fun openVideoStudioWithHandoff(
        prompt: String,
        firstFrameUri: String? = null,
        lastFrameUri: String? = null,
        cameraMovement: String? = null,
        motionDescription: String? = null,
        lightingAndAtmosphere: String? = null,
        aspectRatio: String? = null,
        sceneNumber: Int? = null,
        shotNumber: Int? = null,
        sourceLabel: String = "Pipeline Handoff"
    ) {
        _pendingVideoHandoff.value = PendingVideoHandoff(
            prompt = prompt,
            firstFrameUri = firstFrameUri,
            lastFrameUri = lastFrameUri,
            cameraMovement = cameraMovement,
            motionDescription = motionDescription,
            lightingAndAtmosphere = lightingAndAtmosphere,
            aspectRatio = aspectRatio,
            sceneNumber = sceneNumber,
            shotNumber = shotNumber,
            sourceLabel = sourceLabel
        )
        navigateTo(AppScreen.VIDEO_STUDIO)
    }

    fun consumeVideoHandoff(): PendingVideoHandoff? {
        val current = _pendingVideoHandoff.value
        _pendingVideoHandoff.value = null
        return current
    }

    fun clearStudioActionMessage() {
        _studioActionMessage.value = null
    }

    fun saveAssetToProjectTimeline(
        assetUri: String,
        title: String,
        mediaType: String,
        durationSeconds: Int = 5,
        sceneNumber: Int? = null
    ) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val pid = _currentProjectId.value
            val matchingAsset = projectAssets.value.firstOrNull { it.assetUri == assetUri }
            if (matchingAsset != null) {
                appDatabase.generatedAssetDao().setAssetApproved(matchingAsset.assetId, true)
            }
            val trackType = if (mediaType.uppercase() == "AUDIO") {
                EditorTrackType.CHARACTER_DIALOGUE
            } else {
                EditorTrackType.MAIN_VIDEO
            }
            val existingOnTrack = appDatabase.editorTimelineDao().getClipsForTrack(pid, trackType)
            val nextStartMs = existingOnTrack.maxOfOrNull { it.startOffsetMs + it.durationMs } ?: 0L
            val resolvedPath = android.net.Uri.parse(assetUri).path ?: assetUri
            appDatabase.editorTimelineDao().insertClip(
                EditorTimelineClip(
                    projectId = pid,
                    trackType = trackType,
                    title = title,
                    filePath = resolvedPath,
                    startOffsetMs = nextStartMs,
                    durationMs = (durationSeconds.coerceAtLeast(1) * 1000L),
                    sceneNumber = sceneNumber,
                    sortOrder = existingOnTrack.size
                )
            )
            _studioActionMessage.value = "Saved & added '$title' to ${trackType.title} at ${nextStartMs / 1000}s."
        }
    }

    fun exportLocalMp4ToSharedMovies(assetUriOrPath: String, title: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val trimmed = assetUriOrPath.trim()
            if (trimmed.isBlank()) {
                _studioActionMessage.value = "Cannot export MP4: empty video URI."
                return@launch
            }
            if (trimmed.startsWith("content://", ignoreCase = true)) {
                _studioActionMessage.value = "Video is already stored in Android MediaStore / SAF: $trimmed"
                return@launch
            }
            val path = android.net.Uri.parse(trimmed).path ?: trimmed
            val file = File(path)
            if (!file.exists() || file.length() == 0L) {
                _studioActionMessage.value = "Cannot export MP4: local file not found at $path"
                return@launch
            }
            val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36)
                .ifBlank { "adya_clip" } + "_${System.currentTimeMillis()}.mp4"
            val exported = phase19RenderManager.copyMp4ToSharedMediaStore(
                file,
                safeName,
                activeProject.value.title
            )
            _studioActionMessage.value = if (!exported.isNullOrBlank()) {
                "Exported MP4 to Movies: $safeName"
            } else {
                "Saved MP4 locally: ${file.absolutePath}"
            }
        }
    }

    fun renderLocalMediaCodecVideo(
        prompt: String,
        visualStyle: String,
        durationSeconds: Int = 5,
        resolution: String = "1080p",
        aspectRatio: String = "16:9",
        sceneNumber: Int? = null
    ) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _studioActionMessage.value = "Starting on-device MediaCodec H.264 render (${durationSeconds}s • $aspectRatio @ 24fps)..."
            val pid = _currentProjectId.value
            val result = apiKeySentinelEngine.generateDirectVideo(
                prompt = prompt,
                visualStyle = visualStyle,
                durationSeconds = durationSeconds,
                resolution = resolution,
                aspectRatio = aspectRatio
            )
            result.onSuccess { delivered ->
                val asset = GeneratedAssetEntity(
                    assetId = "asset-local-vid-${System.currentTimeMillis()}",
                    projectId = pid,
                    sceneId = sceneNumber?.let { "scene-$it" },
                    sceneNumber = sceneNumber,
                    shotNumber = null,
                    title = "On-Device H.264 MP4 (${delivered.durationSeconds}s • $aspectRatio)",
                    mediaType = GenerationMediaType.VIDEO.name,
                    assetUri = delivered.videoUri,
                    thumbnailUri = delivered.thumbnailUri,
                    providerName = "${delivered.providerName} (Local MediaCodec)",
                    prompt = delivered.prompt,
                    aspectRatio = aspectRatio,
                    resolution = delivered.resolution,
                    durationSeconds = delivered.durationSeconds,
                    createdAt = System.currentTimeMillis(),
                    isApproved = true,
                    fileSizeBytes = delivered.fileSizeBytes
                )
                appDatabase.generatedAssetDao().insertAsset(asset)
                _studioActionMessage.value = "Rendered playable H.264 MP4 (${delivered.resolution}, ${delivered.fileSizeBytes / 1024} KB)."
            }.onFailure { err ->
                _studioActionMessage.value = "Local MediaCodec render failed: ${err.message}"
            }
        }
    }

    private val ltxZeroGpuVideoAdapter = com.example.ai.providers.LtxZeroGpuVideoAdapter()

    private val _isGeneratingFreeAiVideo = MutableStateFlow(false)
    val isGeneratingFreeAiVideo: StateFlow<Boolean> = _isGeneratingFreeAiVideo.asStateFlow()

    private val _freeAiVideoProgress = MutableStateFlow(0f)
    val freeAiVideoProgress: StateFlow<Float> = _freeAiVideoProgress.asStateFlow()

    private val _freeAiVideoStatusMessage = MutableStateFlow("")
    val freeAiVideoStatusMessage: StateFlow<String> = _freeAiVideoStatusMessage.asStateFlow()

    private val _freeAiVideoError = MutableStateFlow<String?>(null)
    val freeAiVideoError: StateFlow<String?> = _freeAiVideoError.asStateFlow()

    private val _latestFreeAiVideoArtifact = MutableStateFlow<com.example.ai.providers.VerifiedAiVideoArtifact?>(null)
    val latestFreeAiVideoArtifact: StateFlow<com.example.ai.providers.VerifiedAiVideoArtifact?> = _latestFreeAiVideoArtifact.asStateFlow()

    private var freeAiVideoJob: kotlinx.coroutines.Job? = null

    fun clearFreeAiVideoError() {
        _freeAiVideoError.value = null
    }

    fun cancelFreeAiVideoGeneration() {
        freeAiVideoJob?.cancel()
        freeAiVideoJob = null
        _isGeneratingFreeAiVideo.value = false
        _freeAiVideoProgress.value = 0f
        _freeAiVideoStatusMessage.value = "ZeroGPU AI video generation cancelled."
        _studioActionMessage.value = "Cancelled LTX-Video ZeroGPU request."
    }

    fun generateFreeLtxAiVideo(
        prompt: String,
        aspectRatio: String = "16:9",
        durationSeconds: Int = 2,
        sceneNumber: Int? = null
    ) {
        if (_isGeneratingFreeAiVideo.value) return
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) {
            _freeAiVideoError.value = "Prompt cannot be blank."
            return
        }
        freeAiVideoJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isGeneratingFreeAiVideo.value = true
            _freeAiVideoError.value = null
            _freeAiVideoProgress.value = 0.05f
            _freeAiVideoStatusMessage.value = "Connecting to LTX-Video ZeroGPU (₹0.00)..."
            _studioActionMessage.value = "Submitting real AI Text-to-Video request to LTX-Video ZeroGPU..."

            try {
                val pid = _currentProjectId.value
                val result = ltxZeroGpuVideoAdapter.generateRealAiVideo(
                    context = getApplication(),
                    prompt = cleanPrompt,
                    aspectRatio = aspectRatio,
                    durationSeconds = durationSeconds.coerceIn(1, 5),
                    onProgress = { pct, msg ->
                        _freeAiVideoProgress.value = pct
                        _freeAiVideoStatusMessage.value = msg
                    }
                )
                result.onSuccess { artifact ->
                    val durSec = ((artifact.durationMs + 500L) / 1000L).toInt().coerceAtLeast(1)
                    val resLabel = if (artifact.width > 0 && artifact.height > 0) {
                        "${artifact.width}x${artifact.height}"
                    } else {
                        com.example.ai.providers.LtxZeroGpuVideoAdapter.resolveDimensions(aspectRatio)
                            .let { (w, h) -> "${w}x${h}" }
                    }
                    val asset = GeneratedAssetEntity(
                        assetId = "asset-ltx-ai-${System.currentTimeMillis()}",
                        projectId = pid,
                        sceneId = sceneNumber?.let { "scene-$it" },
                        sceneNumber = sceneNumber,
                        shotNumber = null,
                        title = "LTX-Video Real AI (${durSec}s • $resLabel • Silent)",
                        mediaType = GenerationMediaType.VIDEO.name,
                        assetUri = artifact.uri,
                        thumbnailUri = artifact.uri,
                        providerName = "LTX-Video ZeroGPU (Free Real AI • ₹0.00)",
                        prompt = cleanPrompt,
                        aspectRatio = aspectRatio,
                        resolution = resLabel,
                        durationSeconds = durSec,
                        createdAt = System.currentTimeMillis(),
                        isApproved = true,
                        fileSizeBytes = artifact.sizeBytes
                    )
                    appDatabase.generatedAssetDao().insertAsset(asset)
                    _latestFreeAiVideoArtifact.value = artifact
                    _freeAiVideoProgress.value = 1f
                    _freeAiVideoStatusMessage.value = "Verified AI MP4 ready ($resLabel, ${artifact.sizeBytes / 1024} KB • SHA-256 ${artifact.sha256.take(10)})."
                    _studioActionMessage.value = "Real AI video generated via LTX-Video ZeroGPU ($resLabel, ${artifact.sizeBytes / 1024} KB, silent clip)."
                }.onFailure { err ->
                    val msg = err.message ?: "LTX-Video ZeroGPU generation failed."
                    _freeAiVideoError.value = msg
                    _freeAiVideoStatusMessage.value = "ZeroGPU error: $msg"
                    _studioActionMessage.value = "Real AI video failed (no fake fallback used): $msg"
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } finally {
                _isGeneratingFreeAiVideo.value = false
                freeAiVideoJob = null
            }
        }
    }

    fun cancelJob(jobId: String) {
        jobManager.cancelJob(jobId)
    }

    fun retryJob(jobId: String) {
        jobManager.retryJob(jobId)
    }

    fun setAssetApproved(assetId: String, approved: Boolean) {
        viewModelScope.launch {
            appDatabase.generatedAssetDao().setAssetApproved(assetId, approved)
        }
    }

    fun deleteAsset(assetId: String) {
        viewModelScope.launch {
            appDatabase.generatedAssetDao().deleteAsset(assetId)
        }
    }

    fun selectCharacterForGeneration(character: CharacterDnaProfile?) {
        selectedCharacterForGeneration.value = character
    }

    fun selectSceneForWorkspace(sceneNumber: Int) {
        selectedSceneForWorkspace.value = sceneNumber
    }

    fun selectImageProvider(providerId: String) {
        providerRegistry.setSelectedImageProvider(providerId)
        viewModelScope.launch {
            providerControlCenter.setDefaultProviderForCategory(ProviderCategory.IMAGE, providerId)
        }
    }

    fun selectVideoProvider(providerId: String) {
        providerRegistry.setSelectedVideoProvider(providerId)
        viewModelScope.launch {
            providerControlCenter.setDefaultProviderForCategory(ProviderCategory.VIDEO, providerId)
        }
    }

    fun saveProviderConfig(
        providerId: String,
        apiKey: String,
        endpointUrl: String,
        isEnabled: Boolean = true,
        notes: String = ""
    ) {
        viewModelScope.launch {
            val res = providerControlCenter.saveProviderCredentials(
                providerId = providerId,
                rawApiKey = apiKey,
                endpointUrl = endpointUrl.trim(),
                isEnabled = isEnabled,
                notes = notes
            )
            _providerControlFeedback.value = res.fold(
                onSuccess = { "Encrypted credentials & endpoint saved for '$providerId' in Android Keystore." },
                onFailure = { "Config error: ${it.localizedMessage}" }
            )
        }
    }

    fun refreshProviderControlCenter() {
        viewModelScope.launch {
            providerControlCenter.refreshCatalog()
            providerAvailabilityManager.refreshAvailability()
        }
    }

    fun testLiveProviderConnection(providerId: String) {
        val isGeminiProbe = providerId.contains("gemini", ignoreCase = true)
        if (isGeminiProbe && activeGeminiProbeJob?.isActive == true) {
            return
        }
        val job = viewModelScope.launch {
            if (isGeminiProbe) _isTestingGeminiProvider.value = true
            try {
                _providerControlFeedback.value = "Testing live connection for '$providerId'..."
                val tested = providerControlCenter.testProviderConnection(providerId)
                val capturedDiagnostic = if (tested.isFirebaseManaged) {
                    providerControlCenter.lastGeminiDiagnostic.value
                } else null
                if (capturedDiagnostic != null) {
                    _geminiProbeDiagnostic.value = capturedDiagnostic
                }
                val managed = com.example.ai.providers.ManagedStudioProvider.entries
                    .firstOrNull { it.providerId == providerId }
                if (managed != null) {
                    val syncedOutcome = when (tested.status) {
                        LiveProviderStatus.CONNECTED ->
                            com.example.ai.providers.ProviderProbeOutcome.VerifiedReady(
                                latencyMs = capturedDiagnostic?.latencyMs ?: 1L,
                                detail = tested.statusMessage,
                                diagnostic = capturedDiagnostic
                            )
                        LiveProviderStatus.NOT_CONFIGURED ->
                            com.example.ai.providers.ProviderProbeOutcome.ApiNotConfigured(
                                reason = tested.statusMessage,
                                diagnostic = capturedDiagnostic
                            )
                        LiveProviderStatus.UNAVAILABLE ->
                            com.example.ai.providers.ProviderProbeOutcome.Offline(
                                reason = tested.statusMessage,
                                diagnostic = capturedDiagnostic
                            )
                        else ->
                            com.example.ai.providers.ProviderProbeOutcome.Failed(
                                error = tested.lastError ?: tested.statusMessage,
                                latencyMs = capturedDiagnostic?.latencyMs ?: 0L,
                                diagnostic = capturedDiagnostic
                            )
                    }
                    providerAvailabilityManager.syncExternalProbeOutcome(managed, syncedOutcome)
                } else {
                    providerAvailabilityManager.refreshAvailability()
                }
                _providerControlFeedback.value = "${tested.name}: ${tested.status.label} — ${tested.statusMessage}"
            } finally {
                if (isGeminiProbe) {
                    _isTestingGeminiProvider.value = false
                    activeGeminiProbeJob = null
                }
            }
        }
        if (isGeminiProbe) {
            activeGeminiProbeJob = job
        }
    }

    fun testProviderAvailability(provider: com.example.ai.providers.ManagedStudioProvider) {
        val isGemini = provider == com.example.ai.providers.ManagedStudioProvider.GEMINI
        if (isGemini && activeGeminiProbeJob?.isActive == true) {
            return
        }
        val job = viewModelScope.launch {
            if (isGemini) _isTestingGeminiProvider.value = true
            try {
                _providerControlFeedback.value = "Running fast streaming connection test for ${provider.displayName}..."
                val entry = providerAvailabilityManager.testProviderConnection(provider)
                if (isGemini) {
                    _geminiProbeDiagnostic.value = providerAvailabilityManager.lastGeminiDiagnostic.value
                    val mappedStatus = when (entry.status) {
                        com.example.ai.providers.ProviderAvailabilityStatus.READY -> LiveProviderStatus.CONNECTED
                        com.example.ai.providers.ProviderAvailabilityStatus.OFFLINE -> LiveProviderStatus.UNAVAILABLE
                        com.example.ai.providers.ProviderAvailabilityStatus.API_NOT_CONFIGURED -> LiveProviderStatus.NOT_CONFIGURED
                        com.example.ai.providers.ProviderAvailabilityStatus.CONNECTION_FAILED -> LiveProviderStatus.FAILED
                        com.example.ai.providers.ProviderAvailabilityStatus.NOT_TESTED -> LiveProviderStatus.NOT_TESTED
                    }
                    providerControlCenter.syncExternalProbeResult(
                        providerId = provider.providerId,
                        status = mappedStatus,
                        message = entry.detailMessage,
                        errorDetail = entry.lastError
                    )
                } else {
                    providerControlCenter.refreshCatalog()
                }
                _providerControlFeedback.value = "${entry.provider.displayName}: ${entry.status.label} — ${entry.detailMessage}"
            } finally {
                if (isGemini) {
                    _isTestingGeminiProvider.value = false
                    activeGeminiProbeJob = null
                }
            }
        }
        if (isGemini) {
            activeGeminiProbeJob = job
        }
    }

    fun setDefaultProviderForCategory(category: ProviderCategory, providerId: String) {
        viewModelScope.launch {
            providerControlCenter.setDefaultProviderForCategory(category, providerId)
            if (category == ProviderCategory.IMAGE) {
                providerRegistry.setSelectedImageProvider(providerId)
            } else if (category == ProviderCategory.VIDEO) {
                providerRegistry.setSelectedVideoProvider(providerId)
            }
            _providerControlFeedback.value = "Default ${category.displayName} set to '$providerId'."
        }
    }

    fun toggleProviderEnabled(providerId: String, enabled: Boolean) {
        viewModelScope.launch {
            providerControlCenter.setProviderEnabled(providerId, enabled)
            _providerControlFeedback.value = "'$providerId' ${if (enabled) "enabled" else "disabled"}."
        }
    }

    fun removeProviderConfiguration(providerId: String) {
        viewModelScope.launch {
            providerControlCenter.removeProviderConfig(providerId)
            _providerControlFeedback.value = "Removed credentials for '$providerId' from Keystore & Room."
        }
    }

    fun addCustomProvider(
        name: String,
        category: ProviderCategory,
        engineModel: String,
        endpointUrl: String,
        rawApiKey: String,
        pricingLabel: String = "Custom HTTPS Proxy"
    ) {
        viewModelScope.launch {
            val res = providerControlCenter.addCustomProvider(
                name = name,
                category = category,
                engineModel = engineModel,
                endpointUrl = endpointUrl,
                rawApiKey = rawApiKey,
                pricingLabel = pricingLabel
            )
            _providerControlFeedback.value = res.fold(
                onSuccess = { "Added custom provider '${it.name}' (${it.category.displayName})." },
                onFailure = { "Failed adding provider: ${it.localizedMessage}" }
            )
        }
    }

    fun updateBudgetProtection(config: BudgetProtectionConfig) {
        ApiUsageTracker.getInstance().updateBudgetConfig(config)
        _providerControlFeedback.value = "Updated budget cap ($${"%.2f".format(config.monthlyBudgetUsd)}/mo, ${config.dailyRequestLimit} req/day)."
    }

    fun clearProviderControlFeedback() {
        _providerControlFeedback.value = null
    }

    fun improveCurrentStory(directorNotes: String) {
        val story = currentStory.value
        if (story == null) {
            _geminiToolError.value = "Generate or select a story first before running AI Story Improvement."
            return
        }
        viewModelScope.launch {
            _isGeminiToolBusy.value = true
            _geminiToolError.value = null
            _geminiToolStatus.value = null
            val domainStory = AiStoryIntelligence(
                projectId = story.projectId,
                movieTitle = story.movieTitle,
                genre = story.genre,
                language = story.language,
                durationMinutes = story.durationMinutes,
                storyConcept = story.storyConcept,
                targetAudience = story.targetAudience,
                visualStyle = story.visualStyle,
                logline = story.logline,
                synopsis = story.synopsis,
                completeStory = story.completeStory,
                beginning = story.beginning,
                middle = story.middle,
                climax = story.climax,
                ending = story.ending
            )
            val res = geminiAiService.improveStory(
                existingStory = domainStory,
                directorNotes = directorNotes.ifBlank { "Sharpen pacing, dialogue hook, and visual climax intensity." }
            )
            _isGeminiToolBusy.value = false
            res.onSuccess { improved ->
                syncRepository.saveStory(improved)
                _geminiToolStatus.value = "Story improved cleanly via Gemini 3.8 Flash."
            }.onFailure { err ->
                _geminiToolError.value = err.localizedMessage ?: "Gemini story improvement failed."
            }
        }
    }

    fun generateSceneBreakdownFromStory(sceneCount: Int = 5) {
        val story = currentStory.value
        if (story == null) {
            _geminiToolError.value = "Generate a story first before running Scene Breakdown."
            return
        }
        viewModelScope.launch {
            _isGeminiToolBusy.value = true
            _geminiToolError.value = null
            _geminiToolStatus.value = null
            val res = geminiAiService.generateSceneBreakdown(
                movieTitle = story.movieTitle,
                genre = story.genre,
                language = story.language,
                storyArc = story.completeStory.ifBlank { story.synopsis },
                sceneCount = sceneCount
            )
            _isGeminiToolBusy.value = false
            res.onSuccess { items ->
                _lastSceneBreakdowns.value = items
                _geminiToolStatus.value = "Generated ${items.size} structured scene breakdowns via Gemini 3.8 Flash."
            }.onFailure { err ->
                _geminiToolError.value = err.localizedMessage ?: "Scene breakdown failed."
            }
        }
    }

    fun generateMediaPromptsForScene(
        sceneTitle: String,
        sceneAction: String,
        visualStyle: String
    ) {
        viewModelScope.launch {
            _isGeminiToolBusy.value = true
            _geminiToolError.value = null
            _geminiToolStatus.value = null
            val dnaSummary = buildActiveCastConsistencyBlock(maxCharacters = 3)
                .ifBlank { "Cinematic protagonist silhouette" }
            lockedFirestoreCharacterDna.value.take(3).forEach { lockedProfile ->
                characterDnaRepository.incrementSceneUsage(lockedProfile.resolvedId())
            }
            val res = geminiAiService.generateImageAndVideoPrompts(
                sceneTitle = sceneTitle.ifBlank { "Key Dramatic Scene" },
                sceneAction = sceneAction.ifBlank { currentStory.value?.climax ?: "Rain-swept hero confrontation" },
                characterDnaSummary = dnaSummary,
                visualStyle = visualStyle
            )
            _isGeminiToolBusy.value = false
            res.onSuccess { bundle ->
                _lastMediaPromptBundle.value = bundle
                _geminiToolStatus.value = "Generated synchronized Image + Video motion prompts."
            }.onFailure { err ->
                _geminiToolError.value = err.localizedMessage ?: "Media prompt generation failed."
            }
        }
    }

    fun generateAiProductionPlan(budgetTier: String = "Balanced Cloud + On-Device Hybrid") {
        val story = currentStory.value
        viewModelScope.launch {
            _isGeminiToolBusy.value = true
            _geminiToolError.value = null
            _geminiToolStatus.value = null
            val res = geminiAiService.generateProductionPlan(
                movieTitle = story?.movieTitle ?: "Active Cinema Production",
                genre = story?.genre ?: "Action Drama",
                language = story?.language ?: "Hindi",
                durationMinutes = story?.durationMinutes ?: 120,
                sceneCount = currentScreenplayScenes.value.size.coerceAtLeast(5),
                budgetTier = budgetTier
            )
            _isGeminiToolBusy.value = false
            res.onSuccess { plan ->
                _lastAiProductionPlan.value = plan
                _geminiToolStatus.value = "Executive AI Production Plan built via Gemini 3.8 Flash."
            }.onFailure { err ->
                _geminiToolError.value = err.localizedMessage ?: "Production planning failed."
            }
        }
    }

    // ==========================================
    // PHASE 3+: VIDEO RENDERING & EXPORT (ENGINE 20)
    // ==========================================

    fun startVideoExport(options: RenderExportOptions = RenderExportOptions()) {
        videoExportService.startExport(_currentProjectId.value, options)
    }

    fun exportCustomComposition(
        assetInputs: List<CompositionAssetInput>,
        outputFileName: String? = null,
        options: RenderExportOptions = RenderExportOptions(),
        onComplete: (Result<File>) -> Unit = {}
    ) {
        videoExportService.exportCompositionSequence(assetInputs, outputFileName, options, onComplete)
    }

    fun cancelVideoExport() {
        videoExportService.cancelExport()
    }

    fun resetVideoExportState() {
        videoExportService.resetState()
    }

    // ==========================================
    // CLOUD FIRESTORE CINEMA EXPORT PRESETS
    // ==========================================

    sealed interface ExportPresetsUiState {
        data object Unauthenticated : ExportPresetsUiState
        data object Loading : ExportPresetsUiState
        data class Ready(val presets: List<FirestoreExportPreset>) : ExportPresetsUiState
        data class Error(val message: String) : ExportPresetsUiState
    }

    private val _activeExportPreset = MutableStateFlow<FirestoreExportPreset?>(null)
    val activeExportPreset: StateFlow<FirestoreExportPreset?> = _activeExportPreset.asStateFlow()

    private val _isSavingExportPreset = MutableStateFlow(false)
    val isSavingExportPreset: StateFlow<Boolean> = _isSavingExportPreset.asStateFlow()

    private val _exportPresetStatusMessage = MutableStateFlow<String?>(null)
    val exportPresetStatusMessage: StateFlow<String?> = _exportPresetStatusMessage.asStateFlow()

    private val _exportPresetErrorMessage = MutableStateFlow<String?>(null)
    val exportPresetErrorMessage: StateFlow<String?> = _exportPresetErrorMessage.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val exportPresetsUiState: StateFlow<ExportPresetsUiState> = currentUser
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(ExportPresetsUiState.Unauthenticated)
            } else {
                exportPresetRepository.observePresets(user.uid)
                    .map<List<FirestoreExportPreset>, ExportPresetsUiState> { presets ->
                        if (_activeExportPreset.value == null) {
                            _activeExportPreset.value = presets.firstOrNull { it.isDefault } ?: presets.firstOrNull()
                        }
                        ExportPresetsUiState.Ready(presets)
                    }
                    .onStart { emit(ExportPresetsUiState.Loading) }
                    .catch { err ->
                        emit(
                            ExportPresetsUiState.Error(
                                err.localizedMessage ?: "Failed synchronizing export presets from Cloud Firestore."
                            )
                        )
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = if (authManager.currentUser.value == null) {
                ExportPresetsUiState.Unauthenticated
            } else {
                ExportPresetsUiState.Loading
            }
        )

    fun saveExportPreset(
        preset: FirestoreExportPreset,
        onSaved: (FirestoreExportPreset) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSavingExportPreset.value = true
            _exportPresetErrorMessage.value = null
            _exportPresetStatusMessage.value = null

            val result = exportPresetRepository.savePreset(preset)
            _isSavingExportPreset.value = false
            result.onSuccess { saved ->
                _activeExportPreset.value = saved
                _exportPresetStatusMessage.value = "Saved \"${saved.name}\" (${saved.formattedSpecSummary()}) to Firestore."
                onSaved(saved)
            }.onFailure { err ->
                _exportPresetErrorMessage.value = err.localizedMessage ?: "Failed saving export preset to Firestore."
            }
        }
    }

    fun setDefaultExportPreset(presetId: String) {
        viewModelScope.launch {
            _exportPresetErrorMessage.value = null
            val result = exportPresetRepository.setDefaultPreset(presetId)
            result.onSuccess {
                _exportPresetStatusMessage.value = "Updated default studio export preset."
            }.onFailure { err ->
                _exportPresetErrorMessage.value = err.localizedMessage ?: "Failed setting default preset."
            }
        }
    }

    fun deleteExportPreset(presetId: String) {
        viewModelScope.launch {
            _exportPresetErrorMessage.value = null
            val result = exportPresetRepository.deletePreset(presetId)
            result.onSuccess {
                if (_activeExportPreset.value?.presetId == presetId || _activeExportPreset.value?.id == presetId) {
                    _activeExportPreset.value = null
                }
                _exportPresetStatusMessage.value = "Deleted export preset from Firestore."
            }.onFailure { err ->
                _exportPresetErrorMessage.value = err.localizedMessage ?: "Failed deleting preset."
            }
        }
    }

    fun seedStarterExportPresets() {
        viewModelScope.launch {
            _isSavingExportPreset.value = true
            _exportPresetErrorMessage.value = null
            val result = exportPresetRepository.seedStarterPresets()
            _isSavingExportPreset.value = false
            result.onSuccess { count ->
                _exportPresetStatusMessage.value = "Loaded $count cinema master presets into Cloud Firestore."
            }.onFailure { err ->
                _exportPresetErrorMessage.value = err.localizedMessage ?: "Failed seeding starter presets."
            }
        }
    }

    fun applyExportPreset(preset: FirestoreExportPreset) {
        _activeExportPreset.value = preset
        _exportPresetStatusMessage.value = "Applied \"${preset.name}\" to Cinema Render Engine."
    }

    fun clearExportPresetFeedback() {
        _exportPresetStatusMessage.value = null
        _exportPresetErrorMessage.value = null
    }

    // ==========================================
    // CLOUD FIRESTORE PROJECT DASHBOARD
    // ==========================================

    sealed interface ProjectDashboardUiState {
        data object Unauthenticated : ProjectDashboardUiState
        data object Loading : ProjectDashboardUiState
        data class Ready(val projects: List<FirestoreMovieProject>) : ProjectDashboardUiState
        data class Error(val message: String) : ProjectDashboardUiState
    }

    private val _isSavingProject = MutableStateFlow(false)
    val isSavingProject: StateFlow<Boolean> = _isSavingProject.asStateFlow()

    private val _projectDashboardStatusMessage = MutableStateFlow<String?>(null)
    val projectDashboardStatusMessage: StateFlow<String?> = _projectDashboardStatusMessage.asStateFlow()

    private val _projectDashboardErrorMessage = MutableStateFlow<String?>(null)
    val projectDashboardErrorMessage: StateFlow<String?> = _projectDashboardErrorMessage.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val projectDashboardUiState: StateFlow<ProjectDashboardUiState> = currentUser
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(ProjectDashboardUiState.Unauthenticated)
            } else {
                projectRepository.observeRecentProjects(user.uid)
                    .map<List<FirestoreMovieProject>, ProjectDashboardUiState> { projects ->
                        ProjectDashboardUiState.Ready(projects)
                    }
                    .onStart { emit(ProjectDashboardUiState.Loading) }
                    .catch { err ->
                        emit(
                            ProjectDashboardUiState.Error(
                                err.localizedMessage ?: "Failed fetching recent projects from Cloud Firestore."
                            )
                        )
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = if (authManager.currentUser.value == null) {
                ProjectDashboardUiState.Unauthenticated
            } else {
                ProjectDashboardUiState.Loading
            }
        )

    fun saveCloudProject(
        project: FirestoreMovieProject,
        activateAndNavigateTo: AppScreen? = null,
        onSaved: (FirestoreMovieProject) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSavingProject.value = true
            _projectDashboardErrorMessage.value = null
            _projectDashboardStatusMessage.value = null

            val result = projectRepository.saveProject(project)
            _isSavingProject.value = false

            result.onSuccess { saved ->
                val resolvedId = saved.resolvedId()
                setProject(resolvedId)
                repository.updateProjectMetadata(
                    title = saved.title,
                    director = saved.director,
                    productionDate = "2026-11-12",
                    synopsis = saved.synopsis
                )
                _projectDashboardStatusMessage.value = "Saved \"${saved.title}\" to Cloud Firestore."
                onSaved(saved)
                if (activateAndNavigateTo != null) {
                    navigateTo(activateAndNavigateTo)
                }
            }.onFailure { err ->
                _projectDashboardErrorMessage.value =
                    err.localizedMessage ?: "Failed saving cinematic project to Firestore."
            }
        }
    }

    fun continueEditingProject(
        project: FirestoreMovieProject,
        targetScreen: AppScreen = AppScreen.EDITOR
    ) {
        val resolvedId = project.resolvedId()
        setProject(resolvedId)
        repository.updateProjectMetadata(
            title = project.title,
            director = project.director,
            productionDate = "2026-11-12",
            synopsis = project.synopsis
        )
        viewModelScope.launch {
            projectRepository.touchProjectActivity(resolvedId)
        }
        _projectDashboardStatusMessage.value = "Loaded \"${project.title}\" into studio workspace."
        navigateTo(targetScreen)
    }

    fun deleteCloudProject(projectId: String) {
        viewModelScope.launch {
            _projectDashboardErrorMessage.value = null
            val result = projectRepository.deleteProject(projectId)
            result.onSuccess {
                syncRepository.deleteProject(projectId)
                if (_currentProjectId.value == projectId) {
                    val remaining = movieProjects.value.firstOrNull { it.id != projectId }
                    if (remaining != null) {
                        setProject(remaining.id)
                    }
                }
                _projectDashboardStatusMessage.value = "Deleted project from Cloud Firestore."
            }.onFailure { err ->
                _projectDashboardErrorMessage.value =
                    err.localizedMessage ?: "Failed deleting project from Firestore."
            }
        }
    }

    fun seedStarterCloudProjects() {
        viewModelScope.launch {
            _isSavingProject.value = true
            _projectDashboardErrorMessage.value = null
            val result = projectRepository.seedStarterProjects()
            _isSavingProject.value = false
            result.onSuccess { count ->
                _projectDashboardStatusMessage.value = "Loaded $count studio cinematic projects into Firestore."
            }.onFailure { err ->
                _projectDashboardErrorMessage.value =
                    err.localizedMessage ?: "Failed loading studio starter projects."
            }
        }
    }

    fun clearProjectDashboardFeedback() {
        _projectDashboardStatusMessage.value = null
        _projectDashboardErrorMessage.value = null
    }

    // ==========================================
    // SCRIPT-TO-CINEMA (GEMINI AI + FIRESTORE DRAFTS)
    // ==========================================

    sealed interface ScriptToCinemaUiState {
        data object Unauthenticated : ScriptToCinemaUiState
        data object Loading : ScriptToCinemaUiState
        data class Ready(val drafts: List<FirestoreScriptDraft>) : ScriptToCinemaUiState
        data class Error(val message: String) : ScriptToCinemaUiState
    }

    sealed interface ScriptGenerationState {
        data object Idle : ScriptGenerationState
        data object Generating : ScriptGenerationState
        data class Success(val draft: FirestoreScriptDraft) : ScriptGenerationState
        data class Error(val message: String) : ScriptGenerationState
    }

    sealed interface ScriptBreakdownUiState {
        data object Idle : ScriptBreakdownUiState
        data object Loading : ScriptBreakdownUiState
        data class Success(val breakdown: GeneratedCinemaBreakdown) : ScriptBreakdownUiState
        data class Error(val message: String) : ScriptBreakdownUiState
    }

    private val _scriptGenerationState = MutableStateFlow<ScriptGenerationState>(ScriptGenerationState.Idle)
    val scriptGenerationState: StateFlow<ScriptGenerationState> = _scriptGenerationState.asStateFlow()

    private val _scriptBreakdownState = MutableStateFlow<ScriptBreakdownUiState>(ScriptBreakdownUiState.Idle)
    val scriptBreakdownState: StateFlow<ScriptBreakdownUiState> = _scriptBreakdownState.asStateFlow()

    private val _activeScriptDraft = MutableStateFlow<FirestoreScriptDraft?>(null)
    val activeScriptDraft: StateFlow<FirestoreScriptDraft?> = _activeScriptDraft.asStateFlow()

    private val _scriptToCinemaStatusMessage = MutableStateFlow<String?>(null)
    val scriptToCinemaStatusMessage: StateFlow<String?> = _scriptToCinemaStatusMessage.asStateFlow()

    private val _scriptToCinemaErrorMessage = MutableStateFlow<String?>(null)
    val scriptToCinemaErrorMessage: StateFlow<String?> = _scriptToCinemaErrorMessage.asStateFlow()

    private val _scriptAutoSaveState = MutableStateFlow<ScriptAutoSaveState>(ScriptAutoSaveState.Idle)
    val scriptAutoSaveState: StateFlow<ScriptAutoSaveState> = _scriptAutoSaveState.asStateFlow()
    private var scriptAutoSaveJob: Job? = null

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val scriptToCinemaUiState: StateFlow<ScriptToCinemaUiState> = currentUser
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(ScriptToCinemaUiState.Unauthenticated)
            } else {
                scriptDraftRepository.observeDrafts(user.uid)
                    .map<List<FirestoreScriptDraft>, ScriptToCinemaUiState> { drafts ->
                        val activeId = _activeScriptDraft.value?.resolvedId()
                        if (activeId == null) {
                            _activeScriptDraft.value = drafts.firstOrNull()
                        } else {
                            drafts.firstOrNull { it.resolvedId() == activeId }?.let { refreshed ->
                                _activeScriptDraft.value = refreshed
                            }
                        }
                        ScriptToCinemaUiState.Ready(drafts)
                    }
                    .onStart { emit(ScriptToCinemaUiState.Loading) }
                    .catch { err ->
                        emit(
                            ScriptToCinemaUiState.Error(
                                err.localizedMessage ?: "Failed synchronizing screenplay drafts from Cloud Firestore."
                            )
                        )
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = if (authManager.currentUser.value == null) {
                ScriptToCinemaUiState.Unauthenticated
            } else {
                ScriptToCinemaUiState.Loading
            }
        )

    fun generateAndSaveScreenplayDraft(
        prompt: String,
        genre: String = "Science Fiction",
        visualStyle: String = "Hollywood Nolan IMAX 70mm",
        language: String = "Hindi + English",
        targetActs: Int = 3,
        targetDurationMinutes: Int = 120,
        projectId: String = _currentProjectId.value
    ) {
        val trimmedPrompt = prompt.trim()
        if (trimmedPrompt.isBlank()) {
            val msg = "Please enter a film concept prompt before generating a screenplay structure."
            _scriptGenerationState.value = ScriptGenerationState.Error(msg)
            _scriptToCinemaErrorMessage.value = msg
            return
        }
        if (authManager.currentUser.value == null) {
            val msg = "Google Sign-In is required to save generated screenplay drafts to Cloud Firestore."
            _scriptGenerationState.value = ScriptGenerationState.Error(msg)
            _scriptToCinemaErrorMessage.value = msg
            return
        }

        viewModelScope.launch {
            _scriptGenerationState.value = ScriptGenerationState.Generating
            _scriptToCinemaErrorMessage.value = null
            _scriptToCinemaStatusMessage.value = null

            try {
                val request = ScriptStructurePromptRequest(
                    prompt = trimmedPrompt,
                    genre = genre,
                    visualStyle = visualStyle,
                    language = language,
                    targetActs = targetActs,
                    targetDurationMinutes = targetDurationMinutes
                )
                val genResult = scriptToCinemaGenerator.generateScreenplayStructure(request)
                genResult.onSuccess { structure ->
                    val draftToSave = FirestoreScriptDraft(
                        projectId = projectId,
                        title = structure.title,
                        prompt = trimmedPrompt,
                        genre = genre,
                        visualStyle = visualStyle,
                        language = language,
                        logline = structure.logline,
                        theme = structure.theme,
                        targetDurationMinutes = targetDurationMinutes.toLong(),
                        actsCount = structure.acts.size.toLong(),
                        scenesCount = structure.acts.sumOf { it.scenes.size }.toLong(),
                        characterRoster = structure.characterRoster,
                        acts = structure.acts,
                        status = "Draft",
                        modelUsed = structure.modelUsed
                    )
                    val saveResult = scriptDraftRepository.saveDraft(draftToSave)
                    saveResult.onSuccess { saved ->
                        _activeScriptDraft.value = saved
                        _scriptGenerationState.value = ScriptGenerationState.Success(saved)
                        _scriptToCinemaStatusMessage.value =
                            "Generated & saved \"${saved.title}\" (${saved.actsCount} acts, ${saved.totalSceneBeats()} scenes) to Firestore."
                        saveEngineState(
                            engineNumber = 3,
                            prompt = trimmedPrompt.take(200),
                            outputLog = "Script-to-Cinema AI saved draft \"${saved.title}\" (${saved.actsCount} acts, ${saved.totalSceneBeats()} scenes).",
                            progress = 1.0f,
                            status = "Draft Saved"
                        )
                    }.onFailure { err ->
                        val msg = err.localizedMessage ?: "Generated screenplay, but failed saving draft to Firestore."
                        _scriptGenerationState.value = ScriptGenerationState.Error(msg)
                        _scriptToCinemaErrorMessage.value = msg
                    }
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Failed generating screenplay structure with Gemini."
                    _scriptGenerationState.value = ScriptGenerationState.Error(msg)
                    _scriptToCinemaErrorMessage.value = msg
                }
            } catch (e: CancellationException) {
                _scriptGenerationState.value = ScriptGenerationState.Idle
                throw e
            }
        }
    }

    fun saveOrUpdateScriptDraft(draft: FirestoreScriptDraft) {
        viewModelScope.launch {
            _scriptToCinemaErrorMessage.value = null
            val result = scriptDraftRepository.saveDraft(draft)
            result.onSuccess { saved ->
                _activeScriptDraft.value = saved
                _scriptToCinemaStatusMessage.value = "Updated draft \"${saved.title}\" in Cloud Firestore."
            }.onFailure { err ->
                _scriptToCinemaErrorMessage.value =
                    err.localizedMessage ?: "Failed updating screenplay draft in Firestore."
            }
        }
    }

    fun markScriptAutoSavePending() {
        if (_scriptAutoSaveState.value !is ScriptAutoSaveState.Saving) {
            _scriptAutoSaveState.value = ScriptAutoSaveState.Pending
        }
    }

    fun autoSaveFilmScript(
        draftId: String?,
        title: String,
        scriptBody: String
    ) {
        if (title.isBlank() && scriptBody.isBlank()) return
        scriptAutoSaveJob?.cancel()
        scriptAutoSaveJob = viewModelScope.launch {
            _scriptAutoSaveState.value = ScriptAutoSaveState.Saving
            _scriptToCinemaErrorMessage.value = null
            try {
                val project = activeProject.value
                movieProductionDataRepository.saveScriptContent(
                    projectId = _currentProjectId.value,
                    projectTitle = project.title,
                    scriptTitle = title,
                    scriptContent = scriptBody
                )
                val result = scriptDraftRepository.autoSaveScriptContent(
                    draftId = draftId,
                    title = title,
                    scriptBody = scriptBody,
                    projectId = _currentProjectId.value,
                    genre = project.genre,
                    visualStyle = project.visualStyle,
                    language = project.language
                )
                result.onSuccess { saved ->
                    _activeScriptDraft.value = saved
                    _scriptAutoSaveState.value = ScriptAutoSaveState.Saved(
                        savedAtMillis = System.currentTimeMillis(),
                        draftId = saved.resolvedId()
                    )
                }.onFailure { err ->
                    val message = err.localizedMessage ?: "Failed auto-saving script to Cloud Firestore."
                    _scriptAutoSaveState.value = ScriptAutoSaveState.Error(message)
                    _scriptToCinemaErrorMessage.value = message
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun updateScriptDraftStatus(draftId: String, status: String) {
        viewModelScope.launch {
            _scriptToCinemaErrorMessage.value = null
            val result = scriptDraftRepository.updateDraftStatus(draftId, status)
            result.onSuccess {
                _activeScriptDraft.value?.let { current ->
                    if (current.resolvedId() == draftId) {
                        _activeScriptDraft.value = current.copy(status = status)
                    }
                }
                _scriptToCinemaStatusMessage.value = "Draft status updated to \"$status\"."
            }.onFailure { err ->
                _scriptToCinemaErrorMessage.value =
                    err.localizedMessage ?: "Failed updating draft status."
            }
        }
    }

    fun promoteDraftToStudio(
        draft: FirestoreScriptDraft,
        navigateToScreenplay: Boolean = true
    ) {
        viewModelScope.launch {
            _scriptToCinemaErrorMessage.value = null
            val targetProjectId = draft.projectId.ifBlank { _currentProjectId.value }
            var globalSceneNum = 1
            for (act in draft.acts) {
                for (beat in act.scenes) {
                    val sceneNum = beat.sceneNumber.takeIf { it > 0 } ?: globalSceneNum
                    globalSceneNum = maxOf(globalSceneNum + 1, sceneNum + 1)
                    val parsed = parseSluglineParts(beat.slugline)
                    val scene = ScreenplayScene(
                        id = "${targetProjectId}_draft_${draft.resolvedId()}_scene_$sceneNum",
                        projectId = targetProjectId,
                        sceneNumber = sceneNum,
                        sceneTitle = "${act.actTitle}: ${parsed.location}".take(120),
                        intExt = parsed.intExt,
                        location = parsed.location,
                        timeOfDay = parsed.timeOfDay,
                        characterNames = beat.characters.ifEmpty { draft.characterRoster.take(3) },
                        actionDescription = buildString {
                            append(beat.summary)
                            if (beat.cameraNote.isNotBlank()) {
                                append("\n\nCAMERA: ${beat.cameraNote}")
                            }
                            if (beat.audioCue.isNotBlank()) {
                                append("\nAUDIO: ${beat.audioCue}")
                            }
                        },
                        dialogues = emptyList(),
                        emotionalDirection = act.actTitle,
                        sceneTransition = "CUT TO:"
                    )
                    syncRepository.saveScreenplayScene(scene)
                }
            }
            scriptDraftRepository.updateDraftStatus(draft.resolvedId(), "Sent to Studio")
            if (_activeScriptDraft.value?.resolvedId() == draft.resolvedId()) {
                _activeScriptDraft.value = draft.copy(status = "Sent to Studio")
            }
            _scriptToCinemaStatusMessage.value =
                "Promoted ${draft.totalSceneBeats()} scene beats from \"${draft.title}\" to Screenplay Studio."
            if (navigateToScreenplay) {
                setProject(targetProjectId)
                navigateTo(AppScreen.SCREENPLAY_EDITOR)
            }
        }
    }

    fun deleteScriptDraft(draftId: String) {
        viewModelScope.launch {
            _scriptToCinemaErrorMessage.value = null
            val result = scriptDraftRepository.deleteDraft(draftId)
            result.onSuccess {
                if (_activeScriptDraft.value?.resolvedId() == draftId) {
                    _activeScriptDraft.value = null
                    _scriptAutoSaveState.value = ScriptAutoSaveState.Idle
                }
                _scriptToCinemaStatusMessage.value = "Deleted screenplay draft from Cloud Firestore."
            }.onFailure { err ->
                _scriptToCinemaErrorMessage.value =
                    err.localizedMessage ?: "Failed deleting screenplay draft."
            }
        }
    }

    fun selectScriptDraft(draft: FirestoreScriptDraft) {
        _activeScriptDraft.value = draft
        _scriptAutoSaveState.value = ScriptAutoSaveState.Idle
    }

    fun analyzeFilmScriptToCinema(
        scriptText: String,
        visualStyle: String = activeProject.value.visualStyle,
        genre: String = activeProject.value.genre,
        aspectRatio: String = "2.39:1 Anamorphic"
    ) {
        val trimmed = scriptText.trim()
        if (trimmed.isBlank()) {
            _scriptBreakdownState.value = ScriptBreakdownUiState.Error(
                "Please enter or paste your film script text before running Gemini breakdown."
            )
            return
        }

        viewModelScope.launch {
            _scriptBreakdownState.value = ScriptBreakdownUiState.Loading
            _scriptToCinemaErrorMessage.value = null
            _scriptToCinemaStatusMessage.value = null

            try {
                val request = ScriptBreakdownRequest(
                    scriptText = trimmed,
                    visualStyle = visualStyle,
                    genre = genre,
                    aspectRatio = aspectRatio
                )
                val result = scriptToCinemaGenerator.analyzeScriptToCinema(request)
                result.onSuccess { breakdown ->
                    _scriptBreakdownState.value = ScriptBreakdownUiState.Success(breakdown)
                    _scriptToCinemaStatusMessage.value =
                        "Gemini generated ${breakdown.scenes.size} scenes, ${breakdown.characters.size} character profiles & ${breakdown.shotList.size} editor shots."
                    val breakdownSummaryJson = org.json.JSONObject().apply {
                        put("scriptTitle", breakdown.scriptTitle)
                        put("logline", breakdown.logline)
                        put("visualTreatment", breakdown.visualTreatment)
                        put("sceneCount", breakdown.scenes.size)
                        put("characterCount", breakdown.characters.size)
                        put("shotCount", breakdown.shotList.size)
                    }.toString()
                    movieProductionDataRepository.saveScriptContent(
                        projectId = _currentProjectId.value,
                        projectTitle = activeProject.value.title,
                        scriptTitle = breakdown.scriptTitle,
                        scriptContent = trimmed,
                        breakdownJson = breakdownSummaryJson
                    )
                    saveEngineState(
                        engineNumber = 3,
                        prompt = trimmed.take(200),
                        outputLog = "Script-to-Cinema Breakdown \"${breakdown.scriptTitle}\": ${breakdown.scenes.size} scenes, ${breakdown.characters.size} characters, ${breakdown.shotList.size} visual shots.",
                        progress = 1.0f,
                        status = "Breakdown Ready"
                    )
                }.onFailure { err ->
                    val message = err.localizedMessage ?: "Failed generating Script-to-Cinema breakdown with Gemini."
                    _scriptBreakdownState.value = ScriptBreakdownUiState.Error(message)
                    _scriptToCinemaErrorMessage.value = message
                }
            } catch (e: CancellationException) {
                _scriptBreakdownState.value = ScriptBreakdownUiState.Idle
                throw e
            }
        }
    }

    fun sendCinemaBreakdownToEditor(
        breakdown: GeneratedCinemaBreakdown,
        targetScreen: AppScreen = AppScreen.EDITOR
    ) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            breakdown.scenes.forEach { scene ->
                val screenplayScene = ScreenplayScene(
                    id = "${pid}_breakdown_scene_${scene.sceneNumber}",
                    projectId = pid,
                    sceneNumber = scene.sceneNumber,
                    sceneTitle = "${breakdown.scriptTitle.take(40)}: ${scene.location}".take(120),
                    intExt = scene.intExt,
                    location = scene.location,
                    timeOfDay = scene.timeOfDay,
                    characterNames = scene.characters,
                    actionDescription = buildString {
                        append(scene.summary)
                        append("\n\nLIGHTING: ${scene.lightingMood}")
                        if (scene.propsAndVfx.isNotEmpty()) {
                            append("\nPROPS/VFX: ${scene.propsAndVfx.joinToString(", ")}")
                        }
                    },
                    dialogues = emptyList(),
                    emotionalDirection = scene.emotionalTone,
                    sceneTransition = "CUT TO:"
                )
                syncRepository.saveScreenplayScene(screenplayScene)
            }

            breakdown.characters.forEachIndexed { idx, character ->
                val normalizedId = "${pid}_breakdown_char_${idx + 1}_${
                    character.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                }".take(64)
                val profile = CharacterDnaProfile(
                    characterId = normalizedId,
                    projectId = pid,
                    name = character.name,
                    ageDescription = character.ageAppearance.ifBlank { character.role },
                    facialAppearance = character.visualAppearance.ifBlank { character.role },
                    hairstyle = character.visualAppearance.take(80),
                    clothing = character.wardrobe.ifBlank { "Script-matched costume" },
                    bodyAppearance = character.ageAppearance.ifBlank { "Principal cast" },
                    personality = character.personalityAndArc.ifBlank { character.role },
                    voiceDescription = character.voiceAndDelivery.ifBlank { "Natural dramatic delivery" }
                )
                syncRepository.saveCharacterDna(profile)
            }

            breakdown.shotList.forEach { shot ->
                val clipTitle = "${shot.shotCode} • ${shot.shotSize} (${shot.cameraMovement})"
                repository.addClip(
                    trackType = TrackType.VIDEO,
                    title = clipTitle.take(80),
                    durationMs = shot.durationSec.coerceIn(2, 60) * 1000L
                )
            }

            _scriptToCinemaStatusMessage.value =
                "Loaded ${breakdown.scenes.size} scenes, ${breakdown.characters.size} characters & ${breakdown.shotList.size} visual shots into the Editor."
            navigateTo(targetScreen)
        }
    }

    fun sendVisualShotToVideoStudio(
        shot: GeneratedVisualShotItem,
        scene: GeneratedSceneBreakdownItem?,
        visualStyle: String = activeProject.value.visualStyle
    ) {
        val compiledPrompt = buildString {
            scene?.let {
                append("${it.slugline}. ")
                if (it.summary.isNotBlank()) append("${it.summary} ")
            }
            append("${shot.shotSize}, ${shot.cameraAngle}, ${shot.lensSpec}. ")
            append(shot.visualComposition)
            if (shot.audioAndFoley.isNotBlank()) {
                append(" Sound atmosphere: ${shot.audioAndFoley}.")
            }
            append(" Style: $visualStyle.")
        }
        openVideoStudioWithHandoff(
            prompt = compiledPrompt,
            cameraMovement = shot.cameraMovement,
            motionDescription = "${shot.shotCode} (${shot.editTransition}, ${shot.durationSec}s)",
            lightingAndAtmosphere = shot.lightingDirection.ifBlank { scene?.lightingMood },
            sceneNumber = shot.sceneNumber,
            shotNumber = shot.shotNumber,
            sourceLabel = "Script-to-Cinema Shot ${shot.shotCode}"
        )
    }

    fun clearScriptBreakdownError() {
        if (_scriptBreakdownState.value is ScriptBreakdownUiState.Error) {
            _scriptBreakdownState.value = ScriptBreakdownUiState.Idle
        }
    }

    fun clearScriptToCinemaFeedback() {
        _scriptToCinemaStatusMessage.value = null
        _scriptToCinemaErrorMessage.value = null
        if (_scriptGenerationState.value is ScriptGenerationState.Error) {
            _scriptGenerationState.value = ScriptGenerationState.Idle
        }
        if (_scriptBreakdownState.value is ScriptBreakdownUiState.Error) {
            _scriptBreakdownState.value = ScriptBreakdownUiState.Idle
        }
        if (_scriptAutoSaveState.value is ScriptAutoSaveState.Error) {
            _scriptAutoSaveState.value = ScriptAutoSaveState.Idle
        }
    }

    private data class ParsedSlugline(
        val intExt: String,
        val location: String,
        val timeOfDay: String
    )

    private fun parseSluglineParts(slugline: String): ParsedSlugline {
        val cleaned = slugline.trim().uppercase()
        val intExt = when {
            cleaned.startsWith("INT./EXT.") -> "INT./EXT."
            cleaned.startsWith("EXT.") -> "EXT."
            else -> "INT."
        }
        val withoutPrefix = cleaned
            .removePrefix("INT./EXT.")
            .removePrefix("EXT.")
            .removePrefix("INT.")
            .trim()
        val lastDash = withoutPrefix.lastIndexOf('-')
        val location = if (lastDash > 0) {
            withoutPrefix.substring(0, lastDash).trim().ifBlank { "STUDIO STAGE" }
        } else {
            withoutPrefix.ifBlank { "STUDIO STAGE" }
        }
        val timeOfDay = if (lastDash > 0 && lastDash < withoutPrefix.length - 1) {
            withoutPrefix.substring(lastDash + 1).trim().ifBlank { "NIGHT" }
        } else {
            "NIGHT"
        }
        return ParsedSlugline(intExt = intExt, location = location, timeOfDay = timeOfDay)
    }

    // ==========================================
    // PHASE 5: SUPREME FILM EDITOR & CINEMA RENDERING
    // ==========================================

    fun auditMissingAssets() {
        viewModelScope.launch {
            isAuditingAssets.value = true
            val report = autoAssemblyEngine.auditProjectAssets(_currentProjectId.value)
            missingAssetsReport.value = report
            isAuditingAssets.value = false
        }
    }

    fun runAutoAssembly(options: AutoAssemblyOptions = AutoAssemblyOptions()) {
        viewModelScope.launch {
            isAssemblingFilm.value = true
            autoAssemblyEngine.assembleAutomaticTimeline(_currentProjectId.value, options)
            isAssemblingFilm.value = false
            saveEngineState(
                engineNumber = 19,
                prompt = "Automatic Film Assembly: Screenplay ordered timeline with 9 tracks",
                outputLog = "Assembled timeline clips into database. Color grading preset: ${options.colorGradingPreset.title}. Transition: ${options.defaultTransition.displayName}",
                progress = 1.0f,
                status = "Assembled"
            )
        }
    }

    fun addTimelineClip(clip: EditorTimelineClip) {
        viewModelScope.launch {
            appDatabase.editorTimelineDao().insertClip(clip)
        }
    }

    fun deleteTimelineClip(clipId: String) {
        viewModelScope.launch {
            appDatabase.editorTimelineDao().deleteClip(clipId)
        }
    }

    fun updateClipTrim(clipId: String, startOffsetMs: Long, durationMs: Long) {
        viewModelScope.launch {
            appDatabase.editorTimelineDao().updateClipDurationAndOffset(clipId, startOffsetMs, durationMs)
        }
    }

    fun updateClipVolume(clipId: String, volume: Float) {
        viewModelScope.launch {
            appDatabase.editorTimelineDao().updateClipVolume(clipId, volume)
        }
    }

    fun updateClipTransition(clipId: String, transition: CinematicTransition) {
        viewModelScope.launch {
            appDatabase.editorTimelineDao().updateClipTransition(clipId, transition)
        }
    }

    fun splitTimelineClip(clipId: String, splitPointMs: Long) {
        viewModelScope.launch {
            val clips = appDatabase.editorTimelineDao().getClipsForProject(_currentProjectId.value)
            val clip = clips.find { it.clipId == clipId } ?: return@launch
            val clipStart = clip.startOffsetMs
            val clipEnd = clipStart + clip.durationMs
            if (splitPointMs > clipStart + 500 && splitPointMs < clipEnd - 500) {
                val firstDuration = splitPointMs - clipStart
                val secondDuration = clipEnd - splitPointMs
                appDatabase.editorTimelineDao().updateClipDurationAndOffset(clipId, clipStart, firstDuration)
                val secondClip = clip.copy(
                    clipId = java.util.UUID.randomUUID().toString(),
                    title = "${clip.title} (Part 2)",
                    startOffsetMs = splitPointMs,
                    durationMs = secondDuration
                )
                appDatabase.editorTimelineDao().insertClip(secondClip)
            }
        }
    }

    fun updateClipColorGrade(clipId: String, preset: ColorGradingPreset) {
        viewModelScope.launch {
            val clips = appDatabase.editorTimelineDao().getClipsForProject(_currentProjectId.value)
            val clip = clips.find { it.clipId == clipId } ?: return@launch
            appDatabase.editorTimelineDao().insertClip(clip.copy(colorGradingPreset = preset))
        }
    }

    fun saveTimelineSession() {
        viewModelScope.launch {
            val clips = appDatabase.editorTimelineDao().getClipsForProject(_currentProjectId.value)
            saveEngineState(
                engineNumber = 19,
                prompt = "Saved Supreme Film Editor Timeline session",
                outputLog = "Timeline State Saved: ${clips.size} clips across 9 cinematic tracks synchronized.",
                progress = 1.0f,
                status = "Saved"
            )
        }
    }

    fun setColorGradingPreset(preset: ColorGradingPreset) {
        activeColorGradingPreset.value = preset
    }

    fun startMasterRender(profile: CinemaRenderProfile = CinemaRenderProfile()) {
        viewModelScope.launch {
            val clips = editorTimelineClips.value
            if (clips.isEmpty()) {
                masterRenderError.value = "Timeline is empty. Add clips or run Auto-Assembly first."
                return@launch
            }

            isMasterRendering.value = true
            masterRenderError.value = null
            masterRenderProgress.value = CinemaRenderProgress(0, 100, 0, "Initializing Hardware MediaCodec Encoder...")

            val moviesDir = File(getApplication<Application>().filesDir, "rendered_movies").apply { mkdirs() }
            val timestamp = System.currentTimeMillis()
            val outputFile = File(moviesDir, "CINEMA_MASTER_${_currentProjectId.value}_${timestamp}.mp4")

            val result = cinemaRenderingEngine.renderTimelineToMasterMp4(
                clips = clips,
                outputFile = outputFile,
                profile = profile.copy(colorGrading = activeColorGradingPreset.value),
                onProgress = { progress ->
                    masterRenderProgress.value = progress
                }
            )

            result.onSuccess { file ->
                lastExportedMasterFile.value = file
                isMasterRendering.value = false
                saveEngineState(
                    engineNumber = 20,
                    prompt = "Master Cinema Render: ${profile.width}x${profile.height} @ ${profile.fps}fps",
                    outputLog = "Hardware MP4 Encoding Complete: ${file.name} (${String.format("%.2f MB", file.length() / (1024f * 1024f))})",
                    progress = 1.0f,
                    status = "Mastered"
                )
            }.onFailure { ex ->
                masterRenderError.value = ex.localizedMessage ?: "Master render failed."
                isMasterRendering.value = false
            }
        }
    }

    // ==========================================
    // PHASE 6: 20-ENGINE WORKFLOW & CONTINUITY & DIAGNOSTICS
    // ==========================================
    fun runEngineDiagnostics() {
        viewModelScope.launch {
            isDiagnosticRunning.value = true
            try {
                val report = engineDiagnosticManager.runFullDiagnostic(_currentProjectId.value)
                diagnosticReport.value = report
            } catch (e: Exception) {
                // Keep existing report on error
            } finally {
                isDiagnosticRunning.value = false
            }
        }
    }

    fun auditProjectContinuity() {
        viewModelScope.launch {
            val report = continuityAuditManager.auditProjectContinuity(_currentProjectId.value)
            continuityReport.value = report
        }
    }

    fun toggleSceneApproval(sceneNumber: Int, approved: Boolean) {
        val current = approvedSceneNumbers.value.toMutableSet()
        if (approved) current.add(sceneNumber) else current.remove(sceneNumber)
        approvedSceneNumbers.value = current
    }

    fun runFull20EngineWorkflow() {
        viewModelScope.launch {
            if (isWorkflowRunning.value) return@launch
            isWorkflowRunning.value = true
            workflowOverallProgress.value = 5
            workflowStatusMessage.value = "Initializing 20-Stage Hollywood Autonomous Pipeline..."

            val pid = _currentProjectId.value
            val proj = activeProject.value
            val currentSteps = productionWorkflowSteps.value.toMutableList()

            fun updateStep(stepNum: Int, status: WorkflowStepStatus, summary: String = "") {
                val idx = currentSteps.indexOfFirst { it.stepNumber == stepNum }
                if (idx != -1) {
                    currentSteps[idx] = currentSteps[idx].copy(
                        status = status,
                        outputSummary = summary,
                        updatedAt = System.currentTimeMillis()
                    )
                    productionWorkflowSteps.value = currentSteps.toList()
                }
            }

            // Execute the complete 20-engine sequential workflow with verified hand-offs
            val result = workflowManager.executeCompleteWorkflow(
                projectId = pid,
                movieProject = proj,
                onStageProgress = { stage, progress, message ->
                    workflowOverallProgress.value = progress
                    workflowStatusMessage.value = message
                    updateStep(stage, WorkflowStepStatus.COMPLETED, message)
                }
            )

            result.onSuccess { bundle ->
                bundle.continuityReport?.let { continuityReport.value = it }
                workflowOverallProgress.value = 100
                workflowStatusMessage.value = "All 20 Cinematic Engines Successfully Orchestrated!"
                isWorkflowRunning.value = false
            }.onFailure { err ->
                workflowStatusMessage.value = "Pipeline stopped: ${err.message}"
                isWorkflowRunning.value = false
            }
        }
    }

    // ── 20-Engine Telemetry & Benchmark Orchestration Controls ──

    fun runEngineTelemetrySweep() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            engineController.initializeEngine()
            engineController.startPipeline("telemetry_realtime_benchmark")
            engineHealthSnapshots.value = engineController.getHealthSnapshots()
        }
    }

    fun runSingleEngineTelemetryBenchmark(engineNumber: Int) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            engineController.executeEngineTask(engineNumber, "benchmark_engine_$engineNumber")
            engineHealthSnapshots.value = engineController.getHealthSnapshots()
        }
    }

    fun pauseTelemetryPipeline() {
        engineController.pausePipeline()
        engineHealthSnapshots.value = engineController.getHealthSnapshots()
    }

    fun resumeTelemetryPipeline() {
        engineController.resumePipeline()
        engineHealthSnapshots.value = engineController.getHealthSnapshots()
    }

    fun stopTelemetryPipeline() {
        engineController.stopPipeline()
        engineHealthSnapshots.value = engineController.getHealthSnapshots()
    }

    fun clearEngineTelemetry() {
        engineController.clearTelemetry()
        engineController.alertingSystem.clearAlerts()
        engineHealthSnapshots.value = engineController.getHealthSnapshots()
    }

    fun updateEngineAlertThresholds(
        memoryThresholdMb: Double? = null,
        latencyThresholdMs: Long? = null,
        criticalMemoryThresholdMb: Double? = null,
        criticalLatencyThresholdMs: Long? = null
    ) {
        engineController.alertingSystem.updateThresholds(
            memoryThresholdMb = memoryThresholdMb,
            latencyThresholdMs = latencyThresholdMs,
            criticalMemoryThresholdMb = criticalMemoryThresholdMb,
            criticalLatencyThresholdMs = criticalLatencyThresholdMs
        )
    }

    fun toggleAlertMonitoring(enabled: Boolean) {
        engineController.alertingSystem.setMonitoringEnabled(enabled)
    }

    fun acknowledgeEngineAlert(alertId: String) {
        engineController.alertingSystem.acknowledgeAlert(alertId)
    }

    fun acknowledgeAllEngineAlerts() {
        engineController.alertingSystem.acknowledgeAllAlerts()
    }

    fun dismissEngineAlertBanner() {
        engineController.alertingSystem.dismissBannerAlert()
    }

    fun clearEngineAlerts() {
        engineController.alertingSystem.clearAlerts()
    }

    // ── Phase 10: Supreme Autonomous AI Director & Production Control Center Actions ──

    fun refreshPhase10ControlCenter() {
        viewModelScope.launch {
            phase10Orchestrator.restoreAndRefresh(_currentProjectId.value)
        }
    }

    fun clearPhase10Feedback() {
        _phase10ActionFeedback.value = null
    }

    fun formulatePhase10Plan(
        movieTitle: String,
        storyConcept: String,
        genre: String,
        language: String,
        targetDurationMinutes: Int,
        visualStyle: String,
        preferredImageProviderId: String = "gemini-image-services",
        preferredVideoProviderId: String = "google-veo",
        outputQuality: String = "1080p Cinema Master",
        characters: List<com.example.director.DirectorCharacterInput> = emptyList()
    ) {
        viewModelScope.launch {
            _isPhase10Busy.value = true
            val pid = _currentProjectId.value
            val result = phase10Orchestrator.formulateEditableProductionPlan(
                com.example.director.DirectorRequest(
                    projectId = pid,
                    movieTitle = movieTitle,
                    storyConcept = storyConcept,
                    genre = genre,
                    language = language,
                    targetDurationMinutes = targetDurationMinutes,
                    characters = characters,
                    visualStyle = visualStyle,
                    preferredImageProviderId = preferredImageProviderId,
                    preferredVideoProviderId = preferredVideoProviderId,
                    outputQuality = outputQuality
                )
            )
            _phase10ActionFeedback.value = result.fold(
                onSuccess = { "Production plan formulated: ${it.scenes.size} scenes, awaiting approval." },
                onFailure = { it.message ?: "Failed formulating production plan." }
            )
            _isPhase10Busy.value = false
        }
    }

    fun approvePhase10Plan(lockPlan: Boolean = false) {
        viewModelScope.launch {
            val res = phase10Orchestrator.approveProductionPlan(_currentProjectId.value, lockPlan)
            _phase10ActionFeedback.value = res.fold(
                onSuccess = { if (lockPlan) "Production plan APPROVED & LOCKED." else "Production plan APPROVED." },
                onFailure = { it.message }
            )
        }
    }

    fun unlockPhase10Plan() {
        viewModelScope.launch {
            val res = phase10Orchestrator.unlockProductionPlan(_currentProjectId.value)
            _phase10ActionFeedback.value = res.fold(
                onSuccess = { "Production plan UNLOCKED for editing." },
                onFailure = { it.message }
            )
        }
    }

    fun rejectPhase10Plan(reason: String = "Needs creative revision") {
        viewModelScope.launch {
            val res = phase10Orchestrator.rejectProductionPlan(_currentProjectId.value, reason)
            _phase10ActionFeedback.value = res.fold(
                onSuccess = { "Production plan rejected." },
                onFailure = { it.message }
            )
        }
    }

    fun updatePhase10SceneSpec(
        sceneNumber: Int,
        newTitle: String,
        newLocation: String,
        newDescription: String
    ) {
        viewModelScope.launch {
            val current = phase10Plan.value ?: return@launch
            val updated = current.scenes.map { sc ->
                if (sc.sceneNumber == sceneNumber) {
                    sc.copy(title = newTitle, locationName = newLocation, description = newDescription)
                } else sc
            }
            val res = phase10Orchestrator.updatePlanScenes(_currentProjectId.value, updated)
            _phase10ActionFeedback.value = res.fold(
                onSuccess = { "Updated Scene #$sceneNumber in plan." },
                onFailure = { it.message }
            )
        }
    }

    fun launchOneClickAutonomousProduction(requireCheckpoints: Boolean = true) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            phase10Orchestrator.buildProductionTaskGraph(pid, requireReviewCheckpoints = requireCheckpoints)
            phase10Orchestrator.startAutonomousOneClickProduction(pid, requireCheckpoints = requireCheckpoints)
            _phase10ActionFeedback.value = "Launched 21-stage DAG workflow (${if (requireCheckpoints) "checkpoints ON" else "continuous"})."
        }
    }

    fun pausePhase10Production() {
        viewModelScope.launch {
            phase10Orchestrator.pauseProduction(_currentProjectId.value)
            _phase10ActionFeedback.value = "Production DAG paused cleanly."
        }
    }

    fun resumePhase10Production() {
        viewModelScope.launch {
            phase10Orchestrator.resumeProduction(_currentProjectId.value)
            _phase10ActionFeedback.value = "Production DAG resumed."
        }
    }

    fun cancelPhase10Production() {
        viewModelScope.launch {
            phase10Orchestrator.cancelProduction(_currentProjectId.value)
            _phase10ActionFeedback.value = "Pending production tasks cancelled; completed assets preserved."
        }
    }

    fun approveTaskCheckpoint(taskId: String) {
        viewModelScope.launch {
            phase10Orchestrator.approveTaskCheckpointAndContinue(_currentProjectId.value, taskId)
            _phase10ActionFeedback.value = "Checkpoint approved; continuing DAG execution."
        }
    }

    fun retryPhase10Task(taskId: String) {
        viewModelScope.launch {
            val assessment = phase10Orchestrator.retryFailedTask(_currentProjectId.value, taskId)
            _phase10ActionFeedback.value = assessment?.resolutionGuidance ?: "Task retry dispatched."
        }
    }

    fun approveProviderSwitch(fromProviderId: String, toProviderId: String) {
        viewModelScope.launch {
            phase10Orchestrator.approveProviderSwitch(_currentProjectId.value, fromProviderId, toProviderId)
            _phase10ActionFeedback.value = "Provider switch approved: $fromProviderId -> $toProviderId"
        }
    }

    fun recommendShotsForScene(sceneNumber: Int, forceRegenerateUnlocked: Boolean = false) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val scenes = appDatabase.screenplayDao().getScenesDirect(pid).sortedBy { it.sceneNumber }
            val target = scenes.find { it.sceneNumber == sceneNumber }
                ?: run {
                    _phase10ActionFeedback.value = "Create or generate Scene #$sceneNumber in Screenplay before planning shots."
                    return@launch
                }
            val prevLast = phase10Shots.value.lastOrNull { it.sceneNumber < sceneNumber }
            phase10ShotDirector.recommendShotsForScene(pid, target, prevLast, forceRegenerateUnlocked)
            _phase10ActionFeedback.value = "Recommended shots prepared for Scene #$sceneNumber."
        }
    }

    fun updateShotType(
        sceneNumber: Int,
        shotNumber: Int,
        shotType: com.example.director.ShotType,
        cameraMovement: String? = null
    ) {
        viewModelScope.launch {
            val res = phase10ShotDirector.updateShotSelection(
                projectId = _currentProjectId.value,
                sceneNumber = sceneNumber,
                shotNumber = shotNumber,
                newShotType = shotType,
                newCameraMovement = cameraMovement
            )
            _phase10ActionFeedback.value = res.fold(
                onSuccess = { "Updated Scene #$sceneNumber Shot #$shotNumber to ${shotType.displayName}." },
                onFailure = { it.message }
            )
        }
    }

    fun toggleShotApproval(sceneNumber: Int, shotNumber: Int, approved: Boolean) {
        viewModelScope.launch {
            phase10ShotDirector.setShotApproval(_currentProjectId.value, sceneNumber, shotNumber, approved)
        }
    }

    fun toggleShotLock(sceneNumber: Int, shotNumber: Int, locked: Boolean) {
        viewModelScope.launch {
            phase10ShotDirector.setShotLocked(_currentProjectId.value, sceneNumber, shotNumber, locked)
        }
    }

    fun runSceneOperation(sceneNumber: Int, operation: com.example.director.SceneOperationType) {
        viewModelScope.launch {
            val plan = phase10Plan.value
            val opState = phase10SceneDirector.executeSceneOperation(
                projectId = _currentProjectId.value,
                sceneNumber = sceneNumber,
                operation = operation,
                preferredImageProviderId = plan?.preferredImageProviderId ?: "gemini-image-services",
                preferredVideoProviderId = plan?.preferredVideoProviderId ?: "google-veo"
            )
            _phase10ActionFeedback.value = "Scene #$sceneNumber ${operation.label}: ${opState.status}"
            phase10Orchestrator.refreshSnapshot(_currentProjectId.value)
        }
    }

    fun retrySceneOperation(sceneNumber: Int, operationIndex: Int) {
        viewModelScope.launch {
            val plan = phase10Plan.value
            val opState = phase10SceneDirector.retryFailedSceneOperation(
                projectId = _currentProjectId.value,
                sceneNumber = sceneNumber,
                operationIndex = operationIndex,
                preferredImageProviderId = plan?.preferredImageProviderId ?: "gemini-image-services",
                preferredVideoProviderId = plan?.preferredVideoProviderId ?: "google-veo"
            )
            _phase10ActionFeedback.value = opState?.let {
                "Retried ${it.operationName}: ${it.status}"
            }
            phase10Orchestrator.refreshSnapshot(_currentProjectId.value)
        }
    }

    fun approveScenePipeline(sceneNumber: Int) {
        viewModelScope.launch {
            phase10SceneDirector.approveScene(_currentProjectId.value, sceneNumber)
            phase10Orchestrator.refreshSnapshot(_currentProjectId.value)
            _phase10ActionFeedback.value = "Scene #$sceneNumber explicitly approved."
        }
    }

    fun rejectScenePipeline(sceneNumber: Int, reason: String = "Rejected by director for creative revision") {
        viewModelScope.launch {
            val res = phase10SceneDirector.rejectScene(_currentProjectId.value, sceneNumber, reason)
            phase10Orchestrator.refreshSnapshot(_currentProjectId.value)
            _phase10ActionFeedback.value = res.fold(
                onSuccess = { "Scene #$sceneNumber rejected for revision." },
                onFailure = { it.message ?: "Scene #$sceneNumber is locked." }
            )
        }
    }

    fun toggleSceneOperationsLock(sceneNumber: Int, locked: Boolean) {
        viewModelScope.launch {
            phase10SceneDirector.setSceneLocked(_currentProjectId.value, sceneNumber, locked)
            _phase10ActionFeedback.value = "Scene #$sceneNumber ${if (locked) "LOCKED" else "UNLOCKED"}."
        }
    }

    fun inspectSceneWorldReadiness(sceneNumber: Int) {
        viewModelScope.launch {
            val providerId = phase10Plan.value?.preferredVideoProviderId ?: "google-veo"
            _phase10WorldAudit.value = phase10WorldSupervisor.inspectSceneReadiness(
                projectId = _currentProjectId.value,
                sceneNumber = sceneNumber,
                selectedProviderId = providerId
            )
        }
    }

    fun setCreativeDomainControl(
        domain: com.example.director.CreativeDomain,
        approved: Boolean,
        locked: Boolean
    ) {
        viewModelScope.launch {
            phase10Orchestrator.setCreativeApproval(
                projectId = _currentProjectId.value,
                domain = domain,
                assetKey = "master",
                approved = approved,
                locked = locked
            )
            _phase10ActionFeedback.value = "${domain.label}: ${if (locked) "LOCKED" else if (approved) "APPROVED" else "UNLOCKED/DRAFT"}"
        }
    }

    fun runPhase10QualityControl() {
        viewModelScope.launch {
            val qc = phase10Orchestrator.runQualityControlAudit(_currentProjectId.value)
            _phase10ActionFeedback.value = "Quality Control: ${qc.overallStatus.name} (${qc.readinessPercent}%)"
        }
    }

    fun runPhase10ScriptDoctor() {
        viewModelScope.launch {
            _isPhase10Busy.value = true
            val report = phase10Orchestrator.runScriptDoctorReview(_currentProjectId.value)
            _phase10ActionFeedback.value = "Script Doctor completed (${report.analysisSource})."
            _isPhase10Busy.value = false
        }
    }

    fun applyScriptDoctorSuggestion(suggestionId: String) {
        viewModelScope.launch {
            val res = phase10Orchestrator.applyScriptDoctorSuggestion(_currentProjectId.value, suggestionId)
            _phase10ActionFeedback.value = res.fold(
                onSuccess = { it },
                onFailure = { it.message }
            )
        }
    }

    fun generatePhase10FinalReport() {
        viewModelScope.launch {
            _isPhase10Busy.value = true
            phase10Orchestrator.generateFinalProductionReport(_currentProjectId.value)
            _phase10ActionFeedback.value = "10-Section Final Movie Production Report generated."
            _isPhase10Busy.value = false
        }
    }

    // ── Phase 11: ADYA SUPREME CINEMA INTELLIGENCE 2.0 Control Room Actions ─────

    fun clearPhase11Feedback() {
        _phase11ActionFeedback.value = null
    }

    fun refreshCreativeControlRoom(selectedSceneNumber: Int = 1) {
        viewModelScope.launch {
            _isPhase11Busy.value = true
            refreshCreativeControlRoomInternal(_currentProjectId.value, selectedSceneNumber)
            _isPhase11Busy.value = false
        }
    }

    private suspend fun refreshCreativeControlRoomInternal(pid: String, selectedSceneNumber: Int) {
        _phase11DirectorRecommendations.value = directorIntelligenceEngine.generateDirectorSceneRecommendations(pid)
        _phase11StoryReport.value = directorIntelligenceEngine.analyzeStoryIntelligence2(pid)
        _phase11HollywoodShots.value = cinematographyPerformanceEngine.generateHollywoodShotIntelligence(pid)
        _phase11CharacterPerformances.value = cinematographyPerformanceEngine.generateCharacterPerformanceDirections(
            projectId = pid,
            sceneNumber = selectedSceneNumber,
            selectedProviderId = phase10Plan.value?.preferredVideoProviderId ?: "google-veo"
        )
        _phase11CollaborationAgents.value = directorIntelligenceEngine.coordinateAll16Specialists(pid)
        _phase11ContinuityFindings.value = regenerationContinuityEngine.analyze12DimensionContinuity(pid)
        _phase11QualityReport.value = regenerationContinuityEngine.analyzeCinematicQuality(pid)
        _phase11OptimizationReport.value = regenerationContinuityEngine.optimizeProductionPlan(pid)
        _phase11MovieReview.value = directorIntelligenceEngine.generateAdvancedMovieReview(pid)
    }

    fun runDirectorAndStory2Analysis() {
        viewModelScope.launch {
            _isPhase11Busy.value = true
            val pid = _currentProjectId.value
            _phase11DirectorRecommendations.value = directorIntelligenceEngine.generateDirectorSceneRecommendations(pid)
            val storyReport = directorIntelligenceEngine.analyzeStoryIntelligence2(pid)
            _phase11StoryReport.value = storyReport
            _phase11CollaborationAgents.value = directorIntelligenceEngine.coordinateAll16Specialists(pid)
            _phase11ActionFeedback.value = "Director & Story 2.0 audit complete (${storyReport.analysisSource})."
            _isPhase11Busy.value = false
        }
    }

    fun respondToCreativeDecision(
        decisionId: String,
        domainCategory: String,
        targetKey: String,
        status: String,
        locked: Boolean
    ) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val result = runCatching {
                directorIntelligenceEngine.recordCreativeDecision(
                    projectId = pid,
                    decisionId = decisionId,
                    domainCategory = domainCategory,
                    targetKey = targetKey,
                    status = status,
                    locked = locked
                )
            }
            result.onSuccess {
                _phase11DirectorRecommendations.value = directorIntelligenceEngine.generateDirectorSceneRecommendations(pid)
                _phase11StoryReport.value = directorIntelligenceEngine.analyzeStoryIntelligence2(pid)
                _phase11HollywoodShots.value = cinematographyPerformanceEngine.generateHollywoodShotIntelligence(pid)
                _phase11ActionFeedback.value = "Updated '$targetKey' -> ${it.status}"
            }.onFailure { err ->
                _phase11ActionFeedback.value = err.message ?: "Creative decision locked."
            }
        }
    }

    fun updateHollywoodShot(
        shotId: String,
        movement: HollywoodCameraMovement,
        angle: String,
        lens: String,
        lighting: String,
        fps: Int,
        note: String
    ) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = cinematographyPerformanceEngine.updateEditableShotRecommendation(
                projectId = pid,
                shotId = shotId,
                movement = movement,
                angle = angle,
                lens = lens,
                lighting = lighting,
                fps = fps,
                note = note
            )
            _phase11ActionFeedback.value = res.fold(
                onSuccess = { "Updated shot '$shotId' (${movement.label}, ${fps}fps)." },
                onFailure = { it.message }
            )
            _phase11HollywoodShots.value = cinematographyPerformanceEngine.generateHollywoodShotIntelligence(pid)
        }
    }

    fun runAiCinematographyPlan(
        sceneNumber: Int,
        cameraBody: String,
        focalLengthMm: Int,
        aperture: String,
        kelvinTemp: Int,
        targetFps: Int,
        lightingRatio: String,
        visualStyle: String
    ) {
        viewModelScope.launch {
            _isPhase11Busy.value = true
            val pid = _currentProjectId.value
            val res = cinematographyPerformanceEngine.generateAiCinematographyBreakdown(
                projectId = pid,
                sceneNumber = sceneNumber,
                cameraBody = cameraBody,
                focalLengthMm = focalLengthMm,
                aperture = aperture,
                kelvinTemp = kelvinTemp,
                targetFps = targetFps,
                lightingRatio = lightingRatio,
                visualStyle = visualStyle
            )
            _phase11HollywoodShots.value = cinematographyPerformanceEngine.generateHollywoodShotIntelligence(pid)
            _phase11ActionFeedback.value = res.fold(
                onSuccess = {
                    saveEngineState(
                        engineNumber = 10,
                        prompt = "$cameraBody • ${focalLengthMm}mm $aperture • ${kelvinTemp}K @ ${targetFps}fps",
                        outputLog = it,
                        progress = 1.0f,
                        status = "Cinematography Planned"
                    )
                    it
                },
                onFailure = { it.message ?: "Gemini Cinematography Planner failed." }
            )
            _isPhase11Busy.value = false
        }
    }

    fun loadCharacterPerformanceForScene(sceneNumber: Int) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val providerId = phase10Plan.value?.preferredVideoProviderId ?: "google-veo"
            _phase11CharacterPerformances.value = cinematographyPerformanceEngine
                .generateCharacterPerformanceDirections(pid, sceneNumber, providerId)
        }
    }

    fun proposeSceneImprovement(sceneNumber: Int, goal: SceneImprovementGoal) {
        viewModelScope.launch {
            _isPhase11Busy.value = true
            val res = regenerationContinuityEngine.proposeSceneImprovement(
                projectId = _currentProjectId.value,
                sceneNumber = sceneNumber,
                goal = goal
            )
            res.onSuccess { proposal ->
                _phase11PendingProposal.value = proposal
                _phase11ActionFeedback.value = "Proposed Scene #$sceneNumber v${proposal.versionNumber} (${goal.label}). Review diff & approve before applying."
            }.onFailure { err ->
                _phase11ActionFeedback.value = err.message
            }
            _isPhase11Busy.value = false
        }
    }

    fun approveAndApplySceneRevision(revisionId: String) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = regenerationContinuityEngine.approveAndApplySceneRevision(pid, revisionId)
            _phase11ActionFeedback.value = res.fold(
                onSuccess = {
                    if (_phase11PendingProposal.value?.revisionId == revisionId) {
                        _phase11PendingProposal.value = null
                    }
                    refreshCreativeControlRoomInternal(pid, it.sceneNumber)
                    "Applied Scene #${it.sceneNumber} v${it.versionNumber} (${it.improvementGoal})."
                },
                onFailure = { it.message ?: "Cannot apply revision while scene is locked." }
            )
        }
    }

    fun rejectSceneRevision(revisionId: String) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = regenerationContinuityEngine.rejectSceneRevision(pid, revisionId)
            if (_phase11PendingProposal.value?.revisionId == revisionId) {
                _phase11PendingProposal.value = null
            }
            _phase11ActionFeedback.value = res.fold(
                onSuccess = { "Rejected revision v${it.versionNumber}; existing scene untouched." },
                onFailure = { it.message }
            )
        }
    }

    fun restoreSceneRevision(revisionId: String, restoreToPreviousBaseline: Boolean = false) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = regenerationContinuityEngine.restoreSceneRevision(pid, revisionId, restoreToPreviousBaseline)
            _phase11ActionFeedback.value = res.fold(
                onSuccess = {
                    refreshCreativeControlRoomInternal(pid, it.sceneNumber)
                    "Restored Scene #${it.sceneNumber} snapshot -> v${it.versionNumber}."
                },
                onFailure = { it.message ?: "Restore blocked by creative lock." }
            )
        }
    }

    fun coordinate16AiAgents() {
        viewModelScope.launch {
            _isPhase11Busy.value = true
            _phase11CollaborationAgents.value = directorIntelligenceEngine.coordinateAll16Specialists(_currentProjectId.value)
            _phase11ActionFeedback.value = "16-Agent collaboration matrix updated with honest backend readiness."
            _isPhase11Busy.value = false
        }
    }

    fun runQualityAndMovieReview(sceneNumber: Int? = null) {
        viewModelScope.launch {
            _isPhase11Busy.value = true
            val pid = _currentProjectId.value
            val qc = regenerationContinuityEngine.analyzeCinematicQuality(pid, sceneNumber)
            val review = directorIntelligenceEngine.generateAdvancedMovieReview(pid)
            _phase11QualityReport.value = qc
            _phase11MovieReview.value = review
            _phase11ActionFeedback.value = "Quality Audit: ${qc.overallMeasurableScore}/100 measurable | Movie MP4 verified: ${review.hasVerifiedRenderedMp4}."
            _isPhase11Busy.value = false
        }
    }

    fun runProductionOptimization() {
        viewModelScope.launch {
            _isPhase11Busy.value = true
            val opt = regenerationContinuityEngine.optimizeProductionPlan(_currentProjectId.value)
            _phase11OptimizationReport.value = opt
            _phase11ActionFeedback.value = "Production Optimizer scanned ${opt.recommendedSceneOrder.size} scene(s), ${opt.duplicateAssetsDetected} duplicate asset group(s)."
            _isPhase11Busy.value = false
        }
    }

    fun refreshContinuity12Dimensions() {
        viewModelScope.launch {
            _phase11ContinuityFindings.value = regenerationContinuityEngine.analyze12DimensionContinuity(_currentProjectId.value)
            _phase11ActionFeedback.value = "12-Dimension continuity matrix refreshed."
        }
    }

    fun resolveContinuityWarning(
        finding: ContinuityTrackingFinding,
        decision: String,
        notes: String = ""
    ) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            regenerationContinuityEngine.resolveContinuityFinding(pid, finding, decision, notes)
            _phase11ContinuityFindings.value = regenerationContinuityEngine.analyze12DimensionContinuity(pid)
            _phase11ActionFeedback.value = "${finding.dimension.label} marked $decision."
        }
    }

    fun generateMultilingualPrompt(
        sceneNumber: Int,
        category: PromptCategory,
        language: PromptLanguage,
        providerId: String
    ) {
        viewModelScope.launch {
            _isPhase11Busy.value = true
            val entity = cinematographyPerformanceEngine.generatePromptPackage(
                projectId = _currentProjectId.value,
                sceneNumber = sceneNumber,
                category = category,
                language = language,
                providerId = providerId
            )
            _phase11ActionFeedback.value = "Saved ${language.displayName} ${category.label} prompt for Scene #$sceneNumber."
            _isPhase11Busy.value = false
        }
    }

    fun updateSavedPromptBody(prompt: CinematicPromptTemplateEntity, newBody: String) {
        viewModelScope.launch {
            cinematographyPerformanceEngine.saveEditedPrompt(prompt, newBody)
            _phase11ActionFeedback.value = "Updated prompt '${prompt.title}'."
        }
    }

    fun deleteSavedPrompt(promptId: String) {
        viewModelScope.launch {
            appDatabase.cinematicPromptStudioDao().deletePrompt(promptId)
            _phase11ActionFeedback.value = "Deleted prompt template."
        }
    }

    // ── Phase 12: Master Control & Global Production Ecosystem Actions ─────────

    fun clearPhase12Feedback() {
        _phase12Feedback.value = null
    }

    fun refreshMasterControlEcosystem() {
        viewModelScope.launch {
            _isPhase12Busy.value = true
            refreshMasterControlInternal(_currentProjectId.value)
            _isPhase12Busy.value = false
        }
    }

    private suspend fun refreshMasterControlInternal(pid: String) {
        _masterControlSnapshot.value = masterControlEcosystemManager.computeMasterControlSnapshot(pid)
        _unified20Engines.value = masterControlEcosystemManager.inspectAll20Engines(pid)
        _unifiedProviders.value = providerJobAssetManager.inspectAllProviders(
            providerRegistry.selectedImageProviderId.value,
            providerRegistry.selectedVideoProviderId.value
        )
        _unifiedJobs.value = providerJobAssetManager.getAllUnifiedJobs(null)
        _masterAssets.value = providerJobAssetManager.getAllMasterAssets(null)
        _isolatedProjects.value = providerJobAssetManager.getAllIsolatedProjectSummaries()
        _creditUsageSummary.value = securityAndAccountManager.getCreditUsageSummary()
        _adminTelemetrySummary.value = securityAndAccountManager.getAdminTelemetrySummary()
        _master20StepWorkflow.value = masterControlEcosystemManager.evaluateMaster20StepWorkflow(pid)
        _systemHealthDiagnostics.value = masterControlEcosystemManager.runLiveSystemHealthDiagnostics()
        _phase1To21Report.value = phaseReadinessAuditEngine.runPhase1To21Audit(pid)
    }

    fun refreshPhase1To21Audit() {
        viewModelScope.launch {
            _isPhase12Busy.value = true
            _phase1To21Report.value = phaseReadinessAuditEngine.runPhase1To21Audit(_currentProjectId.value)
            _isPhase12Busy.value = false
        }
    }

    fun generatePhase20ReleasePackage(
        renderedVideoPath: String?,
        seoTitle: String,
        seoHashtags: String,
        distributionTarget: String
    ) {
        viewModelScope.launch {
            runCatching {
                phaseReadinessAuditEngine.buildPhase20ReleasePackage(
                    project = activeProject.value,
                    certificate = censorCertificate.value,
                    renderedVideoPath = renderedVideoPath,
                    seoTitle = seoTitle,
                    seoHashtags = seoHashtags,
                    distributionTarget = distributionTarget,
                    isOwnerMode = _isOwnerMode.value
                )
            }.onSuccess { result ->
                _latestPhase20ReleasePackage.value = result
                _phase20ReleaseFeedback.value = result.summaryMessage
                _phase1To21Report.value = phaseReadinessAuditEngine.runPhase1To21Audit(_currentProjectId.value)
            }.onFailure { err ->
                _phase20ReleaseFeedback.value = "Failed building Release Package: ${err.localizedMessage ?: err.javaClass.simpleName}"
            }
        }
    }

    fun testProviderConnectionPhase12(providerId: String) {
        viewModelScope.launch {
            _isPhase12Busy.value = true
            val audit = providerJobAssetManager.testProviderConnection(providerId)
            _unifiedProviders.value = providerJobAssetManager.inspectAllProviders(
                providerRegistry.selectedImageProviderId.value,
                providerRegistry.selectedVideoProviderId.value
            )
            _phase12Feedback.value = "${audit.name}: ${audit.verifiedStatus} — ${audit.statusDetail}"
            _isPhase12Busy.value = false
        }
    }

    fun executeEngineTaskFromMasterControl(engineNumber: Int, task: String = "diagnostic_ping") {
        viewModelScope.launch {
            val state = engineController.executeEngineTask(engineNumber, task)
            _unified20Engines.value = masterControlEcosystemManager.inspectAll20Engines(_currentProjectId.value)
            _phase12Feedback.value = "Engine #$engineNumber executed '$task' -> ${state::class.simpleName}"
        }
    }

    fun pauseUnifiedJob(jobId: String) {
        viewModelScope.launch {
            val res = providerJobAssetManager.pauseJob(jobId)
            _unifiedJobs.value = providerJobAssetManager.getAllUnifiedJobs(null)
            _phase12Feedback.value = res.fold(
                onSuccess = { "Paused job '$jobId'." },
                onFailure = { it.message }
            )
        }
    }

    fun resumeUnifiedJob(jobId: String) {
        viewModelScope.launch {
            val res = providerJobAssetManager.resumeJob(jobId)
            _unifiedJobs.value = providerJobAssetManager.getAllUnifiedJobs(null)
            _phase12Feedback.value = res.fold(
                onSuccess = { "Resumed job '$jobId'." },
                onFailure = { it.message }
            )
        }
    }

    fun retryUnifiedJob(jobId: String) {
        viewModelScope.launch {
            val res = providerJobAssetManager.retryJob(jobId)
            _unifiedJobs.value = providerJobAssetManager.getAllUnifiedJobs(null)
            _phase12Feedback.value = res.fold(
                onSuccess = { "Queued retry for job '$jobId'." },
                onFailure = { it.message }
            )
        }
    }

    fun cancelUnifiedJob(jobId: String) {
        viewModelScope.launch {
            val res = providerJobAssetManager.cancelJob(jobId)
            _unifiedJobs.value = providerJobAssetManager.getAllUnifiedJobs(null)
            _phase12Feedback.value = res.fold(
                onSuccess = { "Cancelled job '$jobId' (existing completed assets preserved)." },
                onFailure = { it.message }
            )
        }
    }

    fun renameMasterAsset(asset: MasterAssetItem, newName: String) {
        viewModelScope.launch {
            val res = providerJobAssetManager.renameMasterAsset(asset, newName)
            _masterAssets.value = providerJobAssetManager.getAllMasterAssets(null)
            _phase12Feedback.value = res.fold(
                onSuccess = { "Renamed asset to '$newName'." },
                onFailure = { it.message }
            )
        }
    }

    fun deleteMasterAssetConfirmed(asset: MasterAssetItem) {
        viewModelScope.launch {
            val res = providerJobAssetManager.deleteMasterAssetWithConfirmation(asset, userConfirmed = true)
            _masterAssets.value = providerJobAssetManager.getAllMasterAssets(null)
            _masterControlSnapshot.value = masterControlEcosystemManager.computeMasterControlSnapshot(_currentProjectId.value)
            _phase12Feedback.value = res.fold(
                onSuccess = { "Deleted asset '${asset.title}'." },
                onFailure = { it.message }
            )
        }
    }

    fun createIsolatedMovieProject(
        title: String,
        genre: String,
        language: String,
        durationMinutes: Int,
        visualStyle: String,
        switchActive: Boolean = true
    ) {
        viewModelScope.launch {
            val res = providerJobAssetManager.createIsolatedProject(title, genre, language, durationMinutes, visualStyle)
            res.onSuccess { entity ->
                if (switchActive) {
                    _currentProjectId.value = entity.projectId
                }
                refreshMasterControlInternal(_currentProjectId.value)
                _phase12Feedback.value = "Created isolated project '${entity.title}' (${entity.projectId})."
            }.onFailure { err ->
                _phase12Feedback.value = err.message
            }
        }
    }

    fun switchActiveProjectPhase12(projectId: String) {
        viewModelScope.launch {
            _currentProjectId.value = projectId
            refreshMasterControlInternal(projectId)
            _phase12Feedback.value = "Switched active project workspace to $projectId."
        }
    }

    fun exportActiveProjectJsonData() {
        viewModelScope.launch {
            val res = securityAndAccountManager.exportUserProjectDataJson(_currentProjectId.value)
            _phase12Feedback.value = res.fold(
                onSuccess = { file -> "Exported project JSON backup: ${file.name} (${file.length()} bytes)" },
                onFailure = { "Export failed: ${it.message}" }
            )
        }
    }

    fun reserveAndConfirmCreditsForOperation(
        amount: Int,
        operationLabel: String,
        jobId: String,
        userConfirmed: Boolean
    ) {
        viewModelScope.launch {
            val res = securityAndAccountManager.reserveCreditsWithConfirmation(
                projectId = _currentProjectId.value,
                amount = amount,
                actionLabel = operationLabel,
                jobId = jobId,
                userConfirmed = userConfirmed
            )
            _creditUsageSummary.value = securityAndAccountManager.getCreditUsageSummary()
            _phase12Feedback.value = res.fold(
                onSuccess = { "Reserved $amount credits after confirmation for '$operationLabel'." },
                onFailure = { it.message }
            )
        }
    }

    fun refreshAdminTelemetryPhase12() {
        viewModelScope.launch {
            _adminTelemetrySummary.value = securityAndAccountManager.getAdminTelemetrySummary()
        }
    }

    fun adminAdjustCreditsGuarded(newBalance: Int, reason: String) {
        viewModelScope.launch {
            val res = securityAndAccountManager.adminAdjustCreditsGuarded(newBalance, reason)
            _adminTelemetrySummary.value = securityAndAccountManager.getAdminTelemetrySummary()
            _creditUsageSummary.value = securityAndAccountManager.getCreditUsageSummary()
            _phase12Feedback.value = res.fold(
                onSuccess = { "Admin updated credit balance to $newBalance." },
                onFailure = { it.message }
            )
        }
    }

    fun markAllNotificationsReadPhase12() {
        viewModelScope.launch {
            securityAndAccountManager.markAllNotificationsRead()
            _masterControlSnapshot.value = masterControlEcosystemManager.computeMasterControlSnapshot(_currentProjectId.value)
        }
    }

    fun runLiveSystemDiagnosticsPhase12() {
        viewModelScope.launch {
            _isPhase12Busy.value = true
            _systemHealthDiagnostics.value = masterControlEcosystemManager.runLiveSystemHealthDiagnostics()
            _phase12Feedback.value = "Live system diagnostics completed."
            _isPhase12Busy.value = false
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // PHASE 13: Visual Production Studio, Realism, Enhancement & Version Actions
    // ═══════════════════════════════════════════════════════════════════════════

    fun initializePhase13Studio() {
        viewModelScope.launch {
            _isPhase13Busy.value = true
            val pid = _currentProjectId.value
            visualProductionManager.ensureDefaultPresetsSeeded(pid)
            characterConsistencyEngine.syncFromLegacyCharacterDna(pid)
            _phase13ProviderCapabilities.value = visualProductionManager.inspectAllProviderVisualCapabilities()
            _phase13LatestContinuity.value = visualProductionManager.inspectSceneVisualContinuity(pid, 1)
            _isPhase13Busy.value = false
        }
    }

    fun submitPhase13VisualProduction(request: VisualProductionRequest) {
        viewModelScope.launch {
            _isPhase13Busy.value = true
            val res = visualProductionManager.executeVisualProduction(request)
            res.onSuccess { ver ->
                val media = if (ver.mediaType == GenerationMediaType.IMAGE.name) GenerationMediaType.IMAGE else GenerationMediaType.VIDEO
                _phase13LatestRealismReport.value = visualRealismEngine.analyzeVisualRealism(ver.assetId, ver.fileUri, media, request.prompt)
                visualRealismEngine.runVisualQualityControl(
                    projectId = ver.projectId,
                    assetId = ver.assetId,
                    assetUri = ver.fileUri,
                    mediaType = media,
                    sceneNumber = ver.sceneNumber,
                    expectedAspectRatio = request.aspectRatio
                )
                _phase13Feedback.value = "Rendered v${ver.versionNumber} (${ver.outputResolutionLabel})."
            }.onFailure { err ->
                _phase13Feedback.value = err.message
            }
            _isPhase13Busy.value = false
        }
    }

    fun analyzeVersionRealismAndQcPhase13(version: VisualAssetVersionEntity) {
        viewModelScope.launch {
            _isPhase13Busy.value = true
            val media = if (version.mediaType == GenerationMediaType.IMAGE.name) GenerationMediaType.IMAGE else GenerationMediaType.VIDEO
            _phase13LatestRealismReport.value = visualRealismEngine.analyzeVisualRealism(version.assetId, version.fileUri, media, version.promptUsed)
            val qc = visualRealismEngine.runVisualQualityControl(
                projectId = version.projectId,
                assetId = version.assetId,
                assetUri = version.fileUri,
                mediaType = media,
                sceneNumber = version.sceneNumber,
                expectedAspectRatio = "16:9"
            )
            _phase13Feedback.value = "QC Status for v${version.versionNumber}: ${qc.overallStatus.name} (${qc.actualWidth}x${qc.actualHeight})."
            _isPhase13Busy.value = false
        }
    }

    fun applyEnhancementPhase13(
        version: VisualAssetVersionEntity,
        operation: EnhancementOperation,
        targetResolution: ProductionResolutionOption = ProductionResolutionOption.RES_4K,
        targetAspectRatio: String = "16:9"
    ) {
        viewModelScope.launch {
            _isPhase13Busy.value = true
            val res = visualRealismEngine.applyEnhancement(version, operation, targetResolution, targetAspectRatio)
            _phase13Feedback.value = res.fold(
                onSuccess = { newVer -> "Created enhanced v${newVer.versionNumber}: ${newVer.outputResolutionLabel} (Original preserved)." },
                onFailure = { it.message }
            )
            _isPhase13Busy.value = false
        }
    }

    fun approveVersionPhase13(versionId: String) {
        viewModelScope.launch {
            val res = visualProductionManager.approveAssetVersion(versionId)
            _phase13Feedback.value = res.fold(
                onSuccess = { "Approved v${it.versionNumber}." },
                onFailure = { it.message }
            )
        }
    }

    fun rejectVersionPhase13(versionId: String, reason: String) {
        viewModelScope.launch {
            val res = visualProductionManager.rejectAssetVersion(versionId, reason)
            _phase13Feedback.value = res.fold(
                onSuccess = { "Marked v${it.versionNumber} rejected." },
                onFailure = { it.message }
            )
        }
    }

    fun restoreVersionPhase13(versionId: String, confirmOverwriteApproved: Boolean) {
        viewModelScope.launch {
            val res = visualProductionManager.restorePreviousVersion(versionId, confirmOverwriteApproved)
            _phase13Feedback.value = res.fold(
                onSuccess = { "Restored version as v${it.versionNumber}." },
                onFailure = { it.message }
            )
        }
    }

    fun saveCustomPresetPhase13(
        name: String,
        category: String,
        description: String,
        lighting: String,
        palette: String,
        cameraLook: String,
        negatives: String
    ) {
        viewModelScope.launch {
            val res = visualProductionManager.saveCustomStylePreset(
                _currentProjectId.value, name, category, description, lighting, palette, cameraLook, negatives
            )
            _phase13Feedback.value = res.fold(
                onSuccess = { "Saved custom style preset '${it.name}'." },
                onFailure = { it.message }
            )
        }
    }

    fun planClipsPhase13(providerId: String, totalSeconds: Int) {
        viewModelScope.launch {
            _phase13ClipPlan.value = visualProductionManager.planLongFormMovieClips(_currentProjectId.value, providerId, totalSeconds)
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // PHASE 14: Supreme Character DNA & Multi-Scene Consistency Actions
    // ═══════════════════════════════════════════════════════════════════════════

    fun initializePhase14Hub() {
        viewModelScope.launch {
            _isPhase14Busy.value = true
            val pid = _currentProjectId.value
            characterConsistencyEngine.syncFromLegacyCharacterDna(pid)
            _phase14DashboardSummary.value = characterConsistencyEngine.getDashboardSummary(pid)
            _phase14AuditResult.value = characterConsistencyEngine.runMultiSceneConsistencyAudit(pid)
            _isPhase14Busy.value = false
        }
    }

    fun saveCharacterProfilePhase14(profile: SupremeCharacterProfileEntity, unlockOverride: Boolean = false) {
        viewModelScope.launch {
            _isPhase14Busy.value = true
            val res = characterConsistencyEngine.saveOrUpdateProfile(profile, explicitUnlockOverride = unlockOverride)
            _phase14DashboardSummary.value = characterConsistencyEngine.getDashboardSummary(profile.projectId)
            _phase14AuditResult.value = characterConsistencyEngine.runMultiSceneConsistencyAudit(profile.projectId)
            _phase14Feedback.value = res.fold(
                onSuccess = { "Saved '${it.characterName}' v${it.profileVersion}." },
                onFailure = { it.message }
            )
            _isPhase14Busy.value = false
        }
    }

    fun updateCharacterLocksPhase14(
        characterId: String,
        lockUpdate: CharacterLockStateUpdate,
        approveProfile: Boolean? = null
    ) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = characterConsistencyEngine.updateLocks(pid, characterId, lockUpdate, approveProfile)
            _phase14DashboardSummary.value = characterConsistencyEngine.getDashboardSummary(pid)
            _phase14Feedback.value = res.fold(
                onSuccess = { "Updated locks/approval for '${it.characterName}' (${it.approvalStatus})." },
                onFailure = { it.message }
            )
        }
    }

    fun addCharacterReferencePhase14(
        characterId: String,
        angleType: ReferenceAngleType,
        imageUri: String,
        approve: Boolean = true,
        lock: Boolean = true
    ) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = characterConsistencyEngine.addCharacterReference(pid, characterId, angleType, imageUri, approveImmediately = approve, lockImmediately = lock)
            _phase14DashboardSummary.value = characterConsistencyEngine.getDashboardSummary(pid)
            _phase14AuditResult.value = characterConsistencyEngine.runMultiSceneConsistencyAudit(pid)
            _phase14Feedback.value = res.fold(
                onSuccess = { "Added ${angleType.label} reference v${it.versionNumber}." },
                onFailure = { it.message }
            )
        }
    }

    fun deleteCharacterReferencePhase14(referenceId: String, confirmed: Boolean) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = characterConsistencyEngine.deleteReferenceGuarded(referenceId, confirmed)
            _phase14DashboardSummary.value = characterConsistencyEngine.getDashboardSummary(pid)
            _phase14Feedback.value = res.fold(
                onSuccess = { "Deleted reference." },
                onFailure = { it.message }
            )
        }
    }

    fun recordSceneMemoryPhase14(
        characterId: String,
        sceneNumber: Int,
        location: String,
        clothing: String,
        physicalCondition: String,
        emotionalState: EmotionalPerformanceState,
        props: String,
        injuries: String,
        dialogueContext: String
    ) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = characterConsistencyEngine.recordCharacterSceneMemory(
                projectId = pid,
                characterId = characterId,
                sceneNumber = sceneNumber,
                location = location,
                clothing = clothing,
                physicalCondition = physicalCondition,
                emotionalState = emotionalState,
                props = props,
                injuries = injuries,
                dialogueContext = dialogueContext
            )
            _phase14AuditResult.value = characterConsistencyEngine.runMultiSceneConsistencyAudit(pid)
            _phase14DashboardSummary.value = characterConsistencyEngine.getDashboardSummary(pid)
            _phase14Feedback.value = res.fold(
                onSuccess = { "Saved Scene $sceneNumber memory (${emotionalState.label})." },
                onFailure = { it.message }
            )
        }
    }

    fun saveCostumeTimelinePhase14(
        characterId: String,
        costumeName: String,
        costumeDescription: String,
        sceneStart: Int,
        sceneEnd: Int,
        justification: String
    ) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = characterConsistencyEngine.upsertCostumeTimeline(
                projectId = pid,
                characterId = characterId,
                costumeName = costumeName,
                costumeDescription = costumeDescription,
                sceneStart = sceneStart,
                sceneEnd = sceneEnd,
                isPlannedChange = true,
                changeJustification = justification
            )
            _phase14AuditResult.value = characterConsistencyEngine.runMultiSceneConsistencyAudit(pid)
            _phase14DashboardSummary.value = characterConsistencyEngine.getDashboardSummary(pid)
            _phase14Feedback.value = res.fold(
                onSuccess = { "Saved costume '${it.costumeName}' for scenes ${it.sceneStart}..${it.sceneEnd}." },
                onFailure = { it.message }
            )
        }
    }

    fun saveVoiceDnaPhase14(voice: CharacterVoiceDnaEntity) {
        viewModelScope.launch {
            val res = characterConsistencyEngine.saveVoiceDna(voice)
            _phase14Feedback.value = res.fold(
                onSuccess = { "Saved Voice DNA (${it.voiceId})." },
                onFailure = { it.message }
            )
        }
    }

    fun restoreCharacterVersionPhase14(versionId: String) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = characterConsistencyEngine.restoreCharacterVersion(versionId)
            _phase14AuditResult.value = characterConsistencyEngine.runMultiSceneConsistencyAudit(pid)
            _phase14DashboardSummary.value = characterConsistencyEngine.getDashboardSummary(pid)
            _phase14Feedback.value = res.fold(
                onSuccess = { "Restored '${it.characterName}' as v${it.profileVersion}." },
                onFailure = { it.message }
            )
        }
    }

    fun runConsistencyAuditPhase14() {
        viewModelScope.launch {
            _isPhase14Busy.value = true
            val pid = _currentProjectId.value
            _phase14AuditResult.value = characterConsistencyEngine.runMultiSceneConsistencyAudit(pid)
            _phase14DashboardSummary.value = characterConsistencyEngine.getDashboardSummary(pid)
            _phase14Feedback.value = "Multi-scene character consistency audit refreshed."
            _isPhase14Busy.value = false
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // PHASE 15: Supreme Story-to-Full-Movie Automation Actions
    // ═══════════════════════════════════════════════════════════════════════════

    fun clearPhase15Feedback() {
        _phase15Feedback.value = null
    }

    fun refreshPhase15Workspace(projectId: String = _currentProjectId.value) {
        viewModelScope.launch {
            _phase15Workspace.value = storyToMovieEngine.loadWorkspaceSnapshot(projectId)
        }
    }

    fun saveWizardProjectPhase15(config: MovieCreationWizardConfig) {
        viewModelScope.launch {
            _isPhase15Busy.value = true
            try {
                _currentProjectId.value = config.projectId
                val wf = storyToMovieEngine.createOrUpdateWizardProject(config)
                _phase15Workspace.value = storyToMovieEngine.loadWorkspaceSnapshot(config.projectId)
                _phase15Feedback.value = "Saved wizard setup for '${wf.movieTitle}' (${wf.language})."
            } catch (e: Exception) {
                _phase15Feedback.value = e.message ?: "Failed to save wizard setup."
            } finally {
                _isPhase15Busy.value = false
            }
        }
    }

    fun developStoryPhase15() {
        viewModelScope.launch {
            _isPhase15Busy.value = true
            val pid = _currentProjectId.value
            val res = storyToMovieEngine.developStory(pid)
            _phase15Workspace.value = storyToMovieEngine.loadWorkspaceSnapshot(pid)
            _phase15Feedback.value = res.fold(
                onSuccess = { "Story v${it.versionNumber} drafted (${it.aiSource})." },
                onFailure = { it.message }
            )
            _isPhase15Busy.value = false
        }
    }

    fun updateAndApproveStoryPhase15(blueprint: EditableStoryBlueprint, approve: Boolean, unlockOverride: Boolean = false) {
        viewModelScope.launch {
            _isPhase15Busy.value = true
            val pid = _currentProjectId.value
            val res = storyToMovieEngine.updateAndApproveStory(pid, blueprint, approve, unlockOverride)
            _phase15Workspace.value = storyToMovieEngine.loadWorkspaceSnapshot(pid)
            _phase15Feedback.value = res.fold(
                onSuccess = { "Story v${it.versionNumber} ${if (it.isApproved) "approved & locked" else "saved"}." },
                onFailure = { it.message }
            )
            _isPhase15Busy.value = false
        }
    }

    fun generateScreenplayPhase15() {
        viewModelScope.launch {
            _isPhase15Busy.value = true
            val pid = _currentProjectId.value
            val res = storyToMovieEngine.generateCompleteScreenplay(pid)
            _phase15Workspace.value = storyToMovieEngine.loadWorkspaceSnapshot(pid)
            _phase15Feedback.value = res.fold(
                onSuccess = { "Screenplay v${it.versionNumber} generated (${it.sceneCount} scenes)." },
                onFailure = { it.message }
            )
            _isPhase15Busy.value = false
        }
    }

    fun approveScreenplayPhase15() {
        viewModelScope.launch {
            _isPhase15Busy.value = true
            val pid = _currentProjectId.value
            val scenes = appDatabase.screenplayDao().getScenesDirect(pid)
            val res = storyToMovieEngine.updateAndApproveScreenplay(pid, scenes, approve = true, changeNotes = "Director approved screenplay")
            _phase15Workspace.value = storyToMovieEngine.loadWorkspaceSnapshot(pid)
            _phase15Feedback.value = res.fold(
                onSuccess = { "Screenplay v${it.versionNumber} approved." },
                onFailure = { it.message }
            )
            _isPhase15Busy.value = false
        }
    }

    fun buildBreakdownsAndStoryboardPhase15() {
        viewModelScope.launch {
            _isPhase15Busy.value = true
            val pid = _currentProjectId.value
            storyToMovieEngine.buildSceneBreakdowns(pid, autoApprove = true)
            storyToMovieEngine.generateStoryboardForProject(pid, approveImmediately = true)
            val prep = storyToMovieEngine.prepareCharactersAndWorld(pid, allowProceedWithoutRefs = true)
            _phase15Workspace.value = storyToMovieEngine.loadWorkspaceSnapshot(pid).copy(characterWorldPrep = prep)
            _phase15Feedback.value = "Prepared breakdowns, storyboard shots, ${prep.preparedCharacterNames.size} character(s) & ${prep.worldLocations.size} location(s)."
            _isPhase15Busy.value = false
        }
    }

    fun approvePaidGenerationPhase15(approved: Boolean) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            storyToMovieEngine.approvePaidGeneration(pid, approved)
            _phase15Workspace.value = storyToMovieEngine.loadWorkspaceSnapshot(pid)
            _phase15Feedback.value = if (approved) "Paid generation approved." else "Paid generation approval cleared."
        }
    }

    fun startProductionPhase15() {
        viewModelScope.launch {
            _isPhase15Busy.value = true
            val pid = _currentProjectId.value
            val res = storyToMovieEngine.startAutomatedProduction(pid)
            _phase15Workspace.value = res.getOrElse { storyToMovieEngine.loadWorkspaceSnapshot(pid) }
            _phase15Feedback.value = res.fold(
                onSuccess = { it.workflow?.statusMessage ?: "Automated production updated." },
                onFailure = { it.message }
            )
            _isPhase15Busy.value = false
        }
    }

    fun pauseProductionPhase15() {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            storyToMovieEngine.pauseProduction(pid)
            _phase15Workspace.value = storyToMovieEngine.loadWorkspaceSnapshot(pid)
            _phase15Feedback.value = "Production paused."
        }
    }

    fun cancelProductionPhase15() {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            storyToMovieEngine.cancelProduction(pid)
            _phase15Workspace.value = storyToMovieEngine.loadWorkspaceSnapshot(pid)
            _phase15Feedback.value = "Production cancelled."
        }
    }

    fun retryFailedStepsPhase15() {
        viewModelScope.launch {
            _isPhase15Busy.value = true
            val pid = _currentProjectId.value
            val res = storyToMovieEngine.retryFailedSteps(pid)
            _phase15Workspace.value = res.getOrElse { storyToMovieEngine.loadWorkspaceSnapshot(pid) }
            _phase15Feedback.value = res.fold(
                onSuccess = { "Retried failed/blocked steps." },
                onFailure = { it.message }
            )
            _isPhase15Busy.value = false
        }
    }

    fun runExportPhase15(config: HonestMovieExportConfig) {
        viewModelScope.launch {
            _isPhase15Busy.value = true
            val pid = _currentProjectId.value
            val outcome = honestMovieExporter.exportMovieHonest(pid, config) { pct, msg ->
                _phase15ExportProgress.value = pct to msg
            }
            _phase15Workspace.value = storyToMovieEngine.loadWorkspaceSnapshot(pid)
            _phase15Feedback.value = if (outcome.isRealPlayableMp4) {
                "Verified MP4 exported: ${outcome.exportRecord.outputFileName} (${outcome.exportRecord.fileSizeBytes} bytes)"
            } else {
                outcome.exportRecord.blockerOrFailureReason ?: "Export blocked/failed honestly."
            }
            _isPhase15Busy.value = false
        }
    }

    fun reopenMovieProjectPhase15(projectId: String) {
        viewModelScope.launch {
            _isPhase15Busy.value = true
            _currentProjectId.value = projectId
            val res = storyToMovieEngine.reopenMovieProject(projectId)
            res.onSuccess { _phase15Workspace.value = it }
            _phase15Feedback.value = res.fold(
                onSuccess = { "Reopened '${it.workflow?.movieTitle ?: projectId}' (${it.workflow?.currentStage})." },
                onFailure = { it.message }
            )
            _isPhase15Busy.value = false
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // PHASE 16: Supreme AI Acting, Dialogue, Voice & Lip-Sync Engine Actions
    // ═══════════════════════════════════════════════════════════════════════════

    fun clearPhase16Feedback() {
        _phase16Feedback.value = null
    }

    fun refreshPhase16Workspace(projectId: String = _currentProjectId.value, sceneNum: Int = 1) {
        viewModelScope.launch {
            _phase16Workspace.value = voiceLipSyncEngine.loadWorkspaceSnapshot(
                projectId = projectId,
                selectedSceneNumber = sceneNum,
                paidApproved = _phase16Workspace.value.paidGenerationApproved,
                lastExportResult = _phase16Workspace.value.lastExportResult
            )
        }
    }

    fun setPhase16PaidApproval(approved: Boolean) {
        _phase16Workspace.value = _phase16Workspace.value.copy(paidGenerationApproved = approved)
        _phase16Feedback.value = if (approved) "Cloud speech/lip-sync approval enabled." else "Paid cloud operations require approval."
    }

    fun generatePhase16Dialogue(request: DialogueGenerationRequest) {
        viewModelScope.launch {
            _isPhase16Busy.value = true
            val res = phase16Director.generateSceneDialogues(request)
            refreshPhase16Workspace(request.projectId, request.sceneNumber)
            _phase16Feedback.value = res.fold(
                onSuccess = { "Generated ${it.size} dialogue line(s) + acting cues in ${request.language}." },
                onFailure = { it.message ?: "Dialogue generation failed." }
            )
            _isPhase16Busy.value = false
        }
    }

    fun editOrApprovePhase16Line(lineId: String, newText: String, approve: Boolean) {
        viewModelScope.launch {
            val res = phase16Director.editOrApproveDialogueLine(lineId, newText, approve = approve)
            val pid = _currentProjectId.value
            refreshPhase16Workspace(pid, _phase16Workspace.value.selectedSceneNumber)
            _phase16Feedback.value = res.fold(
                onSuccess = { if (approve) "Approved dialogue v${it.versionNumber}." else "Saved edit v${it.versionNumber}." },
                onFailure = { it.message }
            )
        }
    }

    fun regeneratePhase16Line(lineId: String, emotion: ActingEmotion) {
        viewModelScope.launch {
            _isPhase16Busy.value = true
            val res = phase16Director.regenerateSingleDialogueLine(lineId, emotion, "Regenerated Dramatic")
            refreshPhase16Workspace(_currentProjectId.value, _phase16Workspace.value.selectedSceneNumber)
            _phase16Feedback.value = res.fold(
                onSuccess = { "Regenerated line v${it.versionNumber} (${it.emotionalState})." },
                onFailure = { it.message }
            )
            _isPhase16Busy.value = false
        }
    }

    fun previewPhase16MultilingualAdaptation(lineId: String, targetLanguage: String) {
        viewModelScope.launch {
            _isPhase16Busy.value = true
            val res = phase16Director.buildMultilingualAdaptationPreview(lineId, targetLanguage)
            res.onSuccess { _phase16MultilingualPreview.value = it }
            _phase16Feedback.value = res.fold(
                onSuccess = { "Previewed Literal vs Cultural adaptation for $targetLanguage (approve to apply)." },
                onFailure = { it.message }
            )
            _isPhase16Busy.value = false
        }
    }

    fun applyPhase16MultilingualAdaptation(lineId: String, targetLang: String, text: String, approved: Boolean) {
        viewModelScope.launch {
            val res = phase16Director.applyApprovedLanguageAdaptation(lineId, targetLang, text, approved)
            if (res.isSuccess) _phase16MultilingualPreview.value = null
            refreshPhase16Workspace(_currentProjectId.value, _phase16Workspace.value.selectedSceneNumber)
            _phase16Feedback.value = res.fold(
                onSuccess = { "Applied $targetLang adaptation (v${it.versionNumber}); prior version archived." },
                onFailure = { it.message }
            )
        }
    }

    fun savePhase16VoiceProfile(
        characterId: String, voiceId: String, language: String, accent: String,
        pitch: Float, speed: Float, tone: String, texture: String, range: String,
        pronunciation: String, providerId: String
    ) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = phase16Director.saveExtendedVoiceProfile(
                projectId = pid, characterId = characterId, voiceProfileId = voiceId,
                language = language, accent = accent, pitch = pitch, speakingSpeed = speed,
                tone = tone, voiceTexture = texture, emotionalRange = range,
                pronunciationNotes = pronunciation, providerId = providerId
            )
            refreshPhase16Workspace(pid, _phase16Workspace.value.selectedSceneNumber)
            _phase16Feedback.value = res.fold(
                onSuccess = { "Saved Character Voice DNA '${it.voiceId}' ($language)." },
                onFailure = { it.message }
            )
        }
    }

    fun registerPhase16VoiceConsent(
        characterId: String, ownerName: String, granted: Boolean, sampleUri: String, providerId: String
    ) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = phase16Director.registerAuthorizedVoiceSampleConsent(
                projectId = pid, characterId = characterId, voiceOwnerName = ownerName,
                explicitPermissionGranted = granted, authorizedSampleUri = sampleUri, providerId = providerId
            )
            refreshPhase16Workspace(pid, _phase16Workspace.value.selectedSceneNumber)
            _phase16Feedback.value = res.fold(
                onSuccess = { "Verified voice consent for '${it.voiceOwnerName}'." },
                onFailure = { it.message }
            )
        }
    }

    fun revokePhase16VoiceConsent(consentId: String) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            phase16Director.revokeAndDeleteVoiceConsentSample(pid, consentId)
            refreshPhase16Workspace(pid, _phase16Workspace.value.selectedSceneNumber)
            _phase16Feedback.value = "Revoked consent and removed voice sample association."
        }
    }

    fun generatePhase16ActingDirections(
        sceneNum: Int, emotion: ActingEmotion, style: EmotionalVoiceStyle, note: String, providerId: String
    ) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val dirs = phase16Director.generateActingDirectionsForScene(pid, sceneNum, emotion, style, note, providerId)
            refreshPhase16Workspace(pid, sceneNum)
            _phase16Feedback.value = "Prepared acting & emotional voice cues for ${dirs.size} character(s)."
        }
    }

    fun synthesizePhase16VoiceLine(lineId: String, providerId: String) {
        viewModelScope.launch {
            _isPhase16Busy.value = true
            val pid = _currentProjectId.value
            val approved = _phase16Workspace.value.paidGenerationApproved
            val res = voiceLipSyncEngine.generateVoiceForLine(lineId, providerId, approved)
            refreshPhase16Workspace(pid, _phase16Workspace.value.selectedSceneNumber)
            _phase16Feedback.value = res.fold(
                onSuccess = { "Synthesized dialogue audio: ${it.audioFileUri?.substringAfterLast('/')}" },
                onFailure = { it.message ?: "Synthesis unavailable." }
            )
            _isPhase16Busy.value = false
        }
    }

    fun togglePhase16AudioPreview(audioPath: String) {
        if (_phase16PlayingAudioUri.value == audioPath) {
            runCatching { phase16MediaPlayer?.stop(); phase16MediaPlayer?.release() }
            phase16MediaPlayer = null
            _phase16PlayingAudioUri.value = null
            return
        }
        runCatching {
            phase16MediaPlayer?.stop()
            phase16MediaPlayer?.release()
            val file = RealAudioSynthesisAndQcService.resolveLocalFile(getApplication(), audioPath)
                ?: throw IllegalStateException("Audio file missing.")
            phase16MediaPlayer = android.media.MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    _phase16PlayingAudioUri.value = null
                    release()
                    phase16MediaPlayer = null
                }
                prepare()
                start()
            }
            _phase16PlayingAudioUri.value = audioPath
        }.onFailure { err ->
            _phase16PlayingAudioUri.value = null
            _phase16Feedback.value = "Audio preview unavailable: ${err.message}"
        }
    }

    fun exportPhase16AudioWav(fileName: String) {
        viewModelScope.launch {
            _isPhase16Busy.value = true
            val pid = _currentProjectId.value
            val res = voiceLipSyncEngine.exportSceneAudioMasterWav(pid, fileName)
            _phase16Workspace.value = voiceLipSyncEngine.loadWorkspaceSnapshot(
                projectId = pid,
                selectedSceneNumber = _phase16Workspace.value.selectedSceneNumber,
                paidApproved = _phase16Workspace.value.paidGenerationApproved,
                lastExportResult = res
            )
            _phase16Feedback.value = res.message
            _isPhase16Busy.value = false
        }
    }

    fun adjustPhase16LineTiming(lineId: String, startMs: Long, endMs: Long) {
        viewModelScope.launch {
            val line = appDatabase.dialogueLineItemDao().getLineById(lineId) ?: return@launch
            val res = phase16Director.editOrApproveDialogueLine(lineId, line.primaryText, startMs, endMs)
            refreshPhase16Workspace(_currentProjectId.value, _phase16Workspace.value.selectedSceneNumber)
            _phase16Feedback.value = res.fold(
                onSuccess = { "Updated timeline slot (${it.startTimeMs}–${it.endTimeMs}ms)." },
                onFailure = { it.message }
            )
        }
    }

    fun approvePhase16DialogueSequence(sceneNum: Int) {
        viewModelScope.launch {
            val count = phase16Director.approveDialogueSequenceForScene(_currentProjectId.value, sceneNum)
            refreshPhase16Workspace(_currentProjectId.value, sceneNum)
            _phase16Feedback.value = "Approved $count dialogue line(s) for Scene #$sceneNum."
        }
    }

    fun runPhase16AutoSceneVoice(sceneNum: Int, speechProviderId: String) {
        viewModelScope.launch {
            _isPhase16Busy.value = true
            val pid = _currentProjectId.value
            val res = voiceLipSyncEngine.runAutomaticSceneVoiceProduction(
                projectId = pid,
                sceneNumber = sceneNum,
                speechProviderId = speechProviderId,
                paidApproved = _phase16Workspace.value.paidGenerationApproved
            )
            refreshPhase16Workspace(pid, sceneNum)
            _phase16Feedback.value = res.fold(
                onSuccess = { "Scene #$sceneNum pipeline: ${it.overallStatus} (${it.statusDetail})" },
                onFailure = { it.message }
            )
            _isPhase16Busy.value = false
        }
    }

    fun approvePhase16SceneJob(sceneNum: Int) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            voiceLipSyncEngine.approveSceneVoiceProduction(pid, sceneNum)
            refreshPhase16Workspace(pid, sceneNum)
            _phase16Feedback.value = "Scene #$sceneNum voice production approved."
        }
    }

    fun runPhase16LipSyncJob(sceneNum: Int, lineId: String?, charId: String, vPath: String, aPath: String, provId: String) {
        viewModelScope.launch {
            _isPhase16Busy.value = true
            val pid = _currentProjectId.value
            val job = voiceLipSyncEngine.runLipSyncPipeline(
                projectId = pid, sceneNumber = sceneNum, lineId = lineId, characterId = charId,
                inputVideoUri = vPath, inputAudioUri = aPath, providerId = provId,
                paidApproved = _phase16Workspace.value.paidGenerationApproved
            )
            refreshPhase16Workspace(pid, sceneNum)
            _phase16Feedback.value = "Lip-Sync [${job.jobStatus}]: ${job.errorOrHonestyReason}"
            _isPhase16Busy.value = false
        }
    }

    fun runPhase16ContinuityAndQc(sceneNum: Int) {
        viewModelScope.launch {
            refreshPhase16Workspace(_currentProjectId.value, sceneNum)
            _phase16Feedback.value = _phase16Workspace.value.latestQcReport?.summary
        }
    }

    fun muxDialogueAudioOntoVideo(
        sceneNum: Int,
        lineId: String?,
        characterId: String,
        videoPath: String,
        audioPath: String
    ) {
        viewModelScope.launch {
            _isPhase16Busy.value = true
            val pid = _currentProjectId.value
            val outDir = File(getApplication<Application>().filesDir, "adya_muxed_dialogue/$pid").apply { mkdirs() }
            val outFile = File(outDir, "muxed_s${sceneNum}_${System.currentTimeMillis()}.mp4")
            val muxRes = localAudioVideoMuxer.muxVideoWithAudio(videoPath, audioPath, outFile)
            muxRes.onSuccess { res ->
                appDatabase.lipSyncJobVersionDao().upsertJob(
                    LipSyncJobVersionEntity(
                        jobId = "ls-mux-${System.currentTimeMillis()}",
                        projectId = pid,
                        sceneNumber = sceneNum,
                        lineId = lineId,
                        characterId = characterId,
                        inputVideoUri = videoPath,
                        inputAudioUri = audioPath,
                        characterRefUri = null,
                        language = "Mixed",
                        timingOffsetMs = 0L,
                        durationMs = res.durationMs,
                        providerId = "on-device-mediamuxer-track-only",
                        jobStatus = "COMPLETED",
                        speechSegmentsJson = "[\"0ms-${res.durationMs}ms\"]",
                        facialPreservationNotes = "Audio+Video Track Muxed ONLY (not neural lip deformation)",
                        outputVideoUri = res.outputUri,
                        versionNumber = (phase16Workspace.value.lipSyncJobs.maxOfOrNull { it.versionNumber } ?: 0) + 1,
                        errorOrHonestyReason = res.note
                    )
                )
                appDatabase.generatedAssetDao().insertAsset(
                    GeneratedAssetEntity(
                        assetId = "asset-mux-${System.currentTimeMillis()}",
                        projectId = pid,
                        sceneId = "scene-$sceneNum",
                        sceneNumber = sceneNum,
                        shotNumber = null,
                        title = "S$sceneNum Audio+Video Track Mux",
                        mediaType = GenerationMediaType.VIDEO.name,
                        assetUri = res.outputUri,
                        thumbnailUri = res.outputUri,
                        providerName = "On-Device MediaMuxer (Audio Track)",
                        prompt = "Dialogue audio track attached to video stream",
                        aspectRatio = "16:9",
                        resolution = "1080p",
                        durationSeconds = (res.durationMs / 1000L).toInt().coerceAtLeast(1),
                        createdAt = System.currentTimeMillis(),
                        isApproved = true,
                        fileSizeBytes = res.outputFile.length()
                    )
                )
                refreshPhase16Workspace(pid, sceneNum)
                _phase16Feedback.value = res.note
            }.onFailure { err ->
                _phase16Feedback.value = err.message ?: "On-device track muxing failed."
            }
            _isPhase16Busy.value = false
        }
    }

    // =====================================================================
    // PHASE 17: SUPREME AI MUSIC COMPOSER, SOUND DESIGN & CINEMATIC AUDIO
    // =====================================================================

    fun clearPhase17Feedback() {
        _phase17Feedback.value = null
    }

    fun refreshPhase17Workspace(
        projectId: String = _currentProjectId.value,
        sceneNum: Int = _phase17Workspace.value.selectedSceneNumber
    ) {
        viewModelScope.launch {
            val current = _phase17Workspace.value
            _phase17Workspace.value = audioTimelineMixEngine.loadWorkspaceSnapshot(
                projectId = projectId,
                selectedSceneNumber = sceneNum,
                paidApproved = current.paidGenerationApproved,
                includeOptionalNarration = current.includeOptionalNarration,
                activeLanguage = current.activeLanguage,
                exportProgressPercent = current.exportProgressPercent
            )
        }
    }

    fun setPhase17Language(lang: String) {
        _phase17Workspace.value = _phase17Workspace.value.copy(activeLanguage = lang)
    }

    fun setPhase17PaidApproval(approved: Boolean) {
        _phase17Workspace.value = _phase17Workspace.value.copy(paidGenerationApproved = approved)
    }

    fun setPhase17IncludeNarration(include: Boolean) {
        _phase17Workspace.value = _phase17Workspace.value.copy(includeOptionalNarration = include)
    }

    fun generatePhase17Music(req: MusicGenerationRequest, parentId: String? = null) {
        viewModelScope.launch {
            _isPhase17Busy.value = true
            val current = _phase17Workspace.value
            val fullReq = req.copy(
                projectId = _currentProjectId.value,
                language = current.activeLanguage,
                paidApproved = current.paidGenerationApproved
            )
            val res = musicAndSoundEngine.generateMusicComposition(fullReq, parentId)
            refreshPhase17Workspace(_currentProjectId.value, req.sceneNumber ?: current.selectedSceneNumber)
            _phase17Feedback.value = res.fold(
                onSuccess = { "Generated ${it.title} (v${it.versionNumber}, ${it.durationMs / 1000}s WAV)." },
                onFailure = { it.message ?: "Music generation failed." }
            )
            _isPhase17Busy.value = false
        }
    }

    fun generatePhase17Bgm(sceneNum: Int, theme: BgmThemePreset, intensity: Float, durationSec: Int) {
        viewModelScope.launch {
            _isPhase17Busy.value = true
            val pid = _currentProjectId.value
            val lang = _phase17Workspace.value.activeLanguage
            val res = musicAndSoundEngine.generateBgmTheme(
                projectId = pid,
                sceneNumber = sceneNum,
                theme = theme,
                intensity = intensity,
                durationSeconds = durationSec,
                language = lang
            )
            refreshPhase17Workspace(pid, sceneNum)
            _phase17Feedback.value = res.fold(
                onSuccess = { "Generated BGM theme: ${it.title}." },
                onFailure = { it.message ?: "BGM generation failed." }
            )
            _isPhase17Busy.value = false
        }
    }

    fun approvePhase17AudioAsset(assetId: String) {
        viewModelScope.launch {
            val updated = musicAndSoundEngine.approveAudioAsset(assetId)
            refreshPhase17Workspace(_currentProjectId.value, _phase17Workspace.value.selectedSceneNumber)
            _phase17Feedback.value = if (updated != null) {
                "Approved '${updated.title}' (v${updated.versionNumber})."
            } else {
                "Audio asset not found."
            }
        }
    }

    fun generatePhase17Sfx(sceneNum: Int, preset: SfxTypePreset, intensity: Float) {
        viewModelScope.launch {
            _isPhase17Busy.value = true
            val pid = _currentProjectId.value
            val res = musicAndSoundEngine.generateSoundEffect(
                projectId = pid,
                sceneNumber = sceneNum,
                sfxType = preset,
                intensity = intensity,
                paidApproved = _phase17Workspace.value.paidGenerationApproved
            )
            refreshPhase17Workspace(pid, sceneNum)
            _phase17Feedback.value = res.fold(
                onSuccess = { "Generated SFX: ${it.title}." },
                onFailure = { it.message ?: "SFX generation failed." }
            )
            _isPhase17Busy.value = false
        }
    }

    fun generatePhase17Env(sceneNum: Int, preset: EnvironmentAmbiencePreset, intensity: Float) {
        viewModelScope.launch {
            _isPhase17Busy.value = true
            val pid = _currentProjectId.value
            val scene = appDatabase.screenplayDao().getScenesDirect(pid).find { it.sceneNumber == sceneNum }
            val resolvedPreset = if (scene != null && preset == EnvironmentAmbiencePreset.INDOOR_ROOM_TONE) {
                musicAndSoundEngine.recommendEnvironmentFromScene(scene)
            } else {
                preset
            }
            val res = musicAndSoundEngine.generateEnvironmentalAudio(
                projectId = pid,
                sceneNumber = sceneNum,
                preset = resolvedPreset,
                durationSeconds = 8,
                intensity = intensity,
                locationTag = scene?.location.orEmpty(),
                timeOfDayTag = scene?.timeOfDay ?: resolvedPreset.preferredTimeOfDay
            )
            refreshPhase17Workspace(pid, sceneNum)
            _phase17Feedback.value = res.fold(
                onSuccess = { "Generated environment bed: ${it.title}." },
                onFailure = { it.message ?: "Environment audio generation failed." }
            )
            _isPhase17Busy.value = false
        }
    }

    fun generatePhase17ActionSound(sceneNum: Int, preset: ActionSoundPreset, offsetMs: Long, intensity: Float) {
        viewModelScope.launch {
            _isPhase17Busy.value = true
            val pid = _currentProjectId.value
            val res = musicAndSoundEngine.generateActionSoundCueAndPlace(
                projectId = pid,
                sceneNumber = sceneNum,
                preset = preset,
                timelineOffsetMs = offsetMs,
                intensity = intensity
            )
            refreshPhase17Workspace(pid, sceneNum)
            _phase17Feedback.value = res.fold(
                onSuccess = { (asset, clip) -> "Placed action SFX '${asset.title}' @ ${clip.startOffsetMs}ms." },
                onFailure = { it.message ?: "Action SFX failed." }
            )
            _isPhase17Busy.value = false
        }
    }

    fun savePhase17CharacterAudioIdentity(
        characterId: String,
        motif: String,
        scale: String,
        intensity: Float
    ) {
        viewModelScope.launch {
            _isPhase17Busy.value = true
            val pid = _currentProjectId.value
            val res = musicAndSoundEngine.createOrUpdateCharacterAudioIdentity(
                projectId = pid,
                characterId = characterId,
                motifSignature = motif,
                scaleAndInstruments = scale,
                defaultIntensity = intensity,
                generateMotifAndEntranceAssets = true,
                approveIdentity = false
            )
            refreshPhase17Workspace(pid, _phase17Workspace.value.selectedSceneNumber)
            _phase17Feedback.value = res.fold(
                onSuccess = { "Saved Character Audio Identity '${it.characterName}' (${it.characterRole})." },
                onFailure = { it.message ?: "Failed saving character audio identity." }
            )
            _isPhase17Busy.value = false
        }
    }

    fun addPhase17AssetToTimeline(sceneNum: Int, track: Phase17AudioTrack, asset: AudioCompositionAssetEntity) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val current = _phase17Workspace.value
            val res = audioTimelineMixEngine.addAssetClipToTimeline(
                projectId = pid,
                sceneNumber = sceneNum,
                track = track,
                asset = asset,
                startOffsetMs = 0L,
                includeNarrationExplicitlyApproved = current.includeOptionalNarration
            )
            refreshPhase17Workspace(pid, sceneNum)
            _phase17Feedback.value = res.fold(
                onSuccess = { "Added '${it.title}' to ${track.label}." },
                onFailure = { it.message ?: "Failed adding clip to timeline." }
            )
        }
    }

    fun syncPhase16DialoguesIntoPhase17Timeline() {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val count = audioTimelineMixEngine.syncPhase16DialoguesIntoTimeline(pid)
            refreshPhase17Workspace(pid, _phase17Workspace.value.selectedSceneNumber)
            _phase17Feedback.value = "Synchronized $count Phase 16 dialogue track(s) into Audio Timeline."
        }
    }

    fun updatePhase17ClipMix(
        clipId: String,
        volume: Float? = null,
        pan: Float? = null,
        isLooping: Boolean? = null,
        isMuted: Boolean? = null,
        isSolo: Boolean? = null,
        fadeInMs: Long? = null,
        fadeOutMs: Long? = null,
        eqLowDb: Float? = null,
        eqMidDb: Float? = null,
        eqHighDb: Float? = null,
        compressionRatio: Float? = null,
        reverbMix: Float? = null,
        noiseReductionAmount: Float? = null
    ) {
        viewModelScope.launch {
            val res = audioTimelineMixEngine.updateClipMixAndTransport(
                clipId = clipId,
                volume = volume,
                pan = pan,
                fadeInMs = fadeInMs,
                fadeOutMs = fadeOutMs,
                isLooping = isLooping,
                isMuted = isMuted,
                isSolo = isSolo,
                eqLowDb = eqLowDb,
                eqMidDb = eqMidDb,
                eqHighDb = eqHighDb,
                compressionRatio = compressionRatio,
                reverbMix = reverbMix,
                noiseReductionAmount = noiseReductionAmount
            )
            refreshPhase17Workspace(_currentProjectId.value, _phase17Workspace.value.selectedSceneNumber)
            res.onFailure { _phase17Feedback.value = it.message }
        }
    }

    fun trimPhase17Clip(clipId: String, startMs: Long, endMs: Long) {
        viewModelScope.launch {
            val res = audioTimelineMixEngine.trimTimelineClip(clipId, startMs, endMs)
            refreshPhase17Workspace(_currentProjectId.value, _phase17Workspace.value.selectedSceneNumber)
            _phase17Feedback.value = res.fold(
                onSuccess = { "Trimmed clip (${it.trimStartMs}–${it.trimEndMs}ms)." },
                onFailure = { it.message }
            )
        }
    }

    fun splitPhase17Clip(clipId: String, splitRelativeMs: Long) {
        viewModelScope.launch {
            val res = audioTimelineMixEngine.splitTimelineClip(clipId, splitRelativeMs)
            refreshPhase17Workspace(_currentProjectId.value, _phase17Workspace.value.selectedSceneNumber)
            _phase17Feedback.value = res.fold(
                onSuccess = { (a, b) -> "Split clip into '${a.title}' & '${b.title}'." },
                onFailure = { it.message }
            )
        }
    }

    fun movePhase17Clip(clipId: String, newStartOffsetMs: Long) {
        viewModelScope.launch {
            val res = audioTimelineMixEngine.moveTimelineClip(clipId, newStartOffsetMs)
            refreshPhase17Workspace(_currentProjectId.value, _phase17Workspace.value.selectedSceneNumber)
            _phase17Feedback.value = res.fold(
                onSuccess = { "Moved clip to ${it.startOffsetMs}ms." },
                onFailure = { it.message }
            )
        }
    }

    fun deletePhase17Clip(clipId: String) {
        viewModelScope.launch {
            audioTimelineMixEngine.removeTimelineClip(clipId)
            refreshPhase17Workspace(_currentProjectId.value, _phase17Workspace.value.selectedSceneNumber)
            _phase17Feedback.value = "Removed clip from audio timeline (original asset preserved in Library)."
        }
    }

    fun runPhase17SceneAudioDirector(sceneNum: Int, approved: Boolean) {
        viewModelScope.launch {
            _isPhase17Busy.value = true
            val pid = _currentProjectId.value
            val current = _phase17Workspace.value
            val res = audioTimelineMixEngine.runAutomaticSceneAudioDirector(
                projectId = pid,
                sceneNumber = sceneNum,
                userApprovedPlacementAndGeneration = approved,
                language = current.activeLanguage,
                includeNarration = current.includeOptionalNarration
            )
            refreshPhase17Workspace(pid, sceneNum)
            _phase17Feedback.value = res.fold(
                onSuccess = { "Scene #$sceneNum Audio Director: ${it.approvalStatus} (${it.completedStepsCount}/12)" },
                onFailure = { it.message ?: "Scene Audio Director failed." }
            )
            _isPhase17Busy.value = false
        }
    }

    fun renderAndSavePhase17Mix(sceneNum: Int, label: String) {
        viewModelScope.launch {
            _isPhase17Busy.value = true
            val pid = _currentProjectId.value
            val res = audioTimelineMixEngine.renderAndSaveApprovedMixVersion(
                projectId = pid,
                sceneNumber = sceneNum,
                label = label,
                approveMix = true,
                includeLimiter = true
            )
            refreshPhase17Workspace(pid, sceneNum)
            _phase17Feedback.value = res.message
            _isPhase17Busy.value = false
        }
    }

    fun runPhase17QcAudit(sceneNum: Int) {
        viewModelScope.launch {
            _isPhase17Busy.value = true
            val pid = _currentProjectId.value
            val report = audioTimelineMixEngine.runPhase17AudioQualityControl(pid, sceneNum)
            refreshPhase17Workspace(pid, sceneNum)
            _phase17Feedback.value = report.summary
            _isPhase17Busy.value = false
        }
    }

    fun deletePhase17AssetConfirmed(assetId: String) {
        viewModelScope.launch {
            val res = audioTimelineMixEngine.deleteAudioAssetWithConfirmation(assetId, userConfirmedDelete = true)
            refreshPhase17Workspace(_currentProjectId.value, _phase17Workspace.value.selectedSceneNumber)
            _phase17Feedback.value = res.fold(
                onSuccess = { if (it) "Deleted audio asset from Library." else "Asset not found." },
                onFailure = { it.message }
            )
        }
    }

    fun exportPhase17Audio(sceneNum: Int, scope: String, format: String, fileName: String) {
        viewModelScope.launch {
            _isPhase17Busy.value = true
            val pid = _currentProjectId.value
            val rec = audioTimelineMixEngine.exportAudioMaster(
                projectId = pid,
                sceneNumber = if (scope == "SCENE_AUDIO" || scope == "INDIVIDUAL_TRACK") sceneNum else null,
                exportScope = scope,
                requestedFormat = format,
                outputFileName = fileName,
                onProgress = { pct ->
                    _phase17Workspace.value = _phase17Workspace.value.copy(exportProgressPercent = pct)
                }
            )
            refreshPhase17Workspace(pid, sceneNum)
            _phase17Feedback.value = rec.statusDetail
            _isPhase17Busy.value = false
        }
    }

    fun testPhase17AudioProvider(providerId: String) {
        viewModelScope.launch {
            _isPhase17Busy.value = true
            val status = audioTimelineMixEngine.testAudioProviderConnection(providerId)
            refreshPhase17Workspace(_currentProjectId.value, _phase17Workspace.value.selectedSceneNumber)
            _phase17Feedback.value = "${status.displayName}: ${status.connectionStatus} — ${status.lastTestResult}"
            _isPhase17Busy.value = false
        }
    }

    // ─── PHASE 18: SUPREME VFX CONTROL ROOM ACTIONS ──────────────────────────

    fun refreshPhase18Workspace(
        projectId: String = _currentProjectId.value,
        sceneNumber: Int = _phase18Workspace.value.selectedSceneNumber,
        previewTimeMs: Long = _phase18Workspace.value.previewTimeMs
    ) {
        viewModelScope.launch {
            val cur = _phase18Workspace.value
            val snap = vfxRenderManager.loadControlRoomSnapshot(
                projectId = projectId,
                selectedSceneNumber = sceneNumber,
                activeSection = cur.activeSection,
                effectCategory = cur.selectedEffectCategory,
                libraryFilter = cur.libraryFilterCategory,
                searchQuery = cur.librarySearchQuery,
                paidApproved = cur.paidGenerationApproved,
                previewTimeMs = previewTimeMs
            )
            _phase18Workspace.value = snap
        }
    }

    fun selectPhase18Scene(sceneNum: Int) {
        refreshPhase18Workspace(_currentProjectId.value, sceneNum)
    }

    fun setPhase18PaidConsent(approved: Boolean) {
        _phase18Workspace.value = _phase18Workspace.value.copy(paidGenerationApproved = approved)
    }

    fun setPhase18Section(section: VfxWorkspaceSection) {
        _phase18Workspace.value = _phase18Workspace.value.copy(activeSection = section)
    }

    fun setPhase18EffectCategory(cat: VfxEffectCategory) {
        _phase18Workspace.value = _phase18Workspace.value.copy(selectedEffectCategory = cat)
    }

    fun setPhase18LibraryFilter(cat: VfxLibraryCategory) {
        _phase18Workspace.value = _phase18Workspace.value.copy(libraryFilterCategory = cat)
    }

    fun setPhase18LibrarySearch(query: String) {
        _phase18Workspace.value = _phase18Workspace.value.copy(librarySearchQuery = query)
    }

    fun clearPhase18Feedback() {
        _phase18Feedback.value = null
    }

    fun generatePhase18SpecialEffect(sceneNum: Int, preset: VfxEffectPreset) {
        viewModelScope.launch {
            _isPhase18Busy.value = true
            val pid = _currentProjectId.value
            val res = vfxDirectorEngine.generateSpecialEffectAsset(pid, sceneNum, preset, addToTimelineAndCompositor = true)
            refreshPhase18Workspace(pid, sceneNum)
            _phase18Feedback.value = res.fold(
                onSuccess = { "Applied ${it.title} to Scene #$sceneNum Timeline & Compositor." },
                onFailure = { it.message ?: "Failed to generate VFX preset." }
            )
            _isPhase18Busy.value = false
        }
    }

    fun createPhase18CgiAsset(
        sceneNum: Int,
        assetType: CgiAssetType,
        title: String,
        lightingRig: String,
        format: String
    ) {
        viewModelScope.launch {
            _isPhase18Busy.value = true
            val pid = _currentProjectId.value
            val res = vfxDirectorEngine.createCgi3dAsset(
                projectId = pid,
                sceneNumber = sceneNum,
                assetType = assetType,
                title = title,
                description = "CGI asset created in Control Room",
                lightingRigNote = lightingRig,
                colorPaletteHex = "#00E5FF,#FFD700",
                requestedExternalFormat = format
            )
            refreshPhase18Workspace(pid, sceneNum)
            _phase18Feedback.value = res.fold(
                onSuccess = { "${it.title}: ${it.pipelineSupportStatus} (${it.supportedImportFormat})" },
                onFailure = { it.message ?: "Failed to create CGI asset." }
            )
            _isPhase18Busy.value = false
        }
    }

    fun importPhase18CustomAsset(sceneNum: Int, uri: android.net.Uri) {
        viewModelScope.launch {
            _isPhase18Busy.value = true
            val pid = _currentProjectId.value
            val res = vfxDirectorEngine.importCustomUserVfxAsset(pid, sceneNum, uri)
            refreshPhase18Workspace(pid, sceneNum)
            _phase18Feedback.value = res.fold(
                onSuccess = { "Imported custom VFX overlay: ${it.title}" },
                onFailure = { it.message ?: "Custom media import failed." }
            )
            _isPhase18Busy.value = false
        }
    }

    fun togglePhase18AssetFavorite(assetId: String) {
        viewModelScope.launch {
            vfxDirectorEngine.toggleAssetFavorite(assetId)
            refreshPhase18Workspace(_currentProjectId.value, _phase18Workspace.value.selectedSceneNumber)
        }
    }

    fun reusePhase18LibraryAsset(sceneNum: Int, asset: VfxAssetEntity) {
        viewModelScope.launch {
            vfxDirectorEngine.addTimelineItemFromAsset(_currentProjectId.value, sceneNum, asset)
            vfxDirectorEngine.ensureCompositeLayerForVfxAsset(_currentProjectId.value, sceneNum, asset, "ADD_SCREEN")
            refreshPhase18Workspace(_currentProjectId.value, sceneNum)
            _phase18Feedback.value = "Added '${asset.title}' to Scene #$sceneNum Timeline & Compositor."
        }
    }

    fun addPhase18CompositeLayer(sceneNum: Int, role: String, chromaKey: Boolean) {
        viewModelScope.launch {
            vfxRenderManager.addCompositingLayer(
                projectId = _currentProjectId.value,
                sceneNumber = sceneNum,
                layerName = if (chromaKey) "Chroma Foreground Cutout" else "$role Pass",
                layerRole = role,
                chromaKeyEnabled = chromaKey
            )
            refreshPhase18Workspace(_currentProjectId.value, sceneNum)
            _phase18Feedback.value = "Added $role layer to Scene #$sceneNum compositor."
        }
    }

    fun updatePhase18Layer(
        layerId: String,
        opacity: Float? = null,
        scale: Float? = null,
        rotationDeg: Float? = null,
        tempAdjust: Float? = null,
        maskShape: String? = null,
        chromaKeyEnabled: Boolean? = null
    ) {
        viewModelScope.launch {
            val res = vfxRenderManager.updateCompositingLayer(
                layerId = layerId,
                opacity = opacity,
                scale = scale,
                rotationDeg = rotationDeg,
                tempAdjust = tempAdjust,
                maskShape = maskShape,
                chromaKeyEnabled = chromaKeyEnabled
            )
            refreshPhase18Workspace(_currentProjectId.value, _phase18Workspace.value.selectedSceneNumber)
            _phase18Feedback.value = res.fold(
                onSuccess = { "Updated compositing layer '${it.layerName}'." },
                onFailure = { it.message }
            )
        }
    }

    fun movePhase18LayerZ(layerId: String, delta: Int) {
        viewModelScope.launch {
            vfxRenderManager.swapLayerZOrder(layerId, delta)
            refreshPhase18Workspace(_currentProjectId.value, _phase18Workspace.value.selectedSceneNumber)
        }
    }

    fun refreshPhase18CompositePreview(sceneNum: Int, timeMs: Long) {
        viewModelScope.launch {
            _isPhase18Busy.value = true
            refreshPhase18Workspace(_currentProjectId.value, sceneNum, timeMs)
            _isPhase18Busy.value = false
        }
    }

    fun updatePhase18TimelineKeyframes(
        itemId: String,
        startMs: Long,
        durationMs: Long,
        keyframe: VfxTimelineKeyframe
    ) {
        viewModelScope.launch {
            val res = vfxDirectorEngine.updateTimelineItemTimingAndKeyframes(itemId, startMs, durationMs, keyframe)
            refreshPhase18Workspace(_currentProjectId.value, _phase18Workspace.value.selectedSceneNumber)
            _phase18Feedback.value = res.fold(
                onSuccess = { "Saved keyframes v${it.versionNumber} for ${it.effectTitle}." },
                onFailure = { it.message }
            )
        }
    }

    fun duplicatePhase18TimelineItem(itemId: String) {
        viewModelScope.launch {
            val res = vfxDirectorEngine.duplicateTimelineItem(itemId)
            refreshPhase18Workspace(_currentProjectId.value, _phase18Workspace.value.selectedSceneNumber)
            _phase18Feedback.value = res.fold(
                onSuccess = { "Duplicated timeline effect '${it.effectTitle}'." },
                onFailure = { it.message }
            )
        }
    }

    fun replacePhase18TimelineItem(itemId: String, newPreset: VfxEffectPreset) {
        viewModelScope.launch {
            val res = vfxDirectorEngine.replaceTimelineItemEffect(itemId, newPreset)
            refreshPhase18Workspace(_currentProjectId.value, _phase18Workspace.value.selectedSceneNumber)
            _phase18Feedback.value = res.fold(
                onSuccess = { "Replaced timeline effect with ${newPreset.title}." },
                onFailure = { it.message }
            )
        }
    }

    fun undoPhase18Timeline(sceneNum: Int) {
        viewModelScope.launch {
            val res = vfxDirectorEngine.undoTimelineLastAction(_currentProjectId.value, sceneNum)
            refreshPhase18Workspace(_currentProjectId.value, sceneNum)
            _phase18Feedback.value = res.fold(onSuccess = { it }, onFailure = { it.message })
        }
    }

    fun redoPhase18Timeline(sceneNum: Int) {
        viewModelScope.launch {
            val res = vfxDirectorEngine.redoTimelineAction(_currentProjectId.value, sceneNum)
            refreshPhase18Workspace(_currentProjectId.value, sceneNum)
            _phase18Feedback.value = res.fold(onSuccess = { it }, onFailure = { it.message })
        }
    }

    fun analyzePhase18SceneVfx(sceneNum: Int) {
        viewModelScope.launch {
            _isPhase18Busy.value = true
            val pid = _currentProjectId.value
            val recs = vfxDirectorEngine.generateSceneAwareVfxRecommendations(pid, sceneNum)
            refreshPhase18Workspace(pid, sceneNum)
            _phase18Feedback.value = "AI VFX Director generated ${recs.size} recommendations for Scene #$sceneNum."
            _isPhase18Busy.value = false
        }
    }

    fun respondPhase18Recommendation(recId: String, decision: String, notes: String = "") {
        viewModelScope.launch {
            _isPhase18Busy.value = true
            val pid = _currentProjectId.value
            val sceneNum = _phase18Workspace.value.selectedSceneNumber
            val res = vfxDirectorEngine.respondToRecommendation(recId, decision, notes)
            refreshPhase18Workspace(pid, sceneNum)
            _phase18Feedback.value = res.fold(
                onSuccess = { "${it.recommendedEffectName}: ${it.status}" },
                onFailure = { it.message }
            )
            _isPhase18Busy.value = false
        }
    }

    fun enqueuePhase18RenderJob(sceneNum: Int, providerId: String, cap: VfxRenderFormatCapability) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            if (providerId != "local-android-compositor" && !_phase18Workspace.value.paidGenerationApproved) {
                _phase18Feedback.value = "Cloud render requires toggling 'Approve Paid Cloud' and configuring HTTPS backend."
            }
            vfxRenderManager.enqueueAndExecuteRenderJob(
                projectId = pid,
                sceneNumber = sceneNum,
                jobTitle = "Scene #$sceneNum VFX (${cap.resolution} ${cap.format})",
                providerId = providerId,
                capability = cap,
                scope = viewModelScope,
                onFinished = { done ->
                    refreshPhase18Workspace(pid, sceneNum)
                    _phase18Feedback.value = if (done.status == "COMPLETED") {
                        "Render complete: ${done.outputFilePath.substringAfterLast('/')}"
                    } else {
                        "${done.status}: ${done.errorMessage}"
                    }
                }
            )
            refreshPhase18Workspace(pid, sceneNum)
        }
    }

    fun cancelPhase18RenderJob(jobId: String) {
        viewModelScope.launch {
            vfxRenderManager.cancelRenderJob(jobId)
            refreshPhase18Workspace(_currentProjectId.value, _phase18Workspace.value.selectedSceneNumber)
            _phase18Feedback.value = "Cancelled render job $jobId."
        }
    }

    fun retryPhase18RenderJob(jobId: String, fallbackToLocalPng: Boolean) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val sceneNum = _phase18Workspace.value.selectedSceneNumber
            vfxRenderManager.retryRenderJob(
                jobId = jobId,
                scope = viewModelScope,
                switchToLocalPngFallback = fallbackToLocalPng,
                onFinished = {
                    refreshPhase18Workspace(pid, sceneNum)
                }
            )
            refreshPhase18Workspace(pid, sceneNum)
        }
    }

    fun testPhase18Provider(providerId: String) {
        viewModelScope.launch {
            _isPhase18Busy.value = true
            val st = vfxRenderManager.testVfxProviderConnection(providerId)
            refreshPhase18Workspace(_currentProjectId.value, _phase18Workspace.value.selectedSceneNumber)
            _phase18Feedback.value = "${st.displayName}: ${st.status} — ${st.lastTestResult}"
            _isPhase18Busy.value = false
        }
    }

    fun runPhase18QcAudit(sceneNum: Int) {
        viewModelScope.launch {
            _isPhase18Busy.value = true
            val pid = _currentProjectId.value
            val qc = vfxRenderManager.runQualityControlAudit(pid, sceneNum)
            refreshPhase18Workspace(pid, sceneNum)
            _phase18Feedback.value = qc.summary
            _isPhase18Busy.value = false
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // PHASE 19: SUPREME AUTOMATIC FILM EDITOR & POST-PRODUCTION STUDIO
    // ═══════════════════════════════════════════════════════════════════════════

    fun refreshPhase19Workspace(projectId: String = _currentProjectId.value) {
        viewModelScope.launch {
            val pid = projectId.ifBlank { "proj-mayaavi-01" }
            val clips = appDatabase.editorTimelineDao().getClipsForProject(pid)
            val metaList = appDatabase.phase19ClipMetadataDao().getForProject(pid)
            val organized = phase19TimelineEngine.organizeProjectAssets(pid)
            val versions = appDatabase.filmEditVersionDao().getVersionsDirect(pid)
            val grade = appDatabase.editColorGradeDao().getForScene(pid, 0)
                ?: Phase19ColorPreset.HOLLYWOOD_ACTION.toEntity(pid, 0)
            val cues = appDatabase.subtitleCueDao().getForProject(pid)
            val suggestions = appDatabase.directorEditSuggestionDao().getForProject(pid)
            val continuityEntity = appDatabase.storyContinuityReportDao().getLatestForProject(pid)
            val parsedChecks = continuityEntity?.checksJson?.let { raw ->
                runCatching {
                    val arr = org.json.JSONArray(raw)
                    (0 until arr.length()).map { idx ->
                        val o = arr.getJSONObject(idx)
                        ContinuityAuditCheck(
                            checkNumber = o.optInt("checkNumber", idx + 1),
                            dimension = o.optString("dimension", "Check"),
                            status = o.optString("status", "PASS"),
                            detail = o.optString("detail", "")
                        )
                    }
                }.getOrDefault(emptyList())
            } ?: emptyList()
            val parsedFixes = continuityEntity?.suggestedFixesJson?.let { raw ->
                runCatching {
                    val arr = org.json.JSONArray(raw)
                    (0 until arr.length()).map { idx ->
                        val o = arr.getJSONObject(idx)
                        ContinuitySuggestedFix(
                            fixId = o.optString("fixId"),
                            dimension = o.optString("dimension"),
                            title = o.optString("title"),
                            description = o.optString("description"),
                            actionCode = o.optString("actionCode"),
                            targetSceneNumber = o.optInt("targetSceneNumber", 1)
                        )
                    }
                }.getOrDefault(emptyList())
            } ?: emptyList()
            val audioSync = phase19TimelineEngine.inspectAndSynchronizeAudio(pid, mixMasterWav = false, duckMusicUnderDialogue = false)
            val assemblyJob = appDatabase.oneClickAssemblyJobDao().getLatestForProject(pid)
            val steps = assemblyJob?.let { phase19RenderManager.decodeStepsJson(it.stepsStatusJson) }
                ?: defaultSixteenAssemblySteps()
            val renders = appDatabase.masterRenderJobDao().getForProject(pid)
            val caps = phase19RenderManager.inspectRenderCapabilities(pid)
            val alerts = phase19RenderManager.diagnoseRecoveryAlerts(pid)
            val totalDur = clips.maxOfOrNull { it.startOffsetMs + it.durationMs } ?: 0L
            val hasLocked = metaList.any { it.isUserApproved || it.isLocked } || versions.any { it.isApproved || it.isLocked }

            _phase19Workspace.value = PostProductionStudioSnapshot(
                projectId = pid,
                timelineClips = clips,
                clipMetadata = metaList.associateBy { it.clipId },
                organizedAssets = organized,
                editVersions = versions,
                activeColorGrade = grade,
                subtitleCues = cues,
                directorSuggestions = suggestions,
                latestContinuityReport = continuityEntity,
                continuityChecks = parsedChecks,
                continuityFixes = parsedFixes,
                audioSyncReport = audioSync,
                latestAssemblyJob = assemblyJob,
                assemblySteps = steps,
                renderJobs = renders,
                renderCapabilities = caps,
                recoveryAlerts = alerts,
                totalTimelineDurationMs = totalDur,
                hasApprovedLockedEdits = hasLocked
            )
        }
    }

    fun assemblePhase19Timeline() {
        viewModelScope.launch {
            _isPhase19Busy.value = true
            val pid = _currentProjectId.value
            val assembled = phase19TimelineEngine.assembleProjectTimelineFromUpstream(pid, preserveApprovedClips = true)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = "Assembled ${assembled.size} synchronized timeline clips across scenes & audio/VFX tracks."
            _isPhase19Busy.value = false
        }
    }

    fun movePhase19ClipDelta(clipId: String, deltaMs: Long) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val clip = _phase19Workspace.value.timelineClips.find { it.clipId == clipId } ?: return@launch
            val res = phase19TimelineEngine.moveOrTrimClip(
                projectId = pid,
                clipId = clipId,
                newStartOffsetMs = (clip.startOffsetMs + deltaMs).coerceAtLeast(0L),
                newDurationMs = clip.durationMs
            )
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = res.fold(
                onSuccess = { "Moved '${it.title}' to ${it.startOffsetMs}ms." },
                onFailure = { it.message }
            )
        }
    }

    fun trimPhase19Clip(clipId: String, newDurationMs: Long) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val clip = _phase19Workspace.value.timelineClips.find { it.clipId == clipId } ?: return@launch
            val res = phase19TimelineEngine.moveOrTrimClip(
                projectId = pid,
                clipId = clipId,
                newStartOffsetMs = clip.startOffsetMs,
                newDurationMs = newDurationMs
            )
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = res.fold(
                onSuccess = { "Trimmed '${it.title}' to ${it.durationMs}ms." },
                onFailure = { it.message }
            )
        }
    }

    fun splitPhase19Clip(clipId: String, atMs: Long) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = phase19TimelineEngine.splitClipAtTimestamp(pid, clipId, atMs)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = res.fold(
                onSuccess = { (a, b) -> "Split '${a.title}' (${a.durationMs}ms + ${b.durationMs}ms)." },
                onFailure = { it.message }
            )
        }
    }

    fun duplicatePhase19Clip(clipId: String) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = phase19TimelineEngine.duplicateClip(pid, clipId)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = res.fold(
                onSuccess = { "Duplicated '${it.title}'." },
                onFailure = { it.message }
            )
        }
    }

    fun deletePhase19Clip(clipId: String) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            phase19TimelineEngine.deleteClip(pid, clipId)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = "Removed clip from timeline & recorded Undo snapshot."
        }
    }

    fun togglePhase19ClipApproval(clipId: String, approved: Boolean) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            phase19TimelineEngine.toggleClipUserApproval(pid, clipId, approved)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = if (approved) {
                "Clip Approved & Locked: AI Director auto-edits cannot overwrite this edit."
            } else {
                "Clip unlocked for AI Director assistance."
            }
        }
    }

    fun setPhase19ClipTransition(clipId: String, transition: Phase19Transition, durationMs: Long = transition.defaultDurationMs) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            phase19TimelineEngine.setClipTransition(pid, clipId, transition, durationMs)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = "Applied ${transition.displayName} (${durationMs}ms)."
        }
    }

    fun movePhase19VideoClipEarlier(clipId: String) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val videoClips = _phase19Workspace.value.timelineClips
                .filter { it.trackType == EditorTrackType.MAIN_VIDEO }
                .sortedBy { it.startOffsetMs }
                .map { it.clipId }
                .toMutableList()
            val idx = videoClips.indexOf(clipId)
            if (idx > 0) {
                val item = videoClips.removeAt(idx)
                videoClips.add(idx - 1, item)
                phase19TimelineEngine.reorderVideoClips(pid, videoClips)
                refreshPhase19Workspace(pid)
                _phase19Feedback.value = "Reordered video scene sequence earlier."
            }
        }
    }

    fun startPhase19OneClickAssembly(
        preset: Phase19ColorPreset,
        language: SubtitleLanguageOption,
        resolution: RenderResolutionSpec,
        fps: Int
    ) {
        viewModelScope.launch {
            _isPhase19Busy.value = true
            val pid = _currentProjectId.value
            val job = phase19RenderManager.startOneClickMovieAssembly(
                projectId = pid,
                colorPreset = preset,
                subtitleLanguage = language,
                targetResolution = resolution,
                targetFps = fps
            )
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = if (job.status == "AWAITING_USER_APPROVAL") {
                "Steps 1–13 Complete. Step 14 requires your Preview Approval before final MP4 render."
            } else {
                job.errorMessage.ifBlank { "1-Click Assembly status: ${job.status}" }
            }
            _isPhase19Busy.value = false
        }
    }

    fun approvePhase19AssemblyAndRender(
        jobId: String,
        resolution: RenderResolutionSpec,
        fps: Int,
        burnSubtitles: Boolean
    ) {
        viewModelScope.launch {
            _isPhase19Busy.value = true
            val pid = _currentProjectId.value
            val done = phase19RenderManager.approveAssemblyAndRenderFinalMovie(
                jobId = jobId,
                requestedResolution = resolution,
                fps = fps,
                burnInSubtitles = burnSubtitles,
                exportSrtSidecar = true
            )
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = if (done.status == "COMPLETED") {
                "Final Master Movie Rendered & Saved: ${done.outputMp4Path}"
            } else {
                "Master Render ${done.status}: ${done.errorMessage}"
            }
            _isPhase19Busy.value = false
        }
    }

    fun generatePhase19DirectorSuggestions() {
        viewModelScope.launch {
            _isPhase19Busy.value = true
            val pid = _currentProjectId.value
            val recs = phase19DirectorEngine.generateDirectorEditRecommendations(pid)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = "AI Director analyzed scenes & prepared ${recs.size} editorial recommendation(s)."
            _isPhase19Busy.value = false
        }
    }

    fun respondPhase19DirectorSuggestion(suggestionId: String, decision: String) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = phase19DirectorEngine.respondToSuggestion(suggestionId, decision)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = res.fold(
                onSuccess = { "AI Suggestion marked ${it.status}." },
                onFailure = { it.message ?: "Preserved user-approved edit." }
            )
        }
    }

    fun runPhase19ContinuityAudit() {
        viewModelScope.launch {
            _isPhase19Busy.value = true
            val pid = _currentProjectId.value
            val (report, _) = phase19DirectorEngine.runFullStoryContinuityAudit(pid)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = report.summary
            _isPhase19Busy.value = false
        }
    }

    fun applyPhase19ContinuityFix(fix: ContinuitySuggestedFix) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = phase19DirectorEngine.applySuggestedContinuityFix(pid, fix)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = res.fold(
                onSuccess = { it },
                onFailure = { it.message }
            )
        }
    }

    fun applyPhase19ColorPreset(preset: Phase19ColorPreset) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val saved = phase19TimelineEngine.applyColorGrade(preset.toEntity(pid, 0))
            movieProductionDataRepository.saveColorGradeData(
                projectId = pid,
                projectTitle = activeProject.value.title,
                activeGrade = saved,
                activePresetName = preset.title,
                activeGenre = preset.name
            )
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = "Applied '${preset.title}' look (${saved.whiteBalanceKelvin}K)."
        }
    }

    fun updatePhase19ColorGrade(grade: EditColorGradeEntity) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val saved = phase19TimelineEngine.applyColorGrade(grade.copy(projectId = pid))
            movieProductionDataRepository.saveColorGradeData(
                projectId = pid,
                projectTitle = activeProject.value.title,
                activeGrade = saved
            )
            refreshPhase19Workspace(pid)
        }
    }

    // --- AI Cinematic Color Grade Engine (Gemini Vision Video Frame Analysis) ---

    sealed interface AiColorGradeUiState {
        data object Idle : AiColorGradeUiState
        data object Analyzing : AiColorGradeUiState
        data class Success(
            val analysis: ColorGradeAnalysisResult,
            val selectedPresetId: String?
        ) : AiColorGradeUiState
        data class Error(val message: String) : AiColorGradeUiState
    }

    private val _aiColorGradeState = MutableStateFlow<AiColorGradeUiState>(AiColorGradeUiState.Idle)
    val aiColorGradeState: StateFlow<AiColorGradeUiState> = _aiColorGradeState.asStateFlow()

    private val _aiColorGradeActiveGrade = MutableStateFlow(
        EditColorGradeEntity(
            gradeId = "grade-preview-s0",
            projectId = _currentProjectId.value,
            sceneNumber = 0,
            presetCode = "NATURAL_PREVIEW",
            exposure = 0.0f,
            contrast = 1.0f,
            highlights = 1.0f,
            shadows = 1.0f,
            saturation = 1.0f,
            temperature = 0.0f,
            tint = 0.0f,
            whiteBalanceKelvin = 6500,
            lutName = "Neutral Monitor"
        )
    )
    val aiColorGradeActiveGrade: StateFlow<EditColorGradeEntity> = _aiColorGradeActiveGrade.asStateFlow()

    private val _aiColorGradeStatusMessage = MutableStateFlow<String?>(null)
    val aiColorGradeStatusMessage: StateFlow<String?> = _aiColorGradeStatusMessage.asStateFlow()

    fun analyzeVideoFrameForColorGrade(
        frameBitmap: android.graphics.Bitmap,
        targetGenres: List<String>,
        sceneIntent: String = ""
    ) {
        viewModelScope.launch {
            _aiColorGradeState.value = AiColorGradeUiState.Analyzing
            _aiColorGradeStatusMessage.value = null
            try {
                val request = ColorGradeAnalysisRequest(
                    frameBitmap = frameBitmap,
                    targetGenres = targetGenres,
                    sceneIntent = sceneIntent
                )
                val result = cinematicColorGradeAnalyzer.analyzeVideoFrame(request)
                result.onSuccess { analysis ->
                    val firstPreset = analysis.presets.firstOrNull()
                    val pid = _currentProjectId.value
                    if (firstPreset != null) {
                        val activeEntity = firstPreset.toEditColorGradeEntity(pid, 0)
                        _aiColorGradeActiveGrade.value = activeEntity
                        movieProductionDataRepository.saveColorGradeData(
                            projectId = pid,
                            projectTitle = activeProject.value.title,
                            activeGrade = activeEntity,
                            activePresetName = firstPreset.presetName,
                            activeGenre = firstPreset.filmGenre,
                            presets = analysis.presets
                        )
                    }
                    _aiColorGradeState.value = AiColorGradeUiState.Success(
                        analysis = analysis,
                        selectedPresetId = firstPreset?.presetId
                    )
                    _aiColorGradeStatusMessage.value =
                        "Gemini Vision analyzed frame & generated ${analysis.presets.size} genre-inspired color presets."
                    saveEngineState(
                        engineNumber = 19,
                        prompt = "AI Color Grade: ${targetGenres.joinToString(", ")}",
                        outputLog = "${analysis.frameSummary}\nGenerated ${analysis.presets.size} presets (${analysis.presets.joinToString { it.presetName }}).",
                        progress = 1.0f,
                        status = "Color Grade Ready"
                    )
                }.onFailure { err ->
                    _aiColorGradeState.value = AiColorGradeUiState.Error(
                        err.localizedMessage ?: "Failed analyzing video frame with Gemini."
                    )
                }
            } catch (e: CancellationException) {
                _aiColorGradeState.value = AiColorGradeUiState.Idle
                throw e
            }
        }
    }

    fun selectSuggestedColorPreset(preset: SuggestedColorGradePreset) {
        val pid = _currentProjectId.value
        _aiColorGradeActiveGrade.value = preset.toEditColorGradeEntity(pid, 0)
        val current = _aiColorGradeState.value
        if (current is AiColorGradeUiState.Success) {
            _aiColorGradeState.value = current.copy(selectedPresetId = preset.presetId)
        }
    }

    fun updateAiColorGradePreview(grade: EditColorGradeEntity) {
        _aiColorGradeActiveGrade.value = grade
    }

    fun applyAiColorGradeToProject(
        grade: EditColorGradeEntity,
        navigateToPostProd: Boolean = false
    ) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val saved = phase19TimelineEngine.applyColorGrade(
                grade.copy(
                    gradeId = "grade-$pid-s0",
                    projectId = pid,
                    sceneNumber = 0,
                    updatedAt = System.currentTimeMillis()
                )
            )
            val currentPresets = (_aiColorGradeState.value as? AiColorGradeUiState.Success)?.analysis?.presets
            val selectedPreset = (_aiColorGradeState.value as? AiColorGradeUiState.Success)?.let { st ->
                st.analysis.presets.firstOrNull { it.presetId == st.selectedPresetId }
            }
            movieProductionDataRepository.saveColorGradeData(
                projectId = pid,
                projectTitle = activeProject.value.title,
                activeGrade = saved,
                activePresetName = selectedPreset?.presetName ?: saved.lutName,
                activeGenre = selectedPreset?.filmGenre ?: saved.presetCode,
                presets = currentPresets
            )
            _aiColorGradeActiveGrade.value = saved
            refreshPhase19Workspace(pid)
            val msg = "Applied '${saved.lutName}' (${saved.whiteBalanceKelvin}K) to project film render pipeline."
            _aiColorGradeStatusMessage.value = msg
            _phase19Feedback.value = msg
            if (navigateToPostProd) {
                navigateTo(AppScreen.POST_PRODUCTION_STUDIO)
            }
        }
    }

    fun clearAiColorGradeFeedback() {
        _aiColorGradeStatusMessage.value = null
        if (_aiColorGradeState.value is AiColorGradeUiState.Error) {
            _aiColorGradeState.value = AiColorGradeUiState.Idle
        }
    }

    fun syncPhase19AudioAndDuck() {
        viewModelScope.launch {
            _isPhase19Busy.value = true
            val pid = _currentProjectId.value
            val report = phase19TimelineEngine.inspectAndSynchronizeAudio(pid, mixMasterWav = true, duckMusicUnderDialogue = true)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = report.summary
            _isPhase19Busy.value = false
        }
    }

    fun generatePhase19Subtitles(
        language: SubtitleLanguageOption,
        position: SubtitlePositionOption,
        fontFamily: String
    ) {
        viewModelScope.launch {
            _isPhase19Busy.value = true
            val pid = _currentProjectId.value
            val cues = phase19TimelineEngine.generateSubtitlesFromDialogue(pid, language, fontFamily, position)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = "Generated ${cues.size} ${language.label} subtitle cues from project dialogue scripts."
            _isPhase19Busy.value = false
        }
    }

    fun exportPhase19Srt() {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val srt = phase19TimelineEngine.exportSubtitlesToSrtFile(pid)
            _phase19LastSrtPath.value = srt.absolutePath
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = "Exported SRT subtitle track: ${srt.name}"
        }
    }

    fun savePhase19Version(type: MovieEditVersionType, label: String) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val ver = phase19TimelineEngine.saveEditVersionSnapshot(pid, type, label, "MANUAL_SNAPSHOT")
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = "Saved v${ver.versionNumber} (${type.displayName}): ${ver.label}"
        }
    }

    fun undoPhase19Edit() {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = phase19TimelineEngine.undoLastEdit(pid)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = res.fold(
                onSuccess = { "Undid back to v${it.versionNumber}: ${it.label}" },
                onFailure = { it.message }
            )
        }
    }

    fun redoPhase19Edit() {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = phase19TimelineEngine.redoLastUndoneEdit(pid)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = res.fold(
                onSuccess = { "Redid to v${it.versionNumber}: ${it.label}" },
                onFailure = { it.message }
            )
        }
    }

    fun restorePhase19Version(versionId: String) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = phase19TimelineEngine.restoreVersionSnapshot(pid, versionId)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = res.fold(
                onSuccess = { "Restored snapshot as v${it.versionNumber}." },
                onFailure = { it.message }
            )
        }
    }

    fun approvePhase19Version(versionId: String) {
        viewModelScope.launch {
            val pid = _currentProjectId.value
            val res = phase19TimelineEngine.approveAndLockVersion(versionId)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = res.fold(
                onSuccess = { "Approved & Locked v${it.versionNumber} (${it.label})." },
                onFailure = { it.message }
            )
        }
    }

    fun executePhase19RecoveryAction(actionCode: String) {
        viewModelScope.launch {
            _isPhase19Busy.value = true
            val pid = _currentProjectId.value
            val msg = phase19RenderManager.executeRecoveryAction(pid, actionCode)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = msg
            _isPhase19Busy.value = false
        }
    }

    fun executePhase19Render(
        resolution: RenderResolutionSpec,
        fps: Int,
        audioQuality: String,
        subtitleLanguage: SubtitleLanguageOption,
        burnSubtitles: Boolean,
        exportSrt: Boolean,
        destinationType: String
    ) {
        viewModelScope.launch {
            _isPhase19Busy.value = true
            val pid = _currentProjectId.value
            val job = phase19RenderManager.enqueueAndExecuteRender(
                projectId = pid,
                requestedResolution = resolution,
                fps = fps,
                audioQuality = audioQuality,
                subtitleLanguage = subtitleLanguage,
                burnInSubtitles = burnSubtitles,
                exportSrtSidecar = exportSrt,
                destinationType = destinationType
            )
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = if (job.status == "COMPLETED") {
                "Verified MP4 exported (${job.actualResolution} @ ${job.fps}fps): ${job.outputFileName}"
            } else {
                "Render ${job.status}: ${job.errorMessage}"
            }
            _isPhase19Busy.value = false
        }
    }

    fun retryPhase19Render(jobId: String, downgrade720p: Boolean) {
        viewModelScope.launch {
            _isPhase19Busy.value = true
            val pid = _currentProjectId.value
            val job = phase19RenderManager.retryRenderJob(jobId, downgradeTo720p = downgrade720p)
            refreshPhase19Workspace(pid)
            _phase19Feedback.value = "Retry (${job.actualResolution}): ${job.status}"
            _isPhase19Busy.value = false
        }
    }

    fun savePhase19ExportToSharedMovies(job: MasterRenderJobEntity) {
        viewModelScope.launch {
            val file = File(job.outputFilePath)
            if (!file.exists()) {
                _phase19Feedback.value = "Cannot copy to Movies: output file missing on disk."
                return@launch
            }
            val uriStr = phase19RenderManager.copyMp4ToSharedMediaStore(file, job.outputFileName, job.movieTitle)
            refreshPhase19Workspace(_currentProjectId.value)
            _phase19Feedback.value = if (uriStr != null) {
                "Saved to Shared Movies Gallery: $uriStr"
            } else {
                "MediaStore write unavailable in current runtime; saved safely in app-private storage."
            }
        }
    }
}



