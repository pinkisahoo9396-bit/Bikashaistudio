package com.example.mayavi38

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
import com.example.ui.screens.MayaviDigitalIntelScreen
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
class Phase38DigitalIntelScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var viewModel: Mayavi38ViewModel

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val marketing = MarketingRevenueEngine(database)
        val ceoEngine = CeoOrchestrationEngine(database = database, marketingEngine = marketing, firestoreSync = null)
        val evolveEngine = SelfEvolvingIntelligenceEngine(database = database, ceoEngine = ceoEngine, context = null)
        val intelEngine = Mayavi38DigitalIntelEngine(
            database = database,
            ceoEngine = ceoEngine,
            evolveEngine = evolveEngine,
            context = null
        )
        runBlocking { intelEngine.ensureInitialized() }
        viewModelStore = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return Mayavi38ViewModel(
                    context = context,
                    database = database,
                    ceoEngine = ceoEngine,
                    evolveEngine = evolveEngine,
                    engine = intelEngine
                ) as T
            }
        }
        viewModel = ViewModelProvider(viewModelStore, factory)[Mayavi38ViewModel::class.java]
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
    fun `Phone layout renders ScrollableTabRow 11 ecosystems Clean-Room Lab Ethical Security Center and Bikash Lab honesty banner`() {
        composeRule.setContent {
            MaterialTheme {
                MayaviDigitalIntelScreen(
                    onBack = {},
                    injectedViewModel = viewModel
                )
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle {
            composeRule.onAllNodesWithTag("mayavi38_phone_tab_row").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.uiState.value.techProfiles.size == 11 &&
                viewModel.uiState.value.benchmarks.size == 11
        }
        composeRule.onNodeWithTag("mayavi38_phone_tab_row").assertIsDisplayed()
        composeRule.onNodeWithTag("mayavi38_radar_tab").assertIsDisplayed()

        // Switch to Clean-Room Lab tab and launch an 8-step Clean-Room project
        composeRule.onNodeWithTag("mayavi38_tab_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mayavi38_cleanroom_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("mayavi38_cleanroom_tab").performScrollToNode(hasTestTag("mayavi38_launch_cleanroom_button"))
        composeRule.onNodeWithTag("mayavi38_launch_cleanroom_button").performClick()
        waitUntilIdle { viewModel.uiState.value.cleanRoomProjects.isNotEmpty() }
        assertTrue(viewModel.uiState.value.cleanRoomProjects.first().respectsPatentsAndLicenses)

        // Switch to Ethical Security tab and run 8-point audit
        composeRule.onNodeWithTag("mayavi38_tab_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mayavi38_security_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("mayavi38_run_security_audit_button").performClick()
        waitUntilIdle { viewModel.uiState.value.securityFindings.size >= 8 }

        // Switch to Bikash Lab tab and confirm all 6 programs preserve strict honesty flags
        composeRule.onNodeWithTag("mayavi38_tab_4").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mayavi38_labs_tab").assertIsDisplayed()
        assertEquals(6, viewModel.uiState.value.proprietaryLabs.size)
        assertTrue(viewModel.uiState.value.proprietaryLabs.all { !it.isModelTrained && !it.isModelDeployed })
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h720dp-land")
    fun `Tablet layout renders NavigationRail Open Models category filters Self-Evolution and Owner Approval Center`() {
        composeRule.setContent {
            MaterialTheme {
                MayaviDigitalIntelScreen(
                    onBack = {},
                    injectedViewModel = viewModel
                )
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle {
            composeRule.onAllNodesWithTag("mayavi38_tablet_nav_rail").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.uiState.value.openModels.size == 10
        }
        composeRule.onNodeWithTag("mayavi38_tablet_nav_rail").assertIsDisplayed()

        // Switch to Clean-Room Lab and run Self-Evolution cycle (queues an Owner approval)
        composeRule.onNodeWithTag("mayavi38_rail_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mayavi38_cleanroom_tab").performScrollToNode(hasTestTag("mayavi38_run_evolution_button"))
        composeRule.onNodeWithTag("mayavi38_run_evolution_button").performClick()
        waitUntilIdle {
            viewModel.uiState.value.evolutionCycles.isNotEmpty() &&
                viewModel.uiState.value.ownerApprovals.isNotEmpty()
        }

        // Switch to Open Models tab and filter by VIDEO
        composeRule.onNodeWithTag("mayavi38_rail_tab_3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mayavi38_open_models_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("mayavi38_filter_VIDEO").performClick()
        waitUntilIdle { viewModel.uiState.value.selectedOpenModelCategory == "VIDEO" }

        // Switch to Approvals tab and verify queued Owner approval appears
        composeRule.onNodeWithTag("mayavi38_rail_tab_5").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mayavi38_approvals_tab").assertIsDisplayed()
        assertTrue(viewModel.uiState.value.ownerApprovals.any { it.status == "PENDING" })
    }
}
