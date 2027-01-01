package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.editor.CinematicLutLibrary
import com.example.editor.CinematicLutPreset
import com.example.editor.LutCategory
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioCardBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.defaultMinSize

/**
 * Full-width Cinematic LUT Studio ModalBottomSheet launched from the KineMaster Pro
 * Color Grading tab or the 9-Track Timeline Editor.
 *
 * Features a live split-screen Before/After comparison monitor, 2-column visual LUT gallery,
 * category & keyword filtering, intensity/contrast/saturation/temperature controls,
 * and one-tap single-clip or full video-track application.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CinematicColorGradingSheet(
    clipTitle: String,
    initialLutIdOrFilter: String?,
    initialIntensity: Float = 1.0f,
    initialContrast: Float = 0f,
    initialSaturation: Float = 0f,
    initialWarmth: Float = 0f,
    showApplyToAllVideo: Boolean = true,
    onDismiss: () -> Unit,
    onApplyToClip: (lut: CinematicLutPreset, intensity: Float, contrast: Float, saturation: Float, warmth: Float) -> Unit,
    onApplyToAllVideo: ((lut: CinematicLutPreset, intensity: Float, contrast: Float, saturation: Float, warmth: Float) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialLut = remember(initialLutIdOrFilter) {
        CinematicLutLibrary.byIdOrFilterName(initialLutIdOrFilter)
    }

    var selectedLut by remember(initialLut.id) { mutableStateOf(initialLut) }
    var intensity by remember(initialIntensity) { mutableFloatStateOf(initialIntensity.coerceIn(0f, 1f)) }
    var contrastDelta by remember(initialContrast) { mutableFloatStateOf(initialContrast.coerceIn(-0.5f, 0.5f)) }
    var saturationDelta by remember(initialSaturation) { mutableFloatStateOf(initialSaturation.coerceIn(-0.5f, 0.5f)) }
    var warmthDelta by remember(initialWarmth) { mutableFloatStateOf(initialWarmth.coerceIn(-0.5f, 0.5f)) }
    var splitCompareRatio by remember { mutableFloatStateOf(0.38f) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(LutCategory.ALL) }

    val filteredLuts = remember(searchQuery, selectedCategory) {
        CinematicLutLibrary.search(searchQuery, selectedCategory)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        dragHandle = null,
        modifier = Modifier.testTag("color_grading_lut_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 720.dp)
                .navigationBarsPadding()
        ) {
            // Top Studio Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianCore)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = CinemaGold.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.ColorLens,
                            contentDescription = null,
                            tint = CinemaGold,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.color_grading_sheet_title),
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Target: $clipTitle • ${selectedLut.lutFileTag}",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("color_grading_sheet_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.color_grading_close_desc),
                        tint = TextSecondary
                    )
                }
            }

            // Live Split-Screen Before/After LUT Preview Monitor
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(126.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianCore)
            ) {
                LutPreviewFrameCanvas(
                    lut = selectedLut,
                    intensity = intensity,
                    contrastDelta = contrastDelta,
                    saturationDelta = saturationDelta,
                    warmthDelta = warmthDelta,
                    splitCompareRatio = splitCompareRatio,
                    modifier = Modifier
                        .matchParentSize()
                        .testTag("color_grading_split_preview_canvas")
                )

                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.color_grading_showing_raw),
                        color = TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.76f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Color(selectedLut.accentHex).copy(alpha = 0.7f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "${selectedLut.shortCode} • ${(intensity * 100).roundToInt()}%",
                        color = Color(selectedLut.accentHex),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // Bottom Split Wipe Slider Overlay
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.52f))
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Split A/B", color = CinemaGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = splitCompareRatio,
                        onValueChange = { splitCompareRatio = it },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonGold,
                            activeTrackColor = NeonGold,
                            inactiveTrackColor = StudioSurfaceVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .testTag("color_grading_split_slider")
                    )
                }
            }

            // Search & Category Filters
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            stringResource(R.string.color_grading_search_placeholder),
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinemaGold,
                        unfocusedBorderColor = StudioCardBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = CinemaGold
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("color_grading_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LutCategory.entries.forEach { cat ->
                        val selected = selectedCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold.copy(alpha = 0.2f),
                                selectedLabelColor = CinemaGold,
                                containerColor = StudioSurfaceVariant,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
            }

            // 2-Column Visual LUT Gallery
            if (filteredLuts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.color_grading_empty_search),
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(filteredLuts, key = { it.id }) { lut ->
                        val isSelected = selectedLut.id == lut.id
                        val accent = Color(lut.accentHex)
                        Surface(
                            color = if (isSelected) accent.copy(alpha = 0.14f) else ObsidianBlack,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) accent else StudioCardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedLut = lut }
                                .testTag("color_grading_sheet_lut_${lut.id}")
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Box {
                                    LutPreviewFrameCanvas(
                                        lut = lut,
                                        intensity = 1.0f,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    if (isSelected) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Selected LUT",
                                            tint = accent,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(16.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = lut.shortCode,
                                        color = accent,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    LutTonalDotsRow(lut = lut)
                                }
                                Text(
                                    text = lut.name,
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = lut.description,
                                    color = TextMuted,
                                    fontSize = 9.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Compact Intensity + Reset Fine-Tune Bar
            Surface(
                color = ObsidianBlack,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        GradeSliderRow(
                            label = stringResource(R.string.color_grading_intensity_label),
                            valueLabel = "${(intensity * 100).roundToInt()}%",
                            value = intensity,
                            valueRange = 0f..1f,
                            accentColor = CinemaGold,
                            tag = "color_grading_sheet_intensity_slider",
                            onValueChange = { intensity = it }
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        GradeSliderRow(
                            label = stringResource(R.string.color_grading_warmth_label),
                            valueLabel = formatSignedPercent(warmthDelta),
                            value = warmthDelta,
                            valueRange = -0.5f..0.5f,
                            accentColor = CyberCyan,
                            tag = "color_grading_sheet_warmth_slider",
                            onValueChange = { warmthDelta = it }
                        )
                    }
                    IconButton(
                        onClick = {
                            selectedLut = CinematicLutLibrary.byIdOrFilterName(CinematicLutLibrary.ID_REC709_NATURAL)
                            intensity = 1.0f
                            contrastDelta = 0f
                            saturationDelta = 0f
                            warmthDelta = 0f
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            Icons.Default.RestartAlt,
                            contentDescription = stringResource(R.string.color_grading_reset_cta),
                            tint = TextSecondary
                        )
                    }
                }
            }

            HorizontalDivider(color = StudioCardBorder)

            // Sticky Bottom Apply Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianCore)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showApplyToAllVideo && onApplyToAllVideo != null) {
                    OutlinedButton(
                        onClick = {
                            onApplyToAllVideo(selectedLut, intensity, contrastDelta, saturationDelta, warmthDelta)
                        },
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonEmerald),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("color_grading_sheet_apply_all_btn")
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.color_grading_apply_all_cta),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Button(
                    onClick = {
                        onApplyToClip(selectedLut, intensity, contrastDelta, saturationDelta, warmthDelta)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = StudioBackground),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .testTag("color_grading_sheet_apply_btn")
                ) {
                    Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.color_grading_apply_clip_cta),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}
