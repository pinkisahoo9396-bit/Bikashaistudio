package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.GeneratedCharacterDescription
import com.example.ai.GeneratedCinemaBreakdown
import com.example.ai.GeneratedSceneBreakdownItem
import com.example.ai.GeneratedVisualShotItem
import com.example.ui.CinemaStudioViewModel.ScriptBreakdownUiState
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.AdyaNeonOrange
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.StudioCardBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val BREAKDOWN_ASPECT_RATIOS = listOf(
    "2.39:1 Anamorphic",
    "16:9 Cinema",
    "1.85:1 Theatrical"
)

private val BREAKDOWN_VISUAL_STYLES = listOf(
    "Hollywood Nolan IMAX 70mm",
    "Cyber Neo-Noir High-Contrast",
    "Bollywood Grand Theatrical"
)

private const val SAMPLE_FILM_SCRIPT = """INT. SUBTERRANEAN OBSERVATORY - NIGHT

Rain streaks the cracked glass dome overhead. DR. AARAV SEN (34, weathered linen coat, sharp eyes) adjusts a glowing brass chronometer on a marble pedestal.

AARAV
(whispering)
Twelve seconds before the meridian locks.

The steel bulkhead hisses open. INSPECTOR KAVYA RAO (31, dark trench coat, tactical flashlight) steps through the steam.

KAVYA
Step away from the console, Aarav. The entire city grid is spiking.

EXT. VARANASI GHAT PROMENADE - CONTINUOUS

Blue lightning forks across the monsoon river as ancient temple bells resonate in impossible slow motion.

CUT TO:"""

/**
 * Interactive Film Script input card powered by Firebase AI Logic (`gemini-3.8-flash`).
 * Accepts raw screenplay text and generates a Scene Breakdown, Character Descriptions,
 * and Visual Shot List for the Film Editor.
 */
@Composable
fun FilmScriptBreakdownInputCard(
    breakdownState: ScriptBreakdownUiState,
    defaultGenre: String,
    defaultVisualStyle: String,
    onAnalyzeScript: (
        scriptText: String,
        visualStyle: String,
        genre: String,
        aspectRatio: String
    ) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var scriptInput by remember { mutableStateOf("") }
    var selectedAspectRatio by remember { mutableStateOf(BREAKDOWN_ASPECT_RATIOS.first()) }
    var selectedStyle by remember {
        mutableStateOf(
            BREAKDOWN_VISUAL_STYLES.firstOrNull { it == defaultVisualStyle }
                ?: BREAKDOWN_VISUAL_STYLES.first()
        )
    }

    val isLoading = breakdownState is ScriptBreakdownUiState.Loading

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("script_breakdown_input_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = CinemaGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.script_breakdown_title),
                            color = CinemaGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = stringResource(R.string.script_breakdown_subtitle),
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Compact horizontal spec selector strip (Visual Style & Aspect Ratio)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BREAKDOWN_ASPECT_RATIOS.forEach { ratio ->
                    val selected = ratio == selectedAspectRatio
                    Surface(
                        color = if (selected) CyberCyan.copy(alpha = 0.18f) else ObsidianCore,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) CyberCyan else CharcoalBorder
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clickable { selectedAspectRatio = ratio }
                            .testTag("script_breakdown_ratio_${ratio.take(4)}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = ratio,
                                color = if (selected) CyberCyan else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                BREAKDOWN_VISUAL_STYLES.forEach { style ->
                    val selected = style == selectedStyle
                    Surface(
                        color = if (selected) CinemaGold.copy(alpha = 0.18f) else ObsidianCore,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) CinemaGold else CharcoalBorder
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clickable { selectedStyle = style }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = style.substringBefore(" "),
                                color = if (selected) CinemaGold else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = scriptInput,
                onValueChange = { scriptInput = it },
                label = { Text(stringResource(R.string.script_breakdown_input_label), fontSize = 12.sp) },
                placeholder = {
                    Text(
                        text = stringResource(R.string.script_breakdown_input_placeholder),
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                },
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = TextPrimary
                ),
                minLines = 4,
                maxLines = 8,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CinemaGold,
                    unfocusedBorderColor = StudioCardBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedLabelColor = CinemaGold,
                    unfocusedLabelColor = TextSecondary,
                    focusedContainerColor = ObsidianCore,
                    unfocusedContainerColor = ObsidianCore
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("script_breakdown_text_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { scriptInput = SAMPLE_FILM_SCRIPT },
                    enabled = !isLoading,
                    border = BorderStroke(1.dp, CharcoalBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("script_breakdown_load_sample_btn")
                ) {
                    Text(
                        text = stringResource(R.string.script_breakdown_load_sample),
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = {
                        onAnalyzeScript(
                            scriptInput,
                            selectedStyle,
                            defaultGenre,
                            selectedAspectRatio
                        )
                    },
                    enabled = scriptInput.isNotBlank() && !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaGold,
                        contentColor = ObsidianBlack,
                        disabledContainerColor = StudioSurfaceVariant,
                        disabledContentColor = TextMuted
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("script_breakdown_generate_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = ObsidianBlack,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Default.MovieCreation,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = stringResource(R.string.script_breakdown_generate_cta),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isLoading) {
                Surface(
                    color = ObsidianBlack,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("script_breakdown_loading_card")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = CyberCyan,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.script_breakdown_generating),
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (breakdownState is ScriptBreakdownUiState.Error) {
                Surface(
                    color = AdyaElectricRed.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AdyaElectricRed.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("script_breakdown_error_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = AdyaElectricRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = breakdownState.message,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = {
                                    if (scriptInput.isNotBlank()) {
                                        onAnalyzeScript(
                                            scriptInput,
                                            selectedStyle,
                                            defaultGenre,
                                            selectedAspectRatio
                                        )
                                    }
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = CinemaGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.script_breakdown_retry),
                                    color = CinemaGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            TextButton(
                                onClick = onDismissError,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Dismiss", color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tabbed Gemini Script-to-Cinema results workspace displaying:
 * 1. Scene Breakdown,
 * 2. Character Descriptions,
 * 3. Visual Shot List for the Editor,
 * plus one-tap Film Editor / Timeline / AI Video Studio handoffs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CinemaBreakdownResultsCard(
    breakdown: GeneratedCinemaBreakdown,
    onSendToFilmEditor: (GeneratedCinemaBreakdown) -> Unit,
    onOpenTimeline: (GeneratedCinemaBreakdown) -> Unit,
    onShootVisualShot: (GeneratedVisualShotItem, GeneratedSceneBreakdownItem?) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(breakdown) { mutableIntStateOf(0) }
    val totalShotDurationSec = remember(breakdown) {
        breakdown.shotList.sumOf { it.durationSec }.takeIf { it > 0 }
            ?: breakdown.scenes.sumOf { it.estimatedDurationSec }
    }

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("script_breakdown_results_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Production summary banner
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = breakdown.scriptTitle,
                        color = CinemaGold,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = NeonEmerald.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "${totalShotDurationSec}s CUT",
                            color = NeonEmerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                if (breakdown.logline.isNotBlank()) {
                    Text(
                        text = breakdown.logline,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
                if (breakdown.visualTreatment.isNotBlank()) {
                    Text(
                        text = "DP Look: ${breakdown.visualTreatment}",
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // 3-Tab Switcher (Scenes / Characters / Visual Shot List)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BreakdownTabButton(
                    label = "${stringResource(R.string.script_breakdown_tab_scenes)} (${breakdown.scenes.size})",
                    icon = Icons.Default.Theaters,
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("script_breakdown_tab_scenes")
                )
                BreakdownTabButton(
                    label = "${stringResource(R.string.script_breakdown_tab_characters)} (${breakdown.characters.size})",
                    icon = Icons.Default.Person,
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("script_breakdown_tab_characters")
                )
                BreakdownTabButton(
                    label = "${stringResource(R.string.script_breakdown_tab_shots)} (${breakdown.shotList.size})",
                    icon = Icons.Default.CameraAlt,
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("script_breakdown_tab_shots")
                )
            }

            HorizontalDivider(color = CharcoalBorder)

            when (selectedTab) {
                0 -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("script_breakdown_scenes_panel")
                    ) {
                        breakdown.scenes.forEach { scene ->
                            SceneBreakdownItemCard(scene = scene)
                        }
                    }
                }
                1 -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("script_breakdown_characters_panel")
                    ) {
                        if (breakdown.characters.isEmpty()) {
                            Text(
                                text = "No named speaking characters detected in this script excerpt.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        } else {
                            breakdown.characters.forEach { character ->
                                CharacterDescriptionItemCard(character = character)
                            }
                        }
                    }
                }
                else -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("script_breakdown_shots_panel")
                    ) {
                        breakdown.shotList.forEach { shot ->
                            val parentScene = breakdown.scenes.firstOrNull {
                                it.sceneNumber == shot.sceneNumber
                            }
                            VisualShotItemCard(
                                shot = shot,
                                onShootShot = { onShootVisualShot(shot, parentScene) }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = CharcoalBorder)

            // Editor Handoff Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onSendToFilmEditor(breakdown) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberCyan,
                        contentColor = ObsidianBlack
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("script_breakdown_send_editor_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.MovieCreation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.script_breakdown_send_editor),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = { onOpenTimeline(breakdown) },
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("script_breakdown_open_timeline_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ViewTimeline,
                        contentDescription = null,
                        tint = CinemaGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.script_breakdown_open_timeline),
                        color = CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BreakdownTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) CyberCyan.copy(alpha = 0.2f) else ObsidianCore,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) CyberCyan else CharcoalBorder),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) CyberCyan else TextSecondary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                color = if (selected) CyberCyan else TextSecondary,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SceneBreakdownItemCard(scene: GeneratedSceneBreakdownItem) {
    Surface(
        color = ObsidianCore,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("script_breakdown_scene_card_${scene.sceneNumber}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BreakdownPill("SC ${scene.sceneNumber}", CinemaGold)
                    Text(
                        text = scene.slugline,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BreakdownPill("${scene.estimatedDurationSec}s", CyberCyan)
            }

            if (scene.summary.isNotBlank()) {
                Text(
                    text = scene.summary,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BreakdownPill("Tone: ${scene.emotionalTone}", AdyaNeonOrange)
                BreakdownPill("Light: ${scene.lightingMood}", CyberCyan)
                scene.characters.forEach { cast ->
                    BreakdownPill(cast, NeonEmerald)
                }
                scene.propsAndVfx.take(4).forEach { prop ->
                    BreakdownPill("Prop/VFX: $prop", TextSecondary)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CharacterDescriptionItemCard(character: GeneratedCharacterDescription) {
    Surface(
        color = ObsidianCore,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("script_breakdown_character_card_${character.name}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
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
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(CinemaGold.copy(alpha = 0.18f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = character.name.take(1).uppercase(),
                            color = CinemaGold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Column {
                        Text(
                            text = character.name,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = buildString {
                                append(character.role)
                                if (character.ageAppearance.isNotBlank()) {
                                    append(" • ")
                                    append(character.ageAppearance)
                                }
                            },
                            color = CinemaGold,
                            fontSize = 11.sp
                        )
                    }
                }
                if (character.scenesAppearing.isNotEmpty()) {
                    BreakdownPill(
                        "SC ${character.scenesAppearing.joinToString(",")}",
                        CyberCyan
                    )
                }
            }

            if (character.visualAppearance.isNotBlank()) {
                CharacterDetailLine("Visual Continuity", character.visualAppearance)
            }
            if (character.wardrobe.isNotBlank()) {
                CharacterDetailLine("Wardrobe", character.wardrobe)
            }
            if (character.personalityAndArc.isNotBlank()) {
                CharacterDetailLine("Arc & Motivation", character.personalityAndArc)
            }
            if (character.voiceAndDelivery.isNotBlank()) {
                CharacterDetailLine("Voice & Delivery", character.voiceAndDelivery)
            }
        }
    }
}

@Composable
private fun CharacterDetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label.uppercase(),
            color = TextMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
        Text(
            text = value,
            color = TextSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VisualShotItemCard(
    shot: GeneratedVisualShotItem,
    onShootShot: () -> Unit
) {
    Surface(
        color = ObsidianCore,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("script_breakdown_shot_card_${shot.shotCode}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BreakdownPill(shot.shotCode, CinemaGold)
                    BreakdownPill("SC ${shot.sceneNumber} • #${shot.shotNumber}", CyberCyan)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BreakdownPill(shot.editTransition, AdyaNeonOrange)
                    BreakdownPill("${shot.durationSec}s", NeonEmerald)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BreakdownPill(shot.shotSize, TextPrimary)
                BreakdownPill(shot.cameraAngle, TextSecondary)
                BreakdownPill(shot.cameraMovement, CyberCyan)
                BreakdownPill(shot.lensSpec, CinemaGold)
            }

            if (shot.visualComposition.isNotBlank()) {
                Text(
                    text = shot.visualComposition,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
            if (shot.lightingDirection.isNotBlank()) {
                Text(
                    text = "Lighting: ${shot.lightingDirection}",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            if (shot.audioAndFoley.isNotBlank()) {
                Text(
                    text = "Audio/Foley: ${shot.audioAndFoley}",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }

            OutlinedButton(
                onClick = onShootShot,
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.65f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("script_breakdown_shoot_shot_${shot.shotCode}")
            ) {
                Icon(
                    imageVector = Icons.Default.Videocam,
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${stringResource(R.string.script_breakdown_shoot_shot)} (${shot.shotCode})",
                    color = CyberCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun BreakdownPill(text: String, accent: Color) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(5.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
