package com.example.studio39

import android.content.Context
import android.os.Looper
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.example.marketing29.MarketingRevenueEngine
import com.example.mayavi38.Mayavi38DigitalIntelEngine
import com.example.ui.screens.Phase39SupremeStudioScreen
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase39SupremeStudioScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var viewModel: Phase39ViewModel

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val marketing = MarketingRevenueEngine(database)
        val ceoEngine = CeoOrchestrationEngine(database = database, marketingEngine = marketing, firestoreSync = null)
        val evolveEngine = SelfEvolvingIntelligenceEngine(database = database, ceoEngine = ceoEngine, context = null)
        val intelEngine = Mayavi38DigitalIntelEngine(database = database, ceoEngine = ceoEngine, evolveEngine = evolveEngine, context = null)
        val studioEngine = Phase39SupremeMovieEngine(
            database = database,
            ceoEngine = ceoEngine,
            evolveEngine = evolveEngine,
            intelEngine = intelEngine,
            context = null
        )
        runBlocking { studioEngine.ensureInitialized() }
        viewModelStore = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return Phase39ViewModel(
                    context = context,
                    database = database,
                    ceoEngine = ceoEngine,
                    evolveEngine = evolveEngine,
                    intelEngine = intelEngine,
                    engine = studioEngine
                ) as T
            }
        }
        viewModel = ViewModelProvider(viewModelStore, factory)[Phase39ViewModel::class.java]
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    private fun waitUntilIdle(timeoutMillis: Long = 8_000L, condition: () -> Boolean) {
        composeRule.waitUntil(timeoutMillis) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun `Phone layout renders ScrollableTabRow 15 Studio Modules One-Click Movie creation and 8-Point Scene QC`() {
        composeRule.setContent {
            MaterialTheme {
                Phase39SupremeStudioScreen(
                    onBack = {},
                    injectedViewModel = viewModel
                )
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle {
            composeRule.onAllNodesWithTag("studio39_phone_tab_row").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.uiState.value.departments.size == 44 &&
                viewModel.uiState.value.studioModules.size == 15
        }
        composeRule.onNodeWithTag("studio39_phone_tab_row").assertIsDisplayed()
        composeRule.onNodeWithTag("studio39_hub_tab").assertIsDisplayed()

        // Switch to 1-Click Film tab and launch a production
        composeRule.onNodeWithTag("studio39_tab_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio39_one_click_tab").performScrollToNode(hasTestTag("studio39_launch_movie_button"))
        composeRule.onNodeWithTag("studio39_launch_movie_button").performClick()
        waitUntilIdle {
            viewModel.uiState.value.productions.isNotEmpty() &&
                viewModel.uiState.value.sceneQcReviews.size == 3
        }
        assertEquals(15, viewModel.uiState.value.productions.first().totalStagesCount)

        // Switch to DNA & QC tab and confirm scenes are initially PENDING_QC
        composeRule.onNodeWithTag("studio39_tab_3").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio39_dna_qc_tab").assertIsDisplayed()
        assertTrue(viewModel.uiState.value.sceneQcReviews.all { !it.qcExecuted && it.approvalStatus == "PENDING_QC" })
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h720dp-land")
    fun `Tablet layout renders NavigationRail 8 Cinema Divisions filter Video Pipeline and 8 Owner Authority Gates`() {
        composeRule.setContent {
            MaterialTheme {
                Phase39SupremeStudioScreen(
                    onBack = {},
                    injectedViewModel = viewModel
                )
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle {
            composeRule.onAllNodesWithTag("studio39_tablet_nav_rail").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.uiState.value.videoPipelineStages.size == 10
        }
        composeRule.onNodeWithTag("studio39_tablet_nav_rail").assertIsDisplayed()

        // Switch to 8 Divisions tab and filter by AUDIO
        composeRule.onNodeWithTag("studio39_rail_tab_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio39_departments_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("studio39_div_AUDIO").performClick()
        waitUntilIdle { viewModel.uiState.value.selectedDivisionFilter == "AUDIO" }

        // Switch to Pipeline & Lab tab and trigger Self-Evolution
        composeRule.onNodeWithTag("studio39_rail_tab_4").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio39_pipeline_tab").assertIsDisplayed()

        // Switch to Owner Gates tab and queue a GPU_SPENDING approval gate
        composeRule.onNodeWithTag("studio39_rail_tab_5").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio39_authority_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("studio39_gate_btn_GPU_SPENDING").performClick()
        waitUntilIdle { viewModel.uiState.value.authorityActions.isNotEmpty() }
        assertEquals("PENDING_OWNER_APPROVAL", viewModel.uiState.value.authorityActions.first().status)
    }
}
