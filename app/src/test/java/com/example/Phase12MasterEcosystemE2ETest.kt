package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ai.providers.GenerationJobManager
import com.example.ai.providers.GenerationProviderRegistry
import com.example.auth.AuthManager
import com.example.billing.SubscriptionCreditManager
import com.example.data.local.*
import com.example.data.models.CreditTransactionType
import com.example.diagnostic.EngineDiagnosticManager
import com.example.director.IntelligentProviderRouter
import com.example.ecosystem.*
import com.example.editor.EditorTimelineClip
import com.example.editor.EditorTrackType
import com.example.engines.EngineController
import com.example.engines.IndividualCinematicEngine
import com.example.service.CinemaNotificationManager
import com.example.testing.FirebaseTestIsolation
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase12MasterEcosystemE2ETest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var engineController: EngineController
    private lateinit var providerRegistry: GenerationProviderRegistry
    private lateinit var providerRouter: IntelligentProviderRouter
    private lateinit var jobManager: GenerationJobManager
    private lateinit var authManager: AuthManager
    private lateinit var creditManager: SubscriptionCreditManager
    private lateinit var notificationManager: CinemaNotificationManager
    private lateinit var securityAccountManager: AccountCreditSecurityAndNotificationManager
    private lateinit var providerJobAssetManager: GlobalProviderJobAndAssetManager
    private lateinit var ecosystemManager: MasterControlEcosystemManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        FirebaseTestIsolation.initIsolatedDefaultFirebaseApp(
            context = context,
            applicationId = "1:1234567890:android:phase12test",
            projectId = "bikash-ai-studio-test",
            apiKey = "test-init-placeholder-key"
        )
        context.getSharedPreferences("bikash_cinema_billing_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.getSharedPreferences("bikash_cinema_billing_prefs_user_default_creator", Context.MODE_PRIVATE)
            .edit().clear().commit()

        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        engineController = EngineController()
        providerRegistry = GenerationProviderRegistry(database.providerConfigDao())
        providerRouter = IntelligentProviderRouter(context, providerRegistry, database.providerConfigDao())
        jobManager = GenerationJobManager(context, database.generationJobDao(), database.generatedAssetDao(), providerRegistry)
        authManager = AuthManager(context)
        creditManager = SubscriptionCreditManager(context)
        notificationManager = CinemaNotificationManager(context)

        securityAccountManager = AccountCreditSecurityAndNotificationManager(
            context = context,
            database = database,
            authManager = authManager,
            creditManager = creditManager,
            notificationManager = notificationManager,
            providerRouter = providerRouter
        )
        providerJobAssetManager = GlobalProviderJobAndAssetManager(
            context = context,
            database = database,
            providerRegistry = providerRegistry,
            providerRouter = providerRouter,
            generationJobManager = jobManager,
            securityManager = securityAccountManager
        )
        ecosystemManager = MasterControlEcosystemManager(
            context = context,
            database = database,
            engineController = engineController,
            providerRegistry = providerRegistry,
            providerRouter = providerRouter,
            providerJobAssetManager = providerJobAssetManager,
            securityAndAccountManager = securityAccountManager
        )
    }

    @After
    fun tearDown() {
        database.close()
        File(context.filesDir, "exports").deleteRecursively()
        File(context.filesDir, "phase12_test_media").deleteRecursively()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
    }

    @Test
    fun testMasterControlSnapshotMatchesLiveRoomAndStorageData() = runBlocking {
        val projA = providerJobAssetManager.createIsolatedProject(
            title = "Mayaavi Alpha",
            genre = "Sci-Fi",
            language = "Hindi",
            durationMinutes = 90,
            visualStyle = "IMAX"
        ).getOrThrow()

        database.screenplayDao().insertScene(
            ScreenplaySceneEntity(
                projectId = projA.projectId,
                sceneNumber = 1,
                id = "${projA.projectId}-s1",
                sceneTitle = "Opening Orbit",
                intExt = "EXT",
                location = "Orbital Ring",
                timeOfDay = "NIGHT",
                characterNamesJson = "[\"Kiran\"]",
                actionDescription = "Station lights flicker across Earth.",
                dialoguesJson = "[{\"character\":\"Kiran\",\"line\":\"Hold station.\"}]",
                emotionalDirection = "Suspense",
                sceneTransition = "CUT"
            )
        )

        val mediaDir = File(context.filesDir, "phase12_test_media").apply { mkdirs() }
        val imgFile = File(mediaDir, "keyframe.png").apply { writeBytes(ByteArray(2048) { 7 }) }
        val vidFile = File(mediaDir, "scene1.mp4").apply { writeBytes(ByteArray(4096) { 9 }) }

        database.generatedAssetDao().insertAsset(
            GeneratedAssetEntity(
                assetId = "asset_img_1",
                projectId = projA.projectId,
                sceneId = "${projA.projectId}-s1",
                sceneNumber = 1,
                shotNumber = 1,
                title = "Storyboard Frame 1",
                mediaType = "IMAGE",
                assetUri = imgFile.absolutePath,
                thumbnailUri = imgFile.absolutePath,
                providerName = "Gemini Image",
                prompt = "Orbital ring",
                aspectRatio = "16:9",
                resolution = "1024x576",
                durationSeconds = null,
                createdAt = System.currentTimeMillis(),
                isApproved = true,
                fileSizeBytes = imgFile.length()
            )
        )
        database.generatedAssetDao().insertAsset(
            GeneratedAssetEntity(
                assetId = "asset_vid_1",
                projectId = projA.projectId,
                sceneId = "${projA.projectId}-s1",
                sceneNumber = 1,
                shotNumber = 1,
                title = "Final Movie Export MP4",
                mediaType = "VIDEO",
                assetUri = vidFile.absolutePath,
                thumbnailUri = imgFile.absolutePath,
                providerName = "MediaCodec",
                prompt = "Export",
                aspectRatio = "16:9",
                resolution = "1080p",
                durationSeconds = 5,
                createdAt = System.currentTimeMillis(),
                isApproved = true,
                fileSizeBytes = vidFile.length()
            )
        )
        providerJobAssetManager.registerCatalogAsset(
            projectId = projA.projectId,
            category = MasterAssetCategory.DIALOGUE_AUDIO,
            displayName = "Kiran Dialogue Stem",
            fileUri = imgFile.absolutePath
        )

        val snapshot = ecosystemManager.computeMasterControlSnapshot(projA.projectId)
        assertEquals(1, snapshot.totalProjects)
        assertEquals(1, snapshot.activeProductions)
        assertEquals(1, snapshot.totalScenes)
        assertEquals(1, snapshot.generatedImages)
        assertEquals(1, snapshot.generatedVideos)
        assertEquals(1, snapshot.audioAssets)
        assertTrue(snapshot.storageUsedBytes >= 6144L)
        assertTrue(snapshot.totalProviders >= 4)
        assertEquals(100, snapshot.availableCredits)
    }

    @Test
    fun testUnified20EnginesReportHonestStatusAndReflectRuntimeErrors() = runBlocking {
        val engines = ecosystemManager.inspectAll20Engines("proj-none")
        assertEquals(20, engines.size)
        assertEquals((1..20).toList(), engines.map { it.engineNumber })

        val e12 = engines.first { it.engineNumber == 12 }
        val e14 = engines.first { it.engineNumber == 14 }
        val e6 = engines.first { it.engineNumber == 6 }
        assertEquals(EcosystemAuditStatus.API_NOT_CONFIGURED, e12.status)
        assertEquals(EcosystemAuditStatus.API_NOT_CONFIGURED, e14.status)
        assertEquals(EcosystemAuditStatus.PARTIALLY_IMPLEMENTED, e6.status)

        engineController.executeEngineTask(3, "")

        val updated = ecosystemManager.inspectAll20Engines("proj-none")
        val e3 = updated.first { it.engineNumber == 3 }
        assertEquals(EcosystemAuditStatus.FAILED_TEST, e3.status)
        assertEquals("ERROR", e3.lastExecutionStatus)
        assertTrue(e3.errorDetails?.contains("Invalid empty task input") == true)
    }

    @Test
    fun testGlobalProviderManagerEnforcesHttpsAndMasksApiKeys() = runBlocking {
        val insecure = providerJobAssetManager.saveProviderConfigSecurely(
            providerId = "google-veo",
            endpointUrl = "http://insecure.example.com/veo",
            apiKey = "AIzaSySecretTestKey1234567890",
            isEnabled = true
        )
        assertTrue(insecure.isFailure)

        val secure = providerJobAssetManager.saveProviderConfigSecurely(
            providerId = "google-veo",
            endpointUrl = "https://proxy.bikashstudio.example/veo",
            apiKey = "AIzaSySecretTestKey1234567890",
            isEnabled = true
        )
        assertTrue(secure.isSuccess)

        val audit = providerJobAssetManager.testProviderConnection("google-veo")
        assertTrue(audit.configuredViaBackendProxy)
        assertFalse(audit.isReadyToExecute)
        assertEquals("CLIENT_KEY_ONLY_UNVERIFIED", audit.verifiedStatus)
        assertFalse(audit.maskedCredentialLabel.contains("SecretTestKey"))
        assertTrue(audit.maskedCredentialLabel.contains("••••"))
        val localAudit = providerJobAssetManager.testProviderConnection("standalone-seedance-original")
        assertTrue(localAudit.isReadyToExecute)
    }

    @Test
    fun testGlobalJobQueueSupports11CategoriesDuplicateGuardPauseResumeRetryCancel() = runBlocking {
        val pid = "proj-jobs-01"
        ProductionJobCategory.entries.forEach { category ->
            val res = providerJobAssetManager.submitJobWithDuplicateProtection(
                projectId = pid,
                category = category,
                title = "${category.label} Stage",
                payloadDescription = "payload-${category.name}",
                providerId = "studio-pipeline"
            )
            assertTrue("Expected success for ${category.name}", res.isSuccess)
        }

        val duplicate = providerJobAssetManager.submitJobWithDuplicateProtection(
            projectId = pid,
            category = ProductionJobCategory.VIDEO,
            title = "Video Duplicate",
            payloadDescription = "payload-VIDEO",
            providerId = "studio-pipeline"
        )
        assertTrue("Duplicate active job must be rejected", duplicate.isFailure)

        val jobs = providerJobAssetManager.getAllUnifiedJobs(pid)
        assertEquals(11, jobs.size)
        assertEquals(11, jobs.map { it.category }.toSet().size)

        val videoJob = jobs.first { it.category == ProductionJobCategory.VIDEO }
        assertTrue(providerJobAssetManager.pauseJob(videoJob.jobId).isSuccess)
        assertEquals("PAUSED", database.productionTaskDao().getTaskById(videoJob.jobId)?.status)

        assertTrue(providerJobAssetManager.resumeJob(videoJob.jobId).isSuccess)
        assertEquals("READY", database.productionTaskDao().getTaskById(videoJob.jobId)?.status)

        assertTrue(providerJobAssetManager.retryJob(videoJob.jobId).isSuccess)
        assertEquals(1, database.productionTaskDao().getTaskById(videoJob.jobId)?.retryCount)

        // Ensure cancelling preserves completed generated assets
        database.generatedAssetDao().insertAsset(
            GeneratedAssetEntity(
                assetId = "keep_asset_1",
                projectId = pid,
                sceneId = "$pid-s1",
                sceneNumber = 1,
                shotNumber = 1,
                title = "Completed Still",
                mediaType = "IMAGE",
                assetUri = "/tmp/kept.png",
                thumbnailUri = "/tmp/kept.png",
                providerName = "Gemini",
                prompt = "Still",
                aspectRatio = "16:9",
                resolution = "1024x576",
                durationSeconds = null,
                createdAt = System.currentTimeMillis()
            )
        )
        assertTrue(providerJobAssetManager.cancelJob(videoJob.jobId).isSuccess)
        assertEquals("CANCELLED", database.productionTaskDao().getTaskById(videoJob.jobId)?.status)
        assertNotNull(database.generatedAssetDao().getAssetById("keep_asset_1"))
    }

    @Test
    fun testMasterAssetLibraryCategorizesRenamesVersionsAndDeletesWithConfirmation() = runBlocking {
        val pid = "proj-assets-01"
        val dir = File(context.filesDir, "phase12_test_media").apply { mkdirs() }
        val bin = File(dir, "clip.mp4").apply { writeBytes(ByteArray(1234) { 1 }) }

        providerJobAssetManager.registerCatalogAsset(pid, MasterAssetCategory.CHARACTER_PORTRAIT, "Hero Portrait", bin.absolutePath)
        providerJobAssetManager.registerCatalogAsset(pid, MasterAssetCategory.LOCATION_CONCEPT, "Temple Ruins", bin.absolutePath)
        providerJobAssetManager.registerCatalogAsset(pid, MasterAssetCategory.MUSIC_TRACK, "Theme Score", bin.absolutePath)
        providerJobAssetManager.registerCatalogAsset(pid, MasterAssetCategory.SOUND_EFFECT, "Thunder Boom", bin.absolutePath)
        providerJobAssetManager.registerCatalogAsset(pid, MasterAssetCategory.VFX_ASSET, "Rain Particles", bin.absolutePath)
        providerJobAssetManager.registerCatalogAsset(pid, MasterAssetCategory.FINAL_MOVIE_EXPORT, "Final Cut MP4", bin.absolutePath)

        val assets = providerJobAssetManager.getAllMasterAssets(pid)
        assertEquals(6, assets.size)
        val target = assets.first { it.category == MasterAssetCategory.LOCATION_CONCEPT }
        assertEquals(1234L, target.fileSizeBytes)

        assertTrue(providerJobAssetManager.renameMasterAsset(target, "Ancient Temple Ruins").isSuccess)
        val afterRename = providerJobAssetManager.getAllMasterAssets(pid).first { it.assetId == target.assetId }
        assertEquals("Ancient Temple Ruins", afterRename.title)
        assertEquals(2, afterRename.versionNumber)

        val unconfirmedDelete = providerJobAssetManager.deleteMasterAssetWithConfirmation(afterRename, userConfirmed = false)
        assertTrue(unconfirmedDelete.isFailure)

        val confirmedDelete = providerJobAssetManager.deleteMasterAssetWithConfirmation(afterRename, userConfirmed = true)
        assertTrue(confirmedDelete.isSuccess)
        assertNull(providerJobAssetManager.getAllMasterAssets(pid).find { it.assetId == target.assetId })
    }

    @Test
    fun testStrictMultiProjectIsolationAcrossStoriesScenesCharactersTimelineAndExports() = runBlocking {
        val p1 = providerJobAssetManager.createIsolatedProject("Movie One", "Action", "Hindi", 80, "Noir").getOrThrow()
        val p2 = providerJobAssetManager.createIsolatedProject("Movie Two", "Drama", "English", 110, "IMAX").getOrThrow()

        database.storyIntelligenceDao().insertOrUpdate(
            StoryIntelligenceEntity(
                projectId = p1.projectId,
                movieTitle = "Movie One",
                genre = "Action",
                language = "Hindi",
                durationMinutes = 80,
                storyConcept = "Hero rises",
                targetAudience = "All",
                visualStyle = "Noir",
                logline = "Logline 1",
                synopsis = "Syn 1",
                completeStory = "A1",
                beginning = "B1",
                middle = "E1",
                climax = "M1",
                ending = "F1"
            )
        )
        database.characterDnaDao().insertCharacter(
            CharacterDnaEntity(
                projectId = p1.projectId,
                characterId = "char_1",
                name = "Vikram",
                ageDescription = "28",
                facialAppearance = "Sharp",
                hairstyle = "Short",
                clothing = "Jacket",
                bodyAppearance = "Athletic",
                personality = "Stoic",
                voiceDescription = "Baritone",
                referenceImageUri = null,
                consistencyDisclaimer = "Prompt DNA"
            )
        )
        database.editorTimelineDao().insertClip(
            EditorTimelineClip("clip_p2", p2.projectId, EditorTrackType.MAIN_VIDEO, "P2 Video Clip", "/tmp/p2.mp4", 0L, 5000L)
        )

        val summaries = providerJobAssetManager.getAllIsolatedProjectSummaries()
        val s1 = summaries.first { it.projectId == p1.projectId }
        val s2 = summaries.first { it.projectId == p2.projectId }

        assertTrue(s1.hasStory)
        assertEquals(1, s1.charactersCount)
        assertEquals(0, s1.timelineClipsCount)

        assertFalse(s2.hasStory)
        assertEquals(0, s2.charactersCount)
        assertEquals(1, s2.timelineClipsCount)
    }

    @Test
    fun testJsonProjectDataExportCreatesRedactedFileOnDisk() = runBlocking {
        val p1 = providerJobAssetManager.createIsolatedProject("Export Film", "Mystery", "English", 75, "35mm").getOrThrow()
        database.storyIntelligenceDao().insertOrUpdate(
            StoryIntelligenceEntity(
                projectId = p1.projectId,
                movieTitle = "Export Film",
                genre = "Mystery",
                language = "English",
                durationMinutes = 75,
                storyConcept = "Leaked token Bearer secret-abc-123 inside concept",
                targetAudience = "Adults",
                visualStyle = "35mm",
                logline = "Logline",
                synopsis = "Syn",
                completeStory = "AIzaSyExposedGoogleKey98765432109876",
                beginning = "A",
                middle = "B",
                climax = "C",
                ending = "D"
            )
        )

        val res = securityAccountManager.exportUserProjectDataJson(p1.projectId)
        assertTrue(res.isSuccess)
        val file = res.getOrThrow()
        assertTrue(file.exists() && file.length() > 100)
        val text = file.readText()
        assertFalse(text.contains("secret-abc-123"))
        assertFalse(text.contains("AIzaSyExposedGoogleKey"))
        assertTrue(text.contains("[REDACTED"))
    }

    @Test
    fun testCreditReserveConfirmConsumeAndRefundWorkflowWithHonestBillingDisclosure() = runBlocking {
        val unconfirmed = securityAccountManager.reserveCreditsWithConfirmation(
            projectId = "proj-cred",
            amount = 20,
            actionLabel = "Render Scene",
            jobId = "job_cred_1",
            userConfirmed = false
        )
        assertTrue("Spend without explicit user confirmation must fail", unconfirmed.isFailure)

        val confirmed = securityAccountManager.reserveCreditsWithConfirmation(
            projectId = "proj-cred",
            amount = 20,
            actionLabel = "Render Scene",
            jobId = "job_cred_1",
            userConfirmed = true
        )
        assertTrue(confirmed.isSuccess)
        var summary = securityAccountManager.getCreditUsageSummary()
        assertFalse(summary.billingBackendConfigured)
        assertEquals(100, summary.availableCredits)
        assertEquals(20, summary.reservedCredits)
        assertEquals(80, summary.spendableCredits)

        assertTrue(
            securityAccountManager.finalizeReservedCredits(
                projectId = "proj-cred",
                amount = 20,
                type = CreditTransactionType.RENDER_EXPORT_4K,
                actionLabel = "Render Scene",
                jobId = "job_cred_1"
            )
        )
        summary = securityAccountManager.getCreditUsageSummary()
        assertEquals(80, summary.availableCredits)
        assertEquals(0, summary.reservedCredits)
        assertEquals(20, summary.perProjectSpend["proj-cred"])

        securityAccountManager.refundOrReleaseFailedJob(
            projectId = "proj-cred",
            amount = 20,
            jobId = "job_cred_1",
            reason = "Encoder timeout",
            wasAlreadyCommitted = true
        )
        summary = securityAccountManager.getCreditUsageSummary()
        assertEquals(100, summary.availableCredits)
        assertEquals(20, summary.refundedCredits)
    }

    @Test
    fun testAdminRbacBlocksUnauthorizedAccessAndLogsAudit() = runBlocking {
        val summary = securityAccountManager.getAdminTelemetrySummary()
        assertFalse(summary.isAuthorizedAdmin)
        assertEquals(0, summary.localProjectsCount)

        val overrideResult = securityAccountManager.adminAdjustCreditsGuarded(500, "Unauthorized boost")
        assertTrue(overrideResult.isFailure)
        assertTrue(overrideResult.exceptionOrNull() is SecurityException)

        val auditErrors = database.securityAuditLogDao().getRecentErrorsAndBlocks()
        assertTrue(auditErrors.any { it.outcome == "DENIED_RBAC" && it.action == "ADMIN_CREDIT_OVERRIDE" })
    }

    @Test
    fun testNotificationCenterPersistsAll8TriggersSafely() = runBlocking {
        val pid = "proj-notif"
        securityAccountManager.notifyGenerationCompleted(pid, "Keyframe 1", "Image ready")
        securityAccountManager.notifyVideoFailed(pid, "Scene 2", "Timeout error key=AIzaSy1234567890123456789012345")
        securityAccountManager.notifyRenderingCompleted(pid, "Mayaavi", "1080p")
        securityAccountManager.notifyProductionPaused(pid, "Mayaavi", "User pause")
        securityAccountManager.notifyProviderUnavailable(pid, "Google Veo", "Proxy unconfigured")
        securityAccountManager.notifyStorageWarning(pid, 4500L, 200L)
        securityAccountManager.notifyCreditWarning(pid, 15)
        securityAccountManager.notifyUserApprovalRequired(pid, "Video Render", "Confirm 25 credits")

        val uid = securityAccountManager.currentScopedUserId()
        val notifs = database.studioNotificationDao().getAll().filter { it.userId == uid }
        assertEquals(8, notifs.size)
        val types = notifs.map { it.triggerType }.toSet()
        assertEquals(
            setOf(
                "GENERATION_COMPLETED",
                "VIDEO_FAILED",
                "RENDERING_COMPLETED",
                "PRODUCTION_PAUSED",
                "PROVIDER_UNAVAILABLE",
                "STORAGE_WARNING",
                "CREDIT_WARNING",
                "USER_APPROVAL_REQUIRED"
            ),
            types
        )
        val videoFail = notifs.first { it.triggerType == "VIDEO_FAILED" }
        assertFalse(videoFail.message.contains("AIzaSy123456"))
    }

    @Test
    fun testSecuritySecretRedactionInputValidationAndRateLimiter() {
        val raw = "Error calling https://api.test with AIzaSyAbCdEfGhIjKlMnOpQrStUvWxYz and sk-proj1234567890abcdef and Bearer jwt.token.123 and password=mysecret"
        val clean = securityAccountManager.redactSecrets(raw)
        assertFalse(clean.contains("AIzaSyAbCdEf"))
        assertFalse(clean.contains("sk-proj123456"))
        assertFalse(clean.contains("jwt.token.123"))
        assertFalse(clean.contains("mysecret"))

        assertTrue(securityAccountManager.validateAndSanitizeInput("   ", "Title", minLength = 2).isFailure)
        assertEquals("Clean Title", securityAccountManager.validateAndSanitizeInput("  Clean Title\u0000 ", "Title", minLength = 2).getOrThrow())

        val key = "rate_test_${System.nanoTime()}"
        assertTrue(securityAccountManager.checkRateLimit(key, maxRequests = 2, windowMs = 60_000L))
        assertTrue(securityAccountManager.checkRateLimit(key, maxRequests = 2, windowMs = 60_000L))
        assertFalse(securityAccountManager.checkRateLimit(key, maxRequests = 2, windowMs = 60_000L))
    }

    @Test
    fun testMaster20StepWorkflowAndLiveSystemDiagnostics() = runBlocking {
        val proj = providerJobAssetManager.createIsolatedProject("Workflow Film", "Sci-Fi", "Hindi", 60, "IMAX").getOrThrow()
        val stages = ecosystemManager.evaluateMaster20StepWorkflow(proj.projectId)
        assertEquals(20, stages.size)
        assertEquals(PipelineStageReadiness.COMPLETED, stages.first { it.stepNumber == 1 }.readiness)
        assertEquals(PipelineStageReadiness.MISSING_DEPENDENCIES, stages.first { it.stepNumber == 4 }.readiness)
        assertEquals(PipelineStageReadiness.BLOCKED, stages.first { it.stepNumber == 15 }.readiness)

        val health = ecosystemManager.runLiveSystemHealthDiagnostics()
        assertTrue(health.checks.size >= 7)
        assertTrue(health.checks.first { it.subsystem.contains("Room SQLite") }.isHealthy)
        assertTrue(health.checks.first { it.subsystem.contains("Local File Storage") }.isHealthy)

        // Verify legacy EngineDiagnosticManager compatibility
        val legacyReport = EngineDiagnosticManager(context, database, providerRegistry).runFullDiagnostic(proj.projectId)
        assertEquals(20, legacyReport.totalEngines)
    }

    @Test
    fun testRoomMigration6To7CreatesAllPhase12Tables() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null) // in-memory SQLite DB
                .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS dummy_v6 (id TEXT PRIMARY KEY)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val sqlite = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_6_7.migrate(sqlite)

        val tables = mutableSetOf<String>()
        sqlite.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) tables.add(cursor.getString(0))
        }
        assertTrue(tables.contains("phase12_credit_ledger"))
        assertTrue(tables.contains("phase12_notifications"))
        assertTrue(tables.contains("phase12_security_audit_logs"))
        assertTrue(tables.contains("phase12_asset_catalog"))
        sqlite.close()
    }
}
