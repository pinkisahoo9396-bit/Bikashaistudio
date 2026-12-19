package com.example.ui

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.ai.GeminiCinematicColorGradeEngine
import com.example.ai.GeminiScriptToCinemaService
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.MovieProductionDataCodec
import com.example.data.models.ProjectTemplateCatalog
import com.example.data.models.ProjectTemplatePreset
import com.example.data.models.TemplateCategory
import com.example.data.repository.CharacterDnaRepository
import com.example.data.repository.ExportPresetRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.ScriptDraftRepository
import com.example.engines.EngineController
import com.example.security.EncryptedSecretManager
import com.example.sensors.HandheldMotionPreset
import com.example.ui.components.TemplateGalleryCompactStrip
import com.example.ui.components.TemplateGalleryComponent
import com.example.ui.theme.DarkCinematicTheme
import com.example.testing.FirebaseTestIsolation
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.runBlocking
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
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class TemplateGalleryTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var context: Context
    private lateinit var testFirebaseApp: FirebaseApp

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        testFirebaseApp = FirebaseTestIsolation.initIsolatedDefaultFirebaseApp(
            context = context,
            applicationId = "1:1234567890:android:templategallery",
            projectId = "template-gallery-test"
        )
    }

    @After
    fun tearDown() {
        FirebaseTestIsolation.deleteFirebaseApp(testFirebaseApp)
        FirebaseTestIsolation.clearAllFirebaseApps(context)
    }

    private fun createViewModel(): CinemaStudioViewModel {
        val firebaseApp = testFirebaseApp
        val firestore = FirebaseFirestore.getInstance(firebaseApp)
        val auth = FirebaseAuth.getInstance(firebaseApp)
        return CinemaStudioViewModel(
            application = app,
            engineController = EngineController(),
            exportPresetRepository = ExportPresetRepository(firestore, auth),
            projectRepository = ProjectRepository(firestore, auth),
            scriptDraftRepository = ScriptDraftRepository(firestore, auth),
            characterDnaRepository = CharacterDnaRepository(firestore, auth),
            scriptToCinemaGenerator = GeminiScriptToCinemaService(),
            cinematicColorGradeAnalyzer = GeminiCinematicColorGradeEngine(),
            encryptedSecretManager = EncryptedSecretManager.getInstance(app)
        )
    }

    @Test
    fun templateCatalog_containsCorePresetsAndFiltersAccurately() {
        val all = ProjectTemplateCatalog.presets
        assertTrue("Catalog must contain at least 3 presets", all.size >= 3)
        assertNotNull(ProjectTemplateCatalog.findById("tpl_action_sequence"))
        assertNotNull(ProjectTemplateCatalog.findById("tpl_drama_scene"))
        assertNotNull(ProjectTemplateCatalog.findById("tpl_tv_serial_pilot"))

        val dramaFiltered = ProjectTemplateCatalog.filter(category = TemplateCategory.DRAMA_CHARACTER)
        assertEquals(1, dramaFiltered.size)
        assertEquals("Drama Scene", dramaFiltered.first().name)

        val pilotSearch = ProjectTemplateCatalog.filter(query = "Pilot")
        assertEquals(1, pilotSearch.size)
        assertEquals("TV Serial Pilot", pilotSearch.first().name)
    }

    @Test
    fun viewModel_createProjectFromTemplate_persistsProjectAndDefaultEngineSettingsInRoom() = runBlocking {
        val vm = createViewModel()
        val actionPreset = ProjectTemplateCatalog.findById("tpl_action_sequence")!!
        val pilotPreset = ProjectTemplateCatalog.findById("tpl_tv_serial_pilot")!!

        val (actionProject, actionJob) = vm.createProjectFromTemplate(
            preset = actionPreset,
            customTitle = "VIADUCT PURSUIT",
            customLanguage = "English",
            launchDestination = AppScreen.EDITOR
        )
        actionJob.join()

        assertEquals(AppScreen.EDITOR, vm.currentScreen.value)
        assertEquals(actionProject.id, vm.currentProjectId.value)

        val db = CinemaAppDatabase.getDatabase(app)
        val storedActionProject = db.movieProjectDao().getProjectById(actionProject.id)
        assertNotNull("Project must be persisted to Room", storedActionProject)
        assertEquals("VIADUCT PURSUIT", storedActionProject!!.title)
        assertEquals("Action Thriller", storedActionProject.genre)
        assertEquals(12, storedActionProject.durationMinutes)
        assertEquals(8, storedActionProject.scenesCount)

        val actionEngines = db.engineProjectDao().getAllEngineStatesDirect(actionProject.id)
        assertEquals("All 20 engines must be seeded in Room", 20, actionEngines.size)
        val engine10 = actionEngines.first { it.engineNumber == 10 }
        assertEquals("Preset Ready", engine10.status)
        assertTrue(engine10.parametersJson.contains("tpl_action_sequence"))
        assertTrue(engine10.parametersJson.contains("48"))
        assertTrue(engine10.inputPrompt.contains("90-degree"))

        val actionProd = db.movieProductionDataDao().getByProjectId(actionProject.id)
        assertNotNull("Production data must be initialized in Room", actionProd)
        assertTrue(actionProd!!.scriptContent.contains("ELEVATED EXPRESSWAY"))
        assertEquals("Teal & Amber Blockbuster", actionProd.activeColorGradePresetName)
        val motion = MovieProductionDataCodec.decodeSensorMotion(actionProd.sensorMotionConfigJson)
        assertNotNull(motion)
        assertEquals(HandheldMotionPreset.BOURNE_ACTION, motion!!.preset)
        assertEquals(48, motion.targetFps)

        // Verify second preset (TV Serial Pilot) initializes distinct engine defaults cleanly
        val (pilotProject, pilotJob) = vm.createProjectFromTemplate(
            preset = pilotPreset,
            customTitle = "MORNING EDITION 101",
            launchDestination = AppScreen.SCRIPT_TO_CINEMA
        )
        pilotJob.join()

        val pilotEngines = db.engineProjectDao().getAllEngineStatesDirect(pilotProject.id)
        assertEquals(20, pilotEngines.size)
        val pilotEngine2 = pilotEngines.first { it.engineNumber == 2 }
        assertEquals("Preset Ready", pilotEngine2.status)
        assertTrue(pilotEngine2.parametersJson.contains("Cold Open + 4 Acts"))

        val initResult = vm.lastTemplateInitialization.value
        assertNotNull(initResult)
        assertEquals("MORNING EDITION 101", initResult!!.projectTitle)
        assertEquals("TV Serial Pilot", initResult.presetName)
        assertEquals(20, initResult.configuredEngineCount)

        // Cleanup test records from singleton Room DB
        db.movieProjectDao().deleteProject(actionProject.id)
        db.engineProjectDao().deleteForProject(actionProject.id)
        db.movieProductionDataDao().deleteByProjectId(actionProject.id)
        db.movieProjectDao().deleteProject(pilotProject.id)
        db.engineProjectDao().deleteForProject(pilotProject.id)
        db.movieProductionDataDao().deleteByProjectId(pilotProject.id)
    }

    @Test
    fun templateGalleryComponent_rendersPresetsFiltersAndInitializesSelectedPreset() {
        var initializedPreset: ProjectTemplatePreset? = null
        var initializedTitle = ""
        var initializedDestination: AppScreen? = null

        composeTestRule.setContent {
            DarkCinematicTheme {
                TemplateGalleryComponent(
                    presets = ProjectTemplateCatalog.presets,
                    onInitializeTemplate = { preset, customTitle, _, _, destination ->
                        initializedPreset = preset
                        initializedTitle = customTitle
                        initializedDestination = destination
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Verify core preset renders
        composeTestRule.onNodeWithTag("template_card_tpl_action_sequence").assertIsDisplayed()
        composeTestRule.onNodeWithText("Action Sequence").assertIsDisplayed()

        // Filter by TV & Series category -> shows TV Serial Pilot
        composeTestRule.onNodeWithTag("template_category_series_broadcast").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("template_card_tpl_tv_serial_pilot").assertIsDisplayed()
        composeTestRule.onNodeWithText("TV Serial Pilot").assertIsDisplayed()

        // Tap Use Template -> opens TemplateInitializationSheet with engine settings
        composeTestRule.onNodeWithTag("template_gallery_grid")
            .performScrollToNode(hasTestTag("template_card_tpl_tv_serial_pilot"))
        composeTestRule.onNodeWithTag("template_use_btn_tpl_tv_serial_pilot").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("template_init_title_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("template_engine_default_2").performScrollTo().assertIsDisplayed()

        // Customize project title and select Script Studio workspace
        composeTestRule.onNodeWithTag("template_init_title_input").performScrollTo()
        composeTestRule.onNodeWithTag("template_init_title_input").performTextClearance()
        composeTestRule.onNodeWithTag("template_init_title_input").performTextInput("NEWSROOM PILOT")
        composeTestRule.onNodeWithTag("template_workspace_script_to_cinema").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("template_init_confirm_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("tpl_tv_serial_pilot", initializedPreset?.id)
        assertEquals("NEWSROOM PILOT", initializedTitle)
        assertEquals(AppScreen.SCRIPT_TO_CINEMA, initializedDestination)
    }

    @Test
    fun templateGalleryCompactStrip_invokesPresetAndBrowseAllCallbacks() {
        var clickedPresetId: String? = null
        var browseAllClicked = false

        composeTestRule.setContent {
            DarkCinematicTheme {
                TemplateGalleryCompactStrip(
                    presets = ProjectTemplateCatalog.presets,
                    onSelectPreset = { clickedPresetId = it.id },
                    onBrowseAllTemplates = { browseAllClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("template_quick_card_tpl_action_sequence").performClick()
        composeTestRule.onNodeWithTag("template_strip_browse_all_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("tpl_action_sequence", clickedPresetId)
        assertTrue(browseAllClicked)
    }
}
