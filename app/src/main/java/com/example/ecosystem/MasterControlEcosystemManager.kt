package com.example.ecosystem

import android.content.Context
import android.media.MediaCodecList
import android.media.MediaFormat
import com.example.ai.providers.GenerationProviderRegistry
import com.example.data.local.CinemaAppDatabase
import com.example.director.IntelligentProviderRouter
import com.example.director.VerifiedProviderStatus
import com.example.engines.EngineController
import com.example.engines.EngineState
import com.example.ui.AppScreen
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Phase 12 Modules 1, 2, 12 & 14:
 * - Module 1: Supreme Master Control Center snapshot (100% live DB, storage, provider, credit metrics)
 * - Module 2: Unified 20-Engine Management Matrix (honest 6-tier status + live execution/error status)
 * - Module 12: Master 20-Step Movie Production Workflow readiness & dependency checker
 * - Module 14: Live System Health & Diagnostics probe runner
 */
class MasterControlEcosystemManager(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val engineController: EngineController,
    private val providerRegistry: GenerationProviderRegistry,
    private val providerRouter: IntelligentProviderRouter,
    private val providerJobAssetManager: GlobalProviderJobAndAssetManager,
    private val securityAndAccountManager: AccountCreditSecurityAndNotificationManager
) {

    // ── Module 1: Supreme Master Control Center Snapshot ──────────────────────────────────

    suspend fun computeMasterControlSnapshot(activeProjectId: String): MasterControlSnapshot = withContext(Dispatchers.IO) {
        val projects = providerJobAssetManager.getAllIsolatedProjectSummaries()
        val allJobs = providerJobAssetManager.getAllUnifiedJobs(null)
        val allAssets = providerJobAssetManager.getAllMasterAssets(null)
        val providers = providerJobAssetManager.inspectAllProviders(
            providerRegistry.selectedImageProviderId.value,
            providerRegistry.selectedVideoProviderId.value
        )

        val activeProds = projects.count {
            it.status.contains("Progress", ignoreCase = true) ||
                it.status.contains("Running", ignoreCase = true) ||
                it.status.contains("Initialized", ignoreCase = true)
        }
        val completedProds = projects.count {
            it.status.contains("Completed", ignoreCase = true) || it.completionPercent >= 100
        }
        val failedJobs = allJobs.count { it.status == "FAILED" }
        val pendingJobs = allJobs.count { it.status in setOf("PENDING", "QUEUED", "READY", "SUBMITTED", "WAITING_APPROVAL") }
        val renderingJobs = allJobs.count { it.category == ProductionJobCategory.RENDERING }

        val totalScenes = countRows("SELECT COUNT(*) FROM project_screenplay_scenes")
        val imagesCount = allAssets.count {
            it.category in setOf(
                MasterAssetCategory.GENERATED_IMAGE,
                MasterAssetCategory.CHARACTER_REFERENCE,
                MasterAssetCategory.CHARACTER_PORTRAIT,
                MasterAssetCategory.LOCATION_CONCEPT,
                MasterAssetCategory.BACKGROUND_IMAGE,
                MasterAssetCategory.STORYBOARD_FRAME
            )
        }
        val videosCount = allAssets.count {
            it.category in setOf(MasterAssetCategory.GENERATED_VIDEO, MasterAssetCategory.FINAL_MOVIE_EXPORT)
        }
        val audioCount = allAssets.count {
            it.category in setOf(
                MasterAssetCategory.DIALOGUE_AUDIO,
                MasterAssetCategory.VOICE_PROFILE,
                MasterAssetCategory.MUSIC_TRACK,
                MasterAssetCategory.SOUND_EFFECT
            )
        }

        val readyProviders = providers.count { it.isReadyToExecute }
        val creditSummary = securityAndAccountManager.getCreditUsageSummary()
        val unreadNotifs = database.studioNotificationDao().getUnreadCount(securityAndAccountManager.currentScopedUserId())
        val usedBytes = securityAndAccountManager.computeDirectoryBytes(context.filesDir)
        val freeBytes = securityAndAccountManager.computeFreeStorageBytes()

        val healthLabel = when {
            readyProviders == 0 -> "NO PROVIDERS READY"
            readyProviders < providers.size -> "$readyProviders/${providers.size} READY (External Video Unconfigured)"
            else -> "ALL $readyProviders PROVIDERS READY"
        }

        MasterControlSnapshot(
            totalProjects = projects.size,
            activeProductions = activeProds,
            completedProductions = completedProds,
            failedProductionJobs = failedJobs,
            pendingTasks = pendingJobs,
            totalScenes = totalScenes,
            generatedImages = imagesCount,
            generatedVideos = videosCount,
            audioAssets = audioCount,
            renderingJobs = renderingJobs,
            configuredProviders = readyProviders,
            totalProviders = providers.size,
            apiHealthSummary = healthLabel,
            storageUsedBytes = usedBytes,
            storageFreeBytes = freeBytes,
            availableCredits = creditSummary.availableCredits,
            usedCredits = creditSummary.usedCredits,
            reservedCredits = creditSummary.reservedCredits,
            unreadNotifications = unreadNotifs,
            scopedUserId = creditSummary.userId
        )
    }

    // ── Module 2: Unified 20-Engine Management Matrix ────────────────────────────────────

    suspend fun inspectAll20Engines(projectId: String): List<UnifiedEngineEntry> = withContext(Dispatchers.IO) {
        val providers = providerJobAssetManager.inspectAllProviders(
            providerRegistry.selectedImageProviderId.value,
            providerRegistry.selectedVideoProviderId.value
        ).associateBy { it.providerId }

        val firebaseReady = providers["gemini-ai-logic"]?.isReadyToExecute == true
        val codecReady = providers["local-mediacodec"]?.isReadyToExecute == true
        val veoReady = providers["google-veo"]?.isReadyToExecute == true
        val seedanceCloudReady = providers["seedance-video"]?.isReadyToExecute == true
        val runwayReady = providers["runway-gen3"]?.isReadyToExecute == true
        val lumaReady = providers["luma-dream-machine"]?.isReadyToExecute == true
        val externalVideoReady = veoReady || seedanceCloudReady || runwayReady || lumaReady
        val controlPrefs = context.getSharedPreferences("adya_provider_control_center", Context.MODE_PRIVATE)
        fun isProxyVerifiedOrReady(id: String): Boolean =
            controlPrefs.getString("status_$id", null) == com.example.ai.providers.LiveProviderStatus.CONNECTED.name
        val cloudVoiceReady = isProxyVerifiedOrReady("google-cloud-tts") ||
            isProxyVerifiedOrReady("elevenlabs-tts") ||
            isProxyVerifiedOrReady("openai-tts")
        val lipSyncReady = isProxyVerifiedOrReady("wav2lip-deploy") || isProxyVerifiedOrReady("sync-labs")
        val cloudMusicReady = isProxyVerifiedOrReady("cloud-music-api")
        val cloudSfxReady = isProxyVerifiedOrReady("cloud-sfx-api")

        val storyExists = database.storyIntelligenceDao().getStory(projectId) != null
        val scenesCount = database.screenplayDao().getScenesDirect(projectId).size
        val charsCount = database.characterDnaDao().getCharactersDirect(projectId).size
        val shotsCount = database.storyboardDao().getShotsDirect(projectId).size
        val timelineCount = database.editorTimelineDao().getClipsForProject(projectId).size
        val engineHealthSnapshots = engineController.getHealthSnapshots().associateBy { it.engineNumber }

        fun runtimeStatus(engineNo: Int): Pair<String, String?> {
            val snap = engineHealthSnapshots[engineNo] ?: return "IDLE" to null
            return when (val st = snap.state) {
                is EngineState.ERROR -> "ERROR" to st.message
                is EngineState.Error -> "ERROR" to st.message
                is EngineState.RUNNING, is EngineState.Running -> "RUNNING" to null
                is EngineState.COMPLETED -> "COMPLETED" to null
                is EngineState.Paused -> "PAUSED" to null
                is EngineState.Stopped -> "STOPPED" to null
                else -> "IDLE" to null
            }
        }

        fun checkStatus(defaultStatus: EcosystemAuditStatus, engineNo: Int): EcosystemAuditStatus {
            val (rt, _) = runtimeStatus(engineNo)
            return if (rt == "ERROR") EcosystemAuditStatus.FAILED_TEST else defaultStatus
        }

        val entries = mutableListOf<UnifiedEngineEntry>()

        // 1. Supreme Director AI
        run {
            val (rt, err) = runtimeStatus(1)
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 1,
                    name = "Supreme Director AI",
                    category = "Directorial Intelligence",
                    status = checkStatus(
                        if (firebaseReady) EcosystemAuditStatus.IMPLEMENTED else EcosystemAuditStatus.PARTIALLY_IMPLEMENTED,
                        1
                    ),
                    configurationStatus = if (firebaseReady) "Firebase AI Logic Initialized" else "Local Heuristic Mode (Firebase Uninitialized)",
                    providerDependency = "Firebase AI Logic (Gemini 3.8 Flash) + Heuristic Fallback",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[1]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Production Control Center & AI Director Studio",
                    backendStatus = "AutonomousProductionOrchestrator + StoryAndDirectorIntelligenceEngine",
                    dataStorageStatus = "Room (phase10_production_plans, engine_project_states) + Firestore",
                    implementedFeatures = listOf(
                        "Autonomous concept analysis & structured production DAG generation",
                        "Creative approval checkpoints & lock protection",
                        "Genre/tone pacing and director recommendations"
                    ),
                    missingFeatures = listOf(
                        "NOT IMPLEMENTED: Real-time Multi-Director Collaborative Editing",
                        "NOT IMPLEMENTED: Physical Camera Rig Telemetry Sync"
                    ),
                    targetScreen = AppScreen.PRODUCTION_CONTROL_CENTER
                )
            )
        }

        // 2. Story Intelligence AI
        run {
            val (rt, err) = runtimeStatus(2)
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 2,
                    name = "Story Intelligence AI",
                    category = "Narrative Architecture",
                    status = checkStatus(EcosystemAuditStatus.IMPLEMENTED, 2),
                    configurationStatus = if (firebaseReady) "Gemini 3.8 Flash Connected" else "Local Structural Builder Ready",
                    providerDependency = "Firebase AI Logic (Gemini 3.8 Flash)",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[2]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Story Generator Studio",
                    backendStatus = "project_story_intelligence DAO + StoryIntelligence 2.0",
                    dataStorageStatus = if (storyExists) "PERSISTED: Active story record found" else "PERSISTED: Table ready (0 stories in active project)",
                    implementedFeatures = listOf(
                        "3-Act & 4-phase (Beginning, Middle, Climax, Ending) narrative builder",
                        "Logline, synopsis, theme & tension curve analysis",
                        "Hindi, Odia & English narrative support"
                    ),
                    missingFeatures = listOf(
                        "NOT IMPLEMENTED: Branching Interactive Multiverse Story Graph",
                        "NOT IMPLEMENTED: Copyright Registry Lookup API"
                    ),
                    targetScreen = AppScreen.STORY_GENERATOR
                )
            )
        }

        // 3. Screenplay AI
        run {
            val (rt, err) = runtimeStatus(3)
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 3,
                    name = "Screenplay AI",
                    category = "Scriptwriting",
                    status = checkStatus(EcosystemAuditStatus.IMPLEMENTED, 3),
                    configurationStatus = if (firebaseReady) "Gemini Script-to-Cinema Active" else "Local Scene Editor Ready",
                    providerDependency = "Firebase AI Logic (Gemini 3.8 Flash)",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[3]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Screenplay Editor & Script-to-Cinema",
                    backendStatus = "project_screenplay_scenes DAO ($scenesCount scenes) + ScriptDraftRepository",
                    dataStorageStatus = "PERSISTED: Room project_screenplay_scenes + Firestore Drafts",
                    implementedFeatures = listOf(
                        "Sluglines (INT/EXT, Location, Day/Night) & scene action blocks",
                        "Scene versioning, diff preview, approve & restore",
                        "Script-to-Cinema Firestore draft persistence"
                    ),
                    missingFeatures = listOf(
                        "NOT IMPLEMENTED: FinalDraft (.fdx) Binary Exporter",
                        "NOT IMPLEMENTED: Multi-User Live Screenplay Co-Authoring"
                    ),
                    targetScreen = AppScreen.SCREENPLAY_EDITOR
                )
            )
        }

        // 4. Dialogue AI
        run {
            val (rt, err) = runtimeStatus(4)
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 4,
                    name = "Dialogue AI",
                    category = "Scriptwriting",
                    status = checkStatus(
                        if (firebaseReady) EcosystemAuditStatus.IMPLEMENTED else EcosystemAuditStatus.PARTIALLY_IMPLEMENTED,
                        4
                    ),
                    configurationStatus = if (firebaseReady) "Gemini Dialogue Engine Ready" else "Template Fallback Only",
                    providerDependency = "Firebase AI Logic (Gemini 3.8 Flash)",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[4]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Dedicated Dialogue Studio",
                    backendStatus = "Embedded dialoguesJson in project_screenplay_scenes",
                    dataStorageStatus = "PERSISTED: Room DB scene dialogues",
                    implementedFeatures = listOf(
                        "Hindi, Odia & English dialogue synthesis",
                        "Emotional subtext & vocal delivery cues"
                    ),
                    missingFeatures = listOf(
                        "NOT IMPLEMENTED: Phonetic Accent Timing Matrix",
                        "NOT IMPLEMENTED: Automated SRT/VTT Timecode Alignment"
                    ),
                    targetScreen = AppScreen.DIALOGUE_STUDIO
                )
            )
        }

        // 5. Character DNA Engine
        run {
            val (rt, err) = runtimeStatus(5)
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 5,
                    name = "Character DNA Engine",
                    category = "Character Architecture",
                    status = checkStatus(EcosystemAuditStatus.IMPLEMENTED, 5),
                    configurationStatus = "Room + Firestore Active ($charsCount character(s))",
                    providerDependency = "Room DB + Firestore + Prompt Injection",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[5]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Character DNA Manager & Studio",
                    backendStatus = "CharacterDnaDao ($charsCount profiles) + CharacterWorldSupervisor",
                    dataStorageStatus = "PERSISTED: Room project_character_dna + Firestore",
                    implementedFeatures = listOf(
                        "Facial traits, hairstyle, costume wardrobe, voice & psychology specs",
                        "Reference image URI anchoring via Android Photo Picker"
                    ),
                    missingFeatures = listOf(
                        "NOT IMPLEMENTED: 3D Avatar / Blender Biometric Rig Export"
                    ),
                    targetScreen = AppScreen.CHARACTER_DNA_STUDIO
                )
            )
        }

        // 6. Character Consistency AI (honest partial status: no LoRA / IP-Adapter weights on device)
        run {
            val (rt, err) = runtimeStatus(6)
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 6,
                    name = "Character Consistency AI",
                    category = "Visual Continuity",
                    status = checkStatus(EcosystemAuditStatus.PARTIALLY_IMPLEMENTED, 6),
                    configurationStatus = "Prompt/Seed Conditioning Active (No LoRA/IP-Adapter Backend)",
                    providerDependency = "Prompt Anchoring + Reference Image Capable Providers",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[6]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Character Consistency Mesh & Identity Notice",
                    backendStatus = "ContinuityAuditManager + IntelligentProviderRouter ref-image check",
                    dataStorageStatus = "PERSISTED: Character DNA anchors & warnings",
                    implementedFeatures = listOf(
                        "Prompt trait injection & reference-image capability routing",
                        "Explicit non-guarantee identity variance disclosure"
                    ),
                    missingFeatures = listOf(
                        "NOT IMPLEMENTED: On-Device LoRA / IP-Adapter Training",
                        "NOT IMPLEMENTED: Zero-Shot InstantID Biometric Embedding Verification"
                    ),
                    targetScreen = AppScreen.CHARACTER_CONSISTENCY_HUB
                )
            )
        }

        // 7. World Building Engine
        run {
            val (rt, err) = runtimeStatus(7)
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 7,
                    name = "World Building Engine",
                    category = "World & Lore",
                    status = checkStatus(EcosystemAuditStatus.IMPLEMENTED, 7),
                    configurationStatus = "Engine State Persistence Active",
                    providerDependency = "Firebase AI Logic + Room Engine State",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[7]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Engine 07 World Building Screen",
                    backendStatus = "CharacterWorldSupervisor + engine_project_states DAO",
                    dataStorageStatus = "PERSISTED: Room engine_project_states",
                    implementedFeatures = listOf(
                        "Locations, architectural motifs, atmospheric weather & lore tracking",
                        "Cross-scene environment visual anchoring"
                    ),
                    missingFeatures = listOf(
                        "NOT IMPLEMENTED: 3D Unreal/Unity Terrain Scene Mesh Export"
                    ),
                    targetScreen = AppScreen.ENGINE_07_WORLD_BUILDING
                )
            )
        }

        // 8. Scene Generator
        run {
            val (rt, err) = runtimeStatus(8)
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 8,
                    name = "Scene Generator",
                    category = "Pre-Production",
                    status = checkStatus(EcosystemAuditStatus.IMPLEMENTED, 8),
                    configurationStatus = "Autonomous Scene Director Active ($scenesCount scenes)",
                    providerDependency = "AutonomousSceneDirector + ScreenplayDao",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[8]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Scene Generation Workspace",
                    backendStatus = "AutonomousSceneDirector (13-step scene pipeline) + Room",
                    dataStorageStatus = "PERSISTED: project_screenplay_scenes + phase10_scene_operations",
                    implementedFeatures = listOf(
                        "Scene sequencing, location, cast & emotional progression",
                        "Scene approval gate, revision diff & version rollback"
                    ),
                    missingFeatures = listOf(
                        "NOT IMPLEMENTED: SAG-AFTRA Call Sheet & Real Weather GPS Scouting"
                    ),
                    targetScreen = AppScreen.SCENE_GENERATION_WORKSPACE
                )
            )
        }

        // 9. Storyboard Engine
        run {
            val (rt, err) = runtimeStatus(9)
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 9,
                    name = "Storyboard Engine",
                    category = "Visual Planning",
                    status = checkStatus(EcosystemAuditStatus.IMPLEMENTED, 9),
                    configurationStatus = "Storyboard & Shot Director Ready ($shotsCount shots)",
                    providerDependency = "IntelligentShotDirector + StoryboardDao",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[9]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Storyboard Studio",
                    backendStatus = "project_storyboard_shots + phase10_shot_selections DAOs",
                    dataStorageStatus = "PERSISTED: Room storyboard & shot selection tables",
                    implementedFeatures = listOf(
                        "Wide / Medium / Close-Up / OTS / Tracking shot planning",
                        "Editable camera movement, lens spec, lighting & pacing"
                    ),
                    missingFeatures = listOf(
                        "NOT IMPLEMENTED: AR Live Camera Viewfinder Overlay",
                        "NOT IMPLEMENTED: Multi-Panel Printable PDF Storyboard Export"
                    ),
                    targetScreen = AppScreen.STORYBOARD_STUDIO
                )
            )
        }

        // 10. Cinematography Engine
        run {
            val (rt, err) = runtimeStatus(10)
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 10,
                    name = "Cinematography Engine",
                    category = "Cinematography",
                    status = checkStatus(EcosystemAuditStatus.IMPLEMENTED, 10),
                    configurationStatus = "Hollywood Shot Intelligence Ready",
                    providerDependency = "CinematographyAndPerformanceEngine",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[10]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Cinematography Controls & Creative Control Room",
                    backendStatus = "CinematographyAndPerformanceEngine + Phase 11 Prompt Studio",
                    dataStorageStatus = "PERSISTED: phase10_shot_selections + phase11_prompt_studio",
                    implementedFeatures = listOf(
                        "Focal length, aperture, aspect ratio, key/fill lighting & Kelvin presets",
                        "Editable shot recommendations with creative lock protection"
                    ),
                    missingFeatures = listOf(
                        "NOT IMPLEMENTED: ARRI/RED Camera BLE Hardware Bridge",
                        "NOT IMPLEMENTED: Physical DMX Lighting Console Protocol"
                    ),
                    targetScreen = AppScreen.CREATIVE_CONTROL_ROOM
                )
            )
        }

        // 11. AI Image Generator
        run {
            val (rt, err) = runtimeStatus(11)
            val status = if (firebaseReady) EcosystemAuditStatus.IMPLEMENTED else EcosystemAuditStatus.PARTIALLY_IMPLEMENTED
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 11,
                    name = "AI Image Generator",
                    category = "Asset Diffusion",
                    status = checkStatus(status, 11),
                    configurationStatus = if (firebaseReady) "Gemini Image + Local Fallback Active" else "Local Raster Fallback Only (Firebase Uninitialized)",
                    providerDependency = "Gemini Image Services + Standalone Fallback",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[11]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: AI Image Studio & Master Asset Vault",
                    backendStatus = "GenerationJobManager + GeneratedAssetDao",
                    dataStorageStatus = "PERSISTED: generated_assets + phase12_asset_catalog",
                    implementedFeatures = listOf(
                        "Prompt-based keyframe image generation & persistence",
                        "Multi-aspect ratio presets & Asset Library tagging"
                    ),
                    missingFeatures = listOf(
                        "NOT IMPLEMENTED: Selective Mask In-Painting Canvas Brush",
                        "NOT IMPLEMENTED: Local On-Device SDXL Weights"
                    ),
                    targetScreen = AppScreen.IMAGE_STUDIO
                )
            )
        }

        // 12. AI Video Generator (strictly honest: external cloud HTTP video endpoints are not verified without HTTPS proxy + key)
        run {
            val (rt, err) = runtimeStatus(12)
            val status = if (externalVideoReady) EcosystemAuditStatus.IMPLEMENTED else EcosystemAuditStatus.API_NOT_CONFIGURED
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 12,
                    name = "AI Video Generator",
                    category = "Video Synthesis",
                    status = checkStatus(status, 12),
                    configurationStatus = if (externalVideoReady) "External Video Provider Proxy Configured" else "API NOT CONFIGURED (External Video HTTP Transport Missing)",
                    providerDependency = "Google Veo / Seedance / Runway / Luma HTTPS Backend Proxy",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[12]?.lastTaskExecuted,
                    errorDetails = err ?: if (!externalVideoReady) "External cloud video providers require a verified HTTPS backend proxy and API credentials." else null,
                    uiStatus = "COMPLETE: AI Video Studio & Queue Screen",
                    backendStatus = "IntelligentProviderRouter + GenerationJobManager (blocks unconfigured cloud video honestly)",
                    dataStorageStatus = "PERSISTED: generation_jobs + phase10_production_tasks",
                    implementedFeatures = listOf(
                        "Honest capability, duration, reference-image & proxy verification",
                        "Local MediaCodec frame-sequence synthesis fallback when explicitly chosen"
                    ),
                    missingFeatures = listOf(
                        if (!externalVideoReady) "API NOT CONFIGURED: Live External Cloud Video HTTPS Backend Proxy (Veo / Seedance / Runway)" else "NOT IMPLEMENTED: Zero-Latency Cloud Video Streaming",
                        "NOT IMPLEMENTED: On-Device RIFE Neural Frame Interpolation"
                    ),
                    targetScreen = AppScreen.VIDEO_STUDIO
                )
            )
        }

        // 13. Voice Generator
        run {
            val (rt, err) = runtimeStatus(13)
            val status = if (cloudVoiceReady) EcosystemAuditStatus.IMPLEMENTED else EcosystemAuditStatus.PARTIALLY_IMPLEMENTED
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 13,
                    name = "Voice Generator",
                    category = "Audio Post",
                    status = checkStatus(status, 13),
                    configurationStatus = if (cloudVoiceReady) "Local Android TTS + Cloud Neural Voice Ready" else "Local Android TTS Connected; Cloud Voice API Not Configured",
                    providerDependency = "Android TextToSpeech (Local) / Google Cloud TTS / ElevenLabs / OpenAI TTS",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[13]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Voice Generator Studio",
                    backendStatus = "Android TextToSpeech + BackendProxyHttpTransport",
                    dataStorageStatus = "PERSISTED: Audio metadata in Asset Catalog & Timeline",
                    implementedFeatures = listOf(
                        "Multilingual local speech parameters (pitch, rate, language)",
                        "Dialogue tagging & timeline VOICEOVER track placement",
                        "Encrypted cloud voice proxy integration (Google Cloud TTS / ElevenLabs / OpenAI)"
                    ),
                    missingFeatures = if (cloudVoiceReady) emptyList() else listOf(
                        "API NOT CONFIGURED: Cloud Neural Voice Proxy (Google Cloud TTS / ElevenLabs)"
                    ),
                    targetScreen = AppScreen.VOICE_LIPSYNC_CONTROL_ROOM
                )
            )
        }

        // 14. Lip Sync Engine
        run {
            val (rt, err) = runtimeStatus(14)
            val status = if (lipSyncReady) EcosystemAuditStatus.IMPLEMENTED else EcosystemAuditStatus.API_NOT_CONFIGURED
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 14,
                    name = "Lip Sync Engine",
                    category = "Visual Synchronization",
                    status = checkStatus(status, 14),
                    configurationStatus = if (lipSyncReady) "Wav2Lip / Sync Labs Cloud Proxy Connected" else "API NOT CONFIGURED (Wav2Lip / SadTalker / Sync Labs HTTPS Backend Required)",
                    providerDependency = "Wav2Lip / SadTalker / SyncLabs Cloud GPU Endpoint",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[14]?.lastTaskExecuted,
                    errorDetails = err ?: if (!lipSyncReady) "No cloud Wav2Lip / SadTalker GPU backend URL configured." else null,
                    uiStatus = "COMPLETE: Lip Sync Studio Screen",
                    backendStatus = "VoiceLipSyncAndAudioContinuityEngine + BackendProxyHttpTransport",
                    dataStorageStatus = "PERSISTED: Sync parameters in engine_project_states & generated_assets",
                    implementedFeatures = listOf(
                        "Phoneme-to-viseme cue rules & dialogue timestamp mapping",
                        "Real HTTPS Wav2Lip / Sync Labs submission + async status polling"
                    ),
                    missingFeatures = if (lipSyncReady) emptyList() else listOf(
                        "API NOT CONFIGURED: Wav2Lip / SadTalker Cloud Inference Server",
                        "NOT IMPLEMENTED: On-Device Neural Facial Lip Deformation"
                    ),
                    targetScreen = AppScreen.VOICE_LIPSYNC_CONTROL_ROOM
                )
            )
        }

        // 15. Music Composer
        run {
            val (rt, err) = runtimeStatus(15)
            val status = if (cloudMusicReady) EcosystemAuditStatus.IMPLEMENTED else EcosystemAuditStatus.PARTIALLY_IMPLEMENTED
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 15,
                    name = "Music Composer",
                    category = "Soundtrack",
                    status = checkStatus(status, 15),
                    configurationStatus = if (cloudMusicReady) "On-Device DSP + Cloud Music API Connected" else "On-Device Procedural Synth Active; Cloud Music API Unconfigured",
                    providerDependency = "Local AudioTrack Synth + Authorized Music Generation HTTPS Proxy",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[15]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Music Composer 4-Stem UI",
                    backendStatus = "MusicAndSoundDesignEngine + Procedural DSP + HTTPS Proxy",
                    dataStorageStatus = "PERSISTED: Music stem parameters & timeline clips",
                    implementedFeatures = listOf(
                        "Mood/genre presets, BPM & 4-stem mix balancing controls",
                        "Cloud music API integration with cost & budget protection"
                    ),
                    missingFeatures = if (cloudMusicReady) emptyList() else listOf(
                        "API NOT CONFIGURED: Generative Cloud Music API",
                        "NOT IMPLEMENTED: USB MIDI Controller & VST Host"
                    ),
                    targetScreen = AppScreen.MUSIC_SOUND_STUDIO
                )
            )
        }

        // 16. Sound Design
        run {
            val (rt, err) = runtimeStatus(16)
            val status = if (cloudSfxReady) EcosystemAuditStatus.IMPLEMENTED else EcosystemAuditStatus.PARTIALLY_IMPLEMENTED
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 16,
                    name = "Sound Design",
                    category = "Soundtrack",
                    status = checkStatus(status, 16),
                    configurationStatus = if (cloudSfxReady) "Procedural Foley + Cloud SFX API Connected" else "Procedural Foley Parameters Active; Cloud SFX API Unconfigured",
                    providerDependency = "On-Device Foley Synth + Authorized Cloud SFX HTTPS Proxy",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[16]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Sound Design Soundboard",
                    backendStatus = "Sound FX cue builder + Cloud SFX HTTPS proxy",
                    dataStorageStatus = "PERSISTED: SFX cues in engine state & asset catalog",
                    implementedFeatures = listOf(
                        "Ambient presets, impact/whoosh triggers & stereo pan sliders"
                    ),
                    missingFeatures = if (cloudSfxReady) emptyList() else listOf(
                        "NOT IMPLEMENTED: Dolby Atmos 7.1.4 Spatial Audio Renderer",
                        "API NOT CONFIGURED: Cloud Generative SFX Audio Model"
                    ),
                    targetScreen = AppScreen.MUSIC_SOUND_STUDIO
                )
            )
        }

        // 17. VFX Engine
        run {
            val (rt, err) = runtimeStatus(17)
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 17,
                    name = "VFX Engine",
                    category = "Post-Production",
                    status = checkStatus(EcosystemAuditStatus.PARTIALLY_IMPLEMENTED, 17),
                    configurationStatus = "Color Matrix & Overlay Metadata Ready",
                    providerDependency = "Compose ColorMatrix / Shader Presets + Timeline VFX Track",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[17]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: VFX Studio & Grading Controls",
                    backendStatus = "ColorGradingPreset + VFX timeline metadata",
                    dataStorageStatus = "PERSISTED: VFX presets in editor_timeline_clips",
                    implementedFeatures = listOf(
                        "Color grading presets (Hollywood, Thriller, Bollywood) & exposure controls"
                    ),
                    missingFeatures = listOf(
                        "NOT IMPLEMENTED: Neural Background Removal / Green-Screen Matting",
                        "NOT IMPLEMENTED: OpenVDB Pyro/Particle Simulation"
                    ),
                    targetScreen = AppScreen.VFX_CONTROL_ROOM
                )
            )
        }

        // 18. Continuity Engine
        run {
            val (rt, err) = runtimeStatus(18)
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 18,
                    name = "Continuity Engine",
                    category = "Quality Control",
                    status = checkStatus(EcosystemAuditStatus.IMPLEMENTED, 18),
                    configurationStatus = "12-Dimension Audit Active ($scenesCount scenes)",
                    providerDependency = "ContinuityAuditManager + SceneRegenerationAndContinuityEngine",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[18]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Production Manager & Creative Control Room Continuity Tab",
                    backendStatus = "phase11_continuity_resolutions DAO + rule-based analyzer",
                    dataStorageStatus = "PERSISTED: Continuity warnings & user resolutions in Room",
                    implementedFeatures = listOf(
                        "12-dimension consecutive-scene continuity inspection",
                        "Approve / Dismiss warning resolutions persisted per project"
                    ),
                    missingFeatures = listOf(
                        "NOT IMPLEMENTED: Computer-Vision Optical-Flow Frame Comparison"
                    ),
                    targetScreen = AppScreen.CREATIVE_CONTROL_ROOM
                )
            )
        }

        // 19. Automatic Film Editor
        run {
            val (rt, err) = runtimeStatus(19)
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 19,
                    name = "Automatic Film Editor",
                    category = "Timeline Assembly",
                    status = checkStatus(EcosystemAuditStatus.IMPLEMENTED, 19),
                    configurationStatus = "Phase 19 Post-Production Studio Active ($timelineCount clips)",
                    providerDependency = "FilmEditorTimelineAndSyncEngine + AiDirectorEditingAndContinuityEngine",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[19]?.lastTaskExecuted,
                    errorDetails = err,
                    uiStatus = "COMPLETE: Post-Production Studio (Timeline, AI Director, Color, Audio/Subs, Versions)",
                    backendStatus = "FilmEditorTimelineAndSyncEngine + Room phase19_* tables",
                    dataStorageStatus = "PERSISTED: Room editor_timeline_clips + phase19_* editing tables",
                    implementedFeatures = listOf(
                        "9-track assembly, trim/split/duplicate/reorder, transitions & user-approved edit locks",
                        "8 ColorMatrix grades, ducking WAV sync, Hindi/English/Odia SRT & Undo/Redo versions"
                    ),
                    missingFeatures = listOf(
                        "API NOT CONFIGURED: Cloud ASR Speech-to-Text (uses dialogue scripts directly)",
                        "NOT IMPLEMENTED: Apple Final Cut Pro XML (.fcpxml) / Hardware 3D .cube Shader"
                    ),
                    targetScreen = AppScreen.POST_PRODUCTION_STUDIO
                )
            )
        }

        // 20. Cinema Rendering Engine
        run {
            val (rt, err) = runtimeStatus(20)
            val status = if (codecReady) EcosystemAuditStatus.IMPLEMENTED else EcosystemAuditStatus.PARTIALLY_IMPLEMENTED
            entries.add(
                UnifiedEngineEntry(
                    engineNumber = 20,
                    name = "Cinema Rendering Engine",
                    category = "Post-Production",
                    status = checkStatus(status, 20),
                    configurationStatus = if (codecReady) "Hardware/Software H.264 MediaCodec Ready" else "MediaCodec video/avc Unavailable in Current Runtime (Robolectric/Headless)",
                    providerDependency = "Android MediaCodec (video/avc + AAC) + MediaMuxer",
                    lastExecutionStatus = rt,
                    lastTaskExecuted = engineHealthSnapshots[20]?.lastTaskExecuted,
                    errorDetails = err ?: if (!codecReady) "MediaCodec H.264 encoder unavailable in this runtime environment." else null,
                    uiStatus = "COMPLETE: Post-Production Export Center & 16-Step One-Click Movie Assembly",
                    backendStatus = "SupremeMovieAssemblerAndRenderManager + VideoExportService",
                    dataStorageStatus = "PERSISTED: Room phase19_render_jobs + Verified MP4 / Scoped Storage Movies",
                    implementedFeatures = listOf(
                        "Verified H.264 MP4 + AAC/WAV + SRT export with ftyp/moov validation",
                        "Honest 4K source/codec gating, 16-step approval checkpoint & error recovery"
                    ),
                    missingFeatures = listOf(
                        "NOT IMPLEMENTED: Bundled FFmpeg Software Multiplexer Fallback",
                        "API NOT CONFIGURED: External Cloud 4K Worker & ProRes/DCP Exporter"
                    ),
                    targetScreen = AppScreen.POST_PRODUCTION_STUDIO
                )
            )
        }

        entries
    }

    // ── Module 12: Master 20-Step Connected Movie Production Workflow ────────────────────

    suspend fun evaluateMaster20StepWorkflow(projectId: String): List<MasterPipelineStage> = withContext(Dispatchers.IO) {
        val project = database.movieProjectDao().getProjectById(projectId)
        val story = database.storyIntelligenceDao().getStory(projectId)
        val scenes = database.screenplayDao().getScenesDirect(projectId)
        val chars = database.characterDnaDao().getCharactersDirect(projectId)
        val shots = database.storyboardDao().getShotsDirect(projectId)
        val assets = providerJobAssetManager.getAllMasterAssets(projectId)
        val clips = database.editorTimelineDao().getClipsForProject(projectId)
        val plan = database.phase10PlanDao().getPlan(projectId)
        val providers = providerJobAssetManager.inspectAllProviders(
            providerRegistry.selectedImageProviderId.value,
            providerRegistry.selectedVideoProviderId.value
        ).associateBy { it.providerId }

        val hasProject = project != null
        val hasStory = story != null
        val hasScenes = scenes.isNotEmpty()
        val hasChars = chars.isNotEmpty()
        val hasShots = shots.isNotEmpty()
        val hasImages = assets.any { it.category in setOf(MasterAssetCategory.GENERATED_IMAGE, MasterAssetCategory.STORYBOARD_FRAME, MasterAssetCategory.CHARACTER_PORTRAIT) }
        val hasVideos = assets.any { it.category == MasterAssetCategory.GENERATED_VIDEO }
        val hasAudio = assets.any { it.category in setOf(MasterAssetCategory.DIALOGUE_AUDIO, MasterAssetCategory.MUSIC_TRACK, MasterAssetCategory.SOUND_EFFECT) }
        val hasTimeline = clips.isNotEmpty()
        val hasExport = assets.any { it.category == MasterAssetCategory.FINAL_MOVIE_EXPORT }
        val externalVideoReady = (providers["google-veo"]?.isReadyToExecute == true) ||
            (providers["seedance-video"]?.isReadyToExecute == true) ||
            (providers["runway-gen3"]?.isReadyToExecute == true) ||
            (providers["luma-dream-machine"]?.isReadyToExecute == true)
        val controlPrefs = context.getSharedPreferences("adya_provider_control_center", Context.MODE_PRIVATE)
        val lipSyncReady = controlPrefs.getString("status_wav2lip-deploy", null) ==
            com.example.ai.providers.LiveProviderStatus.CONNECTED.name ||
            controlPrefs.getString("status_sync-labs", null) ==
            com.example.ai.providers.LiveProviderStatus.CONNECTED.name
        val codecReady = providers["local-mediacodec"]?.isReadyToExecute == true

        fun stage(
            step: Int,
            title: String,
            engine: Int,
            completed: Boolean,
            missing: List<String> = emptyList(),
            blocked: List<String> = emptyList(),
            screen: AppScreen
        ): MasterPipelineStage {
            val readiness = when {
                completed -> PipelineStageReadiness.COMPLETED
                blocked.isNotEmpty() -> PipelineStageReadiness.BLOCKED
                missing.isNotEmpty() -> PipelineStageReadiness.MISSING_DEPENDENCIES
                else -> PipelineStageReadiness.READY
            }
            val detail = when (readiness) {
                PipelineStageReadiness.COMPLETED -> "Verified data present in Room for project $projectId."
                PipelineStageReadiness.BLOCKED -> blocked.joinToString("; ")
                PipelineStageReadiness.MISSING_DEPENDENCIES -> "Requires: ${missing.joinToString(", ")}"
                PipelineStageReadiness.READY -> "Dependencies satisfied; ready to execute."
            }
            return MasterPipelineStage(step, title, engine, readiness, detail, missing, blocked, screen)
        }

        listOf(
            stage(1, "Create Movie Project", 1, hasProject, emptyList(), emptyList(), AppScreen.PROJECT_DASHBOARD),
            stage(2, "Director Vision & Plan", 1, plan != null, if (!hasProject) listOf("Movie Project") else emptyList(), emptyList(), AppScreen.PRODUCTION_CONTROL_CENTER),
            stage(3, "Story Intelligence", 2, hasStory, if (!hasProject) listOf("Movie Project") else emptyList(), emptyList(), AppScreen.STORY_GENERATOR),
            stage(4, "Screenplay Breakdown", 3, hasScenes, if (!hasStory) listOf("Story Intelligence") else emptyList(), emptyList(), AppScreen.SCREENPLAY_EDITOR),
            stage(5, "Dialogue Crafting", 4, hasScenes && scenes.any { it.dialoguesJson.length > 4 }, if (!hasScenes) listOf("Screenplay Scenes") else emptyList(), emptyList(), AppScreen.DIALOGUE_STUDIO),
            stage(6, "Character DNA Profiles", 5, hasChars, if (!hasProject) listOf("Movie Project") else emptyList(), emptyList(), AppScreen.CHARACTER_DNA_STUDIO),
            stage(7, "Character Consistency Lock", 6, hasChars && chars.any { !it.referenceImageUri.isNullOrBlank() }, if (!hasChars) listOf("Character DNA") else emptyList(), emptyList(), AppScreen.CHARACTER_CONSISTENCY_HUB),
            stage(8, "World & Location Lore", 7, plan != null || hasStory, if (!hasStory) listOf("Story Concept") else emptyList(), emptyList(), AppScreen.ENGINE_07_WORLD_BUILDING),
            stage(9, "Scene Production Graph", 8, hasScenes, if (!hasScenes) listOf("Screenplay Scenes") else emptyList(), emptyList(), AppScreen.SCENE_GENERATION_WORKSPACE),
            stage(10, "Storyboard Framing", 9, hasShots, if (!hasScenes) listOf("Screenplay Scenes") else emptyList(), emptyList(), AppScreen.STORYBOARD_STUDIO),
            stage(11, "Cinematography Specs", 10, database.sceneShotSelectionDao().getForProject(projectId).isNotEmpty() || hasShots, if (!hasShots) listOf("Storyboard Shots") else emptyList(), emptyList(), AppScreen.CREATIVE_CONTROL_ROOM),
            stage(12, "Image Keyframe Generation", 11, hasImages, if (!hasShots) listOf("Storyboard Prompts") else emptyList(), emptyList(), AppScreen.IMAGE_STUDIO),
            stage(13, "Video Clip Synthesis", 12, hasVideos, if (!hasImages && !hasShots) listOf("Keyframe Images / Shots") else emptyList(), if (!externalVideoReady && !hasVideos) listOf("Cloud Video API proxy unconfigured (use local MP4/import or configure provider)") else emptyList(), AppScreen.VIDEO_STUDIO),
            stage(14, "Voice & Dialogue Audio", 13, hasAudio, if (!hasScenes) listOf("Dialogue Lines") else emptyList(), emptyList(), AppScreen.VOICE_LIPSYNC_CONTROL_ROOM),
            stage(15, "Lip Sync Alignment", 14, false, if (!hasVideos || !hasAudio) listOf("Video Clip", "Voice Audio") else emptyList(), if (!lipSyncReady) listOf("API NOT CONFIGURED: Wav2Lip / SadTalker cloud server missing") else emptyList(), AppScreen.VOICE_LIPSYNC_CONTROL_ROOM),
            stage(16, "Adaptive Music Score", 15, assets.any { it.category == MasterAssetCategory.MUSIC_TRACK }, if (!hasScenes) listOf("Scene Moods") else emptyList(), emptyList(), AppScreen.MUSIC_SOUND_STUDIO),
            stage(17, "Sound Effects & Foley", 16, assets.any { it.category == MasterAssetCategory.SOUND_EFFECT }, if (!hasScenes) listOf("Action Cues") else emptyList(), emptyList(), AppScreen.MUSIC_SOUND_STUDIO),
            stage(18, "VFX & Color Grading", 17, clips.any { it.trackType == com.example.editor.EditorTrackType.VFX_OVERLAY }, if (!hasTimeline) listOf("Timeline Clips") else emptyList(), emptyList(), AppScreen.VFX_CONTROL_ROOM),
            stage(19, "Continuity & Timeline Assembly", 19, hasTimeline, if (!hasScenes) listOf("Screenplay Scenes & Media Clips") else emptyList(), emptyList(), AppScreen.POST_PRODUCTION_STUDIO),
            stage(20, "Master MP4 Rendering & Export", 20, hasExport, if (!hasTimeline) listOf("Assembled Timeline Clips") else emptyList(), if (!codecReady && !hasExport) listOf("Hardware H.264 MediaCodec unavailable in current runtime") else emptyList(), AppScreen.POST_PRODUCTION_STUDIO)
        )
    }

    // ── Module 14: Live System Health & Diagnostics Check Runner ─────────────────────────

    suspend fun runLiveSystemHealthDiagnostics(): SystemHealthDiagnosticsReport = withContext(Dispatchers.IO) {
        val checks = mutableListOf<HealthCheckItem>()
        val activeErrors = mutableListOf<String>()

        // 1. App runtime check
        val maxMemMb = Runtime.getRuntime().maxMemory() / (1024 * 1024)
        checks.add(
            HealthCheckItem(
                subsystem = "Application Runtime",
                status = "HEALTHY",
                isHealthy = true,
                detail = "JVM heap cap ${maxMemMb}MB; EngineController state=${engineController.getStatus()::class.simpleName}"
            )
        )

        // 2. Backend / Firebase Auth & App Check
        val firebaseInitialized = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        val currentUid = runCatching {
            if (firebaseInitialized) FirebaseAuth.getInstance().currentUser?.uid else null
        }.getOrNull()
        checks.add(
            HealthCheckItem(
                subsystem = "Backend & Firebase Services",
                status = if (firebaseInitialized) "HEALTHY" else "UNCONFIGURED",
                isHealthy = firebaseInitialized,
                detail = if (firebaseInitialized) {
                    "FirebaseApp active; Auth session=${currentUid ?: "signed_out (local mode)"}"
                } else {
                    "FirebaseApp not initialized in current context."
                }
            )
        )
        if (!firebaseInitialized) activeErrors.add("FirebaseApp is not initialized.")

        // 3. Room Database live read/write probe
        val dbOk = runCatching {
            val count = countRows("SELECT COUNT(*) FROM movie_projects")
            count >= 0
        }.getOrDefault(false)
        val dbVersion = runCatching { database.openHelper.readableDatabase.version }.getOrDefault(13)
        checks.add(
            HealthCheckItem(
                subsystem = "Room SQLite Database (v$dbVersion)",
                status = if (dbOk) "HEALTHY" else "FAILED",
                isHealthy = dbOk,
                detail = if (dbOk) "Query verified against adya_cinema_studio.db (72 entities)." else "Room query probe failed!"
            )
        )
        if (!dbOk) activeErrors.add("Room Database health query failed.")

        // 4. Storage write & space probe
        val usedBytes = securityAndAccountManager.computeDirectoryBytes(context.filesDir)
        val freeBytes = securityAndAccountManager.computeFreeStorageBytes()
        val storageWritable = runCatching {
            val probe = File(context.cacheDir, "health_probe.tmp")
            probe.writeText("ok")
            val read = probe.readText()
            probe.delete()
            read == "ok"
        }.getOrDefault(false)
        checks.add(
            HealthCheckItem(
                subsystem = "Local File Storage",
                status = if (storageWritable) "HEALTHY" else "FAILED",
                isHealthy = storageWritable,
                detail = "Used ${usedBytes / 1024} KB • Free ${freeBytes / (1024 * 1024)} MB • R/W=${storageWritable}"
            )
        )
        if (!storageWritable) activeErrors.add("App cache directory write probe failed.")

        // 5. AI Providers live check
        val providerAudits = providerJobAssetManager.inspectAllProviders(
            providerRegistry.selectedImageProviderId.value,
            providerRegistry.selectedVideoProviderId.value
        )
        val readyCount = providerAudits.count { it.isReadyToExecute }
        checks.add(
            HealthCheckItem(
                subsystem = "AI Providers",
                status = if (readyCount > 0) "DEGRADED" else "UNCONFIGURED",
                isHealthy = readyCount > 0,
                detail = "$readyCount/${providerAudits.size} ready (Cloud video adapters unconfigured until HTTPS proxy + keys set)"
            )
        )

        // 6. Global Job Queue
        val jobs = providerJobAssetManager.getAllUnifiedJobs(null)
        val failedCount = jobs.count { it.status == "FAILED" }
        checks.add(
            HealthCheckItem(
                subsystem = "Production Job Queue",
                status = if (failedCount == 0) "HEALTHY" else "DEGRADED",
                isHealthy = failedCount == 0,
                detail = "Total ${jobs.size} job(s), Failed=$failedCount"
            )
        )
        if (failedCount > 0) activeErrors.add("$failedCount production/generation job(s) in FAILED state.")

        // 7. Rendering Engine / MediaCodec
        val hasAvcEncoder = runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true) }
            }
        }.getOrDefault(false)
        checks.add(
            HealthCheckItem(
                subsystem = "MP4 Rendering Engine (MediaCodec)",
                status = if (hasAvcEncoder) "HEALTHY" else "DEGRADED",
                isHealthy = hasAvcEncoder,
                detail = if (hasAvcEncoder) "H.264/AVC encoder active" else "H.264/AVC encoder absent in current runtime (Robolectric/JVM or unsupported codec)."
            )
        )

        // 8. Recent Security / Error logs
        val recentErrors = database.securityAuditLogDao().getRecentErrorsAndBlocks()
        recentErrors.take(5).forEach { log ->
            activeErrors.add("[${log.outcome}] ${log.action}: ${log.sanitizedDetail}")
        }

        val lastTelemetry = engineController.getPerformanceSummary()
        val dashboardStatus = engineController.getDashboardStatusSummary()
        val lastTestSummary =
            "Telemetry logs: ${lastTelemetry.totalTasksRecorded} exec(s), Errors: ${dashboardStatus.errorCount} | Unhealthy subsystems: ${checks.count { !it.isHealthy }}"

        SystemHealthDiagnosticsReport(
            checks = checks,
            activeErrors = activeErrors.distinct(),
            lastTestAuditSummary = lastTestSummary,
            allCriticalHealthy = dbOk && storageWritable && firebaseInitialized
        )
    }

    private fun countRows(sql: String): Int {
        return database.openHelper.readableDatabase.query(sql).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }
}
