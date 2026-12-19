package com.example.operations34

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
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.marketing29.MarketingRevenueEngine
import com.example.ui.screens.RealWorldOperationsCenterScreen
import kotlinx.coroutines.runBlocking
import org.junit.After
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
class Phase34OperationsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var opsEngine: Operations34Engine
    private lateinit var viewModel: Operations34ViewModel

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val marketing = MarketingRevenueEngine(database)
        ceoEngine = CeoOrchestrationEngine(database = database, marketingEngine = marketing, firestoreSync = null)
        opsEngine = Operations34Engine(
            database = database,
            ceoEngine = ceoEngine,
            marketingEngine = marketing,
            firestoreSync = null
        )
        runBlocking { opsEngine.ensureInitialized() }
        viewModel = Operations34ViewModel(
            context = context,
            database = database,
            ceoEngine = ceoEngine,
            engine = opsEngine
        )
    }

    @After
    fun tearDown() {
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
    fun `Phone layout renders ScrollableTabRow executes department run and displays Social OAuth and Payment gateways`() {
        composeRule.setContent {
            MaterialTheme {
                RealWorldOperationsCenterScreen(onBack = {}, injectedViewModel = viewModel)
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle {
            composeRule.onAllNodesWithTag("ops34_phone_tab_row").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.uiState.value.socialIntegrations.size == 6 &&
                viewModel.uiState.value.paymentGateways.size == 3
        }
        composeRule.onNodeWithTag("ops34_phone_tab_row").assertIsDisplayed()

        // Launch Real Local Engine operation
        composeRule.onNodeWithTag("ops34_ai_ops_tab").performScrollToNode(hasTestTag("ops34_launch_exec_button"))
        composeRule.onNodeWithTag("ops34_launch_exec_button").performClick()
        waitUntilIdle { viewModel.uiState.value.executionRuns.isNotEmpty() }
        assertTrue(viewModel.uiState.value.executionRuns.any { it.executionType == ExecutionType.REAL_LOCAL_ENGINE.name })

        // Switch to Social OAuth tab and check YouTube card
        composeRule.onNodeWithTag("ops34_tab_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ops34_social_oauth_tab").performScrollToNode(hasTestTag("ops34_social_card_youtube"))
        composeRule.onNodeWithTag("ops34_social_card_youtube").assertIsDisplayed()

        // Switch to Payments tab and check Razorpay card
        composeRule.onNodeWithTag("ops34_tab_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ops34_payments_tab").performScrollToNode(hasTestTag("ops34_payment_card_razorpay"))
        composeRule.onNodeWithTag("ops34_payment_card_razorpay").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h720dp-land")
    fun `Tablet layout renders NavigationRail logs Bikash Vision experiment and displays separated Real Time BI cards`() {
        composeRule.setContent {
            MaterialTheme {
                RealWorldOperationsCenterScreen(onBack = {}, injectedViewModel = viewModel)
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle {
            composeRule.onAllNodesWithTag("ops34_tablet_nav_rail").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.uiState.value.visionModelRecords.size == 6
        }
        composeRule.onNodeWithTag("ops34_tablet_nav_rail").assertIsDisplayed()

        // Switch to Bikash Vision Model tab and log a research experiment
        composeRule.onNodeWithTag("ops34_tab_3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ops34_vision_tab").performScrollToNode(hasTestTag("ops34_exp_title_input"))
        composeRule.onNodeWithTag("ops34_exp_title_input").performTextReplacement("Odia Cinema Motion Study")
        composeRule.onNodeWithTag("ops34_vision_tab").performScrollToNode(hasTestTag("ops34_log_exp_button"))
        composeRule.onNodeWithTag("ops34_log_exp_button").performClick()
        waitUntilIdle { viewModel.uiState.value.visionModelRecords.size >= 7 }
        assertTrue(viewModel.uiState.value.visionModelRecords.all { !it.isProprietaryModelTrained && !it.isProprietaryModelDeployed })

        // Switch to Real-Time BI tab and verify ACTUAL, ESTIMATE, and FORECAST cards are distinctly rendered
        composeRule.onNodeWithTag("ops34_tab_4").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ops34_bi_actual_card").assertIsDisplayed()
        composeRule.onNodeWithTag("ops34_bi_tab").performScrollToNode(hasTestTag("ops34_bi_estimate_card"))
        composeRule.onNodeWithTag("ops34_bi_estimate_card").assertIsDisplayed()
        composeRule.onNodeWithTag("ops34_bi_tab").performScrollToNode(hasTestTag("ops34_bi_forecast_card"))
        composeRule.onNodeWithTag("ops34_bi_forecast_card").assertIsDisplayed()
    }
}
