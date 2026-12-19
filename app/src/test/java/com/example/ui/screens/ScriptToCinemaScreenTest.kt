package com.example.ui.screens

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.example.ai.GeneratedCharacterDescription
import com.example.ai.GeneratedCinemaBreakdown
import com.example.ai.GeneratedSceneBreakdownItem
import com.example.ai.GeneratedVisualShotItem
import com.example.data.firestore.FirestoreScriptDraft
import com.example.data.firestore.ScriptActStructure
import com.example.data.firestore.ScriptSceneBeat
import com.example.ui.CinemaStudioViewModel.ScriptBreakdownUiState
import com.example.ui.CinemaStudioViewModel.ScriptGenerationState
import com.example.ui.CinemaStudioViewModel.ScriptToCinemaUiState
import com.example.ui.theme.DarkCinematicTheme
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class ScriptToCinemaScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun scriptToCinema_unauthenticated_displaysBreakdownInputAndGoogleSignInGate() {
        var signInClicked = false

        composeTestRule.setContent {
            DarkCinematicTheme {
                ScriptToCinemaContent(
                    uiState = ScriptToCinemaUiState.Unauthenticated,
                    generationState = ScriptGenerationState.Idle,
                    activeDraft = null,
                    isSignedIn = false,
                    userDisplayLabel = null,
                    activeProjectTitle = "MAYAAVI",
                    statusMessage = null,
                    errorMessage = null,
                    onBack = {},
                    onGoogleSignIn = { signInClicked = true },
                    onGenerateDraft = { _, _, _, _, _, _ -> },
                    onSelectDraft = {},
                    onSaveEditedDraft = {},
                    onUpdateStatus = { _, _ -> },
                    onPromoteToStudio = {},
                    onDeleteDraft = {},
                    onDismissFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("script_breakdown_input_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("script_to_cinema_list")
            .performScrollToNode(hasTestTag("script_to_cinema_auth_gate"))
        composeTestRule.onNodeWithTag("script_to_cinema_auth_gate").assertIsDisplayed()
        composeTestRule.onNodeWithTag("script_to_cinema_google_signin_btn")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertTrue(signInClicked)
    }

    @Test
    fun scriptToCinema_submitsFilmScriptForGeminiBreakdown() {
        var capturedScript = ""
        var capturedRatio = ""

        composeTestRule.setContent {
            DarkCinematicTheme {
                ScriptToCinemaContent(
                    uiState = ScriptToCinemaUiState.Unauthenticated,
                    generationState = ScriptGenerationState.Idle,
                    activeDraft = null,
                    isSignedIn = false,
                    userDisplayLabel = null,
                    activeProjectTitle = "MAYAAVI",
                    statusMessage = null,
                    errorMessage = null,
                    onBack = {},
                    onGoogleSignIn = {},
                    onGenerateDraft = { _, _, _, _, _, _ -> },
                    onSelectDraft = {},
                    onSaveEditedDraft = {},
                    onUpdateStatus = { _, _ -> },
                    onPromoteToStudio = {},
                    onDeleteDraft = {},
                    onDismissFeedback = {},
                    onAnalyzeScript = { script, _, _, ratio ->
                        capturedScript = script
                        capturedRatio = ratio
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("script_breakdown_text_input")
            .performTextReplacement("INT. SPACE ELEVATOR - NIGHT\nRhea recalibrates the tether brake.")
        composeTestRule.onNodeWithTag("script_breakdown_generate_btn")
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(
            "INT. SPACE ELEVATOR - NIGHT\nRhea recalibrates the tether brake.",
            capturedScript
        )
        assertEquals("2.39:1 Anamorphic", capturedRatio)
    }

    @Test
    fun scriptToCinema_breakdownSuccess_switchesScenesCharactersShotsAndSendsToEditor() {
        val sampleBreakdown = GeneratedCinemaBreakdown(
            scriptTitle = "THE MERIDIAN LOCK",
            logline = "A chronometrist fights to stabilize a rift beneath Varanasi.",
            visualTreatment = "IMAX 70mm warm tungsten vs monsoon cyan",
            scenes = listOf(
                GeneratedSceneBreakdownItem(
                    sceneNumber = 1,
                    slugline = "INT. OBSERVATORY - NIGHT",
                    intExt = "INT.",
                    location = "Observatory",
                    timeOfDay = "NIGHT",
                    summary = "Aarav locks the brass meridian.",
                    emotionalTone = "Tense",
                    lightingMood = "High-contrast practical key",
                    propsAndVfx = listOf("Brass Chronometer"),
                    characters = listOf("DR. AARAV"),
                    estimatedDurationSec = 60
                )
            ),
            characters = listOf(
                GeneratedCharacterDescription(
                    name = "DR. AARAV",
                    role = "Protagonist",
                    ageAppearance = "34, weathered posture",
                    visualAppearance = "Sharp gaze, rain-slicked dark hair",
                    wardrobe = "Charcoal linen coat",
                    personalityAndArc = "Obsessed physicist learning to trust",
                    voiceAndDelivery = "Calm urgent baritone",
                    scenesAppearing = listOf(1)
                )
            ),
            shotList = listOf(
                GeneratedVisualShotItem(
                    shotCode = "SC1-A",
                    sceneNumber = 1,
                    shotNumber = 1,
                    shotSize = "Wide Shot",
                    cameraAngle = "Low Angle",
                    cameraMovement = "Dolly Push-In",
                    lensSpec = "28mm Anamorphic T1.5",
                    visualComposition = "Aarav framed under cracked rain-streaked glass dome.",
                    lightingDirection = "Cold cyan rim light + warm pedestal glow",
                    audioAndFoley = "Rain hammering glass dome",
                    editTransition = "CUT TO:",
                    durationSec = 6
                )
            )
        )

        var sentToEditorTitle: String? = null
        var shotSentToVideo: String? = null

        composeTestRule.setContent {
            DarkCinematicTheme {
                ScriptToCinemaContent(
                    uiState = ScriptToCinemaUiState.Unauthenticated,
                    generationState = ScriptGenerationState.Idle,
                    activeDraft = null,
                    isSignedIn = false,
                    userDisplayLabel = null,
                    activeProjectTitle = "MAYAAVI",
                    statusMessage = null,
                    errorMessage = null,
                    onBack = {},
                    onGoogleSignIn = {},
                    onGenerateDraft = { _, _, _, _, _, _ -> },
                    onSelectDraft = {},
                    onSaveEditedDraft = {},
                    onUpdateStatus = { _, _ -> },
                    onPromoteToStudio = {},
                    onDeleteDraft = {},
                    onDismissFeedback = {},
                    breakdownState = ScriptBreakdownUiState.Success(sampleBreakdown),
                    onSendBreakdownToEditor = { sentToEditorTitle = it.scriptTitle },
                    onShootVisualShot = { shot, _ -> shotSentToVideo = shot.shotCode }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("script_to_cinema_list")
            .performScrollToNode(hasTestTag("script_breakdown_results_card"))
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("THE MERIDIAN LOCK").assertIsDisplayed()
        composeTestRule.onNodeWithTag("script_breakdown_scene_card_1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("script_breakdown_tab_characters").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("script_breakdown_character_card_DR. AARAV").assertIsDisplayed()

        composeTestRule.onNodeWithTag("script_breakdown_tab_shots").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("script_breakdown_shot_card_SC1-A").assertIsDisplayed()
        composeTestRule.onNodeWithTag("script_breakdown_shoot_shot_SC1-A")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("SC1-A", shotSentToVideo)

        composeTestRule.onNodeWithTag("script_breakdown_send_editor_btn")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("THE MERIDIAN LOCK", sentToEditorTitle)
    }

    @Test
    fun scriptToCinema_authenticated_entersPromptSelects4ActsAndGeneratesDraft() {
        var capturedPrompt = ""
        var capturedActs = 0
        var capturedDuration = 0

        composeTestRule.setContent {
            DarkCinematicTheme {
                ScriptToCinemaContent(
                    uiState = ScriptToCinemaUiState.Ready(emptyList()),
                    generationState = ScriptGenerationState.Idle,
                    activeDraft = null,
                    isSignedIn = true,
                    userDisplayLabel = "director@bikash.studio",
                    activeProjectTitle = "MAYAAVI: THE ULTRA CINEMA",
                    statusMessage = null,
                    errorMessage = null,
                    onBack = {},
                    onGoogleSignIn = {},
                    onGenerateDraft = { prompt, _, _, _, acts, duration ->
                        capturedPrompt = prompt
                        capturedActs = acts
                        capturedDuration = duration
                    },
                    onSelectDraft = {},
                    onSaveEditedDraft = {},
                    onUpdateStatus = { _, _ -> },
                    onPromoteToStudio = {},
                    onDeleteDraft = {},
                    onDismissFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("script_to_cinema_list")
            .performScrollToNode(hasTestTag("script_to_cinema_composer_card"))
        composeTestRule.onNodeWithTag("script_to_cinema_prompt_input")
            .performScrollTo()
            .performTextReplacement("A quantum clockmaker repairs broken timelines beneath Kashi.")
        composeTestRule.onNodeWithTag("script_to_cinema_acts_4")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("script_to_cinema_generate_btn")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("A quantum clockmaker repairs broken timelines beneath Kashi.", capturedPrompt)
        assertEquals(4, capturedActs)
        assertEquals(120, capturedDuration)
    }

    @Test
    fun scriptToCinema_readyWithDraft_displaysBreakdownAndPromotesOrDeletes() {
        val draft = FirestoreScriptDraft(
            id = "draft_kashi_01",
            userId = "uid_1",
            draftId = "draft_kashi_01",
            projectId = "proj-mayaavi-01",
            title = "CHRONICLES OF KASHI",
            prompt = "A physicist uncovers an ancient temporal portal beneath the ghats.",
            genre = "Science Fiction",
            visualStyle = "Hollywood Nolan IMAX 70mm",
            language = "Hindi + English",
            logline = "When time fractures beneath the ghats, one physicist races to seal the rift.",
            theme = "Memory vs Destiny",
            targetDurationMinutes = 132L,
            actsCount = 2L,
            scenesCount = 2L,
            characterRoster = listOf("DR. AARAV", "INSPECTOR KAVYA"),
            acts = listOf(
                ScriptActStructure(
                    actNumber = 1,
                    actTitle = "ACT I: THE RIFT",
                    summary = "Subterranean anomaly wakes.",
                    scenes = listOf(
                        ScriptSceneBeat(
                            sceneNumber = 1,
                            slugline = "EXT. DASHASHWAMEDH GHAT - DAWN",
                            summary = "Sensors spike as bells echo.",
                            characters = listOf("DR. AARAV"),
                            cameraNote = "IMAX 65mm Steadicam push-in",
                            audioCue = "Low brass pulse",
                            estimatedDurationSec = 75
                        )
                    )
                )
            ),
            status = "Draft",
            updatedAt = Timestamp(Date(System.currentTimeMillis() - 60_000L))
        )

        var promotedDraftId: String? = null
        var deletedDraftId: String? = null

        composeTestRule.setContent {
            DarkCinematicTheme {
                ScriptToCinemaContent(
                    uiState = ScriptToCinemaUiState.Ready(listOf(draft)),
                    generationState = ScriptGenerationState.Success(draft),
                    activeDraft = draft,
                    isSignedIn = true,
                    userDisplayLabel = "director@bikash.studio",
                    activeProjectTitle = "MAYAAVI",
                    statusMessage = "Generated & saved \"CHRONICLES OF KASHI\" to Firestore.",
                    errorMessage = null,
                    onBack = {},
                    onGoogleSignIn = {},
                    onGenerateDraft = { _, _, _, _, _, _ -> },
                    onSelectDraft = {},
                    onSaveEditedDraft = {},
                    onUpdateStatus = { _, _ -> },
                    onPromoteToStudio = { promotedDraftId = it.resolvedId() },
                    onDeleteDraft = { deletedDraftId = it },
                    onDismissFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("script_to_cinema_list")
            .performScrollToNode(hasTestTag("script_to_cinema_active_draft_card"))
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("script_to_cinema_active_draft_card").assertIsDisplayed()
        composeTestRule.onNode(
            hasText("CHRONICLES OF KASHI") and hasAnyAncestor(hasTestTag("script_to_cinema_active_draft_card"))
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("script_to_cinema_promote_btn")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("draft_kashi_01", promotedDraftId)

        composeTestRule.onNodeWithTag("script_to_cinema_list")
            .performScrollToNode(hasTestTag("script_to_cinema_saved_draft_card_draft_kashi_01"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("script_to_cinema_saved_draft_delete_draft_kashi_01")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("script_to_cinema_delete_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("script_to_cinema_confirm_delete_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("draft_kashi_01", deletedDraftId)
    }
}
