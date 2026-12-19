package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.data.firestore.FirestoreScriptDraft
import com.example.data.firestore.ScriptActStructure
import com.example.data.firestore.ScriptSceneBeat
import com.example.ui.theme.DarkCinematicTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScriptToCinemaEditorComponentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun formattingEngine_appliesScreenplayBlocksAndInlineFormatting() {
        val sceneResult = ScriptFormattingEngine.applyFormat(
            TextFieldValue("varanasi ghat", TextRange(0, 13)),
            ScriptFormatAction.SCENE_HEADING
        )
        assertTrue(sceneResult.text.startsWith("INT. VARANASI GHAT - NIGHT"))

        val boldResult = ScriptFormattingEngine.applyFormat(
            TextFieldValue("A quiet storm gathers", TextRange(8, 13)),
            ScriptFormatAction.BOLD
        )
        assertEquals("A quiet **storm** gathers", boldResult.text)

        val italicResult = ScriptFormattingEngine.applyFormat(
            TextFieldValue("whispered line", TextRange(0, 9)),
            ScriptFormatAction.ITALIC
        )
        assertEquals("*whispered* line", italicResult.text)

        val underlineResult = ScriptFormattingEngine.applyFormat(
            TextFieldValue("important prop", TextRange(0, 9)),
            ScriptFormatAction.UNDERLINE
        )
        assertEquals("_important_ prop", underlineResult.text)

        val characterResult = ScriptFormattingEngine.applyFormat(
            TextFieldValue("dr. aarav", TextRange(0, 9)),
            ScriptFormatAction.CHARACTER
        )
        assertTrue(characterResult.text.contains("        DR. AARAV"))

        val parenResult = ScriptFormattingEngine.applyFormat(
            TextFieldValue("softly", TextRange(0, 6)),
            ScriptFormatAction.PARENTHETICAL
        )
        assertTrue(parenResult.text.contains("        (softly)"))

        val dialogueResult = ScriptFormattingEngine.applyFormat(
            TextFieldValue("The timeline is fracturing.", TextRange(0, 27)),
            ScriptFormatAction.DIALOGUE
        )
        assertTrue(dialogueResult.text.contains("    The timeline is fracturing."))

        val transitionResult = ScriptFormattingEngine.applyFormat(
            TextFieldValue("smash cut to", TextRange(0, 12)),
            ScriptFormatAction.TRANSITION
        )
        assertTrue(transitionResult.text.startsWith("SMASH CUT TO:"))

        val cameraResult = ScriptFormattingEngine.applyFormat(
            TextFieldValue("Dolly zoom", TextRange(0, 10)),
            ScriptFormatAction.CAMERA_CUE
        )
        assertEquals("[[CAMERA: Dolly zoom]]", cameraResult.text)
    }

    @Test
    fun formattingEngine_analyzesMetricsAndClassifiesPreviewLines() {
        val script = """
            EXT. VARANASI GHAT - DAWN

            Mist curls over **ancient** steps.
            [[CAMERA: Low 35mm tracking shot]]

                    DR. AARAV
                    (urgent)
                We have twelve minutes before the rift closes.

            CUT TO:

            INT. SUBTERRANEAN VAULT - NIGHT

            Gears spin in silence.
        """.trimIndent()

        val metrics = ScriptFormattingEngine.analyzeMetrics(script)
        assertEquals(2, metrics.sceneCount)
        assertEquals(1, metrics.characterCount)
        assertTrue(metrics.wordCount >= 20)
        assertTrue(metrics.estimatedMinutes >= 1)

        val parsed = ScriptFormattingEngine.parseForPreview(script)
        assertTrue(parsed.any { it.type == ScreenplayLineType.SCENE_HEADING && it.rawText == "EXT. VARANASI GHAT - DAWN" })
        assertTrue(parsed.any { it.type == ScreenplayLineType.CAMERA_CUE })
        assertTrue(parsed.any { it.type == ScreenplayLineType.CHARACTER && it.rawText == "DR. AARAV" })
        assertTrue(parsed.any { it.type == ScreenplayLineType.PARENTHETICAL && it.rawText == "(urgent)" })
        assertTrue(parsed.any { it.type == ScreenplayLineType.DIALOGUE })
        assertTrue(parsed.any { it.type == ScreenplayLineType.TRANSITION && it.rawText == "CUT TO:" })
        // Inline bold markers should be stripped in preview styledContent
        val actionLine = parsed.first { it.type == ScreenplayLineType.ACTION }
        assertEquals("Mist curls over ancient steps.", actionLine.styledContent.text)
    }

    @Test
    fun editorComponent_appliesToolbarFormattingSwitchesPreviewAndAutoSavesDebounced() {
        var autoSaveCalls = 0
        var lastDraftId: String? = "unset"
        var lastTitle = ""
        var lastBody = ""
        var pendingNotified = false
        var autoSaveState by mutableStateOf<ScriptAutoSaveState>(ScriptAutoSaveState.Idle)

        composeTestRule.setContent {
            DarkCinematicTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    ScriptToCinemaEditorComponent(
                        activeDraft = null,
                        autoSaveState = autoSaveState,
                        isSignedIn = true,
                        autoSaveDebounceMs = 150L,
                        onPendingEdit = {
                            pendingNotified = true
                            autoSaveState = ScriptAutoSaveState.Pending
                        },
                        onAutoSaveScript = { draftId, title, body ->
                            autoSaveCalls++
                            lastDraftId = draftId
                            lastTitle = title
                            lastBody = body
                            autoSaveState = ScriptAutoSaveState.Saved(
                                savedAtMillis = System.currentTimeMillis(),
                                draftId = draftId ?: "draft_autosaved_01"
                            )
                        }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Pause auto-advancing the virtual clock during rapid consecutive edits so the 150ms
        // debounce window coalesces them into a single initial auto-save (draftId == null)
        composeTestRule.mainClock.autoAdvance = false
        try {
            // Enter title and apply Scene Heading + Character formatting via toolbar
            composeTestRule.onNodeWithTag("script_editor_title_input")
                .performScrollTo()
                .performTextReplacement("ECHOES OF KASHI")
            composeTestRule.mainClock.advanceTimeByFrame()

            composeTestRule.onNodeWithTag("script_format_scene_btn")
                .performScrollTo()
                .performClick()
            composeTestRule.mainClock.advanceTimeByFrame()

            composeTestRule.onNodeWithTag("script_format_character_btn")
                .performScrollTo()
                .performClick()
            composeTestRule.mainClock.advanceTimeByFrame()

            assertTrue("Expected pending callback to fire", pendingNotified)
            assertEquals("Expected debounce to hold auto-save before 150ms window", 0, autoSaveCalls)

            // Advance clock past debounce window so auto-save triggers automatically
            composeTestRule.mainClock.advanceTimeBy(300L)
            composeTestRule.mainClock.advanceTimeByFrame()
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
        composeTestRule.waitForIdle()

        assertTrue("Expected pending callback to fire", pendingNotified)
        assertTrue("Expected debounced auto-save to fire at least once", autoSaveCalls >= 1)
        assertEquals(null, lastDraftId)
        assertEquals("ECHOES OF KASHI", lastTitle)
        assertTrue(lastBody.contains("INT. LOCATION - NIGHT"))
        assertTrue(lastBody.contains("CHARACTER NAME"))

        // Switch to Formatted Preview mode and confirm Hollywood formatted output
        composeTestRule.onNodeWithTag("script_editor_mode_preview")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("script_editor_preview_pane")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("INT. LOCATION - NIGHT")
            .performScrollTo()
            .assertIsDisplayed()

        // Switch back to Write mode and verify Save Now sends the newly assigned draftId
        composeTestRule.onNodeWithTag("script_editor_mode_write")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("script_editor_save_now_btn")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("draft_autosaved_01", lastDraftId)
    }

    @Test
    fun editorComponent_loadsAiOutlineIntoEditableScreenplayBody() {
        val aiOutlineDraft = FirestoreScriptDraft(
            id = "draft_ai_01",
            draftId = "draft_ai_01",
            title = "CHRONICLES OF KASHI",
            logline = "A quantum archivist races against midnight.",
            acts = listOf(
                ScriptActStructure(
                    actNumber = 1,
                    actTitle = "ACT I: THE RIFT",
                    summary = "Anomaly awakens.",
                    scenes = listOf(
                        ScriptSceneBeat(
                            sceneNumber = 1,
                            slugline = "EXT. DASHASHWAMEDH GHAT - DAWN",
                            summary = "Sensors spike as bells echo across the river.",
                            characters = listOf("DR. AARAV"),
                            cameraNote = "IMAX 65mm push-in",
                            audioCue = "Low brass pulse"
                        )
                    )
                )
            )
        )

        composeTestRule.setContent {
            DarkCinematicTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    ScriptToCinemaEditorComponent(
                        activeDraft = aiOutlineDraft,
                        autoSaveState = ScriptAutoSaveState.Idle,
                        isSignedIn = true,
                        onAutoSaveScript = { _, _, _ -> }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("script_editor_load_outline_btn")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("script_editor_body_input")
            .performScrollTo()
            .assertTextContains("EXT. DASHASHWAMEDH GHAT - DAWN", substring = true)
    }
}
