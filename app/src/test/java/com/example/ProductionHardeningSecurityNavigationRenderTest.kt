package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.providers.GenerationProviderRegistry
import com.example.ai.providers.GenerationJobManager
import com.example.auth.AuthManager
import com.example.billing.SubscriptionCreditManager
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.MovieProjectEntity
import com.example.data.local.ProviderConfigEntity
import com.example.director.IntelligentProviderRouter
import com.example.ecosystem.AccountCreditSecurityAndNotificationManager
import com.example.ecosystem.GlobalProviderJobAndAssetManager
import com.example.ecosystem.MasterControlEcosystemManager
import com.example.editor.CinemaRenderProfile
import com.example.editor.CinemaRenderingEngine
import com.example.editor.EditorTimelineClip
import com.example.editor.EditorTrackType
import com.example.engines.EngineController
import com.example.media.render.CinemaMediaCodecRenderer
import com.example.media.render.MediaAssetInput
import com.example.media.render.RenderExportOptions
import com.example.media.render.RenderFrame
import com.example.media.render.VideoExportService
import com.example.service.CinemaNotificationManager
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ai.GeminiScriptToCinemaService
import com.example.data.repository.ExportPresetRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.ScriptDraftRepository
import com.example.security.EncryptedSecretManager
import com.example.util.ProviderSecretVault
import com.example.util.SecureSecretManager
import com.example.util.isDebugAppCheckActive
import com.example.testing.FirebaseTestIsolation
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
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
class ProductionHardeningSecurityNavigationRenderTest {

    private lateinit var app: Application
    private lateinit var database: CinemaAppDatabase

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        FirebaseTestIsolation.initIsolatedDefaultFirebaseApp(
            context = app,
            applicationId = "1:1234567890:android:hardeningtest",
            projectId = "bikash-ai-studio-test",
            apiKey = "test-placeholder-api-key"
        )
        EncryptedSecretManager.getInstance(app).clearAllApiKeys()
        SecureSecretManager.getInstance(app).clearAllSecrets()
        database = Room.inMemoryDatabaseBuilder(app, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        EncryptedSecretManager.getInstance(app).clearAllApiKeys()
        SecureSecretManager.getInstance(app).clearAllSecrets()
        database.close()
        FirebaseTestIsolation.clearAllFirebaseApps(app)
    }

    @Test
    fun task1_providerSecretVaultStoresEncryptedSecretOnlyAndNeverPlaintextInSqlite() = runBlocking {
        val rawSecret = "sk-live-super-secret-veo-token-987654"
        val dao = database.providerConfigDao()

        ProviderSecretVault.saveProviderConfig(
            context = app,
            dao = dao,
            providerId = "google-veo",
            endpointUrl = "https://proxy.bikashstudio.example/veo",
            rawApiKey = rawSecret,
            isEnabled = true
        )

        val storedEntity = dao.getConfig("google-veo")
        assertNotNull(storedEntity)
        assertFalse("SQLite apiKey must never store plaintext secret", storedEntity!!.apiKey.contains(rawSecret))
        assertTrue(
            "SQLite apiKey must contain only opaque vault reference token",
            ProviderSecretVault.isReferenceToken(storedEntity.apiKey)
        )

        // Vault and ProviderConfigEntity decrypt accurately via EncryptedSecretManager
        val decrypted = ProviderSecretVault.resolveSecret(app, dao, "google-veo")
        assertEquals(rawSecret, decrypted)
        assertEquals(rawSecret, storedEntity.retrieveApiKey(app))
        assertEquals(mapOf("Authorization" to "Bearer $rawSecret"), storedEntity.retrieveSensitiveHeaders(app))

        // Dynamic provider registry reports configured=true without copying customApiKey onto UI models
        val registry = GenerationProviderRegistry(dao, app)
        val veoModel = registry.getDynamicProviders().first { it.id == "google-veo" }
        assertTrue(veoModel.isApiKeyConfigured)
        assertNull("UI model customApiKey must stay null to prevent UI/log leakage", veoModel.customApiKey)
    }

    @Test
    fun task1_legacyPlaintextSqliteConfigAutoMigratesToEncryptedVaultWithoutDataLoss() = runBlocking {
        val legacyPlainSecret = "AIzaSyLegacyPlaintextKey123456"
        val dao = database.providerConfigDao()

        // Simulate pre-hardening Room row with raw plaintext API key
        dao.insertOrUpdate(
            ProviderConfigEntity(
                providerId = "seedance-video",
                apiKey = legacyPlainSecret,
                endpointUrl = "https://seedance.bikashstudio.example/v1",
                isEnabled = true,
                customNotes = "Preserved studio endpoint"
            )
        )

        assertTrue(ProviderSecretVault.hasConfiguredSecret(app, dao, "seedance-video"))
        val decrypted = ProviderSecretVault.resolveSecret(app, dao, "seedance-video")
        assertEquals(legacyPlainSecret, decrypted)

        val migratedEntity = dao.getConfig("seedance-video")!!
        assertEquals("https://seedance.bikashstudio.example/v1", migratedEntity.endpointUrl)
        assertEquals("Preserved studio endpoint", migratedEntity.customNotes)
        assertTrue(migratedEntity.isEnabled)
        assertFalse(migratedEntity.apiKey.contains(legacyPlainSecret))
        assertTrue(ProviderSecretVault.isReferenceToken(migratedEntity.apiKey))
    }

    @Test
    fun task1_appCheckDebugGuardMatchesBuildType() {
        assertEquals(BuildConfig.DEBUG, isDebugAppCheckActive())
    }

    @Test
    fun task2_all20EnginesRouteToDedicatedWorkspacesAndDiagnosticsMatchV13_72Entities() = runBlocking {
        val registry = GenerationProviderRegistry(database.providerConfigDao(), app)
        val router = IntelligentProviderRouter(app, registry, database.providerConfigDao())
        val auth = AuthManager(app)
        val credits = SubscriptionCreditManager(app)
        val notifications = CinemaNotificationManager(app)
        val securityAccount = AccountCreditSecurityAndNotificationManager(
            app, database, auth, credits, notifications, router
        )
        val jobManager = GenerationJobManager(
            app, database.generationJobDao(), database.generatedAssetDao(), registry
        )
        val providerAssetMgr = GlobalProviderJobAndAssetManager(
            app, database, registry, router, jobManager, securityAccount
        )
        val engineController = EngineController()
        val ecosystem = MasterControlEcosystemManager(
            app, database, engineController, registry, router, providerAssetMgr, securityAccount
        )

        val entries = ecosystem.inspectAll20Engines("proj-nav-audit")
        assertEquals(20, entries.size)
        entries.forEach { entry ->
            assertNotEquals(
                "Engine ${entry.engineNumber} (${entry.name}) must route to a dedicated workspace, not generic SUPREME_ENGINES",
                AppScreen.SUPREME_ENGINES,
                entry.targetScreen
            )
        }

        val stages = ecosystem.evaluateMaster20StepWorkflow("proj-nav-audit")
        assertEquals(20, stages.size)
        stages.forEach { stage ->
            assertNotEquals(
                "Pipeline stage ${stage.stepNumber} must not route to generic SUPREME_ENGINES",
                AppScreen.SUPREME_ENGINES,
                stage.targetScreen
            )
        }

        val health = ecosystem.runLiveSystemHealthDiagnostics()
        val dbCheck = health.checks.first { it.subsystem.contains("Room SQLite Database") }
        assertTrue(dbCheck.isHealthy)
        assertFalse("Stale v7 label must be removed", dbCheck.subsystem.contains("v7"))
        assertFalse("Stale 24 entities text must be removed", dbCheck.detail.contains("24 entities"))
        assertTrue(dbCheck.detail.contains("72 entities"))
    }

    @Test
    fun task2_viewModelNavigateToEngineRoutesAll20ByNumberAndName() {
        val firebaseApp = FirebaseApp.getInstance()
        val firestore = FirebaseFirestore.getInstance(firebaseApp)
        val auth = FirebaseAuth.getInstance(firebaseApp)
        val vm = CinemaStudioViewModel(
            application = app,
            engineController = EngineController(),
            exportPresetRepository = ExportPresetRepository(firestore, auth),
            projectRepository = ProjectRepository(firestore, auth),
            scriptDraftRepository = ScriptDraftRepository(firestore, auth),
            characterDnaRepository = com.example.data.repository.CharacterDnaRepository(firestore, auth),
            scriptToCinemaGenerator = GeminiScriptToCinemaService(),
            cinematicColorGradeAnalyzer = com.example.ai.GeminiCinematicColorGradeEngine(),
            encryptedSecretManager = EncryptedSecretManager.getInstance(app)
        )
        val visited = (1..20).map { engineNo ->
            vm.navigateToEngine(engineNo)
            engineNo to vm.currentScreen.value
        }.toMap()

        assertEquals(AppScreen.PRODUCTION_CONTROL_CENTER, visited[1])
        assertEquals(AppScreen.STORY_GENERATOR, visited[2])
        assertEquals(AppScreen.SCREENPLAY_EDITOR, visited[3])
        assertEquals(AppScreen.DIALOGUE_STUDIO, visited[4])
        assertEquals(AppScreen.CHARACTER_DNA_STUDIO, visited[5])
        assertEquals(AppScreen.CHARACTER_CONSISTENCY_HUB, visited[6])
        assertEquals(AppScreen.ENGINE_07_WORLD_BUILDING, visited[7])
        assertEquals(AppScreen.SCENE_GENERATION_WORKSPACE, visited[8])
        assertEquals(AppScreen.STORYBOARD_STUDIO, visited[9])
        assertEquals(AppScreen.CREATIVE_CONTROL_ROOM, visited[10])
        assertEquals(AppScreen.IMAGE_STUDIO, visited[11])
        assertEquals(AppScreen.VIDEO_STUDIO, visited[12])
        assertEquals(AppScreen.VOICE_LIPSYNC_CONTROL_ROOM, visited[13])
        assertEquals(AppScreen.VOICE_LIPSYNC_CONTROL_ROOM, visited[14])
        assertEquals(AppScreen.MUSIC_SOUND_STUDIO, visited[15])
        assertEquals(AppScreen.MUSIC_SOUND_STUDIO, visited[16])
        assertEquals(AppScreen.VFX_CONTROL_ROOM, visited[17])
        assertEquals(AppScreen.CREATIVE_CONTROL_ROOM, visited[18])
        assertEquals(AppScreen.POST_PRODUCTION_STUDIO, visited[19])
        assertEquals(AppScreen.POST_PRODUCTION_STUDIO, visited[20])

        vm.navigateToEngine("World Building Engine")
        assertEquals(AppScreen.ENGINE_07_WORLD_BUILDING, vm.currentScreen.value)
        vm.navigateToEngine("Music Composer")
        assertEquals(AppScreen.MUSIC_SOUND_STUDIO, vm.currentScreen.value)
    }

    @Test
    fun task3_dummyMp4FallbacksRemovedAndProjectDataPreservedOnRenderFailure() = runBlocking {
        // Seed user project & timeline clip in Room so we can verify preservation after failure
        val projectId = "proj-render-preserve-01"
        database.movieProjectDao().insertOrUpdate(
            MovieProjectEntity(
                projectId = projectId,
                title = "Preserved Master Film",
                genre = "Sci-Fi",
                language = "Hindi",
                durationMinutes = 120,
                visualStyle = "IMAX 70mm",
                videoQuality = "1080p",
                status = "Editing",
                scenesCount = 5,
                completionPercent = 80,
                lastEdited = "Now",
                synopsis = "Original project data must never be lost if MP4 encoding fails."
            )
        )
        val clip = EditorTimelineClip(
            clipId = "clip-preserve-01",
            projectId = projectId,
            trackType = EditorTrackType.MAIN_VIDEO,
            title = "Opening Scene",
            filePath = "",
            startOffsetMs = 0L,
            durationMs = 2000L
        )
        database.editorTimelineDao().insertClip(clip)

        val out1 = File(app.cacheDir, "test_cinema_render_fail.mp4").apply { delete() }
        val renderingEngine = CinemaRenderingEngine(app)
        val r1 = renderingEngine.renderTimelineToMasterMp4(
            clips = listOf(clip),
            outputFile = out1,
            profile = CinemaRenderProfile(width = 1280, height = 720, fps = 24)
        )
        assertTrue("CinemaRenderingEngine must return Result.failure when MediaCodec is unavailable", r1.isFailure)
        assertFalse("No dummy 0x55 MP4 file may be left on disk", out1.exists())

        val out2 = File(app.cacheDir, "test_codec_renderer_fail.mp4").apply { delete() }
        val codecRenderer = CinemaMediaCodecRenderer()
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val r2 = codecRenderer.encodeSequenceToMp4(
            frames = listOf(RenderFrame(bitmap = bmp, durationFrames = 12, title = "Test")),
            outputFile = out2,
            options = RenderExportOptions(width = 1280, height = 720, fps = 24),
            onProgress = {}
        )
        bmp.recycle()
        assertTrue("CinemaMediaCodecRenderer must return Result.failure when MediaCodec is unavailable", r2.isFailure)
        assertFalse("No dummy 0x55 MP4 container may be written", out2.exists())

        val out3 = File(app.cacheDir, "test_service_export_fail.mp4").apply { delete() }
        val legacyExportService = VideoExportService(app)
        val r3 = legacyExportService.exportSequence(
            assetInputs = listOf(MediaAssetInput(filePath = "", durationMs = 1500L, title = "Test")),
            outputFile = out3
        )
        assertTrue("VideoExportService must return Result.failure when MediaCodec is unavailable", r3.isFailure)
        assertFalse("No dummy 0xAA MP4 file may be written", out3.exists())

        // Verify original project & timeline clips remain intact in Room
        val preservedProject = database.movieProjectDao().getProjectById(projectId)
        val preservedClips = database.editorTimelineDao().getClipsForProject(projectId)
        assertNotNull(preservedProject)
        assertEquals("Preserved Master Film", preservedProject!!.title)
        assertEquals(1, preservedClips.size)
        assertEquals("clip-preserve-01", preservedClips.first().clipId)
    }
}
