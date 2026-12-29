package com.example.mayavinextgen

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.companyos.HardBlockReason
import com.example.companyos.OwnerReservedDecisionType
import com.example.ui.screens.mayavinextgen.MayaviAllRounderCommandCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MayaviNextGenEngineTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun motionAndTheftGuardDetectsPickupImpactTiltProximityAndRespectsCooldownAndDisarm() {
        var idCounter = 0
        val nextId = { "evt_${++idCounter}" }

        val stationary = LiveSensorTelemetry(
            isListening = true,
            linearMotionDeltaMs2 = 0.3f,
            gyroAngularSpeedRadS = 0.1f,
            pitchDeg = 0f,
            rollDeg = 0f,
            isProximityNear = true
        )

        // Disarmed guard stays silent even on strong shake
        val disarmedShake = stationary.copy(linearMotionDeltaMs2 = 8.5f)
        assertNull(MotionAndTheftGuardEvaluator.evaluate(GuardBaseline(armed = false), disarmedShake, 1_000L, nextId))

        val baseline = GuardBaseline(
            armed = true,
            sensitivity = GuardSensitivity.BALANCED,
            baselinePitchDeg = 0f,
            baselineRollDeg = 0f,
            baselineProximityNear = true
        )

        // Stationary produces no alert
        assertNull(MotionAndTheftGuardEvaluator.evaluate(baseline, stationary, 2_000L, nextId))

        // Pickup movement alert
        val pickup = stationary.copy(linearMotionDeltaMs2 = 3.5f)
        val pickupEvent = MotionAndTheftGuardEvaluator.evaluate(baseline, pickup, 3_000L, nextId)
        assertNotNull(pickupEvent)
        assertEquals(TamperTriggerType.MOVEMENT_PICKUP, pickupEvent?.triggerType)

        // Cooldown blocks duplicate alert inside 2500ms
        val withCooldown = baseline.copy(lastAlertEpochMs = 3_000L)
        assertNull(MotionAndTheftGuardEvaluator.evaluate(withCooldown, pickup, 4_000L, nextId))

        // Strong impact/shake after cooldown
        val shake = stationary.copy(linearMotionDeltaMs2 = 7.2f)
        val shakeEvent = MotionAndTheftGuardEvaluator.evaluate(withCooldown, shake, 6_000L, nextId)
        assertNotNull(shakeEvent)
        assertEquals(TamperTriggerType.SHAKE_IMPACT, shakeEvent?.triggerType)

        // Proximity uncovered alert
        val uncovered = stationary.copy(isProximityNear = false)
        val proxEvent = MotionAndTheftGuardEvaluator.evaluate(baseline, uncovered, 9_000L, nextId)
        assertNotNull(proxEvent)
        assertEquals(TamperTriggerType.PROXIMITY_UNCOVERED, proxEvent?.triggerType)

        // Tilt/rotation alert
        val tilted = stationary.copy(pitchDeg = 35f)
        val tiltEvent = MotionAndTheftGuardEvaluator.evaluate(baseline, tilted, 12_000L, nextId)
        assertNotNull(tiltEvent)
        assertEquals(TamperTriggerType.ROTATION_TILT, tiltEvent?.triggerType)

        // Ambient light classification
        assertEquals(AmbientLightClass.DARK_NIGHT, MotionAndTheftGuardEvaluator.classifyAmbientLight(2f))
        assertEquals(AmbientLightClass.INDOOR_DIM, MotionAndTheftGuardEvaluator.classifyAmbientLight(60f))
        assertEquals(AmbientLightClass.STUDIO_NORMAL, MotionAndTheftGuardEvaluator.classifyAmbientLight(500f))
        assertEquals(AmbientLightClass.BRIGHT_OUTDOOR, MotionAndTheftGuardEvaluator.classifyAmbientLight(5000f))
    }

    @Test
    fun decisionMatrixRanksZeroCostOptionsFirstAndEnforcesOwnerGatesAndHardBlocks() {
        val result = MayaviDecisionMatrixEngine.evaluate(
            question = "Next studio milestone",
            options = listOf(
                DecisionOptionInput("a", "Buy GPU cluster paid subscription", 10, 10, 9, 9, 10, estimatedCostInr = 2500.0),
                DecisionOptionInput("b", "Send bank otp=482910 to partner", 10, 10, 10, 10, 10, estimatedCostInr = 0.0),
                DecisionOptionInput("c", "Release free teaser with local editing", 8, 10, 10, 9, 9, estimatedCostInr = 0.0),
                DecisionOptionInput("d", "Sign contract immediately", 9, 10, 9, 8, 9, estimatedCostInr = 0.0)
            ),
            zeroCostCapActive = true
        )

        assertEquals("RECOMMENDED_SAFE_ZERO_COST", result.verdictCode)
        assertEquals("Release free teaser with local editing", result.recommendedOptionLabel)
        assertEquals("READY_ZERO_COST", result.rankings.first().policyStatus)

        val paidRank = result.rankings.first { it.optionId == "a" }
        assertEquals(OwnerReservedDecisionType.MAJOR_FINANCIAL_EXPENSE, paidRank.ownerGateRequired)
        assertEquals("OWNER_APPROVAL_REQUIRED", paidRank.policyStatus)

        val signRank = result.rankings.first { it.optionId == "d" }
        assertEquals(OwnerReservedDecisionType.BINDING_CONTRACT_SIGNATURE, signRank.ownerGateRequired)

        val secretRank = result.rankings.first { it.optionId == "b" }
        assertEquals(HardBlockReason.CREDENTIAL_OR_OTP_EXPOSURE, secretRank.hardBlock)
        assertTrue(secretRank.policyStatus.startsWith("BLOCKED_"))
    }

    @Test
    fun mayaviAllRounderCommandCardSwitchesAllFourTabsAndArmsGuard() {
        var openedRoute = ""
        composeRule.setContent {
            MaterialTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    MayaviAllRounderCommandCard(onOpenRoute = { openedRoute = it })
                }
            }
        }

        // Sensors tab default
        composeRule.onNodeWithTag("mayavi_all_rounder_card").assertIsDisplayed()
        composeRule.onNodeWithTag("mayavi_motion_waveform").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("mayavi_sensor_toggle_btn").performScrollTo().performClick()

        // Anti-Theft Guard tab
        composeRule.onNodeWithTag("mayavi_tab_guard").performScrollTo().performClick()
        composeRule.onNodeWithTag("mayavi_guard_sens_high").performScrollTo().performClick()
        composeRule.onNodeWithTag("mayavi_guard_arm_btn").performScrollTo().performClick()

        // Idea & Decision tab
        composeRule.onNodeWithTag("mayavi_tab_brain").performScrollTo().performClick()
        composeRule.onNodeWithTag("mayavi_run_decision_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("mayavi_decision_output").performScrollTo().assertIsDisplayed()

        // All Total Tools tab + live navigation callback
        composeRule.onNodeWithTag("mayavi_tab_tools").performScrollTo().performClick()
        composeRule.onNodeWithTag("mayavi_tool_treasury").performScrollTo().performClick()
        assertEquals("TREASURY_M68", openedRoute)
    }
}
