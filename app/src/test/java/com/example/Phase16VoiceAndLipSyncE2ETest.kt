package com.example

import android.content.Context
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
import com.example.ai.providers.GenerationProviderRegistry
import com.example.character14.SupremeCharacterConsistencyEngine
import com.example.data.local.*
import com.example.director.IntelligentProviderRouter
import com.example.director.VerifiedProviderStatus
import com.example.ui.screens.VlsDialogueDirectorTab
import com.example.ui.screens.VlsLipSyncContinuityQcTab
import com.example.ui.screens.VlsVoiceDnaAndConsentTab
import com.example.ui.theme.DarkCinematicTheme
import com.example.voice16.*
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
class Phase16VoiceAndLipSyncE2ETest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var providerRegistry: GenerationProviderRegistry
    private lateinit var providerRouter: IntelligentProviderRouter
    private lateinit var characterEngine: SupremeCharacterConsistencyEngine
    private lateinit var geminiService: CinemaGeminiAiService
    private lateinit var director: ActingDialogueAndMultilingualDirector
    private lateinit var audioService: RealAudioSynthesisAndQcService
    private lateinit var engine: VoiceLipSyncAndAudioContinuityEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        FirebaseTestIsolation.initIsolatedDefaultFirebaseApp(
            context = context,
            applicationId = "1:1234567890:android:p16test",
            projectId = "test-p16-proj",
            apiKey = "test-api-key-only"
        )
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        providerRegistry = GenerationProviderRegistry(database.providerConfigDao())
        providerRouter = IntelligentProviderRouter(context, providerRegistry, database.providerConfigDao())
        characterEngine = SupremeCharacterConsistencyEngine(context, database, providerRegistry, providerRouter)
        geminiService = CinemaGeminiAiService()

        // Test delegate producing genuine 16-bit PCM WAV files locally so WAV inspection,
        // continuity RMS analysis, silence/clipping QC, and real RIFF WAV bounce are tested deterministically.
        val deterministicWavTtsDelegate = object : SpeechSynthesizerDelegate {
            override suspend fun synthesizeLineToWav(
                context: Context,
                text: String,
                language: String,
                pitch: Float,
                speakingSpeed: Float,
                outputFile: File
            ): SpeechSynthesisOutcome {
                val sampleRate = 16000
                val durationMs = 2000L
                val samples = ShortArray((sampleRate * 2)) { i ->
                    val freq = 220.0 * pitch
                    val valNorm = 0.35 * sin(2.0 * PI * freq * i / sampleRate)
                    (valNorm * Short.MAX_VALUE).toInt().toShort()
                }
                RealAudioSynthesisAndQcService.writePcm16MonoWav(outputFile, sampleRate, samples)
                return SpeechSynthesisOutcome(
                    success = true,
                    outputFilePath = outputFile.absolutePath,
                    durationMs = durationMs,
                    providerId = "android-tts-local",
                    detailMessage = "Synthesized local PCM WAV (${samples.size} samples @ ${sampleRate}Hz)."
                )
            }
        }

        audioService = RealAudioSynthesisAndQcService(context, deterministicWavTtsDelegate)
        director = ActingDialogueAndMultilingualDirector(context, database, geminiService, providerRouter, characterEngine)
        engine = VoiceLipSyncAndAudioContinuityEngine(context, database, providerRouter, characterEngine, director, audioService)
    }

    @After
    fun tearDown() {
        database.close()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
    }

    @Test
    fun testRoomMigration9To10PreservesPhase15DataAndCreatesAllPhase16Tables() {
        val dbName = "p16_mig_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(9) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS phase15_movie_workflows (projectId TEXT NOT NULL PRIMARY KEY, movieTitle TEXT NOT NULL)")
                        db.execSQL("INSERT INTO phase15_movie_workflows VALUES ('p15-keep', 'Monsoon Echo')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val writable = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_9_10.migrate(writable)

        val cKeep = writable.query("SELECT movieTitle FROM phase15_movie_workflows WHERE projectId = 'p15-keep'")
        assertTrue(cKeep.moveToFirst())
        assertEquals("Monsoon Echo", cKeep.getString(0))
        cKeep.close()

        listOf(
            "phase16_dialogue_lines",
            "phase16_dialogue_versions",
            "phase16_acting_directions",
            "phase16_voice_consents",
            "phase16_lipsync_jobs",
            "phase16_scene_voice_jobs",
            "phase16_audio_qc_reports"
        ).forEach { table ->
            val c = writable.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            assertTrue("Missing table $table", c.moveToFirst())
            c.close()
        }
        writable.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun testComplete15StepHeroHeroineHindiConversationVoiceConsentLipSyncContinuityQcAndExport() = runBlocking {
        val pid = "proj-p16-hindi-scene"

        // Seed Hero (Aarav), Heroine (Meera), Scene 1, and Background Ambience cue
        val hero = SupremeCharacterProfileEntity(
            projectId = pid, characterId = "char-hero", characterName = "Aarav", role = "Hero",
            biography = "Rescue diver", ageAppearance = "30", faceDescription = "Strong jaw, amber eyes",
            hairStyle = "Short dark crop", hairColor = "Black", eyeDescription = "Amber",
            skinAppearance = "Warm tan", bodyProportions = "Athletic", clothing = "Navy jacket",
            accessories = "Compass", distinctiveFeatures = "Brow scar", personality = "Calm under pressure",
            emotionalCharacteristics = "Stoic yet empathetic", voiceDescription = "Deep baritone",
            dialogueStyle = "Hindi natural", relationshipsSummary = "Protects Meera", approvalStatus = "APPROVED"
        )
        val heroine = hero.copy(
            characterId = "char-heroine", characterName = "Meera", role = "Heroine",
            faceDescription = "Expressive dark eyes, determined expression", personality = "Resilient strategist",
            voiceDescription = "Warm alto", relationshipsSummary = "Partner to Aarav"
        )
        characterEngine.saveOrUpdateProfile(hero).getOrThrow()
        characterEngine.saveOrUpdateProfile(heroine).getOrThrow()

        database.screenplayDao().insertAll(
            listOf(
                ScreenplaySceneEntity(
                    projectId = pid, sceneNumber = 1, id = "sc-1", sceneTitle = "HARBOR CONFRONTATION",
                    intExt = "EXT.", location = "PARADIP HARBOR", timeOfDay = "NIGHT",
                    characterNamesJson = "[\"Aarav\", \"Meera\"]",
                    actionDescription = "Rain lashes the pier as Aarav and Meera decide whether to launch the rescue boat.",
                    dialoguesJson = "[]", emotionalDirection = "Urgent Determination", sceneTransition = "CUT TO:"
                )
            )
        )
        database.audioProductionCueDao().upsertAll(
            listOf(
                AudioProductionCueEntity(
                    cueId = "cue-amb-1", projectId = pid, sceneNumber = 1, cueType = "AMBIENT",
                    language = "Hindi", speakerName = "Harbor Storm Ambience",
                    textOrPrompt = "Coastal wind, heavy rain & harbor waves",
                    providerId = "local-mix-bus", providerStatus = "TIMELINE_MIX_CUE_ONLY"
                )
            )
        )

        // Step 1: Multi-character Hindi dialogue generation (Hero + Heroine) + Acting cues
        val lines = director.generateSceneDialogues(
            DialogueGenerationRequest(
                projectId = pid, sceneNumber = 1,
                sceneSituation = "Harbor boat launch right before cyclone wall hits",
                genre = "Action Drama", language = "Hindi",
                deliveryStyle = "Quiet urgent resolve", emotion = ActingEmotion.DETERMINATION,
                characterIds = listOf("char-hero", "char-heroine")
            )
        ).getOrThrow()
        assertEquals(2, lines.size)
        assertEquals("Aarav", lines[0].characterName)
        assertEquals("Meera", lines[1].characterName)

        // Step 2: Dialogue editing + version archiving
        val editedLine = director.editOrApproveDialogueLine(
            lineId = lines[0].lineId,
            newText = "मीरा, नाव अभी निकलेगी — एक पल की देरी सब कुछ खत्म कर देगी।",
            approve = true
        ).getOrThrow()
        assertEquals(2, editedLine.versionNumber)
        assertEquals("APPROVED", editedLine.approvalStatus)

        // Step 3 & 4: Two distinct Voice DNA profiles + Voice Cloning Consent Rules
        val heroVoice = director.saveExtendedVoiceProfile(
            projectId = pid, characterId = "char-hero", voiceProfileId = "voice-aarav-hi",
            language = "Hindi", accent = "Mumbai Natural", pitch = 0.88f, speakingSpeed = 0.96f,
            tone = "Baritone", voiceTexture = "Resonant", emotionalRange = "Controlled intense",
            pronunciationNotes = "Soft aspirates", providerId = "android-tts-local"
        ).getOrThrow()
        val heroineVoice = director.saveExtendedVoiceProfile(
            projectId = pid, characterId = "char-heroine", voiceProfileId = "voice-meera-hi",
            language = "Hindi", accent = "Cuttack-Hindi neutral", pitch = 1.14f, speakingSpeed = 1.02f,
            tone = "Warm Alto", voiceTexture = "Clear silky", emotionalRange = "Empathic to fierce",
            pronunciationNotes = "Crisp diction", providerId = "android-tts-local"
        ).getOrThrow()
        assertNotEquals(heroVoice.voiceId, heroineVoice.voiceId)

        // Reject cloning without permission & reject cloning from image reference
        val deniedNoConsent = director.registerAuthorizedVoiceSampleConsent(
            pid, "char-hero", "Voice Actor A", explicitPermissionGranted = false,
            authorizedSampleUri = "/tmp/sample.wav"
        )
        assertTrue(deniedNoConsent.isFailure)
        val deniedImageRef = director.registerAuthorizedVoiceSampleConsent(
            pid, "char-hero", "Voice Actor A", explicitPermissionGranted = true,
            authorizedSampleUri = "/storage/emulated/0/Pictures/hero_face.png"
        )
        assertTrue("Must block voice clone from reference image", deniedImageRef.isFailure)

        val validSampleFile = File(context.filesDir, "authorized_hero_voice.wav").apply {
            RealAudioSynthesisAndQcService.writePcm16MonoWav(
                this, 16000, ShortArray(8000) { (0.2 * Short.MAX_VALUE * sin(it * 0.1)).toInt().toShort() }
            )
        }
        val consent = director.registerAuthorizedVoiceSampleConsent(
            pid, "char-hero", "Voice Actor A", explicitPermissionGranted = true,
            authorizedSampleUri = validSampleFile.absolutePath, providerId = "elevenlabs-tts"
        ).getOrThrow()
        assertTrue(consent.explicitPermissionGranted)
        assertTrue(director.revokeAndDeleteVoiceConsentSample(pid, consent.consentId))
        assertFalse("Authorized sample deleted cleanly on revoke", validSampleFile.exists())

        // Step 5 & 6: Cloud TTS requires paid approval + reports API_NOT_CONFIGURED honestly; Local TTS generates real WAV
        val blockedPaid = engine.generateVoiceForLine(lines[0].lineId, "elevenlabs-tts", paidApproved = false)
        assertTrue(blockedPaid.isFailure)
        val unconfiguredCloud = engine.generateVoiceForLine(lines[0].lineId, "elevenlabs-tts", paidApproved = true)
        assertTrue(unconfiguredCloud.isFailure)
        assertEquals("API_NOT_CONFIGURED", database.dialogueLineItemDao().getLineById(lines[0].lineId)?.audioStatus)

        val heroSynth = engine.generateVoiceForLine(lines[0].lineId, "android-tts-local", paidApproved = false).getOrThrow()
        val heroineSynth = engine.generateVoiceForLine(lines[1].lineId, "android-tts-local", paidApproved = false).getOrThrow()
        assertNotNull(heroSynth.audioFileUri)
        assertNotNull(heroineSynth.audioFileUri)
        val inspect = audioService.inspectAudioFile(heroSynth.audioFileUri)
        assertTrue(inspect.isValidAudioHeader)
        assertFalse(inspect.isSilent)
        assertFalse(inspect.isClipping)

        // Step 7 & 8: Timeline adjustment & Multi-character separate conversation tracks
        val adjusted = director.editOrApproveDialogueLine(
            heroineSynth.lineId, heroineSynth.primaryText,
            newStartTimeMs = heroSynth.endTimeMs + 300L, newEndTimeMs = heroSynth.endTimeMs + 2300L, approve = true
        ).getOrThrow()
        assertEquals(heroSynth.endTimeMs + 300L, adjusted.startTimeMs)

        // Step 9: Honest Lip-Sync processing (rejects bad video honestly; unconfigured SyncLabs returns API_NOT_CONFIGURED)
        val missingVideoJob = engine.runLipSyncPipeline(
            pid, 1, heroSynth.lineId, "char-hero", "", heroSynth.audioFileUri!!, paidApproved = true
        )
        assertEquals("BLOCKED", missingVideoJob.jobStatus)

        val validFakeHeaderMp4 = File(context.filesDir, "test_clip.mp4").apply {
            writeBytes("0000ftypisom00000000000000000000000000000000000000000000000000000000".toByteArray())
        }
        val apiMissingLipSync = engine.runLipSyncPipeline(
            pid, 1, heroSynth.lineId, "char-hero", validFakeHeaderMp4.absolutePath, heroSynth.audioFileUri!!,
            providerId = "sync-labs", paidApproved = true
        )
        assertEquals("API_NOT_CONFIGURED", apiMissingLipSync.jobStatus)
        assertNull(apiMissingLipSync.outputVideoUri)

        // Step 10 & 11: Multilingual Adaptation (requires approval before replace, keeps versions) + Continuity
        val adaptPreview = director.buildMultilingualAdaptationPreview(adjusted.lineId, "Odia").getOrThrow()
        val adaptBlocked = director.applyApprovedLanguageAdaptation(adjusted.lineId, "Odia", adaptPreview.culturalAdaptation, userApprovedReplace = false)
        assertTrue(adaptBlocked.isFailure)
        val adaptedLine = director.applyApprovedLanguageAdaptation(adjusted.lineId, "Odia", adaptPreview.culturalAdaptation, userApprovedReplace = true).getOrThrow()
        assertEquals("Odia", adaptedLine.language)

        // Step 12, 13 & 14: Auto Scene Voice Production + Continuity + Audio QC + Master WAV Export
        val sceneJob = engine.runAutomaticSceneVoiceProduction(pid, 1, "android-tts-local", paidApproved = true).getOrThrow()
        assertEquals(11, sceneJob.completedStepsCount)
        assertEquals(2, sceneJob.synthesizedAudioCount)
        val approvedJob = engine.approveSceneVoiceProduction(pid, 1)!!
        assertTrue(approvedJob.sceneApproved)

        val continuity = engine.runAudioContinuityCheck(pid)
        assertTrue(continuity.passedChecks.isNotEmpty())

        val qc = engine.runAudioQualityControl(pid, 1)
        assertNotEquals(AudioQcDecisionStatus.BLOCKED, qc.overallStatus)

        val wavExport = engine.exportSceneAudioMasterWav(pid, "TEST_MASTER_HINDI.wav")
        assertTrue(wavExport.success)
        assertEquals(2, wavExport.exportedTracksCount)
        assertTrue(File(wavExport.outputFilePath!!).length() > 44L)

        // Verify silent/corrupt detection works honestly on QC
        val silentFile = File(context.filesDir, "silent_test.wav").apply {
            RealAudioSynthesisAndQcService.writePcm16MonoWav(this, 16000, ShortArray(8000) { 0 })
        }
        val silentInspect = audioService.inspectAudioFile(silentFile.absolutePath)
        assertTrue("Digital silence WAV must be flagged", silentInspect.isSilent)

        val snap = engine.loadWorkspaceSnapshot(pid, 1, paidApproved = true, lastExportResult = wavExport)
        assertEquals(2, snap.conversationTracks.size)
        assertTrue(snap.dialogueVersions.size >= 4)
        assertTrue(snap.providerCapabilities.any { it.providerId == "elevenlabs-tts" && it.status == VerifiedProviderStatus.UNCONFIGURED })
    }

    @Test
    fun testPhase16VoiceLipSyncComposeUiTabsRenderAndTriggerActions() {
        var generateClicked = false
        var saveVoiceClicked = false
        var qcClicked = false

        val snapshot = VoiceLipSyncWorkspaceSnapshot(
            projectId = "proj-ui-16",
            latestQcReport = AudioQualityControlReport(
                qcId = "qc-1", projectId = "proj-ui-16", sceneNumber = 1,
                overallStatus = AudioQcDecisionStatus.WARNING,
                checks = listOf(AudioQcCheckRow("Missing Audio Files", AudioQcDecisionStatus.READY, "All OK")),
                warnings = listOf("Cloud lip-sync unconfigured"),
                blockingReasons = emptyList(),
                summary = "Audio QC WARNING: 0 blocker(s), 1 warning(s)."
            )
        )

        composeTestRule.setContent {
            DarkCinematicTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    VlsDialogueDirectorTab(
                        projectId = "proj-ui-16",
                        sceneNumber = 1,
                        workspace = snapshot,
                        multilingualPreview = null,
                        onGenerateDialogue = { generateClicked = true },
                        onEditOrApproveLine = { _, _, _ -> },
                        onRegenerateLine = { _, _ -> },
                        onPreviewAdaptation = { _, _ -> },
                        onApplyAdaptation = { _, _, _, _ -> }
                    )
                    VlsVoiceDnaAndConsentTab(
                        projectId = "proj-ui-16",
                        workspace = snapshot,
                        onSaveVoiceProfile = { _, _, _, _, _, _, _, _, _, _, _ -> saveVoiceClicked = true },
                        onGrantConsent = { _, _, _, _, _ -> },
                        onRevokeConsent = {}
                    )
                    VlsLipSyncContinuityQcTab(
                        projectId = "proj-ui-16",
                        sceneNumber = 1,
                        workspace = snapshot,
                        onRunLipSync = { _, _, _, _, _ -> },
                        onRunContinuityAndQc = { qcClicked = true }
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Module 1: Supreme AI Dialogue Director").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vls_generate_dialogue_btn").performScrollTo().performClick()
        assertTrue(generateClicked)

        composeTestRule.onNodeWithTag("vls_save_voice_dna_btn").performScrollTo().performClick()
        assertTrue(saveVoiceClicked)

        composeTestRule.onNodeWithTag("vls_run_qc_btn").performScrollTo().performClick()
        assertTrue(qcClicked)
    }
}
