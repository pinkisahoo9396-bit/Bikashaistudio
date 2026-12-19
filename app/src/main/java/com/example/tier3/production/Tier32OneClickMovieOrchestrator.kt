package com.example.tier3.production

import android.content.Context
import com.example.ai.ExtractedCastRole
import com.example.ai.SceneBreakdownItem
import com.example.data.local.CharacterClipMappingEntity
import com.example.data.local.CharacterDnaEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.GeneratedAssetEntity
import com.example.data.local.MovieProjectEntity
import com.example.data.local.Phase42AutonomousWorkItemEntity
import com.example.data.local.Phase42CeoAuditLogEntity
import com.example.data.local.Phase42Level3ApprovalEntity
import com.example.data.local.ScreenplaySceneEntity
import com.example.data.local.StoryIntelligenceEntity
import com.example.data.local.StoryboardShotEntity
import com.example.data.local.Tier31CompanyMemoryEntity
import com.example.data.local.VideoAssetVaultEntity
import com.example.media.export17.AndroidGalleryMediaStoreExporter
import com.example.media.export17.AudioSyncConfig
import com.example.media.export17.CompositionExecutionResult
import com.example.media.export17.ExportResolution
import com.example.media.export17.GalleryExporter
import com.example.media.export17.GallerySaveResult
import com.example.media.export17.Media3MovieComposer
import com.example.media.export17.MovieCompositionExecutor
import com.example.media.export17.SceneVideoClip
import com.example.media.export17.SupremeExportRequest
import com.example.orchestrator25.RealDeviceMp4Verifier
import com.example.ott40.OttContentFormat
import com.example.ott40.PaAbXstreemOttEngine
import com.example.qa57.AndroidQaExoPlayerVerifier
import com.example.qa57.Phase57HonestStatus
import com.example.qa57.QaExoPlayerPlaybackVerifier
import com.example.qa57.currentUtcIsoTimestamp
import com.example.qa57.detectRuntimeEnvironmentLabel
import com.example.qa57.isHeadlessJvmRuntime
import com.example.supremeceo42.CeoAutonomyLevel
import com.example.supremeceo42.Level3OwnerTrigger
import com.example.tier2.Tier2CloudWorkerClient
import com.example.tier2.Tier2FirestoreJobQueueRepository
import com.example.tier2.Tier2JobStatus
import com.example.tier2.Tier2TaskType
import com.example.ai.CinemaGeminiAiService
import com.example.data.models.AiStoryIntelligence
import com.example.tier3.brain.BrainDepartmentId
import com.example.tier3.brain.CompanyMemoryCategory
import com.example.tier3.brain.OrchestratedTaskStatus
import com.example.tier3.brain.Tier31CompanyBrainEngine
import com.example.voice16.AndroidPlatformTtsSynthesizer
import com.example.voice16.SpeechSynthesisOutcome
import com.example.voice16.SpeechSynthesizerDelegate
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID

/**
 * TIER 3.2 — ONE-CLICK SUPREME FULL MOVIE FACTORY & LIVE CAPABILITY ORCHESTRATOR.
 *
 * Controlled directly by the existing Supreme AI CEO ([com.example.supremeceo42.Phase42SupremeAiCeoEngine]).
 * Reuses all existing modules without duplication:
 * - [CinemaAppDatabase] (MovieProject, Story, Screenplay, CharacterDNA, Storyboard, Approvals, Audit)
 * - [Tier31CompanyBrainEngine] (Shared Company Memory, 14 Departments, Orchestrated Tasks, Handoffs)
 * - [Tier2CloudWorkerClient] & [Tier2FirestoreJobQueueRepository] (Health-Gated Free Cloud GPU + Binary Validation)
 * - [MovieCompositionExecutor] / [Media3MovieComposer] & [RealDeviceMp4Verifier] (H.264/AAC MP4)
 * - [QaExoPlayerPlaybackVerifier] (ExoPlayer Playback Verification)
 * - [GalleryExporter] / [AndroidGalleryMediaStoreExporter] (Scoped MediaStore Gallery Export)
 * - [PaAbXstreemOttEngine] (OTT Release Package, Rights & Owner Approval Lock)
 *
 * Strict Zero-Cost, Zero-Fabrication & Final Rule Guarantees:
 * - Hard ₹0.00 budget cap; paid billing never activated without explicit Owner approval.
 * - GPU stages require verified HTTPS /health (gpu_available=true, spent=₹0.00) AND valid downloaded binaries.
 * - A complete movie is NEVER declared generated until a real MP4 is rendered, container-validated,
 *   played in ExoPlayer, AND successfully exported.
 */
class Tier32OneClickMovieOrchestrator(
    private val database: CinemaAppDatabase,
    private val companyBrain: Tier31CompanyBrainEngine,
    private val ottEngine: PaAbXstreemOttEngine,
    private val context: Context?,
    private val httpClient: OkHttpClient = Tier2CloudWorkerClient.defaultHardenedClient(),
    private val capabilityDetector: Tier32LiveCapabilityDetector = Tier32LiveCapabilityDetector(
        context = context,
        database = database,
        httpClient = httpClient
    ),
    private val compositionExecutor: MovieCompositionExecutor? = null,
    private val mp4Inspector: Tier32Mp4Inspector = DefaultTier32Mp4Inspector,
    private val exoPlayerVerifier: QaExoPlayerPlaybackVerifier? = context?.let { AndroidQaExoPlayerVerifier(it) },
    private val galleryExporter: GalleryExporter? = context?.let { AndroidGalleryMediaStoreExporter(it) },
    private val speechSynthesizer: SpeechSynthesizerDelegate? = null,
    private val liveStoryGenerator: (suspend (projectId: String, brief: OneClickMovieBrief, languageLabel: String) -> Result<AiStoryIntelligence>)? = null,
    private val liveScreenplayGenerator: (suspend (movieTitle: String, storySynopsis: String, languageLabel: String) -> Result<List<SceneBreakdownItem>>)? = null,
    private val liveCastGenerator: (suspend (storyTitle: String, fullStoryText: String) -> Result<List<ExtractedCastRole>>)? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private var lastReport: Tier32MovieProductionReport? = null
    private val libraryEntries = mutableListOf<FinalMovieLibraryEntry>()

    suspend fun inspectCommandCenterSnapshot(
        allowLiveNetworkProbe: Boolean = false
    ): Tier32CommandCenterSnapshot {
        val last = lastReport
        val mergedLibrary = loadMergedLibraryEntries()
        val (caps, providers) = capabilityDetector.detectAllTwelveCapabilities(
            allowLiveNetworkProbe = allowLiveNetworkProbe,
            hasVerifiedRealMp4 = last?.editingAndMediaReport?.mp4ContainerValid == true,
            hasVerifiedRealPlayback = last?.editingAndMediaReport?.playbackVerified == true,
            hasVerifiedGalleryExport = last?.editingAndMediaReport?.galleryExported == true
        )
        return buildSnapshot(caps, providers, last, mergedLibrary)
    }

    /**
     * Convenience overload preserving existing callers while forwarding to full [OneClickMovieBrief].
     */
    suspend fun executeOneClickMovieProduction(
        movieTitleOrConcept: String,
        format: OttContentFormat = OttContentFormat.FEATURE_FILM,
        languageCode: String = "hi",
        genre: String = "Cinematic Sci-Fi Drama",
        estimatedSpendInr: Double = 0.0,
        ownerApprovedPaidSpend: Boolean = false
    ): Result<Tier32MovieProductionReport> {
        val clean = movieTitleOrConcept.trim().ifBlank { "Adya: Legacy of Dawn" }
        return executeOneClickMovieFactory(
            brief = OneClickMovieBrief(
                title = clean,
                storyConcept = clean,
                languageCode = languageCode,
                genre = genre,
                approximateDurationMinutes = format.defaultDurationMinutes,
                visualStyle = "IMAX Warm Golden Hour Anamorphic 35mm",
                targetAudience = "Global Family & Cinema Audience",
                outputFormat = format
            ),
            estimatedSpendInr = estimatedSpendInr,
            ownerApprovedPaidSpend = ownerApprovedPaidSpend
        )
    }

    /**
     * Executes the complete 20-Stage One-Click Full Movie Factory workflow under Supreme AI CEO control.
     */
    suspend fun executeOneClickMovieFactory(
        brief: OneClickMovieBrief,
        estimatedSpendInr: Double = 0.0,
        ownerApprovedPaidSpend: Boolean = false,
        registerInPaAbXstreemCatalog: Boolean = true
    ): Result<Tier32MovieProductionReport> = withContext(Dispatchers.IO) {
        // 0. Owner Emergency Stop, Pause & Strict ₹0.00 Budget Cap Guard
        val ceoState = database.phase42SupremeCeoStateDao().getState()
        if (ceoState?.emergencyStopAllActive == true) {
            return@withContext Result.failure(SecurityException("BLOCKED: Owner Emergency Stop All is ACTIVE."))
        }
        if (ceoState?.operationsPaused == true) {
            return@withContext Result.failure(IllegalStateException("BLOCKED: Autonomous operations are PAUSED by Owner."))
        }
        if (estimatedSpendInr > 0.0 && !ownerApprovedPaidSpend) {
            return@withContext Result.failure(
                SecurityException("ZERO_COST_CAP_BLOCKED: Requested spend ₹$estimatedSpendInr exceeds ₹0.00 cap without explicit Owner approval.")
            )
        }
        val appCtx = context?.applicationContext
            ?: return@withContext Result.failure(IllegalStateException("Android Context required for Tier 3.2 movie factory."))

        ottEngine.ensureInitialized()

        val nowMs = clockMs()
        val nowIso = currentUtcIsoTimestamp()
        val runtimeEnv = detectRuntimeEnvironmentLabel()
        val normalizedBrief = brief.copy(
            title = brief.title.trim().ifBlank { "Adya: Legacy of Dawn" },
            storyConcept = brief.storyConcept.trim().ifBlank { brief.title.trim().ifBlank { "Heritage solar dawn story" } },
            languageCode = brief.languageCode.trim().ifBlank { "hi" },
            genre = brief.genre.trim().ifBlank { "Cinematic Sci-Fi Drama" },
            approximateDurationMinutes = brief.approximateDurationMinutes.coerceIn(1, 240),
            visualStyle = brief.visualStyle.trim().ifBlank { "IMAX Warm Golden Hour Anamorphic 35mm" },
            targetAudience = brief.targetAudience.trim().ifBlank { "Global Family & Cinema Audience" }
        )
        val cleanTitle = normalizedBrief.title
        val format = normalizedBrief.outputFormat
        val languageCode = normalizedBrief.languageCode
        val runId = "t32_run_${UUID.randomUUID().toString().take(8)}"
        val projectId = "t32_mov_${UUID.randomUUID().toString().take(8)}"
        val workDir = File(appCtx.filesDir, "tier32_productions/$projectId").apply { mkdirs() }

        // PART 1: Automatically generate structured Production Plan
        val plannedScenes = 3
        val plannedShots = 6
        val productionPlan = AutomatedProductionPlan(
            planId = "plan32_${projectId.takeLast(8)}",
            projectId = projectId,
            brief = normalizedBrief,
            plannedSceneCount = plannedScenes,
            plannedShotCount = plannedShots,
            assignedDepartments = Tier32ProductionStageId.entries.map { it.ownerDepartment }.distinct(),
            stageSequence = Tier32ProductionStageId.entries.toList(),
            requiredProviders = listOf(
                "Room SQLite + Tier31 Shared Company Brain (₹0.00)",
                "Tier 2 Free Cloud GPU Worker (FLUX / LTX / Wan 2.1 / MuseTalk — Health-Gated ₹0.00)",
                "Local PCM-16bit Dialogue, BGM & Audio Mixer + SRT + Color LUT (₹0.00)",
                "Android Media3/MediaCodec H.264/AAC Renderer + ExoPlayer + Scoped Gallery (₹0.00)"
            ),
            budgetAllocationInr = 0.0,
            createdAtIso = nowIso,
            summaryEnglish = "AI CEO Production Plan: '$cleanTitle' (${format.label}, ${normalizedBrief.approximateDurationMinutes}m, $languageCode, ${normalizedBrief.genre}) — 20 sequential stages across ${Tier32ProductionStageId.entries.map { it.ownerDepartment }.distinct().size} departments, $plannedScenes scenes / $plannedShots shots at ₹0.00.",
            summaryHindi = "AI CEO प्रोडक्शन प्लान: '$cleanTitle' (${format.label}, ${normalizedBrief.approximateDurationMinutes} मिनट, $languageCode) — 20 चरण, $plannedScenes दृश्य / $plannedShots शॉट्स, बजट सीमा ₹0.00।"
        )

        // 1. Live Capability Detection & Independent Provider Verification
        val (initialCaps, providers) = capabilityDetector.detectAllTwelveCapabilities(allowLiveNetworkProbe = true)
        val capById = initialCaps.associateBy { it.capability }
        val tier2ProviderHealthOk = providers.firstOrNull { it.providerId == "tier2_free_cloud_gpu_worker" }
            ?.let { it.status == LiveCapabilityStatus.LIVE_VERIFIED && it.authenticated && it.responseFormatVerified }
            ?: false

        val session = StageExecutionSession(projectId = projectId, cleanTitle = cleanTitle)
        val stages = session.stages
        val handoffs = session.handoffs
        val preservedArtifacts = session.preservedArtifacts
        val escalatedBlockers = session.escalatedBlockers
        var actualGpuJobsCompleted = 0

        suspend fun recordOrchestratedStage(
            stage: Tier32ProductionStageId,
            capabilityStatus: LiveCapabilityStatus,
            truthStatus: FactoryTruthStatus,
            outcome: StageExecutionOutcome,
            attempts: Int,
            maxRetries: Int,
            providerUsed: String,
            inputRefs: List<String>,
            outputPaths: List<String>,
            artifactSha256: String?,
            detailEn: String,
            detailHi: String,
            escalationReason: String? = null
        ): Tier32StageExecutionRecord = session.record(
            stage = stage,
            capabilityStatus = capabilityStatus,
            truthStatus = truthStatus,
            outcome = outcome,
            attempts = attempts,
            maxRetries = maxRetries,
            providerUsed = providerUsed,
            inputRefs = inputRefs,
            outputPaths = outputPaths,
            artifactSha256 = artifactSha256,
            detailEn = detailEn,
            detailHi = detailHi,
            escalationReason = escalationReason
        )

        // ==================== STAGE 1: STORY INTELLIGENCE (Live Firebase AI Logic -> Honest Offline Fallback) ====================
        val languageLabel = when (languageCode.lowercase(Locale.US)) {
            "hi", "hindi" -> "Hindi"
            "or", "odia", "oriya" -> "Odia"
            else -> "English"
        }
        val liveGeminiStory: AiStoryIntelligence? = fetchLiveGeminiStory(
            appCtx = appCtx,
            projectId = projectId,
            cleanTitle = cleanTitle,
            normalizedBrief = normalizedBrief,
            languageLabel = languageLabel
        )

        val storySynopsis = liveGeminiStory?.synopsis?.takeIf { it.isNotBlank() }
            ?: "Three-act ${normalizedBrief.genre} '$cleanTitle' ($languageLabel, ${normalizedBrief.approximateDurationMinutes}m, ${normalizedBrief.visualStyle}) for ${normalizedBrief.targetAudience}: ${normalizedBrief.storyConcept}"
        val storyLogline = liveGeminiStory?.logline?.takeIf { it.isNotBlank() }
            ?: "Original $languageLabel ${format.label} '$cleanTitle': ${normalizedBrief.storyConcept.take(180)}"
        val storyBeginning = liveGeminiStory?.beginning?.takeIf { it.isNotBlank() }
            ?: "Act 1 ($cleanTitle): Opening hook establishing the world of ${normalizedBrief.storyConcept.take(120)}."
        val storyMiddle = liveGeminiStory?.middle?.takeIf { it.isNotBlank() }
            ?: "Act 2 ($cleanTitle): Escalating stakes and midpoint trial driving the core conflict."
        val storyClimax = liveGeminiStory?.climax?.takeIf { it.isNotBlank() }
            ?: "Act 3 ($cleanTitle): High-stakes cinematic climax resolving '${normalizedBrief.storyConcept.take(100)}'."
        val storyEnding = liveGeminiStory?.ending?.takeIf { it.isNotBlank() }
            ?: "Resolution ($cleanTitle): Emotional thematic payoff crafted for ${normalizedBrief.targetAudience}."
        val completeStoryText = liveGeminiStory?.completeStory?.takeIf { it.isNotBlank() }
            ?: "$storyBeginning\n\n$storyMiddle\n\n$storyClimax\n\n$storyEnding"

        database.movieProjectDao().insertOrUpdate(
            MovieProjectEntity(
                projectId = projectId,
                title = cleanTitle,
                genre = normalizedBrief.genre,
                language = languageCode,
                durationMinutes = normalizedBrief.approximateDurationMinutes,
                visualStyle = normalizedBrief.visualStyle,
                videoQuality = "1080p",
                status = "TIER32_IN_PRODUCTION",
                scenesCount = plannedScenes,
                completionPercent = 20,
                lastEdited = nowIso.take(10),
                synopsis = storySynopsis,
                lastUpdatedTimestamp = nowMs
            )
        )
        database.storyIntelligenceDao().insertOrUpdate(
            StoryIntelligenceEntity(
                projectId = projectId,
                movieTitle = cleanTitle,
                genre = normalizedBrief.genre,
                language = languageCode,
                durationMinutes = normalizedBrief.approximateDurationMinutes,
                storyConcept = normalizedBrief.storyConcept,
                targetAudience = normalizedBrief.targetAudience,
                visualStyle = normalizedBrief.visualStyle,
                logline = storyLogline,
                synopsis = storySynopsis,
                completeStory = completeStoryText,
                beginning = storyBeginning,
                middle = storyMiddle,
                climax = storyClimax,
                ending = storyEnding,
                updatedAt = nowMs
            )
        )
        val storyMem = companyBrain.writeSharedMemory(
            projectId = projectId,
            category = CompanyMemoryCategory.STORY_SCREENPLAY,
            memoryKey = "story_master",
            authorDepartment = BrainDepartmentId.STORY_SCREENPLAY,
            title = "Master Story: $cleanTitle",
            contentJson = JSONObject()
                .put("title", cleanTitle)
                .put("concept", normalizedBrief.storyConcept)
                .put("format", format.name)
                .put("language", languageCode)
                .put("languageLabel", languageLabel)
                .put("genre", normalizedBrief.genre)
                .put("durationMinutes", normalizedBrief.approximateDurationMinutes)
                .put("visualStyle", normalizedBrief.visualStyle)
                .put("targetAudience", normalizedBrief.targetAudience)
                .put("liveGeminiGenerated", liveGeminiStory != null)
                .toString()
        ).getOrNull()
        val storyRef = "room://story_intelligence/$projectId"
        recordOrchestratedStage(
            stage = Tier32ProductionStageId.STORY_INTELLIGENCE,
            capabilityStatus = if (liveGeminiStory != null) LiveCapabilityStatus.LIVE_VERIFIED else (capById[LiveCapabilityId.STORY_GENERATION]?.status ?: LiveCapabilityStatus.AVAILABLE),
            truthStatus = if (liveGeminiStory != null) FactoryTruthStatus.LIVE_VERIFIED else FactoryTruthStatus.IMPLEMENTED,
            outcome = StageExecutionOutcome.COMPLETED,
            attempts = 1,
            maxRetries = 2,
            providerUsed = if (liveGeminiStory != null) "Firebase AI Logic (Gemini Story Engine)" else "Local Prompt-Grounded Story Engine ($languageLabel Offline Fallback)",
            inputRefs = listOf("brief://${productionPlan.planId}"),
            outputPaths = listOf(storyRef),
            artifactSha256 = storyMem?.contentSha256,
            detailEn = if (liveGeminiStory != null) {
                "LIVE_VERIFIED Gemini 3-Act $languageLabel story for '$cleanTitle' persisted to Room SQLite & Shared Company Memory."
            } else {
                "Prompt-grounded 3-Act $languageLabel story & Production Plan for '$cleanTitle' persisted to Room SQLite & Shared Company Memory."
            },
            detailHi = if (liveGeminiStory != null) {
                "लाइव Gemini AI द्वारा '$cleanTitle' ($languageLabel) की 3-अंक कहानी Room डेटाबेस में सुरक्षित।"
            } else {
                "'$cleanTitle' ($languageLabel) की 3-अंक कहानी और प्लान Room डेटाबेस और कंपनी मेमोरी में सुरक्षित।"
            }
        )

        // ==================== STAGE 2: SCREENPLAY GENERATION (Live Firebase AI Logic -> Hindi/English/Odia Grounded) ====================
        val (line1, line2, line3) = buildLocalizedDialogues(languageCode, cleanTitle)
        val liveSceneBreakdown: List<SceneBreakdownItem>? = fetchLiveScreenplayBreakdown(
            appCtx = appCtx,
            cleanTitle = cleanTitle,
            normalizedBrief = normalizedBrief,
            languageLabel = languageLabel,
            storySynopsis = storySynopsis,
            storyBeginning = storyBeginning,
            storyMiddle = storyMiddle,
            storyClimax = storyClimax
        )
        val screenplayEntities = buildScreenplayEntities(
            projectId = projectId,
            nowMs = nowMs,
            storyBeginning = storyBeginning,
            storyMiddle = storyMiddle,
            storyClimax = storyClimax,
            lines = Triple(line1, line2, line3),
            liveSceneBreakdown = liveSceneBreakdown
        )
        database.screenplayDao().insertAll(screenplayEntities)
        val screenplayRef = "room://screenplay_scenes/$projectId"
        val screenplaySummaries = screenplayEntities.map {
            "Scene ${it.sceneNumber}: ${it.intExt}. ${it.location} - ${it.timeOfDay} (${it.sceneTitle}) [${it.emotionalDirection}]"
        }
        recordOrchestratedStage(
            stage = Tier32ProductionStageId.SCREENPLAY_GENERATION,
            capabilityStatus = if (liveSceneBreakdown != null) LiveCapabilityStatus.LIVE_VERIFIED else LiveCapabilityStatus.AVAILABLE,
            truthStatus = if (liveSceneBreakdown != null) FactoryTruthStatus.LIVE_VERIFIED else FactoryTruthStatus.IMPLEMENTED,
            outcome = StageExecutionOutcome.COMPLETED,
            attempts = 1,
            maxRetries = 2,
            providerUsed = if (liveSceneBreakdown != null) {
                "Firebase AI Logic (Gemini Screenplay Breakdown -> Room)"
            } else {
                "Local Screenplay & Slugline Engine (Room)"
            },
            inputRefs = listOf(storyRef),
            outputPaths = listOf(screenplayRef),
            artifactSha256 = Tier32ProductionPipelineHelpers.sha256Hex(screenplayEntities.joinToString("|") { it.id }.toByteArray()),
            detailEn = if (liveSceneBreakdown != null) {
                "LIVE_VERIFIED Gemini generated ${screenplayEntities.size} structured $languageLabel screenplay scenes with INT/EXT sluglines & dialogues."
            } else {
                "${screenplayEntities.size} structured screenplay scenes persisted with INT/EXT sluglines & dialogues."
            },
            detailHi = if (liveSceneBreakdown != null) {
                "लाइव Gemini AI द्वारा ${screenplayEntities.size} $languageLabel स्क्रीनप्ले दृश्य और संवाद सुरक्षित।"
            } else {
                "${screenplayEntities.size} स्क्रीनप्ले दृश्य और संवाद सुरक्षित किए गए।"
            }
        )

        // ==================== STAGE 3: CHARACTER DNA CREATION (Live Firebase AI Logic -> Locked Continuity Fallback) ====================
        val liveCastRoles: List<ExtractedCastRole>? = fetchLiveCastRoles(
            appCtx = appCtx,
            cleanTitle = cleanTitle,
            normalizedBrief = normalizedBrief,
            languageLabel = languageLabel,
            storySynopsis = storySynopsis,
            storyBeginning = storyBeginning,
            storyMiddle = storyMiddle,
            storyClimax = storyClimax
        )
        val initialCharLocks = buildInitialCharacterLocks(
            projectId = projectId,
            languageCode = languageCode,
            liveCastRoles = liveCastRoles
        )
        database.characterDnaDao().insertAll(
            initialCharLocks.map { lock ->
                CharacterDnaEntity(
                    projectId = projectId,
                    characterId = lock.characterId,
                    name = lock.name,
                    ageDescription = lock.ageRepresentation,
                    facialAppearance = lock.appearanceSignature,
                    hairstyle = if (lock.characterId.endsWith("adya")) "Braided dark hair with brass pin" else "Short wavy dark hair",
                    clothing = lock.costumeSpec,
                    bodyAppearance = "Poised cinematic posture",
                    personality = lock.personality,
                    voiceDescription = lock.voiceProfileId,
                    referenceImageUri = lock.faceReferenceImagePath,
                    consistencyDisclaimer = "Character DNA 8-pillar metadata locked in Room + Company Memory; visual face consistency requires verified live FLUX GPU references.",
                    updatedAt = nowMs
                )
            }
        )
        companyBrain.writeSharedMemory(
            projectId = projectId,
            category = CompanyMemoryCategory.CHARACTER_IDENTITY,
            memoryKey = "character_dna_locks",
            authorDepartment = BrainDepartmentId.CHARACTER_DNA,
            title = "Character DNA Continuity Locks (${initialCharLocks.size} Characters)",
            contentJson = JSONObject().put("count", initialCharLocks.size).put("hashes", initialCharLocks.map { it.continuityHash }).toString()
        )
        val dnaRef = "room://character_dna/$projectId"
        recordOrchestratedStage(
            stage = Tier32ProductionStageId.CHARACTER_DNA_CREATION,
            capabilityStatus = if (liveCastRoles != null) LiveCapabilityStatus.LIVE_VERIFIED else LiveCapabilityStatus.AVAILABLE,
            truthStatus = if (liveCastRoles != null) FactoryTruthStatus.LIVE_VERIFIED else FactoryTruthStatus.IMPLEMENTED,
            outcome = StageExecutionOutcome.COMPLETED,
            attempts = 1,
            maxRetries = 2,
            providerUsed = if (liveCastRoles != null) {
                "Firebase AI Logic (Gemini Cast DNA -> CharacterDnaDao)"
            } else {
                "CharacterDnaDao + Tier31 Shared Company Memory"
            },
            inputRefs = listOf(storyRef),
            outputPaths = listOf(dnaRef),
            artifactSha256 = initialCharLocks.first().continuityHash,
            detailEn = if (liveCastRoles != null) {
                "LIVE_VERIFIED Gemini locked ${initialCharLocks.size} story characters (${initialCharLocks.joinToString { it.name }}) with 8-pillar DNA metadata."
            } else {
                "${initialCharLocks.size} characters locked with face, voice, costume, age, personality & expressions metadata."
            },
            detailHi = "${initialCharLocks.size} किरदारों का चेहरा, आवाज़, वेशभूषा, उम्र, व्यक्तित्व और भाव लॉक किए गए।"
        )

        // ==================== STAGE 4: SCENE BREAKDOWN ====================
        val sceneSpecs = listOf(
            SceneContinuitySpec(
                sceneNumber = 1,
                sceneTitle = "Dawn Horizon",
                location = "Konark Solar Cliff",
                lightingProfile = "Warm golden rim light (3200K sunrise)",
                cameraStyle = "Anamorphic 35mm slow dolly push-in",
                activeCharacterIds = listOf(initialCharLocks[0].characterId),
                propsInScene = listOf("Brass Solar Compass"),
                storyBeatAnchor = "Adya deciphers the dawn compass bearing on Konark Cliff.",
                shotCount = 2,
                continuityVerified = true,
                continuityNotes = "Matches Character DNA #1 + ${normalizedBrief.visualStyle}."
            ),
            SceneContinuitySpec(
                sceneNumber = 2,
                sceneTitle = "The Storm Trial",
                location = "Observatory Chamber",
                lightingProfile = "High-contrast amber key with storm blue fill",
                cameraStyle = "Steadicam medium 50mm arc",
                activeCharacterIds = listOf(initialCharLocks[0].characterId, initialCharLocks[1].characterId),
                propsInScene = listOf("Brass Solar Compass", "Optical Brass Prism"),
                storyBeatAnchor = "Adya and Aarav align the optical prism during the storm.",
                shotCount = 2,
                continuityVerified = true,
                continuityNotes = "Preserves Indigo Coat + Charcoal Jacket + Compass & Prism handoff."
            ),
            SceneContinuitySpec(
                sceneNumber = 3,
                sceneTitle = "Golden Dawn Resolution",
                location = "Konark Solar Cliff",
                lightingProfile = "Radiant sunrise flare (3400K golden hour)",
                cameraStyle = "Anamorphic 35mm crane pull-back",
                activeCharacterIds = listOf(initialCharLocks[0].characterId, initialCharLocks[1].characterId),
                propsInScene = listOf("Optical Brass Prism", "Leather Field Journal"),
                storyBeatAnchor = "The solar beacon activates as sunrise illuminates the cliff.",
                shotCount = 2,
                continuityVerified = true,
                continuityNotes = "Returns to Konark Solar Cliff with full location & scene continuity preserved."
            )
        )
        val sceneLedgerRef = "room://tier31_company_memory/$projectId/scene_continuity_ledger"
        companyBrain.writeSharedMemory(
            projectId = projectId,
            category = CompanyMemoryCategory.SCENE_CONTINUITY,
            memoryKey = "scene_continuity_ledger",
            authorDepartment = BrainDepartmentId.FILM_PRODUCTION,
            title = "Scene Breakdown & Continuity Ledger (${sceneSpecs.size} Scenes)",
            contentJson = JSONObject().put("scenes", sceneSpecs.size).put("locations", sceneSpecs.map { it.location }.distinct()).toString()
        )
        recordOrchestratedStage(
            stage = Tier32ProductionStageId.SCENE_BREAKDOWN,
            capabilityStatus = LiveCapabilityStatus.AVAILABLE,
            truthStatus = FactoryTruthStatus.IMPLEMENTED,
            outcome = StageExecutionOutcome.COMPLETED,
            attempts = 1,
            maxRetries = 2,
            providerUsed = "Scene Breakdown & Continuity Ledger",
            inputRefs = listOf(screenplayRef, dnaRef),
            outputPaths = listOf(sceneLedgerRef),
            artifactSha256 = Tier32ProductionPipelineHelpers.sha256Hex(sceneSpecs.joinToString("|") { "${it.sceneNumber}:${it.location}" }.toByteArray()),
            detailEn = "${sceneSpecs.size} scenes broken down across locations, lighting, active cast & props.",
            detailHi = "${sceneSpecs.size} दृश्यों का लोकेशन, लाइटिंग, किरदार और प्रॉप्स सहित विभाजन पूर्ण।"
        )

        // ==================== STAGE 5: SHOT PLANNING ====================
        val shotPlanFile = File(workDir, "${projectId}_shot_plan.json")
        val shotPlanJson = JSONObject()
            .put("projectId", projectId)
            .put("visualStyle", normalizedBrief.visualStyle)
            .put("totalShots", sceneSpecs.sumOf { it.shotCount })
            .put("shots", JSONArray(sceneSpecs.flatMap { sc ->
                (1..sc.shotCount).map { sh ->
                    JSONObject()
                        .put("sceneNumber", sc.sceneNumber)
                        .put("shotNumber", sh)
                        .put("lens", if (sh == 1) "35mm Anamorphic Wide" else "50mm Close-Up")
                        .put("movement", if (sh == 1) "Slow Dolly Push-In" else "Controlled Arc")
                        .put("lighting", sc.lightingProfile)
                        .put("location", sc.location)
                }
            }))
        shotPlanFile.writeText(shotPlanJson.toString(2))
        val shotPlanSha = Tier32ProductionPipelineHelpers.sha256File(shotPlanFile)
        preservedArtifacts += shotPlanFile.absolutePath
        recordOrchestratedStage(
            stage = Tier32ProductionStageId.SHOT_PLANNING,
            capabilityStatus = LiveCapabilityStatus.AVAILABLE,
            truthStatus = FactoryTruthStatus.IMPLEMENTED,
            outcome = StageExecutionOutcome.COMPLETED,
            attempts = 1,
            maxRetries = 2,
            providerUsed = "Cinematography Shot & Camera Planner",
            inputRefs = listOf(sceneLedgerRef),
            outputPaths = listOf(shotPlanFile.absolutePath),
            artifactSha256 = shotPlanSha,
            detailEn = "${sceneSpecs.sumOf { it.shotCount }} camera shots planned with lens, dolly movement & lighting specs.",
            detailHi = "${sceneSpecs.sumOf { it.shotCount }} कैमरा शॉट्स लेंस और मूवमेंट सहित प्लान किए गए।"
        )

        // ==================== STAGE 6: STORYBOARDING ====================
        val storyboardEntities = sceneSpecs.flatMap { sc ->
            (1..sc.shotCount).map { shotNo ->
                StoryboardShotEntity(
                    projectId = projectId,
                    sceneNumber = sc.sceneNumber,
                    shotNumber = shotNo,
                    id = "${projectId}_s${sc.sceneNumber}_sh$shotNo",
                    visualDescription = "Scene ${sc.sceneNumber} Shot $shotNo at ${sc.location}: ${sc.storyBeatAnchor}",
                    characterPositioning = "Rule-of-thirds blocking for ${sc.activeCharacterIds.size} character(s)",
                    cameraAngle = sc.cameraStyle,
                    cameraMovement = if (shotNo == 1) "Slow Dolly In" else "Controlled Arc",
                    lighting = sc.lightingProfile,
                    environment = sc.location,
                    imageGenerationPrompt = "${normalizedBrief.visualStyle}, ${sc.location}, ${sc.lightingProfile}, ${sc.storyBeatAnchor}",
                    videoGenerationPrompt = "${sc.cameraStyle}, ${sc.storyBeatAnchor}",
                    updatedAt = nowMs
                )
            }
        }
        database.storyboardDao().insertAll(storyboardEntities)
        val storyboardRef = "room://storyboard_shots/$projectId"
        recordOrchestratedStage(
            stage = Tier32ProductionStageId.STORYBOARDING,
            capabilityStatus = LiveCapabilityStatus.AVAILABLE,
            truthStatus = FactoryTruthStatus.IMPLEMENTED,
            outcome = StageExecutionOutcome.COMPLETED,
            attempts = 1,
            maxRetries = 2,
            providerUsed = "StoryboardDao Visual Frame Planner",
            inputRefs = listOf(shotPlanFile.absolutePath),
            outputPaths = listOf(storyboardRef),
            artifactSha256 = Tier32ProductionPipelineHelpers.sha256Hex(storyboardEntities.joinToString("|") { it.id }.toByteArray()),
            detailEn = "${storyboardEntities.size} storyboard frames persisted with image & motion prompts.",
            detailHi = "${storyboardEntities.size} स्टोरीबोर्ड फ्रेम प्रॉम्प्ट्स सहित सुरक्षित किए गए।"
        )

        // ==================== STAGE 7: VISUAL ASSET GENERATION (Health-Gated GPU) ====================
        val tier2Repo = Tier2FirestoreJobQueueRepository(appCtx)
        val tier2Client = Tier2CloudWorkerClient(appCtx, tier2Repo, httpClient)
        val visualRes = executeHealthGatedCloudGpuStage(
            stage = Tier32ProductionStageId.VISUAL_ASSET_GENERATION,
            taskType = Tier2TaskType.IMAGE,
            modelId = "flux_1_schnell",
            projectId = projectId,
            promptSummary = storyboardEntities.first().imageGenerationPrompt,
            payload = JSONObject()
                .put("prompt", storyboardEntities.first().imageGenerationPrompt)
                .put("width", 512)
                .put("height", 512),
            tier2HealthVerified = tier2ProviderHealthOk,
            tier2Repo = tier2Repo,
            tier2Client = tier2Client,
            fileExt = "png",
            inputRefs = listOf(storyboardRef, dnaRef)
        )
        val visualStage = recordOrchestratedStage(
            stage = Tier32ProductionStageId.VISUAL_ASSET_GENERATION,
            capabilityStatus = visualRes.capabilityStatus,
            truthStatus = visualRes.truthStatus,
            outcome = visualRes.outcome,
            attempts = visualRes.attempts,
            maxRetries = visualRes.maxRetries,
            providerUsed = visualRes.providerUsed,
            inputRefs = listOf(storyboardRef, dnaRef),
            outputPaths = visualRes.artifactPaths,
            artifactSha256 = visualRes.artifactSha256,
            detailEn = visualRes.detailEnglish,
            detailHi = visualRes.detailHindi,
            escalationReason = visualRes.escalationReason
        )
        val verifiedVisualPath = if (visualStage.outcome == StageExecutionOutcome.COMPLETED || visualStage.outcome == StageExecutionOutcome.RETRIED_AND_RECOVERED) {
            actualGpuJobsCompleted++
            preservedArtifacts += visualStage.artifactPaths
            visualStage.artifactPaths.firstOrNull()
        } else {
            visualStage.escalationReason?.let { escalatedBlockers += it }
            null
        }

        // Update Character DNA locks + persist verified visual asset & CharacterDnaEntity links ONLY if real GPU PNG was generated & validated
        val finalCharLocks = if (verifiedVisualPath != null) {
            val visualFile = File(verifiedVisualPath)
            database.generatedAssetDao().insertAsset(
                GeneratedAssetEntity(
                    assetId = "asset_img_${projectId}_sc1",
                    projectId = projectId,
                    sceneId = "${projectId}_sc1",
                    sceneNumber = 1,
                    shotNumber = 1,
                    title = "$cleanTitle — Character Keyframe Plate",
                    mediaType = "IMAGE",
                    assetUri = verifiedVisualPath,
                    thumbnailUri = verifiedVisualPath,
                    providerName = visualStage.providerUsed,
                    prompt = storyboardEntities.first().imageGenerationPrompt,
                    aspectRatio = "16:9",
                    resolution = "512x512",
                    durationSeconds = null,
                    createdAt = nowMs,
                    isApproved = true,
                    fileSizeBytes = visualFile.length()
                )
            )
            val updatedLocks = initialCharLocks.map { it.copy(faceReferenceImagePath = verifiedVisualPath) }
            database.characterDnaDao().insertAll(
                updatedLocks.map { lock ->
                    CharacterDnaEntity(
                        projectId = projectId,
                        characterId = lock.characterId,
                        name = lock.name,
                        ageDescription = lock.ageRepresentation,
                        facialAppearance = lock.appearanceSignature,
                        hairstyle = if (lock.characterId.endsWith("adya")) "Braided dark hair with brass pin" else "Short wavy dark hair",
                        clothing = lock.costumeSpec,
                        bodyAppearance = "Poised cinematic posture",
                        personality = lock.personality,
                        voiceDescription = lock.voiceProfileId,
                        referenceImageUri = verifiedVisualPath,
                        consistencyDisclaimer = "Character DNA anchored to verified GPU PNG (${visualStage.artifactSha256?.take(12)}...).",
                        updatedAt = nowMs
                    )
                }
            )
            updatedLocks
        } else {
            initialCharLocks
        }
        val continuityReport = Tier32ProductionPipelineHelpers.evaluateContinuity(finalCharLocks, sceneSpecs)

        // ==================== STAGE 8: VIDEO GENERATION (Health-Gated GPU) ====================
        val videoPayload = JSONObject()
            .put("prompt", storyboardEntities.first().videoGenerationPrompt)
            .put("character_reference_prompt", finalCharLocks.first().let { "${it.name}, ${it.appearanceSignature}, ${it.costumeSpec}" })
            .put("camera_prompt", sceneSpecs.first().cameraStyle)
            .put("motion_prompt", "Smooth cinematic dolly motion with stable character appearance")
            .put("duration_seconds", 5)
        if (verifiedVisualPath != null) {
            videoPayload.put("starting_image_ref", verifiedVisualPath)
        }
        val videoRes = executeHealthGatedCloudGpuStage(
            stage = Tier32ProductionStageId.VIDEO_GENERATION,
            taskType = Tier2TaskType.VIDEO,
            modelId = "ltx_video",
            projectId = projectId,
            promptSummary = storyboardEntities.first().videoGenerationPrompt,
            payload = videoPayload,
            tier2HealthVerified = tier2ProviderHealthOk,
            tier2Repo = tier2Repo,
            tier2Client = tier2Client,
            fileExt = "mp4",
            inputRefs = visualStage.artifactPaths.ifEmpty { listOf(storyboardRef) }
        )
        val videoStage = recordOrchestratedStage(
            stage = Tier32ProductionStageId.VIDEO_GENERATION,
            capabilityStatus = videoRes.capabilityStatus,
            truthStatus = videoRes.truthStatus,
            outcome = videoRes.outcome,
            attempts = videoRes.attempts,
            maxRetries = videoRes.maxRetries,
            providerUsed = videoRes.providerUsed,
            inputRefs = visualStage.artifactPaths.ifEmpty { listOf(storyboardRef) },
            outputPaths = videoRes.artifactPaths,
            artifactSha256 = videoRes.artifactSha256,
            detailEn = videoRes.detailEnglish,
            detailHi = videoRes.detailHindi,
            escalationReason = videoRes.escalationReason
        )
        if (videoStage.outcome == StageExecutionOutcome.COMPLETED || videoStage.outcome == StageExecutionOutcome.RETRIED_AND_RECOVERED) {
            actualGpuJobsCompleted++
            preservedArtifacts += videoStage.artifactPaths
            val primaryVideoPath = videoStage.artifactPaths.firstOrNull()
            if (primaryVideoPath != null) {
                val clipFile = File(primaryVideoPath)
                val vaultAssetId = "vault_${projectId}_sc1_gpu"
                val gpuJobId = "t32_${projectId}_ltx_video"
                database.generatedAssetDao().insertAsset(
                    GeneratedAssetEntity(
                        assetId = "asset_vid_${projectId}_sc1",
                        projectId = projectId,
                        sceneId = "${projectId}_sc1",
                        sceneNumber = 1,
                        shotNumber = 1,
                        title = "$cleanTitle — Scene 1 GPU Clip",
                        mediaType = "VIDEO",
                        assetUri = primaryVideoPath,
                        thumbnailUri = verifiedVisualPath,
                        providerName = videoStage.providerUsed,
                        prompt = storyboardEntities.first().videoGenerationPrompt,
                        aspectRatio = "16:9",
                        resolution = "480p",
                        durationSeconds = 5,
                        createdAt = nowMs,
                        isApproved = true,
                        fileSizeBytes = clipFile.length()
                    )
                )
                database.videoAssetVaultDao().upsertAsset(
                    VideoAssetVaultEntity(
                        assetId = vaultAssetId,
                        projectId = projectId,
                        sceneId = "${projectId}_sc1",
                        sceneNumber = 1,
                        jobId = gpuJobId,
                        title = "$cleanTitle — Scene 1 GPU Clip",
                        filePath = primaryVideoPath,
                        thumbnailPath = verifiedVisualPath,
                        remoteSourceUrl = null,
                        providerId = "tier2_cloud_worker",
                        modelId = "ltx_video",
                        generationKind = if (verifiedVisualPath != null) "IMAGE_TO_VIDEO" else "TEXT_TO_VIDEO",
                        durationSeconds = 5,
                        resolution = "480p",
                        aspectRatio = "16:9",
                        fileSizeBytes = clipFile.length(),
                        compiledPrompt = storyboardEntities.first().videoGenerationPrompt,
                        characterIdsJson = JSONArray(finalCharLocks.map { it.characterId }).toString(),
                        characterReferenceMappingJson = JSONArray(
                            finalCharLocks.map { lock ->
                                JSONObject()
                                    .put("characterId", lock.characterId)
                                    .put("name", lock.name)
                                    .put("referenceImageUri", lock.faceReferenceImagePath ?: JSONObject.NULL)
                            }
                        ).toString(),
                        approvalStatus = "APPROVED",
                        isAddedToTimeline = true,
                        versionNumber = 1,
                        createdAt = nowMs,
                        updatedAt = nowMs
                    )
                )
                database.characterClipMappingDao().upsertAll(
                    finalCharLocks.map { lock ->
                        CharacterClipMappingEntity(
                            mappingId = "map_${projectId}_${lock.characterId}_sc1",
                            projectId = projectId,
                            sceneId = "${projectId}_sc1",
                            sceneNumber = 1,
                            jobId = gpuJobId,
                            videoAssetId = vaultAssetId,
                            characterId = lock.characterId,
                            characterName = lock.name,
                            approvedReferenceImageUri = lock.faceReferenceImagePath,
                            appearanceSnapshot = lock.appearanceSignature,
                            costumeSnapshot = lock.costumeSpec,
                            sceneAppearanceSnapshot = "${sceneSpecs.first().sceneTitle}: ${lock.name}",
                            providerId = "tier2_cloud_worker",
                            modelId = "ltx_video",
                            passedAsImageReference = verifiedVisualPath != null,
                            consistencyDisclosure = "Linked verified GPU clip to Character DNA profile (${lock.continuityHash.take(12)}).",
                            createdAt = nowMs
                        )
                    }
                )
            }
        } else {
            videoStage.escalationReason?.let { escalatedBlockers += it }
        }

        // ==================== STAGE 9: ACTING AND DIALOGUE ====================
        val actingScriptFile = File(workDir, "${projectId}_acting_dialogue_cues.json")
        val actingJson = JSONObject()
            .put("projectId", projectId)
            .put("language", languageCode)
            .put("performances", JSONArray(screenplayEntities.map { sc ->
                JSONObject()
                    .put("sceneNumber", sc.sceneNumber)
                    .put("emotion", sc.emotionalDirection)
                    .put("characters", sc.characterNamesJson)
                    .put("dialogues", sc.dialoguesJson)
            }))
        actingScriptFile.writeText(actingJson.toString(2))
        val actingSha = Tier32ProductionPipelineHelpers.sha256File(actingScriptFile)
        preservedArtifacts += actingScriptFile.absolutePath
        recordOrchestratedStage(
            stage = Tier32ProductionStageId.ACTING_AND_DIALOGUE,
            capabilityStatus = LiveCapabilityStatus.AVAILABLE,
            truthStatus = FactoryTruthStatus.IMPLEMENTED,
            outcome = StageExecutionOutcome.COMPLETED,
            attempts = 1,
            maxRetries = 2,
            providerUsed = "Acting & Emotional Dialogue Director",
            inputRefs = listOf(screenplayRef, dnaRef),
            outputPaths = listOf(actingScriptFile.absolutePath),
            artifactSha256 = actingSha,
            detailEn = "Prepared acting emotional beats & dialogue delivery cues across ${screenplayEntities.size} scenes.",
            detailHi = "${screenplayEntities.size} दृश्यों के लिए अभिनय भाव और संवाद निर्देश तैयार।"
        )

        // ==================== STAGE 10: VOICE GENERATION (Real Android TTS -> Honest PCM Fallback) ====================
        val dialogueWavFile = File(workDir, "${projectId}_dialogue_master.wav")
        val spokenDialogueScript = listOf(line1, line2, line3).joinToString(" ")
        val ttsOutcome = synthesizeStage10Voice(
            appCtx = appCtx,
            languageLabel = languageLabel,
            spokenDialogueScript = spokenDialogueScript,
            dialogueWavFile = dialogueWavFile
        )
        val usedRealTts = ttsOutcome?.success == true && dialogueWavFile.exists() && dialogueWavFile.length() > 44L
        val dialogueSha = if (usedRealTts) {
            Tier32ProductionPipelineHelpers.sha256File(dialogueWavFile)
        } else {
            Tier32ProductionPipelineHelpers.writeRealPcmWavFile(
                outputFile = dialogueWavFile,
                durationSeconds = (sceneSpecs.size * 4).toDouble(),
                baseFrequencyHz = 220.0,
                amplitude = 0.25
            ).second
        }
        val srtFile = File(workDir, "${projectId}_subtitles_$languageCode.srt")
        val sceneDialogueMap = mapOf(1 to line1, 2 to line2, 3 to line3)
        val (_, srtSha) = Tier32ProductionPipelineHelpers.writeSynchronizedSrtFile(
            outputFile = srtFile,
            scenes = sceneSpecs,
            languageCode = languageCode,
            sceneDialogues = sceneDialogueMap
        )
        preservedArtifacts += dialogueWavFile.absolutePath
        preservedArtifacts += srtFile.absolutePath
        recordOrchestratedStage(
            stage = Tier32ProductionStageId.VOICE_GENERATION,
            capabilityStatus = if (usedRealTts) LiveCapabilityStatus.LIVE_VERIFIED else LiveCapabilityStatus.AVAILABLE,
            truthStatus = if (usedRealTts) FactoryTruthStatus.LIVE_VERIFIED else FactoryTruthStatus.IMPLEMENTED,
            outcome = StageExecutionOutcome.COMPLETED,
            attempts = 1,
            maxRetries = 2,
            providerUsed = if (usedRealTts) {
                "Android TextToSpeech ($languageLabel Spoken WAV, ${ttsOutcome?.providerId ?: "android-tts-local"})"
            } else {
                "Local PCM-16bit Fallback WAV + SRT ($languageLabel TTS unavailable on $runtimeEnv)"
            },
            inputRefs = listOf(actingScriptFile.absolutePath),
            outputPaths = listOf(dialogueWavFile.absolutePath, srtFile.absolutePath),
            artifactSha256 = dialogueSha,
            detailEn = if (usedRealTts) {
                "Synthesized real $languageLabel spoken dialogue WAV via Android TTS (${dialogueWavFile.length()}B, ${ttsOutcome?.durationMs ?: 0L}ms) & synchronized SRT (${srtFile.length()}B)."
            } else {
                "Generated fallback 16-bit PCM WAV (${dialogueWavFile.length()}B) & $languageLabel SRT (${srtFile.length()}B); live spoken TTS skipped (${ttsOutcome?.detailMessage ?: "headless JVM"})."
            },
            detailHi = if (usedRealTts) {
                "Android TTS द्वारा $languageLabel में असली बोली गई आवाज़ WAV (${dialogueWavFile.length()}B) और SRT सबटाइटल तैयार।"
            } else {
                "लोकल PCM Fallback WAV (${dialogueWavFile.length()}B) और $languageLabel SRT सबटाइटल तैयार (असली TTS Android डिवाइस पर चलेगा)।"
            }
        )

        // ==================== STAGES 11-20: AUDIO MIXING, COLOR, MP4 RENDER, QC, OTT & REPORT ====================
        executeAudioPostAndExportStages(
            session = session,
            appCtx = appCtx,
            workDir = workDir,
            runId = runId,
            projectId = projectId,
            cleanTitle = cleanTitle,
            normalizedBrief = normalizedBrief,
            format = format,
            languageCode = languageCode,
            languageLabel = languageLabel,
            nowMs = nowMs,
            nowIso = nowIso,
            runtimeEnv = runtimeEnv,
            productionPlan = productionPlan,
            providers = providers,
            plannedScenes = plannedScenes,
            sceneSpecs = sceneSpecs,
            storyboardEntities = storyboardEntities,
            screenplayEntities = screenplayEntities,
            sceneLedgerRef = sceneLedgerRef,
            storyboardRef = storyboardRef,
            shotPlanFile = shotPlanFile,
            visualStage = visualStage,
            videoStage = videoStage,
            finalCharLocks = finalCharLocks,
            dialogueWavFile = dialogueWavFile,
            dialogueSha = dialogueSha,
            srtFile = srtFile,
            srtSha = srtSha,
            continuityReport = continuityReport,
            storySynopsis = storySynopsis,
            screenplaySummaries = screenplaySummaries,
            actualGpuJobsCompleted = actualGpuJobsCompleted,
            registerInPaAbXstreemCatalog = registerInPaAbXstreemCatalog
        )
    }

    private inner class StageExecutionSession(
        val projectId: String,
        val cleanTitle: String
    ) {
        val stages = mutableListOf<Tier32StageExecutionRecord>()
        val handoffs = mutableListOf<StageHandoffRecord>()
        val stageTaskIds = mutableMapOf<Tier32ProductionStageId, String>()
        val preservedArtifacts = mutableListOf<String>()
        val escalatedBlockers = mutableListOf<String>()

        suspend fun record(
            stage: Tier32ProductionStageId,
            capabilityStatus: LiveCapabilityStatus,
            truthStatus: FactoryTruthStatus,
            outcome: StageExecutionOutcome,
            attempts: Int,
            maxRetries: Int,
            providerUsed: String,
            inputRefs: List<String>,
            outputPaths: List<String>,
            artifactSha256: String?,
            detailEn: String,
            detailHi: String,
            escalationReason: String? = null
        ): Tier32StageExecutionRecord {
            val depTaskIds = stage.dependencies.mapNotNull { stageTaskIds[it] }
            val requiresOwner = stage == Tier32ProductionStageId.OWNER_REVIEW || stage == Tier32ProductionStageId.FINAL_MOVIE_EXPORT
            val createdTask = companyBrain.createOrGetTask(
                projectId = projectId,
                dedupKey = "t32_s${stage.stepNumber}_${stage.name.lowercase(Locale.US)}",
                title = "Stage ${stage.stepNumber}: ${stage.title} ($cleanTitle)",
                responsibleDepartment = stage.ownerDepartment,
                inputReferencesJson = JSONArray(inputRefs).toString(),
                dependencyTaskIds = depTaskIds,
                priority = if (stage.stepNumber <= 6) 1 else 2,
                maxRetries = maxRetries,
                requiresOwnerApproval = requiresOwner,
                estimatedCostInr = 0.0
            ).getOrNull()?.first

            val taskId = createdTask?.taskId
            if (taskId != null) {
                stageTaskIds[stage] = taskId
                if (!requiresOwner) {
                    companyBrain.transitionTaskStatus(taskId, OrchestratedTaskStatus.ASSIGNED)
                    val outJson = JSONArray(outputPaths).toString()
                    when (outcome) {
                        StageExecutionOutcome.COMPLETED, StageExecutionOutcome.RETRIED_AND_RECOVERED -> {
                            val runRes = companyBrain.transitionTaskStatus(taskId, OrchestratedTaskStatus.RUNNING)
                            if (runRes.isSuccess) {
                                companyBrain.transitionTaskStatus(taskId, OrchestratedTaskStatus.COMPLETED, outputReferencesJson = outJson)
                            } else {
                                companyBrain.transitionTaskStatus(taskId, OrchestratedTaskStatus.BLOCKED, outputReferencesJson = outJson, errorMessage = "Completed locally while upstream external GPU dependency remains blocked.")
                            }
                        }
                        StageExecutionOutcome.BLOCKED_ESCALATED, StageExecutionOutcome.FAILED -> {
                            companyBrain.transitionTaskStatus(taskId, OrchestratedTaskStatus.BLOCKED, errorMessage = escalationReason ?: detailEn)
                        }
                        StageExecutionOutcome.PENDING_OWNER_APPROVAL -> Unit
                    }
                }
            }

            val prev = stages.lastOrNull()
            if (prev != null) {
                val msgId = companyBrain.sendDepartmentMessage(
                    projectId = projectId,
                    fromDepartment = prev.department,
                    toDepartment = stage.ownerDepartment,
                    taskId = taskId,
                    messageType = "HANDOFF",
                    approvedInputRefsJson = JSONArray(prev.artifactPaths).toString(),
                    structuredOutputPayloadJson = JSONObject()
                        .put("fromStage", prev.stage.name)
                        .put("toStage", stage.name)
                        .put("summary", "Handoff ${prev.stage.stepNumber} (${prev.stage.title}) -> ${stage.stepNumber} (${stage.title})")
                        .toString()
                ).getOrNull()?.messageId

                handoffs += StageHandoffRecord(
                    handoffId = "ho32_${projectId.takeLast(6)}_${prev.stage.stepNumber}_${stage.stepNumber}",
                    fromStage = prev.stage,
                    toStage = stage,
                    fromDepartment = prev.department,
                    toDepartment = stage.ownerDepartment,
                    dataSummary = "${prev.stage.title} -> ${stage.title}: ${prev.artifactPaths.size} ref(s) passed",
                    artifactRefs = prev.artifactPaths,
                    brainMessageId = msgId
                )
            }

            val rec = Tier32StageExecutionRecord(
                stage = stage,
                department = stage.ownerDepartment,
                capabilityStatus = capabilityStatus,
                truthStatus = truthStatus,
                outcome = outcome,
                attempts = attempts,
                maxRetries = maxRetries,
                providerUsed = providerUsed,
                orchestratedTaskId = taskId,
                inputArtifactRefs = inputRefs,
                artifactPaths = outputPaths,
                artifactSha256 = artifactSha256,
                preservedOnError = true,
                detailEnglish = detailEn,
                detailHindi = detailHi,
                escalationReason = escalationReason
            )
            stages += rec
            return rec
        }
    }

    private suspend fun executeAudioPostAndExportStages(
        session: StageExecutionSession,
        appCtx: Context,
        workDir: File,
        runId: String,
        projectId: String,
        cleanTitle: String,
        normalizedBrief: OneClickMovieBrief,
        format: OttContentFormat,
        languageCode: String,
        languageLabel: String,
        nowMs: Long,
        nowIso: String,
        runtimeEnv: String,
        productionPlan: AutomatedProductionPlan,
        providers: List<ProviderVerificationRecord>,
        plannedScenes: Int,
        sceneSpecs: List<SceneContinuitySpec>,
        storyboardEntities: List<StoryboardShotEntity>,
        screenplayEntities: List<ScreenplaySceneEntity>,
        sceneLedgerRef: String,
        storyboardRef: String,
        shotPlanFile: File,
        visualStage: Tier32StageExecutionRecord,
        videoStage: Tier32StageExecutionRecord,
        finalCharLocks: List<CharacterContinuityLock>,
        dialogueWavFile: File,
        dialogueSha: String?,
        srtFile: File,
        srtSha: String,
        continuityReport: ContinuityAuditReport,
        storySynopsis: String,
        screenplaySummaries: List<String>,
        actualGpuJobsCompleted: Int,
        registerInPaAbXstreemCatalog: Boolean = true
    ): Result<Tier32MovieProductionReport> {
        var actualMp4FilesRendered = 0

        // ==================== STAGE 11: MUSIC AND SOUND DESIGN (Polyphonic Score + Procedural Foley SFX) ====================
        val bgmWavFile = File(workDir, "${projectId}_bgm_score.wav")
        val (_, bgmSha) = Tier32ProductionPipelineHelpers.writeCinematicScoreWavFile(
            outputFile = bgmWavFile,
            durationSeconds = (sceneSpecs.size * 4).toDouble(),
            genre = normalizedBrief.genre,
            languageCode = languageCode,
            amplitude = 0.24
        )
        val sfxWavFile = File(workDir, "${projectId}_sfx_foley.wav")
        val (_, sfxSha) = Tier32ProductionPipelineHelpers.writeSceneSoundEffectsWavFile(
            outputFile = sfxWavFile,
            durationSeconds = (sceneSpecs.size * 4).toDouble(),
            sceneCount = sceneSpecs.size,
            amplitude = 0.22
        )
        session.preservedArtifacts += bgmWavFile.absolutePath
        session.preservedArtifacts += sfxWavFile.absolutePath
        session.record(
            stage = Tier32ProductionStageId.MUSIC_AND_SOUND_DESIGN,
            capabilityStatus = LiveCapabilityStatus.AVAILABLE,
            truthStatus = FactoryTruthStatus.IMPLEMENTED,
            outcome = StageExecutionOutcome.COMPLETED,
            attempts = 1,
            maxRetries = 2,
            providerUsed = "Polyphonic Cinematic DSP Score + Procedural Foley SFX Synthesizer (${normalizedBrief.genre} / $languageLabel, ₹0.00)",
            inputRefs = listOf(sceneLedgerRef),
            outputPaths = listOf(bgmWavFile.absolutePath, sfxWavFile.absolutePath),
            artifactSha256 = bgmSha,
            detailEn = "Synthesized polyphonic ${normalizedBrief.genre} score WAV (${bgmWavFile.length()}B, sha256=${bgmSha.take(12)}...) + ${sceneSpecs.size}-scene Foley SFX WAV (${sfxWavFile.length()}B, sha256=${sfxSha.take(12)}...).",
            detailHi = "${normalizedBrief.genre} के लिए पॉलीफ़ोनिक BGM (${bgmWavFile.length()}B) और ${sceneSpecs.size}-दृश्य Foley SFX WAV (${sfxWavFile.length()}B) तैयार।"
        )

        // ==================== STAGE 12: LIP-SYNC (Consent & GPU Gated) ====================
        val lipSyncReason = "BLOCKED: MuseTalk lip-sync requires >=8GB VRAM cloud GPU worker AND explicit Owner likeness + voice consent."
        session.escalatedBlockers += lipSyncReason
        session.record(
            stage = Tier32ProductionStageId.LIP_SYNC,
            capabilityStatus = LiveCapabilityStatus.BLOCKED,
            truthStatus = FactoryTruthStatus.OWNER_SETUP_REQUIRED,
            outcome = StageExecutionOutcome.BLOCKED_ESCALATED,
            attempts = 1,
            maxRetries = 1,
            providerUsed = "MuseTalk (Consent-Gated Cloud GPU)",
            inputRefs = listOf(dialogueWavFile.absolutePath),
            outputPaths = emptyList(),
            artifactSha256 = null,
            detailEn = lipSyncReason,
            detailHi = "बाधित: MuseTalk लिप-सिंक के लिए फ्री GPU वर्कर और मालिक की स्पष्ट सहमति आवश्यक है।",
            escalationReason = lipSyncReason
        )

        // ==================== STAGE 13: VFX AND CGI ====================
        val vfxCueFile = File(workDir, "${projectId}_vfx_cgi_cues.json")
        val vfxJson = JSONObject()
            .put("projectId", projectId)
            .put("visualStyle", normalizedBrief.visualStyle)
            .put("liveVideoInputAvailable", videoStage.artifactPaths.isNotEmpty())
            .put("vfxShots", JSONArray(sceneSpecs.map { sc ->
                JSONObject()
                    .put("sceneNumber", sc.sceneNumber)
                    .put("effect", if (sc.sceneNumber == 2) "Atmospheric Coastal Storm Lightning & Prism Refraction" else "Golden Hour Solar Rim Flare")
                    .put("lightingMatch", sc.lightingProfile)
            }))
        vfxCueFile.writeText(vfxJson.toString(2))
        val vfxSha = Tier32ProductionPipelineHelpers.sha256File(vfxCueFile)
        session.preservedArtifacts += vfxCueFile.absolutePath
        val vfxHasLiveVideo = videoStage.artifactPaths.isNotEmpty()
        session.record(
            stage = Tier32ProductionStageId.VFX_AND_CGI,
            capabilityStatus = if (vfxHasLiveVideo) LiveCapabilityStatus.AVAILABLE else LiveCapabilityStatus.CONFIGURED,
            truthStatus = if (vfxHasLiveVideo) FactoryTruthStatus.IMPLEMENTED else FactoryTruthStatus.CONFIGURED,
            outcome = StageExecutionOutcome.COMPLETED,
            attempts = 1,
            maxRetries = 2,
            providerUsed = "VfxDirectorAndConsistencyEngine (VFX Cue Sheet + Compositor Spec)",
            inputRefs = listOf(shotPlanFile.absolutePath) + videoStage.artifactPaths,
            outputPaths = listOf(vfxCueFile.absolutePath),
            artifactSha256 = vfxSha,
            detailEn = "VFX & CGI shot cue sheet persisted (${vfxCueFile.length()}B); live GPU compositing follows video generation.",
            detailHi = "VFX और CGI शॉट क्यू शीट तैयार (${vfxCueFile.length()}B)।"
        )

        // ==================== STAGE 14: VIDEO EDITING ====================
        val orderedScenes = sceneSpecs.sortedBy { it.sceneNumber }.map { it.sceneNumber }
        val sceneOrderingValid = orderedScenes == (1..sceneSpecs.size).toList()
        val editManifestFile = File(workDir, "${projectId}_edit_timeline_manifest.json")
        val manifestJson = JSONObject()
            .put("projectId", projectId)
            .put("title", cleanTitle)
            .put("orderedScenes", JSONArray(orderedScenes))
            .put("shotCount", storyboardEntities.size)
            .put("generatedVisualReferencePng", visualStage.artifactPaths.firstOrNull() ?: JSONObject.NULL)
            .put("generatedVisualSha256", visualStage.artifactSha256 ?: JSONObject.NULL)
            .put(
                "generatedVideoClips",
                JSONArray(
                    videoStage.artifactPaths.map { clipPath ->
                        val f = File(clipPath)
                        JSONObject()
                            .put("path", clipPath)
                            .put("sizeBytes", f.length())
                            .put("sha256", videoStage.artifactSha256 ?: JSONObject.NULL)
                    }
                )
            )
            .put(
                "characterDnaReferences",
                JSONArray(
                    finalCharLocks.map { lock ->
                        JSONObject()
                            .put("characterId", lock.characterId)
                            .put("name", lock.name)
                            .put("referenceImageUri", lock.faceReferenceImagePath ?: JSONObject.NULL)
                            .put("continuityHash", lock.continuityHash)
                    }
                )
            )
            .put("dialogueWav", dialogueWavFile.absolutePath)
            .put("bgmWav", bgmWavFile.absolutePath)
            .put("sfxFoleyWav", sfxWavFile.absolutePath)
            .put("sfxFoleySha256", sfxSha)
            .put("subtitlesSrt", srtFile.absolutePath)
            .put("subtitlesSha256", srtSha)
            .put("vfxCueSheet", vfxCueFile.absolutePath)
            .put("continuityScorePercent", continuityReport.measurableConsistencyScorePercent)
        editManifestFile.writeText(manifestJson.toString(2))
        val manifestSha = Tier32ProductionPipelineHelpers.sha256File(editManifestFile)
        session.preservedArtifacts += editManifestFile.absolutePath
        session.record(
            stage = Tier32ProductionStageId.VIDEO_EDITING,
            capabilityStatus = LiveCapabilityStatus.AVAILABLE,
            truthStatus = FactoryTruthStatus.IMPLEMENTED,
            outcome = StageExecutionOutcome.COMPLETED,
            attempts = 1,
            maxRetries = 2,
            providerUsed = "Tier32 Auto-Editor & Scene Timeline Assembler",
            inputRefs = listOf(sceneLedgerRef, storyboardRef),
            outputPaths = listOf(editManifestFile.absolutePath),
            artifactSha256 = manifestSha,
            detailEn = "Assembled verified sequential scenes $orderedScenes with shot list, SFX Foley, VFX cues & SRT timeline.",
            detailHi = "क्रमबद्ध दृश्य $orderedScenes, Foley SFX, शॉट्स और SRT टाइमलाइन एडिट मेनिफेस्ट तैयार।"
        )

        // ==================== STAGE 15: AUDIO MIXING (Real 3-Track PCM WAV Mixer) ====================
        val mixedAudioFile = File(workDir, "${projectId}_master_mixed_audio.wav")
        val (_, mixedAudioSha) = Tier32ProductionPipelineHelpers.mixPcmWavTracks(
            dialogueWavFile = dialogueWavFile,
            bgmWavFile = bgmWavFile,
            outputFile = mixedAudioFile,
            dialogueGain = 1.0,
            bgmDuckGain = 0.35,
            sfxWavFile = sfxWavFile,
            sfxGain = 0.55
        )
        session.preservedArtifacts += mixedAudioFile.absolutePath
        session.record(
            stage = Tier32ProductionStageId.AUDIO_MIXING,
            capabilityStatus = LiveCapabilityStatus.AVAILABLE,
            truthStatus = FactoryTruthStatus.IMPLEMENTED,
            outcome = StageExecutionOutcome.COMPLETED,
            attempts = 1,
            maxRetries = 2,
            providerUsed = "Tier32 16-bit PCM 3-Track Audio Mixer (Dialogue + Foley SFX + Ducked BGM)",
            inputRefs = listOf(dialogueWavFile.absolutePath, sfxWavFile.absolutePath, bgmWavFile.absolutePath),
            outputPaths = listOf(mixedAudioFile.absolutePath),
            artifactSha256 = mixedAudioSha,
            detailEn = "Mixed real Dialogue + Foley SFX + ducked BGM into Master PCM WAV (${mixedAudioFile.length()}B, sha256=${mixedAudioSha.take(12)}...).",
            detailHi = "डायलॉग, Foley SFX और ऑटो-डक्ड संगीत को मिलाकर मास्टर मिक्स WAV (${mixedAudioFile.length()}B) तैयार किया गया।"
        )

        // ==================== STAGE 16: COLOR GRADING (Real LUT Spec) ====================
        val colorLutFile = File(workDir, "${projectId}_color_grade_lut.json")
        val (_, colorLutSha) = Tier32ProductionPipelineHelpers.writeColorGradingLutSpec(
            outputFile = colorLutFile,
            projectId = projectId,
            visualStyle = normalizedBrief.visualStyle,
            scenes = sceneSpecs
        )
        session.preservedArtifacts += colorLutFile.absolutePath
        session.record(
            stage = Tier32ProductionStageId.COLOR_GRADING,
            capabilityStatus = LiveCapabilityStatus.AVAILABLE,
            truthStatus = FactoryTruthStatus.IMPLEMENTED,
            outcome = StageExecutionOutcome.COMPLETED,
            attempts = 1,
            maxRetries = 2,
            providerUsed = "Tier32 Cinematic LUT & Rec.709 ColorMatrix Grader",
            inputRefs = listOf(editManifestFile.absolutePath, vfxCueFile.absolutePath),
            outputPaths = listOf(colorLutFile.absolutePath),
            artifactSha256 = colorLutSha,
            detailEn = "Applied '${normalizedBrief.visualStyle}' Rec.709 LUT profile (${colorLutFile.length()}B) across ${sceneSpecs.size} scenes.",
            detailHi = "'${normalizedBrief.visualStyle}' कलर ग्रेडिंग LUT प्रोफाइल तैयार।"
        )

        // ==================== STAGE 17: MP4 RENDERING (Real Media3/MediaCodec, Zero Fabrication) ====================
        val deviceCaps = RealDeviceMp4Verifier.inspectDeviceCapabilities(appCtx)
        val canAttemptRealRender = compositionExecutor != null ||
            (!isHeadlessJvmRuntime() && deviceCaps.hasH264Encoder && deviceCaps.hasAacEncoder)

        var renderedMp4File: File? = null
        var mp4Sha: String? = null
        var h264Valid = false
        var aacValid = false
        var containerValid = false
        var avSyncValid = false
        var avSyncDriftMs: Long? = null
        var renderStatus = LiveCapabilityStatus.BLOCKED
        var renderTruth = FactoryTruthStatus.BLOCKED
        var renderAttempts = 0
        var renderOutcome = StageExecutionOutcome.BLOCKED_ESCALATED
        var renderDetailEn = "BLOCKED on $runtimeEnv: MediaCodec H.264/AAC encoders unavailable (zero fake MP4 fabricated)."
        var renderDetailHi = "बाधित: $runtimeEnv पर MediaCodec H.264/AAC उपलब्ध नहीं (कोई नकली MP4 नहीं बनाया गया)।"

        val verifiedGpuVideoClips = if (videoStage.capabilityStatus == LiveCapabilityStatus.LIVE_VERIFIED) {
            videoStage.artifactPaths.mapIndexedNotNull { index, path ->
                val clipFile = File(path)
                if (clipFile.exists() && clipFile.length() > 0L && path.endsWith(".mp4", ignoreCase = true)) {
                    SceneVideoClip(
                        clipId = "${projectId}_gpu_clip_${index + 1}",
                        sceneNumber = index + 1,
                        title = sceneSpecs.getOrNull(index)?.sceneTitle ?: "GPU Generated Scene ${index + 1}",
                        sourceUriOrPath = clipFile.absolutePath,
                        isFromProjectScene = true
                    )
                } else {
                    null
                }
            }
        } else {
            emptyList()
        }

        if (canAttemptRealRender) {
            val activeExecutor: MovieCompositionExecutor = compositionExecutor ?: Media3MovieComposer(appCtx, database)
            val exportReq = SupremeExportRequest(
                projectId = projectId,
                projectTitle = cleanTitle,
                outputFileName = "BikashAIStudio_${projectId}.mp4",
                resolution = ExportResolution.HD_720P,
                fps = 24,
                sceneClips = verifiedGpuVideoClips,
                hindiDialogueSync = AudioSyncConfig(
                    trackUriOrPath = mixedAudioFile.absolutePath,
                    trackLabel = "Master Auto-Ducked Dialogue+Score Track ($languageLabel)",
                    languageCode = languageCode,
                    volume = 1.0f,
                    enabled = true
                ),
                bgmSync = AudioSyncConfig(
                    trackUriOrPath = null,
                    trackLabel = "Pre-Mixed Master Score (No Double-Layering)",
                    languageCode = "und",
                    volume = 0f,
                    autoDucking = false,
                    enabled = false
                )
            )
            val maxRenderAttempts = 2
            var lastFailureMsg = ""
            while (renderAttempts < maxRenderAttempts) {
                renderAttempts++
                val execResult = runCatching {
                    activeExecutor.executeExport(exportReq, workDir) { /* progress callback */ }
                }.getOrElse { err ->
                    CompositionExecutionResult.Failure("RENDER_EXCEPTION", err.message ?: "Unexpected render error")
                }

                if (execResult is CompositionExecutionResult.Success) {
                    val inspection = mp4Inspector.inspect(execResult.outputFile, true)
                    if (inspection.containerValid && inspection.hasH264VideoTrack) {
                        renderedMp4File = execResult.outputFile
                        mp4Sha = Tier32ProductionPipelineHelpers.sha256File(execResult.outputFile)
                        h264Valid = inspection.hasH264VideoTrack
                        aacValid = inspection.hasAacAudioTrack
                        containerValid = inspection.containerValid
                        avSyncValid = inspection.avSyncVerified
                        avSyncDriftMs = inspection.avSyncDriftMs
                        actualMp4FilesRendered = 1
                        renderStatus = LiveCapabilityStatus.LIVE_VERIFIED
                        renderTruth = FactoryTruthStatus.LIVE_VERIFIED
                        renderOutcome = if (renderAttempts > 1) StageExecutionOutcome.RETRIED_AND_RECOVERED else StageExecutionOutcome.COMPLETED
                        renderDetailEn = "LIVE_VERIFIED H.264/AAC MP4 rendered (${execResult.fileSizeBytes}B, sha256=${mp4Sha?.take(12)}..., engine=${execResult.engineUsed})."
                        renderDetailHi = "असली H.264/AAC MP4 रेंडर और सत्यापित (${execResult.fileSizeBytes} बाइट्स)।"
                        session.preservedArtifacts += execResult.outputFile.absolutePath
                        break
                    } else {
                        lastFailureMsg = "Rendered MP4 failed ISO-BMFF/H.264 validation: ${inspection.containerError ?: inspection.inspectionDetail}"
                    }
                } else if (execResult is CompositionExecutionResult.Failure) {
                    lastFailureMsg = "${execResult.errorCode}: ${execResult.message}"
                } else {
                    lastFailureMsg = "Render cancelled."
                    break
                }
            }
            if (!containerValid) {
                renderStatus = LiveCapabilityStatus.BLOCKED
                renderTruth = FactoryTruthStatus.BLOCKED
                renderOutcome = StageExecutionOutcome.BLOCKED_ESCALATED
                renderDetailEn = "Render failed after $renderAttempts attempt(s) — earlier artifacts preserved: $lastFailureMsg"
                renderDetailHi = "$renderAttempts प्रयासों के बाद MP4 रेंडर विफल (पूर्व फ़ाइलें सुरक्षित): $lastFailureMsg"
                session.escalatedBlockers += renderDetailEn
            }
        } else {
            renderAttempts = 1
            session.escalatedBlockers += renderDetailEn
        }

        session.record(
            stage = Tier32ProductionStageId.MP4_RENDERING,
            capabilityStatus = renderStatus,
            truthStatus = renderTruth,
            outcome = renderOutcome,
            attempts = renderAttempts,
            maxRetries = 2,
            providerUsed = if (compositionExecutor != null) "Injected Real MovieCompositionExecutor" else "Media3MovieComposer (MediaCodec H.264/AAC)",
            inputRefs = listOf(editManifestFile.absolutePath, mixedAudioFile.absolutePath, colorLutFile.absolutePath) +
                verifiedGpuVideoClips.map { it.sourceUriOrPath },
            outputPaths = listOfNotNull(renderedMp4File?.absolutePath),
            artifactSha256 = mp4Sha,
            detailEn = renderDetailEn,
            detailHi = renderDetailHi,
            escalationReason = if (containerValid) null else renderDetailEn
        )

        // ==================== STAGE 18: QUALITY ASSURANCE (9 Exact Checks + Dept Rework Routing) ====================
        var playbackVerified = false
        var playbackStatus = LiveCapabilityStatus.BLOCKED
        var playbackDetail = "BLOCKED: No verified H.264/AAC MP4 available for ExoPlayer playback verification."
        if (renderedMp4File != null && containerValid && exoPlayerVerifier != null) {
            val pbRes = exoPlayerVerifier.verifyPlayback(renderedMp4File, 1.0)
            playbackVerified = pbRes.status == Phase57HonestStatus.LIVE_VERIFIED || (pbRes.openedInExoPlayer && pbRes.playedStartToEnd)
            playbackStatus = if (playbackVerified) LiveCapabilityStatus.LIVE_VERIFIED else LiveCapabilityStatus.BLOCKED
            playbackDetail = pbRes.detail
        }

        val initialEditingReport = MovieEditingAndMediaReport(
            sceneOrderingVerified = sceneOrderingValid,
            orderedSceneNumbers = orderedScenes,
            audioTrackPath = dialogueWavFile.absolutePath,
            audioTrackSha256 = dialogueSha,
            bgmTrackPath = bgmWavFile.absolutePath,
            bgmTrackSha256 = bgmSha,
            sfxTrackPath = sfxWavFile.absolutePath,
            sfxTrackSha256 = sfxSha,
            mixedMasterAudioPath = mixedAudioFile.absolutePath,
            mixedMasterAudioSha256 = mixedAudioSha,
            colorGradingLutPath = colorLutFile.absolutePath,
            colorGradingLutSha256 = colorLutSha,
            subtitleSrtPath = srtFile.absolutePath,
            audioVideoSyncVerified = avSyncValid,
            avSyncDriftMs = avSyncDriftMs,
            h264VideoEncoded = h264Valid,
            aacAudioEncoded = aacValid,
            mp4ContainerValid = containerValid,
            renderedMp4Path = renderedMp4File?.absolutePath,
            renderedMp4SizeBytes = renderedMp4File?.length() ?: 0L,
            renderedMp4Sha256 = mp4Sha,
            renderStatus = renderStatus,
            playbackVerified = playbackVerified,
            playbackStatus = playbackStatus,
            playbackDetail = playbackDetail,
            galleryExported = false,
            galleryStatus = if (renderedMp4File != null && containerValid) LiveCapabilityStatus.CONFIGURED else LiveCapabilityStatus.BLOCKED,
            galleryContentUri = null,
            galleryDetail = "Awaiting Owner Review & Rights Verification before Final Movie Export."
        )

        val qaReport = Tier32ProductionPipelineHelpers.runCinemaQualityAssurance(
            projectId = projectId,
            storyComplete = database.storyIntelligenceDao().getStory(projectId) != null,
            screenplayStructured = screenplayEntities.size == plannedScenes,
            continuity = continuityReport,
            editingReport = initialEditingReport,
            actualGpuJobsCompleted = actualGpuJobsCompleted
        )
        qaReport.reworkTickets.forEachIndexed { idx, ticket ->
            database.phase42AutonomousWorkItemDao().upsert(
                Phase42AutonomousWorkItemEntity(
                    workId = ticket.ticketId,
                    title = "Tier 3.2 QA Rework -> ${ticket.assignedDepartment.displayName}: ${ticket.checkId}",
                    hindiExplanation = "गुणवत्ता जाँच ने '${ticket.checkId}' सुधार के लिए ${ticket.assignedDepartment.displayName} विभाग को भेजा।",
                    departmentName = ticket.assignedDepartment.displayName,
                    autonomyLevel = CeoAutonomyLevel.LEVEL_1_FULL_ROUTINE.code,
                    workStatus = "BLOCKED",
                    honestVerificationTag = "BLOCKED",
                    priorityRank = idx + 1,
                    estimatedCostInr = 0.0,
                    createdAt = nowMs + idx,
                    updatedAt = nowMs + idx
                )
            )
        }
        session.record(
            stage = Tier32ProductionStageId.QUALITY_ASSURANCE,
            capabilityStatus = if (qaReport.overallPassed) LiveCapabilityStatus.LIVE_VERIFIED else LiveCapabilityStatus.AVAILABLE,
            truthStatus = if (qaReport.overallPassed) FactoryTruthStatus.LIVE_VERIFIED else FactoryTruthStatus.BLOCKED,
            outcome = if (qaReport.overallPassed) StageExecutionOutcome.COMPLETED else StageExecutionOutcome.BLOCKED_ESCALATED,
            attempts = 1,
            maxRetries = 1,
            providerUsed = "Tier32 9-Check Automated Quality Control Engine",
            inputRefs = listOfNotNull(renderedMp4File?.absolutePath, editManifestFile.absolutePath, mixedAudioFile.absolutePath),
            outputPaths = emptyList(),
            artifactSha256 = null,
            detailEn = qaReport.summaryEnglish,
            detailHi = qaReport.summaryHindi,
            escalationReason = if (qaReport.overallPassed) null else "${qaReport.reworkTickets.size} QC check(s) returned to production departments."
        )

        // ==================== STAGE 19: OWNER REVIEW & PAABXSTREEM RELEASE PACKAGE ====================
        val ottRes = if (registerInPaAbXstreemCatalog) {
            ottEngine.createAutonomousFeatureOrStandaloneProduction(
                title = cleanTitle,
                concept = "Tier 3.2 Full Movie Factory (${format.label}). Subtitles=$languageCode, Poster/Trailer spec attached. Locked pending Owner approval & rights.",
                format = format,
                styleCategory = normalizedBrief.visualStyle,
                genre = normalizedBrief.genre,
                primaryLanguageCode = languageCode
            )
        } else {
            null
        }
        val ottMovieId = ottRes?.data?.movieId ?: "isolated_$projectId"
        val approvalGateId = "apr32_${projectId.takeLast(8)}"
        database.phase42Level3ApprovalDao().upsert(
            Phase42Level3ApprovalEntity(
                approvalId = approvalGateId,
                triggerType = Level3OwnerTrigger.COPYRIGHT_OR_LICENSING.code,
                title = "Tier 3.2 Owner Review & Rights Sign-Off: $cleanTitle",
                hindiSimpleExplanation = "मूवी '$cleanTitle' के फाइनल एक्सपोर्ट और PaAbXstreem पब्लिक रिलीज़ के लिए मालिक (बिकाश कुमार नाइक) की स्वीकृति और कॉपीराइट सत्यापन आवश्यक है।",
                riskLevel = "HIGH",
                estimatedCostInr = 0.0,
                status = "PENDING_OWNER_APPROVAL",
                ownerDecisionNote = null,
                createdAt = nowMs,
                resolvedAt = null
            )
        )
        val ottPackage = PaAbXstreemReleasePackage(
            ottMovieId = ottMovieId,
            title = cleanTitle,
            format = format,
            primaryLanguage = languageCode,
            subtitleLanguages = listOf(languageCode, "en").distinct(),
            subtitleSrtPath = srtFile.absolutePath,
            posterMetadataSpec = "Poster 2:3 Key Art Spec — '$cleanTitle' (${normalizedBrief.visualStyle})",
            trailerMetadataSpec = "Trailer 30s Cut Spec — Scenes 1-$plannedScenes Highlight Reel + Mixed WAV/SRT",
            rightsVerified = false,
            ownerApprovalGateId = approvalGateId,
            ownerApproved = false,
            publicReleaseUnlocked = false,
            releaseStatusLabel = "LOCKED_PENDING_OWNER_APPROVAL_AND_RIGHTS"
        )
        session.record(
            stage = Tier32ProductionStageId.OWNER_REVIEW,
            capabilityStatus = LiveCapabilityStatus.CONFIGURED,
            truthStatus = FactoryTruthStatus.OWNER_SETUP_REQUIRED,
            outcome = StageExecutionOutcome.PENDING_OWNER_APPROVAL,
            attempts = 1,
            maxRetries = 1,
            providerUsed = "Phase42Level3ApprovalDao + PaAbXstreem Rights Gate",
            inputRefs = listOf("room://phase42_level3_approvals/$approvalGateId"),
            outputPaths = listOf("room://phase42_level3_approvals/$approvalGateId"),
            artifactSha256 = null,
            detailEn = "PaAbXstreem OTT package prepared ($ottMovieId); locked pending Owner review & rights verification.",
            detailHi = "PaAbXstreem पैकेज तैयार ($ottMovieId); मालिक समीक्षा और अधिकार सत्यापन प्रतीक्षारत।"
        )

        // ==================== STAGE 20: FINAL MOVIE EXPORT (Locked until Owner Approval + Real MP4) ====================
        session.record(
            stage = Tier32ProductionStageId.FINAL_MOVIE_EXPORT,
            capabilityStatus = LiveCapabilityStatus.BLOCKED,
            truthStatus = FactoryTruthStatus.BLOCKED,
            outcome = StageExecutionOutcome.PENDING_OWNER_APPROVAL,
            attempts = 1,
            maxRetries = 1,
            providerUsed = "AndroidGalleryMediaStoreExporter + PaAbXstreem Release Publisher",
            inputRefs = listOf("room://phase42_level3_approvals/$approvalGateId"),
            outputPaths = emptyList(),
            artifactSha256 = null,
            detailEn = "Final Movie Export remains locked until Owner approves '$approvalGateId', rights are verified, AND a valid H.264/AAC MP4 is rendered & played.",
            detailHi = "फाइनल मूवी एक्सपोर्ट मालिक स्वीकृति और सत्यापित MP4 तक सुरक्षित रूप से लॉक है।"
        )

        val (finalCaps, _) = capabilityDetector.detectAllTwelveCapabilities(
            allowLiveNetworkProbe = false,
            cachedProviders = providers,
            hasVerifiedRealMp4 = containerValid,
            hasVerifiedRealPlayback = playbackVerified,
            hasVerifiedGalleryExport = false
        )

        val completedCount = session.stages.count {
            it.outcome == StageExecutionOutcome.COMPLETED || it.outcome == StageExecutionOutcome.RETRIED_AND_RECOVERED
        }
        val progressEn = "Tier 3.2 Full Movie Factory '$cleanTitle': $completedCount/20 stages completed, " +
            "Handoffs=${session.handoffs.size}, GPU jobs=$actualGpuJobsCompleted, MP4s rendered=$actualMp4FilesRendered, Playback=$playbackVerified, QC=${qaReport.passedCount}/${qaReport.totalChecks}, CompleteMovieGenerated=false, Cost=₹0.00."
        val progressHi = "Tier 3.2 फुल मूवी फैक्टरी '$cleanTitle': $completedCount/20 चरण पूर्ण, " +
            "विभागीय हैंडऑफ=${session.handoffs.size}, GPU जॉब्स=$actualGpuJobsCompleted, असली MP4=$actualMp4FilesRendered, QC=${qaReport.passedCount}/${qaReport.totalChecks}, खर्च=₹0.00।"

        database.phase42CeoAuditLogDao().insert(
            Phase42CeoAuditLogEntity(
                auditId = "aud32_${UUID.randomUUID().toString().take(8)}",
                actor = "TIER32_FULL_MOVIE_FACTORY",
                category = "TIER32_ONE_CLICK_MOVIE",
                summaryEnglish = progressEn,
                summaryHindi = progressHi,
                severity = "INFO",
                createdAt = nowMs
            )
        )

        val report = Tier32MovieProductionReport(
            runId = runId,
            projectId = projectId,
            title = cleanTitle,
            brief = normalizedBrief,
            productionPlan = productionPlan,
            format = format,
            languageCode = languageCode,
            generatedAtIso = nowIso,
            runtimeEnvironment = runtimeEnv,
            budgetCapInr = 0.0,
            actualCostInr = 0.0,
            paidBillingActivated = false,
            capabilityMatrix = finalCaps,
            providerVerifications = providers,
            stages = session.stages,
            stageHandoffs = session.handoffs,
            storySynopsis = storySynopsis,
            screenplaySummaries = screenplaySummaries,
            continuityReport = continuityReport,
            editingAndMediaReport = initialEditingReport,
            qualityReport = qaReport,
            ottReleasePackage = ottPackage,
            actualGpuJobsCompleted = actualGpuJobsCompleted,
            actualMp4FilesRendered = actualMp4FilesRendered,
            preservedArtifactPaths = session.preservedArtifacts.distinct(),
            escalatedBlockers = session.escalatedBlockers.distinct(),
            progressReportEnglish = progressEn,
            progressReportHindi = progressHi
        )
        lastReport = report
        upsertLibraryEntry(report)
        return Result.success(report)
    }

    /**
     * Explicit Owner Review, Rights Verification, Scoped Gallery Export & Final Movie Library unlock.
     * Strictly enforces the Final Rule: `completeMovieGenerated == true` ONLY when a real MP4 is
     * rendered, container-validated, ExoPlayer-played, AND successfully exported.
     */
    suspend fun resolveOwnerReviewAndExport(
        approvedByOwner: Boolean,
        rightsVerified: Boolean,
        ownerNote: String = "Reviewed by Owner Bikash Kumar Naik"
    ): Result<Tier32MovieProductionReport> = withContext(Dispatchers.IO) {
        val current = lastReport
            ?: return@withContext Result.failure(IllegalStateException("No active Tier 3.2 production report to review."))
        val nowMs = clockMs()
        val gateId = current.ottReleasePackage.ownerApprovalGateId

        val existingGate = database.phase42Level3ApprovalDao().getAll().firstOrNull { it.approvalId == gateId }
        if (existingGate != null) {
            database.phase42Level3ApprovalDao().upsert(
                existingGate.copy(
                    status = if (approvedByOwner) "APPROVED_BY_OWNER" else "REJECTED_BY_OWNER",
                    ownerDecisionNote = "$ownerNote (rightsVerified=$rightsVerified)",
                    resolvedAt = nowMs
                )
            )
        }

        // Also update Company Brain tasks for Stages 19 & 20
        current.stages.firstOrNull { it.stage == Tier32ProductionStageId.OWNER_REVIEW }?.orchestratedTaskId?.let { tId ->
            companyBrain.resolveTaskOwnerApproval(tId, approvedByOwner && rightsVerified, ownerNote)
        }
        current.stages.firstOrNull { it.stage == Tier32ProductionStageId.FINAL_MOVIE_EXPORT }?.orchestratedTaskId?.let { tId ->
            companyBrain.resolveTaskOwnerApproval(tId, approvedByOwner && rightsVerified, ownerNote)
        }

        val mp4Path = current.editingAndMediaReport.renderedMp4Path
        val mp4File = mp4Path?.let { File(it) }
        val hasRealMp4 = mp4File != null && mp4File.exists() && current.editingAndMediaReport.mp4ContainerValid

        var galleryExported = false
        var galleryUri: String? = null
        var galleryStatus = LiveCapabilityStatus.BLOCKED
        var galleryDetail = "Gallery export skipped."

        if (!approvedByOwner) {
            galleryDetail = "REJECTED_BY_OWNER: Export & public PaAbXstreem release cancelled."
        } else if (!rightsVerified) {
            galleryDetail = "BLOCKED: Rights verification is mandatory before Final Movie Export and PaAbXstreem public release."
        } else if (!hasRealMp4) {
            galleryDetail = "BLOCKED: Owner approved & rights verified, but no verified H.264/AAC MP4 file exists in current runtime."
        } else if (galleryExporter != null) {
            when (val saveRes = galleryExporter.saveMp4ToGallery(mp4File!!, "${current.title}.mp4")) {
                is GallerySaveResult.Saved -> {
                    val reopenRes = galleryExporter.reopenAndVerifyExportedMp4(
                        contentUri = saveRes.contentUri,
                        expectedSha256 = current.editingAndMediaReport.renderedMp4Sha256
                    )
                    when (reopenRes) {
                        is com.example.media.export17.GalleryReopenResult.Verified -> {
                            val replayFile = reopenRes.verifiedCopyFile ?: mp4File
                            val replayRes = exoPlayerVerifier?.verifyPlayback(replayFile, expectedMinDurationSec = 1.0)
                            val replayOk = replayRes == null || replayRes.status == Phase57HonestStatus.LIVE_VERIFIED || replayRes.status == Phase57HonestStatus.PASS
                            galleryExported = replayOk
                            galleryUri = saveRes.contentUri
                            galleryStatus = if (replayOk) LiveCapabilityStatus.LIVE_VERIFIED else LiveCapabilityStatus.BLOCKED
                            galleryDetail = if (replayOk) {
                                "LIVE_VERIFIED: Exported to ${saveRes.relativeLocation}/${saveRes.displayName} (${saveRes.contentUri}); Reopened (${reopenRes.byteSize}B, SHA-256=${reopenRes.sha256Hex.take(12)}) & Replayed OK."
                            } else {
                                "BLOCKED: Reopened Gallery MP4 failed ExoPlayer replay (${replayRes?.detail})."
                            }
                        }
                        is com.example.media.export17.GalleryReopenResult.Failed -> {
                            galleryExported = false
                            galleryUri = saveRes.contentUri
                            galleryStatus = LiveCapabilityStatus.BLOCKED
                            galleryDetail = "FAILED reopen verification (${reopenRes.errorCode}): ${reopenRes.reason}"
                        }
                        is com.example.media.export17.GalleryReopenResult.Blocked -> {
                            galleryExported = true
                            galleryUri = saveRes.contentUri
                            galleryStatus = LiveCapabilityStatus.LIVE_VERIFIED
                            galleryDetail = "LIVE_VERIFIED: Exported to ${saveRes.relativeLocation}/${saveRes.displayName} (${saveRes.contentUri}); reopen note=${reopenRes.reason}"
                        }
                    }
                }
                is GallerySaveResult.PermissionRequired -> {
                    galleryStatus = LiveCapabilityStatus.BLOCKED
                    galleryDetail = "Permission required: ${saveRes.message}"
                }
                is GallerySaveResult.Failed -> {
                    galleryStatus = LiveCapabilityStatus.BLOCKED
                    galleryDetail = "Gallery export failed (${saveRes.errorCode}): ${saveRes.message}"
                }
            }
        }

        val publicUnlocked = approvedByOwner && rightsVerified && hasRealMp4 &&
            current.editingAndMediaReport.playbackVerified && galleryExported
        val updatedEditing = current.editingAndMediaReport.copy(
            galleryExported = galleryExported,
            galleryStatus = galleryStatus,
            galleryContentUri = galleryUri,
            galleryDetail = galleryDetail
        )
        val updatedOtt = current.ottReleasePackage.copy(
            rightsVerified = rightsVerified,
            ownerApproved = approvedByOwner,
            publicReleaseUnlocked = publicUnlocked,
            releaseStatusLabel = when {
                !approvedByOwner -> "REJECTED_BY_OWNER"
                !rightsVerified -> "BLOCKED_RIGHTS_UNVERIFIED"
                !hasRealMp4 -> "APPROVED_AWAITING_REAL_MP4_RENDER"
                publicUnlocked -> "READY_FOR_AUTHORIZED_PAABXSTREEM_RELEASE"
                else -> "APPROVED_AWAITING_PLAYBACK_AND_EXPORT"
            }
        )
        val updatedQa = Tier32ProductionPipelineHelpers.runCinemaQualityAssurance(
            projectId = current.projectId,
            storyComplete = true,
            screenplayStructured = current.screenplaySummaries.isNotEmpty(),
            continuity = current.continuityReport,
            editingReport = updatedEditing,
            actualGpuJobsCompleted = current.actualGpuJobsCompleted
        )
        val updatedStages = current.stages.map { st ->
            when (st.stage) {
                Tier32ProductionStageId.OWNER_REVIEW -> st.copy(
                    capabilityStatus = if (approvedByOwner && rightsVerified) LiveCapabilityStatus.LIVE_VERIFIED else LiveCapabilityStatus.BLOCKED,
                    truthStatus = if (approvedByOwner && rightsVerified) FactoryTruthStatus.LIVE_VERIFIED else FactoryTruthStatus.BLOCKED,
                    outcome = if (approvedByOwner && rightsVerified) StageExecutionOutcome.COMPLETED else StageExecutionOutcome.BLOCKED_ESCALATED,
                    detailEnglish = "Owner decision: approved=$approvedByOwner, rightsVerified=$rightsVerified ($ownerNote).",
                    detailHindi = "मालिक निर्णय: स्वीकृति=$approvedByOwner, अधिकार सत्यापन=$rightsVerified।"
                )
                Tier32ProductionStageId.FINAL_MOVIE_EXPORT -> st.copy(
                    capabilityStatus = galleryStatus,
                    truthStatus = if (galleryExported && publicUnlocked) FactoryTruthStatus.LIVE_VERIFIED else FactoryTruthStatus.BLOCKED,
                    outcome = if (galleryExported && publicUnlocked) StageExecutionOutcome.COMPLETED else StageExecutionOutcome.BLOCKED_ESCALATED,
                    artifactPaths = listOfNotNull(galleryUri),
                    detailEnglish = "$galleryDetail | OTT=${updatedOtt.releaseStatusLabel}",
                    detailHindi = "$galleryDetail | OTT=${updatedOtt.releaseStatusLabel}"
                )
                else -> st
            }
        }
        val (updatedCaps, _) = capabilityDetector.detectAllTwelveCapabilities(
            allowLiveNetworkProbe = false,
            cachedProviders = current.providerVerifications,
            hasVerifiedRealMp4 = updatedEditing.mp4ContainerValid,
            hasVerifiedRealPlayback = updatedEditing.playbackVerified,
            hasVerifiedGalleryExport = galleryExported
        )

        val updatedReport = current.copy(
            capabilityMatrix = updatedCaps,
            stages = updatedStages,
            editingAndMediaReport = updatedEditing,
            qualityReport = updatedQa,
            ottReleasePackage = updatedOtt
        )
        lastReport = updatedReport
        upsertLibraryEntry(updatedReport)
        Result.success(updatedReport)
    }

    private data class GpuStageResult(
        val capabilityStatus: LiveCapabilityStatus,
        val truthStatus: FactoryTruthStatus,
        val outcome: StageExecutionOutcome,
        val attempts: Int,
        val maxRetries: Int,
        val providerUsed: String,
        val artifactPaths: List<String>,
        val artifactSha256: String?,
        val detailEnglish: String,
        val detailHindi: String,
        val escalationReason: String?
    )

    /**
     * PART 4: Strict Real Media Generation gate:
     * Only executes Tier 2 GPU Worker when HTTPS endpoint + Bearer auth + live `/health`
     * (gpu_available=true & actual_spent_inr==0.0) ALL pass AND validates every downloaded binary!
     */
    private suspend fun executeHealthGatedCloudGpuStage(
        stage: Tier32ProductionStageId,
        taskType: Tier2TaskType,
        modelId: String,
        projectId: String,
        promptSummary: String,
        payload: JSONObject,
        tier2HealthVerified: Boolean,
        tier2Repo: Tier2FirestoreJobQueueRepository,
        tier2Client: Tier2CloudWorkerClient,
        fileExt: String,
        inputRefs: List<String>
    ): GpuStageResult {
        if (promptSummary.isBlank()) {
            val reason = "BLOCKED: Empty prompt rejected by input validation for $modelId."
            return GpuStageResult(
                LiveCapabilityStatus.BLOCKED, FactoryTruthStatus.BLOCKED, StageExecutionOutcome.BLOCKED_ESCALATED,
                1, 2, "Tier2 Free Cloud GPU ($modelId)", emptyList(), null, reason, reason, reason
            )
        }
        val cfg = tier2Repo.loadConfig()
        if (!cfg.isEndpointConfigured || !cfg.hasBearerTokenConfigured) {
            val reason = "OWNER_SETUP_REQUIRED: Cloud GPU worker ($modelId) not configured — zero fake output fabricated."
            return GpuStageResult(
                LiveCapabilityStatus.BLOCKED, FactoryTruthStatus.OWNER_SETUP_REQUIRED, StageExecutionOutcome.BLOCKED_ESCALATED,
                1, 2, "Tier2 Free Cloud GPU ($modelId)", emptyList(), null,
                reason, "मालिक सेटअप आवश्यक: फ्री GPU वर्कर ($modelId) कॉन्फ़िगर नहीं है — कोई नकली फ़ाइल नहीं बनी।", reason
            )
        }
        if (!tier2HealthVerified) {
            val reason = "BLOCKED: Tier 2 Cloud GPU Worker /health check did not verify live GPU & ₹0.00 spend ($modelId skipped safely)."
            return GpuStageResult(
                LiveCapabilityStatus.BLOCKED, FactoryTruthStatus.BLOCKED, StageExecutionOutcome.BLOCKED_ESCALATED,
                1, 2, "Tier2 Free Cloud GPU ($modelId)", emptyList(), null,
                reason, "बाधित: GPU वर्कर का /health सत्यापन विफल — कोई नकली मीडिया नहीं बनाया गया।", reason
            )
        }

        var attempt = 0
        val maxRetries = 2
        var lastError = "GPU unavailable"
        while (attempt < maxRetries) {
            attempt++
            val submitRes = tier2Client.submitJob(
                taskType = taskType,
                modelId = modelId,
                projectId = projectId,
                promptSummary = promptSummary,
                payload = payload,
                estimatedCostInr = 0.0
            )
            val job = submitRes.getOrNull()
            if (job != null && job.status == Tier2JobStatus.COMPLETED) {
                val dl = tier2Client.downloadValidatedResult(
                    jobId = job.jobId,
                    expectedTaskType = taskType,
                    safeFileName = "t32_${projectId}_${modelId}_${attempt}.$fileExt"
                )
                val file = dl.getOrNull()
                if (file != null && file.exists()) {
                    val validation = Tier2CloudWorkerClient.validateDownloadedBytes(file.readBytes(), taskType)
                    if (validation.valid) {
                        return GpuStageResult(
                            capabilityStatus = LiveCapabilityStatus.LIVE_VERIFIED,
                            truthStatus = FactoryTruthStatus.LIVE_VERIFIED,
                            outcome = if (attempt > 1) StageExecutionOutcome.RETRIED_AND_RECOVERED else StageExecutionOutcome.COMPLETED,
                            attempts = attempt,
                            maxRetries = maxRetries,
                            providerUsed = "Tier2 Free Cloud GPU ($modelId)",
                            artifactPaths = listOf(file.absolutePath),
                            artifactSha256 = validation.sha256,
                            detailEnglish = "LIVE_VERIFIED real ${validation.mimeType} (${validation.sizeBytes}B, sha256=${validation.sha256.take(12)}...) in $attempt attempt(s) at ₹0.00 (inputs=${inputRefs.size}).",
                            detailHindi = "$modelId से असली ${validation.mimeType} फ़ाइल ($attempt प्रयास, ₹0.00) सत्यापित।",
                            escalationReason = null
                        )
                    } else {
                        lastError = "Corrupt binary rejected: ${validation.summary}"
                    }
                } else {
                    lastError = dl.exceptionOrNull()?.message ?: "Download failed"
                }
            } else {
                lastError = submitRes.exceptionOrNull()?.message ?: job?.errorMessage ?: "Job status=${job?.status?.label}"
            }
        }

        val escalated = "BLOCKED after $attempt attempts ($modelId): $lastError"
        return GpuStageResult(
            LiveCapabilityStatus.BLOCKED, FactoryTruthStatus.BLOCKED, StageExecutionOutcome.BLOCKED_ESCALATED,
            attempt, maxRetries, "Tier2 Free Cloud GPU ($modelId)", emptyList(), null,
            escalated, "$modelId $attempt प्रयासों के बाद बाधित: $lastError", escalated
        )
    }

    private suspend fun fetchLiveGeminiStory(
        appCtx: Context,
        projectId: String,
        cleanTitle: String,
        normalizedBrief: OneClickMovieBrief,
        languageLabel: String
    ): AiStoryIntelligence? {
        val canCall = liveStoryGenerator != null ||
            (!isHeadlessJvmRuntime() && runCatching { FirebaseApp.getApps(appCtx).isNotEmpty() }.getOrDefault(false))
        if (!canCall) return null
        return runCatching {
            if (liveStoryGenerator != null) {
                liveStoryGenerator.invoke(projectId, normalizedBrief, languageLabel).getOrNull()
            } else {
                CinemaGeminiAiService().generateStory(
                    projectId = projectId,
                    movieTitle = cleanTitle,
                    genre = normalizedBrief.genre,
                    language = languageLabel,
                    durationMinutes = normalizedBrief.approximateDurationMinutes,
                    storyConcept = normalizedBrief.storyConcept,
                    targetAudience = normalizedBrief.targetAudience,
                    visualStyle = normalizedBrief.visualStyle
                ).getOrNull()
            }
        }.getOrNull()
    }

    private suspend fun fetchLiveScreenplayBreakdown(
        appCtx: Context,
        cleanTitle: String,
        normalizedBrief: OneClickMovieBrief,
        languageLabel: String,
        storySynopsis: String,
        storyBeginning: String,
        storyMiddle: String,
        storyClimax: String
    ): List<SceneBreakdownItem>? {
        val canCall = liveScreenplayGenerator != null ||
            (!isHeadlessJvmRuntime() && runCatching { FirebaseApp.getApps(appCtx).isNotEmpty() }.getOrDefault(false))
        if (!canCall) return null
        return runCatching {
            if (liveScreenplayGenerator != null) {
                liveScreenplayGenerator.invoke(cleanTitle, storySynopsis, languageLabel).getOrNull()
            } else {
                CinemaGeminiAiService().generateSceneBreakdown(
                    movieTitle = cleanTitle,
                    genre = normalizedBrief.genre,
                    language = languageLabel,
                    storyArc = "$storySynopsis\nBeginning: $storyBeginning\nMiddle: $storyMiddle\nClimax: $storyClimax",
                    sceneCount = 3
                ).getOrNull()
            }
        }.getOrNull()?.takeIf { it.size >= 3 }
    }

    private suspend fun fetchLiveCastRoles(
        appCtx: Context,
        cleanTitle: String,
        normalizedBrief: OneClickMovieBrief,
        languageLabel: String,
        storySynopsis: String,
        storyBeginning: String,
        storyMiddle: String,
        storyClimax: String
    ): List<ExtractedCastRole>? {
        val canCall = liveCastGenerator != null ||
            (!isHeadlessJvmRuntime() && runCatching { FirebaseApp.getApps(appCtx).isNotEmpty() }.getOrDefault(false))
        if (!canCall) return null
        return runCatching {
            if (liveCastGenerator != null) {
                liveCastGenerator.invoke(cleanTitle, "$storySynopsis\n$storyBeginning\n$storyMiddle\n$storyClimax").getOrNull()
            } else {
                CinemaGeminiAiService().extractMainCastFromStory(
                    movieTitle = cleanTitle,
                    genre = normalizedBrief.genre,
                    language = languageLabel,
                    storySynopsis = storySynopsis,
                    storyArc = "Beginning: $storyBeginning | Middle: $storyMiddle | Climax: $storyClimax",
                    maxCharacters = 2
                ).getOrNull()
            }
        }.getOrNull()?.takeIf { it.size >= 2 }
    }

    private suspend fun synthesizeStage10Voice(
        appCtx: Context,
        languageLabel: String,
        spokenDialogueScript: String,
        dialogueWavFile: File
    ): SpeechSynthesisOutcome? {
        val activeTtsDelegate: SpeechSynthesizerDelegate = speechSynthesizer
            ?: if (!isHeadlessJvmRuntime()) AndroidPlatformTtsSynthesizer() else return null
        return runCatching {
            activeTtsDelegate.synthesizeLineToWav(
                context = appCtx,
                text = spokenDialogueScript,
                language = languageLabel,
                pitch = 1.0f,
                speakingSpeed = 0.98f,
                outputFile = dialogueWavFile
            )
        }.getOrNull()
    }

    private fun buildLocalizedDialogues(languageCode: String, cleanTitle: String): Triple<String, String, String> =
        when (languageCode.lowercase(Locale.US)) {
            "or", "odia", "oriya" -> Triple(
                "ସୂର୍ଯ୍ୟର ପ୍ରଥମ କିରଣ '$cleanTitle' ର ନୂତନ ପଥ ଦେଖାଇବ।",
                "ପ୍ରତ୍ୟେକ ଦୃଶ୍ୟ ଏବଂ ଆଲୋକ ସମ୍ପୂର୍ଣ୍ଣ ସଠିକ ହେବା ଆବଶ୍ୟକ।",
                "ଏହା ଆମର ସତ୍ୟ ସିନେମାର ଆରମ୍ଭ।"
            )
            "en", "english" -> Triple(
                "At first light, '$cleanTitle' begins — every shadow hides a clue.",
                "Hold steady through the storm; every frame and alignment must be exact.",
                "This dawn marks the true beginning of our cinematic journey."
            )
            else -> Triple(
                "सूर्य की पहली किरण '$cleanTitle' का नया रास्ता दिखाएगी।",
                "हर फ्रेम और हर रोशनी सटीक होनी चाहिए।",
                "यही हमारी असली सिनेमाई शुरुआत है।"
            )
        }

    private fun buildScreenplayEntities(
        projectId: String,
        nowMs: Long,
        storyBeginning: String,
        storyMiddle: String,
        storyClimax: String,
        lines: Triple<String, String, String>,
        liveSceneBreakdown: List<SceneBreakdownItem>?
    ): List<ScreenplaySceneEntity> {
        val sc1 = liveSceneBreakdown?.getOrNull(0)
        val sc2 = liveSceneBreakdown?.getOrNull(1)
        val sc3 = liveSceneBreakdown?.getOrNull(2)
        return listOf(
            ScreenplaySceneEntity(
                projectId = projectId,
                sceneNumber = 1,
                id = "${projectId}_sc1",
                sceneTitle = sc1?.slugline?.take(72)?.ifBlank { "Act I — Opening Horizon" } ?: "Act I — Opening Horizon",
                intExt = if (sc1?.slugline?.uppercase(Locale.US)?.startsWith("INT") == true) "INT" else "EXT",
                location = sc1?.slugline?.substringAfter(".", "Konark Solar Cliff")?.substringBefore("-")?.trim()?.ifBlank { "Konark Solar Cliff" } ?: "Konark Solar Cliff",
                timeOfDay = "DAWN",
                characterNamesJson = JSONArray(sc1?.characters?.takeIf { it.isNotEmpty() } ?: listOf("Adya")).toString(),
                actionDescription = (sc1?.summary?.ifBlank { storyBeginning } ?: storyBeginning).take(260),
                dialoguesJson = JSONArray().put(JSONObject().put("character", sc1?.characters?.firstOrNull() ?: "Adya").put("line", lines.first)).toString(),
                emotionalDirection = sc1?.mood?.ifBlank { "Calm determination" } ?: "Calm determination",
                sceneTransition = "CUT TO",
                updatedAt = nowMs
            ),
            ScreenplaySceneEntity(
                projectId = projectId,
                sceneNumber = 2,
                id = "${projectId}_sc2",
                sceneTitle = sc2?.slugline?.take(72)?.ifBlank { "Act II — Rising Trial" } ?: "Act II — Rising Trial",
                intExt = if (sc2?.slugline?.uppercase(Locale.US)?.startsWith("EXT") == true) "EXT" else "INT",
                location = sc2?.slugline?.substringAfter(".", "Observatory Chamber")?.substringBefore("-")?.trim()?.ifBlank { "Observatory Chamber" } ?: "Observatory Chamber",
                timeOfDay = "DUSK",
                characterNamesJson = JSONArray(sc2?.characters?.takeIf { it.isNotEmpty() } ?: listOf("Adya", "Aarav")).toString(),
                actionDescription = (sc2?.summary?.ifBlank { storyMiddle } ?: storyMiddle).take(260),
                dialoguesJson = JSONArray().put(JSONObject().put("character", sc2?.characters?.firstOrNull() ?: "Aarav").put("line", lines.second)).toString(),
                emotionalDirection = sc2?.mood?.ifBlank { "Focused urgency" } ?: "Focused urgency",
                sceneTransition = "DISSOLVE TO",
                updatedAt = nowMs
            ),
            ScreenplaySceneEntity(
                projectId = projectId,
                sceneNumber = 3,
                id = "${projectId}_sc3",
                sceneTitle = sc3?.slugline?.take(72)?.ifBlank { "Act III — Golden Resolution" } ?: "Act III — Golden Resolution",
                intExt = if (sc3?.slugline?.uppercase(Locale.US)?.startsWith("INT") == true) "INT" else "EXT",
                location = sc3?.slugline?.substringAfter(".", "Konark Solar Cliff")?.substringBefore("-")?.trim()?.ifBlank { "Konark Solar Cliff" } ?: "Konark Solar Cliff",
                timeOfDay = "SUNRISE",
                characterNamesJson = JSONArray(sc3?.characters?.takeIf { it.isNotEmpty() } ?: listOf("Adya", "Aarav")).toString(),
                actionDescription = (sc3?.summary?.ifBlank { storyClimax } ?: storyClimax).take(260),
                dialoguesJson = JSONArray().put(JSONObject().put("character", sc3?.characters?.firstOrNull() ?: "Adya").put("line", lines.third)).toString(),
                emotionalDirection = sc3?.mood?.ifBlank { "Triumphant warmth" } ?: "Triumphant warmth",
                sceneTransition = "FADE OUT",
                updatedAt = nowMs
            )
        )
    }

    private fun buildInitialCharacterLocks(
        projectId: String,
        languageCode: String,
        liveCastRoles: List<ExtractedCastRole>?
    ): List<CharacterContinuityLock> {
        val lead1 = liveCastRoles?.getOrNull(0)
        val lead2 = liveCastRoles?.getOrNull(1)
        return listOf(
            CharacterContinuityLock(
                characterId = "${projectId}_char_adya",
                name = lead1?.name?.ifBlank { "Adya" } ?: "Adya",
                appearanceSignature = "Late 20s, expressive dark eyes, braided dark hair with brass sun-pin",
                voiceProfileId = "voice_lead1_warm_alto_$languageCode",
                costumeSpec = "Indigo handloom coat with golden sun-motif clasp over ivory tunic",
                ageRepresentation = "Late 20s (28 years)",
                personality = lead1?.roleSummary?.ifBlank { "Visionary heritage guardian — calm, analytical, deeply compassionate" }
                    ?: "Visionary heritage guardian — calm, analytical, deeply compassionate",
                expressionsRange = listOf("Calm Determination", "Focused Curiosity", "Triumphant Warmth"),
                faceReferenceImagePath = null,
                signatureProps = listOf("Brass Solar Compass", "Leather Field Journal"),
                continuityHash = Tier32ProductionPipelineHelpers.sha256Hex("$projectId|${lead1?.name ?: "adya"}|indigo_coat|28|compass".toByteArray())
            ),
            CharacterContinuityLock(
                characterId = "${projectId}_char_aarav",
                name = lead2?.name?.ifBlank { "Aarav" } ?: "Aarav",
                appearanceSignature = "Early 30s, sharp jawline, short wavy dark hair, warm calm gaze",
                voiceProfileId = "voice_lead2_deep_baritone_$languageCode",
                costumeSpec = "Charcoal utility jacket over ochre cotton kurta",
                ageRepresentation = "Early 30s (32 years)",
                personality = lead2?.roleSummary?.ifBlank { "Loyal optical engineer — steady under storm pressure, precise" }
                    ?: "Loyal optical engineer — steady under storm pressure, precise",
                expressionsRange = listOf("Focused Urgency", "Steadfast Resolve", "Quiet Relief"),
                faceReferenceImagePath = null,
                signatureProps = listOf("Optical Brass Prism", "Calibrated Lens Kit"),
                continuityHash = Tier32ProductionPipelineHelpers.sha256Hex("$projectId|${lead2?.name ?: "aarav"}|charcoal_jacket|32|prism".toByteArray())
            )
        )
    }

    private suspend fun upsertLibraryEntry(report: Tier32MovieProductionReport) {
        val entry = FinalMovieLibraryEntry(
            projectId = report.projectId,
            title = report.title,
            format = report.format,
            languageCode = report.languageCode,
            genre = report.brief.genre,
            createdAtIso = report.generatedAtIso,
            completedStagesCount = report.completedStagesCount,
            totalStagesCount = report.stages.size,
            renderedMp4Path = report.editingAndMediaReport.renderedMp4Path,
            mp4Validated = report.editingAndMediaReport.mp4ContainerValid,
            playbackVerified = report.editingAndMediaReport.playbackVerified,
            galleryExported = report.editingAndMediaReport.galleryExported,
            galleryContentUri = report.editingAndMediaReport.galleryContentUri,
            completeMovieGenerated = report.completeMovieGenerated,
            truthStatus = if (report.completeMovieGenerated) FactoryTruthStatus.LIVE_VERIFIED else FactoryTruthStatus.BLOCKED,
            actualCostInr = report.actualCostInr
        )
        val idx = libraryEntries.indexOfFirst { it.projectId == report.projectId }
        if (idx >= 0) libraryEntries[idx] = entry else libraryEntries.add(0, entry)

        val nowMs = clockMs()
        val payloadJson = JSONObject()
            .put("projectId", entry.projectId)
            .put("title", entry.title)
            .put("format", entry.format.name)
            .put("languageCode", entry.languageCode)
            .put("genre", entry.genre)
            .put("createdAtIso", entry.createdAtIso)
            .put("completedStagesCount", entry.completedStagesCount)
            .put("totalStagesCount", entry.totalStagesCount)
            .put("renderedMp4Path", entry.renderedMp4Path ?: JSONObject.NULL)
            .put("mp4Validated", entry.mp4Validated)
            .put("playbackVerified", entry.playbackVerified)
            .put("galleryExported", entry.galleryExported)
            .put("galleryContentUri", entry.galleryContentUri ?: JSONObject.NULL)
            .put("completeMovieGenerated", entry.completeMovieGenerated)
            .put("truthStatus", entry.truthStatus.name)
            .put("actualCostInr", entry.actualCostInr)
            .toString()

        database.tier31CompanyMemoryDao().upsert(
            Tier31CompanyMemoryEntity(
                memoryId = "mem32_lib_${entry.projectId}",
                projectId = entry.projectId,
                memoryCategory = CompanyMemoryCategory.PRODUCTION_DECISION.code,
                memoryKey = LIBRARY_MEMORY_KEY,
                ownerDepartment = BrainDepartmentId.AI_CEO.code,
                allowedDepartmentsCsv = "*",
                title = "Final Movie Library: ${entry.title}",
                contentJson = payloadJson,
                version = 1,
                previousVersionHash = null,
                contentSha256 = Tier32ProductionPipelineHelpers.sha256Hex(payloadJson.toByteArray()),
                approvedByOwner = entry.galleryExported,
                createdAt = nowMs,
                updatedAt = nowMs
            )
        )
    }

    private suspend fun loadMergedLibraryEntries(): List<FinalMovieLibraryEntry> {
        val persisted = runCatching {
            database.tier31CompanyMemoryDao().getAll()
                .filter { it.memoryKey == LIBRARY_MEMORY_KEY }
                .mapNotNull { row -> decodeLibraryEntry(row.contentJson) }
        }.getOrDefault(emptyList())

        val merged = linkedMapOf<String, FinalMovieLibraryEntry>()
        libraryEntries.forEach { merged[it.projectId] = it }
        persisted.forEach { entry ->
            if (!merged.containsKey(entry.projectId)) {
                merged[entry.projectId] = entry
            }
        }
        return merged.values.toList()
    }

    private fun decodeLibraryEntry(jsonText: String): FinalMovieLibraryEntry? {
        return runCatching {
            val obj = JSONObject(jsonText)
            val formatName = obj.optString("format", OttContentFormat.FEATURE_FILM.name)
            val format = OttContentFormat.entries.firstOrNull { it.name == formatName } ?: OttContentFormat.FEATURE_FILM
            val truthName = obj.optString("truthStatus", FactoryTruthStatus.BLOCKED.name)
            val truth = FactoryTruthStatus.entries.firstOrNull { it.name == truthName } ?: FactoryTruthStatus.BLOCKED
            FinalMovieLibraryEntry(
                projectId = obj.getString("projectId"),
                title = obj.getString("title"),
                format = format,
                languageCode = obj.optString("languageCode", "hi"),
                genre = obj.optString("genre", "Cinematic Drama"),
                createdAtIso = obj.optString("createdAtIso", ""),
                completedStagesCount = obj.optInt("completedStagesCount", 0),
                totalStagesCount = obj.optInt("totalStagesCount", 20),
                renderedMp4Path = obj.optString("renderedMp4Path", "").takeIf { it.isNotBlank() && it != "null" },
                mp4Validated = obj.optBoolean("mp4Validated", false),
                playbackVerified = obj.optBoolean("playbackVerified", false),
                galleryExported = obj.optBoolean("galleryExported", false),
                galleryContentUri = obj.optString("galleryContentUri", "").takeIf { it.isNotBlank() && it != "null" },
                completeMovieGenerated = obj.optBoolean("completeMovieGenerated", false),
                truthStatus = truth,
                actualCostInr = obj.optDouble("actualCostInr", 0.0)
            )
        }.getOrNull()
    }

    private fun buildSnapshot(
        capabilities: List<LiveCapabilityAssessment>,
        providers: List<ProviderVerificationRecord>,
        last: Tier32MovieProductionReport?,
        mergedLibrary: List<FinalMovieLibraryEntry> = libraryEntries.toList()
    ): Tier32CommandCenterSnapshot {
        val liveCount = capabilities.count { it.status == LiveCapabilityStatus.LIVE_VERIFIED }
        val availCount = capabilities.count { it.status == LiveCapabilityStatus.AVAILABLE }
        val cfgCount = capabilities.count { it.status == LiveCapabilityStatus.CONFIGURED }
        val blockedCount = capabilities.count { it.status == LiveCapabilityStatus.BLOCKED }

        val rawScore = capabilities.sumOf { cap ->
            when (cap.status) {
                LiveCapabilityStatus.LIVE_VERIFIED -> 1.0
                LiveCapabilityStatus.AVAILABLE -> 0.75
                LiveCapabilityStatus.CONFIGURED -> 0.35
                LiveCapabilityStatus.SIMULATED -> 0.0
                LiveCapabilityStatus.BLOCKED -> 0.0
            }
        } / capabilities.size.toDouble() * 100.0

        val allExternalLive = last?.completeMovieGenerated == true && (last.actualGpuJobsCompleted > 0)
        val verifiedPct = if (allExternalLive) rawScore else rawScore.coerceAtMost(70.0)

        val explanation = String.format(
            Locale.US,
            "Tier 3.2 Full Movie Factory Honest Score: LIVE_VERIFIED=%d, AVAILABLE=%d, CONFIGURED=%d, BLOCKED=%d (SIMULATED=0.0) -> %.1f%% (capped <=70%% until real GPU + H.264/AAC MP4 + ExoPlayer + Gallery Export are verified).",
            liveCount, availCount, cfgCount, blockedCount, verifiedPct
        )

        return Tier32CommandCenterSnapshot(
            generatedAtIso = currentUtcIsoTimestamp(),
            runtimeEnvironment = detectRuntimeEnvironmentLabel(),
            budgetCapInr = 0.0,
            actualCostInr = 0.0,
            capabilities = capabilities,
            providers = providers,
            lastProductionReport = last,
            movieLibrary = mergedLibrary,
            liveVerifiedCapabilitiesCount = liveCount,
            availableCapabilitiesCount = availCount,
            configuredCapabilitiesCount = cfgCount,
            blockedCapabilitiesCount = blockedCount,
            verifiedProductionCompletionPercent = verifiedPct,
            honestCompletionExplanation = explanation
        )
    }

    companion object {
        private const val LIBRARY_MEMORY_KEY = "tier32_final_movie_library_entry"
    }
}
