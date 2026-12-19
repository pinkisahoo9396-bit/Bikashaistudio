package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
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
import com.example.ai.providers.GenerationJobManager
import com.example.ai.providers.GenerationProviderRegistry
import com.example.character14.ReferenceAngleType
import com.example.character14.SupremeCharacterConsistencyEngine
import com.example.data.local.*
import com.example.data.models.GenerationMediaType
import com.example.data.models.GenerationMode
import com.example.director.IntelligentProviderRouter
import com.example.editor.ContinuityAuditManager
import com.example.production13.*
import com.example.ui.screens.VisualStudioComposeTab
import com.example.ui.screens.VisualStylesLibraryTab
import com.example.ui.screens.VisualVersionsAndQcTab
import com.example.ui.theme.DarkCinematicTheme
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
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase13VisualProductionE2ETest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var providerRegistry: GenerationProviderRegistry
    private lateinit var providerRouter: IntelligentProviderRouter
    private lateinit var jobManager: GenerationJobManager
    private lateinit var continuityAuditManager: ContinuityAuditManager
    private lateinit var characterEngine: SupremeCharacterConsistencyEngine
    private lateinit var realismEngine: VisualRealismAndEnhancementEngine
    private lateinit var visualManager: SupremeVisualProductionManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        FirebaseTestIsolation.initIsolatedDefaultFirebaseApp(
            context = context,
            applicationId = "1:1234567890:android:phase13test",
            projectId = "bikash-ai-studio-test",
            apiKey = "test-init-placeholder-key"
        )
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        providerRegistry = GenerationProviderRegistry(database.providerConfigDao())
        providerRouter = IntelligentProviderRouter(context, providerRegistry, database.providerConfigDao())
        jobManager = GenerationJobManager(context, database.generationJobDao(), database.generatedAssetDao(), providerRegistry)
        continuityAuditManager = ContinuityAuditManager(database)
        characterEngine = SupremeCharacterConsistencyEngine(context, database, providerRegistry, providerRouter)
        realismEngine = VisualRealismAndEnhancementEngine(context, database.visualAssetVersionDao(), database.visualQualityControlDao())
        visualManager = SupremeVisualProductionManager(
            context = context,
            database = database,
            providerRegistry = providerRegistry,
            providerRouter = providerRouter,
            jobManager = jobManager,
            continuityAuditManager = continuityAuditManager,
            characterEngine = characterEngine,
            realismAndEnhancementEngine = realismEngine
        )
    }

    @After
    fun tearDown() {
        database.close()
        File(context.filesDir, "adya_generated_assets").deleteRecursively()
        File(context.filesDir, "phase13_test_media").deleteRecursively()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
    }

    @Test
    fun testRoomMigration7To8CreatesAllPhase13And14TablesPreservingData() {
        val dbName = "migration_7_8_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS project_records (projectId TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, genre TEXT NOT NULL, language TEXT NOT NULL, durationMinutes INTEGER NOT NULL, visualStyle TEXT NOT NULL, videoQuality TEXT NOT NULL, status TEXT NOT NULL, scenesCount INTEGER NOT NULL, completionPercent INTEGER NOT NULL, synopsis TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                        db.execSQL("INSERT INTO project_records VALUES ('p-keep', 'Preserved Film', 'Drama', 'Hindi', 90, 'Cinema', '1080p', 'ACTIVE', 5, 40, 'Keep me', 1, 1)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val writable = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_7_8.migrate(writable)

        val projCursor = writable.query("SELECT title FROM project_records WHERE projectId = 'p-keep'")
        assertTrue(projCursor.moveToFirst())
        assertEquals("Preserved Film", projCursor.getString(0))
        projCursor.close()

        listOf(
            "phase13_visual_style_presets",
            "phase13_asset_versions",
            "phase13_visual_qc_reports",
            "phase14_character_profiles",
            "phase14_character_references",
            "phase14_character_scene_memory",
            "phase14_costume_timeline",
            "phase14_character_voice_dna",
            "phase14_character_scene_mappings",
            "phase14_character_versions"
        ).forEach { table ->
            val c = writable.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            assertTrue("Expected migrated table $table", c.moveToFirst())
            c.close()
        }
        writable.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun testHonestImageGenerationPaidGateAndAllCinematographyControls() = runBlocking {
        val pid = "proj-p13-1"
        assertEquals(12, CameraShotType.entries.size)
        assertEquals(10, CameraMovementType.entries.size)
        assertEquals(8, LightingPresetType.entries.size)

        // Paid Gemini operation without explicit user confirmation must be blocked
        val blockedPaid = visualManager.executeVisualProduction(
            VisualProductionRequest(
                projectId = pid,
                sceneNumber = 1,
                mode = GenerationMode.TEXT_TO_IMAGE,
                providerId = "gemini-image-services",
                prompt = "Warrior standing on rain-slicked fortress ramparts",
                requestedResolution = ProductionResolutionOption.RES_4K,
                userConfirmedPaidOperation = false
            )
        )
        assertTrue(blockedPaid.isFailure)
        assertTrue(blockedPaid.exceptionOrNull()?.message?.contains("approval", ignoreCase = true) == true)

        // When Firebase AI Logic cannot reach cloud in unit-test sandbox, returns honest error instead of fake Canvas 4K
        val geminiOffline = visualManager.executeVisualProduction(
            VisualProductionRequest(
                projectId = pid,
                sceneNumber = 1,
                mode = GenerationMode.TEXT_TO_IMAGE,
                providerId = "gemini-image-services",
                prompt = "Warrior standing on rain-soaked fortress ramparts",
                cameraShot = CameraShotType.LOW_ANGLE,
                cameraMovement = CameraMovementType.CRANE,
                lighting = LightingPresetType.VOLUMETRIC,
                aspectRatio = "16:9",
                requestedResolution = ProductionResolutionOption.RES_4K,
                userConfirmedPaidOperation = true
            )
        )
        assertTrue("Expected honest cloud failure in offline unit test instead of fake canvas fallback", geminiOffline.isFailure)

        // Local storyboard preview engine renders honest 1280x720 non-4K asset with cinematography prompt injection
        val createdRes = visualManager.executeVisualProduction(
            VisualProductionRequest(
                projectId = pid,
                sceneNumber = 1,
                mode = GenerationMode.TEXT_TO_IMAGE,
                providerId = "standalone-seedance-original",
                prompt = "Warrior standing on rain-soaked fortress ramparts",
                cameraShot = CameraShotType.LOW_ANGLE,
                cameraMovement = CameraMovementType.CRANE,
                lighting = LightingPresetType.VOLUMETRIC,
                aspectRatio = "16:9",
                requestedResolution = ProductionResolutionOption.RES_4K
            )
        )
        assertTrue(createdRes.isSuccess)
        val version = createdRes.getOrThrow()
        assertEquals(1, version.versionNumber)
        assertEquals("PENDING", version.approvalStatus)
        assertFalse("1280x720 preview must NOT claim native 4K", version.isNativeResolution)
        assertTrue(version.outputResolutionLabel.contains("NOT Native 4K"))
        assertTrue(version.promptUsed.contains("Warrior"))
    }

    @Test
    fun testUnconfiguredVideoProviderAndLongFormClipPlannerHonesty() = runBlocking {
        val pid = "proj-p13-vid"
        val unconfigured = visualManager.executeVisualProduction(
            VisualProductionRequest(
                projectId = pid,
                sceneNumber = 1,
                mode = GenerationMode.TEXT_TO_VIDEO,
                providerId = "google-veo",
                prompt = "Helicopter crane shot over Himalayan pass",
                userConfirmedPaidOperation = true
            )
        )
        assertTrue(unconfigured.isFailure)
        assertTrue(unconfigured.exceptionOrNull()?.message?.contains("UNCONFIGURED", ignoreCase = true) == true)

        val clipPlan = visualManager.planLongFormMovieClips(pid, "google-veo", requestedTotalDurationSeconds = 42)
        assertEquals(15, clipPlan.maxClipDurationSupportedSeconds)
        assertEquals(3, clipPlan.clips.size)
        assertEquals(listOf(15, 15, 12), clipPlan.clips.map { it.durationSeconds })
        assertTrue(clipPlan.warningMessage.contains("Split 42s into 3"))
    }

    @Test
    fun testStyleLibrarySeedCustomCrudAndPolicyBlocking() = runBlocking {
        val pid = "proj-p13-styles"
        val seeded = visualManager.ensureDefaultPresetsSeeded(pid)
        assertEquals(10, seeded.size)
        assertTrue(seeded.any { it.name == "Photorealistic Cinema" })
        assertTrue(seeded.any { it.name == "Bollywood Cinema" })
        assertTrue(seeded.any { it.name == "Mythological Epic" })

        val rejectedPolicy = visualManager.saveCustomStylePreset(
            projectId = pid,
            name = "In the style of famous painter",
            category = "Custom",
            description = "Exact copy of copyrighted footage",
            lightingDirective = "Daylight",
            colorPaletteDirective = "Bright",
            cameraLookDirective = "50mm",
            negativeDirectives = ""
        )
        assertTrue(rejectedPolicy.isFailure)

        val validCustom = visualManager.saveCustomStylePreset(
            projectId = pid,
            name = "Monsoon Noir Custom",
            category = "Thriller",
            description = "Wet asphalt specular highlights and moody sodium lights",
            lightingDirective = "Backlight rain droplets",
            colorPaletteDirective = "Amber and deep slate",
            cameraLookDirective = "35mm anamorphic",
            negativeDirectives = "daylight"
        )
        assertTrue(validCustom.isSuccess)
        assertEquals(11, visualManager.ensureDefaultPresetsSeeded(pid).size)
    }

    @Test
    fun testRealBitmapEnhancementsPreserveOriginalAndHonestCloudVideoErrors() = runBlocking {
        val pid = "proj-p13-enh"
        val mediaDir = File(context.filesDir, "phase13_test_media").apply { mkdirs() }
        val srcFile = File(mediaDir, "source_still.png")
        val bmp = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.rgb(60, 90, 130))
        FileOutputStream(srcFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val srcUri = Uri.fromFile(srcFile).toString()

        val v1 = VisualAssetVersionEntity(
            versionId = "ver-src-1",
            assetId = "asset-enh-1",
            projectId = pid,
            sceneNumber = 1,
            versionNumber = 1,
            parentVersionId = null,
            mediaType = GenerationMediaType.IMAGE.name,
            fileUri = srcUri,
            thumbnailUri = srcUri,
            originalAssetUri = srcUri,
            providerId = "gemini-image-services",
            promptUsed = "Moody night alley",
            nativeWidth = 320,
            nativeHeight = 180,
            outputWidth = 320,
            outputHeight = 180,
            nativeResolutionLabel = "320x180",
            outputResolutionLabel = "320x180",
            isNativeResolution = true,
            isUpscaled = false,
            upscaleMethod = null,
            enhancementOperationsJson = "Original Render",
            approvalStatus = "PENDING",
            regenerationNotes = "Initial render"
        )
        database.visualAssetVersionDao().upsertVersion(v1)

        // Software upscale -> produces new file, preserves originalAssetUri, marks isNative=false & isUpscaled=true
        val upscaledRes = realismEngine.applyEnhancement(
            sourceVersion = v1,
            operation = EnhancementOperation.UPSCALE_IMAGE,
            targetResolution = ProductionResolutionOption.RES_2K,
            targetAspectRatio = "16:9"
        )
        assertTrue(upscaledRes.isSuccess)
        val v2 = upscaledRes.getOrThrow()
        assertEquals(2, v2.versionNumber)
        assertEquals(srcUri, v2.originalAssetUri)
        assertNotEquals(srcUri, v2.fileUri)
        assertFalse(v2.isNativeResolution)
        assertTrue(v2.isUpscaled)
        assertEquals(2048, v2.outputWidth)
        assertEquals(1152, v2.outputHeight)
        assertTrue(File(Uri.parse(v2.fileUri).path!!).exists())

        // Color & Sharpening enhancements on v2
        val colorRes = realismEngine.applyEnhancement(v2, EnhancementOperation.COLOR_CORRECTION)
        assertTrue(colorRes.isSuccess)
        val v3 = colorRes.getOrThrow()
        assertEquals(3, v3.versionNumber)
        assertEquals(srcUri, v3.originalAssetUri)

        // Verify original bitmap remains untouched at 320x180
        val origOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(srcFile.absolutePath, origOpts)
        assertEquals(320, origOpts.outWidth)
        assertEquals(180, origOpts.outHeight)

        // Video GPU enhancement honestly fails when external cloud backend is unconfigured
        val videoStabilize = realismEngine.applyEnhancement(v1, EnhancementOperation.VIDEO_STABILIZATION)
        assertTrue(videoStabilize.isFailure)
        assertTrue(videoStabilize.exceptionOrNull() is UnsupportedOperationException)
    }

    @Test
    fun testRealismInspectionQcStatusesAndApprovedVersionProtection() = runBlocking {
        val pid = "proj-p13-qc"
        val res = visualManager.executeVisualProduction(
            VisualProductionRequest(
                projectId = pid,
                sceneNumber = 1,
                mode = GenerationMode.TEXT_TO_IMAGE,
                providerId = "standalone-seedance-original",
                prompt = "Temple courtyard at golden hour",
                aspectRatio = "16:9",
                requestedResolution = ProductionResolutionOption.RES_720P
            )
        )
        assertTrue(res.isSuccess)
        val v1 = res.getOrThrow()

        // 11-dimension realism report
        val realism = realismEngine.analyzeVisualRealism(v1.assetId, v1.fileUri, GenerationMediaType.IMAGE, "Temple courtyard")
        assertEquals(11, realism.dimensions.size)
        assertTrue(realism.disclaimer.contains("subjective"))

        // QC PASS / WARNING check on valid 1280x720 image
        val qcValid = realismEngine.runVisualQualityControl(
            projectId = pid,
            assetId = v1.assetId,
            assetUri = v1.fileUri,
            mediaType = GenerationMediaType.IMAGE,
            sceneNumber = 1,
            expectedAspectRatio = "16:9"
        )
        assertTrue(qcValid.fileExists)
        assertTrue(qcValid.isPlayableOrDecodable)
        assertEquals(9, qcValid.checks.size)
        assertNotEquals(QcDecisionStatus.BLOCKED, qcValid.overallStatus)

        // QC BLOCKED check on missing file URI
        val qcMissing = realismEngine.runVisualQualityControl(
            projectId = pid,
            assetId = "missing-asset",
            assetUri = "file:///nonexistent_missing_frame.png",
            mediaType = GenerationMediaType.VIDEO,
            sceneNumber = 2,
            expectedAspectRatio = "16:9"
        )
        assertEquals(QcDecisionStatus.BLOCKED, qcMissing.overallStatus)
        assertFalse(qcMissing.fileExists)

        // Approve v1 & verify overwrite protection blocks unconfirmed regeneration/restore
        val approved = visualManager.approveAssetVersion(v1.versionId).getOrThrow()
        assertEquals("APPROVED", approved.approvalStatus)

        val blockedRegen = visualManager.regenerateSceneAsset(
            previousVersion = approved,
            newRequest = VisualProductionRequest(
                projectId = pid,
                sceneNumber = 1,
                mode = GenerationMode.TEXT_TO_IMAGE,
                providerId = "standalone-seedance-original",
                prompt = "Alt take"
            ),
            regenerationNotes = "Try brighter framing",
            confirmOverwriteApproved = false
        )
        assertTrue(blockedRegen.isFailure)

        // Explicit confirmation succeeds cleanly while preserving v1
        val confirmedRegen = visualManager.regenerateSceneAsset(
            previousVersion = approved,
            newRequest = VisualProductionRequest(
                projectId = pid,
                sceneNumber = 1,
                mode = GenerationMode.TEXT_TO_IMAGE,
                providerId = "standalone-seedance-original",
                prompt = "Alt brighter framing"
            ),
            regenerationNotes = "Explicitly confirmed alt take",
            confirmOverwriteApproved = true
        )
        assertTrue(confirmedRegen.isSuccess)
        val v2 = confirmedRegen.getOrThrow()
        assertEquals(2, v2.versionNumber)
        assertEquals(v1.originalAssetUri, v2.originalAssetUri)
    }

    @Test
    fun testPhase13ComposeUiControlsAndInteractions() {
        var submittedRequest: VisualProductionRequest? = null
        val sampleCap = ProviderVisualCapabilities(
            providerId = "gemini-image-services",
            providerName = "Gemini Image Services",
            mediaType = GenerationMediaType.IMAGE,
            supportedModes = listOf(GenerationMode.TEXT_TO_IMAGE, GenerationMode.IMAGE_TO_IMAGE),
            supportedAspectRatios = listOf("16:9", "9:16"),
            supportedResolutions = listOf("1K (1024x1024)"),
            supportedDurationsSeconds = emptyList(),
            supportsReferenceImages = true,
            maxNativeResolutionLabel = "Up to 4K when returned by model; local preview fallback is 1280x720",
            verifiedStatus = com.example.director.VerifiedProviderStatus.VERIFIED_READY,
            pricingNotice = "$0.020 est.",
            limitationNote = "Honest disclosure active."
        )

        composeTestRule.setContent {
            DarkCinematicTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    VisualStudioComposeTab(
                        projectId = "proj-ui-13",
                        capabilities = listOf(sampleCap),
                        presets = SupremeVisualProductionManager.BUILT_IN_STYLE_PRESETS,
                        profiles = emptyList(),
                        continuityInspection = VisualContinuityInspection(
                            sceneNumber = 1,
                            checkedDimensions = listOf("Lighting", "Location"),
                            warnings = emptyList(),
                            suggestions = listOf("Aligned"),
                            isAligned = true
                        ),
                        onSubmitProduction = { submittedRequest = it }
                    )
                    VisualStylesLibraryTab(
                        presets = SupremeVisualProductionManager.BUILT_IN_STYLE_PRESETS,
                        onSaveCustomPreset = { _, _, _, _, _, _, _ -> }
                    )
                    VisualVersionsAndQcTab(
                        versions = emptyList(),
                        qcReports = emptyList(),
                        onApprove = {},
                        onReject = { _, _ -> },
                        onRestore = { _, _ -> },
                        onInspectQc = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Generation Mode & Provider Capabilities").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vp_paid_confirm_checkbox").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("vp_generate_button").performScrollTo().performClick()
        assertNotNull(submittedRequest)
        assertTrue(submittedRequest!!.userConfirmedPaidOperation)
        composeTestRule.onNodeWithText("Cinema Visual Style Library (10)").performScrollTo().assertIsDisplayed()
    }
}
