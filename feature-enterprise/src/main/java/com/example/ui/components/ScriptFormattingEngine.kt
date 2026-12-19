package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import com.example.data.firestore.FirestoreScriptDraft
import com.example.ui.theme.AdyaNeonOrange
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Supported text-based screenplay and inline formatting actions for the Script-to-Cinema editor.
 */
enum class ScriptFormatAction(val label: String, val testTag: String) {
    SCENE_HEADING("Scene", "script_format_scene_btn"),
    ACTION("Action", "script_format_action_btn"),
    CHARACTER("Character", "script_format_character_btn"),
    PARENTHETICAL("(Paren)", "script_format_paren_btn"),
    DIALOGUE("Dialogue", "script_format_dialogue_btn"),
    TRANSITION("Transition", "script_format_transition_btn"),
    BOLD("Bold", "script_format_bold_btn"),
    ITALIC("Italic", "script_format_italic_btn"),
    UNDERLINE("Underline", "script_format_underline_btn"),
    CAMERA_CUE("Cam Cue", "script_format_camera_btn")
}

/**
 * Classified screenplay block type for rendering the Hollywood Formatted Preview.
 */
enum class ScreenplayLineType {
    SCENE_HEADING,
    ACTION,
    CHARACTER,
    PARENTHETICAL,
    DIALOGUE,
    TRANSITION,
    CAMERA_CUE,
    BLANK
}

data class ScreenplayPreviewLine(
    val type: ScreenplayLineType,
    val rawText: String,
    val styledContent: AnnotatedString
)

data class ScriptMetrics(
    val sceneCount: Int,
    val characterCount: Int,
    val wordCount: Int,
    val estimatedMinutes: Int
)

object ScriptFormattingEngine {

    private val SCENE_HEADING_REGEX =
        Regex("^(INT\\./EXT\\.|EXT\\./INT\\.|INT\\.|EXT\\.|I/E\\.)\\s*.*$", RegexOption.IGNORE_CASE)

    private val TRANSITION_REGEX =
        Regex("^(FADE IN:|FADE OUT\\.?|FADE OUT:|CUT TO:|SMASH CUT TO:|MATCH CUT TO:|DISSOLVE TO:|IRIS OUT\\.?|TITLE CARD:).*$", RegexOption.IGNORE_CASE)

    private val CAMERA_CUE_REGEX = Regex("^\\[\\[.+]]$", RegexOption.IGNORE_CASE)

    private val CHARACTER_CUE_REGEX = Regex("^[A-Z][A-Z0-9 .'-]{1,32}(\\s*\\([^)]+\\))?$")

    private val INLINE_TOKEN_REGEX = Regex("(\\*\\*[^*]+\\*\\*|\\*[^*]+\\*|_[^_]+_|\\[\\[[^\\]]+]])")

    /**
     * Applies a screenplay block or inline text format to [value], preserving cursor/selection cleanly.
     */
    fun applyFormat(value: TextFieldValue, action: ScriptFormatAction): TextFieldValue {
        val text = value.text
        val start = value.selection.min.coerceIn(0, text.length)
        val end = value.selection.max.coerceIn(0, text.length)
        val selected = text.substring(start, end)

        return when (action) {
            ScriptFormatAction.BOLD -> wrapInline(text, start, end, selected, "**", "**", "emphasis")
            ScriptFormatAction.ITALIC -> wrapInline(text, start, end, selected, "*", "*", "italic")
            ScriptFormatAction.UNDERLINE -> wrapInline(text, start, end, selected, "_", "_", "underlined")
            ScriptFormatAction.CAMERA_CUE -> wrapInline(
                text, start, end, selected,
                "[[CAMERA: ", "]]", "Slow anamorphic push-in"
            )
            ScriptFormatAction.SCENE_HEADING -> insertBlock(
                text = text,
                start = start,
                end = end,
                selected = selected,
                formatter = { content ->
                    val cleaned = content.trim().uppercase()
                    when {
                        cleaned.isEmpty() -> "INT. LOCATION - NIGHT"
                        SCENE_HEADING_REGEX.matches(cleaned) -> cleaned
                        else -> "INT. $cleaned - NIGHT"
                    }
                },
                trailingNewline = "\n\n"
            )
            ScriptFormatAction.ACTION -> insertBlock(
                text = text,
                start = start,
                end = end,
                selected = selected,
                formatter = { content ->
                    content.trim().ifEmpty { "Describe the visual action beat here." }
                },
                trailingNewline = "\n"
            )
            ScriptFormatAction.CHARACTER -> insertBlock(
                text = text,
                start = start,
                end = end,
                selected = selected,
                formatter = { content ->
                    val cue = content.trim().uppercase().ifEmpty { "CHARACTER NAME" }
                    "        $cue"
                },
                trailingNewline = "\n"
            )
            ScriptFormatAction.PARENTHETICAL -> insertBlock(
                text = text,
                start = start,
                end = end,
                selected = selected,
                formatter = { content ->
                    val inner = content.trim().removePrefix("(").removeSuffix(")").ifEmpty { "beat" }
                    "        ($inner)"
                },
                trailingNewline = "\n"
            )
            ScriptFormatAction.DIALOGUE -> insertBlock(
                text = text,
                start = start,
                end = end,
                selected = selected,
                formatter = { content ->
                    val lines = content.trim().ifEmpty { "Spoken dialogue line." }.lines()
                    lines.joinToString("\n") { "    ${it.trim()}" }
                },
                trailingNewline = "\n"
            )
            ScriptFormatAction.TRANSITION -> insertBlock(
                text = text,
                start = start,
                end = end,
                selected = selected,
                formatter = { content ->
                    val tr = content.trim().uppercase()
                    when {
                        tr.isEmpty() -> "CUT TO:"
                        tr.endsWith(":") || tr.endsWith(".") -> tr
                        else -> "$tr:"
                    }
                },
                trailingNewline = "\n\n"
            )
        }
    }

    private fun wrapInline(
        text: String,
        start: Int,
        end: Int,
        selected: String,
        prefix: String,
        suffix: String,
        placeholder: String
    ): TextFieldValue {
        val inner = selected.ifEmpty { placeholder }
        val replacement = "$prefix$inner$suffix"
        val newText = text.substring(0, start) + replacement + text.substring(end)
        val cursorStart = start + prefix.length
        val cursorEnd = cursorStart + inner.length
        return TextFieldValue(
            text = newText,
            selection = if (selected.isEmpty()) TextRange(cursorStart, cursorEnd) else TextRange(cursorEnd + suffix.length)
        )
    }

    private fun insertBlock(
        text: String,
        start: Int,
        end: Int,
        selected: String,
        formatter: (String) -> String,
        trailingNewline: String
    ): TextFieldValue {
        val before = text.substring(0, start)
        val after = text.substring(end)
        val needsLeadingBreak = before.isNotEmpty() && !before.endsWith("\n")
        val prefixBreak = when {
            before.isEmpty() -> ""
            needsLeadingBreak -> "\n\n"
            before.endsWith("\n\n") -> ""
            else -> "\n"
        }
        val formatted = formatter(selected)
        val inserted = "$prefixBreak$formatted$trailingNewline"
        val newText = before + inserted + after
        val newCursor = before.length + inserted.length
        return TextFieldValue(text = newText, selection = TextRange(newCursor))
    }

    /**
     * Computes live screenplay metrics for the editor telemetry bar.
     */
    fun analyzeMetrics(scriptText: String): ScriptMetrics {
        if (scriptText.isBlank()) {
            return ScriptMetrics(sceneCount = 0, characterCount = 0, wordCount = 0, estimatedMinutes = 0)
        }
        var sceneCount = 0
        val characters = linkedSetOf<String>()
        for (rawLine in scriptText.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue
            when {
                SCENE_HEADING_REGEX.matches(trimmed) -> sceneCount++
                TRANSITION_REGEX.matches(trimmed) || CAMERA_CUE_REGEX.matches(trimmed) -> Unit
                CHARACTER_CUE_REGEX.matches(trimmed) && !trimmed.endsWith(":") && !trimmed.startsWith("ACT ") -> {
                    characters.add(trimmed.substringBefore("(").trim())
                }
            }
        }
        val words = scriptText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        val minutes = if (words == 0) 0 else ((words + 179) / 180).coerceAtLeast(1)
        return ScriptMetrics(
            sceneCount = sceneCount,
            characterCount = characters.size,
            wordCount = words,
            estimatedMinutes = minutes
        )
    }

    /**
     * Parses raw Fountain/Hollywood text into classified preview lines with inline styling applied.
     */
    fun parseForPreview(scriptText: String): List<ScreenplayPreviewLine> {
        val result = mutableListOf<ScreenplayPreviewLine>()
        var expectDialogueBlock = false

        for (raw in scriptText.lines()) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                expectDialogueBlock = false
                result.add(ScreenplayPreviewLine(ScreenplayLineType.BLANK, "", AnnotatedString("")))
                continue
            }

            val lineType = when {
                SCENE_HEADING_REGEX.matches(trimmed) -> {
                    expectDialogueBlock = false
                    ScreenplayLineType.SCENE_HEADING
                }
                CAMERA_CUE_REGEX.matches(trimmed) -> {
                    ScreenplayLineType.CAMERA_CUE
                }
                TRANSITION_REGEX.matches(trimmed) -> {
                    expectDialogueBlock = false
                    ScreenplayLineType.TRANSITION
                }
                trimmed.startsWith("(") && trimmed.endsWith(")") && trimmed.length >= 3 -> {
                    expectDialogueBlock = true
                    ScreenplayLineType.PARENTHETICAL
                }
                CHARACTER_CUE_REGEX.matches(trimmed) && !trimmed.endsWith(":") && !trimmed.startsWith("ACT ") -> {
                    expectDialogueBlock = true
                    ScreenplayLineType.CHARACTER
                }
                expectDialogueBlock || raw.startsWith("    ") -> {
                    ScreenplayLineType.DIALOGUE
                }
                else -> {
                    expectDialogueBlock = false
                    ScreenplayLineType.ACTION
                }
            }

            val styled = renderInlineStyledText(trimmed, stripMarkers = true)
            result.add(ScreenplayPreviewLine(lineType, trimmed, styled))
        }
        return result
    }

    /**
     * Converts an AI-generated [FirestoreScriptDraft] outline into editable Hollywood script text.
     */
    fun formatDraftAsScreenplayText(draft: FirestoreScriptDraft): String {
        if (draft.scriptBody.isNotBlank()) return draft.scriptBody
        return buildString {
            appendLine("FADE IN:")
            appendLine()
            if (draft.title.isNotBlank()) {
                appendLine("**${draft.title.uppercase()}**")
                if (draft.logline.isNotBlank()) {
                    appendLine("_${draft.logline}_")
                }
                appendLine()
            }
            draft.acts.forEach { act ->
                appendLine("[[${act.actTitle.uppercase()}]]")
                appendLine()
                act.scenes.forEach { beat ->
                    appendLine(beat.slugline.uppercase().ifBlank { "INT. SCENE ${beat.sceneNumber} - NIGHT" })
                    appendLine()
                    if (beat.summary.isNotBlank()) {
                        appendLine(beat.summary)
                        appendLine()
                    }
                    if (beat.cameraNote.isNotBlank()) {
                        appendLine("[[CAMERA: ${beat.cameraNote}]]")
                    }
                    if (beat.audioCue.isNotBlank()) {
                        appendLine("[[AUDIO: ${beat.audioCue}]]")
                    }
                    val lead = beat.characters.firstOrNull() ?: draft.characterRoster.firstOrNull()
                    if (!lead.isNullOrBlank()) {
                        appendLine()
                        appendLine("        ${lead.uppercase()}")
                        appendLine("        (focused)")
                        appendLine("    Dialogue beat for scene ${beat.sceneNumber}...")
                    }
                    appendLine()
                }
            }
            append("FADE OUT.")
        }
    }

    /**
     * Renders inline markdown emphasis (`**bold**`, `*italic*`, `_underline_`, `[[cue]]`).
     * When [stripMarkers] is false, preserves exact text offsets for live editor `VisualTransformation`.
     */
    fun renderInlineStyledText(
        source: String,
        stripMarkers: Boolean,
        baseColor: Color = TextPrimary
    ): AnnotatedString = buildAnnotatedString {
        var cursor = 0
        for (match in INLINE_TOKEN_REGEX.findAll(source)) {
            val range = match.range
            if (range.first > cursor) {
                append(source.substring(cursor, range.first))
            }
            val token = match.value
            when {
                token.startsWith("**") && token.endsWith("**") && token.length > 4 -> {
                    val inner = token.substring(2, token.length - 2)
                    if (stripMarkers) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor))
                        append(inner)
                        pop()
                    } else {
                        pushStyle(SpanStyle(color = TextMuted))
                        append("**")
                        pop()
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor))
                        append(inner)
                        pop()
                        pushStyle(SpanStyle(color = TextMuted))
                        append("**")
                        pop()
                    }
                }
                token.startsWith("*") && token.endsWith("*") && token.length > 2 -> {
                    val inner = token.substring(1, token.length - 1)
                    if (stripMarkers) {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = baseColor))
                        append(inner)
                        pop()
                    } else {
                        pushStyle(SpanStyle(color = TextMuted))
                        append("*")
                        pop()
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = baseColor))
                        append(inner)
                        pop()
                        pushStyle(SpanStyle(color = TextMuted))
                        append("*")
                        pop()
                    }
                }
                token.startsWith("_") && token.endsWith("_") && token.length > 2 -> {
                    val inner = token.substring(1, token.length - 1)
                    if (stripMarkers) {
                        pushStyle(SpanStyle(textDecoration = TextDecoration.Underline, color = baseColor))
                        append(inner)
                        pop()
                    } else {
                        pushStyle(SpanStyle(color = TextMuted))
                        append("_")
                        pop()
                        pushStyle(SpanStyle(textDecoration = TextDecoration.Underline, color = baseColor))
                        append(inner)
                        pop()
                        pushStyle(SpanStyle(color = TextMuted))
                        append("_")
                        pop()
                    }
                }
                token.startsWith("[[") && token.endsWith("]]") -> {
                    pushStyle(SpanStyle(color = AdyaNeonOrange, fontWeight = FontWeight.SemiBold))
                    append(if (stripMarkers) token.substring(2, token.length - 2) else token)
                    pop()
                }
                else -> append(token)
            }
            cursor = range.last + 1
        }
        if (cursor < source.length) {
            append(source.substring(cursor))
        }
    }

    /**
     * Identity-offset [VisualTransformation] that live-highlights Fountain/Hollywood screenplay syntax
     * inside the Compose text editor without shifting cursor positions.
     */
    val LiveScreenplayVisualTransformation: VisualTransformation = VisualTransformation { input ->
        val raw = input.text
        val highlighted = buildAnnotatedString {
            val lines = raw.split("\n")
            lines.forEachIndexed { index, line ->
                val trimmed = line.trim()
                when {
                    SCENE_HEADING_REGEX.matches(trimmed) -> {
                        pushStyle(SpanStyle(color = CinemaGold, fontWeight = FontWeight.Black))
                        append(line)
                        pop()
                    }
                    CAMERA_CUE_REGEX.matches(trimmed) -> {
                        pushStyle(SpanStyle(color = AdyaNeonOrange, fontWeight = FontWeight.Bold))
                        append(line)
                        pop()
                    }
                    TRANSITION_REGEX.matches(trimmed) -> {
                        pushStyle(SpanStyle(color = CyberCyan, fontWeight = FontWeight.Bold))
                        append(line)
                        pop()
                    }
                    trimmed.startsWith("(") && trimmed.endsWith(")") && trimmed.length >= 3 -> {
                        pushStyle(SpanStyle(color = TextSecondary, fontStyle = FontStyle.Italic))
                        append(line)
                        pop()
                    }
                    CHARACTER_CUE_REGEX.matches(trimmed) && !trimmed.endsWith(":") && !trimmed.startsWith("ACT ") -> {
                        pushStyle(SpanStyle(color = NeonEmerald, fontWeight = FontWeight.Bold))
                        append(line)
                        pop()
                    }
                    else -> {
                        append(renderInlineStyledText(line, stripMarkers = false, baseColor = TextPrimary))
                    }
                }
                if (index < lines.lastIndex) {
                    append("\n")
                }
            }
        }
        TransformedText(highlighted, OffsetMapping.Identity)
    }
}
