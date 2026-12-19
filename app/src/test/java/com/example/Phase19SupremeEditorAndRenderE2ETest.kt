package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ai.providers.GenerationProviderRegistry
import com.example.data.local.*
import com.example.data.models.GenerationMediaType
import com.example.director.IntelligentProviderRouter
import com.example.ecosystem.CinemaEngine
import com.example.editor.EditorTrackType
import com.example.editor19.*
import com.example.music17.AudioDspAndExportService
import com.example.music17.Phase17AudioTrack
import com.example.ui.AppScreen
import com.example.ui.screens.PostProductionStudioCallbacks
import com.example.ui.screens.PostProductionStudioContent
import com.example.ui.theme.DarkCinematicTheme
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
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class Phase19SupremeEditorAndRenderE2ETest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var timelineEngine: FilmEditorTimelineAndSyncEngine
    private lateinit var directorEngine: AiDirectorEditingAndContinuityEngine
    private lateinit var renderManager: SupremeMovieAssemblerAndRenderManager
    private lateinit var dspService: AudioDspAndExportService

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        FirebaseTestIsolation.initIsolatedDefaultFirebaseApp(
            context = context,
            applicationId = "1:1234567890:android:p19test",
            projectId = "test-p19-proj",
            apiKey = "test-api-key-only"
        )
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        dspService = AudioDspAndExportService(context)
        val providerRegistry = GenerationProviderRegistry(database.providerConfigDao())
        val providerRouter = IntelligentProviderRouter(context, providerRegistry, database.providerConfigDao())

        timelineEngine = FilmEditorTimelineAndSyncEngine(
            context = context,
            database = database,
            dspService = dspService
        )
        directorEngine = AiDirectorEditingAndContinuityEngine(
            context = context,
            database = database,
            timelineEngine = timelineEngine
        )
        renderManager = SupremeMovieAssemblerAndRenderManager(
            context = context,
            database = database,
            timelineEngine = timelineEngine,
            directorEngine = directorEngine,
            providerRegistry = providerRegistry,
            providerRouter = providerRouter
        )
    }

    @After
    fun tearDown() {
        database.close()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
    }

    @Test
    fun testRoomMigration12To13PreservesPhase18DataAndCreatesAllPhase19Tables() {
        val dbName = "p19_mig_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(12) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS phase18_vfx_assets (assetId TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL)")
                        db.execSQL("INSERT INTO phase18_vfx_assets VALUES ('vfx-keep-1', 'Supernova Lightning Aura')")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val writable = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_12_13.migrate(writable)

        val cKeep = writable.query("SELECT title FROM phase18_vfx_assets WHERE assetId = 'vfx-keep-1'")
        assertTrue(cKeep.moveToFirst())
        assertEquals("Supernova Lightning Aura", cKeep.getString(0))
        cKeep.close()

        val expectedTables = listOf(
            "phase19_clip_metadata",
            "phase19_edit_versions",
            "phase19_subtitle_cues",
            "phase19_color_grades",
            "phase19_director_suggestions",
            "phase19_continuity_reports",
            "phase19_assembly_jobs",
            "phase19_render_jobs"
        )
        expectedTables.forEach { table ->
            val cursor = writable.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            assertTrue("Missing table $table after MIGRATION_12_13", cursor.moveToFirst())
            cursor.close()
        }
        writable.close()
    }

    @Test
    fun testPhase19EndToEndShortMovieEditColorDuckingSubtitlesVersionsAndHonestAssembly() { runBlocking {
        val pid = "proj-mayaavi-19"

        // 1. Seed real PNG visual keyframes on disk (720p max -> verifies honest 4K gating!)
        val mediaDir = File(context.filesDir, "p19_test_media").apply { mkdirs() }
        val sc1ImgFile = createSampleKeyframePng(File(mediaDir, "scene1_palace.png"), 1280, 720, Color.rgb(40, 90, 170))
        val sc2ImgFile = createSampleKeyframePng(File(mediaDir, "scene2_roof.png"), 1280, 720, Color.rgb(175, 80, 45))
        val dlgWavFile = createSampleWavStem(File(mediaDir, "dlg_arjun_s1.wav"), durationSec = 2, freqHz = 260.0)
        val bgmWavFile = createSampleWavStem(File(mediaDir, "bgm_epic.wav"), durationSec = 4, freqHz = 110.0)
        val vfxPngFile = createSampleKeyframePng(File(mediaDir, "vfx_lightning.png"), 640, 360, Color.rgb(90, 220, 255))

        database.movieProjectDao().insertOrUpdate(
            MovieProjectEntity(
                projectId = pid,
                title = "Mayaavi Dawn",
                genre = "Action Drama",
                language = "Hindi",
                durationMinutes = 2,
                visualStyle = "IMAX Anamorphic",
                videoQuality = "1080p",
                status = "IN_PRODUCTION",
                scenesCount = 3,
                completionPercent = 80,
                lastEdited = "2026-11-16",
                synopsis = "Arjun confronts Maya on the monsoon palace rooftop."
            )
        )

        database.screenplayDao().insertAll(
            listOf(
                ScreenplaySceneEntity(
                    projectId = pid, sceneNumber = 1, id = "sc-1",
                    sceneTitle = "EXT. PALACE COURTYARD - NIGHT", intExt = "EXT",
                    location = "Palace Courtyard", timeOfDay = "NIGHT",
                    characterNamesJson = "[\"Arjun\"]",
                    actionDescription = "Arjun sprints through pouring rain toward the inner staircase.",
                    dialoguesJson = "[]", emotionalDirection = "Tense Chase", sceneTransition = "CUT"
                ),
                ScreenplaySceneEntity(
                    projectId = pid, sceneNumber = 2, id = "sc-2",
                    sceneTitle = "EXT. ROOFTOP - DAY", intExt = "EXT",
                    location = "Palace Rooftop", timeOfDay = "DAY",
                    characterNamesJson = "[\"Arjun\",\"Maya\"]",
                    actionDescription = "Daybreak confrontation overlooking the river.",
                    dialoguesJson = "[]", emotionalDirection = "Heroic Confrontation", sceneTransition = "CUT"
                ),
                ScreenplaySceneEntity(
                    projectId = pid, sceneNumber = 3, id = "sc-3",
                    sceneTitle = "INT. VAULT - NIGHT", intExt = "INT",
                    location = "Secret Vault", timeOfDay = "NIGHT",
                    characterNamesJson = "[\"Maya\"]",
                    actionDescription = "Maya unlocks the celestial chest.",
                    dialoguesJson = "[]", emotionalDirection = "Quiet Mystery", sceneTransition = "FADE_OUT"
                )
            )
        )

        database.generatedAssetDao().insertAsset(
            GeneratedAssetEntity(
                assetId = "vid-s1", projectId = pid, sceneId = "sc-1", sceneNumber = 1, shotNumber = 1,
                title = "Scene 1 Courtyard Shot", mediaType = GenerationMediaType.IMAGE.name,
                assetUri = Uri.fromFile(sc1ImgFile).toString(), thumbnailUri = null,
                providerName = "Local Frame", prompt = "Palace chase", aspectRatio = "16:9",
                resolution = "720p", durationSeconds = 4, createdAt = 1000L, isApproved = true,
                fileSizeBytes = sc1ImgFile.length()
            )
        )
        database.generatedAssetDao().insertAsset(
            GeneratedAssetEntity(
                assetId = "vid-s2", projectId = pid, sceneId = "sc-2", sceneNumber = 2, shotNumber = 1,
                title = "Scene 2 Rooftop Shot", mediaType = GenerationMediaType.IMAGE.name,
                assetUri = Uri.fromFile(sc2ImgFile).toString(), thumbnailUri = null,
                providerName = "Local Frame", prompt = "Rooftop", aspectRatio = "16:9",
                resolution = "720p", durationSeconds = 5, createdAt = 2000L, isApproved = true,
                fileSizeBytes = sc2ImgFile.length()
            )
        )

        database.dialogueLineItemDao().upsertLine(
            DialogueLineItemEntity(
                lineId = "dlg-1", projectId = pid, sceneNumber = 1, speakingOrder = 0,
                characterId = "c-arjun", characterName = "Arjun", voiceProfileId = "v-arjun",
                language = "Hindi", primaryText = "समय आ गया है, सच सामने लाना होगा।",
                hindiText = "समय आ गया है, सच सामने लाना होगा।",
                englishText = "The time has come to reveal the truth.",
                odiaText = "ସମୟ ଆସିଯାଇଛି, ସତ୍ୟ ସାମ୍ନାକୁ ଆଣିବାକୁ ହେବ।",
                deliveryStyle = "Resolute", emotionalState = "DETERMINATION",
                startTimeMs = 15000L, endTimeMs = 17500L, durationMs = 2500L,
                audioFileUri = Uri.fromFile(dlgWavFile).toString()
            )
        )

        database.audioCompositionAssetDao().upsertAsset(
            AudioCompositionAssetEntity(
                assetId = "aud-bgm-1", projectId = pid, sceneNumber = 1,
                category = "BACKGROUND_MUSIC", subCategory = "Epic Orchestra",
                title = "Mayaavi Main Score", promptOrDescription = "Epic orchestral underscore",
                durationMs = 6000L, filePath = bgmWavFile.absolutePath, fileSizeBytes = bgmWavFile.length()
            )
        )
        database.audioTimelineClipDao().upsertClip(
            AudioTimelineClipEntity(
                clipId = "t-bgm-1", projectId = pid, sceneNumber = 1,
                trackType = Phase17AudioTrack.BACKGROUND_MUSIC.name, assetId = "aud-bgm-1",
                title = "Mayaavi Main Score", filePath = bgmWavFile.absolutePath,
                startOffsetMs = 0L, durationMs = 6000L, volume = 0.85f
            )
        )
        database.vfxAssetDao().upsert(
            VfxAssetEntity(
                assetId = "vfx-1", projectId = pid, sceneNumber = 1,
                libraryCategory = "WEATHER", presetCode = "LIGHTNING", title = "Sky Lightning Strike",
                description = "Blue arc", assetKind = "SPECIAL_FX_OVERLAY", filePath = vfxPngFile.absolutePath
            )
        )

        // 2. Module 3: Hierarchical asset organization flags Scene 3 missing visuals
        val organized = timelineEngine.organizeProjectAssets(pid)
        assertEquals(2, organized.totalImageAssets)
        assertEquals(1, organized.totalDialogueAssets)
        assertTrue(organized.incompleteScenes.contains(3))
        assertTrue(organized.missingClipDescriptions.any { it.contains("Scene #3") })

        // 3. Module 1: Assemble timeline + move, trim, split, duplicate, delete, reorder, approve-lock
        val assembled = timelineEngine.assembleProjectTimelineFromUpstream(pid, preserveApprovedClips = true)
        assertTrue(assembled.any { it.trackType == EditorTrackType.MAIN_VIDEO && it.sceneNumber == 1 })
        assertTrue(assembled.any { it.trackType == EditorTrackType.BACKGROUND_MUSIC })
        assertTrue(assembled.any { it.trackType == EditorTrackType.VFX_OVERLAY })

        val sc1Video = assembled.first { it.trackType == EditorTrackType.MAIN_VIDEO && it.sceneNumber == 1 }
        val trimRes = timelineEngine.moveOrTrimClip(pid, sc1Video.clipId, sc1Video.startOffsetMs, 4000L)
        assertTrue(trimRes.isSuccess)
        assertEquals(4000L, trimRes.getOrThrow().durationMs)

        val splitRes = timelineEngine.splitClipAtTimestamp(pid, sc1Video.clipId, sc1Video.startOffsetMs + 2000L)
        assertTrue(splitRes.isSuccess)
        val (part1, part2) = splitRes.getOrThrow()
        assertEquals(2000L, part1.durationMs)
        assertEquals(2000L, part2.durationMs)

        val dupRes = timelineEngine.duplicateClip(pid, part2.clipId)
        assertTrue(dupRes.isSuccess)
        val dupClip = dupRes.getOrThrow()
        assertTrue(timelineEngine.deleteClip(pid, dupClip.clipId).isSuccess)

        // 4. Module 4: Transitions (all 9 presets + real bitmap frame blend check)
        assertEquals(9, Phase19Transition.entries.size)
        timelineEngine.setClipTransition(pid, part2.clipId, Phase19Transition.ACTION_WHIP_PAN, 350L)
        val blendedFrame = ColorGradingAndTransitionProcessor.renderTransitionFrame(
            fromBitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) },
            toBitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) },
            transition = Phase19Transition.CROSS_DISSOLVE,
            progress = 0.5f,
            width = 64,
            height = 64
        )
        val midPx = blendedFrame.getPixel(32, 32)
        assertTrue("Cross dissolve should blend blue + red pixels", Color.red(midPx) > 60 && Color.blue(midPx) > 60)

        // 5. Module 5: Color Grading (all 8 presets + real ColorMatrix pixel transformation)
        assertEquals(8, Phase19ColorPreset.entries.size)
        val srcBmp = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(120, 120, 120)) }
        val warmGrade = Phase19ColorPreset.ROMANTIC_CINEMA.toEntity(pid, 0)
        val coolGrade = Phase19ColorPreset.DARK_THRILLER.toEntity(pid, 0)
        timelineEngine.applyColorGrade(warmGrade)
        val warmBmp = ColorGradingAndTransitionProcessor.applyColorGradeToBitmap(srcBmp, warmGrade)
        val coolBmp = ColorGradingAndTransitionProcessor.applyColorGradeToBitmap(srcBmp, coolGrade)
        assertTrue(
            "Romantic Cinema should shift pixel warmer (more red) than Dark Thriller",
            Color.red(warmBmp.getPixel(16, 16)) > Color.red(coolBmp.getPixel(16, 16))
        )

        // 6. Module 6: Audio-Video sync & Dialogue-prioritized music ducking + WAV mix output
        val driftedClip = assembled.first { it.trackType == EditorTrackType.CHARACTER_DIALOGUE }
        timelineEngine.moveOrTrimClip(pid, driftedClip.clipId, 45_000L, driftedClip.durationMs)
        val syncReport = timelineEngine.inspectAndSynchronizeAudio(pid, mixMasterWav = true, duckMusicUnderDialogue = true)
        assertTrue(syncReport.duckingApplied)
        assertTrue(syncReport.outOfSyncWarnings.any { it.contains("re-aligned") })
        assertNotNull(syncReport.lastMixedWavPath)
        val mixedWavFile = File(syncReport.lastMixedWavPath!!)
        assertTrue(mixedWavFile.exists() && mixedWavFile.length() > 44L)

        // 7. Module 7: Subtitles in Hindi / English / Odia + SRT Export + burn-in canvas verification
        val hiCues = timelineEngine.generateSubtitlesFromDialogue(pid, SubtitleLanguageOption.HINDI, "Sans", SubtitlePositionOption.BOTTOM)
        assertTrue(hiCues.any { it.text.contains("समय आ गया है") })
        val odCues = timelineEngine.generateSubtitlesFromDialogue(pid, SubtitleLanguageOption.ODIA, "Serif", SubtitlePositionOption.BOTTOM)
        assertTrue(odCues.any { it.text.contains("ସମୟ ଆସିଯାଇଛି") })
        val srtFile = timelineEngine.exportSubtitlesToSrtFile(pid)
        assertTrue(srtFile.exists())
        val srtContent = srtFile.readText()
        assertTrue(srtContent.contains("-->") && srtContent.contains("Arjun"))

        // 8. Module 2: AI Director protection rule — NEVER overwrite user-approved/locked edits!
        timelineEngine.toggleClipUserApproval(pid, part1.clipId, approved = true)
        val recs = directorEngine.generateDirectorEditRecommendations(pid, useCloudGemini = false)
        assertTrue(recs.isNotEmpty())
        val lockedRec = recs.first { it.targetClipId == part1.clipId && it.category == "TRANSITION" }
        assertEquals("SKIPPED_APPROVED_EDIT", lockedRec.status)
        val overwriteAttempt = directorEngine.respondToSuggestion(lockedRec.suggestionId, "APPROVED")
        assertTrue("AI Director must fail/refuse to overwrite approved/locked edit", overwriteAttempt.isFailure)

        // 9. Module 8: 9-Check Story Continuity Audit + Fix
        val (_, checkFixPair) = directorEngine.runFullStoryContinuityAudit(pid)
        val (checks, fixes) = checkFixPair
        assertEquals(9, checks.size)
        // Night (Sc1) -> Day (Sc2) with CUT triggers lighting check warning & fix suggestion
        assertTrue(checks.any { it.dimension == "Lighting Differences" && it.status == "WARNING" })
        fixes.firstOrNull { it.actionCode == "SMOOTH_LIGHTING_TRANSITION" }?.let { fix ->
            assertTrue(directorEngine.applySuggestedContinuityFix(pid, fix).isSuccess)
        }

        // 10. Module 9: Movie Version Management (Director's Cut / Final Cut, Undo/Redo, Diff, Lock)
        val vDir = timelineEngine.saveEditVersionSnapshot(pid, MovieEditVersionType.DIRECTORS_CUT, "Director Pass", "DIRECTOR_EDIT")
        val afterMove = timelineEngine.moveOrTrimClip(pid, part2.clipId, 2500L, 2600L)
        assertTrue(afterMove.isSuccess)
        val undoRes = timelineEngine.undoLastEdit(pid)
        assertTrue(undoRes.isSuccess)
        val redoRes = timelineEngine.redoLastUndoneEdit(pid)
        assertTrue(redoRes.isSuccess)
        val allVers = database.filmEditVersionDao().getVersionsDirect(pid)
        assertTrue(allVers.size >= 3)
        val diff = timelineEngine.compareEditVersions(vDir, allVers.first())
        assertTrue(diff.notes.isNotBlank())
        assertTrue(timelineEngine.approveAndLockVersion(vDir.versionId).isSuccess)

        // 11. Module 10 & 11: Honest 4K Capability Check + 16-Step One-Click Assembly (stops at Step 14 approval!)
        val caps = renderManager.inspectRenderCapabilities(pid)
        assertFalse("4K should be gated when source visuals are 720p", caps.supports4kHardware)
        assertFalse(caps.hasCloudAsrService)
        assertFalse(caps.hasHardwareLutShader)

        val jobAtGate = renderManager.startOneClickMovieAssembly(
            projectId = pid,
            colorPreset = Phase19ColorPreset.HOLLYWOOD_ACTION,
            subtitleLanguage = SubtitleLanguageOption.ENGLISH,
            targetResolution = RenderResolutionSpec.RES_1080P,
            targetFps = 24
        )
        assertEquals("AWAITING_USER_APPROVAL", jobAtGate.status)
        assertFalse(jobAtGate.userApprovedFinalRender)
        val stepsAtGate = renderManager.decodeStepsJson(jobAtGate.stepsStatusJson)
        assertEquals(16, stepsAtGate.size)
        assertEquals("AWAITING_APPROVAL", stepsAtGate[13].status)
        assertEquals("PENDING", stepsAtGate[14].status)

        // Approving Step 14 advances to Step 15 and honestly handles JVM/No-AVC runtime (zero fake 0x55 MP4!)
        val finalAttempt = renderManager.approveAssemblyAndRenderFinalMovie(
            jobId = jobAtGate.jobId,
            requestedResolution = RenderResolutionSpec.RES_4K,
            fps = 24
        )
        if (!caps.hasAvcEncoder) {
            assertTrue(finalAttempt.status == "BLOCKED" || finalAttempt.status == "FAILED")
            assertEquals("", finalAttempt.outputMp4Path)
        }

        // Direct 4K render request with 720p source assets must also fail/block honestly with zero fake MP4!
        val fake4kJob = renderManager.enqueueAndExecuteRender(
            projectId = pid,
            requestedResolution = RenderResolutionSpec.RES_4K,
            fps = 24
        )
        assertEquals("BLOCKED", fake4kJob.status)
        assertFalse(fake4kJob.verifiedRealMp4)
        assertTrue(fake4kJob.outputFilePath.isBlank())

        // 12. Module 13: Error Recovery catches missing asset reference and cleans cleanly
        database.editorTimelineDao().insertClip(
            com.example.editor.EditorTimelineClip(
                clipId = "broken-clip-1",
                projectId = pid,
                trackType = EditorTrackType.MAIN_VIDEO,
                title = "Broken Ref Clip",
                filePath = "/nonexistent/deleted_scene.mp4",
                startOffsetMs = 0L,
                durationMs = 2000L
            )
        )
        val alerts = renderManager.diagnoseRecoveryAlerts(pid)
        assertTrue(alerts.any { it.actionCode == "REMOVE_INVALID_REFS" })
        val recoveredMsg = renderManager.executeRecoveryAction(pid, "REMOVE_INVALID_REFS")
        assertTrue(recoveredMsg.contains("Cleared") && recoveredMsg.contains("1"))

        // 13. Registry check for Engine #19 & #20 pointing to Post-Production Studio
        assertEquals(AppScreen.POST_PRODUCTION_STUDIO, CinemaEngine.AUTOMATIC_FILM_EDITOR.targetScreen)
        assertEquals(AppScreen.POST_PRODUCTION_STUDIO, CinemaEngine.CINEMA_RENDERING_ENGINE.targetScreen)
    } }

    @Test
    fun testPostProductionStudioPhoneUiTabsAndActions() {
        var clickedAssemble = false
        var clickedOneClick = false
        val sampleGrade = Phase19ColorPreset.HOLLYWOOD_ACTION.toEntity("proj-ui-1", 0)
        val sampleSnap = PostProductionStudioSnapshot(
            projectId = "proj-ui-1",
            activeColorGrade = sampleGrade,
            assemblySteps = defaultSixteenAssemblySteps()
        )

        composeTestRule.setContent {
            DarkCinematicTheme {
                PostProductionStudioContent(
                    snapshot = sampleSnap,
                    feedback = "Preview Ready",
                    callbacks = PostProductionStudioCallbacks(
                        onAssembleTimeline = { clickedAssemble = true },
                        onStartAssembly = { _, _, _, _ -> clickedOneClick = true }
                    )
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("p19_post_production_studio").assertIsDisplayed()
        composeTestRule.onNodeWithTag("p19_tab0_list").performScrollToNode(hasTestTag("p19_assemble_timeline_btn"))
        composeTestRule.onNodeWithTag("p19_assemble_timeline_btn").performClick()
        assertTrue(clickedAssemble)

        // Switch to Tab 1 (1-Click Movie Assembly)
        composeTestRule.onNodeWithTag("p19_tab_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("p19_tab1_list").performScrollToNode(hasTestTag("p19_start_one_click_btn"))
        composeTestRule.onNodeWithTag("p19_start_one_click_btn").performClick()
        assertTrue(clickedOneClick)

        // Switch to Tab 6 (Export Center)
        composeTestRule.onNodeWithTag("p19_tab_6").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("p19_tab6_list").performScrollToNode(hasTestTag("p19_execute_render_btn"))
        composeTestRule.onNodeWithTag("p19_execute_render_btn").assertIsDisplayed()
    }

    private fun createSampleKeyframePng(file: File, width: Int, height: Int, colorInt: Int): File {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(colorInt)
        c.drawCircle(width / 2f, height / 2f, height * 0.25f, Paint().apply { color = Color.WHITE })
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        return file
    }

    private fun createSampleWavStem(file: File, durationSec: Int, freqHz: Double): File {
        val sr = 16000
        val count = sr * durationSec
        val samples = ShortArray(count) { idx ->
            (kotlin.math.sin(2.0 * Math.PI * freqHz * idx / sr) * 9000.0).toInt().toShort()
        }
        RealAudioSynthesisAndQcService.writePcm16MonoWav(file, sr, samples)
        return file
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1024dp-h768dp-xxhdpi")
class Phase19TabletLayoutUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testPostProductionStudioTabletSplitPaneUi() {
        val sampleSnap = PostProductionStudioSnapshot(
            projectId = "proj-tablet-1",
            activeColorGrade = Phase19ColorPreset.NATURAL_REALISM.toEntity("proj-tablet-1", 0),
            assemblySteps = defaultSixteenAssemblySteps()
        )

        composeTestRule.setContent {
            DarkCinematicTheme {
                PostProductionStudioContent(
                    snapshot = sampleSnap
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("p19_tablet_pane_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("TABLET STUDIO WORKSPACE ACTIVE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("p19_tab_3").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("p19_tab3_list").performScrollToNode(hasTestTag("p19_grade_preset_HOLLYWOOD_ACTION"))
        composeTestRule.onNodeWithTag("p19_grade_preset_HOLLYWOOD_ACTION").assertIsDisplayed()
    }
}
