package com.example.ui.screens

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasTestTag
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.SuggestedColorGradePreset
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.GeneratedAssetEntity
import com.example.data.local.MovieProductionDataCodec
import com.example.data.local.MovieProductionDataEntity
import com.example.data.local.MovieProjectEntity
import com.example.data.repository.ProjectGalleryItem
import com.example.data.repository.ProjectGalleryRepository
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel.ProjectGalleryUiState
import com.example.ui.theme.DarkCinematicTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class ProjectGalleryScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var galleryRepository: ProjectGalleryRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        galleryRepository = ProjectGalleryRepository(
            movieProjectDao = database.movieProjectDao(),
            productionDataDao = database.movieProductionDataDao(),
            generatedAssetDao = database.generatedAssetDao(),
            visualAssetVersionDao = database.visualAssetVersionDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun repository_combinesRoomProjectsProductionDataAndThumbnailAssets() = runTest {
        database.movieProjectDao().insertOrUpdate(
            MovieProjectEntity(
                projectId = "proj-kashi-noir",
                title = "KASHI NOIR",
                genre = "Sci-Fi Noir",
                language = "Hindi",
                durationMinutes = 118,
                visualStyle = "IMAX 70mm Anamorphic",
                videoQuality = "4K UHD",
                status = "Color Grading",
                scenesCount = 14,
                completionPercent = 72,
                lastEdited = "5m ago",
                synopsis = "A forensic archivist decodes a brass meridian buried beneath Kashi.",
                director = "Aarav Verma",
                lastUpdatedTimestamp = 5000L
            )
        )

        val noirPreset = SuggestedColorGradePreset(
            presetId = "p1",
            presetName = "Monsoon Blade Noir",
            filmGenre = "Sci-Fi Noir",
            cinematicInspiration = "Wet neon reflections",
            lightingDirection = "Cool cyan rim light",
            lookRationale = "Rich indigo shadows with amber skin highlights",
            colorPaletteHex = listOf("#0A1E2B", "#1A5B6B", "#D98A32", "#F6DFB0"),
            exposure = 0.2f,
            contrast = 1.3f,
            highlights = 1.05f,
            shadows = 0.88f,
            saturation = 1.1f,
            temperature = -0.25f,
            tint = 0.0f,
            whiteBalanceKelvin = 4900
        )

        database.movieProductionDataDao().upsert(
            MovieProductionDataEntity(
                projectId = "proj-kashi-noir",
                projectTitle = "KASHI NOIR",
                scriptTitle = "KASHI NOIR DRAFT 2",
                scriptContent = "INT. OBSERVATORY - NIGHT\nRain strikes the domed glass.",
                scriptWordCount = 9,
                sensorMotionConfigJson = """{"mode":"HANDHELD_SIMULATION"}""",
                sensorMotionDirective = "Handheld 24fps shoulder rig",
                sensorMotionMode = "HANDHELD_SIMULATION",
                activeColorGradePresetName = "Monsoon Blade Noir",
                activeColorGradeGenre = "Sci-Fi Noir",
                savedColorGradePresetsJson = MovieProductionDataCodec.encodeColorGradePresets(listOf(noirPreset)),
                updatedAt = 6000L
            )
        )

        database.generatedAssetDao().insertAsset(
            GeneratedAssetEntity(
                assetId = "asset-frame-1",
                projectId = "proj-kashi-noir",
                sceneId = "s1",
                sceneNumber = 1,
                shotNumber = 1,
                title = "Observatory Establishing Still",
                mediaType = "IMAGE",
                assetUri = "file:///storage/emulated/0/kashi_frame_01.png",
                thumbnailUri = "file:///storage/emulated/0/kashi_thumb_01.png",
                providerName = "Imagen Cinema",
                prompt = "Rain-soaked brass observatory",
                aspectRatio = "16:9",
                resolution = "4K",
                durationSeconds = null,
                createdAt = 6500L,
                isApproved = true
            )
        )

        val items = galleryRepository.observeGalleryProjects().first()
        assertEquals(1, items.size)

        val item = items.first()
        assertEquals("proj-kashi-noir", item.projectId)
        assertEquals("KASHI NOIR", item.title)
        assertEquals("file:///storage/emulated/0/kashi_thumb_01.png", item.primaryThumbnailUri)
        assertEquals(1, item.generatedAssetsCount)
        assertTrue(item.hasScript)
        assertEquals(9, item.scriptWordCount)
        assertTrue(item.hasSensorMotion)
        assertEquals("Monsoon Blade Noir", item.activeColorGradePreset)
        assertEquals(4, item.colorPaletteHex.size)
        assertNotNull(item.storyboardStripUris.firstOrNull())
    }

    @Test
    fun galleryScreen_displaysRoomProjectsFiltersAndResumesEditingWorkflow() {
        val sampleProjects = listOf(
            ProjectGalleryItem(
                projectId = "proj-1",
                title = "NEON MONSOON",
                genre = "Sci-Fi Noir",
                language = "English",
                director = "Maya Rao",
                synopsis = "Rain-drenched cyber detective chases a memory thief.",
                visualStyle = "Anamorphic 70mm",
                videoQuality = "4K UHD",
                status = "Timeline Cut",
                durationMinutes = 94,
                scenesCount = 12,
                completionPercent = 68,
                lastEditedLabel = "Just now",
                lastUpdatedEpochMs = 2000L,
                primaryThumbnailUri = null,
                storyboardStripUris = emptyList(),
                generatedAssetsCount = 3,
                hasScript = true,
                scriptTitle = "NEON MONSOON V2",
                scriptWordCount = 1420,
                hasSensorMotion = true,
                sensorMotionMode = "HANDHELD_SIMULATION",
                sensorMotionDirective = "Bourne handheld",
                activeColorGradePreset = "Monsoon Blade Noir",
                activeColorGradeGenre = "Sci-Fi Noir",
                savedColorGradeCount = 2,
                colorPaletteHex = listOf("#0A1E2B", "#1A5B6B", "#D98A32", "#F6DFB0")
            ),
            ProjectGalleryItem(
                projectId = "proj-2",
                title = "SOLAR CITADEL",
                genre = "Historical Drama",
                language = "Hindi",
                director = "Rohan Sen",
                synopsis = "Architects race the monsoon to finish a celestial stepwell.",
                visualStyle = "Golden Hour 35mm",
                videoQuality = "4K HDR",
                status = "Script Locked",
                durationMinutes = 128,
                scenesCount = 18,
                completionPercent = 40,
                lastEditedLabel = "2h ago",
                lastUpdatedEpochMs = 1000L,
                primaryThumbnailUri = null,
                storyboardStripUris = emptyList(),
                generatedAssetsCount = 0,
                hasScript = true,
                scriptTitle = "SOLAR CITADEL",
                scriptWordCount = 2100,
                hasSensorMotion = false,
                sensorMotionMode = "",
                sensorMotionDirective = "",
                activeColorGradePreset = "Golden Dune",
                activeColorGradeGenre = "Historical Drama",
                savedColorGradeCount = 1,
                colorPaletteHex = listOf("#24150B", "#5B3214", "#C98A32", "#F7E2B5")
            )
        )

        var resumedProjectId: String? = null
        var resumedDestination: AppScreen? = null

        composeRule.setContent {
            DarkCinematicTheme {
                ProjectGalleryContent(
                    uiState = ProjectGalleryUiState.Ready(sampleProjects),
                    activeProjectId = "proj-1",
                    onBack = {},
                    onResumeProject = { pid, dest ->
                        resumedProjectId = pid
                        resumedDestination = dest
                    },
                    onCreateProject = { _, _, _, _ -> },
                    onDeleteProject = {}
                )
            }
        }

        // Featured Continue Editing card & KPI strip are rendered
        composeRule.onNodeWithTag("project_gallery_kpi_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("project_gallery_featured_card").assertIsDisplayed()

        // 1-tap Resume Editing on featured project opens Editor
        composeRule.onNodeWithTag("project_gallery_featured_resume_btn").performClick()
        assertEquals("proj-1", resumedProjectId)
        assertEquals(AppScreen.EDITOR, resumedDestination)

        // Filter via search input to isolate SOLAR CITADEL
        composeRule.onNodeWithTag("project_gallery_grid")
            .performScrollToNode(hasTestTag("project_gallery_search_input"))
        composeRule.onNodeWithTag("project_gallery_search_input").performTextInput("SOLAR")

        composeRule.onNodeWithTag("project_gallery_grid")
            .performScrollToNode(hasTestTag("project_gallery_card_proj-2"))
        composeRule.onNodeWithTag("project_gallery_card_proj-2").assertIsDisplayed()
        composeRule.onNodeWithText("SOLAR CITADEL").assertIsDisplayed()

        // Tapping project card opens the Resume Editing Workflow modal sheet
        composeRule.onNodeWithTag("project_gallery_card_proj-2").performClick()
        composeRule.onNodeWithTag("project_gallery_resume_sheet").assertIsDisplayed()

        // Selecting Multi-Track Timeline resumes SOLAR CITADEL directly in Timeline Editor
        composeRule.onNodeWithTag("resume_workspace_timeline_editor").performClick()
        assertEquals("proj-2", resumedProjectId)
        assertEquals(AppScreen.TIMELINE_EDITOR, resumedDestination)
    }

    @Test
    fun galleryScreen_showsEmptyStateWhenRoomHasNoProjects() {
        composeRule.setContent {
            DarkCinematicTheme {
                ProjectGalleryContent(
                    uiState = ProjectGalleryUiState.Ready(emptyList()),
                    activeProjectId = "",
                    onBack = {},
                    onResumeProject = { _, _ -> },
                    onCreateProject = { _, _, _, _ -> },
                    onDeleteProject = {}
                )
            }
        }

        composeRule.onNodeWithTag("project_gallery_empty_state").assertIsDisplayed()
        composeRule.onNodeWithTag("project_gallery_empty_create_btn").assertIsDisplayed()
    }
}
