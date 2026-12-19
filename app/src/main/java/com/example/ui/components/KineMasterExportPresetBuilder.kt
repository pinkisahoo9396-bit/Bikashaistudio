package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.firestore.CinematicAspectRatio
import com.example.data.firestore.ExportCodec
import com.example.data.firestore.ExportFrameRate
import com.example.data.firestore.ExportResolution
import com.example.data.firestore.FirestoreExportPreset
import com.example.data.firestore.computeExportDimensions
import com.example.data.firestore.recommendedBitrateMbps
import com.example.editor.KineMasterExportPresetCatalog
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.KineOrange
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

/**
 * Proportional visual framing glyph drawn with Compose Canvas for quick identification of
 * cinema widescreen (2.39:1, 16:9, 1.85:1, 1.90:1) vs vertical social (9:16) output ratios.
 */
@Composable
fun AspectRatioFrameGlyph(
    aspectRatioKey: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val ratio = CinematicAspectRatio.fromKey(aspectRatioKey).decimalRatio
    Canvas(modifier = modifier) {
        val padding = 4.dp.toPx()
        val availW = (size.width - padding * 2f).coerceAtLeast(8f)
        val availH = (size.height - padding * 2f).coerceAtLeast(8f)

        val (frameW, frameH) = if (availW / availH > ratio) {
            (availH * ratio) to availH
        } else {
            availW to (availW / ratio)
        }
        val left = (size.width - frameW) / 2f
        val top = (size.height - frameH) / 2f

        // Subtle backdrop gradient
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(accentColor.copy(alpha = 0.22f), ObsidianCore),
                start = Offset(left, top),
                end = Offset(left + frameW, top + frameH)
            ),
            topLeft = Offset(left, top),
            size = Size(frameW, frameH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )

        // Frame perimeter stroke
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(left, top),
            size = Size(frameW, frameH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Safe-title inner reticle corners
        val inset = 3.dp.toPx().coerceAtMost(minOf(frameW, frameH) * 0.22f)
        val tick = (minOf(frameW, frameH) * 0.2f).coerceAtLeast(2.dp.toPx())
        val innerL = left + inset
        val innerT = top + inset
        val innerR = left + frameW - inset
        val innerB = top + frameH - inset
        val cornerColor = Color.White.copy(alpha = 0.7f)

        drawLine(cornerColor, Offset(innerL, innerT), Offset(innerL + tick, innerT), strokeWidth = 1.dp.toPx())
        drawLine(cornerColor, Offset(innerL, innerT), Offset(innerL, innerT + tick), strokeWidth = 1.dp.toPx())
        drawLine(cornerColor, Offset(innerR, innerB), Offset(innerR - tick, innerB), strokeWidth = 1.dp.toPx())
        drawLine(cornerColor, Offset(innerR, innerB), Offset(innerR, innerB - tick), strokeWidth = 1.dp.toPx())
    }
}

/**
 * Interactive custom video rendering preset configurator embedded inside the KineMaster Pro
 * Export Presets panel.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomExportPresetBuilderTab(
    editingPresetId: String,
    presetName: String,
    resolution: ExportResolution,
    frameRate: ExportFrameRate,
    aspectRatio: CinematicAspectRatio,
    bitrateMbps: Int,
    codec: ExportCodec,
    colorProfile: String,
    includeSubtitles: Boolean,
    includeTitleCard: Boolean,
    isDefault: Boolean,
    timelineDurationMs: Long,
    isSignedIn: Boolean,
    isSaving: Boolean,
    onNameChange: (String) -> Unit,
    onResolutionChange: (ExportResolution) -> Unit,
    onFrameRateChange: (ExportFrameRate) -> Unit,
    onAspectRatioChange: (CinematicAspectRatio) -> Unit,
    onBitrateChange: (Int) -> Unit,
    onCodecChange: (ExportCodec) -> Unit,
    onColorProfileChange: (String) -> Unit,
    onIncludeSubtitlesChange: (Boolean) -> Unit,
    onIncludeTitleCardChange: (Boolean) -> Unit,
    onIsDefaultChange: (Boolean) -> Unit,
    onResetToNew: () -> Unit,
    onApplyOnly: (FirestoreExportPreset) -> Unit,
    onSaveToCloud: (FirestoreExportPreset) -> Unit,
    onRequestSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (computedW, computedH) = computeExportDimensions(resolution, aspectRatio)
    val estSizeLabel = KineMasterExportPresetCatalog.formatEstimatedSize(
        KineMasterExportPresetCatalog.estimateFileSizeMb(bitrateMbps, timelineDurationMs)
    )
    val isEditingExisting = editingPresetId.isNotBlank()

    fun buildCurrentDraft(): FirestoreExportPreset =
        KineMasterExportPresetCatalog.buildNormalizedDraft(
            existingId = editingPresetId,
            name = presetName,
            resolution = resolution,
            frameRate = frameRate,
            aspectRatio = aspectRatio,
            bitrateMbps = bitrateMbps,
            codec = codec,
            colorProfile = colorProfile,
            includeSubtitles = includeSubtitles,
            includeTitleCard = includeTitleCard,
            isDefault = isDefault
        )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Framing & Output Dimension Monitor Card
        Surface(
            color = ObsidianCore,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AspectRatioFrameGlyph(
                    aspectRatioKey = aspectRatio.ratioKey,
                    accentColor = CinemaGold,
                    modifier = Modifier.size(width = 64.dp, height = 46.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${computedW}×${computedH}",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                        Surface(
                            color = CyberCyan.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${frameRate.fps} FPS",
                                color = CyberCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${aspectRatio.label} • ${codec.id} • $bitrateMbps Mbps",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Est. file size: $estSizeLabel (${(timelineDurationMs / 1000L).coerceAtLeast(1)}s timeline)",
                        color = NeonEmerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (isEditingExisting) {
                    TextButton(
                        onClick = onResetToNew,
                        modifier = Modifier.testTag("km_export_builder_new_button")
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.km_export_presets_new_preset_cta),
                            color = CinemaGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Preset Name Input
        OutlinedTextField(
            value = presetName,
            onValueChange = { if (it.length <= 80) onNameChange(it) },
            label = { Text(stringResource(R.string.km_export_presets_name_label), fontSize = 12.sp) },
            placeholder = {
                Text(
                    stringResource(R.string.km_export_presets_name_placeholder),
                    fontSize = 12.sp,
                    color = TextMuted
                )
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CinemaGold,
                unfocusedBorderColor = StudioCardBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedLabelColor = CinemaGold,
                unfocusedLabelColor = TextSecondary,
                cursorColor = CinemaGold
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("km_export_preset_name_input")
        )

        // Resolution Selector (4K UHD vs 1080p HD)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("RESOLUTION TIER", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExportResolution.entries.forEach { tier ->
                    val selected = resolution == tier
                    Surface(
                        color = if (selected) CinemaGold.copy(alpha = 0.16f) else StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) CinemaGold else StudioCardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onResolutionChange(tier) }
                            .testTag("km_export_res_${tier.key.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = tier.key,
                                    color = if (selected) CinemaGold else TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = tier.label,
                                    color = TextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.HighQuality, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Frame Rate Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("FRAME RATE CADENCE", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExportFrameRate.entries.forEach { fpsOption ->
                    val selected = frameRate == fpsOption
                    FilterChip(
                        selected = selected,
                        onClick = { onFrameRateChange(fpsOption) },
                        label = {
                            Text(
                                text = fpsOption.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyberCyan.copy(alpha = 0.2f),
                            selectedLabelColor = CyberCyan,
                            containerColor = StudioSurfaceVariant,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = StudioCardBorder,
                            selectedBorderColor = CyberCyan
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("km_export_fps_${fpsOption.fps}")
                    )
                }
            }
        }

        // Aspect Ratio Framing Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("ASPECT RATIO & PLATFORM FRAMING", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CinematicAspectRatio.entries.forEach { ar ->
                    val selected = aspectRatio == ar
                    Surface(
                        color = if (selected) KineOrange.copy(alpha = 0.16f) else StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) KineOrange else StudioCardBorder
                        ),
                        modifier = Modifier
                            .clickable { onAspectRatioChange(ar) }
                            .testTag("km_export_aspect_${ar.ratioKey}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AspectRatioFrameGlyph(
                                aspectRatioKey = ar.ratioKey,
                                accentColor = if (selected) KineOrange else TextSecondary,
                                modifier = Modifier.size(width = 34.dp, height = 24.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = ar.ratioKey,
                                color = if (selected) KineOrange else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (ar == CinematicAspectRatio.VERTICAL_9_16) "Reels/Shorts" else ar.label.substringAfter(" "),
                                color = TextMuted,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
        }

        // Video Codec Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("VIDEO CODEC", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExportCodec.entries.forEach { c ->
                    val selected = codec == c
                    FilterChip(
                        selected = selected,
                        onClick = { onCodecChange(c) },
                        label = { Text(c.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaGold.copy(alpha = 0.18f),
                            selectedLabelColor = CinemaGold,
                            containerColor = StudioSurfaceVariant,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("km_export_codec_${c.name.lowercase()}")
                    )
                }
            }
        }

        // Bitrate Slider with Recommended Auto Button
        Surface(
            color = StudioSurfaceVariant,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "VIDEO BITRATE: $bitrateMbps Mbps",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = { onBitrateChange(recommendedBitrateMbps(resolution, frameRate)) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.testTag("km_export_bitrate_auto_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${stringResource(R.string.km_export_presets_recommended_bitrate)} (${recommendedBitrateMbps(resolution, frameRate)} Mbps)",
                            color = CinemaGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Slider(
                    value = bitrateMbps.toFloat(),
                    onValueChange = { onBitrateChange(it.roundToInt().coerceIn(4, 150)) },
                    valueRange = 4f..150f,
                    colors = SliderDefaults.colors(
                        thumbColor = CinemaGold,
                        activeTrackColor = CinemaGold,
                        inactiveTrackColor = ObsidianBlack
                    ),
                    modifier = Modifier.testTag("km_export_bitrate_slider")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("4 Mbps (Compact)", color = TextMuted, fontSize = 9.sp)
                    Text("Est. $estSizeLabel", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("150 Mbps (Master)", color = TextMuted, fontSize = 9.sp)
                }
            }
        }

        // Color Profile Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("COLOR SPACE & GAMUT", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KineMasterExportPresetCatalog.colorProfiles.forEach { profile ->
                    val selected = colorProfile == profile
                    FilterChip(
                        selected = selected,
                        onClick = { onColorProfileChange(profile) },
                        label = { Text(profile, fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonEmerald.copy(alpha = 0.18f),
                            selectedLabelColor = NeonEmerald,
                            containerColor = StudioSurfaceVariant,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
        }

        // Export Packaging Toggles
        Surface(
            color = StudioSurfaceVariant,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ExportToggleRow(
                    icon = Icons.Default.Subtitles,
                    label = "Burn-in Multi-Language Subtitles",
                    checked = includeSubtitles,
                    onCheckedChange = onIncludeSubtitlesChange,
                    tag = "km_export_toggle_subtitles"
                )
                ExportToggleRow(
                    icon = Icons.Default.Title,
                    label = "Include Studio Title & Censor Card",
                    checked = includeTitleCard,
                    onCheckedChange = onIncludeTitleCardChange,
                    tag = "km_export_toggle_title_card"
                )
                ExportToggleRow(
                    icon = Icons.Default.Check,
                    label = "Set as Default Export Preset",
                    checked = isDefault,
                    onCheckedChange = onIsDefaultChange,
                    tag = "km_export_toggle_default"
                )
            }
        }

        // Action Buttons: Load Only + Save to Cloud Firestore
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { onApplyOnly(buildCurrentDraft()) },
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCyan),
                modifier = Modifier
                    .weight(0.9f)
                    .height(48.dp)
                    .testTag("km_export_builder_apply_only_btn")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.km_export_presets_apply_only_cta),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = {
                    if (isSignedIn) {
                        onSaveToCloud(buildCurrentDraft())
                    } else {
                        onRequestSignIn()
                    }
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSignedIn) NeonGold else StudioSurfaceVariant,
                    contentColor = if (isSignedIn) StudioBackground else TextPrimary
                ),
                modifier = Modifier
                    .weight(1.3f)
                    .height(48.dp)
                    .testTag("km_export_builder_save_btn")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = StudioBackground,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Saving...", fontSize = 12.sp, fontWeight = FontWeight.Black)
                } else {
                    Icon(
                        imageVector = if (isSignedIn) Icons.Default.CloudUpload else Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            !isSignedIn -> stringResource(R.string.export_presets_sign_in_google)
                            isEditingExisting -> stringResource(R.string.km_export_presets_update_cta)
                            else -> stringResource(R.string.km_export_presets_save_cta)
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun ExportToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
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
            Icon(icon, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(16.dp))
            Text(label, color = TextPrimary, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = StudioBackground,
                checkedTrackColor = CinemaGold
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
