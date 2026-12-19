package com.example.ui.screens

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.example.data.firestore.FirestoreCharacterDnaProfile
import com.example.ui.CinemaStudioViewModel.CharacterDnaUiState
import com.example.ui.theme.DarkCinematicTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class CharacterDnaStudioScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun characterDnaScreen_unauthenticated_showsGoogleSignInGate() {
        var signInTapped = false

        composeTestRule.setContent {
            DarkCinematicTheme {
                CharacterDnaScreenContent(
                    uiState = CharacterDnaUiState.Unauthenticated,
                    isSignedIn = false,
                    userDisplayLabel = null,
                    activeProjectId = "proj-mayaavi-01",
                    activeProjectTitle = "MAYAAVI",
                    isGenerating = false,
                    isSaving = false,
                    statusMessage = null,
                    errorMessage = null,
                    onBack = {},
                    onGoogleSignIn = { signInTapped = true },
                    onSaveProfile = {},
                    onToggleLock = { _, _ -> },
                    onDeleteProfile = {},
                    onSeedStarters = {},
                    onSynthesizeWithAi = { _, _ -> },
                    onApplyToScene = {},
                    onCopyAnchor = {},
                    onDismissFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("character_dna_auth_gate").assertIsDisplayed()
        composeTestRule.onNodeWithTag("character_dna_google_signin_btn").performClick()
        composeTestRule.waitForIdle()

        assertTrue("Expected Google Sign-In callback to fire", signInTapped)
    }

    @Test
    fun characterDnaScreen_authenticatedEmpty_createsVisualProfileWithPromptAnchor() {
        var savedProfile: FirestoreCharacterDnaProfile? = null

        composeTestRule.setContent {
            DarkCinematicTheme {
                CharacterDnaScreenContent(
                    uiState = CharacterDnaUiState.Ready(emptyList()),
                    isSignedIn = true,
                    userDisplayLabel = "director@bikash.studio",
                    activeProjectId = "proj-mayaavi-01",
                    activeProjectTitle = "MAYAAVI",
                    isGenerating = false,
                    isSaving = false,
                    statusMessage = null,
                    errorMessage = null,
                    onBack = {},
                    onGoogleSignIn = {},
                    onSaveProfile = { savedProfile = it },
                    onToggleLock = { _, _ -> },
                    onDeleteProfile = {},
                    onSeedStarters = {},
                    onSynthesizeWithAi = { _, _ -> },
                    onApplyToScene = {},
                    onCopyAnchor = {},
                    onDismissFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("character_dna_fab_new").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("character_dna_editor_dialog").assertIsDisplayed()

        composeTestRule.onNodeWithTag("character_dna_input_name")
            .performScrollTo()
            .performTextReplacement("DR. AARAV SHARMA")
        composeTestRule.onNodeWithTag("character_dna_input_facial")
            .performScrollTo()
            .performTextReplacement("Sharp jawline, faint left-brow scar, dark amber eyes")
        composeTestRule.onNodeWithTag("character_dna_input_wardrobe")
            .performScrollTo()
            .performTextReplacement("Charcoal Nehru weatherproof field jacket")
        composeTestRule.onNodeWithTag("character_dna_save_dialog_btn").performClick()
        composeTestRule.waitForIdle()

        assertNotNull("Expected saved FirestoreCharacterDnaProfile", savedProfile)
        assertEquals("DR. AARAV SHARMA", savedProfile?.name)
        assertEquals("proj-mayaavi-01", savedProfile?.projectId)
        assertTrue(savedProfile?.identityLocked == true)
        assertTrue(savedProfile?.scenePromptAnchor.orEmpty().contains("DR. AARAV SHARMA"))
        assertTrue(savedProfile?.scenePromptAnchor.orEmpty().contains("Charcoal Nehru weatherproof field jacket"))
    }

    @Test
    fun characterDnaScreen_readyWithProfiles_togglesLockAppliesToSceneAndDeletes() {
        val aarav = FirestoreCharacterDnaProfile(
            id = "dna_aarav_01",
            userId = "uid_alice",
            profileId = "dna_aarav_01",
            projectId = "proj-mayaavi-01",
            name = "DR. AARAV SHARMA",
            role = "Lead Protagonist",
            ageAppearance = "34yo quantum physicist",
            facialFeatures = "Sharp jawline, faint diagonal eyebrow scar",
            signatureWardrobe = "Charcoal Nehru field jacket",
            consistencySeed = 748291L,
            identityLocked = true,
            scenePromptAnchor = "[DNA DR. AARAV SHARMA | Seed #748291] Sharp jawline, charcoal Nehru field jacket",
            styleTags = listOf("IMAX 70mm", "Face Lock")
        )

        var toggledId: String? = null
        var toggledValue: Boolean? = null
        var appliedProfileId: String? = null
        var deletedProfileId: String? = null

        composeTestRule.setContent {
            DarkCinematicTheme {
                CharacterDnaScreenContent(
                    uiState = CharacterDnaUiState.Ready(listOf(aarav)),
                    isSignedIn = true,
                    userDisplayLabel = "director@bikash.studio",
                    activeProjectId = "proj-mayaavi-01",
                    activeProjectTitle = "MAYAAVI",
                    isGenerating = false,
                    isSaving = false,
                    statusMessage = null,
                    errorMessage = null,
                    onBack = {},
                    onGoogleSignIn = {},
                    onSaveProfile = {},
                    onToggleLock = { id, next ->
                        toggledId = id
                        toggledValue = next
                    },
                    onDeleteProfile = { deletedProfileId = it },
                    onSeedStarters = {},
                    onSynthesizeWithAi = { _, _ -> },
                    onApplyToScene = { appliedProfileId = it.resolvedId() },
                    onCopyAnchor = {},
                    onDismissFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("character_dna_list")
            .performScrollToNode(hasTestTag("character_dna_card_dna_aarav_01"))
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("DR. AARAV SHARMA").assertIsDisplayed()

        composeTestRule.onNodeWithTag("character_dna_lock_toggle_dna_aarav_01")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("dna_aarav_01", toggledId)
        assertEquals(false, toggledValue)

        composeTestRule.onNodeWithTag("character_dna_use_in_scene_dna_aarav_01")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("dna_aarav_01", appliedProfileId)

        composeTestRule.onNodeWithTag("character_dna_delete_dna_aarav_01")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("character_dna_delete_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("character_dna_confirm_delete_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("dna_aarav_01", deletedProfileId)
    }
}
