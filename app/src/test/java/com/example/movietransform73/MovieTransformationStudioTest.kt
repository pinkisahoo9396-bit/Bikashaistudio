package com.example.movietransform73

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ui.AppScreen
import com.example.ui.navigation.CinemaRouteMapper
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MovieTransformationStudioTest {

    private lateinit var context: Context
    private lateinit var analyzer: MovieIntelligenceAnalyzer
    private lateinit var repository: MovieTransformationRepository
    private lateinit var renderEngine: MovieTransformationRenderEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        analyzer = MovieIntelligenceAnalyzer()
        repository = MovieTransformationRepository(context, analyzer)
        renderEngine = MovieTransformationRenderEngine(context, analyzer)
    }

    private fun validBaseProject(): TransformationProject = TransformationProject(
        projectId = "m73_test_valid",
        title = "Adya Dawn Remix",
        mediaInfo = MovieMediaInfo(
            sourceUri = "content://media/external/video/media/1",
            originalCopyPath = "/tmp/sample.mp4",
            fileName = "sample.mp4",
            mimeType = "video/mp4",
            fileSizeBytes = 1024_000L,
            sha256 = "abc123",
            durationMs = 24_520L,
            width = 1280,
            height = 720,
            rotationDegrees = 0,
            bitrateBps = 1_000_000L,
            videoCodec = "video/avc",
            audioCodec = "audio/mp4a-latm",
            audioSampleRateHz = 44100,
            audioChannelCount = 2,
            hasVideoTrack = true,
            hasAudioTrack = true
        ),
        rightsAttestation = RightsAndConsentAttestation(
            ownsOrLicensedSourceMovie = true,
            rightsholderName = "Bikash Kumar Naik",
            noDeceptiveImpersonationConfirmed = true,
            noSexualDeepfakeConfirmed = true,
            noMinorIdentityManipulationConfirmed = true,
            syntheticMediaLabelEnabled = true,
            attestedAtMs = 1000L
        )
    )

    @Test
    fun safetyGate_allowsFullyAttestedProject() {
        val result = MovieTransformationSafetyGate.evaluate(validBaseProject())
        assertTrue("Expected attested project to pass, blockers=${result.blockers}", result.isAllowed)
        assertTrue(result.syntheticLabelText.contains("AI-Modified"))
    }

    @Test
    fun safetyGate_blocksMissingRightsAndSyntheticLabelDisabled() {
        val project = validBaseProject().copy(
            rightsAttestation = RightsAndConsentAttestation(
                ownsOrLicensedSourceMovie = false,
                rightsholderName = "",
                noDeceptiveImpersonationConfirmed = true,
                noSexualDeepfakeConfirmed = true,
                noMinorIdentityManipulationConfirmed = true,
                syntheticMediaLabelEnabled = false
            )
        )
        val result = MovieTransformationSafetyGate.evaluate(project)
        assertFalse(result.isAllowed)
        assertTrue(result.blockers.any { it.contains("rights attestation", ignoreCase = true) })
        assertTrue(result.blockers.any { it.contains("Synthetic", ignoreCase = true) })
    }

    @Test
    fun safetyGate_blocksProhibitedContentCategories() {
        val sexual = validBaseProject().copy(title = "deepfake porn edit")
        assertFalse(MovieTransformationSafetyGate.evaluate(sexual).isAllowed)

        val impersonate = validBaseProject().copy(
            vfxConfig = VfxLayerConfig(backgroundPrompt = "impersonate someone for scam")
        )
        assertFalse(MovieTransformationSafetyGate.evaluate(impersonate).isAllowed)

        val minor = validBaseProject().copy(title = "Swap minor child face")
        assertFalse(MovieTransformationSafetyGate.evaluate(minor).isAllowed)
    }

    @Test
    fun safetyGate_requiresConsentAndAdultConfirmationForRefPhotosAndVoices() {
        val withUnconsentedRef = validBaseProject().copy(
            characters = listOf(
                CharacterReferenceProfile(
                    characterId = "hero",
                    name = "Lead Hero",
                    role = CharacterRole.HERO,
                    referencePhotos = listOf(
                        ReferencePhoto(angle = ReferencePhotoAngle.FRONT_FACE, uriOrPath = "/tmp/h.jpg", displayName = "h.jpg")
                    ),
                    identityConsentAttested = false,
                    subjectIsConfirmedAdult = false
                )
            )
        )
        val refCheck = MovieTransformationSafetyGate.evaluate(withUnconsentedRef)
        assertFalse(refCheck.isAllowed)
        assertTrue(refCheck.blockers.any { it.contains("consent", ignoreCase = true) })
        assertTrue(refCheck.blockers.any { it.contains("adult", ignoreCase = true) })

        val withUnconsentedVoice = validBaseProject().copy(
            voiceTracks = listOf(
                VoiceTrackSpec(
                    title = "Hero Odia Line",
                    language = DialogueLanguage.ODIA,
                    dialogueText = "ନମସ୍କାର",
                    voiceConsentAttested = false,
                    speakerConsentName = ""
                )
            )
        )
        val voiceCheck = MovieTransformationSafetyGate.evaluate(withUnconsentedVoice)
        assertFalse(voiceCheck.isAllowed)
        assertTrue(voiceCheck.blockers.any { it.contains("voice consent", ignoreCase = true) })
    }

    @Test
    fun safeFilename_rejectsPathTraversal() {
        assertFalse(MovieTransformationSafetyGate.isSafeFileName("../evil.mp4"))
        assertFalse(MovieTransformationSafetyGate.isSafeFileName("sub/file.mp4"))
        assertFalse(MovieTransformationSafetyGate.isSafeFileName("sub\\file.mp4"))
        assertFalse(MovieTransformationSafetyGate.isSafeFileName("   "))
        assertTrue(MovieTransformationSafetyGate.isSafeFileName("hero_front_123.jpg"))
    }

    @Test
    fun analyzer_inspectsRealMission69Mp4AssetAndSegmentsScenes() = runTest {
        val mp4File = listOf(
            File("src/main/assets/mission69/adya_first_dawn_m69_genuine_ai_film.mp4"),
            File("app/src/main/assets/mission69/adya_first_dawn_m69_genuine_ai_film.mp4")
        ).firstOrNull { it.exists() }
        assertTrue("Mission 69 MP4 asset must exist for real analyzer verification", mp4File != null)

        val info = analyzer.inspectLocalFile(mp4File!!)
        assertTrue(info.hasVideoTrack)
        assertTrue("Expected positive MP4 duration, got ${info.durationMs}", info.durationMs > 20_000L)
        assertEquals(
            "2a0272f04153d5d58d2b759e4d5da48d0d8786066620641957115c9a3d181ea4",
            info.sha256
        )

        val scenes = analyzer.analyzeScenes(info)
        assertTrue("Expected at least 2 detected scenes, got ${scenes.size}", scenes.size >= 2)
        assertEquals(0L, scenes.first().startMs)
        assertEquals(info.durationMs, scenes.last().endMs)
    }

    @Test
    fun repository_roundTripsAllRolesPhotosMotionAndVoiceTracks() = runTest {
        val richProject = validBaseProject().copy(
            scenes = listOf(
                DetectedScene(sceneNumber = 1, title = "Scene 1", startMs = 0L, endMs = 10_000L, confidenceScore = 0.8f, detectionMethod = "FRAME_LUMA_HISTOGRAM")
            ),
            characters = listOf(
                CharacterReferenceProfile(
                    characterId = "role_hero",
                    name = "Aarav",
                    role = CharacterRole.HERO,
                    replacementScope = TransformationScope.FULL_BODY,
                    referencePhotos = listOf(
                        ReferencePhoto(angle = ReferencePhotoAngle.FRONT_FACE, uriOrPath = "/f.jpg", displayName = "f.jpg"),
                        ReferencePhoto(angle = ReferencePhotoAngle.FULL_BODY, uriOrPath = "/b.jpg", displayName = "b.jpg")
                    ),
                    identityConsentAttested = true,
                    subjectIsConfirmedAdult = true,
                    subjectConsentName = "Aarav Adult"
                ),
                CharacterReferenceProfile(characterId = "role_heroine", name = "Meera", role = CharacterRole.HEROINE),
                CharacterReferenceProfile(characterId = "role_villain", name = "Vikram", role = CharacterRole.VILLAIN),
                CharacterReferenceProfile(characterId = "role_supporting", name = "Rohan", role = CharacterRole.SUPPORTING),
                CharacterReferenceProfile(characterId = "role_background", name = "Crowd", role = CharacterRole.BACKGROUND)
            ),
            motionClips = listOf(
                MotionCaptureClip(label = "Walk Cycle", sourceUriOrPath = "/m.mp4", captureSource = "CAMERA_CAPTURE", durationMs = 5000L, keyframeCountEstimate = 120)
            ),
            voiceTracks = listOf(
                VoiceTrackSpec(title = "Hindi Line", language = DialogueLanguage.HINDI, emotion = VoiceEmotion.HEROIC, dialogueText = "शुरू करते हैं", voiceConsentAttested = true, speakerConsentName = "Bikash"),
                VoiceTrackSpec(title = "English Line", language = DialogueLanguage.ENGLISH, emotion = VoiceEmotion.CALM, dialogueText = "Stay steady", voiceConsentAttested = true, speakerConsentName = "Bikash"),
                VoiceTrackSpec(title = "Odia Line", language = DialogueLanguage.ODIA, emotion = VoiceEmotion.EMOTIONAL, dialogueText = "ଆଗକୁ ବଢ଼ନ୍ତୁ", voiceConsentAttested = true, speakerConsentName = "Bikash")
            )
        )

        repository.saveProject(richProject)
        val loaded = repository.loadProjects().firstOrNull { it.projectId == richProject.projectId }
        assertTrue("Saved project must reload cleanly", loaded != null)
        assertEquals(5, loaded!!.characters.size)
        assertEquals(2, loaded.characters.first().referencePhotos.size)
        assertEquals(1, loaded.motionClips.size)
        assertEquals(3, loaded.voiceTracks.size)
        assertEquals(DialogueLanguage.ODIA, loaded.voiceTracks.last().language)
    }

    @Test
    fun renderEngine_flagsHeavyGenerativeTasksForColabGpu() {
        val project = validBaseProject().copy(
            characters = listOf(
                CharacterReferenceProfile(
                    name = "Lead",
                    role = CharacterRole.HERO,
                    referencePhotos = listOf(
                        ReferencePhoto(angle = ReferencePhotoAngle.FRONT_FACE, uriOrPath = "/r.jpg", displayName = "r.jpg")
                    ),
                    identityConsentAttested = true,
                    subjectIsConfirmedAdult = true,
                    subjectConsentName = "Lead"
                )
            ),
            voiceTracks = listOf(
                VoiceTrackSpec(title = "Line 1", dialogueText = "Hello", voiceConsentAttested = true, speakerConsentName = "Lead")
            ),
            vfxConfig = VfxLayerConfig(
                enableFaceReplacement = true,
                enableFullBodyReplacement = true,
                enableCostumeChange = true,
                enableBackgroundReplacement = true,
                backgroundPrompt = "Futuristic Mumbai skyline at sunset",
                enableLipSyncAlignment = true
            )
        )
        val tasks = renderEngine.collectPendingCloudGpuTasks(project)
        assertEquals(5, tasks.size)
        assertTrue(tasks.all { it.contains("Colab T4", ignoreCase = true) })
    }

    @Test
    fun planner_blocksUnattestedProjectsAndParsesStructuredJson() = runTest {
        val planner = MovieTransformationPlanner()
        val blocked = planner.generateTransformationPlan(TransformationProject())
        assertTrue(blocked.isFailure)

        val sampleJson = """
            {
              "projectSummary": "Zero-cost consented remix plan",
              "continuityStrategy": "Lock hero facial ID and daylight balance",
              "gpuBatchStrategy": "Split into 10s chunks on free Colab T4",
              "safetyAuditNote": "All adult consents verified; synthetic label enabled",
              "scenePlans": [
                {
                  "sceneNumber": 1,
                  "characterDirective": "Replace hero face consistently",
                  "costumeAndHairDirective": "Navy jacket, short hair",
                  "lightingAndColorNote": "Warm twilight match",
                  "vfxAndMotionNote": "Track head pose from clip 1",
                  "audioLipSyncNote": "Align Hindi dialogue track",
                  "recommendedGpuModel": "LivePortrait + InsightFace",
                  "estimatedGpuMinutes": 6
                }
              ]
            }
        """.trimIndent()
        val parsed = planner.parsePlanJson(sampleJson, "gemini-4-hydrogen")
        assertEquals("gemini-4-hydrogen", parsed.modelUsed)
        assertEquals(1, parsed.scenePlans.size)
        assertEquals(6, parsed.scenePlans.first().estimatedGpuMinutes)
    }

    @Test
    fun routeMapper_resolvesMovieTransformationStudio() {
        assertEquals(
            AppScreen.MOVIE_TRANSFORMATION_STUDIO,
            CinemaRouteMapper.resolveSupremeAiCeoRoute("MOVIE_TRANSFORMATION_STUDIO")
        )
        assertEquals(
            AppScreen.MOVIE_TRANSFORMATION_STUDIO,
            CinemaRouteMapper.resolveCompanyBrainRoute("MOVIE_TRANSFORM")
        )
    }

    @Test
    fun colabNotebook_isValidNbformatV4WithSafetyAndGpuChecks() {
        val nbFile = listOf(
            File("../notebooks/Mission73_MovieTransformation_ZeroCost_T4.ipynb"),
            File("notebooks/Mission73_MovieTransformation_ZeroCost_T4.ipynb")
        ).firstOrNull { it.exists() }
        assertTrue("Mission 73 Colab notebook must exist", nbFile != null)
        val raw = nbFile!!.readText()
        val json = JSONObject(raw)
        assertEquals(4, json.getInt("nbformat"))
        assertTrue(raw.contains("assert_consent"))
        assertTrue(raw.contains("nvidia-smi"))
        assertTrue(raw.contains("AI-Modified / Synthetic Media"))
    }

    @Test
    fun nlDirector_parsesStructuredCommandAndBlocksViolations() = runTest {
        val director = MovieNaturalLanguageDirector()
        val blocked = director.parseInstruction(
            "impersonate someone for scam without permission",
            validBaseProject()
        )
        assertTrue(blocked.isFailure)

        val cmdJson = """
            {
              "summary": "Replace hero with uploaded refs and align Hindi voice",
              "targetRoles": ["HERO"],
              "enableFaceReplacement": true,
              "enableFullBodyReplacement": true,
              "enableCostumeChange": false,
              "enableHairStyleChange": false,
              "enableBackgroundReplacement": false,
              "backgroundPrompt": "",
              "enableMotionTracking": true,
              "enableLipSyncAlignment": true,
              "preserveOriginalActingMovements": true,
              "preferredLanguage": "HINDI"
            }
        """.trimIndent()
        val parsed = director.parseCommandJson(cmdJson, "gemini-4-hydrogen")
        assertEquals(listOf(CharacterRole.HERO), parsed.targetRoles)
        assertTrue(parsed.enableFullBodyReplacement)
        assertEquals(DialogueLanguage.HINDI, parsed.preferredLanguage)
    }

    @Test
    fun gpuJobQueue_estimatesVramRetriesAndExportsColabBundleZip() = runTest {
        val mgr = MovieGpuJobQueueManager(context)
        val project = validBaseProject().copy(
            scenes = listOf(
                DetectedScene(sceneNumber = 1, title = "S1", startMs = 0L, endMs = 10_000L, confidenceScore = 0.8f, detectionMethod = "TEST"),
                DetectedScene(sceneNumber = 2, title = "S2", startMs = 10_000L, endMs = 24_520L, confidenceScore = 0.8f, detectionMethod = "TEST")
            ),
            vfxConfig = VfxLayerConfig(enableFaceReplacement = true, enableFullBodyReplacement = true, enableLipSyncAlignment = true)
        )
        val plan = mgr.buildGpuPlan(project)
        assertEquals(2, plan.sceneJobs.size)
        assertFalse(plan.paidBillingActivated)
        assertTrue(plan.peakEstimatedVramGb > 0.0)
        assertTrue(plan.fitsFreeColabT4_15Gb)

        val retried = mgr.retryFailedJob(plan.sceneJobs.first())
        assertEquals(1, retried.retryCount)
        assertEquals(GpuJobState.QUEUED, retried.state)

        val zipRes = mgr.exportColabJobBundleZip(project)
        assertTrue("Expected bundle ZIP export to succeed", zipRes.isSuccess)
        val zipFile = zipRes.getOrThrow()
        assertTrue(zipFile.exists() && zipFile.length() > 0L)
    }

    @Test
    fun qaEvaluator_returns14HonestChecksNeverFakingDevicePlayback() {
        val items = MovieTransformationQaEvaluator.evaluate(validBaseProject())
        assertEquals(14, items.size)
        val playbackItem = items.first { it.number == 13 }
        assertEquals(QaCheckStatus.PENDING_DEVICE_OR_GPU, playbackItem.status)
        val importItem = items.first { it.number == 1 }
        assertEquals(QaCheckStatus.PASS, importItem.status)
    }

    @Test
    fun characterIntelligence_estimatesUniqueTracksAccurately() {
        val detector = CharacterIntelligenceDetector()
        val obs = listOf(
            DetectedFaceObservation(1, 1000L, 0, 0.9f, 0.15f, 0.3f, 0.4f, "Close-Up Frontal", CharacterRole.HERO),
            DetectedFaceObservation(1, 1000L, 1, 0.85f, 0.14f, 0.7f, 0.4f, "Close-Up Frontal", CharacterRole.HEROINE),
            DetectedFaceObservation(2, 5000L, 0, 0.88f, 0.13f, 0.5f, 0.4f, "Medium Shot", CharacterRole.HERO)
        )
        assertEquals(2, detector.estimateUniqueTracks(obs))
    }

    @Test
    fun repository_deletesBiometricAndVoiceDataWithoutTouchingOriginalMovie() = runTest {
        val projectId = "m74_privacy_test"
        val origDir = File(context.filesDir, "movie_transformation_studio/originals/$projectId").apply { mkdirs() }
        val origMovie = File(origDir, "original_film.mp4").apply { writeText("original") }
        val refDir = File(context.filesDir, "movie_transformation_studio/character_refs/$projectId").apply { mkdirs() }
        File(refDir, "hero.jpg").writeText("ref")
        val voiceDir = File(context.filesDir, "movie_transformation_studio/voice_tracks/$projectId").apply { mkdirs() }
        File(voiceDir, "voice.m4a").writeText("voice")

        val deleted = repository.deleteBiometricAndVoiceData(projectId).getOrThrow()
        assertEquals(2, deleted)
        assertFalse(refDir.exists())
        assertFalse(voiceDir.exists())
        assertTrue("Original preserved movie must NOT be deleted", origMovie.exists())
    }
}
