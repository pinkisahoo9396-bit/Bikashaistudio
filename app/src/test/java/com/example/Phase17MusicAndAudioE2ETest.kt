package com.example

import android.content.Context
import android.media.MediaFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ai.CinemaGeminiAiService
import com.example.data.local.*
import com.example.music17.*
import com.example.ui.screens.MssLibraryExportProviderTab
import com.example.ui.screens.MssMixingAndQcTab
import com.example.ui.screens.MssMusicComposerAndBgmTab
import com.example.ui.theme.DarkCinematicTheme
import com.example.voice16.AudioQcDecisionStatus
import com.example.voice16.RealAudioSynthesisAndQcService
import com.example.testing.FirebaseTestIsolation
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase17MusicAndAudioE2ETest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var geminiService: CinemaGeminiAiService
    private lateinit var dspService: AudioDspAndExportService
    private lateinit var musicEngine: MusicAndSoundDesignEngine
    private lateinit var timelineEngine: AudioTimelineMixAndQcEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        FirebaseTestIsolation.initIsolatedDefaultFirebaseApp(
            context = context,
            applicationId = "1:1234567890:android:p17test",
            projectId = "test-p17-proj",
            apiKey = "test-api-key-only"
        )
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        geminiService = CinemaGeminiAiService()
        dspService = AudioDspAndExportService(context)
        musicEngine = MusicAndSoundDesignEngine(context, database, geminiService, dspService)
        timelineEngine = AudioTimelineMixAndQcEngine(context, database, musicEngine, dspService)
    }

    @After
    fun tearDown() {
        database.close()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
    }

    @Test
    fun testRoomMigration10To11PreservesPhase16DataAndCreatesAllPhase17Tables() {
        val dbName = "p17_mig_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(10) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS phase16_dialogue_lines (lineId TEXT NOT NULL PRIMARY KEY, primaryText TEXT NOT NULL)")
                        db.execSQL("INSERT INTO phase16_dialogue_lines VALUES ('dlg-keep-1', 'Tufaan abhi shuru hua hai.')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val writable = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_10_11.migrate(writable)

        val cKeep = writable.query("SELECT primaryText FROM phase16_dialogue_lines WHERE lineId = 'dlg-keep-1'")
        assertTrue(cKeep.moveToFirst())
        assertEquals("Tufaan abhi shuru hua hai.", cKeep.getString(0))
        cKeep.close()

        listOf(
            "phase17_audio_assets",
            "phase17_character_audio_identities",
            "phase17_audio_timeline_clips",
            "phase17_audio_timeline_versions",
            "phase17_scene_audio_plans",
            "phase17_audio_provider_statuses",
            "phase17_audio_exports"
        ).forEach { table ->
            val c = writable.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            assertTrue("Missing Phase 17 table $table", c.moveToFirst())
            c.close()
        }
        writable.close()
    }

    @Test
    fun testPhase17EndToEndSampleHeroIntroSoundtrackProductionAndReopen() { runBlocking {
        val pid = "proj-p17-hero"

        // Seed Character DNA + Voice DNA + Scene 1 (Harbor Rainy Night) + Scene 2 (Climax Rooftop) + Phase 16 Dialogue WAV
        database.supremeCharacterProfileDao().upsertProfile(
            SupremeCharacterProfileEntity(
                projectId = pid, characterId = "char-hero", characterName = "Aarav",
                role = "Hero", biography = "Undercover coastal officer", ageAppearance = "30",
                faceDescription = "Chiseled, intense eyes", hairStyle = "Short tactical", hairColor = "Black",
                eyeDescription = "Dark brown", skinAppearance = "Tan", bodyProportions = "Athletic",
                clothing = "Dark waterproof trenchcoat", accessories = "Brass compass",
                distinctiveFeatures = "Scar on left brow", personality = "Calm & fearless",
                emotionalCharacteristics = "Stoic", voiceDescription = "Deep baritone",
                dialogueStyle = "Crisp Hindi", relationshipsSummary = "Mentor to Kabir"
            )
        )
        database.characterVoiceDnaDao().upsertVoice(
            CharacterVoiceDnaEntity(
                projectId = pid, characterId = "char-hero", voiceId = "voice-aarav-hindi",
                voiceDescription = "Deep cinematic Hindi baritone", language = "Hindi",
                accent = "Mumbai Noir", pitch = 0.92f, speakingSpeed = 0.95f,
                emotionalDelivery = "Resolute"
            )
        )
        database.characterSceneMemoryDao().upsertMemory(
            CharacterSceneMemoryEntity(
                memoryId = "mem-hero-1", projectId = pid, characterId = "char-hero",
                sceneNumber = 1, location = "Old Mumbai Harbor Pier", clothing = "Wet trenchcoat",
                physicalCondition = "Alert", emotionalState = "Determined", facialExpression = "Steely",
                bodyPosture = "Walking briskly", props = "Lantern", injuries = "None",
                dialogueContext = "Vowing to stop the syndicate", previousSceneEvents = "Arrived by boat",
                currentSceneObjective = "Infiltrate dockyard"
            )
        )
        database.screenplayDao().insertAll(
            listOf(
                ScreenplaySceneEntity(
                    projectId = pid, sceneNumber = 1, id = "sc-1", sceneTitle = "Hero Intro at Stormy Harbor",
                    intExt = "EXT.", location = "Monsoon Rain Harbor Pier", timeOfDay = "NIGHT",
                    characterNamesJson = "[\"Aarav\"]",
                    actionDescription = "Heavy rain lashes the harbor as Aarav walks slowly along the wet pier and engages in a sudden punch.",
                    dialoguesJson = "[]", emotionalDirection = "Heroic Suspense", sceneTransition = "DISSOLVE TO:"
                ),
                ScreenplaySceneEntity(
                    projectId = pid, sceneNumber = 2, id = "sc-2", sceneTitle = "Climax Emotional Confrontation",
                    intExt = "INT.", location = "Candlelit Warehouse", timeOfDay = "NIGHT",
                    characterNamesJson = "[\"Aarav\"]",
                    actionDescription = "Emotional betrayal turns into a sad farewell before sunrise.",
                    dialoguesJson = "[]", emotionalDirection = "Sad Emotional Revelation", sceneTransition = "CUT TO:"
                )
            )
        )

        val dlgFile = File(context.filesDir, "aarav_dlg_p17.wav")
        val dlgSamples = ShortArray(16000 * 2) { i ->
            ((0.35 * sin(2.0 * PI * 220.0 * i / 16000.0)) * Short.MAX_VALUE).toInt().toShort()
        }
        RealAudioSynthesisAndQcService.writePcm16MonoWav(dlgFile, 16000, dlgSamples)
        database.dialogueLineItemDao().upsertLine(
            DialogueLineItemEntity(
                lineId = "dlg-hero-1", projectId = pid, sceneNumber = 1, speakingOrder = 1,
                characterId = "char-hero", characterName = "Aarav", voiceProfileId = "voice-aarav-hindi",
                language = "Hindi", primaryText = "Is toofan mein ab kanoon mera haath thamega.",
                hindiText = "Is toofan mein ab kanoon mera haath thamega.",
                englishText = "In this storm, justice will hold my hand.",
                odiaText = "Ei jhada re nyaya mora haata dhariba.",
                deliveryStyle = "Firm", emotionalState = "Determined",
                startTimeMs = 400L, endTimeMs = 2400L, durationMs = 2000L,
                audioFileUri = dlgFile.absolutePath, audioStatus = "LOCAL_TTS_SYNTHESIZED",
                approvalStatus = "APPROVED"
            )
        )

        // 1. Music Composer: Paid gate + Honest API_NOT_CONFIGURED + Local Hero Intro Score + Versioned Regeneration
        val unpaidCloud = musicEngine.generateMusicComposition(
            MusicGenerationRequest(
                projectId = pid, sceneNumber = 1, title = "Cloud Hero",
                promptDescription = "Orchestral brass", providerId = "suno-music", paidApproved = false
            )
        )
        assertTrue(unpaidCloud.isFailure)

        val apiNotConfigured = musicEngine.generateMusicComposition(
            MusicGenerationRequest(
                projectId = pid, sceneNumber = 1, title = "Cloud Hero",
                promptDescription = "Orchestral brass", providerId = "suno-music", paidApproved = true
            )
        )
        assertTrue(apiNotConfigured.isFailure)
        assertTrue(apiNotConfigured.exceptionOrNull()?.message.orEmpty().contains("API_NOT_CONFIGURED"))

        val heroScoreV1 = musicEngine.generateMusicComposition(
            MusicGenerationRequest(
                projectId = pid, sceneNumber = 1, title = "Aarav Harbor Intro",
                promptDescription = "Noble brass & monsoon tabla motif",
                category = MusicCategoryPreset.HERO_INTRO,
                tempoBpm = 104, durationSeconds = 4, intensityLevel = 0.8f, language = "Hindi",
                culturalInfluence = "Mumbai Cinematic Fusion", providerId = "local-dsp-synth"
            )
        ).getOrThrow()
        assertEquals(1, heroScoreV1.versionNumber)
        assertTrue(File(heroScoreV1.filePath!!).length() > 44L)
        assertEquals("ORIGINAL_PROCEDURAL_ROYALTY_FREE", heroScoreV1.licenseType)

        val approvedV1 = musicEngine.approveAudioAsset(heroScoreV1.assetId)!!
        assertTrue(approvedV1.isApproved)

        val heroScoreV2 = musicEngine.generateMusicComposition(
            MusicGenerationRequest(
                projectId = pid, sceneNumber = 1, title = "Aarav Harbor Intro",
                promptDescription = "Higher intensity brass motif",
                category = MusicCategoryPreset.HERO_INTRO,
                tempoBpm = 112, durationSeconds = 4, intensityLevel = 0.92f, language = "Hindi",
                culturalInfluence = "Mumbai Cinematic Fusion", providerId = "local-dsp-synth"
            ),
            parentAssetId = heroScoreV1.assetId
        ).getOrThrow()
        assertEquals(2, heroScoreV2.versionNumber)
        assertEquals(heroScoreV1.assetId, heroScoreV2.parentVersionId)

        // 2. Cinematic BGM Engine
        val bgm = musicEngine.generateBgmTheme(
            projectId = pid, sceneNumber = 1, theme = BgmThemePreset.HERO_THEME,
            characterId = "char-hero", intensity = 0.78f, durationSeconds = 4, language = "Hindi"
        ).getOrThrow()
        assertEquals("BGM_SCORE", bgm.category)
        assertTrue(File(bgm.filePath!!).exists())

        // 3. Sound Effects Studio (Footsteps & Punch + Licensing)
        val footsteps = musicEngine.generateSoundEffect(pid, 1, SfxTypePreset.FOOTSTEPS, intensity = 0.75f).getOrThrow()
        val punch = musicEngine.generateSoundEffect(pid, 1, SfxTypePreset.PUNCH, intensity = 0.9f).getOrThrow()
        assertEquals("SFX", footsteps.category)
        assertEquals("ORIGINAL_PROCEDURAL_ROYALTY_FREE", punch.licenseType)

        // 4. Environmental Audio linked to Scene 1 Location & Time
        val scene1 = database.screenplayDao().getScenesDirect(pid).first { it.sceneNumber == 1 }
        val recommendedEnv = musicEngine.recommendEnvironmentFromScene(scene1)
        assertEquals(EnvironmentAmbiencePreset.RAINY_NIGHT, recommendedEnv)
        val envAsset = musicEngine.generateEnvironmentalAudio(
            pid, 1, recommendedEnv, durationSeconds = 4, intensity = 0.6f,
            locationTag = scene1.location, timeOfDayTag = scene1.timeOfDay
        ).getOrThrow()
        assertTrue(File(envAsset.filePath!!).exists())

        // 5. Action Sound Design Cue & Timeline Placement
        val (_, actionClip) = musicEngine.generateActionSoundCueAndPlace(
            pid, 1, ActionSoundPreset.HEAVY_IMPACT, timelineOffsetMs = 1500L, intensity = 0.9f
        ).getOrThrow()
        assertEquals(1500L, actionClip.startOffsetMs)

        // 6. Character Audio Identity linked to Character DNA + Voice DNA
        val heroIdentity = musicEngine.createOrUpdateCharacterAudioIdentity(
            projectId = pid, characterId = "char-hero",
            motifSignature = "D Minor Brass & Bansuri",
            scaleAndInstruments = "D Minor / Horn + Bansuri",
            defaultIntensity = 0.85f, generateMotifAndEntranceAssets = true, approveIdentity = true
        ).getOrThrow()
        assertEquals("HERO", heroIdentity.characterRole)
        assertEquals("voice-aarav-hindi", heroIdentity.linkedVoiceProfileId)
        assertNotNull(heroIdentity.themeMusicAssetId)

        // 7. 8-Track Timeline Editing + Narration Opt-In Gate + Phase 16 Dialogue Sync
        val blockedNarration = timelineEngine.addAssetClipToTimeline(
            pid, 1, Phase17AudioTrack.NARRATION, heroScoreV1, 0L, includeNarrationExplicitlyApproved = false
        )
        assertTrue("Narration track must require explicit opt-in", blockedNarration.isFailure)

        val bgmClip = timelineEngine.addAssetClipToTimeline(pid, 1, Phase17AudioTrack.BACKGROUND_MUSIC, bgm, 0L).getOrThrow()
        val envClip = timelineEngine.addAssetClipToTimeline(pid, 1, Phase17AudioTrack.ENVIRONMENTAL_AMBIENCE, envAsset, 0L).getOrThrow()
        val syncedDialogues = timelineEngine.syncPhase16DialoguesIntoTimeline(pid)
        assertEquals(1, syncedDialogues)

        val (firstHalf, secondHalf) = timelineEngine.splitTimelineClip(bgmClip.clipId, 1800L).getOrThrow()
        assertEquals(1800L, firstHalf.durationMs)
        assertEquals(1800L, secondHalf.startOffsetMs)

        val movedSecond = timelineEngine.moveTimelineClip(secondHalf.clipId, 2000L).getOrThrow()
        assertEquals(2000L, movedSecond.startOffsetMs)

        val trimmedEnv = timelineEngine.trimTimelineClip(envClip.clipId, 200L, 3500L).getOrThrow()
        assertEquals(3300L, trimmedEnv.durationMs)

        // Mix Controls (EQ, Compressor, Reverb, Noise Gate, Fade, Pan, Loop)
        val mixedClip = timelineEngine.updateClipMixAndTransport(
            clipId = firstHalf.clipId, volume = 0.65f, pan = -0.15f,
            fadeInMs = 150L, fadeOutMs = 200L, isLooping = true,
            eqLowDb = 2.0f, eqMidDb = -1.5f, eqHighDb = 1.0f,
            compressionRatio = 2.5f, reverbMix = 0.25f, noiseReductionAmount = 0.2f
        ).getOrThrow()
        assertTrue(mixedClip.isLooping)
        assertEquals(-0.15f, mixedClip.pan, 0.001f)

        // 8. Non-Destructive Mixing Engine: outputs new mix version & preserves original stems
        val originalBgmSize = File(bgm.filePath!!).length()
        val mixResult = timelineEngine.renderAndSaveApprovedMixVersion(pid, 1, "Hero Intro Mix")
        assertTrue(mixResult.success)
        assertNotNull(mixResult.versionEntity)
        assertNotNull(mixResult.outputAsset)
        assertFalse(mixResult.clippingDetected)
        assertTrue(File(mixResult.outputAsset!!.filePath!!).length() > 44L)
        assertEquals(originalBgmSize, File(bgm.filePath!!).length())

        // 9. Music Transition Intelligence across Scene 1 -> Scene 2
        val transitions = musicEngine.recommendMusicTransitions(pid)
        assertTrue(transitions.any { it.transitionType == MusicTransitionType.EMOTIONAL_TRANSITION })

        // 10. 12-Step Automatic Scene Audio Director (preserves approved clips first, executes 12/12 when approved)
        val preservedPlan = timelineEngine.runAutomaticSceneAudioDirector(pid, 1, userApprovedPlacementAndGeneration = false, language = "Hindi").getOrThrow()
        assertEquals("PRESERVED_EXISTING", preservedPlan.approvalStatus)

        val executedPlan = timelineEngine.runAutomaticSceneAudioDirector(pid, 1, userApprovedPlacementAndGeneration = true, language = "Hindi").getOrThrow()
        assertEquals("APPROVED", executedPlan.approvalStatus)
        assertEquals(12, executedPlan.completedStepsCount)

        // 11. Audio QC (Automated deterministic checks vs subjective AI note + silent detection)
        val qcReport = timelineEngine.runPhase17AudioQualityControl(pid, 1)
        assertTrue(qcReport.checks.any { it.isAutomatedMeasurement })
        assertTrue(qcReport.checks.any { !it.isAutomatedMeasurement })
        assertNotEquals(AudioQcDecisionStatus.BLOCKED, qcReport.overallStatus)

        val silentWav = File(context.filesDir, "p17_silence.wav").apply {
            RealAudioSynthesisAndQcService.writePcm16MonoWav(this, 16000, ShortArray(8000) { 0 })
        }
        database.audioTimelineClipDao().upsertClip(
            AudioTimelineClipEntity(
                clipId = "clip-silent-1", projectId = pid, sceneNumber = 1,
                trackType = Phase17AudioTrack.FOLEY.name, assetId = "sfx-silent",
                title = "Broken Silent Track", filePath = silentWav.absolutePath, durationMs = 500L
            )
        )
        val blockedQc = timelineEngine.runPhase17AudioQualityControl(pid, 1)
        assertEquals(AudioQcDecisionStatus.BLOCKED, blockedQc.overallStatus)
        timelineEngine.removeTimelineClip("clip-silent-1")

        // 12. Centralized Library search & delete confirmation gate
        val footstepsSearch = timelineEngine.searchAndFilterLibrary(pid, query = "Footsteps", categoryFilter = "SFX")
        assertTrue(footstepsSearch.any { it.assetId == footsteps.assetId })
        assertTrue(timelineEngine.deleteAudioAssetWithConfirmation(punch.assetId, userConfirmedDelete = false).isFailure)
        assertTrue(timelineEngine.deleteAudioAssetWithConfirmation(punch.assetId, userConfirmedDelete = true).getOrThrow())

        // 13. Audio Export (Real WAV + Honest MP3 check) & Provider Diagnostics
        val wavExport = timelineEngine.exportAudioMaster(pid, 1, "SCENE_AUDIO", "WAV", "HERO_INTRO_MASTER.wav")
        assertEquals("COMPLETED", wavExport.exportStatus)
        assertTrue(File(wavExport.outputFilePath!!).length() > 44L)

        val mp3Export = timelineEngine.exportAudioMaster(pid, 1, "SCENE_AUDIO", "MP3", "HERO_INTRO.mp3")
        if (!dspService.isCodecEncoderSupported(MediaFormat.MIMETYPE_AUDIO_MPEG)) {
            assertEquals("UNSUPPORTED_FORMAT", mp3Export.exportStatus)
        }

        val sunoStatus = timelineEngine.testAudioProviderConnection("suno-music")
        assertEquals("UNCONFIGURED", sunoStatus.connectionStatus)
        val localStatus = timelineEngine.testAudioProviderConnection("local-dsp-synth")
        assertEquals("LOCAL_READY", localStatus.connectionStatus)

        // 14. Reopen Project Check (reload snapshot cleanly from database)
        val reopened = timelineEngine.loadWorkspaceSnapshot(pid, selectedSceneNumber = 1, activeLanguage = "Hindi")
        assertTrue(reopened.assets.any { it.assetId == heroScoreV1.assetId && it.isApproved })
        assertTrue(reopened.assets.any { it.assetId == heroScoreV2.assetId })
        assertTrue(reopened.characterAudioIdentities.any { it.characterId == "char-hero" })
        assertTrue(reopened.timelineClips.isNotEmpty())
        assertTrue(reopened.timelineVersions.isNotEmpty())
        assertTrue(reopened.scenePlans.any { it.completedStepsCount == 12 })
        assertTrue(reopened.exportRecords.any { it.exportStatus == "COMPLETED" })
    } }

    @Test
    fun testPhase17MusicAndSoundComposeUiTabsRenderAndTriggerActions() {
        var musicClicked = false
        var bgmClicked = false
        var saveMixClicked = false
        var qcClicked = false
        var exportClicked = false

        val snapshot = MusicSoundWorkspaceSnapshot(
            projectId = "proj-ui-17",
            assets = listOf(
                AudioCompositionAssetEntity(
                    assetId = "asset-ui-1", projectId = "proj-ui-17", sceneNumber = 1,
                    category = "GENERATED_MUSIC", subCategory = "Hero Intro",
                    title = "Harbor Hero Score v1", promptOrDescription = "Noble brass",
                    genre = "Cinema", atmosphere = "Heroic", language = "Hindi",
                    culturalInfluence = "Bollywood Fusion", instruments = "Brass, Tabla",
                    tempoBpm = 104, durationMs = 4000L, format = "WAV"
                )
            ),
            timelineVersions = listOf(
                AudioTimelineVersionEntity(
                    versionId = "tver-ui-1", projectId = "proj-ui-17", sceneNumber = 1,
                    versionNumber = 1, snapshotLabel = "Hero Mix v1",
                    clipsSnapshotJson = "[]", mixParametersJson = "{}",
                    measuredLoudnessLufs = -16.2, measuredPeakAmplitude = 0.72
                )
            ),
            latestQcReport = Phase17AudioQcReport(
                projectId = "proj-ui-17", sceneNumber = 1,
                overallStatus = AudioQcDecisionStatus.READY,
                checks = listOf(
                    Phase17AudioQcCheck("Audio Clipping Detection", AudioQcDecisionStatus.READY, true, "Zero clipping."),
                    Phase17AudioQcCheck("Subjective AI Balance Note", AudioQcDecisionStatus.READY, false, "Layered mood matches.")
                ),
                warnings = emptyList(),
                blockingReasons = emptyList(),
                measuredLoudnessLufs = -16.2,
                summary = "Audio QC READY: 0 blocker(s), 0 warning(s)."
            )
        )

        composeTestRule.setContent {
            DarkCinematicTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    MssMusicComposerAndBgmTab(
                        projectId = "proj-ui-17",
                        sceneNumber = 1,
                        workspace = snapshot,
                        playingPath = null,
                        onGenerateMusic = { _, _ -> musicClicked = true },
                        onGenerateBgm = { _, _, _ -> bgmClicked = true },
                        onApproveAsset = {},
                        onTogglePreview = {},
                        onAddToTimeline = { _, _ -> }
                    )
                    MssMixingAndQcTab(
                        sceneNumber = 1,
                        workspace = snapshot,
                        onUpdateClipMix = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                        onSaveApprovedMix = { saveMixClicked = true },
                        onRunAudioQc = { qcClicked = true }
                    )
                    MssLibraryExportProviderTab(
                        workspace = snapshot,
                        playingPath = null,
                        onTogglePreview = {},
                        onDeleteAssetConfirmed = {},
                        onExportAudio = { _, _, _ -> exportClicked = true },
                        onTestProvider = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Module 1: Supreme AI Music Composer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mss_generate_music_btn").performScrollTo().performClick()
        assertTrue(musicClicked)

        composeTestRule.onNodeWithTag("mss_generate_bgm_btn").performScrollTo().performClick()
        assertTrue(bgmClicked)

        composeTestRule.onNodeWithTag("mss_save_mix_btn").performScrollTo().performClick()
        assertTrue(saveMixClicked)

        composeTestRule.onNodeWithTag("mss_run_qc_btn").performScrollTo().performClick()
        assertTrue(qcClicked)

        composeTestRule.onNodeWithTag("mss_export_audio_btn").performScrollTo().performClick()
        assertTrue(exportClicked)
    }
}
