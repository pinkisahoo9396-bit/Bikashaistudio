package com.example.partnership26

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
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import com.example.ui.screens.GlobalPartnershipCenterScreen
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
class GlobalPartnershipCenterScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var engine: PartnershipRepositoryAndEngine
    private lateinit var viewModel: PartnershipViewModel

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = PartnershipRepositoryAndEngine(
            context = context,
            database = database,
            pdfGenerator = PartnershipPdfGenerator(context)
        )
        runBlocking { engine.ensureInitialized() }
        viewModel = PartnershipViewModel(context, database, engine, useWorkManager = false)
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
    fun `phone layout renders ScrollableTabRow KPIs Phase28 audit proposal PDF agreement draft and emergency controls`() {
        composeRule.setContent {
            MaterialTheme {
                GlobalPartnershipCenterScreen(onBack = {}, injectedViewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        waitUntilIdle {
            composeRule.onAllNodesWithTag("partnership_phone_tab_row").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.uiState.value.partners.size == 10
        }
        composeRule.onNodeWithTag("partnership_phone_tab_row").assertIsDisplayed()
        composeRule.onNodeWithTag("partnership_dashboard_tab").assertIsDisplayed()

        composeRule.onNodeWithTag("partnership_dashboard_tab").performScrollToNode(hasTestTag("phase28_pillar_A"))
        composeRule.onNodeWithTag("phase28_pillar_A").assertIsDisplayed()
        composeRule.onNodeWithTag("partnership_dashboard_tab").performScrollToNode(hasTestTag("phase28_pillar_G"))
        composeRule.onNodeWithTag("phase28_pillar_G").assertIsDisplayed()

        composeRule.onNodeWithTag("partnership_pause_agent_button").performClick()
        waitUntilIdle { viewModel.uiState.value.agentConfig?.isAgentPaused == true }
        assertTrue(viewModel.uiState.value.agentConfig?.isAgentPaused == true)

        composeRule.onNodeWithTag("partnership_tab_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("partnership_partners_tab").performScrollToNode(hasTestTag("generate_proposal_button"))
        composeRule.onNodeWithTag("generate_proposal_button").performClick()
        waitUntilIdle { viewModel.uiState.value.proposals.isNotEmpty() }

        composeRule.onNodeWithTag("partnership_partners_tab").performScrollToNode(hasTestTag("export_proposal_pdf_button"))
        composeRule.onNodeWithTag("export_proposal_pdf_button").performClick()
        waitUntilIdle { viewModel.uiState.value.lastGeneratedPdfPath != null }

        composeRule.onNodeWithTag("partnership_tab_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("partnership_agreements_tab").performScrollToNode(hasTestTag("create_new_agreement_version_button"))
        composeRule.onNodeWithTag("create_new_agreement_version_button").performClick()
        waitUntilIdle { viewModel.uiState.value.agreements.isNotEmpty() }
        assertTrue(viewModel.uiState.value.agreements.first().isLegallyBindingVerified.not())
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h720dp-land")
    fun `tablet layout renders NavigationRail reply classifier owner approval admin controls and audit log`() {
        runBlocking { engine.generateProposalForPartner("partner_google_veo_cloud") }

        composeRule.setContent {
            MaterialTheme {
                GlobalPartnershipCenterScreen(onBack = {}, injectedViewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        waitUntilIdle {
            composeRule.onAllNodesWithTag("partnership_tablet_nav_rail").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.uiState.value.proposals.isNotEmpty()
        }
        composeRule.onNodeWithTag("partnership_tablet_nav_rail").assertIsDisplayed()

        composeRule.onNodeWithTag("partnership_tab_3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("partnership_email_agent_tab").performScrollToNode(hasTestTag("classify_incoming_reply_button"))
        composeRule.onNodeWithTag("classify_incoming_reply_button").performClick()
        waitUntilIdle { viewModel.uiState.value.messages.any { it.direction == "INBOUND" } }
        assertTrue(viewModel.uiState.value.messages.any { it.requiresOwnerApproval })

        composeRule.onNodeWithTag("partnership_tab_4").performClick()
        composeRule.waitForIdle()
        val propId = viewModel.uiState.value.proposals.first().proposalId
        composeRule.onNodeWithTag("partnership_admin_tab").performScrollToNode(hasTestTag("admin_approve_proposal_$propId"))
        composeRule.onNodeWithTag("admin_approve_proposal_$propId").performClick()
        waitUntilIdle { viewModel.uiState.value.metrics.approvedPartnerships == 1 }

        composeRule.onNodeWithTag("partnership_tab_5").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("partnership_audit_tab").assertIsDisplayed()
        assertTrue(viewModel.uiState.value.auditLogs.isNotEmpty())
    }
}
