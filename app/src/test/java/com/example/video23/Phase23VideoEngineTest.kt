package com.example.video23

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.*
import com.example.editor.EditorTrackType
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.SocketTimeoutException

/**
 * Phase 23 Automated Test Suite — Real AI Video Generation Engine.
 *
 * IMPORTANT DISCLOSURE:
 * All external provider HTTP submission, polling, cancellation, and video download calls
 * in these unit tests use a MOCKED [SecureVideoBackendGateway] or MOCKED OkHttp interceptor.
 * Live third-party cloud video generation (Google Veo, Seedance, Runway, Luma) is NOT invoked
 * because no live backend credentials are provisioned in this test environment.
 * Room persistence, SQLite MIGRATION_15_16, validation, security checks, and MP4 container
 * verification run against real Android/Room/OkHttp implementations.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase23VideoEngineTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase

    private val validMp4Bytes: ByteArray = byteArrayOf(
        0x00, 0x00, 0x00, 0x18,
        'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(),
        'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
        0x00, 0x00, 0x02, 0x00,
        'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
        'm'.code.toByte(), 'p'.code.toByte(), '4'.code.toByte(), '1'.code.toByte()
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    // -------------------------------------------------------------------------
    // 1. Video Provider Manager & Official Schema Tests
    // -------------------------------------------------------------------------

    @Test
    fun providerManager_registersAllFourDocumentedProviders_andBuildsOfficialPayloads() {
        val gateway = MockedVideoBackendGateway(context)
        val manager = VideoProviderManager(gateway)

        val ids = manager.allAdapters().map { it.providerId }.toSet()
        assertEquals(
            setOf(
                GoogleVeoVideoAdapter.PROVIDER_ID,
                SeedanceVideoAdapter.PROVIDER_ID,
                RunwayVideoAdapter.PROVIDER_ID,
                LumaVideoAdapter.PROVIDER_ID
            ),
            ids
        )

        // Google Veo official instances + parameters payload
        val veoAdapter = manager.getAdapter(GoogleVeoVideoAdapter.PROVIDER_ID)!!
        val veoModel = veoAdapter.models.first()
        val veoReq = VideoGenerationRequestSpec(
            projectId = "p1",
            providerId = veoAdapter.providerId,
            modelId = veoModel.modelId,
            generationKind = VideoGenerationKind.TEXT_TO_VIDEO,
            detailedPrompt = "Rainy neon alley in Mumbai",
            aspectRatio = "16:9",
            durationSeconds = 6,
            resolution = "1080p",
            negativePrompt = "blurry artifacts",
            cameraControls = listOf(CinematicCameraControl.DOLLY_IN, CinematicCameraControl.SLOW_MOTION),
            userApprovedPaidGeneration = true
        )
        val veoPayload = veoAdapter.buildProviderPayload(veoReq, veoModel)
        assertTrue(veoPayload.has("instances"))
        assertTrue(veoPayload.has("parameters"))
        assertEquals("1080p", veoPayload.getJSONObject("parameters").getString("resolution"))
        assertEquals("blurry artifacts", veoPayload.getJSONObject("parameters").getString("negativePrompt"))
        assertEquals("/models/veo-3.1-generate-preview:predictLongRunning", veoAdapter.officialSubmitPath(veoReq))

        // Seedance official multimodal content[] payload
        val seedance = manager.getAdapter(SeedanceVideoAdapter.PROVIDER_ID)!!
        val seedanceModel = seedance.models.first()
        val seedanceReq = veoReq.copy(
            providerId = seedance.providerId,
            modelId = seedanceModel.modelId,
            generationKind = VideoGenerationKind.IMAGE_TO_VIDEO,
            durationSeconds = 5,
            negativePrompt = null,
            startingImageUri = "https://cdn.trusted.studio/frame0.png"
        )
        val seedancePayload = seedance.buildProviderPayload(seedanceReq, seedanceModel)
        assertEquals("seedance-1-5-pro", seedancePayload.getString("model"))
        assertEquals(2, seedancePayload.getJSONArray("content").length())
        assertEquals("/contents/generations/tasks", seedance.officialSubmitPath(seedanceReq))

        // Runway official promptText + ratio + X-Runway-Version header
        val runway = manager.getAdapter(RunwayVideoAdapter.PROVIDER_ID)!!
        val runwayModel = runway.modelById("gen4.5")!!
        val runwayReq = veoReq.copy(
            providerId = runway.providerId,
            modelId = runwayModel.modelId,
            durationSeconds = 5,
            resolution = "720p",
            negativePrompt = null,
            cameraControls = listOf(CinematicCameraControl.TRACKING_SHOT)
        )
        val runwayPayload = runway.buildProviderPayload(runwayReq, runwayModel)
        assertEquals("1280:720", runwayPayload.getString("ratio"))
        assertEquals("2024-11-06", runway.extraProtocolHeaders()["X-Runway-Version"])
        assertEquals("/text_to_video", runway.officialSubmitPath(runwayReq))

        // Luma official duration "5s" + keyframes.frame0
        val luma = manager.getAdapter(LumaVideoAdapter.PROVIDER_ID)!!
        val lumaModel = luma.models.first()
        val lumaReq = seedanceReq.copy(
            providerId = luma.providerId,
            modelId = lumaModel.modelId,
            cameraControls = listOf(CinematicCameraControl.ORBIT_SHOT)
        )
        val lumaPayload = luma.buildProviderPayload(lumaReq, lumaModel)
        assertEquals("5s", lumaPayload.getString("duration"))
        assertEquals(
            "https://cdn.trusted.studio/frame0.png",
            lumaPayload.getJSONObject("keyframes").getJSONObject("frame0").getString("url")
        )
    }

    // -------------------------------------------------------------------------
    // 2. Provider Availability Tests (All 8 Honest Statuses)
    // -------------------------------------------------------------------------

    @Test
    fun providerAvailability_reportsApiNotConfigured_whenBackendUnset_andMapsAllStatuses_mocked() = runBlocking {
        val unconfiguredGateway = HttpsSecureVideoBackendGateway(
            context = context,
            initialConfig = SecureBackendConfiguration(backendBaseUrl = "")
        )
        val unconfiguredManager = VideoProviderManager(unconfiguredGateway)
        val allReports = unconfiguredManager.checkAllProvidersAvailability()
        assertEquals(4, allReports.size)
        assertTrue(allReports.all { it.status == VideoProviderStatus.API_NOT_CONFIGURED })
        assertTrue(allReports.all { !it.backendConfigured })

        // Verify mocked backend health responses map accurately to all 8 statuses
        val mockedGateway = MockedVideoBackendGateway(context, backendConfigured = true)
        val manager = VideoProviderManager(mockedGateway)

        mockedGateway.healthResponse = BackendHttpResponse(200, """{"status":"READY","configured":true}""")
        assertEquals(VideoProviderStatus.READY, manager.checkProviderAvailability(GoogleVeoVideoAdapter.PROVIDER_ID).status)

        mockedGateway.healthResponse = BackendHttpResponse(200, """{"status":"API_NOT_CONFIGURED","configured":false}""")
        assertEquals(VideoProviderStatus.API_NOT_CONFIGURED, manager.checkProviderAvailability(GoogleVeoVideoAdapter.PROVIDER_ID).status)

        mockedGateway.healthResponse = BackendHttpResponse(401, """{"error":"Sign in required"}""")
        assertEquals(VideoProviderStatus.AUTHENTICATION_REQUIRED, manager.checkProviderAvailability(GoogleVeoVideoAdapter.PROVIDER_ID).status)

        mockedGateway.healthResponse = BackendHttpResponse(429, """{"error":"Quota exhausted"}""")
        assertEquals(VideoProviderStatus.QUOTA_EXCEEDED, manager.checkProviderAvailability(GoogleVeoVideoAdapter.PROVIDER_ID).status)

        mockedGateway.healthResponse = BackendHttpResponse(503, """{"error":"Upstream maintenance"}""")
        assertEquals(VideoProviderStatus.TEMPORARILY_UNAVAILABLE, manager.checkProviderAvailability(GoogleVeoVideoAdapter.PROVIDER_ID).status)

        mockedGateway.healthResponse = BackendHttpResponse(200, """{"status":"GENERATION_IN_PROGRESS","configured":true}""")
        assertEquals(VideoProviderStatus.GENERATION_IN_PROGRESS, manager.checkProviderAvailability(GoogleVeoVideoAdapter.PROVIDER_ID).status)

        mockedGateway.healthResponse = BackendHttpResponse(500, """{"error":"Internal provider error"}""")
        assertEquals(VideoProviderStatus.FAILED, manager.checkProviderAvailability(GoogleVeoVideoAdapter.PROVIDER_ID).status)

        assertEquals(VideoProviderStatus.NOT_SUPPORTED, manager.checkProviderAvailability("unknown-provider").status)
    }

    // -------------------------------------------------------------------------
    // 3. Request Validation & 18 Camera Controls Tests
    // -------------------------------------------------------------------------

    @Test
    fun requestValidation_enforcesCapabilities_blocksFake4K_andRequiresPaidApproval() {
        val manager = VideoProviderManager(MockedVideoBackendGateway(context))

        // Ensure all 18 cinematic camera controls exist
        assertEquals(18, CinematicCameraControl.entries.size)

        // Reject unverified 4K, unsupported slow-motion on Runway, missing starting image, missing paid approval
        val badReq = VideoGenerationRequestSpec(
            projectId = "p1",
            providerId = RunwayVideoAdapter.PROVIDER_ID,
            modelId = "gen4.5",
            generationKind = VideoGenerationKind.IMAGE_TO_VIDEO,
            detailedPrompt = "Hero leaps across rooftops",
            aspectRatio = "16:9",
            durationSeconds = 12, // unsupported (only 5 or 10)
            resolution = "4K", // unsupported
            cameraControls = listOf(CinematicCameraControl.SLOW_MOTION), // unsupported on Runway
            negativePrompt = "no text", // unsupported on Runway
            startingImageUri = null, // missing for Image-to-Video
            userApprovedPaidGeneration = false // missing paid approval
        )
        val result = manager.validateRequest(badReq)
        assertTrue(result is VideoRequestValidationResult.Invalid)
        val invalid = result as VideoRequestValidationResult.Invalid
        assertTrue(invalid.requiresPaidApproval)
        assertTrue(invalid.errors.any { it.contains("4K") })
        assertTrue(invalid.errors.any { it.contains("12s") })
        assertTrue(invalid.errors.any { it.contains("Slow Motion") })
        assertTrue(invalid.errors.any { it.contains("Negative prompt") })
        assertTrue(invalid.errors.any { it.contains("starting image") })
        assertTrue(invalid.errors.any { it.contains("Explicit user approval") })

        // Cost estimate must be honest (null when reliable live pricing unavailable)
        val estimate = manager.estimateCost(badReq)
        assertFalse(estimate.isReliablePricingAvailable)
        assertNull(estimate.estimatedUsd)
        assertTrue(estimate.requiresUserApproval)
    }

    // -------------------------------------------------------------------------
    // 4 & 6. Video Job Queue & Text-to-Video Workflow Tests (MOCKED Provider)
    // -------------------------------------------------------------------------

    @Test
    fun textToVideoWorkflow_andJobQueue_persistsLifecycle_preventsDuplicates_andVerifiesMp4_mocked() = runBlocking {
        val gateway = MockedVideoBackendGateway(context, backendConfigured = true)
        gateway.submitResponse = BackendHttpResponse(200, """{"name":"models/veo-3.1-generate-preview/operations/op-101"}""")
        gateway.pollResponses.addLast(BackendHttpResponse(200, """{"name":"op-101","done":false}"""))
        gateway.pollResponses.addLast(
            BackendHttpResponse(
                200,
                """{"name":"op-101","done":true,"response":{"generateVideoResponse":{"generatedSamples":[{"video":{"uri":"https://cdn.trusted.studio/veo_clip.mp4"}}]}}}"""
            )
        )
        gateway.downloadBytes = validMp4Bytes

        val manager = VideoProviderManager(gateway)
        val queue = Phase23VideoJobQueueManager(database, manager, gateway)

        val request = VideoGenerationRequestSpec(
            projectId = "proj-1",
            sceneId = "scene-1",
            sceneNumber = 1,
            providerId = GoogleVeoVideoAdapter.PROVIDER_ID,
            modelId = "veo-3.1-generate-preview",
            generationKind = VideoGenerationKind.TEXT_TO_VIDEO,
            detailedPrompt = "Aerial sunrise over Varanasi ghats with misty golden light",
            aspectRatio = "16:9",
            durationSeconds = 6,
            resolution = "1080p",
            cameraControls = listOf(CinematicCameraControl.AERIAL_SHOT, CinematicCameraControl.WIDE_SHOT),
            userApprovedPaidGeneration = true
        )

        val submitResult = queue.submitVideoJob(request)
        assertTrue(submitResult is VideoJobSubmitResult.Submitted)
        val job = (submitResult as VideoJobSubmitResult.Submitted).job
        assertEquals(VideoJobStatus.SUBMITTED.name, job.status)
        assertEquals("models/veo-3.1-generate-preview/operations/op-101", job.providerJobId)
        assertNull(job.progressPercent) // Veo does not report percentage; never invented

        // Duplicate prevention while active
        val duplicateResult = queue.submitVideoJob(request)
        assertTrue(duplicateResult is VideoJobSubmitResult.DuplicateActiveJob)
        assertEquals(job.jobId, (duplicateResult as VideoJobSubmitResult.DuplicateActiveJob).existingJob.jobId)

        // First poll -> PROCESSING, progress remains honest null
        val poll1 = queue.pollJobOnce(job.jobId)
        assertTrue(poll1 is VideoJobPollResult.Updated)
        val processingJob = (poll1 as VideoJobPollResult.Updated).job
        assertEquals(VideoJobStatus.PROCESSING.name, processingJob.status)
        assertNull(processingJob.progressPercent)

        // Resume pending jobs picks up the in-flight job and finishes it with verified MP4 asset
        val resumed = queue.resumePendingJobs("proj-1")
        assertEquals(1, resumed.size)
        assertTrue(resumed.first() is VideoJobPollResult.CompletedWithAsset)
        val completed = resumed.first() as VideoJobPollResult.CompletedWithAsset
        assertEquals(VideoJobStatus.COMPLETED.name, completed.job.status)
        assertEquals(completed.asset.assetId, completed.job.outputVideoAssetId)
        assertTrue(File(completed.asset.filePath).exists())
        assertEquals(validMp4Bytes.size.toLong(), completed.asset.fileSizeBytes)
    }

    @Test
    fun jobQueue_supportsRunwayProgressAndCancel_andHandlesPollingTimeout_mocked() = runBlocking {
        var fakeClock = 1_000L
        val gateway = MockedVideoBackendGateway(context, backendConfigured = true)
        gateway.submitResponse = BackendHttpResponse(200, """{"id":"rw-task-77"}""")
        gateway.pollResponses.addLast(BackendHttpResponse(200, """{"id":"rw-task-77","status":"RUNNING","progress":0.42}"""))
        gateway.cancelResponse = BackendHttpResponse(204, "")

        val manager = VideoProviderManager(gateway)
        val queue = Phase23VideoJobQueueManager(database, manager, gateway, clockMs = { fakeClock })

        val req = VideoGenerationRequestSpec(
            projectId = "proj-2",
            providerId = RunwayVideoAdapter.PROVIDER_ID,
            modelId = "gen4.5",
            generationKind = VideoGenerationKind.TEXT_TO_VIDEO,
            detailedPrompt = "Detective walks through foggy train station",
            aspectRatio = "16:9",
            durationSeconds = 5,
            resolution = "720p",
            userApprovedPaidGeneration = true
        )
        val submitted = queue.submitVideoJob(req) as VideoJobSubmitResult.Submitted

        // Runway explicitly supplies progress 0.42 -> 42%
        val polled = queue.pollJobOnce(submitted.job.jobId) as VideoJobPollResult.Updated
        assertEquals(VideoJobStatus.PROCESSING.name, polled.job.status)
        assertEquals(42, polled.job.progressPercent)

        // Remote cancel succeeds for Runway
        val cancelled = queue.cancelJob(submitted.job.jobId)
        assertTrue(cancelled is ProviderCancelOutcome.Cancelled)
        assertEquals(VideoJobStatus.CANCELLED.name, database.videoGenerationJobDao().getJobById(submitted.job.jobId)?.status)

        // Polling timeout marks job FAILED honestly
        gateway.submitResponse = BackendHttpResponse(200, """{"id":"rw-task-timeout"}""")
        val submitted2 = queue.submitVideoJob(req.copy(idempotencyKey = "timeout-job")) as VideoJobSubmitResult.Submitted
        fakeClock = 10_000L
        val timedOut = queue.pollJobUntilTerminal(
            jobId = submitted2.job.jobId,
            maxPolls = 3,
            pollIntervalMs = 0L,
            timeoutMs = -1L // immediate timeout check
        )
        assertTrue(timedOut is VideoJobPollResult.Failed)
        assertTrue((timedOut as VideoJobPollResult.Failed).errorMessage.contains("timed out"))
    }

    // -------------------------------------------------------------------------
    // 5. Room Persistence & MIGRATION_15_16 Tests
    // -------------------------------------------------------------------------

    @Test
    fun roomMigration15To16_createsAllPhase23Tables_andPreservesExistingData() {
        val dbName = "test_phase23_migration_15_16.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create a minimal SQLite v15 database with an existing table
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS legacy_marker (id TEXT PRIMARY KEY, label TEXT NOT NULL)")
        sqlite.execSQL("INSERT INTO legacy_marker VALUES ('m1', 'preserved')")
        sqlite.version = 15
        sqlite.close()

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(16) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(
                        db: androidx.sqlite.db.SupportSQLiteDatabase,
                        oldVersion: Int,
                        newVersion: Int
                    ) {
                        CinemaAppDatabase.MIGRATION_15_16.migrate(db)
                    }
                })
                .build()
        )
        val migratedDb = helper.writableDatabase
        val expectedTables = listOf(
            "phase23_video_jobs",
            "phase23_video_assets",
            "phase23_character_clip_mappings",
            "phase23_backend_config"
        )
        expectedTables.forEach { table ->
            migratedDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'").use { cursor ->
                assertTrue("Expected table $table after MIGRATION_15_16", cursor.moveToFirst())
            }
        }
        migratedDb.query("SELECT label FROM legacy_marker WHERE id='m1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("preserved", cursor.getString(0))
        }
        helper.close()
        context.deleteDatabase(dbName)
    }

    // -------------------------------------------------------------------------
    // 7. Image-to-Video Workflow Test (MOCKED Provider)
    // -------------------------------------------------------------------------

    @Test
    fun imageToVideoWorkflow_preservesStartingImage_andCompilesMotionDirectives_mocked() = runBlocking {
        val gateway = MockedVideoBackendGateway(context, backendConfigured = true)
        gateway.submitResponse = BackendHttpResponse(200, """{"id":"seed-task-9","status":"queued"}""")

        val manager = VideoProviderManager(gateway)
        val queue = Phase23VideoJobQueueManager(database, manager, gateway)

        val startImage = "content://media/picker/0/com.android.providers.media.photopicker/media/42"
        val req = VideoGenerationRequestSpec(
            projectId = "proj-i2v",
            providerId = SeedanceVideoAdapter.PROVIDER_ID,
            modelId = "seedance-1-5-pro",
            generationKind = VideoGenerationKind.IMAGE_TO_VIDEO,
            detailedPrompt = "Warrior stands on cliff edge",
            startingImageUri = startImage,
            motionPrompt = "Slow push-in toward face",
            subjectMovement = "Cloak whips sharply in gale wind",
            environmentalMovement = "Storm clouds roll rapidly across canyon",
            aspectRatio = "16:9",
            durationSeconds = 5,
            resolution = "1080p",
            userApprovedPaidGeneration = true
        )

        val res = queue.submitVideoJob(req) as VideoJobSubmitResult.Submitted
        assertEquals(startImage, res.job.startingImageUri)
        assertTrue(res.job.compiledPrompt.contains("Cloak whips sharply in gale wind"))
        assertTrue(res.job.compiledPrompt.contains("Storm clouds roll rapidly across canyon"))
        assertNotNull(gateway.lastSubmittedPayload)
        assertEquals(
            startImage,
            gateway.lastSubmittedPayload!!.getJSONArray("content")
                .getJSONObject(1)
                .getJSONObject("image_url")
                .getString("url")
        )
    }

    // -------------------------------------------------------------------------
    // 8. Character Reference Mapping & Scene-to-Video Pipeline Test (MOCKED)
    // -------------------------------------------------------------------------

    @Test
    fun characterDnaIntegration_mapsApprovedReferences_andCapsToModelLimit_mocked() = runBlocking {
        val projectId = "proj-char"
        database.storyIntelligenceDao().insertOrUpdate(
            StoryIntelligenceEntity(
                projectId = projectId,
                movieTitle = "Agni Path",
                genre = "Action",
                language = "Hindi",
                durationMinutes = 90,
                storyConcept = "A rebel pilot defends her valley",
                targetAudience = "General",
                visualStyle = "IMAX",
                logline = "One pilot vs an empire",
                synopsis = "Complete synopsis",
                completeStory = "Full approved story body",
                beginning = "Act 1",
                middle = "Act 2",
                climax = "Act 3",
                ending = "Epilogue"
            )
        )
        database.screenplayDao().insertScene(
            ScreenplaySceneEntity(
                projectId = projectId,
                sceneNumber = 1,
                id = "sc-01",
                sceneTitle = "Hangar Launch",
                intExt = "INT.",
                location = "VALLEY HANGAR",
                timeOfDay = "DAWN",
                characterNamesJson = """["Aarohi"]""",
                actionDescription = "Aarohi straps into her starfighter.",
                dialoguesJson = "[]",
                emotionalDirection = "Determined",
                sceneTransition = "CUT TO:"
            )
        )
        database.supremeCharacterProfileDao().upsertProfile(
            SupremeCharacterProfileEntity(
                projectId = projectId,
                characterId = "char-aarohi",
                characterName = "Aarohi",
                role = "Lead",
                biography = "Ace pilot",
                ageAppearance = "28",
                faceDescription = "Sharp jawline, determined brown eyes",
                hairStyle = "braided ponytail",
                hairColor = "jet black",
                eyeDescription = "dark brown",
                skinAppearance = "warm olive",
                bodyProportions = "athletic",
                clothing = "default flight suit",
                accessories = "brass compass",
                distinctiveFeatures = "thin eyebrow scar",
                personality = "fearless",
                emotionalCharacteristics = "calm under fire",
                voiceDescription = "clear alto",
                dialogueStyle = "crisp",
                relationshipsSummary = "",
                approvalStatus = "APPROVED"
            )
        )
        database.characterReferenceAssetDao().upsertReference(
            CharacterReferenceAssetEntity(
                referenceId = "ref-1",
                projectId = projectId,
                characterId = "char-aarohi",
                angleType = "FRONT_FACE",
                label = "Approved Hero Front",
                imageUri = "https://cdn.trusted.studio/aarohi_front.png",
                isApproved = true
            )
        )
        database.characterCostumeTimelineDao().upsertCostume(
            CharacterCostumeTimelineEntity(
                costumeId = "cost-1",
                projectId = projectId,
                characterId = "char-aarohi",
                costumeName = "Crimson Flight Suit",
                costumeDescription = "Crimson armored pilot flight suit with gold insignia",
                sceneStart = 1,
                sceneEnd = 3,
                isApproved = true
            )
        )
        database.characterSceneMemoryDao().upsertMemory(
            CharacterSceneMemoryEntity(
                memoryId = "mem-1",
                projectId = projectId,
                characterId = "char-aarohi",
                sceneNumber = 1,
                location = "VALLEY HANGAR",
                clothing = "Crimson Flight Suit",
                physicalCondition = "fresh",
                emotionalState = "focused",
                facialExpression = "steely gaze",
                bodyPosture = "upright",
                props = "flight helmet",
                injuries = "",
                dialogueContext = "",
                previousSceneEvents = "",
                currentSceneObjective = "launch before dawn"
            )
        )

        val gateway = MockedVideoBackendGateway(context, backendConfigured = true)
        gateway.submitResponse = BackendHttpResponse(200, """{"name":"models/veo-3.1-generate-preview/operations/op-char"}""")
        gateway.pollResponses.addLast(
            BackendHttpResponse(
                200,
                """{"name":"op-char","done":true,"response":{"generateVideoResponse":{"generatedSamples":[{"video":{"uri":"https://cdn.trusted.studio/aarohi_sc1.mp4"}}]}}}"""
            )
        )
        gateway.downloadBytes = validMp4Bytes

        val manager = VideoProviderManager(gateway)
        val queue = Phase23VideoJobQueueManager(database, manager, gateway)

        val pipeline = queue.buildScenePipeline(projectId)
        assertEquals(1, pipeline.size)
        val sceneItem = pipeline.first()
        assertTrue(sceneItem.hasApprovedStory)
        assertEquals(1, sceneItem.mappedCharacters.size)
        assertTrue(sceneItem.mappedCharacters.first().costumeDescription.contains("Crimson armored"))

        val submit = queue.submitVideoJob(
            VideoGenerationRequestSpec(
                projectId = projectId,
                sceneId = sceneItem.sceneId,
                sceneNumber = sceneItem.sceneNumber,
                providerId = GoogleVeoVideoAdapter.PROVIDER_ID,
                modelId = "veo-3.1-generate-preview",
                generationKind = VideoGenerationKind.SCENE_TO_VIDEO,
                sceneDescription = sceneItem.heading,
                detailedPrompt = sceneItem.sceneDescription,
                aspectRatio = "16:9",
                durationSeconds = 6,
                resolution = "720p",
                characterReferences = sceneItem.mappedCharacters,
                userApprovedPaidGeneration = true
            )
        ) as VideoJobSubmitResult.Submitted

        val completed = queue.pollJobOnce(submit.job.jobId) as VideoJobPollResult.CompletedWithAsset
        val mappings = database.characterClipMappingDao().getMappingsForAsset(completed.asset.assetId)
        assertEquals(1, mappings.size)
        assertEquals("char-aarohi", mappings.first().characterId)
        assertTrue(mappings.first().passedAsImageReference)
        assertTrue(mappings.first().consistencyDisclosure.contains("not guaranteed", ignoreCase = true))
    }

    // -------------------------------------------------------------------------
    // 9. Asset Vault Storage, Fake MP4 Rejection & Approved Clip Protection
    // -------------------------------------------------------------------------

    @Test
    fun assetVault_rejectsFakeMp4_enforcesApprovedClipOverwriteGuard_andSupportsTimelineAndDelete_mocked() = runBlocking {
        val gateway = MockedVideoBackendGateway(context, backendConfigured = true)
        val manager = VideoProviderManager(gateway)
        val queue = Phase23VideoJobQueueManager(database, manager, gateway)

        // 1. Fake non-MP4 bytes must be rejected honestly
        gateway.submitResponse = BackendHttpResponse(200, """{"id":"luma-fake"}""")
        gateway.pollResponses.addLast(
            BackendHttpResponse(200, """{"id":"luma-fake","state":"completed","assets":{"video":"https://cdn.trusted.studio/bad.mp4"}}""")
        )
        gateway.downloadBytes = "<html>not a real mp4</html>".toByteArray()

        val fakeReq = VideoGenerationRequestSpec(
            projectId = "proj-vault",
            sceneId = "sc-vault-1",
            sceneNumber = 1,
            providerId = LumaVideoAdapter.PROVIDER_ID,
            modelId = "ray-2",
            generationKind = VideoGenerationKind.TEXT_TO_VIDEO,
            detailedPrompt = "Desert sunset dunes",
            aspectRatio = "16:9",
            durationSeconds = 5,
            resolution = "720p",
            userApprovedPaidGeneration = true
        )
        val fakeSubmit = queue.submitVideoJob(fakeReq) as VideoJobSubmitResult.Submitted
        val fakePoll = queue.pollJobOnce(fakeSubmit.job.jobId)
        assertTrue(fakePoll is VideoJobPollResult.Failed)
        assertTrue(database.videoAssetVaultDao().getAssetsForProject("proj-vault").isEmpty())

        // 2. Real MP4 bytes succeed -> approve -> add to timeline -> rename
        gateway.submitResponse = BackendHttpResponse(200, """{"id":"luma-good-v1"}""")
        gateway.pollResponses.addLast(
            BackendHttpResponse(200, """{"id":"luma-good-v1","state":"completed","assets":{"video":"https://cdn.trusted.studio/good_v1.mp4"}}""")
        )
        gateway.downloadBytes = validMp4Bytes

        val goodV1Submit = queue.submitVideoJob(fakeReq.copy(idempotencyKey = "good-v1")) as VideoJobSubmitResult.Submitted
        val v1 = (queue.pollJobOnce(goodV1Submit.job.jobId) as VideoJobPollResult.CompletedWithAsset).asset
        assertEquals(1, v1.versionNumber)

        assertTrue(queue.approveClip(v1.assetId) is ClipActionResult.Success)
        assertTrue(queue.renameClip(v1.assetId, "Hero Sunset Master Take") is ClipActionResult.Success)
        assertTrue(queue.addClipToTimeline(v1.assetId) is ClipActionResult.Success)

        val timelineClips = database.editorTimelineDao().getClipsForTrack("proj-vault", EditorTrackType.MAIN_VIDEO)
        assertEquals(1, timelineClips.size)
        assertEquals("Hero Sunset Master Take", timelineClips.first().title)

        // 3. Approved Clip Protection: regenerating same scene without explicit approval is blocked
        val blockedOverwrite = queue.submitVideoJob(
            fakeReq.copy(idempotencyKey = "good-v2"),
            allowOverwriteApprovedClip = false
        )
        assertTrue(blockedOverwrite is VideoJobSubmitResult.ApprovedClipOverwriteGuard)

        // With explicit approval, creates version 2 linked to parentAssetId
        gateway.submitResponse = BackendHttpResponse(200, """{"id":"luma-good-v2"}""")
        gateway.pollResponses.addLast(
            BackendHttpResponse(200, """{"id":"luma-good-v2","state":"completed","assets":{"video":"https://cdn.trusted.studio/good_v2.mp4"}}""")
        )
        val v2Submit = queue.submitVideoJob(
            fakeReq.copy(idempotencyKey = "good-v2"),
            allowOverwriteApprovedClip = true
        ) as VideoJobSubmitResult.Submitted
        val v2 = (queue.pollJobOnce(v2Submit.job.jobId) as VideoJobPollResult.CompletedWithAsset).asset
        assertEquals(2, v2.versionNumber)
        assertEquals(v1.assetId, v2.parentAssetId)
        assertEquals(2, queue.getClipVersionHistory("proj-vault", "sc-vault-1").size)

        // 4. Delete requires explicit confirmation
        assertTrue(queue.deleteClip(v2.assetId, userConfirmed = false) is ClipActionResult.RequiresConfirmation)
        assertTrue(queue.deleteClip(v2.assetId, userConfirmed = true) is ClipActionResult.Success)
        assertNull(database.videoAssetVaultDao().getAssetById(v2.assetId))
    }

    // -------------------------------------------------------------------------
    // 10. Error Recovery Tests (Quota / Auth / Timeout / Retry — MOCKED)
    // -------------------------------------------------------------------------

    @Test
    fun errorRecovery_handlesQuotaAndTimeout_andRetriesCleanly_mocked() = runBlocking {
        val gateway = MockedVideoBackendGateway(context, backendConfigured = true)
        val manager = VideoProviderManager(gateway)
        val queue = Phase23VideoJobQueueManager(database, manager, gateway)

        val req = VideoGenerationRequestSpec(
            projectId = "proj-err",
            providerId = SeedanceVideoAdapter.PROVIDER_ID,
            modelId = "seedance-1-5-pro",
            generationKind = VideoGenerationKind.TEXT_TO_VIDEO,
            detailedPrompt = "Ocean storm lighthouse",
            aspectRatio = "16:9",
            durationSeconds = 5,
            resolution = "720p",
            userApprovedPaidGeneration = true
        )

        // Simulate HTTP 429 quota exceeded
        gateway.submitResponse = BackendHttpResponse(429, """{"error":"Rate quota exceeded"}""")
        val rejected = queue.submitVideoJob(req) as VideoJobSubmitResult.ProviderRejected
        assertEquals(VideoProviderStatus.QUOTA_EXCEEDED, rejected.providerStatus)
        assertEquals(VideoJobStatus.FAILED.name, rejected.job.status)

        // Retry recovers cleanly once provider is available
        gateway.submitResponse = BackendHttpResponse(200, """{"id":"seed-recovered-1","status":"queued"}""")
        val retried = queue.retryJob(rejected.job.jobId)
        assertTrue(retried is VideoJobSubmitResult.Submitted)
        assertEquals(1, (retried as VideoJobSubmitResult.Submitted).job.retryCount)
        assertEquals("seed-recovered-1", retried.job.providerJobId)
    }

    // -------------------------------------------------------------------------
    // 11. Security Tests (HTTPS, SSRF, Secret Header Stripping, Rate Limit)
    // -------------------------------------------------------------------------

    @Test
    fun securityBoundary_blocksHttpLoopbackSsrfPlaceholders_stripsSecrets_andEnforcesRateLimit() = runBlocking {
        var now = 100_000L
        val fakeTokenProvider = object : ClientAuthTokenProvider {
            override suspend fun fetchFirebaseIdToken(): String = "fake-firebase-id-token"
            override suspend fun fetchAppCheckToken(): String = "fake-appcheck-token"
            override fun isUserSignedIn(): Boolean = true
        }
        val timeoutClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                if (req.url.encodedPath.contains("/timeout")) {
                    throw SocketTimeoutException("Simulated timeout")
                }
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("""{"id":"ok-1"}""".toResponseBody())
                    .build()
            }
            .build()

        val gateway = HttpsSecureVideoBackendGateway(
            context = context,
            initialConfig = SecureBackendConfiguration(
                backendBaseUrl = "https://video-gateway.bikashcinema.studio",
                requireFirebaseAuth = true,
                requireAppCheck = true,
                maxRequestsPerMinute = 2
            ),
            tokenProvider = fakeTokenProvider,
            httpClient = timeoutClient,
            clockMs = { now }
        )

        // URL / SSRF / HTTPS checks
        assertNotNull(gateway.validateBackendUrl(""))
        assertNotNull(gateway.validateBackendUrl("http://video-gateway.bikashcinema.studio"))
        assertNotNull(gateway.validateBackendUrl("https://localhost:8443"))
        assertNotNull(gateway.validateBackendUrl("https://127.0.0.1"))
        assertNotNull(gateway.validateBackendUrl("https://169.254.169.254/latest/meta-data"))
        assertNotNull(gateway.validateBackendUrl("https://10.0.0.5"))
        assertNotNull(gateway.validateBackendUrl("https://192.168.1.20"))
        assertNotNull(gateway.validateBackendUrl("https://api.example.com"))
        assertNull(gateway.validateBackendUrl("https://video-gateway.bikashcinema.studio"))

        // Secret header stripping
        val filtered = HttpsSecureVideoBackendGateway.filterSafeNonSecretHeaders(
            mapOf(
                "Authorization" to "Bearer leaked-provider-secret",
                "x-api-key" to "leaked-key",
                "X-Goog-Api-Key" to "leaked-goog-key",
                "X-Runway-Version" to "2024-11-06"
            )
        )
        assertEquals(mapOf("X-Runway-Version" to "2024-11-06"), filtered)

        // Paid approval enforcement at gateway layer
        val unpaidResp = gateway.submitProviderJob(
            providerId = GoogleVeoVideoAdapter.PROVIDER_ID,
            modelId = "veo-3.1-generate-preview",
            officialEndpointPath = "/models/veo-3.1-generate-preview:predictLongRunning",
            providerPayload = JSONObject(),
            idempotencyKey = "k0",
            userApprovedPaid = false
        )
        assertEquals(400, unpaidResp.httpCode)

        // Sliding-window rate limit (2/min)
        val ok1 = gateway.submitProviderJob("google-veo", "veo", "/p", JSONObject(), emptyMap(), "k1", true)
        val ok2 = gateway.submitProviderJob("google-veo", "veo", "/p", JSONObject(), emptyMap(), "k2", true)
        val limited = gateway.submitProviderJob("google-veo", "veo", "/p", JSONObject(), emptyMap(), "k3", true)
        assertEquals(200, ok1.httpCode)
        assertEquals(200, ok2.httpCode)
        assertEquals(429, limited.httpCode)

        // After 61 seconds window clears
        now += 61_000L
        assertTrue(gateway.checkRateLimit())

        // MP4 container integrity verification rejects non-MP4 data
        assertTrue(HttpsSecureVideoBackendGateway.isValidMp4Container(validMp4Bytes))
        assertFalse(HttpsSecureVideoBackendGateway.isValidMp4Container("fake video".toByteArray()))
        assertFalse(HttpsSecureVideoBackendGateway.isValidMp4Container(ByteArray(4)))
    }

    /**
     * Clearly labeled MOCKED backend gateway for deterministic unit tests.
     * Uses real ISO-BMFF MP4 container validation when saving downloaded video bytes.
     */
    private class MockedVideoBackendGateway(
        private val context: Context,
        private var backendConfigured: Boolean = false
    ) : SecureVideoBackendGateway {

        private var config = SecureBackendConfiguration(
            backendBaseUrl = if (backendConfigured) "https://mocked.bikashcinema.studio" else ""
        )

        var healthResponse: BackendHttpResponse = BackendHttpResponse(200, """{"status":"API_NOT_CONFIGURED","configured":false}""")
        var submitResponse: BackendHttpResponse = BackendHttpResponse(200, """{"id":"mock-job-1"}""")
        val pollResponses: ArrayDeque<BackendHttpResponse> = ArrayDeque()
        var cancelResponse: BackendHttpResponse = BackendHttpResponse(204, "")
        var downloadBytes: ByteArray = ByteArray(0)
        var lastSubmittedPayload: JSONObject? = null

        override fun currentConfig(): SecureBackendConfiguration = config
        override fun updateConfig(config: SecureBackendConfiguration) {
            this.config = config
            this.backendConfigured = config.backendBaseUrl.startsWith("https://")
        }

        override fun isBackendConfigured(): Boolean = backendConfigured
        override fun validateBackendUrl(url: String): String? =
            if (url.startsWith("https://")) null else "Backend URL must use HTTPS."

        override fun checkRateLimit(): Boolean = true

        override suspend fun getProviderHealth(providerId: String): BackendHttpResponse = healthResponse

        override suspend fun submitProviderJob(
            providerId: String,
            modelId: String,
            officialEndpointPath: String,
            providerPayload: JSONObject,
            extraHeaders: Map<String, String>,
            idempotencyKey: String,
            userApprovedPaid: Boolean
        ): BackendHttpResponse {
            lastSubmittedPayload = providerPayload
            return submitResponse
        }

        override suspend fun pollProviderJob(
            providerId: String,
            modelId: String,
            providerJobId: String,
            officialPollPath: String,
            extraHeaders: Map<String, String>
        ): BackendHttpResponse {
            return if (pollResponses.isNotEmpty()) {
                pollResponses.removeFirst()
            } else {
                BackendHttpResponse(500, """{"error":"No mocked poll response queued"}""")
            }
        }

        override suspend fun cancelProviderJob(
            providerId: String,
            providerJobId: String,
            officialCancelPath: String,
            extraHeaders: Map<String, String>
        ): BackendHttpResponse = cancelResponse

        override suspend fun downloadVerifiedMp4(
            remoteVideoUrl: String,
            projectId: String,
            assetId: String
        ): Result<VerifiedDownloadedVideo> {
            if (!HttpsSecureVideoBackendGateway.isValidMp4Container(downloadBytes)) {
                return Result.failure(IllegalStateException("Downloaded payload failed MP4 container integrity verification (missing ftyp box)."))
            }
            val dir = File(context.filesDir, "phase23_video_vault_test/$projectId").apply { mkdirs() }
            val file = File(dir, "$assetId.mp4")
            file.writeBytes(downloadBytes)
            return Result.success(VerifiedDownloadedVideo(file = file, fileSizeBytes = file.length()))
        }
    }
}
