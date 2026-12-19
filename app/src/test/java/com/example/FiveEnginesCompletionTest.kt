package com.example

import android.app.Application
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
import androidx.test.core.app.ApplicationProvider
import com.example.ai.GeminiScriptToCinemaService
import com.example.ai.providers.GenerationProviderRegistry
import com.example.data.local.*
import com.example.data.repository.ExportPresetRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.ScriptDraftRepository
import com.example.director.IntelligentProviderRouter
import com.example.engines.EngineController
import com.example.intelligence2.CinematographyAndPerformanceEngine
import com.example.intelligence2.HollywoodCameraMovement
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.screens.VlsLipSyncContinuityQcTab
import com.example.ui.theme.DarkCinematicTheme
import com.example.security.EncryptedSecretManager
import com.example.voice16.LocalAudioVideoMuxer
import com.example.voice16.VoiceLipSyncWorkspaceSnapshot
import com.example.testing.FirebaseTestIsolation
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FiveEnginesCompletionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var providerRegistry: GenerationProviderRegistry
    private lateinit var providerRouter: IntelligentProviderRouter

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        FirebaseTestIsolation.initIsolatedDefaultFirebaseApp(
            context = context,
            applicationId = "1:1234567890:android:fiveengines",
            projectId = "five-engines-test",
            apiKey = "test-api-key-only"
        )
        EncryptedSecretManager.getInstance(context).clearAllApiKeys()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        providerRegistry = GenerationProviderRegistry(database.providerConfigDao())
        providerRouter = IntelligentProviderRouter(context, providerRegistry, database.providerConfigDao())
    }

    @After
    fun tearDown() {
        EncryptedSecretManager.getInstance(context).clearAllApiKeys()
        database.close()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
    }

    @Test
    fun engine10_cinematographyLockedShotIsProtectedWhileUnlockedShotPersists() = runBlocking {
        val pid = "proj-cin-test"
        database.screenplayDao().insertAll(
            listOf(
                ScreenplaySceneEntity(
                    id = "$pid-s1",
                    projectId = pid,
                    sceneNumber = 1,
                    sceneTitle = "Skybridge Rain",
                    intExt = "EXT",
                    location = "SKYBRIDGE",
                    timeOfDay = "NIGHT",
                    characterNamesJson = "[\"AARA\"]",
                    actionDescription = "Rain sweeps across the neon catwalk as Aara sprints toward the relay.",
                    dialoguesJson = "[{\"character\":\"AARA\",\"line\":\"Keep moving!\"}]",
                    emotionalDirection = "Urgent Tension",
                    sceneTransition = "CUT"
                )
            )
        )

        val engine = CinematographyAndPerformanceEngine(database, providerRouter)
        val initialShots = engine.generateHollywoodShotIntelligence(pid)
        assertTrue(initialShots.size >= 4)

        val shot1 = initialShots.first { it.shotNumber == 1 }
        val shot2 = initialShots.first { it.shotNumber == 2 }

        database.creativeDecisionDao().upsertDecision(
            CreativeSuggestionDecisionEntity(
                projectId = pid,
                decisionId = shot1.shotId,
                domainCategory = "SHOT_SPEC",
                targetKey = shot1.shotId,
                status = "LOCKED",
                payloadJson = "{}",
                isLocked = true
            )
        )

        val lockEditResult = engine.updateEditableShotRecommendation(
            projectId = pid,
            shotId = shot1.shotId,
            movement = HollywoodCameraMovement.CRANE,
            angle = "High",
            lens = "18mm",
            lighting = "Hard Key",
            fps = 48,
            note = "Should fail because locked"
        )
        assertTrue("Locked shot must refuse edit", lockEditResult.isFailure)

        val editResult = engine.updateEditableShotRecommendation(
            projectId = pid,
            shotId = shot2.shotId,
            movement = HollywoodCameraMovement.TRACKING,
            angle = "Low Hero Tracking",
            lens = "50mm Anamorphic T1.5",
            lighting = "4800K 4:1 Rim Separation",
            fps = 60,
            note = "Follow Aara along rain catwalk"
        )
        assertTrue("Unlocked shot edit must persist", editResult.isSuccess)

        val reloaded = engine.generateHollywoodShotIntelligence(pid)
        val reloadedShot2 = reloaded.first { it.shotId == shot2.shotId }
        assertEquals(HollywoodCameraMovement.TRACKING, reloadedShot2.cameraMovementStyle)
        assertEquals("50mm Anamorphic T1.5", reloadedShot2.lensCharacteristics)
        assertEquals(60, reloadedShot2.recommendedFps)
        assertEquals("EDITED", reloadedShot2.status)
    }

    @Test
    fun viewModel_engine10And14TabRoutingAndCrossStudioHandoffsWork() {
        val firebaseApp = FirebaseApp.getInstance()
        val vm = CinemaStudioViewModel(
            application = app,
            engineController = EngineController(),
            exportPresetRepository = ExportPresetRepository(FirebaseFirestore.getInstance(firebaseApp), FirebaseAuth.getInstance(firebaseApp)),
            projectRepository = ProjectRepository(FirebaseFirestore.getInstance(firebaseApp), FirebaseAuth.getInstance(firebaseApp)),
            scriptDraftRepository = ScriptDraftRepository(FirebaseFirestore.getInstance(firebaseApp), FirebaseAuth.getInstance(firebaseApp)),
            characterDnaRepository = com.example.data.repository.CharacterDnaRepository(FirebaseFirestore.getInstance(firebaseApp), FirebaseAuth.getInstance(firebaseApp)),
            scriptToCinemaGenerator = GeminiScriptToCinemaService(),
            cinematicColorGradeAnalyzer = com.example.ai.GeminiCinematicColorGradeEngine(),
            encryptedSecretManager = EncryptedSecretManager.getInstance(app)
        )

        vm.navigateToEngine(10)
        assertEquals(AppScreen.CREATIVE_CONTROL_ROOM, vm.currentScreen.value)
        assertEquals(1, vm.creativeControlRoomInitialTab.value)

        vm.navigateToEngine(14)
        assertEquals(AppScreen.VOICE_LIPSYNC_CONTROL_ROOM, vm.currentScreen.value)
        assertEquals(4, vm.voiceLipSyncInitialTab.value)

        vm.openImageStudioWithHandoff(
            prompt = "Rain neon bridge wide establishing",
            aspectRatio = "2.39:1",
            sceneNumber = 1,
            shotNumber = 2
        )
        assertEquals(AppScreen.IMAGE_STUDIO, vm.currentScreen.value)
        val imgHandoff = vm.consumeImageHandoff()
        assertNotNull(imgHandoff)
        assertEquals("Rain neon bridge wide establishing", imgHandoff?.prompt)
        assertEquals("2.39:1", imgHandoff?.aspectRatio)
        assertEquals(1, imgHandoff?.sceneNumber)
        assertEquals(2, imgHandoff?.shotNumber)
        assertNull("Handoff must be one-shot consumed", vm.consumeImageHandoff())

        vm.openVideoStudioWithHandoff(
            prompt = "Slow push-in dolly shot",
            firstFrameUri = "file:///tmp/frame.png",
            cameraMovement = "Slow Dolly In",
            motionDescription = "Rain streaks + subtle breathing",
            aspectRatio = "16:9",
            sceneNumber = 1,
            shotNumber = 2
        )
        assertEquals(AppScreen.VIDEO_STUDIO, vm.currentScreen.value)
        val vidHandoff = vm.consumeVideoHandoff()
        assertNotNull(vidHandoff)
        assertEquals("file:///tmp/frame.png", vidHandoff?.firstFrameUri)
        assertEquals("Slow Dolly In", vidHandoff?.cameraMovement)
        assertEquals("Rain streaks + subtle breathing", vidHandoff?.motionDescription)
        assertNull(vm.consumeVideoHandoff())
    }

    @Test
    fun localAudioVideoMuxer_missingFilesFailHonestlyWithoutFabricatingMp4() = runBlocking {
        val muxer = LocalAudioVideoMuxer(context)
        val outMp4 = File(context.cacheDir, "should_not_exist_mux.mp4")
        if (outMp4.exists()) outMp4.delete()

        val result = muxer.muxVideoWithAudio(
            videoUriOrPath = "/non/existent/video.mp4",
            audioUriOrPath = "/non/existent/audio.wav",
            outputFile = outMp4
        )
        assertTrue("Missing video/audio must fail cleanly", result.isFailure)
        assertFalse("Fake MP4 must not be created on failure", outMp4.exists())
    }

    @Test
    fun ui_vlsLipSyncContinuityQcTab_supportsAssetQuickPickAndLocalMuxCallback() {
        var configClicked = false
        var muxCaptured: Triple<String?, String, String>? = null

        val sampleVideo = GeneratedAssetEntity(
            assetId = "vid-01",
            projectId = "proj-ui",
            sceneId = "scene-1",
            sceneNumber = 1,
            shotNumber = 1,
            title = "S1 Hero Rain Shot",
            mediaType = "VIDEO",
            assetUri = "/tmp/s1_hero.mp4",
            thumbnailUri = null,
            providerName = "On-Device MediaCodec",
            prompt = "Hero in rain",
            aspectRatio = "16:9",
            resolution = "720p",
            durationSeconds = 4,
            createdAt = 1L,
            isApproved = true
        )
        val sampleLine = DialogueLineItemEntity(
            lineId = "line-1",
            projectId = "proj-ui",
            sceneNumber = 1,
            speakingOrder = 1,
            characterId = "char-aara",
            characterName = "AARA",
            voiceProfileId = "vp-aara",
            language = "Hindi",
            primaryText = "हम सिग्नल को रोक सकते हैं।",
            hindiText = "हम सिग्नल को रोक सकते हैं।",
            englishText = "We can stop the signal.",
            odiaText = "ଆମେ ସିଗନାଲ୍ ରୋକିପାରିବା।",
            deliveryStyle = "Confident",
            emotionalState = "Determination",
            listeningCharacterName = "DEV",
            audioProviderId = "android-tts-local",
            audioFileUri = "/tmp/s1_line1.wav",
            audioStatus = "LOCAL_TTS_SYNTHESIZED",
            startTimeMs = 0L,
            endTimeMs = 2400L,
            durationMs = 2400L,
            approvalStatus = "APPROVED"
        )
        val snapshot = VoiceLipSyncWorkspaceSnapshot(
            dialogueLines = listOf(sampleLine)
        )

        composeTestRule.setContent {
            DarkCinematicTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    VlsLipSyncContinuityQcTab(
                        projectId = "proj-ui",
                        sceneNumber = 1,
                        workspace = snapshot,
                        onRunLipSync = { _, _, _, _, _ -> },
                        onRunContinuityAndQc = {},
                        availableVideoAssets = listOf(sampleVideo),
                        onOpenProviderSettings = { configClicked = true },
                        onMuxTrackLocal = { lineId, _, vPath, aPath ->
                            muxCaptured = Triple(lineId, vPath, aPath)
                        }
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("S1 Hero Rain Shot").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vls_pick_video_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vls_pick_audio_btn").assertIsDisplayed()

        composeTestRule.onNodeWithTag("vls_configure_lipsync_btn").performScrollTo().performClick()
        assertTrue(configClicked)

        composeTestRule.onNodeWithTag("vls_mux_track_local_btn").performScrollTo().performClick()
        assertEquals(Triple("line-1", "/tmp/s1_hero.mp4", "/tmp/s1_line1.wav"), muxCaptured)
    }
}
