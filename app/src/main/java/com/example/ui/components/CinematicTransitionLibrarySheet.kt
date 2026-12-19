package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.editor.CinematicTransitionLibrary
import com.example.editor.CinematicTransitionPreset
import com.example.editor.TransitionCategory
import com.example.editor.TransitionEasing
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.KineRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioCardBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToLong

/**
 * Interactive Modal Bottom Sheet presenting the 14-preset Custom Cinematic Transitions Library
 * with a live looping A -> B Canvas preview monitor, category filters, search, duration slider,
 * easing curve controls, and single-seam or film-wide apply actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CinematicTransitionLibrarySheet(
    outgoingClipTitle: String,
    incomingClipTitle: String,
    outgoingFilterName: String? = null,
    incomingFilterName: String? = null,
    initialTransitionId: String,
    initialDurationMs: Long = 800L,
    initialEasing: TransitionEasing = TransitionEasing.EASE_IN_OUT,
    showApplyToAllAction: Boolean = true,
    onDismiss: () -> Unit,
    onApplyTransition: (transitionId: String, durationMs: Long, easing: TransitionEasing) -> Unit,
    onApplyToAllClips: ((transitionId: String, durationMs: Long, easing: TransitionEasing) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCategory by remember { mutableStateOf(TransitionCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedPreset by remember(initialTransitionId) {
        mutableStateOf(CinematicTransitionLibrary.byId(initialTransitionId))
    }
    var durationMs by remember(initialDurationMs) {
        mutableLongStateOf(CinematicTransitionLibrary.clampDuration(initialDurationMs))
    }
    var selectedEasing by remember(initialEasing) { mutableStateOf(initialEasing) }
    var isPreviewAutoPlaying by remember { mutableStateOf(true) }
    var manualScrubProgress by remember { mutableFloatStateOf(0.45f) }

    val filteredPresets = remember(searchQuery, selectedCategory) {
        CinematicTransitionLibrary.search(searchQuery, selectedCategory)
    }

    // Live looping transition driver matching selected duration
    val infiniteTransition = rememberInfiniteTransition(label = "transition_preview_loop")
    val animatedRawProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = durationMs.toInt().coerceIn(300, 2500),
                delayMillis = 350,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "transition_raw_progress"
    )

    val effectiveRawProgress = if (isPreviewAutoPlaying) animatedRawProgress else manualScrubProgress
    val easedProgress = remember(effectiveRawProgress, selectedEasing) {
        selectedEasing.apply(effectiveRawProgress)
    }

    val outgoingColors = remember(outgoingFilterName) { filterPaletteForClip(outgoingFilterName, 0) }
    val incomingColors = remember(incomingFilterName) { filterPaletteForClip(incomingFilterName, 1) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        modifier = Modifier.testTag("cinematic_transitions_library_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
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
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.linearGradient(listOf(CinemaGold, KineRed))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = StudioBackground,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.transitions_library_title),
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$outgoingClipTitle  →  $incomingClipTitle",
                            color = CinemaGold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("transitions_library_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.transitions_library_close_desc),
                        tint = TextSecondary
                    )
                }
            }

            // Live A -> B Transition Preview Stage
            Surface(
                color = ObsidianBlack,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(selectedPreset.accentColorHex).copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .testTag("transitions_live_preview_stage")
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    CinematicTransitionPreviewCanvas(
                        style = selectedPreset.style,
                        progress = easedProgress,
                        outgoingColors = outgoingColors,
                        incomingColors = incomingColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                    )

                    // Clip A / B overlay labels
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "A: ${outgoingClipTitle.take(16)}",
                                color = TextPrimary,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = Color(selectedPreset.accentColorHex).copy(alpha = 0.22f),
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(0.5.dp, Color(selectedPreset.accentColorHex))
                        ) {
                            Text(
                                text = "${selectedPreset.name} • ${String.format("%.1fs", durationMs / 1000f)}",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "B: ${incomingClipTitle.take(16)}",
                                color = CyberCyan,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Play/Pause + Scrub Control Overlay
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(CinemaGold)
                                .clickable { isPreviewAutoPlaying = !isPreviewAutoPlaying }
                                .testTag("transitions_preview_play_pause"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPreviewAutoPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPreviewAutoPlaying) "Pause preview" else "Play preview",
                                tint = StudioBackground,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Slider(
                            value = effectiveRawProgress,
                            onValueChange = {
                                isPreviewAutoPlaying = false
                                manualScrubProgress = it
                            },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = CinemaGold,
                                activeTrackColor = Color(selectedPreset.accentColorHex),
                                inactiveTrackColor = StudioCardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(24.dp)
                        )
                        Text(
                            text = "${(effectiveRawProgress * 100).toInt()}%",
                            color = TextPrimary,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Search + Category Filter Row
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.transitions_search_placeholder),
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = CinemaGold,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = TextPrimary),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CinemaGold,
                    unfocusedBorderColor = StudioCardBorder,
                    focusedContainerColor = ObsidianBlack,
                    unfocusedContainerColor = ObsidianBlack
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transitions_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TransitionCategory.entries.forEach { category ->
                    val isSelected = selectedCategory == category
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = category },
                        label = {
                            Text(
                                text = category.label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaGold.copy(alpha = 0.22f),
                            selectedLabelColor = CinemaGold,
                            containerColor = StudioSurfaceVariant,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = StudioCardBorder,
                            selectedBorderColor = CinemaGold
                        ),
                        modifier = Modifier.testTag("transition_category_${category.name.lowercase()}")
                    )
                }
            }

            // 2-Column Transition Preset Grid
            if (filteredPresets.isEmpty()) {
                Surface(
                    color = ObsidianBlack,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.transitions_empty_title),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        TextButton(onClick = {
                            searchQuery = ""
                            selectedCategory = TransitionCategory.ALL
                        }) {
                            Text(stringResource(R.string.transitions_reset_filters), color = CinemaGold, fontSize = 11.sp)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 215.dp)
                        .testTag("transitions_preset_grid")
                ) {
                    items(filteredPresets, key = { it.id }) { preset ->
                        TransitionPresetCard(
                            preset = preset,
                            isSelected = preset.id == selectedPreset.id,
                            onClick = {
                                selectedPreset = preset
                                durationMs = preset.defaultDurationMs
                                selectedEasing = preset.defaultEasing
                                isPreviewAutoPlaying = true
                            }
                        )
                    }
                }
            }

            // Duration & Easing Fine-Tuning Strip
            Surface(
                color = ObsidianBlack,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.transitions_duration_label),
                            color = TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format("%.1fs", durationMs / 1000f),
                            color = CinemaGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Slider(
                        value = durationMs.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 100f).roundToLong() * 100L)
                            durationMs = CinematicTransitionLibrary.clampDuration(snapped)
                        },
                        valueRange = CinematicTransitionLibrary.MIN_DURATION_MS.toFloat()..CinematicTransitionLibrary.MAX_DURATION_MS.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = CinemaGold,
                            activeTrackColor = CinemaGold,
                            inactiveTrackColor = StudioCardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .testTag("transitions_duration_slider")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.transitions_easing_label),
                            color = TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        TransitionEasing.entries.forEach { easing ->
                            val active = selectedEasing == easing
                            Surface(
                                color = if (active) CyberCyan.copy(alpha = 0.2f) else StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (active) CyberCyan else StudioCardBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { selectedEasing = easing }
                                    .testTag("transition_easing_${easing.name.lowercase()}")
                            ) {
                                Text(
                                    text = easing.label,
                                    color = if (active) CyberCyan else TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showApplyToAllAction && onApplyToAllClips != null) {
                    OutlinedButton(
                        onClick = { onApplyToAllClips(selectedPreset.id, durationMs, selectedEasing) },
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCyan),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("transitions_apply_all_button")
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.transitions_apply_all_cta),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Button(
                    onClick = { onApplyTransition(selectedPreset.id, durationMs, selectedEasing) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaGold,
                        contentColor = StudioBackground
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .testTag("transitions_apply_seam_button")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.transitions_apply_seam_cta),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TransitionPresetCard(
    preset: CinematicTransitionPreset,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(preset.accentColorHex)
    Surface(
        color = if (isSelected) accent.copy(alpha = 0.16f) else ObsidianBlack,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) CinemaGold else StudioCardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("transition_preset_card_${preset.id}")
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TransitionMiniGlyphCanvas(
                style = preset.style,
                accentColor = accent,
                modifier = Modifier
                    .size(width = 44.dp, height = 34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(0.75.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = preset.name,
                        color = if (isSelected) CinemaGold else TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Text(
                    text = preset.description,
                    color = TextSecondary,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Text(
                            text = preset.shortBadge,
                            color = accent,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = String.format("%.1fs", preset.defaultDurationMs / 1000f),
                        color = TextMuted,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
