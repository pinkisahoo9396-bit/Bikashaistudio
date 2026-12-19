package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbIncandescent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.FrameLightingDiagnosis
import com.example.ai.SuggestedColorGradePreset
import com.example.data.local.EditColorGradeEntity
import com.example.editor19.ColorGradingAndTransitionProcessor
import com.example.ui.theme.AdyaNeonOrange
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Live Video Frame Monitor with real-time on-device ColorMatrix LUT preview,
 * Before/After Original comparison toggle, video frame timestamp scrubber,
 * and zero-permission Photo Picker / Studio Asset frame controls.
 */
@Composable
fun ColorGradeFrameMonitorCard(
    frameBitmap: Bitmap?,
    sourceLabel: String?,
    isVideo: Boolean,
    videoDurationMs: Long,
    frameTimestampMs: Long,
    activeGrade: EditColorGradeEntity,
    showOriginal: Boolean,
    hasStudioAsset: Boolean,
    onToggleOriginal: () -> Unit,
    onPickMedia: () -> Unit,
    onLoadStudioAsset: () -> Unit,
    onScrubVideoTimestamp: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(frameBitmap) { frameBitmap?.asImageBitmap() }
    val liveColorFilter = remember(activeGrade, showOriginal) {
        if (showOriginal) {
            null
        } else {
            val androidMatrix = ColorGradingAndTransitionProcessor.buildColorMatrix(activeGrade)
            ColorFilter.colorMatrix(ColorMatrix(androidMatrix.array))
        }
    }

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("color_grade_monitor_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LIVE DI COLOR MONITOR",
                        color = CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = sourceLabel ?: "No video frame loaded",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (imageBitmap != null) {
                    Surface(
                        color = if (showOriginal) AdyaNeonOrange.copy(alpha = 0.18f) else CyberCyan.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (showOriginal) AdyaNeonOrange else CyberCyan
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable(onClick = onToggleOriginal)
                            .testTag("color_grade_compare_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Compare,
                                contentDescription = stringResource(R.string.ai_color_grade_toggle_original),
                                tint = if (showOriginal) AdyaNeonOrange else CyberCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (showOriginal) R.string.ai_color_grade_showing_original
                                    else R.string.ai_color_grade_showing_graded
                                ),
                                color = if (showOriginal) AdyaNeonOrange else CyberCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 16:9 Cinema Frame Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(ObsidianBlack, ObsidianCore, Color(0xFF151924))
                        )
                    )
                    .testTag("color_grade_preview_viewport"),
                contentAlignment = Alignment.Center
            ) {
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = "Analyzed video frame preview",
                        contentScale = ContentScale.Crop,
                        colorFilter = liveColorFilter,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Subtle top-left LUT badge
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, CharcoalBorder),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = if (showOriginal) "RAW / ORIGINAL" else activeGrade.lutName.take(36),
                            color = if (showOriginal) AdyaNeonOrange else CinemaGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    // Bottom-right technical readout
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = String.format(
                                Locale.US,
                                "%+.1f EV • %.2fx CNT • %dK",
                                activeGrade.exposure,
                                activeGrade.contrast,
                                activeGrade.whiteBalanceKelvin
                            ),
                            color = CyberCyan,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MovieFilter,
                            contentDescription = null,
                            tint = CinemaGold.copy(alpha = 0.75f),
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = stringResource(R.string.ai_color_grade_empty_title),
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.ai_color_grade_empty_subtitle),
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Video Frame Scrubber when a video clip is loaded
            if (isVideo && videoDurationMs > 0L) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "VIDEO FRAME SCRUBBER",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${formatSeconds(frameTimestampMs)} / ${formatSeconds(videoDurationMs)}",
                            color = CyberCyan,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Slider(
                        value = frameTimestampMs.toFloat().coerceIn(0f, videoDurationMs.toFloat()),
                        onValueChange = { onScrubVideoTimestamp(it.toLong()) },
                        valueRange = 0f..videoDurationMs.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = CinemaGold,
                            activeTrackColor = CyberCyan,
                            inactiveTrackColor = ObsidianCore
                        ),
                        modifier = Modifier.testTag("color_grade_video_scrubber")
                    )
                }
            }

            // Media selection action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPickMedia,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberCyan,
                        contentColor = ObsidianBlack
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("color_grade_pick_media_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.ai_color_grade_pick_media),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasStudioAsset) {
                    OutlinedButton(
                        onClick = onLoadStudioAsset,
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("color_grade_load_studio_asset_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            tint = CinemaGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.ai_color_grade_use_project_frame),
                            color = CinemaGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Technical DP Lighting Diagnosis returned by Gemini Vision.
 */
@Composable
fun LightingDiagnosisCard(
    frameSummary: String,
    diagnosis: FrameLightingDiagnosis,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("color_grade_diagnosis_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WbIncandescent,
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.ai_color_grade_diagnosis_heading),
                    color = CyberCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
            }

            Text(
                text = frameSummary,
                color = TextPrimary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            HorizontalDivider(color = CharcoalBorder)

            DiagnosisRow("Exposure", diagnosis.currentExposureAssessment)
            DiagnosisRow("Color Cast", diagnosis.dominantColorCast)
            DiagnosisRow("Key Light", diagnosis.keyLightDirection)
            DiagnosisRow("Dynamic Range", diagnosis.dynamicRangeNotes)

            if (diagnosis.lightingRecommendations.isNotEmpty()) {
                HorizontalDivider(color = CharcoalBorder)
                Text(
                    text = "DP LIGHTING ADJUSTMENTS",
                    color = CinemaGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                diagnosis.lightingRecommendations.forEach { rec ->
                    Text(
                        text = "• $rec",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagnosisRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "${label.uppercase()}:",
            color = TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = value,
            color = TextSecondary,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Interactive card displaying a Gemini-suggested film-genre color grade & lighting preset.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuggestedColorPresetCard(
    preset: SuggestedColorGradePreset,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isSelected) ObsidianBlack else StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) CinemaGold else CharcoalBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("color_grade_preset_card_${preset.presetId}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = preset.presetName,
                            color = if (isSelected) CinemaGold else TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Active preset",
                                tint = NeonEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "${preset.filmGenre} • ${preset.cinematicInspiration}",
                        color = CyberCyan,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 4-Swatch Palette Preview Strip
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    preset.colorPaletteHex.take(4).forEach { hex ->
                        val swatchColor = remember(hex) {
                            runCatching { Color(AndroidColor.parseColor(hex)) }
                                .getOrDefault(CinemaGold)
                        }
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(swatchColor, CircleShape)
                        )
                    }
                }
            }

            Text(
                text = preset.lookRationale,
                color = TextPrimary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            Surface(
                color = ObsidianCore,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, CharcoalBorder)
            ) {
                Text(
                    text = "Lighting Setup: ${preset.lightingDirection}",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GradeStatChip(String.format(Locale.US, "EV %+.2f", preset.exposure), CinemaGold)
                GradeStatChip(String.format(Locale.US, "CNT %.2fx", preset.contrast), CyberCyan)
                GradeStatChip(String.format(Locale.US, "SAT %.2fx", preset.saturation), NeonEmerald)
                GradeStatChip(String.format(Locale.US, "TMP %+.2f", preset.temperature), AdyaNeonOrange)
                GradeStatChip("${preset.whiteBalanceKelvin}K", TextPrimary)
            }
        }
    }
}

@Composable
private fun GradeStatChip(label: String, accent: Color) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(5.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

/**
 * Fine-tune ColorMatrix controls + persistent Apply Grade to Film Project footer.
 */
@Composable
fun ColorMatrixFineTuneCard(
    activeGrade: EditColorGradeEntity,
    onUpdateGrade: (EditColorGradeEntity) -> Unit,
    onApplyToProject: () -> Unit,
    onOpenPostProduction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("color_grade_finetune_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = CinemaGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.ai_color_grade_finetune_heading),
                    color = CinemaGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
            }

            ColorSliderRow("Exposure (EV)", activeGrade.exposure, -2.0f..2.0f) {
                onUpdateGrade(activeGrade.copy(exposure = it))
            }
            ColorSliderRow("Contrast", activeGrade.contrast, 0.5f..2.0f) {
                onUpdateGrade(activeGrade.copy(contrast = it))
            }
            ColorSliderRow("Highlights", activeGrade.highlights, 0.5f..1.5f) {
                onUpdateGrade(activeGrade.copy(highlights = it))
            }
            ColorSliderRow("Shadows", activeGrade.shadows, 0.5f..1.5f) {
                onUpdateGrade(activeGrade.copy(shadows = it))
            }
            ColorSliderRow("Saturation", activeGrade.saturation, 0.0f..2.0f) {
                onUpdateGrade(activeGrade.copy(saturation = it))
            }
            ColorSliderRow("Temperature", activeGrade.temperature, -1.0f..1.0f) {
                onUpdateGrade(activeGrade.copy(temperature = it))
            }
            ColorSliderRow("Tint (Green / Magenta)", activeGrade.tint, -1.0f..1.0f) {
                onUpdateGrade(activeGrade.copy(tint = it))
            }
            ColorSliderRow(
                label = "White Balance (${activeGrade.whiteBalanceKelvin}K)",
                value = activeGrade.whiteBalanceKelvin.toFloat(),
                range = 2500f..9500f
            ) {
                onUpdateGrade(activeGrade.copy(whiteBalanceKelvin = it.roundToInt()))
            }

            HorizontalDivider(color = CharcoalBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onApplyToProject,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaGold,
                        contentColor = ObsidianBlack
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("color_grade_apply_project_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.ai_color_grade_apply_project),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onOpenPostProduction,
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("color_grade_open_postprod_btn")
                ) {
                    Text(
                        text = stringResource(R.string.ai_color_grade_open_postprod),
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = TextPrimary, fontSize = 11.sp)
            Text(
                text = String.format(Locale.US, "%.2f", value),
                color = CyberCyan,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CinemaGold,
                activeTrackColor = CyberCyan,
                inactiveTrackColor = StudioSurfaceVariant
            )
        )
    }
}

private fun formatSeconds(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
