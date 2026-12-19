package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ai.CinemaGeminiAiService
import com.example.ai.providers.GenerationProviderRegistry
import com.example.data.local.*
import com.example.director.IntelligentProviderRouter
import com.example.ecosystem.CinemaEngine
import com.example.editor.EditorTimelineClip
import com.example.editor.EditorTrackType
import com.example.intelligence2.SceneRegenerationAndContinuityEngine
import com.example.music17.Phase17AudioTrack
import com.example.ui.AppScreen
import com.example.ui.screens.VfxControlRoomCallbacks
import com.example.ui.screens.VfxControlRoomContent
import com.example.ui.theme.DarkCinematicTheme
import com.example.vfx18.*
import com.example.testing.FirebaseTestIsolation
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.delay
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
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class Phase18VfxControlRoomE2ETest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var localService: LocalVfxCompositorAndRenderService
    private lateinit var directorEngine: VfxDirectorAndConsistencyEngine
    private lateinit var renderManager: VfxRenderAndProviderManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        FirebaseTestIsolation.initIsolatedDefaultFirebaseApp(
            context = context,
            applicationId = "1:1234567890:android:p18test",
            projectId = "test-p18-proj",
            apiKey = "test-api-key-only"
        )
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val geminiService = CinemaGeminiAiService()
        val providerRegistry = GenerationProviderRegistry(database.providerConfigDao())
        val providerRouter = IntelligentProviderRouter(context, providerRegistry, database.providerConfigDao())
        val continuityEngine = SceneRegenerationAndContinuityEngine(context, database, geminiService, providerRouter)
        localService = LocalVfxCompositorAndRenderService(context)
        directorEngine = VfxDirectorAndConsistencyEngine(context, database, localService, continuityEngine)
        renderManager = VfxRenderAndProviderManager(context, database, localService, directorEngine)
    }

    @After
    fun tearDown() {
        database.close()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
    }

    @Test
    fun testRoomMigration11To12PreservesPhase17DataAndCreatesAllPhase18Tables() {
        val dbName = "p18_mig_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(11) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS phase17_audio_assets (assetId TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL)")
                        db.execSQL("INSERT INTO phase17_audio_assets VALUES ('aud-keep-1', 'Heroic Brass Score v1')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val writable = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_11_12.migrate(writable)

        val cKeep = writable.query("SELECT title FROM phase17_audio_assets WHERE assetId = 'aud-keep-1'")
        assertTrue(cKeep.moveToFirst())
        assertEquals("Heroic Brass Score v1", cKeep.getString(0))
        cKeep.close()

        val expectedTables = listOf(
            "phase18_vfx_assets",
            "phase18_cgi_assets",
            "phase18_vfx_layers",
            "phase18_vfx_timeline_items",
            "phase18_vfx_versions",
            "phase18_scene_vfx_recommendations",
            "phase18_vfx_render_jobs",
            "phase18_vfx_qc_reports",
            "phase18_vfx_providers"
        )
        expectedTables.forEach { table ->
            val cursor = writable.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            assertTrue("Missing table $table after MIGRATION_11_12", cursor.moveToFirst())
            cursor.close()
        }
        writable.close()
    }

    @Test
    fun testPhase18EndToEndSmallSceneVfxCgiCompositorTimelineDirectorRenderAndQc() { runBlocking {
        val pid = "proj-superhero-18"

        // 1. Seed existing project, scene, storyboard, approved Character DNA ref, and Phase 17 audio clip
        database.movieProjectDao().insertOrUpdate(
            MovieProjectEntity(
                projectId = pid,
                title = "Vikram: Stormfall",
                genre = "Superhero Action",
                language = "Hindi",
                durationMinutes = 12,
                visualStyle = "IMAX Anamorphic",
                videoQuality = "1080p",
                status = "IN_PRODUCTION",
                scenesCount = 1,
                completionPercent = 65,
                lastEdited = "2026-11-16",
                synopsis = "Hero lands on wet tarmac during lightning storm."
            )
        )
        database.screenplayDao().insertAll(
            listOf(
                ScreenplaySceneEntity(
                    projectId = pid,
                    sceneNumber = 1,
                    id = "sc-1",
                    sceneTitle = "EXT. HARBOR TARMAC - NIGHT STORM",
                    intExt = "EXT",
                    location = "Harbor Tarmac",
                    timeOfDay = "NIGHT",
                    characterNamesJson = "[\"Vikram\"]",
                    actionDescription = "Vikram executes a superhero landing slam, cracking asphalt with flying debris, shockwave and lightning battle energy.",
                    dialoguesJson = "[]",
                    emotionalDirection = "Intense heroic resolve",
                    sceneTransition = "CUT"
                )
            )
        )
        database.storyboardDao().insertAll(
            listOf(
                StoryboardShotEntity(
                    projectId = pid, sceneNumber = 1, shotNumber = 1, id = "sh-1",
                    visualDescription = "Low-angle wide shot of superhero impact crater and sparks",
                    characterPositioning = "Center frame", cameraAngle = "Low Angle",
                    cameraMovement = "Crash Push-In", lighting = "Cold Lightning + Amber Fire",
                    environment = "Wet Harbor", imageGenerationPrompt = "Hero landing", videoGenerationPrompt = "Impact"
                )
            )
        )
        database.supremeCharacterProfileDao().upsertProfile(
            SupremeCharacterProfileEntity(
                projectId = pid, characterId = "char-vikram", characterName = "Vikram",
                role = "Protagonist", biography = "Guardian", ageAppearance = "30s",
                faceDescription = "Sharp jawline, determined gaze", hairStyle = "Short swept",
                hairColor = "Black", eyeDescription = "Dark brown", skinAppearance = "Warm olive",
                bodyProportions = "Athletic", clothing = "Obsidian & Gold Tactical Suit",
                accessories = "Energy gauntlet", distinctiveFeatures = "Temple scar",
                personality = "Stoic", emotionalCharacteristics = "Resilient",
                voiceDescription = "Deep baritone", dialogueStyle = "Measured",
                relationshipsSummary = "Solo", isFaceLocked = true, isClothingLocked = true
            )
        )
        val lockedRefUri = "file:///locked/vikram_front_approved_v1.png"
        database.characterReferenceAssetDao().upsertReference(
            CharacterReferenceAssetEntity(
                referenceId = "ref-vikram-1",
                projectId = pid,
                characterId = "char-vikram",
                angleType = "FRONT_FACE",
                label = "Vikram Approved Front Ref",
                imageUri = lockedRefUri,
                versionNumber = 1,
                isApproved = true,
                isLocked = true
            )
        )
        database.audioTimelineClipDao().upsertClip(
            AudioTimelineClipEntity(
                clipId = "aud-boom-1",
                projectId = pid,
                sceneNumber = 1,
                trackType = Phase17AudioTrack.SOUND_EFFECTS.name,
                assetId = "sfx-impact",
                title = "Sub-Bass Impact Boom",
                filePath = "/tmp/impact.wav",
                startOffsetMs = 0L,
                durationMs = 4000L
            )
        )
        database.editorTimelineDao().insertClip(
            EditorTimelineClip(
                clipId = "vid-main-1",
                projectId = pid,
                trackType = EditorTrackType.MAIN_VIDEO,
                title = "Scene 1 Main Plate",
                filePath = "",
                startOffsetMs = 0L,
                durationMs = 4000L,
                sceneNumber = 1
            )
        )

        // 2. Verify all 30 Special FX presets & all 4 categories
        assertEquals(30, VfxCatalog.ALL_30_EFFECTS.size)
        assertEquals(8, VfxCatalog.byCategory(VfxEffectCategory.ENVIRONMENT).size)
        assertEquals(8, VfxCatalog.byCategory(VfxEffectCategory.ACTION).size)
        assertEquals(8, VfxCatalog.byCategory(VfxEffectCategory.FANTASY).size)
        assertEquals(6, VfxCatalog.byCategory(VfxEffectCategory.SCI_FI).size)

        val rainPreset = VfxCatalog.findByCode("ENV_RAIN")!!
        val rainAsset = directorEngine.generateSpecialEffectAsset(pid, 1, rainPreset).getOrThrow()
        assertTrue(File(rainAsset.filePath).exists())
        assertTrue(File(rainAsset.filePath).length() > 100L)
        assertNotNull(BitmapFactory.decodeFile(rainAsset.filePath))

        // 3. Verify CGI & 3D Asset Workspace (all 8 types + honest GLB backend status)
        assertEquals(8, CgiAssetType.entries.size)
        val localCgi = directorEngine.createCgi3dAsset(
            pid, 1, CgiAssetType.VEHICLE, "Interceptor Jet", "Patrol jet", "Blue rim", "#00E5FF", "PNG_RGBA_TURNTABLE"
        ).getOrThrow()
        assertEquals("LOCAL_PREVIEW_READY", localCgi.pipelineSupportStatus)
        assertTrue(File(localCgi.previewRasterPath).exists())

        val glbCgi = directorEngine.createCgi3dAsset(
            pid, 1, CgiAssetType.CREATURE, "Sky Leviathan", "Winged beast", "Overcast", "#B388FF", "GLB"
        ).getOrThrow()
        assertEquals("REQUIRES_BLENDER_BACKEND", glbCgi.pipelineSupportStatus)

        // 4. AI Scene-Aware VFX Director + Approve / Modify / Reject
        val recs = directorEngine.generateSceneAwareVfxRecommendations(pid, 1)
        assertTrue("Expected superhero landing / battle recs", recs.size >= 3)
        assertTrue(recs.any { it.recommendedEffectCode in listOf("ENV_DUST_STORM", "ACT_GROUND_DESTRUCTION", "ACT_SHOCKWAVE") })

        val approveRes = directorEngine.respondToRecommendation(recs[0].recId, "APPROVED").getOrThrow()
        assertEquals("APPROVED", approveRes.status)
        val modRes = directorEngine.respondToRecommendation(recs[1].recId, "MODIFIED", "Lower opacity to 65%").getOrThrow()
        assertEquals("MODIFIED", modRes.status)
        val rejRes = directorEngine.respondToRecommendation(recs[2].recId, "REJECTED").getOrThrow()
        assertEquals("REJECTED", rejRes.status)

        // 5. Verify Character & Environment Continuity Guard never touches locked ref
        val audit = directorEngine.auditCharacterAndEnvironmentConsistency(pid, 1)
        assertTrue(audit.characterIdentityPreserved)
        assertEquals(1, audit.approvedRefsLockedCount)
        val refStillIntact = database.characterReferenceAssetDao().getReferencesForProject(pid).single()
        assertEquals(lockedRefUri, refStillIntact.imageUri)
        assertTrue(refStillIntact.isLocked)

        // 6. Compositing Engine: Chroma Key, Masking, Color Correction, Z-Order, and honest Motion Tracking/Roto gate
        val chromaLayer = renderManager.addCompositingLayer(pid, 1, "Hero Cutout", "FOREGROUND", chromaKeyEnabled = true)
        val updatedLayer = renderManager.updateCompositingLayer(
            layerId = chromaLayer.layerId,
            opacity = 0.9f,
            scale = 1.1f,
            rotationDeg = 4f,
            maskShape = "RADIAL_VIGNETTE",
            tempAdjust = 0.15f,
            contrastAdjust = 1.2f
        ).getOrThrow()
        assertEquals("RADIAL_VIGNETTE", updatedLayer.maskShape)
        assertFalse(updatedLayer.motionTrackingEnabled)
        assertFalse(updatedLayer.rotoscopingEnabled)

        val trackAttempt = renderManager.updateCompositingLayer(chromaLayer.layerId, requestMotionTracking = true)
        assertTrue("Motion tracking must fail honestly when unconfigured", trackAttempt.isFailure)
        val rotoAttempt = renderManager.updateCompositingLayer(chromaLayer.layerId, requestRotoscoping = true)
        assertTrue("Rotoscoping must fail honestly when unconfigured", rotoAttempt.isFailure)

        val previewPng = renderManager.renderLiveCompositePreview(pid, 1, 1000L).getOrThrow()
        assertTrue(previewPng.exists() && previewPng.length() > 500L)

        // 7. VFX Timeline: Keyframes, Duplicate, Replace, Undo, Redo + EditorTimelineClip sync preserving MAIN_VIDEO
        val itemsBefore = database.vfxTimelineItemDao().getForScene(pid, 1)
        val firstItem = itemsBefore.first()
        val kfSaved = directorEngine.updateTimelineItemTimingAndKeyframes(
            firstItem.itemId, 200L, 2400L, VfxTimelineKeyframe(startOpacity = 0.4f, endOpacity = 0.95f)
        ).getOrThrow()
        assertEquals(2400L, kfSaved.durationMs)

        val dup = directorEngine.duplicateTimelineItem(firstItem.itemId).getOrThrow()
        val countAfterDup = database.vfxTimelineItemDao().getForScene(pid, 1).size
        assertEquals(itemsBefore.size + 1, countAfterDup)

        val replaced = directorEngine.replaceTimelineItemEffect(dup.itemId, VfxCatalog.findByCode("FAN_LIGHTNING")!!).getOrThrow()
        assertEquals("FAN_LIGHTNING", replaced.effectCode)

        val undoMsg = directorEngine.undoTimelineLastAction(pid, 1).getOrThrow()
        assertTrue(undoMsg.contains("Undid"))
        val afterUndo = database.vfxTimelineItemDao().getById(dup.itemId)!!
        assertNotEquals("FAN_LIGHTNING", afterUndo.effectCode)

        val redoMsg = directorEngine.redoTimelineAction(pid, 1).getOrThrow()
        assertTrue(redoMsg.contains("Redid"))
        val afterRedo = database.vfxTimelineItemDao().getById(dup.itemId)!!
        assertEquals("FAN_LIGHTNING", afterRedo.effectCode)

        val editorClips = database.editorTimelineDao().getClipsForProject(pid)
        assertTrue("MAIN_VIDEO clip must be preserved during VFX sync", editorClips.any { it.clipId == "vid-main-1" })
        assertTrue("VFX_OVERLAY track must receive synced VFX items", editorClips.any { it.trackType == EditorTrackType.VFX_OVERLAY })

        // 8. VFX Library Favorite & Search
        val favAsset = directorEngine.toggleAssetFavorite(rainAsset.assetId)!!
        assertTrue(favAsset.isFavorite)

        // 9. Provider Statuses & Diagnostics
        val providers = renderManager.refreshAndGetProviders()
        assertEquals("CONNECTED", providers.first { it.providerId == "local-android-compositor" }.status)
        assertEquals("NOT_CONFIGURED", providers.first { it.providerId == "blender-3d-worker" }.status)
        assertEquals("NOT_CONFIGURED", providers.first { it.providerId == "ffmpeg-compositor" }.status)
        assertEquals("NOT_CONFIGURED", providers.first { it.providerId == "veo-vfx" }.status)
        assertEquals("NOT_CONFIGURED", renderManager.testVfxProviderConnection("cloud-render-farm").status)
        assertEquals("CONNECTED", renderManager.testVfxProviderConnection("local-android-compositor").status)

        // 10. Render Queue: Real PNG Render + Honest Cloud Failure + Cancel + Retry
        val caps = localService.getSupportedCapabilities()
        val pngCap = caps.first { it.format == "PNG_COMPOSITE" }
        val cloudCap = caps.first { it.format == "CLOUD_RENDER" }

        val localJob = renderManager.enqueueAndExecuteRenderJob(pid, 1, "Local Composite Pass", "local-android-compositor", pngCap, this)
        val cloudJob = renderManager.enqueueAndExecuteRenderJob(pid, 1, "4K EXR Cloud Pass", "cloud-render-farm", cloudCap, this)
        var doneLocal = database.vfxRenderJobDao().getById(localJob.jobId)!!
        var localPoll = 0
        while (doneLocal.status in setOf("QUEUED", "PROCESSING") && localPoll++ < 50) {
            delay(100)
            doneLocal = database.vfxRenderJobDao().getById(localJob.jobId)!!
        }
        assertEquals("COMPLETED", doneLocal.status)
        assertTrue(File(doneLocal.outputFilePath).exists())

        var doneCloud = database.vfxRenderJobDao().getById(cloudJob.jobId)!!
        var cloudPoll = 0
        while (doneCloud.status in setOf("QUEUED", "PROCESSING") && cloudPoll++ < 50) {
            delay(100)
            doneCloud = database.vfxRenderJobDao().getById(cloudJob.jobId)!!
        }
        assertEquals("FAILED", doneCloud.status)
        assertTrue(doneCloud.errorMessage.contains("API Not Configured"))

        val retriedJob = renderManager.retryRenderJob(cloudJob.jobId, this, switchToLocalPngFallback = true).getOrThrow()
        var doneRetried = database.vfxRenderJobDao().getById(retriedJob.jobId)
        var retryPoll = 0
        while (doneRetried?.status in setOf("QUEUED", "PROCESSING") && retryPoll++ < 50) {
            delay(100)
            doneRetried = database.vfxRenderJobDao().getById(retriedJob.jobId)
        }
        assertEquals("COMPLETED", doneRetried?.status)

        val cancelTarget = renderManager.enqueueAndExecuteRenderJob(pid, 1, "Cancel Test Pass", "local-android-compositor", pngCap, this)
        val cancelled = renderManager.cancelRenderJob(cancelTarget.jobId)!!
        assertEquals("CANCELLED", cancelled.status)

        // 11. Quality Control (8 Checks)
        val qcReport = renderManager.runQualityControlAudit(pid, 1)
        assertTrue(qcReport.checksJson.contains("MISSING_EFFECTS"))
        assertTrue(qcReport.checksJson.contains("AV_VFX_SYNC"))
        assertTrue(qcReport.checksJson.contains("BOUNDARIES"))

        // 12. Registry target check & Reopen Persistence check
        assertEquals(AppScreen.VFX_CONTROL_ROOM, CinemaEngine.VFX_ENGINE.targetScreen)
        val reopened = renderManager.loadControlRoomSnapshot(pid, 1)
        assertTrue(reopened.vfxAssets.isNotEmpty())
        assertTrue(reopened.cgiAssets.size >= 2)
        assertTrue(reopened.compositeLayers.isNotEmpty())
        assertTrue(reopened.timelineItems.isNotEmpty())
        assertTrue(reopened.renderJobs.any { it.status == "COMPLETED" })
        assertNotNull(reopened.latestQcReport)
    } }

    @Test
    fun testVfxControlRoomComposeUiAllTabsAndHonestGatingDisplay() {
        var appliedPresetCode: String? = null
        var createdCgi = false
        var addedChroma = false
        var undoTriggered = false
        var analyzeTriggered = false
        var approveTriggered = false
        var qcTriggered = false

        val sampleAsset = VfxAssetEntity(
            assetId = "ui-vfx-1", projectId = "proj-ui", sceneNumber = 1,
            libraryCategory = "WEATHER", presetCode = "ENV_RAIN",
            title = "Realistic Rain (v1)", description = "Rain streaks",
            assetKind = "SPECIAL_FX_OVERLAY"
        )
        val sampleLayer = VfxCompositeLayerEntity(
            layerId = "ui-layer-1", projectId = "proj-ui", sceneNumber = 1,
            layerName = "Rain Layer", layerRole = "VFX_OVERLAY"
        )
        val sampleItem = VfxTimelineItemEntity(
            itemId = "ui-tl-1", projectId = "proj-ui", sceneNumber = 1,
            layerIndex = 0, effectCode = "ENV_RAIN", effectTitle = "Realistic Rain (v1)",
            category = "ENVIRONMENT"
        )
        val sampleRec = SceneVfxRecommendationEntity(
            recId = "ui-rec-1", projectId = "proj-ui", sceneNumber = 1,
            recommendedEffectCode = "ACT_SHOCKWAVE", recommendedEffectName = "Shockwaves",
            category = "Action Effects", rationale = "Impact landing burst",
            continuityNotes = "Locked chars: 1/1"
        )
        val snapshot = VfxControlRoomSnapshot(
            projectId = "proj-ui",
            projectTitle = "Stormfall",
            selectedSceneNumber = 1,
            vfxAssets = listOf(sampleAsset),
            compositeLayers = listOf(sampleLayer),
            timelineItems = listOf(sampleItem),
            canUndoTimeline = true,
            canRedoTimeline = true,
            sceneRecommendations = listOf(sampleRec),
            providers = listOf(
                VfxProviderStatusEntity(
                    providerId = "local-android-compositor",
                    displayName = "Adya On-Device Canvas & MediaCodec VFX",
                    providerType = "LOCAL_COMPOSITOR",
                    capabilitiesJson = "PNG Composite",
                    status = "CONNECTED",
                    configDetail = "Ready",
                    lastTestResult = "Verified",
                    requiresBackendCredentials = false
                )
            ),
            supportedRenderCapabilities = localService.getSupportedCapabilities(),
            consistencyAudit = VfxConsistencyAuditResult(
                projectId = "proj-ui", sceneNumber = 1,
                characterIdentityPreserved = true, approvedRefsLockedCount = 1,
                costumeSummary = "Obsidian Suit", lightingTone = "Cold Lightning",
                environmentAnchor = "Harbor Tarmac", paletteHex = "#00E5FF",
                effectDirection = "CENTER_OUTWARD", warnings = emptyList()
            ),
            latestQcReport = VfxQcReportEntity(
                projectId = "proj-ui", sceneNumber = 1, overallStatus = "READY",
                checksJson = "[]", warningsJson = "[]", recommendationsJson = "[]",
                summary = "Scene #1 VFX QC: READY (8/8 checks passed)"
            )
        )

        composeTestRule.setContent {
            DarkCinematicTheme {
                VfxControlRoomContent(
                    snapshot = snapshot,
                    feedback = "Ready for VFX compositing",
                    isBusy = false,
                    callbacks = VfxControlRoomCallbacks(
                        onRunQc = { qcTriggered = true },
                        onGenerateSpecialEffect = { _, preset -> appliedPresetCode = preset.code },
                        onCreateCgiAsset = { _, _, _, _, _ -> createdCgi = true },
                        onAddCompositeLayer = { _, _, _ -> addedChroma = true },
                        onUndoTimeline = { undoTriggered = true },
                        onAnalyzeSceneVfx = { analyzeTriggered = true },
                        onRespondRecommendation = { _, decision, _ -> if (decision == "APPROVED") approveTriggered = true }
                    )
                )
            }
        }
        composeTestRule.waitForIdle()

        // Tab 0: VFX Studio & Special FX Generator
        composeTestRule.onNodeWithTag("vfx_control_room_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vfx_quick_qc_button").performClick()
        assertTrue(qcTriggered)
        composeTestRule.onNodeWithTag("vfx_tab0_list").performScrollToNode(hasTestTag("vfx_generate_ENV_RAIN"))
        composeTestRule.onNodeWithTag("vfx_generate_ENV_RAIN").performClick()
        assertEquals("ENV_RAIN", appliedPresetCode)

        // Tab 1: CGI 3D & Reusable Library
        composeTestRule.onNodeWithTag("vfx_tab_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vfx_tab1_list").performScrollToNode(hasTestTag("create_cgi_asset_btn"))
        composeTestRule.onNodeWithTag("create_cgi_asset_btn").performClick()
        assertTrue(createdCgi)
        composeTestRule.onNodeWithTag("vfx_tab1_list").performScrollToNode(hasTestTag("vfx_import_custom_btn"))
        composeTestRule.onNodeWithTag("vfx_import_custom_btn").assertIsDisplayed()

        // Tab 2: Compositor & Timeline (with honest Motion Tracking & Rotoscoping gating banner)
        composeTestRule.onNodeWithTag("vfx_tab_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vfx_tab2_list").performScrollToNode(hasTestTag("vfx_honest_gating_banner"))
        composeTestRule.onNodeWithTag("vfx_honest_gating_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vfx_tab2_list").performScrollToNode(hasTestTag("vfx_add_chromakey_layer_btn"))
        composeTestRule.onNodeWithTag("vfx_add_chromakey_layer_btn").performClick()
        assertTrue(addedChroma)
        composeTestRule.onNodeWithTag("vfx_tab2_list").performScrollToNode(hasTestTag("vfx_timeline_undo_btn"))
        composeTestRule.onNodeWithTag("vfx_timeline_undo_btn").performClick()
        assertTrue(undoTriggered)

        // Tab 3: AI Director, Render & QC
        composeTestRule.onNodeWithTag("vfx_tab_3").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vfx_tab3_list").performScrollToNode(hasTestTag("vfx_analyze_scene_btn"))
        composeTestRule.onNodeWithTag("vfx_analyze_scene_btn").performClick()
        assertTrue(analyzeTriggered)
        composeTestRule.onNodeWithTag("vfx_tab3_list").performScrollToNode(hasTestTag("vfx_rec_approve_ui-rec-1"))
        composeTestRule.onNodeWithTag("vfx_rec_approve_ui-rec-1").performClick()
        assertTrue(approveTriggered)
        composeTestRule.onNodeWithTag("vfx_tab3_list").performScrollToNode(hasTestTag("vfx_consistency_card"))
        composeTestRule.onNodeWithTag("vfx_consistency_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vfx_tab3_list").performScrollToNode(hasTestTag("vfx_qc_card"))
        composeTestRule.onNodeWithTag("vfx_qc_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Scene #1 VFX QC: READY (8/8 checks passed)").assertIsDisplayed()
    }
}
