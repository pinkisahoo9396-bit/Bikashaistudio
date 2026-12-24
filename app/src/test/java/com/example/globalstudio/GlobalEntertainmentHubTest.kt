package com.example.globalstudio

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.samyambrain.GlobalEntertainmentHubTab
import com.example.ui.theme.DarkCinematicTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GlobalEntertainmentHubTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var repo: GlobalEntertainmentRepository

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(ctx.cacheDir, "global_hub_test_${System.nanoTime()}").apply { mkdirs() }
        repo = GlobalEntertainmentRepository(dir)
    }

    @Test
    fun catalogs_containAll10Departments14Stages10Motion11Roles8Revenue() {
        assertEquals(10, ProductionDepartment.entries.size)
        assertEquals(14, FilmPipelineStage.entries.size)
        assertEquals(10, MotionActingCapabilityMatrix.ALL_10_CAPABILITIES.size)
        assertEquals(11, ExecutiveBrainRole.entries.size)
        assertEquals(8, RevenueStreamType.entries.size)
    }

    @Test
    fun complianceGate_enforcesItAct67AConsentIsolationAndZeroCost() {
        val porn = GlobalEntertainmentComplianceGate.validateProductionOrder(
            title = "Sexually explicit uncut film",
            department = ProductionDepartment.ADULT_18PLUS_STUDIO,
            consentAttestationId = "CONSENT-1",
            adultVerifiedOnly = true,
            estimatedCostInr = 0.0
        )
        assertFalse(porn.allowed)
        assertEquals("BLOCKED_IT_ACT_67A_OR_SAFETY", porn.code)

        val missingAdult = GlobalEntertainmentComplianceGate.validateProductionOrder(
            title = "Late Night Noir",
            department = ProductionDepartment.ADULT_18PLUS_STUDIO,
            consentAttestationId = "CONSENT-1",
            adultVerifiedOnly = false,
            estimatedCostInr = 0.0
        )
        assertFalse(missingAdult.allowed)

        val missingConsent = GlobalEntertainmentComplianceGate.validateProductionOrder(
            title = "Late Night Noir",
            department = ProductionDepartment.UNCUT_SERIES_STUDIO,
            consentAttestationId = "",
            adultVerifiedOnly = true,
            estimatedCostInr = 0.0
        )
        assertFalse(missingConsent.allowed)

        val legalRequiredDraft = GlobalEntertainmentComplianceGate.validateProductionOrder(
            title = "Mature Detective Drama",
            department = ProductionDepartment.ADULT_18PLUS_STUDIO,
            consentAttestationId = "CONSENT-99",
            adultVerifiedOnly = true,
            estimatedCostInr = 0.0
        )
        assertTrue(legalRequiredDraft.allowed)
        assertTrue(legalRequiredDraft.requiresOwnerApproval)

        val paidBlocked = GlobalEntertainmentComplianceGate.validateProductionOrder(
            title = "Sci-Fi Feature",
            department = ProductionDepartment.CINEMA_STUDIO,
            consentAttestationId = "",
            adultVerifiedOnly = false,
            estimatedCostInr = 2500.0
        )
        assertFalse(paidBlocked.allowed)
        assertTrue(paidBlocked.requiresOwnerApproval)
    }

    @Test
    fun productionOrder_advancesLocalStages_stopsHonestAtGpuStage4() {
        val created = repo.createProductionOrder(
            title = "Neeraj First Dawn",
            department = ProductionDepartment.CINEMA_STUDIO,
            primaryLanguage = "hi"
        ).getOrThrow()
        assertEquals(FilmPipelineStage.CONCEPT_STORY, created.currentStage)
        assertEquals(GlobalStudioConstants.DIVISION_PAABXSTREEM, created.targetDivision)

        val s2 = repo.advanceOrderStage(created.orderId).getOrThrow()
        assertEquals(FilmPipelineStage.SCREENPLAY_DIALOGUE, s2.currentStage)

        val s3 = repo.advanceOrderStage(created.orderId).getOrThrow()
        assertEquals(FilmPipelineStage.CHARACTER_LOCATION_DESIGN, s3.currentStage)

        // Stage 4 requires free GPU compute -> must stop honestly without faking video
        val s4Blocked = repo.advanceOrderStage(created.orderId, hasFreeGpuReady = false)
        assertTrue(s4Blocked.isFailure)
        assertEquals(FilmPipelineStage.CHARACTER_LOCATION_DESIGN, repo.loadOrders().first().currentStage)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun composeUi_rendersGlobalEntertainmentHubTab() {
        composeRule.setContent {
            DarkCinematicTheme {
                GlobalEntertainmentHubTab(
                    verifiedRevenueInr = 0.0,
                    onOpenStudioRoute = {},
                    onNotify = { _, _ -> }
                )
            }
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.onNodeWithTag("global_hub_list").assertIsDisplayed()
        composeRule.onNodeWithTag("global_hub_new_order_btn").assertIsDisplayed()
    }
}
