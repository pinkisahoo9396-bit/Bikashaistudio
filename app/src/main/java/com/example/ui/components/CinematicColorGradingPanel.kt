package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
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
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * Real-time cinema Canvas preview visualizing a LUT's 3-stop tonal signature
 * (highlights, midtones, shadows), contrast depth, atmospheric flare, and vignette.
 *
 * When [splitCompareRatio] is in (0f, 1f), the left portion renders neutral Rec.709 Raw
 * and the right portion renders the live graded LUT look with a cinema wipe divider.
 */
@Composable
fun LutPreviewFrameCanvas(
    lut: CinematicLutPreset,
    intensity: Float = 1.0f,
    contrastDelta: Float = 0f,
    saturationDelta: Float = 0f,
    warmthDelta: Float = 0f,
    sensorTilt: Float = 0f,
    playheadPhase: Float = 0f,
    splitCompareRatio: Float? = null,
    showRawOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    val neutral = remember { CinematicLutLibrary.byIdOrFilterName(CinematicLutLibrary.ID_REC709_NATURAL) }
    val gradedPalette = remember(lut.id, intensity, warmthDelta) {
        CinematicLutLibrary.computeBlendedPreviewPalette(lut, intensity, warmthDelta).map { Color(it) }
    }
    val rawPalette = remember(neutral.id) {
        listOf(Color(neutral.highlightHex), Color(neutral.midtoneHex), Color(neutral.shadowHex))
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        if (showRawOnly) {
            drawCinemaSceneWithPalette(
                palette = rawPalette,
                vignette = neutral.vignette,
                contrastBoost = 0f,
                satDelta = 0f,
                sensorTilt = sensorTilt,
                phase = playheadPhase
            )
            return@Canvas
        }

        if (splitCompareRatio != null && splitCompareRatio in 0.02f..0.98f) {
            val splitX = w * splitCompareRatio
            // Left: Raw Rec.709
            clipRect(left = 0f, top = 0f, right = splitX, bottom = h) {
                drawCinemaSceneWithPalette(
                    palette = rawPalette,
                    vignette = neutral.vignette,
                    contrastBoost = 0f,
                    satDelta = 0f,
                    sensorTilt = sensorTilt,
                    phase = playheadPhase
                )
            }
            // Right: Active Graded LUT
            clipRect(left = splitX, top = 0f, right = w, bottom = h) {
                drawCinemaSceneWithPalette(
                    palette = gradedPalette,
                    vignette = (lut.vignette * intensity).coerceIn(0f, 0.7f),
                    contrastBoost = contrastDelta,
                    satDelta = saturationDelta,
                    sensorTilt = sensorTilt,
                    phase = playheadPhase
                )
            }
            // Gold wipe divider
            drawLine(
                color = NeonGold,
                start = Offset(splitX, 0f),
                end = Offset(splitX, h),
                strokeWidth = 2.dp.toPx()
            )
            drawCircle(
                color = NeonGold,
                radius = 4.dp.toPx(),
                center = Offset(splitX, h * 0.5f)
            )
        } else {
            drawCinemaSceneWithPalette(
                palette = gradedPalette,
                vignette = (lut.vignette * intensity).coerceIn(0f, 0.7f),
                contrastBoost = contrastDelta,
                satDelta = saturationDelta,
                sensorTilt = sensorTilt,
                phase = playheadPhase
            )
        }
    }
}

private fun DrawScope.drawCinemaSceneWithPalette(
    palette: List<Color>,
    vignette: Float,
    contrastBoost: Float,
    satDelta: Float,
    sensorTilt: Float,
    phase: Float
) {
    val w = size.width
    val h = size.height
    val highlight = palette.getOrElse(0) { Color(0xFFE2E8F0) }
    val midtone = palette.getOrElse(1) { Color(0xFF2563EB) }
    val shadow = palette.getOrElse(2) { Color(0xFF0F172A) }

    // Sky / atmosphere tonal gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(shadow, midtone, highlight.copy(alpha = 0.85f)),
            startY = 0f,
            endY = h * 0.72f
        )
    )

    // Key light bloom / sun halo
    val sunCenter = Offset(w * (0.68f + (sensorTilt * 0.008f).coerceIn(-0.12f, 0.12f)), h * 0.36f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                highlight.copy(alpha = (0.9f + satDelta * 0.2f).coerceIn(0.4f, 1f)),
                midtone.copy(alpha = 0.35f),
                Color.Transparent
            ),
            center = sunCenter,
            radius = w * 0.48f
        ),
        center = sunCenter,
        radius = w * 0.48f
    )

    // Distant cinema mountain / city skyline silhouette
    val horizonY = h * 0.66f
    val ridgePath = Path().apply {
        moveTo(0f, h)
        lineTo(0f, horizonY)
        lineTo(w * 0.22f, h * 0.48f)
        lineTo(w * 0.44f, h * 0.60f)
        lineTo(w * 0.66f, h * 0.44f)
        lineTo(w * 0.86f, h * 0.56f)
        lineTo(w, h * 0.50f)
        lineTo(w, h)
        close()
    }
    drawPath(
        path = ridgePath,
        brush = Brush.verticalGradient(
            colors = listOf(midtone.copy(alpha = 0.72f), shadow),
            startY = h * 0.44f,
            endY = h
        )
    )

    // Foreground floor reflection
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(shadow.copy(alpha = 0.92f), Color.Black.copy(alpha = (0.72f + contrastBoost * 0.35f).coerceIn(0.35f, 0.96f))),
            startY = horizonY,
            endY = h
        ),
        topLeft = Offset(0f, horizonY),
        size = size.copy(height = h - horizonY)
    )

    // Subtle horizontal anamorphic streak
    val streakY = h * 0.36f
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, highlight.copy(alpha = 0.36f), Color.Transparent)
        ),
        start = Offset(w * 0.12f, streakY),
        end = Offset(w * 0.92f, streakY),
        strokeWidth = 1.5.dp.toPx()
    )

    // Subtle moving cinema scan shimmer when playhead advances
    if (phase > 0f) {
        val scanX = (phase % 1f) * w
        drawLine(
            color = Color.White.copy(alpha = 0.06f),
            start = Offset(scanX, 0f),
            end = Offset(scanX, h),
            strokeWidth = 2f
        )
    }

    // Optical edge vignette
    val effectiveVignette = (vignette + contrastBoost * 0.2f).coerceIn(0.04f, 0.78f)
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = effectiveVignette)),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = maxOf(w, h) * 0.72f
        )
    )
}

/**
 * Compact 3-stop tonal swatch indicator (Shadow / Midtone / Highlight) displayed on LUT cards.
 */
@Composable
fun LutTonalDotsRow(
    lut: CinematicLutPreset,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(lut.shadowHex, lut.midtoneHex, lut.highlightHex).forEach { hex ->
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(0.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
            )
        }
    }
}

/**
 * Embedded 'Color Grading' tab inside the KineMaster Pro Clip Inspector.
 * Provides instant cinematic LUT selection, category filtering, live intensity & grading sliders,
 * Before/After raw compare toggle, and track-wide apply.
 */
@Composable
fun ColorGradingTabContent(
    activeLutIdOrFilter: String?,
    intensity: Float,
    contrastDelta: Float,
    saturationDelta: Float,
    warmthDelta: Float,
    isComparingRaw: Boolean,
    onToggleCompareRaw: () -> Unit,
    onSelectLut: (CinematicLutPreset) -> Unit,
    onUpdateGrade: (lutId: String, intensity: Float, contrast: Float, saturation: Float, warmth: Float) -> Unit,
    onApplyToAllVideo: (lutId: String, intensity: Float, contrast: Float, saturation: Float, warmth: Float) -> Unit,
    onResetGrade: () -> Unit,
    onOpenFullLutStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeLut = remember(activeLutIdOrFilter) {
        CinematicLutLibrary.byIdOrFilterName(activeLutIdOrFilter)
    }
    var selectedCategory by remember { mutableStateOf(LutCategory.ALL) }
    val filteredLuts = remember(selectedCategory) {
        CinematicLutLibrary.byCategory(selectedCategory)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("color_grading_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Active LUT Status Card
        Surface(
            color = ObsidianBlack,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(activeLut.accentHex).copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LutPreviewFrameCanvas(
                    lut = activeLut,
                    intensity = intensity,
                    contrastDelta = contrastDelta,
                    saturationDelta = saturationDelta,
                    warmthDelta = warmthDelta,
                    showRawOnly = isComparingRaw,
                    modifier = Modifier
                        .size(width = 56.dp, height = 38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, Color(activeLut.accentHex), RoundedCornerShape(6.dp))
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeLut.name,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${activeLut.shortCode} • ${(intensity * 100).roundToInt()}% LUT",
                        color = Color(activeLut.accentHex),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    LutTonalDotsRow(lut = activeLut)
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = if (isComparingRaw) CinemaGold else StudioSurfaceVariant,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .clickable { onToggleCompareRaw() }
                            .testTag("color_grading_compare_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Default.Compare,
                                contentDescription = stringResource(R.string.color_grading_compare_original),
                                tint = if (isComparingRaw) StudioBackground else TextPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isComparingRaw) "RAW" else "A/B",
                                color = if (isComparingRaw) StudioBackground else TextPrimary,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Surface(
                        color = CyberCyan.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.8.dp, CyberCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clickable { onOpenFullLutStudio() }
                            .testTag("color_grading_open_full_studio_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Default.OpenInFull, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(11.dp))
                            Text("Studio", color = CyberCyan, fontSize = 8.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }

        // Category Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LutCategory.entries.forEach { cat ->
                val selected = selectedCategory == cat
                FilterChip(
                    selected = selected,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.label, fontSize = 9.sp, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CinemaGold.copy(alpha = 0.22f),
                        selectedLabelColor = CinemaGold,
                        containerColor = StudioSurfaceVariant,
                        labelColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("color_grading_cat_${cat.name.lowercase()}")
                )
            }
        }

        // Visual Cinematic LUT Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filteredLuts.forEach { lut ->
                val isSelected = activeLut.id == lut.id
                val accent = Color(lut.accentHex)
                Surface(
                    color = if (isSelected) accent.copy(alpha = 0.16f) else ObsidianCore,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accent else StudioCardBorder
                    ),
                    modifier = Modifier
                        .width(96.dp)
                        .clickable { onSelectLut(lut) }
                        .testTag("color_grading_lut_${lut.id}")
                ) {
                    Column(modifier = Modifier.padding(5.dp)) {
                        LutPreviewFrameCanvas(
                            lut = lut,
                            intensity = 1.0f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lut.shortCode,
                                color = if (isSelected) accent else TextPrimary,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            LutTonalDotsRow(lut = lut)
                        }
                        Text(
                            text = lut.name,
                            color = TextMuted,
                            fontSize = 8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // LUT Intensity & Fine-Tune Sliders
        Surface(
            color = ObsidianCore,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                GradeSliderRow(
                    label = stringResource(R.string.color_grading_intensity_label),
                    valueLabel = "${(intensity * 100).roundToInt()}%",
                    value = intensity,
                    valueRange = 0f..1f,
                    accentColor = CinemaGold,
                    tag = "color_grading_intensity_slider",
                    onValueChange = { newVal ->
                        onUpdateGrade(activeLut.id, newVal, contrastDelta, saturationDelta, warmthDelta)
                    }
                )
                GradeSliderRow(
                    label = stringResource(R.string.color_grading_contrast_label),
                    valueLabel = formatSignedPercent(contrastDelta),
                    value = contrastDelta,
                    valueRange = -0.5f..0.5f,
                    accentColor = CyberCyan,
                    tag = "color_grading_contrast_slider",
                    onValueChange = { newVal ->
                        onUpdateGrade(activeLut.id, intensity, newVal, saturationDelta, warmthDelta)
                    }
                )
                GradeSliderRow(
                    label = stringResource(R.string.color_grading_saturation_label),
                    valueLabel = formatSignedPercent(saturationDelta),
                    value = saturationDelta,
                    valueRange = -0.5f..0.5f,
                    accentColor = NeonEmerald,
                    tag = "color_grading_saturation_slider",
                    onValueChange = { newVal ->
                        onUpdateGrade(activeLut.id, intensity, contrastDelta, newVal, warmthDelta)
                    }
                )
                GradeSliderRow(
                    label = stringResource(R.string.color_grading_warmth_label),
                    valueLabel = formatSignedPercent(warmthDelta),
                    value = warmthDelta,
                    valueRange = -0.5f..0.5f,
                    accentColor = Color(activeLut.accentHex),
                    tag = "color_grading_warmth_slider",
                    onValueChange = { newVal ->
                        onUpdateGrade(activeLut.id, intensity, contrastDelta, saturationDelta, newVal)
                    }
                )
            }
        }

        // Track-Wide Apply + Reset Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = onResetGrade,
                border = BorderStroke(1.dp, StudioCardBorder),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("color_grading_reset_btn")
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.color_grading_reset_cta), color = TextSecondary, fontSize = 10.sp)
            }

            Button(
                onClick = {
                    onApplyToAllVideo(activeLut.id, intensity, contrastDelta, saturationDelta, warmthDelta)
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = StudioBackground),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .testTag("color_grading_apply_all_video_btn")
            ) {
                Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.color_grading_apply_all_cta),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun GradeSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    tag: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(valueLabel, color = accentColor, fontSize = 9.sp, fontWeight = FontWeight.Black)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = StudioSurfaceVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .testTag(tag)
        )
    }
}

internal fun formatSignedPercent(delta: Float): String {
    val pct = (delta * 100f).roundToInt()
    return if (pct > 0) "+$pct%" else "$pct%"
}
