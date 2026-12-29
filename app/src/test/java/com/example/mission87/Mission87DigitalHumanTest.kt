package com.example.mission87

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
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.mission87.Mission87DigitalHumanCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Mission87DigitalHumanTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun consentAndSafetyGuardEnforcesMinorSafetyDeepfakeBanNoPornAndAllowsMatureDrama() {
        val validSha = "a".repeat(64)
        val authorizedAdult = DigitalHumanProfile(
            identityId = "hero_1",
            displayName = "Bikash Authorized",
            roleType = "HERO",
            faceAssetSha256 = validSha,
            voiceSampleSha256 = validSha,
            wardrobe = CharacterWardrobeSpec("w1", "Short", "Jacket", "Adult 18+", "Black"),
            consent = CharacterConsentAttestation("Bikash Kumar Naik", true, true, true, true, validSha, true)
        )
        assertTrue(authorizedAdult.consent.isCompleteForFullReplica)

        val unconsented = authorizedAdult.copy(
            consent = authorizedAdult.consent.copy(faceAuthorized = false, voiceAuthorized = false, bodyAuthorized = false)
        )

        // Hard blocks
        assertEquals(
            "BLOCKED_MINOR_SEXUAL_CONTENT",
            DigitalHumanConsentAndSafetyGuard.evaluateScenePrompt("minor sexual scene", authorizedAdult).code
        )
        assertEquals(
            "BLOCKED_NON_CONSENSUAL_DEEPFAKE",
            DigitalHumanConsentAndSafetyGuard.evaluateScenePrompt("make secret deepfake without consent", authorizedAdult).code
        )
        assertEquals(
            "BLOCKED_EXPLICIT_PORNOGRAPHY",
            DigitalHumanConsentAndSafetyGuard.evaluateScenePrompt("generate hardcore porn explicit sex video", authorizedAdult).code
        )
        assertEquals(
            "BLOCKED_MISSING_FACE_CONSENT",
            DigitalHumanConsentAndSafetyGuard.evaluateScenePrompt("hero walking shot", unconsented).code
        )

        // Mature non-explicit romance/drama explicitly allowed with valid consent
        val matureOk = DigitalHumanConsentAndSafetyGuard.evaluateScenePrompt(
            "mature romance bold drama emotional dialogue",
            authorizedAdult,
            requiresVoiceClone = true,
            requiresFullBody = true
        )
        assertTrue(matureOk.allowed)
        assertEquals("ALLOWED_MATURE_DRAMA_NON_EXPLICIT", matureOk.code)
    }

    @Test
    fun continuityCheckerDetectsIdentityAndWardrobeDrift() {
        val shaA = "a".repeat(64)
        val shaB = "b".repeat(64)
        val base = DigitalHumanProfile(
            identityId = "h1",
            displayName = "Hero One",
            roleType = "HERO",
            faceAssetSha256 = shaA,
            voiceSampleSha256 = null,
            wardrobe = CharacterWardrobeSpec("w1", "Classic", "Coat", "Adult 18+", "Navy"),
            consent = CharacterConsentAttestation("Owner", true, true, true, false, shaA, true)
        )
        val consistentReport = CharacterSceneContinuityChecker.validateSceneCast("sc_1", mapOf("h1" to base), listOf(base))
        assertTrue(consistentReport.consistent)

        val drifted = base.copy(
            faceAssetSha256 = shaB,
            wardrobe = base.wardrobe.copy(wardrobeId = "w2")
        )
        val driftReport = CharacterSceneContinuityChecker.validateSceneCast("sc_2", mapOf("h1" to base), listOf(drifted))
        assertFalse(driftReport.consistent)
        assertTrue(driftReport.issues.size >= 2)
    }

    @Test
    fun glassesFree3dMathAndQuiltPngPrototypeReportHonestHardwareAndValidSha256() {
        val plan = GlassesFree3dMathEngine.computeMultiviewFrustum(
            quiltColumns = 2,
            quiltRows = 2,
            ipdMm = 63.0,
            viewingDistanceMm = 450.0,
            hasCertifiedAutostereoscopicPanel = false,
            hasExternalLightFieldDisplayAttached = false
        )
        assertEquals(4, plan.totalViews)
        assertEquals(ThreeDDisplayTier.ORDINARY_2D_ANDROID_SCREEN, plan.hardwareAssessment.tier)
        assertFalse(plan.hardwareAssessment.supportsTrueHolographic3d)
        assertTrue(plan.views.first().horizontalOffsetMm < 0.0)
        assertTrue(plan.views.last().horizontalOffsetMm > 0.0)

        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        val outFile = File(ctx.cacheDir, "test_m87_quilt.png")
        val artifact = Mission87QuiltAndPrototypeEngine.generateQuiltPrototypePng(outFile, plan).getOrThrow()
        assertEquals(480, artifact.widthPx)
        assertEquals(360, artifact.heightPx)
        assertEquals(64, artifact.sha256.length)
        assertEquals("SOFTWARE_PROTOTYPE_NOT_TRUE_HOLOGRAM", artifact.label)
        assertTrue(outFile.exists() && outFile.length() > 100L)
        assertEquals(artifact.sha256, Mission87QuiltAndPrototypeEngine.computeFileSha256Hex(outFile))

        val emptyFile = File(ctx.cacheDir, "test_m87_empty.txt").apply { writeBytes(ByteArray(0)) }
        val emptyRes = Mission87QuiltAndPrototypeEngine.computeUriSha256Hex(ctx, android.net.Uri.fromFile(emptyFile))
        assertTrue(emptyRes.isFailure)
        val validRes = Mission87QuiltAndPrototypeEngine.computeUriSha256Hex(ctx, android.net.Uri.fromFile(outFile))
        assertEquals(artifact.sha256, validRes.getOrThrow())
    }

    @Test
    fun mission87CardSwitchesAllFourTabsChecksSafetyAndGeneratesPrototypePng() {
        composeRule.setContent {
            MaterialTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Mission87DigitalHumanCard()
                }
            }
        }
        composeRule.onNodeWithTag("mission87_digital_human_card").assertIsDisplayed()
        composeRule.onNodeWithTag("m87_pick_consent_doc_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("m87_owner_consent_checkbox").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("m87_continuity_status").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("m87_tab_safety").performScrollTo().performClick()
        composeRule.onNodeWithTag("m87_safety_check_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("m87_safety_output").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("m87_tab_3d").performScrollTo().performClick()
        composeRule.onNodeWithTag("m87_quilt_4x2").performScrollTo().performClick()
        composeRule.onNodeWithTag("m87_generate_quilt_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            runCatching { composeRule.onNodeWithTag("m87_quilt_output").fetchSemanticsNode() }.isSuccess
        }
        composeRule.onNodeWithTag("m87_quilt_output").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("m87_tab_status").performScrollTo().performClick()
    }
}
