package com.example.ceo33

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
import com.example.data.local.CinemaAppDatabase
import com.example.marketing29.MarketingRevenueEngine
import com.example.marketing29.MarketingViewModel
import com.example.ui.screens.AiCeoCommandCenterScreen
import com.example.ui.screens.MarketingRevenueCenterScreen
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
class Phase29And33ScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var marketingEngine: MarketingRevenueEngine
    private lateinit var marketingViewModel: MarketingViewModel
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var ceoViewModel: CeoCommandViewModel

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        marketingEngine = MarketingRevenueEngine(database)
        ceoEngine = CeoOrchestrationEngine(database = database, marketingEngine = marketingEngine, firestoreSync = null)
        runBlocking {
            marketingEngine.ensureInitialized()
            ceoEngine.ensureInitialized()
        }
        marketingViewModel = MarketingViewModel(context, database, marketingEngine)
        ceoViewModel = CeoCommandViewModel(
            context = context,
            database = database,
            engine = ceoEngine,
            useWorkManager = false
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
    fun `Phase 29 Marketing screen phone layout renders ScrollableTabRow creates AI campaign and captures consented lead`() {
        composeRule.setContent {
            MaterialTheme {
                MarketingRevenueCenterScreen(onBack = {}, injectedViewModel = marketingViewModel)
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle {
            composeRule.onAllNodesWithTag("marketing_phone_tab_row").fetchSemanticsNodes().isNotEmpty() &&
                marketingViewModel.uiState.value.platforms.size == 8
        }
        composeRule.onNodeWithTag("marketing_phone_tab_row").assertIsDisplayed()

        // Switch to Campaigns & Ads tab and create a campaign
        composeRule.onNodeWithTag("marketing_tab_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("marketing_campaigns_tab").performScrollToNode(hasTestTag("create_ai_ad_campaign_button"))
        composeRule.onNodeWithTag("create_ai_ad_campaign_button").performClick()
        waitUntilIdle { marketingViewModel.uiState.value.campaigns.isNotEmpty() }
        assertTrue(marketingViewModel.uiState.value.campaigns.isNotEmpty())

        // Switch to CRM Leads tab and capture a consented lead
        composeRule.onNodeWithTag("marketing_tab_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lead_name_input").performTextReplacement("Utkal Film House")
        composeRule.onNodeWithTag("lead_contact_input").performTextReplacement("utkal@cinema.example")
        composeRule.onNodeWithTag("marketing_crm_tab").performScrollToNode(hasTestTag("capture_lead_button"))
        composeRule.onNodeWithTag("capture_lead_button").performClick()
        waitUntilIdle { marketingViewModel.uiState.value.leads.isNotEmpty() }
        assertTrue(marketingViewModel.uiState.value.leads.any { it.fullName == "Utkal Film House" })
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h720dp-land")
    fun `Phase 33 AI CEO screen tablet layout renders NavigationRail executes command shows 12 departments and owner approval`() {
        composeRule.setContent {
            MaterialTheme {
                AiCeoCommandCenterScreen(onBack = {}, injectedViewModel = ceoViewModel)
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle {
            composeRule.onAllNodesWithTag("ceo_tablet_nav_rail").fetchSemanticsNodes().isNotEmpty() &&
                ceoViewModel.uiState.value.departments.size == 12
        }
        composeRule.onNodeWithTag("ceo_tablet_nav_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("ceo_executive_tab").assertIsDisplayed()

        // Enter and execute natural-language CEO command
        composeRule.onNodeWithTag("ceo_executive_tab").performScrollToNode(hasTestTag("ceo_command_input"))
        composeRule.onNodeWithTag("ceo_command_input").performTextReplacement("Generate this week's marketing campaign")
        composeRule.onNodeWithTag("ceo_executive_tab").performScrollToNode(hasTestTag("ceo_execute_command_button"))
        composeRule.onNodeWithTag("ceo_execute_command_button").performClick()
        waitUntilIdle { ceoViewModel.uiState.value.tasks.isNotEmpty() }
        assertTrue(ceoViewModel.uiState.value.tasks.isNotEmpty())

        // Switch to 12 Departments tab
        composeRule.onNodeWithTag("ceo_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ceo_departments_tab").performScrollToNode(hasTestTag("ceo_dept_card_A"))
        composeRule.onNodeWithTag("ceo_dept_card_A").assertIsDisplayed()

        // Switch to Tasks & Self-Heal tab and create an isolated branch improvement proposal
        composeRule.onNodeWithTag("ceo_tab_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ceo_create_improvement_button").performClick()
        waitUntilIdle { ceoViewModel.uiState.value.approvals.isNotEmpty() }

        // Switch to Owner Approvals tab and verify pending approval card renders
        composeRule.onNodeWithTag("ceo_tab_3").performClick()
        composeRule.waitForIdle()
        val approvalId = ceoViewModel.uiState.value.approvals.first().approvalId
        composeRule.onNodeWithTag("ceo_approvals_tab").performScrollToNode(hasTestTag("ceo_approval_card_$approvalId"))
        composeRule.onNodeWithTag("ceo_approval_card_$approvalId").assertIsDisplayed()
        composeRule.onNodeWithTag("ceo_approve_btn_$approvalId").performClick()
        waitUntilIdle { ceoViewModel.uiState.value.approvals.first().status == "APPROVED" }
    }
}
