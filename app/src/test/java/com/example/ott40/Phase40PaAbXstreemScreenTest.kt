package com.example.ott40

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
import com.example.marketing29.MarketingRevenueEngine
import com.example.ui.screens.Phase40PaAbXstreemScreen
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotNull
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
class Phase40PaAbXstreemScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var viewModel: PaAbXstreemOttViewModel

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val marketing = MarketingRevenueEngine(database)
        val ceoEngine = CeoOrchestrationEngine(database = database, marketingEngine = marketing, firestoreSync = null)
        val ottEngine = PaAbXstreemOttEngine(
            database = database,
            ceoEngine = ceoEngine,
            marketingEngine = marketing,
            context = null
        )
        runBlocking { ottEngine.ensureInitialized() }
        viewModelStore = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PaAbXstreemOttViewModel(
                    context = context,
                    database = database,
                    marketingEngine = marketing,
                    ceoEngine = ceoEngine,
                    engine = ottEngine
                ) as T
            }
        }
        viewModel = ViewModelProvider(viewModelStore, factory)[PaAbXstreemOttViewModel::class.java]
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
    fun `Phone layout renders ScrollableTabRow hero banner watchlist toggle and launches autonomous OTT production`() {
        composeRule.setContent {
            MaterialTheme {
                Phase40PaAbXstreemScreen(
                    onBack = {},
                    injectedViewModel = viewModel
                )
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle {
            composeRule.onAllNodesWithTag("ott40_phone_tab_row").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.uiState.value.movies.isNotEmpty()
        }
        composeRule.onNodeWithTag("ott40_phone_tab_row").assertIsDisplayed()
        composeRule.onNodeWithTag("ott40_featured_banner").assertIsDisplayed()

        // Toggle Watchlist on hero banner
        composeRule.onNodeWithTag("ott40_hero_watchlist_button").performClick()
        waitUntilIdle { viewModel.uiState.value.watchlist.isNotEmpty() }
        assertTrue(viewModel.uiState.value.watchlist.isNotEmpty())

        // Switch to AI Studios tab and launch a Micro Drama production
        val beforeSeriesCount = viewModel.uiState.value.series.size
        composeRule.onNodeWithTag("ott40_tab_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ott40_studios_tab").performScrollToNode(hasTestTag("ott40_launch_production_button"))
        composeRule.onNodeWithTag("ott40_launch_production_button").performClick()
        waitUntilIdle { viewModel.uiState.value.series.size > beforeSeriesCount }
        assertTrue(viewModel.uiState.value.series.size > beforeSeriesCount)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h720dp-land")
    fun `Tablet layout renders NavigationRail Big Screen Cinema Streaming Infra honesty and OTT AI CEO daily report`() {
        composeRule.setContent {
            MaterialTheme {
                Phase40PaAbXstreemScreen(
                    onBack = {},
                    injectedViewModel = viewModel
                )
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle {
            composeRule.onAllNodesWithTag("ott40_tablet_nav_rail").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.uiState.value.streamingInfra.isNotEmpty()
        }
        composeRule.onNodeWithTag("ott40_tablet_nav_rail").assertIsDisplayed()

        // Big Screen & Release Manager tab
        composeRule.onNodeWithTag("ott40_rail_tab_3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ott40_big_screen_cinema_card").assertIsDisplayed()

        // Streaming Infrastructure tab -> interactive backend HLS/DASH & token check
        composeRule.onNodeWithTag("ott40_rail_tab_5").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ott40_infra_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("ott40_infra_tab").performScrollToNode(hasTestTag("ott40_verify_hls_backend_button"))
        composeRule.onNodeWithTag("ott40_verify_hls_backend_button").performClick()
        waitUntilIdle {
            val banner = viewModel.uiState.value.statusBanner
            banner.contains("Blocked", ignoreCase = true) || banner.contains("OWNER_SETUP_REQUIRED", ignoreCase = true)
        }

        // OTT AI CEO & Owner Control tab -> Generate Daily Report
        composeRule.onNodeWithTag("ott40_rail_tab_6").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ott40_owner_ceo_tab").performScrollToNode(hasTestTag("ott40_generate_report_button"))
        composeRule.onNodeWithTag("ott40_generate_report_button").performClick()
        waitUntilIdle { viewModel.uiState.value.governance?.lastDailyBusinessReport?.contains("INR 0.00") == true }
        val report = viewModel.uiState.value.governance?.lastDailyBusinessReport
        assertNotNull(report)
        assertTrue(report!!.contains("INR 0.00"))
        assertTrue(report.contains("Bikash Kumar Naik"))
    }
}
