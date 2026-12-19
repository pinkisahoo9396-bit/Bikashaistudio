package com.example.orchestrator25

import android.content.Context
import android.graphics.BitmapFactory
import androidx.media3.common.util.UnstableApi
import com.example.ai.providers.GeminiImageProviderAdapter
import com.example.data.models.ImageGenerationRequest
import com.example.data.models.ProviderGenerationResult
import com.example.audio24.AudioContainerValidator
import com.example.audio24.AudioLanguage
import com.example.audio24.CinematicMusicCategory
import com.example.audio24.GoogleFirebaseAiAudioAdapter
import com.example.audio24.SoundEffectCategory
import com.example.audio24.VoiceCharacterArchetype
import com.example.audio24.VoiceEmotion
import com.example.data.local.AudioTimelineClipEntity
import com.example.data.local.CharacterDialogueMappingEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.GeneratedAssetEntity
import com.example.data.local.MasterRenderJobEntity
import com.example.data.local.Phase25ProductionJobEntity
import com.example.data.local.Phase25SceneMatrixEntity
import com.example.data.local.Phase25StepStateEntity
import com.example.data.local.SceneMusicPlanEntity
import com.example.data.local.SoundDesignCueEntity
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
import com.example.media.render.VideoExportService
import com.example.music17.AudioDspAndExportService
import com.example.music17.MusicCategoryPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Provider IDs & configuration constants for Tier 1 Free On-Device Movie Production.
 * Uses only genuinely available free/on-device capabilities (Firebase AI Logic free quota,
 * Gemini TTS + Android TextToSpeech fallback, local PCM16 WAV DSP music/SFX/mixer,
 * Ken Burns H.264 rendering via VideoExportService, Media3 Transformer multi-clip merge,
 * and Scoped Storage MediaStore Gallery export).
 */
object Tier1FreeCinemaProviders {
    const val IMAGE_FREE_TIER = "tier1_free_image_gemini_or_approved"
    const val VIDEO_FREE_KEN_BURNS = "tier1_free_ken_burns_media3"
    const val VOICE_FREE_GEMINI_ANDROID_TTS = "tier1_free_gemini_android_tts"
    const val MUSIC_FREE_LOCAL_DSP = "tier1_free_local_dsp_music"

    const val ONE_CLICK_TEST_MOVIE_DURATION_SECONDS = 30

    private val ALL_TIER1_IDS = setOf(
        IMAGE_FREE_TIER,
        VIDEO_FREE_KEN_BURNS,
        VOICE_FREE_GEMINI_ANDROID_TTS,
        MUSIC_FREE_LOCAL_DSP
    )

    fun isTier1FreeStep(step: Phase25StepStateEntity): Boolean {
        return step.providerId in ALL_TIER1_IDS
    }

    fun isTier1FreeJobSteps(steps: List<Phase25StepStateEntity>): Boolean {
        return steps.any { it.providerId in ALL_TIER1_IDS }
    }
}

/**
 * Truthful end-to-end verification report for the Tier 1 One-Click 30-Second Test Movie run.
 * Every boolean flag is backed strictly by verified database records and real on-disk files.
 */
data class Tier1ThirtySecondTestReport(
    val jobId: String,
    val projectId: String,
    val movieTitle: String,
    val targetDurationSeconds: Int = Tier1FreeCinemaProviders.ONE_CLICK_TEST_MOVIE_DURATION_SECONDS,
    val storyGenerated: Boolean = false,
    val storyDetail: String = "Not started",
    val screenplayGenerated: Boolean = false,
    val screenplayDetail: String = "Not started",
    val storyboardGenerated: Boolean = false,
    val storyboardDetail: String = "Not started",
    val imagesReady: Boolean = false,
    val imageSourceLabel: String = "None",
    val verifiedImagePaths: List<String> = emptyList(),
    val imagesDetail: String = "Not started",
    val voiceAudioCreated: Boolean = false,
    val voiceAudioPaths: List<String> = emptyList(),
    val voiceProviderUsed: String = "None",
    val voiceDetail: String = "Not started",
    val musicAndSfxVerified: Boolean = false,
    val musicTrackPaths: List<String> = emptyList(),
    val sfxTrackPaths: List<String> = emptyList(),
    val masterMixWavPath: String? = null,
    val musicSfxDetail: String = "Not started",
    val videoRenderMode: String = "NOT_STARTED",
    val videoRenderCompleted: Boolean = false,
    val renderDetail: String = "Not started",
    val mp4ExistsAndVerified: Boolean = false,
    val mp4FilePath: String? = null,
    val mp4FileSizeBytes: Long = 0L,
    val exoPlayerPlayableUri: String? = null,
    val galleryExported: Boolean = false,
    val galleryContentUri: String? = null,
    val galleryDetail: String = "Not exported",
    val mp4Verification: Mp4MediaVerificationReport? = null,
    val deviceCapabilities: DeviceMediaCapabilitySnapshot? = null,
    val blockers: List<String> = emptyList(),
    val generatedAt: Long = System.currentTimeMillis()
) {
    val passedChecksCount: Int
        get() = listOf(
            storyGenerated,
            storyboardGenerated,
            imagesReady,
            voiceAudioCreated,
            musicAndSfxVerified,
            videoRenderCompleted,
            mp4ExistsAndVerified,
            exoPlayerPlayableUri != null,
            galleryExported
        ).count { it }

    val totalChecksCount: Int = 9
}

data class Tier1ImageStageOutcome(
    val success: Boolean,
    val imageSourceLabel: String,
    val verifiedImagePaths: List<String>,
    val detailMessage: String,
    val blockerReason: String? = null
)

data class Tier1VoiceStageOutcome(
    val success: Boolean,
    val providerUsed: String,
    val verifiedAudioPaths: List<String>,
    val detailMessage: String,
    val blockerReason: String? = null
)

data class Tier1MusicSfxStageOutcome(
    val success: Boolean,
    val musicPaths: List<String>,
    val sfxPaths: List<String>,
    val masterMixWavPath: String?,
    val detailMessage: String,
    val blockerReason: String? = null
)

data class Tier1RenderStageOutcome(
    val success: Boolean,
    val renderMode: String,
    val verifiedMp4Path: String?,
    val mp4SizeBytes: Long,
    val galleryExported: Boolean,
    val galleryContentUri: String?,
    val galleryDetail: String,
    val detailMessage: String,
    val blockerReason: String? = null,
    val mp4Verification: Mp4MediaVerificationReport? = null,
    val deviceCapabilities: DeviceMediaCapabilitySnapshot? = null
)

/**
 * Injectable gateways allowing real production execution on Android devices and deterministic
 * unit/integration verification in Robolectric without fabricating fake media outputs.
 */
interface Tier1ImageStageGateway {
    suspend fun acquireSceneImages(
        job: Phase25ProductionJobEntity,
        scenes: List<Phase25SceneMatrixEntity>
    ): Tier1ImageStageOutcome
}

interface Tier1VoiceStageGateway {
    suspend fun synthesizeSceneVoices(
        job: Phase25ProductionJobEntity,
        scenes: List<Phase25SceneMatrixEntity>
    ): Tier1VoiceStageOutcome
}

interface Tier1MusicSfxMixGateway {
    suspend fun synthesizeMusic(
        job: Phase25ProductionJobEntity,
        scenes: List<Phase25SceneMatrixEntity>,
        targetTotalSeconds: Int
    ): Tier1MusicSfxStageOutcome

    suspend fun synthesizeSfxAndMasterMix(
        job: Phase25ProductionJobEntity,
        scenes: List<Phase25SceneMatrixEntity>,
        targetTotalSeconds: Int
    ): Tier1MusicSfxStageOutcome
}

interface Tier1CinemaRenderGateway {
    suspend fun renderAndExportMovie(
        job: Phase25ProductionJobEntity,
        scenes: List<Phase25SceneMatrixEntity>,
        verifiedImagePaths: List<String>,
        verifiedClipPaths: List<String>,
        masterAudioWavPath: String?,
        targetTotalSeconds: Int
    ): Tier1RenderStageOutcome
}

/**
 * Default Step 10 Image Gateway:
 * 1. Attempts real AI image generation via `GeminiImageProviderAdapter` (`gemini-nano-banana-2.1`).
 * 2. Only falls back to genuinely approved/existing local image files already stored in the
 *    project's Character Reference or Asset Vault (verified non-empty decodable images on disk).
 * 3. Never generates placeholder/fake AI images and never marks Step 10 succeeded without real files.
 */
class DefaultTier1ImageStageGateway(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val geminiImageAdapter: GeminiImageProviderAdapter = GeminiImageProviderAdapter()
) : Tier1ImageStageGateway {

    override suspend fun acquireSceneImages(
        job: Phase25ProductionJobEntity,
        scenes: List<Phase25SceneMatrixEntity>
    ): Tier1ImageStageOutcome = withContext(Dispatchers.IO) {
        val targetScenes = scenes.take(MAX_TIER1_SCENES)
        val generatedPaths = mutableListOf<String>()
        var cloudFailureReason: String? = null
        val now = System.currentTimeMillis()

        for (sc in targetScenes) {
            val prompt = buildString {
                append("${job.visualStyle} cinematic film still for '${job.movieTitle}', ")
                append("Scene ${sc.sceneNumber}: ${sc.sceneTitle}. ")
                append(sc.sceneDescription.take(220))
                if (sc.characterListCsv.isNotBlank()) {
                    append(". Characters: ${sc.characterListCsv}.")
                }
            }
            val result = geminiImageAdapter.generateImage(
                context = context,
                request = ImageGenerationRequest(
                    projectId = job.projectId,
                    sceneId = sc.sceneMatrixId,
                    prompt = prompt,
                    aspectRatio = job.aspectRatio.ifBlank { "16:9" },
                    resolution = "1K",
                    visualStyle = job.visualStyle,
                    sceneNumber = sc.sceneNumber,
                    shotNumber = 1
                ),
                customApiKey = null
            )
            when (result) {
                is ProviderGenerationResult.Success -> {
                    val file = RealDeviceMp4Verifier.resolveLocalFile(result.assetUri)
                    if (isVerifiedImageFile(file)) {
                        generatedPaths.add(file.absolutePath)
                        database.generatedAssetDao().insertAsset(
                            GeneratedAssetEntity(
                                assetId = "t1_img_${job.jobId}_s${sc.sceneNumber}",
                                projectId = job.projectId,
                                sceneId = sc.sceneMatrixId,
                                sceneNumber = sc.sceneNumber,
                                shotNumber = 1,
                                title = "${job.movieTitle} — Scene ${sc.sceneNumber} Keyframe",
                                mediaType = "IMAGE",
                                assetUri = file.absolutePath,
                                thumbnailUri = result.thumbnailUri ?: file.absolutePath,
                                providerName = geminiImageAdapter.provider.name,
                                prompt = prompt,
                                aspectRatio = job.aspectRatio.ifBlank { "16:9" },
                                resolution = "1K",
                                durationSeconds = null,
                                createdAt = now,
                                isApproved = true,
                                fileSizeBytes = file.length()
                            )
                        )
                    } else {
                        cloudFailureReason = "Generated image file failed verification for Scene ${sc.sceneNumber}."
                    }
                }
                is ProviderGenerationResult.AsyncQueued -> {
                    cloudFailureReason = "Image provider queued async job (${result.remoteJobId}); synchronous image not returned."
                    break
                }
                is ProviderGenerationResult.Error -> {
                    cloudFailureReason = result.errorMessage
                    break // Avoid redundant failing cloud calls once Firebase/Blaze reports unavailable
                }
            }
        }

        if (generatedPaths.isNotEmpty()) {
            return@withContext Tier1ImageStageOutcome(
                success = true,
                imageSourceLabel = "Firebase AI Logic (gemini-nano-banana-2.1)",
                verifiedImagePaths = generatedPaths,
                detailMessage = "Generated & verified ${generatedPaths.size} scene keyframe image(s) via Gemini Image Adapter."
            )
        }

        // Legitimate fallback ONLY when real approved local images exist in Asset Vault or Character References
        val approvedLocalImages = collectVerifiedApprovedProjectImages(database, job.projectId)
        if (approvedLocalImages.isNotEmpty()) {
            return@withContext Tier1ImageStageOutcome(
                success = true,
                imageSourceLabel = "Approved Local Project Images (Fallback)",
                verifiedImagePaths = approvedLocalImages,
                detailMessage = "Gemini image generation unavailable (${cloudFailureReason ?: "requires Blaze/network"}); " +
                    "selected ${approvedLocalImages.size} verified approved local image(s) from Asset Vault / Character References."
            )
        }

        val blocker = "Step 10 Image Generation blocked: Gemini Image Adapter failed " +
            "(${cloudFailureReason ?: "Firebase Blaze plan / network required for gemini-nano-banana-2.1"}) " +
            "and 0 verified approved local images exist in Asset Vault or Character References. " +
            "Attach approved reference images via Photo Picker or enable Firebase Blaze image generation."
        Tier1ImageStageOutcome(
            success = false,
            imageSourceLabel = "Unavailable",
            verifiedImagePaths = emptyList(),
            detailMessage = blocker,
            blockerReason = blocker
        )
    }

    companion object {
        const val MAX_TIER1_SCENES = 5

        fun isVerifiedImageFile(file: File): Boolean {
            if (!file.exists() || file.length() < 64L) return false
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            if (opts.outWidth > 0 && opts.outHeight > 0) return true
            // Fallback magic-byte check for PNG/JPEG/WEBP on headless JVM where BitmapFactory may be stubbed
            val header = ByteArray(12)
            val read = runCatching { file.inputStream().use { it.read(header) } }.getOrDefault(0)
            if (read < 8) return false
            val isPng = header[0] == 0x89.toByte() && header[1] == 0x50.toByte() &&
                header[2] == 0x4E.toByte() && header[3] == 0x47.toByte()
            val isJpeg = header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()
            val isWebp = read >= 12 &&
                header[0] == 'R'.code.toByte() && header[1] == 'I'.code.toByte() &&
                header[8] == 'W'.code.toByte() && header[9] == 'E'.code.toByte()
            return isPng || isJpeg || isWebp
        }

        suspend fun collectVerifiedApprovedProjectImages(
            database: CinemaAppDatabase,
            projectId: String
        ): List<String> {
            val found = linkedSetOf<String>()
            val assets = runCatching { database.generatedAssetDao().getAssetsByProject(projectId).first() }
                .getOrDefault(emptyList())
            assets.filter { it.mediaType.equals("IMAGE", ignoreCase = true) }
                .forEach { asset ->
                    val f = RealDeviceMp4Verifier.resolveLocalFile(asset.assetUri)
                    if (isVerifiedImageFile(f)) found.add(f.absolutePath)
                }
            val charRefs = runCatching { database.characterReferenceAssetDao().getReferencesForProject(projectId) }
                .getOrDefault(emptyList())
            charRefs.forEach { ref ->
                val f = RealDeviceMp4Verifier.resolveLocalFile(ref.imageUri)
                if (isVerifiedImageFile(f)) found.add(f.absolutePath)
            }
            return found.toList()
        }
    }
}

/**
 * Default Step 12 Voice Gateway:
 * Calls `GoogleFirebaseAiAudioAdapter.synthesizeSpeechToVerifiedWavFile(...)` (real Gemini TTS
 * `gemini-3.1-flash-tts-preview` with `AndroidPlatformTtsSynthesizer` fallback), verifies WAV
 * containers via `AudioContainerValidator`, and persists assets in Room & Asset Vault.
 */
class DefaultTier1VoiceStageGateway(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val audioAdapter: GoogleFirebaseAiAudioAdapter = GoogleFirebaseAiAudioAdapter(context)
) : Tier1VoiceStageGateway {

    override suspend fun synthesizeSceneVoices(
        job: Phase25ProductionJobEntity,
        scenes: List<Phase25SceneMatrixEntity>
    ): Tier1VoiceStageOutcome = withContext(Dispatchers.IO) {
        val outDir = File(context.filesDir, "tier1_audio/${job.projectId}/voice").apply { mkdirs() }
        val audioLang = when {
            job.language.contains("Hindi", ignoreCase = true) -> AudioLanguage.HINDI
            job.language.contains("Odia", ignoreCase = true) -> AudioLanguage.ODIA
            else -> AudioLanguage.ENGLISH
        }
        val voicePaths = mutableListOf<String>()
        var lastProvider = "None"
        val failures = mutableListOf<String>()
        val now = System.currentTimeMillis()

        val targetScenes = scenes.take(DefaultTier1ImageStageGateway.MAX_TIER1_SCENES)
        for ((index, sc) in targetScenes.withIndex()) {
            val lineText = sc.dialogueSummary.trim().ifBlank {
                "${sc.sceneTitle}. ${sc.sceneDescription.take(120)}"
            }
            val speaker = sc.characterListCsv.substringBefore(",").trim().ifBlank { "Lead" }
            val outFile = File(outDir, "voice_${job.jobId}_s${sc.sceneNumber}.wav")
            val result = audioAdapter.synthesizeSpeechToVerifiedWavFile(
                text = lineText,
                language = audioLang,
                emotion = VoiceEmotion.POWERFUL,
                archetype = if (sc.sceneNumber == 1) VoiceCharacterArchetype.HERO else VoiceCharacterArchetype.SUPPORTING,
                voiceId = "",
                speakingSpeed = 1.0f,
                pitch = 1.0f,
                outputFile = outFile
            )
            if (result.success && !result.outputFilePath.isNullOrBlank()) {
                val verifiedFile = File(result.outputFilePath)
                val validation = AudioContainerValidator.inspectFile(verifiedFile)
                if (validation.isValidAudioContainer) {
                    voicePaths.add(verifiedFile.absolutePath)
                    lastProvider = result.providerId
                    val estimatedDur = estimateWavDurationMs(verifiedFile)
                    database.phase24DialogueMappingDao().upsertMapping(
                        CharacterDialogueMappingEntity(
                            mappingId = "t1_dlg_${job.jobId}_s${sc.sceneNumber}",
                            projectId = job.projectId,
                            sceneNumber = sc.sceneNumber,
                            speakingOrder = index + 1,
                            characterId = "t1_char_${job.projectId}_$index",
                            characterName = speaker,
                            voiceProfileId = "t1_vp_${job.projectId}",
                            voiceProfileVersion = 1,
                            language = audioLang.name,
                            emotion = VoiceEmotion.POWERFUL.name,
                            dialogueText = lineText,
                            deliveryNotes = result.statusMessage,
                            startOffsetMs = index * 5_000L,
                            durationMs = estimatedDur,
                            audioFilePath = verifiedFile.absolutePath,
                            audioProviderId = result.providerId,
                            audioStatus = if (result.fallbackUsed) "LOCAL_TTS_READY" else "CLOUD_VERIFIED",
                            isApproved = true
                        )
                    )
                    database.generatedAssetDao().insertAsset(
                        GeneratedAssetEntity(
                            assetId = "t1_voice_${job.jobId}_s${sc.sceneNumber}",
                            projectId = job.projectId,
                            sceneId = sc.sceneMatrixId,
                            sceneNumber = sc.sceneNumber,
                            shotNumber = 1,
                            title = "${job.movieTitle} — Scene ${sc.sceneNumber} Voice ($speaker)",
                            mediaType = "AUDIO_VOICE",
                            assetUri = verifiedFile.absolutePath,
                            thumbnailUri = null,
                            providerName = result.providerId,
                            prompt = lineText,
                            aspectRatio = "AUDIO",
                            resolution = validation.formatLabel,
                            durationSeconds = (estimateWavDurationMs(verifiedFile) / 1000L).toInt().coerceAtLeast(1),
                            createdAt = now,
                            isApproved = true,
                            fileSizeBytes = verifiedFile.length()
                        )
                    )
                } else {
                    failures.add("Scene ${sc.sceneNumber} voice failed WAV validation: ${validation.detail}")
                }
            } else {
                failures.add("Scene ${sc.sceneNumber}: ${result.statusMessage}")
            }
        }

        if (voicePaths.isNotEmpty()) {
            Tier1VoiceStageOutcome(
                success = true,
                providerUsed = lastProvider,
                verifiedAudioPaths = voicePaths,
                detailMessage = "Synthesized & verified ${voicePaths.size} speech WAV asset(s) via $lastProvider and saved to Asset Vault."
            )
        } else {
            val blocker = failures.firstOrNull()
                ?: "No speech audio could be synthesized (Gemini TTS and Android TextToSpeech unavailable)."
            Tier1VoiceStageOutcome(
                success = false,
                providerUsed = "Unavailable",
                verifiedAudioPaths = emptyList(),
                detailMessage = blocker,
                blockerReason = blocker
            )
        }
    }

    private fun estimateWavDurationMs(wavFile: File): Long {
        val dataBytes = (wavFile.length() - 44L).coerceAtLeast(0L)
        return ((dataBytes * 1000L) / 48_000L).coerceAtLeast(1_500L)
    }
}

/**
 * Default Step 14 & 15 Music, SFX & Master DSP Mix Gateway:
 * Connects Voice, Music, and SFX outputs directly to `AudioDspAndExportService`,
 * verifies every generated WAV via `AudioContainerValidator`, and saves to Room + Asset Vault.
 */
class DefaultTier1MusicSfxMixGateway(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val dspService: AudioDspAndExportService = AudioDspAndExportService(context)
) : Tier1MusicSfxMixGateway {

    override suspend fun synthesizeMusic(
        job: Phase25ProductionJobEntity,
        scenes: List<Phase25SceneMatrixEntity>,
        targetTotalSeconds: Int
    ): Tier1MusicSfxStageOutcome = withContext(Dispatchers.IO) {
        val preset = mapGenreToMusicPreset(job.genre)
        val cat = mapGenreToPhase24MusicCategory(job.genre)
        val durationMs = (targetTotalSeconds.coerceIn(5, 45) * 1000L)
        val musicFile = dspService.synthesizeMusicalCompositionWav(
            projectId = job.projectId,
            fileName = "t1_bgm_${job.jobId}.wav",
            category = preset,
            tempoBpm = preset.baseTempoBpm,
            durationMs = durationMs,
            intensity = 0.72f,
            culturalInfluence = job.language
        )
        val validation = AudioContainerValidator.inspectFile(musicFile)
        if (!validation.isValidAudioContainer) {
            val err = "Local DSP music WAV failed verification: ${validation.detail}"
            return@withContext Tier1MusicSfxStageOutcome(
                success = false,
                musicPaths = emptyList(),
                sfxPaths = emptyList(),
                masterMixWavPath = null,
                detailMessage = err,
                blockerReason = err
            )
        }
        val now = System.currentTimeMillis()
        val firstSceneNum = scenes.firstOrNull()?.sceneNumber ?: 1
        database.phase24MusicPlanDao().upsertPlan(
            SceneMusicPlanEntity(
                planId = "t1_mus_${job.jobId}",
                projectId = job.projectId,
                sceneNumber = firstSceneNum,
                title = "${job.movieTitle} — Tier 1 Original Cinema Score",
                category = cat.name,
                durationSeconds = targetTotalSeconds.coerceIn(5, 45),
                intensity = 0.72f,
                tempoBpm = preset.baseTempoBpm,
                moodPrompt = "${job.genre} ${job.visualStyle} local DSP score",
                instrumentationNotes = preset.defaultInstruments,
                providerId = Tier1FreeCinemaProviders.MUSIC_FREE_LOCAL_DSP,
                status = "COMPLETED_VERIFIED",
                audioFilePath = musicFile.absolutePath,
                licenseAttribution = "Original On-Device PCM16 DSP Synthesis (Royalty-Free)",
                isApproved = true
            )
        )
        database.generatedAssetDao().insertAsset(
            GeneratedAssetEntity(
                assetId = "t1_music_${job.jobId}",
                projectId = job.projectId,
                sceneId = null,
                sceneNumber = firstSceneNum,
                shotNumber = null,
                title = "${job.movieTitle} — Original BGM Score (WAV)",
                mediaType = "AUDIO_MUSIC",
                assetUri = musicFile.absolutePath,
                thumbnailUri = null,
                providerName = "AudioDspAndExportService (Local PCM16)",
                prompt = "${preset.label} ${preset.baseTempoBpm} BPM",
                aspectRatio = "AUDIO",
                resolution = validation.formatLabel,
                durationSeconds = targetTotalSeconds,
                createdAt = now,
                isApproved = true,
                fileSizeBytes = musicFile.length()
            )
        )
        Tier1MusicSfxStageOutcome(
            success = true,
            musicPaths = listOf(musicFile.absolutePath),
            sfxPaths = emptyList(),
            masterMixWavPath = null,
            detailMessage = "Synthesized & verified ${targetTotalSeconds}s cinema music WAV (${musicFile.length()} bytes) in Asset Vault."
        )
    }

    override suspend fun synthesizeSfxAndMasterMix(
        job: Phase25ProductionJobEntity,
        scenes: List<Phase25SceneMatrixEntity>,
        targetTotalSeconds: Int
    ): Tier1MusicSfxStageOutcome = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val sfxPaths = mutableListOf<String>()
        val firstSceneNum = scenes.firstOrNull()?.sceneNumber ?: 1

        // 1. Synthesize real cinema ambience & transition SFX WAVs via AudioDspAndExportService
        val ambienceFile = dspService.synthesizeSfxOrAmbienceWav(
            projectId = job.projectId,
            fileName = "t1_amb_${job.jobId}.wav",
            soundKind = "wind cinema ambience",
            durationMs = (targetTotalSeconds.coerceIn(4, 20) * 1000L),
            intensity = 0.45f
        )
        val impactFile = dspService.synthesizeSfxOrAmbienceWav(
            projectId = job.projectId,
            fileName = "t1_sfx_${job.jobId}.wav",
            soundKind = "cinematic impact boom transition",
            durationMs = 2_500L,
            intensity = 0.78f
        )

        listOf(
            Triple(ambienceFile, "Cinema Ambience Bed", true),
            Triple(impactFile, "Cinematic Scene Impact", false)
        ).forEachIndexed { idx, (file, title, isAmb) ->
            val validation = AudioContainerValidator.inspectFile(file)
            if (validation.isValidAudioContainer) {
                sfxPaths.add(file.absolutePath)
                database.phase24SoundDesignCueDao().upsertCue(
                    SoundDesignCueEntity(
                        cueId = "t1_sfx_${job.jobId}_$idx",
                        projectId = job.projectId,
                        sceneNumber = firstSceneNum,
                        category = if (isAmb) SoundEffectCategory.ENVIRONMENT.name else SoundEffectCategory.EXPLOSIONS.name,
                        title = title,
                        isAmbience = isAmb,
                        placementStartMs = if (isAmb) 0L else 1_200L,
                        durationMs = if (isAmb) (targetTotalSeconds.coerceIn(4, 20) * 1000L) else 2_500L,
                        volume = if (isAmb) 0.40f else 0.70f,
                        isMuted = false,
                        importedAudioPath = file.absolutePath,
                        licenseAttribution = "Original On-Device PCM16 DSP SFX",
                        verifiedAudioFormat = validation.formatLabel
                    )
                )
                database.generatedAssetDao().insertAsset(
                    GeneratedAssetEntity(
                        assetId = "t1_sfx_asset_${job.jobId}_$idx",
                        projectId = job.projectId,
                        sceneId = null,
                        sceneNumber = firstSceneNum,
                        shotNumber = null,
                        title = "${job.movieTitle} — $title (WAV)",
                        mediaType = "AUDIO_SFX",
                        assetUri = file.absolutePath,
                        thumbnailUri = null,
                        providerName = "AudioDspAndExportService (Local PCM16)",
                        prompt = title,
                        aspectRatio = "AUDIO",
                        resolution = validation.formatLabel,
                        durationSeconds = if (isAmb) targetTotalSeconds.coerceIn(4, 20) else 3,
                        createdAt = now,
                        isApproved = true,
                        fileSizeBytes = file.length()
                    )
                )
            }
        }

        // 2. Collect ALL verified Voice + Music + SFX stems and mix into a master stereo WAV
        val voiceMappings = database.phase24DialogueMappingDao().getMappings(job.projectId)
            .filter { !it.audioFilePath.isNullOrBlank() && AudioContainerValidator.inspectFile(File(it.audioFilePath)).isValidAudioContainer }
        val musicPlans = database.phase24MusicPlanDao().getPlans(job.projectId)
            .filter { !it.audioFilePath.isNullOrBlank() && AudioContainerValidator.inspectFile(File(it.audioFilePath)).isValidAudioContainer }

        val timelineClips = mutableListOf<AudioTimelineClipEntity>()
        val perSceneOffsetMs = if (voiceMappings.isNotEmpty()) {
            (targetTotalSeconds * 1000L) / voiceMappings.size.coerceAtLeast(1)
        } else {
            0L
        }
        voiceMappings.forEachIndexed { idx, dlg ->
            val path = dlg.audioFilePath ?: return@forEachIndexed
            val dur = dlg.durationMs.coerceAtLeast(2_000L)
            timelineClips.add(
                AudioTimelineClipEntity(
                    clipId = "t1_mix_v_${job.jobId}_$idx",
                    projectId = job.projectId,
                    sceneNumber = dlg.sceneNumber,
                    trackType = "DIALOGUE",
                    assetId = dlg.mappingId,
                    title = "Dialogue Scene ${dlg.sceneNumber}",
                    filePath = path,
                    language = job.language,
                    startOffsetMs = idx * perSceneOffsetMs,
                    durationMs = dur,
                    trimStartMs = 0L,
                    trimEndMs = dur,
                    volume = 1.0f,
                    fadeInMs = 80L,
                    fadeOutMs = 150L
                )
            )
        }
        musicPlans.forEachIndexed { idx, plan ->
            val path = plan.audioFilePath ?: return@forEachIndexed
            val dur = (plan.durationSeconds.coerceIn(5, 45) * 1000L)
            timelineClips.add(
                AudioTimelineClipEntity(
                    clipId = "t1_mix_m_${job.jobId}_$idx",
                    projectId = job.projectId,
                    sceneNumber = plan.sceneNumber,
                    trackType = "BACKGROUND_MUSIC",
                    assetId = plan.planId,
                    title = plan.title,
                    filePath = path,
                    language = job.language,
                    startOffsetMs = 0L,
                    durationMs = dur,
                    trimStartMs = 0L,
                    trimEndMs = dur,
                    volume = if (voiceMappings.isNotEmpty()) 0.38f else 0.75f,
                    fadeInMs = 400L,
                    fadeOutMs = 800L
                )
            )
        }
        sfxPaths.forEachIndexed { idx, path ->
            val dur = if (idx == 0) (targetTotalSeconds.coerceIn(4, 20) * 1000L) else 2_500L
            timelineClips.add(
                AudioTimelineClipEntity(
                    clipId = "t1_mix_s_${job.jobId}_$idx",
                    projectId = job.projectId,
                    sceneNumber = firstSceneNum,
                    trackType = if (idx == 0) "ENVIRONMENTAL_AMBIENCE" else "SOUND_EFFECTS",
                    assetId = "t1_sfx_${job.jobId}_$idx",
                    title = if (idx == 0) "Cinema Ambience" else "Scene Impact",
                    filePath = path,
                    language = job.language,
                    startOffsetMs = if (idx == 0) 0L else 1_200L,
                    durationMs = dur,
                    trimStartMs = 0L,
                    trimEndMs = dur,
                    volume = if (idx == 0) 0.30f else 0.65f,
                    fadeInMs = 150L,
                    fadeOutMs = 300L
                )
            )
        }

        val mixResult = dspService.mixTimelineClipsToStereoWav(
            projectId = job.projectId,
            outputFileName = "t1_master_mix_${job.jobId}.wav",
            clips = timelineClips,
            includeLimiterSafeguard = true
        )
        val masterWavPath = mixResult.getOrNull()?.outputFile?.takeIf {
            AudioContainerValidator.inspectFile(it).isValidAudioContainer
        }?.absolutePath

        if (masterWavPath != null) {
            val masterFile = File(masterWavPath)
            database.generatedAssetDao().insertAsset(
                GeneratedAssetEntity(
                    assetId = "t1_master_audio_${job.jobId}",
                    projectId = job.projectId,
                    sceneId = null,
                    sceneNumber = 0,
                    shotNumber = null,
                    title = "${job.movieTitle} — Master Stereo Audio Mix (WAV)",
                    mediaType = "AUDIO_MASTER_MIX",
                    assetUri = masterWavPath,
                    thumbnailUri = null,
                    providerName = "AudioDspAndExportService (Stereo PCM16 Mix)",
                    prompt = "Mixed ${voiceMappings.size} voice + ${musicPlans.size} music + ${sfxPaths.size} SFX tracks",
                    aspectRatio = "AUDIO",
                    resolution = "WAV Stereo 44.1kHz",
                    durationSeconds = (mixResult.getOrNull()?.durationMs?.div(1000L)?.toInt() ?: targetTotalSeconds),
                    createdAt = now,
                    isApproved = true,
                    fileSizeBytes = masterFile.length()
                )
            )
        }

        val musicPaths = musicPlans.mapNotNull { it.audioFilePath }
        val ok = sfxPaths.isNotEmpty() && masterWavPath != null
        Tier1MusicSfxStageOutcome(
            success = ok,
            musicPaths = musicPaths,
            sfxPaths = sfxPaths,
            masterMixWavPath = masterWavPath,
            detailMessage = if (ok) {
                "Verified ${musicPaths.size} music WAV, ${sfxPaths.size} SFX WAV, and master stereo DSP mix (${File(masterWavPath!!).length()} bytes) in Asset Vault."
            } else {
                "Audio DSP mix failed: ${mixResult.exceptionOrNull()?.message ?: "Unable to verify master stereo WAV"}."
            },
            blockerReason = if (ok) null else (mixResult.exceptionOrNull()?.message ?: "Master audio mix verification failed.")
        )
    }

    companion object {
        fun mapGenreToMusicPreset(genre: String): MusicCategoryPreset {
            val g = genre.lowercase()
            return when {
                g.contains("action") -> MusicCategoryPreset.ACTION_BGM
                g.contains("thriller") || g.contains("crime") -> MusicCategoryPreset.THRILLER
                g.contains("horror") -> MusicCategoryPreset.HORROR
                g.contains("roman") -> MusicCategoryPreset.ROMANTIC
                g.contains("family") || g.contains("sad") -> MusicCategoryPreset.SAD_EMOTIONAL
                g.contains("myth") || g.contains("hist") || g.contains("sci") -> MusicCategoryPreset.HERO_INTRO
                else -> MusicCategoryPreset.VICTORY
            }
        }

        fun mapGenreToPhase24MusicCategory(genre: String): CinematicMusicCategory {
            val g = genre.lowercase()
            return when {
                g.contains("action") -> CinematicMusicCategory.ACTION
                g.contains("thriller") || g.contains("crime") -> CinematicMusicCategory.THRILLER
                g.contains("horror") -> CinematicMusicCategory.HORROR
                g.contains("roman") -> CinematicMusicCategory.ROMANCE
                g.contains("family") || g.contains("emotional") -> CinematicMusicCategory.EMOTIONAL
                else -> CinematicMusicCategory.PATRIOTIC
            }
        }
    }
}

/**
 * Default Step 19 Cinema Render & Gallery Export Gateway:
 * - Connects Step 19 directly to `Media3MovieComposer` and `VideoExportService`.
 * - Mode A (`MULTI_CLIP_MEDIA3_MERGE`): Merges multiple verified scene MP4 clips via Media3 `Transformer` + master WAV audio.
 * - Mode B (`KEN_BURNS_IMAGE_MOTION`): Encodes verified scene images with Ken Burns pan/zoom via `VideoExportService.exportSequence(...)`
 *   and muxes/syncs the real mixed stereo WAV audio via `Media3MovieComposer`.
 * - Verifies final H.264/AAC MP4 (`ftyp` + `moov`) via `Media3MovieComposer.verifyGeneratedMp4File(...)`.
 * - Saves verified MP4 to Android Gallery (`Movies/BikashAIStudio`) via `AndroidGalleryMediaStoreExporter`.
 * - Never fabricates dummy MP4s on encoder or runtime failure.
 */
@UnstableApi
class DefaultTier1CinemaRenderGateway(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val movieComposer: MovieCompositionExecutor = Media3MovieComposer(context, database),
    private val videoExportService: VideoExportService = VideoExportService(context, database),
    private val galleryExporter: GalleryExporter = AndroidGalleryMediaStoreExporter(context)
) : Tier1CinemaRenderGateway {

    override suspend fun renderAndExportMovie(
        job: Phase25ProductionJobEntity,
        scenes: List<Phase25SceneMatrixEntity>,
        verifiedImagePaths: List<String>,
        verifiedClipPaths: List<String>,
        masterAudioWavPath: String?,
        targetTotalSeconds: Int
    ): Tier1RenderStageOutcome = withContext(Dispatchers.IO) {
        val outputDir = File(context.filesDir, "tier1_exports/${job.projectId}").apply { mkdirs() }
        val safeBaseName = job.movieTitle
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .ifBlank { "Bikash_Test_Movie" }
            .take(40)
        val finalMp4Name = "${safeBaseName}_${job.jobId.takeLast(6)}.mp4"
        val resolution = ExportResolution.HD_720P

        val hasVerifiedAudio = !masterAudioWavPath.isNullOrBlank() &&
            AudioContainerValidator.inspectFile(File(masterAudioWavPath)).isValidAudioContainer

        val compositionResult: CompositionExecutionResult
        val renderMode: String

        if (verifiedClipPaths.isNotEmpty()) {
            // Mode A: Merge multiple actual verified video clips via Media3 Transformer
            renderMode = "MULTI_CLIP_MEDIA3_MERGE"
            val clips = verifiedClipPaths.mapIndexed { idx, path ->
                SceneVideoClip(
                    sceneNumber = idx + 1,
                    title = scenes.getOrNull(idx)?.sceneTitle ?: "Scene ${idx + 1}",
                    sourceUriOrPath = path,
                    isFromProjectScene = true
                )
            }
            val request = SupremeExportRequest(
                projectId = job.projectId,
                projectTitle = job.movieTitle,
                outputFileName = finalMp4Name,
                resolution = resolution,
                fps = job.targetFps.coerceIn(24, 30),
                sceneClips = clips,
                hindiDialogueSync = AudioSyncConfig(
                    trackUriOrPath = if (hasVerifiedAudio) masterAudioWavPath else null,
                    trackLabel = "Tier 1 Master Stereo Mix",
                    languageCode = "hi-IN",
                    volume = 1.0f,
                    enabled = hasVerifiedAudio
                ),
                bgmSync = AudioSyncConfig(enabled = false)
            )
            compositionResult = movieComposer.executeExport(request, outputDir) {}
        } else if (verifiedImagePaths.isNotEmpty()) {
            // Mode B: Image-based cinematic scenes using smooth Ken Burns motion + Media3 audio sync
            renderMode = "KEN_BURNS_IMAGE_MOTION"
            val perImageMs = ((targetTotalSeconds.coerceIn(6, 60) * 1000L) / verifiedImagePaths.size.coerceAtLeast(1))
                .coerceAtLeast(2_500L)
            val kenBurnsTempFile = File(outputDir, "kb_video_${job.jobId.takeLast(6)}.mp4")
            val kbResult = videoExportService.exportSequence(
                filePaths = verifiedImagePaths,
                durationsMs = List(verifiedImagePaths.size) { perImageMs },
                outputFile = kenBurnsTempFile,
                width = resolution.width,
                height = resolution.height,
                fps = job.targetFps.coerceIn(24, 30),
                bitRate = resolution.defaultBitrateBps,
                allowPlaceholderFallback = false
            )
            compositionResult = if (kbResult.isFailure) {
                CompositionExecutionResult.Failure(
                    errorCode = "KEN_BURNS_ENCODE_FAILED",
                    message = kbResult.exceptionOrNull()?.message
                        ?: "Hardware H.264/AVC MediaCodec encoder unavailable for Ken Burns sequence export."
                )
            } else {
                val renderedKbFile = kbResult.getOrThrow()
                if (!hasVerifiedAudio) {
                    val verificationError = Media3MovieComposer.verifyGeneratedMp4File(renderedKbFile)
                    if (verificationError != null) {
                        CompositionExecutionResult.Failure("MP4_VERIFICATION_FAILED", verificationError)
                    } else {
                        CompositionExecutionResult.Success(
                            outputFile = renderedKbFile,
                            fileSizeBytes = renderedKbFile.length(),
                            durationMs = perImageMs * verifiedImagePaths.size,
                            engineUsed = "VideoExportService (Ken Burns H.264)"
                        )
                    }
                } else {
                    // Sync the real mixed stereo WAV audio into the Ken Burns MP4 via Media3MovieComposer
                    val muxRequest = SupremeExportRequest(
                        projectId = job.projectId,
                        projectTitle = job.movieTitle,
                        outputFileName = finalMp4Name,
                        resolution = resolution,
                        fps = job.targetFps.coerceIn(24, 30),
                        sceneClips = listOf(
                            SceneVideoClip(
                                sceneNumber = 1,
                                title = "${job.movieTitle} (Ken Burns Sequence)",
                                sourceUriOrPath = renderedKbFile.absolutePath,
                                durationMs = perImageMs * verifiedImagePaths.size,
                                isFromProjectScene = true
                            )
                        ),
                        hindiDialogueSync = AudioSyncConfig(
                            trackUriOrPath = masterAudioWavPath,
                            trackLabel = "Tier 1 Master Stereo Mix",
                            languageCode = "hi-IN",
                            volume = 1.0f,
                            enabled = true
                        ),
                        bgmSync = AudioSyncConfig(enabled = false)
                    )
                    movieComposer.executeExport(muxRequest, outputDir) {}
                }
            }
        } else {
            val err = "Step 19 Cinema Rendering blocked: 0 verified scene MP4 clips and 0 verified scene images available. Dummy MP4 creation is prohibited."
            return@withContext Tier1RenderStageOutcome(
                success = false,
                renderMode = "BLOCKED",
                verifiedMp4Path = null,
                mp4SizeBytes = 0L,
                galleryExported = false,
                galleryContentUri = null,
                galleryDetail = "Not exported (no verified video/image inputs).",
                detailMessage = err,
                blockerReason = err
            )
        }

        val deviceCaps = RealDeviceMp4Verifier.inspectDeviceCapabilities(context)
        when (compositionResult) {
            is CompositionExecutionResult.Success -> {
                val mp4Inspect = RealDeviceMp4Verifier.inspectRenderedMp4(
                    mp4File = compositionResult.outputFile,
                    audioExpected = hasVerifiedAudio
                )
                if (!mp4Inspect.containerValid) {
                    val verifyErr = mp4Inspect.containerError ?: "MP4 failed ftyp/moov verification."
                    return@withContext Tier1RenderStageOutcome(
                        success = false,
                        renderMode = renderMode,
                        verifiedMp4Path = null,
                        mp4SizeBytes = 0L,
                        galleryExported = false,
                        galleryContentUri = null,
                        galleryDetail = "Not exported (MP4 failed ftyp/moov verification).",
                        detailMessage = "MP4 verification failed: $verifyErr",
                        blockerReason = verifyErr,
                        mp4Verification = mp4Inspect,
                        deviceCapabilities = deviceCaps
                    )
                }

                // Export verified MP4 to Android Gallery via Scoped Storage MediaStore (zero broad permissions)
                val galleryResult = galleryExporter.saveMp4ToGallery(
                    sourceMp4File = compositionResult.outputFile,
                    displayName = finalMp4Name
                )
                val (galleryOk, galleryUri, galleryMsg) = when (galleryResult) {
                    is GallerySaveResult.Saved -> Triple(
                        true,
                        galleryResult.contentUri,
                        "Saved to Android Gallery (${galleryResult.relativeLocation}): ${galleryResult.displayName}"
                    )
                    is GallerySaveResult.PermissionRequired -> Triple(
                        false,
                        null,
                        galleryResult.message
                    )
                    is GallerySaveResult.Failed -> Triple(
                        false,
                        null,
                        "Gallery export unavailable: ${galleryResult.message}"
                    )
                }

                val now = System.currentTimeMillis()
                database.masterRenderJobDao().upsert(
                    MasterRenderJobEntity(
                        jobId = "t1_rnd_${job.jobId.takeLast(8)}",
                        projectId = job.projectId,
                        movieTitle = job.movieTitle,
                        requestedResolution = resolution.displayLabel,
                        actualResolution = if (mp4Inspect.videoWidth > 0 && mp4Inspect.videoHeight > 0) {
                            "${mp4Inspect.videoWidth}x${mp4Inspect.videoHeight}"
                        } else {
                            resolution.displayLabel
                        },
                        fps = job.targetFps.coerceIn(24, 30),
                        subtitleLanguage = job.language,
                        outputFileName = compositionResult.outputFile.name,
                        outputFilePath = compositionResult.outputFile.absolutePath,
                        sharedMediaUri = galleryUri.orEmpty(),
                        status = "COMPLETED",
                        errorMessage = ""
                    )
                )
                database.generatedAssetDao().insertAsset(
                    GeneratedAssetEntity(
                        assetId = "t1_mp4_${job.jobId}",
                        projectId = job.projectId,
                        sceneId = null,
                        sceneNumber = 0,
                        shotNumber = null,
                        title = "${job.movieTitle} — Final Playable MP4 ($renderMode)",
                        mediaType = "VIDEO",
                        assetUri = compositionResult.outputFile.absolutePath,
                        thumbnailUri = verifiedImagePaths.firstOrNull(),
                        providerName = compositionResult.engineUsed,
                        prompt = "$renderMode (${targetTotalSeconds}s, H.264/AAC)",
                        aspectRatio = job.aspectRatio.ifBlank { "16:9" },
                        resolution = resolution.displayLabel,
                        durationSeconds = ((mp4Inspect.durationMs.takeIf { it > 0L } ?: compositionResult.durationMs) / 1000L)
                            .toInt().coerceAtLeast(1),
                        createdAt = now,
                        isApproved = true,
                        fileSizeBytes = compositionResult.fileSizeBytes
                    )
                )

                Tier1RenderStageOutcome(
                    success = true,
                    renderMode = renderMode,
                    verifiedMp4Path = compositionResult.outputFile.absolutePath,
                    mp4SizeBytes = compositionResult.fileSizeBytes,
                    galleryExported = galleryOk,
                    galleryContentUri = galleryUri,
                    galleryDetail = galleryMsg,
                    detailMessage = "Verified MP4 rendered via ${compositionResult.engineUsed}. " +
                        "${mp4Inspect.inspectionDetail}. $galleryMsg",
                    mp4Verification = mp4Inspect,
                    deviceCapabilities = deviceCaps
                )
            }
            is CompositionExecutionResult.Cancelled -> {
                Tier1RenderStageOutcome(
                    success = false,
                    renderMode = renderMode,
                    verifiedMp4Path = null,
                    mp4SizeBytes = 0L,
                    galleryExported = false,
                    galleryContentUri = null,
                    galleryDetail = "Cancelled before Gallery export.",
                    detailMessage = "Rendering cancelled: ${compositionResult.reason}",
                    blockerReason = compositionResult.reason,
                    deviceCapabilities = deviceCaps
                )
            }
            is CompositionExecutionResult.Failure -> {
                val msg = "${compositionResult.errorCode}: ${compositionResult.message}"
                database.masterRenderJobDao().upsert(
                    MasterRenderJobEntity(
                        jobId = "t1_rnd_${job.jobId.takeLast(8)}",
                        projectId = job.projectId,
                        movieTitle = job.movieTitle,
                        requestedResolution = resolution.displayLabel,
                        actualResolution = resolution.displayLabel,
                        fps = job.targetFps.coerceIn(24, 30),
                        subtitleLanguage = job.language,
                        outputFileName = finalMp4Name,
                        outputFilePath = "",
                        status = "FAILED",
                        errorMessage = msg
                    )
                )
                Tier1RenderStageOutcome(
                    success = false,
                    renderMode = renderMode,
                    verifiedMp4Path = null,
                    mp4SizeBytes = 0L,
                    galleryExported = false,
                    galleryContentUri = null,
                    galleryDetail = "Not exported (render failed).",
                    detailMessage = msg,
                    blockerReason = msg,
                    deviceCapabilities = deviceCaps
                )
            }
        }
    }
}

/**
 * Coordinates Tier 1 Free On-Device execution steps inside [Phase25MovieOrchestrator]
 * without duplicating orchestrator state management or breaking existing paid-provider flows.
 */
@UnstableApi
class Tier1FreeMoviePipelineExecutor(
    private val context: Context,
    private val database: CinemaAppDatabase,
    val imageGateway: Tier1ImageStageGateway = DefaultTier1ImageStageGateway(context, database),
    val voiceGateway: Tier1VoiceStageGateway = DefaultTier1VoiceStageGateway(context, database),
    val musicSfxGateway: Tier1MusicSfxMixGateway = DefaultTier1MusicSfxMixGateway(context, database),
    val renderGateway: Tier1CinemaRenderGateway = DefaultTier1CinemaRenderGateway(context, database)
) {
    @Volatile
    var lastImageOutcome: Tier1ImageStageOutcome? = null
        private set

    @Volatile
    var lastVoiceOutcome: Tier1VoiceStageOutcome? = null
        private set

    @Volatile
    var lastMusicSfxOutcome: Tier1MusicSfxStageOutcome? = null
        private set

    @Volatile
    var lastRenderOutcome: Tier1RenderStageOutcome? = null
        private set

    suspend fun executeStep10Images(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity,
        scenes: List<Phase25SceneMatrixEntity>
    ): Pair<Phase25StepStateEntity, Tier1ImageStageOutcome> {
        val outcome = imageGateway.acquireSceneImages(job, scenes)
        lastImageOutcome = outcome
        val updatedStep = if (outcome.success) {
            step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                errorMessage = null,
                outputSummary = "${outcome.imageSourceLabel}: ${outcome.detailMessage}"
            )
        } else {
            step.copy(
                status = OrchestratorStepStatus.BLOCKED.name,
                progressPercent = 0,
                isRetryable = true,
                errorMessage = outcome.blockerReason ?: outcome.detailMessage,
                outputSummary = outcome.detailMessage
            )
        }
        return updatedStep to outcome
    }

    suspend fun executeStep11VideoOrKenBurns(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val verifiedClips = collectVerifiedVideoClips(job.projectId)
        val verifiedImages = lastImageOutcome?.verifiedImagePaths?.filter { File(it).exists() }.orEmpty()
            .ifEmpty { DefaultTier1ImageStageGateway.collectVerifiedApprovedProjectImages(database, job.projectId) }

        return when {
            verifiedClips.isNotEmpty() -> step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                errorMessage = null,
                outputSummary = "Verified ${verifiedClips.size} MP4 video clip(s) in Video Asset Vault; Step 19 will merge clips via Media3 Transformer."
            )
            verifiedImages.isNotEmpty() -> step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                errorMessage = null,
                outputSummary = "Tier 1 Free On-Device Ken Burns Motion Mode ready with ${verifiedImages.size} verified scene image(s). (Disclosure: On-device Ken Burns camera motion — neural AI video diffusion requires Tier 2 GPU Worker.)"
            )
            else -> step.copy(
                status = OrchestratorStepStatus.BLOCKED.name,
                progressPercent = 0,
                isRetryable = true,
                errorMessage = "0 verified MP4 clips and 0 verified scene images available for Step 11. Complete Step 10 with real images or import verified MP4 clips.",
                outputSummary = "Blocked: requires verified scene images (Ken Burns) or verified MP4 clips."
            )
        }
    }

    suspend fun executeStep12Voice(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity,
        scenes: List<Phase25SceneMatrixEntity>
    ): Pair<Phase25StepStateEntity, Tier1VoiceStageOutcome> {
        val outcome = voiceGateway.synthesizeSceneVoices(job, scenes)
        lastVoiceOutcome = outcome
        val updatedStep = if (outcome.success) {
            step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                errorMessage = null,
                outputSummary = outcome.detailMessage
            )
        } else {
            step.copy(
                status = OrchestratorStepStatus.FAILED.name,
                progressPercent = 0,
                isRetryable = true,
                errorMessage = outcome.blockerReason ?: outcome.detailMessage,
                outputSummary = outcome.detailMessage
            )
        }
        return updatedStep to outcome
    }

    suspend fun executeStep14Music(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity,
        scenes: List<Phase25SceneMatrixEntity>,
        targetTotalSeconds: Int
    ): Phase25StepStateEntity {
        val outcome = musicSfxGateway.synthesizeMusic(job, scenes, targetTotalSeconds)
        return if (outcome.success) {
            step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                errorMessage = null,
                outputSummary = outcome.detailMessage
            )
        } else {
            step.copy(
                status = OrchestratorStepStatus.FAILED.name,
                progressPercent = 0,
                isRetryable = true,
                errorMessage = outcome.blockerReason ?: outcome.detailMessage,
                outputSummary = outcome.detailMessage
            )
        }
    }

    suspend fun executeStep15SfxAndMasterMix(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity,
        scenes: List<Phase25SceneMatrixEntity>,
        targetTotalSeconds: Int
    ): Pair<Phase25StepStateEntity, Tier1MusicSfxStageOutcome> {
        val outcome = musicSfxGateway.synthesizeSfxAndMasterMix(job, scenes, targetTotalSeconds)
        lastMusicSfxOutcome = outcome
        val updatedStep = if (outcome.success) {
            step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                errorMessage = null,
                outputSummary = outcome.detailMessage
            )
        } else {
            step.copy(
                status = OrchestratorStepStatus.FAILED.name,
                progressPercent = 0,
                isRetryable = true,
                errorMessage = outcome.blockerReason ?: outcome.detailMessage,
                outputSummary = outcome.detailMessage
            )
        }
        return updatedStep to outcome
    }

    suspend fun executeStep19RenderAndExport(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity,
        scenes: List<Phase25SceneMatrixEntity>,
        targetTotalSeconds: Int
    ): Pair<Phase25StepStateEntity, Tier1RenderStageOutcome> {
        val verifiedClips = collectVerifiedVideoClips(job.projectId)
        val verifiedImages = lastImageOutcome?.verifiedImagePaths?.filter { File(it).exists() }.orEmpty()
            .ifEmpty { DefaultTier1ImageStageGateway.collectVerifiedApprovedProjectImages(database, job.projectId) }
        val masterWavPath = lastMusicSfxOutcome?.masterMixWavPath?.takeIf { File(it).exists() }
            ?: findLatestMasterAudioWavInVault(job.projectId)

        val outcome = renderGateway.renderAndExportMovie(
            job = job,
            scenes = scenes,
            verifiedImagePaths = verifiedImages,
            verifiedClipPaths = verifiedClips,
            masterAudioWavPath = masterWavPath,
            targetTotalSeconds = targetTotalSeconds
        )
        lastRenderOutcome = outcome

        val updatedStep = if (outcome.success && !outcome.verifiedMp4Path.isNullOrBlank()) {
            step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                errorMessage = null,
                outputSummary = outcome.detailMessage
            )
        } else {
            step.copy(
                status = OrchestratorStepStatus.FAILED.name,
                progressPercent = 0,
                isRetryable = true,
                errorMessage = outcome.blockerReason ?: outcome.detailMessage,
                outputSummary = outcome.detailMessage
            )
        }
        return updatedStep to outcome
    }

    suspend fun collectVerifiedVideoClips(projectId: String): List<String> {
        val clips = runCatching { database.videoAssetVaultDao().getAssetsForProject(projectId) }
            .getOrDefault(emptyList())
        return clips.mapNotNull { it.filePath }
            .filter { path -> Media3MovieComposer.verifyGeneratedMp4File(File(path)) == null }
            .distinct()
    }

    private suspend fun findLatestMasterAudioWavInVault(projectId: String): String? {
        val assets = runCatching { database.generatedAssetDao().getAssetsByProject(projectId).first() }
            .getOrDefault(emptyList())
        val master = assets.firstOrNull {
            it.mediaType == "AUDIO_MASTER_MIX" && AudioContainerValidator.inspectFile(File(it.assetUri)).isValidAudioContainer
        }
        if (master != null) return master.assetUri
        val music = database.phase24MusicPlanDao().getPlans(projectId)
            .firstOrNull { !it.audioFilePath.isNullOrBlank() && AudioContainerValidator.inspectFile(File(it.audioFilePath)).isValidAudioContainer }
        return music?.audioFilePath
    }
}
