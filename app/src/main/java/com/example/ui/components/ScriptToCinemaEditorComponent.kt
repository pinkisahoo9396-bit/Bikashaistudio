package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ShortText
import androidx.compose.material.icons.filled.Subject
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.firestore.FirestoreScriptDraft
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.AdyaNeonOrange
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioCardBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.automirrored.filled.Subject

/**
 * Auto-save sync status for the Script-to-Cinema film script editor backed by Cloud Firestore.
 */
sealed interface ScriptAutoSaveState {
    data object Idle : ScriptAutoSaveState
    data object Pending : ScriptAutoSaveState
    data object Saving : ScriptAutoSaveState
    data class Saved(val savedAtMillis: Long, val draftId: String) : ScriptAutoSaveState
    data class Error(val message: String) : ScriptAutoSaveState
}

/**
 * Reusable 'Script-to-Cinema' Film Script Editor UI component.
 *
 * Features:
 * - Industry-standard text-based screenplay formatting toolbar (Scene Heading, Action, Character,
 *   Parenthetical, Dialogue, Transition, Bold, Italic, Underline, Camera Cue).
 * - Live Fountain/Hollywood syntax highlighting in Write mode + formatted script page Preview mode.
 * - Live script telemetry (Scene count, Cast count, Words, Estimated screen minutes).
 * - Debounced auto-saving directly to Firebase Firestore via [onAutoSaveScript].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScriptToCinemaEditorComponent(
    activeDraft: FirestoreScriptDraft?,
    autoSaveState: ScriptAutoSaveState,
    isSignedIn: Boolean,
    onAutoSaveScript: (draftId: String?, title: String, scriptBody: String) -> Unit,
    modifier: Modifier = Modifier,
    autoSaveDebounceMs: Long = 1500L,
    onPendingEdit: () -> Unit = {}
) {
    val activeDraftKey = activeDraft?.resolvedId().orEmpty()

    var workingDraftId by remember { mutableStateOf(activeDraft?.resolvedId()?.takeIf { it.isNotBlank() }) }
    var scriptTitle by remember { mutableStateOf(activeDraft?.title.orEmpty()) }
    var scriptFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = activeDraft?.scriptBody.orEmpty()
            )
        )
    }
    var hasUserEdited by remember { mutableStateOf(false) }
    var lastPersistedSignature by remember {
        mutableStateOf("${activeDraft?.title.orEmpty()}|${activeDraft?.scriptBody.orEmpty()}")
    }
    var isPreviewMode by remember { mutableStateOf(false) }

    // Hydrate editor cleanly when user switches to a different saved Firestore draft
    LaunchedEffect(activeDraftKey) {
        if (activeDraft != null && activeDraft.resolvedId() != workingDraftId) {
            workingDraftId = activeDraft.resolvedId().takeIf { it.isNotBlank() }
            scriptTitle = activeDraft.title
            scriptFieldValue = TextFieldValue(activeDraft.scriptBody)
            lastPersistedSignature = "${activeDraft.title}|${activeDraft.scriptBody}"
            hasUserEdited = false
        }
    }

    // Keep newly minted draftId in sync after first auto-save completes
    LaunchedEffect(autoSaveState) {
        if (autoSaveState is ScriptAutoSaveState.Saved && autoSaveState.draftId.isNotBlank()) {
            workingDraftId = autoSaveState.draftId
        }
    }

    val currentSignature = "$scriptTitle|${scriptFieldValue.text}"

    // Debounced Firebase Firestore Auto-Save trigger
    LaunchedEffect(currentSignature, hasUserEdited, isSignedIn) {
        if (!isSignedIn || !hasUserEdited) return@LaunchedEffect
        if (scriptTitle.isBlank() && scriptFieldValue.text.isBlank()) return@LaunchedEffect
        if (currentSignature == lastPersistedSignature) return@LaunchedEffect

        onPendingEdit()
        delay(autoSaveDebounceMs.coerceAtLeast(100L))
        lastPersistedSignature = currentSignature
        onAutoSaveScript(
            workingDraftId,
            scriptTitle.trim().ifBlank { "UNTITLED FILM SCRIPT" },
            scriptFieldValue.text
        )
    }

    val metrics = remember(scriptFieldValue.text) {
        ScriptFormattingEngine.analyzeMetrics(scriptFieldValue.text)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianCore),
        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("script_to_cinema_editor_card")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF121824), ObsidianBlack)
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Header + Auto-Save Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.script_editor_heading),
                            color = CyberCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "Fountain / Hollywood Formatting • Auto-Save",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }

                AutoSaveStatusChip(
                    state = autoSaveState,
                    isDirty = hasUserEdited && currentSignature != lastPersistedSignature,
                    onRetry = {
                        lastPersistedSignature = currentSignature
                        onAutoSaveScript(
                            workingDraftId,
                            scriptTitle.trim().ifBlank { "UNTITLED FILM SCRIPT" },
                            scriptFieldValue.text
                        )
                    }
                )
            }

            // 2. Script Title Input
            OutlinedTextField(
                value = scriptTitle,
                onValueChange = { next ->
                    scriptTitle = next
                    hasUserEdited = true
                },
                label = { Text(stringResource(R.string.script_editor_title_label), fontSize = 11.sp) },
                placeholder = {
                    Text(
                        text = "e.g., ECHOES OF VARANASI",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = CharcoalBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedLabelColor = CyberCyan,
                    unfocusedLabelColor = TextSecondary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("script_editor_title_input")
            )

            // 3. Mode Toggle (Write vs Formatted Preview) + Live Telemetry
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EditorModePill(
                        label = stringResource(R.string.script_editor_mode_write),
                        icon = Icons.Default.EditNote,
                        selected = !isPreviewMode,
                        onClick = { isPreviewMode = false },
                        testTag = "script_editor_mode_write"
                    )
                    EditorModePill(
                        label = stringResource(R.string.script_editor_mode_preview),
                        icon = Icons.Default.Preview,
                        selected = isPreviewMode,
                        onClick = { isPreviewMode = true },
                        testTag = "script_editor_mode_preview"
                    )
                }

                Text(
                    text = "${metrics.sceneCount} SC • ${metrics.wordCount} W • ~${metrics.estimatedMinutes}m",
                    color = CinemaGold,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("script_editor_metrics_text")
                )
            }

            // 4. Text-Based Screenplay Formatting Toolbar
            if (!isPreviewMode) {
                ScreenplayFormattingToolbar(
                    onFormatClick = { action ->
                        scriptFieldValue = ScriptFormattingEngine.applyFormat(scriptFieldValue, action)
                        hasUserEdited = true
                    }
                )
            }

            // 5. Editor Canvas or Formatted Hollywood Script Page Preview
            AnimatedContent(
                targetState = isPreviewMode,
                label = "script_editor_view_mode"
            ) { preview ->
                if (!preview) {
                    OutlinedTextField(
                        value = scriptFieldValue,
                        onValueChange = { next ->
                            scriptFieldValue = next
                            hasUserEdited = true
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.script_editor_body_label),
                                fontSize = 11.sp
                            )
                        },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.script_editor_body_placeholder),
                                color = TextMuted,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        },
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = TextPrimary
                        ),
                        visualTransformation = ScriptFormattingEngine.LiveScreenplayVisualTransformation,
                        minLines = 8,
                        maxLines = 18,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CinemaGold,
                            unfocusedBorderColor = CharcoalBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = CinemaGold,
                            unfocusedLabelColor = TextSecondary,
                            focusedContainerColor = StudioBackground,
                            unfocusedContainerColor = StudioBackground
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("script_editor_body_input")
                    )
                } else {
                    FormattedScreenplayPreviewPane(
                        title = scriptTitle.ifBlank { "UNTITLED SCREENPLAY" },
                        scriptText = scriptFieldValue.text
                    )
                }
            }

            HorizontalDivider(color = CharcoalBorder)

            // 6. Footer Actions: Save Now, Load AI Outline (if available), New Blank Script
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        hasUserEdited = true
                        lastPersistedSignature = currentSignature
                        onAutoSaveScript(
                            workingDraftId,
                            scriptTitle.trim().ifBlank { "UNTITLED FILM SCRIPT" },
                            scriptFieldValue.text
                        )
                    },
                    enabled = isSignedIn &&
                        autoSaveState !is ScriptAutoSaveState.Saving &&
                        (scriptTitle.isNotBlank() || scriptFieldValue.text.isNotBlank()),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberCyan,
                        contentColor = StudioBackground,
                        disabledContainerColor = StudioSurfaceVariant,
                        disabledContentColor = TextMuted
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("script_editor_save_now_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.script_editor_save_now),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                if (activeDraft != null && activeDraft.acts.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val imported = ScriptFormattingEngine.formatDraftAsScreenplayText(
                                activeDraft.copy(scriptBody = "")
                            )
                            workingDraftId = activeDraft.resolvedId().takeIf { it.isNotBlank() }
                            if (scriptTitle.isBlank()) scriptTitle = activeDraft.title
                            scriptFieldValue = TextFieldValue(imported)
                            hasUserEdited = true
                        },
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("script_editor_load_outline_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Movie,
                            contentDescription = null,
                            tint = CinemaGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.script_editor_load_outline),
                            color = CinemaGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        workingDraftId = null
                        scriptTitle = ""
                        scriptFieldValue = TextFieldValue("")
                        lastPersistedSignature = "|"
                        hasUserEdited = false
                        isPreviewMode = false
                    },
                    border = BorderStroke(1.dp, CharcoalBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("script_editor_new_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.NoteAdd,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.script_editor_new_script),
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AutoSaveStatusChip(
    state: ScriptAutoSaveState,
    isDirty: Boolean,
    onRetry: () -> Unit
) {
    val (label, accent, icon) = when {
        state is ScriptAutoSaveState.Saving -> Triple(
            "Saving...",
            CyberCyan,
            Icons.Default.CloudUpload
        )
        state is ScriptAutoSaveState.Error -> Triple(
            "Retry Save",
            AdyaElectricRed,
            Icons.Default.CloudOff
        )
        isDirty || state is ScriptAutoSaveState.Pending -> Triple(
            "Pending...",
            CinemaGold,
            Icons.Default.CloudQueue
        )
        state is ScriptAutoSaveState.Saved -> {
            val formatted = remember(state.savedAtMillis) {
                SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(state.savedAtMillis))
            }
            Triple("Saved $formatted", NeonEmerald, Icons.Default.CloudDone)
        }
        else -> Triple("Auto-Save On", TextSecondary, Icons.Default.CloudDone)
    }

    val chipModifier = if (state is ScriptAutoSaveState.Error) {
        Modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onRetry)
            .testTag("script_editor_autosave_status")
    } else {
        Modifier
            .defaultMinSize(minHeight = 36.dp)
            .testTag("script_editor_autosave_status")
    }

    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = chipModifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (state is ScriptAutoSaveState.Saving) {
                CircularProgressIndicator(
                    color = accent,
                    strokeWidth = 1.8.dp,
                    modifier = Modifier.size(13.dp)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                color = accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EditorModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val accent = if (selected) CinemaGold else TextSecondary
    Surface(
        color = if (selected) CinemaGold.copy(alpha = 0.18f) else StudioSurfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) CinemaGold else CharcoalBorder),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                color = accent,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ScreenplayFormattingToolbar(
    onFormatClick: (ScriptFormatAction) -> Unit
) {
    val toolbarItems = remember {
        listOf(
            Triple(ScriptFormatAction.SCENE_HEADING, Icons.Default.Movie, CinemaGold),
            Triple(ScriptFormatAction.ACTION, Icons.AutoMirrored.Filled.Subject, TextPrimary),
            Triple(ScriptFormatAction.CHARACTER, Icons.Default.Person, NeonEmerald),
            Triple(ScriptFormatAction.PARENTHETICAL, Icons.Default.ShortText, TextSecondary),
            Triple(ScriptFormatAction.DIALOGUE, Icons.Default.RecordVoiceOver, CyberCyan),
            Triple(ScriptFormatAction.TRANSITION, Icons.Default.SwapHoriz, CyberCyan),
            Triple(ScriptFormatAction.BOLD, Icons.Default.FormatBold, TextPrimary),
            Triple(ScriptFormatAction.ITALIC, Icons.Default.FormatItalic, TextPrimary),
            Triple(ScriptFormatAction.UNDERLINE, Icons.Default.FormatUnderlined, TextPrimary),
            Triple(ScriptFormatAction.CAMERA_CUE, Icons.Default.Videocam, AdyaNeonOrange)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("script_editor_format_toolbar"),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        toolbarItems.forEach { (action, icon, accent) ->
            Surface(
                color = StudioSurfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, CharcoalBorder),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onFormatClick(action) }
                    .testTag(action.testTag)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = "Format ${action.label}",
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = action.label,
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun FormattedScreenplayPreviewPane(
    title: String,
    scriptText: String
) {
    val parsedLines = remember(scriptText) {
        ScriptFormattingEngine.parseForPreview(scriptText)
    }

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 200.dp)
            .testTag("script_editor_preview_pane")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title.uppercase(),
                color = CinemaGold,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            HorizontalDivider(
                color = CharcoalBorder,
                modifier = Modifier.padding(vertical = 6.dp)
            )

            if (scriptText.isBlank()) {
                Text(
                    text = "Switch to Write mode and use the formatting toolbar to draft your screenplay.",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                )
            } else {
                parsedLines.forEach { line ->
                    when (line.type) {
                        ScreenplayLineType.BLANK -> Spacer(modifier = Modifier.height(6.dp))
                        ScreenplayLineType.SCENE_HEADING -> {
                            Text(
                                text = line.rawText.uppercase(),
                                color = CinemaGold,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            )
                        }
                        ScreenplayLineType.CHARACTER -> {
                            Text(
                                text = line.rawText.uppercase(),
                                color = NeonEmerald,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            )
                        }
                        ScreenplayLineType.PARENTHETICAL -> {
                            Text(
                                text = line.rawText,
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontStyle = FontStyle.Italic,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        ScreenplayLineType.DIALOGUE -> {
                            Text(
                                text = line.styledContent,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 17.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 28.dp)
                            )
                        }
                        ScreenplayLineType.TRANSITION -> {
                            Text(
                                text = line.rawText.uppercase(),
                                color = CyberCyan,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            )
                        }
                        ScreenplayLineType.CAMERA_CUE -> {
                            Surface(
                                color = AdyaNeonOrange.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.5.dp, AdyaNeonOrange.copy(alpha = 0.5f)),
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Text(
                                    text = line.styledContent,
                                    color = AdyaNeonOrange,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        ScreenplayLineType.ACTION -> {
                            Text(
                                text = line.styledContent,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 17.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
