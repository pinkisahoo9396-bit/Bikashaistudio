package com.example.ui.components.export17

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.export17.AudioSyncConfig
import com.example.media.export17.ExportResolution
import com.example.media.export17.SceneVideoClip
import com.example.media.export17.StoragePermissionStatus
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrackAudioColor
import com.example.ui.theme.TrackVoiceColor

/**
 * Resolution selector for 720p, 1080p, and 4K Ultra HD MP4 exports + FPS selection.
 */
@Composable
fun ResolutionTierSelectorCard(
    selectedResolution: ExportResolution,
    selectedFps: Int,
    onSelectResolution: (ExportResolution) -> Unit,
    onSelectFps: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, CharcoalBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("resolution_selector_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.HighQuality, contentDescription = null, tint = NeonGold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "MP4 EXPORT RESOLUTION & MASTERING",
                    color = NeonGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
            }
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExportResolution.entries.forEach { tier ->
                    val isSelected = tier == selectedResolution
                    Surface(
                        color = if (isSelected) NeonGold.copy(alpha = 0.16f) else StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) NeonGold else CharcoalBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectResolution(tier) }
                            .testTag("resolution_option_${tier.shortLabel.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = tier.shortLabel,
                                color = if (isSelected) NeonGold else TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${tier.width}×${tier.height}",
                                color = if (isSelected) NeonGold.copy(alpha = 0.85f) else TextSecondary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = selectedResolution.codecProfileHint,
                color = CyberCyan,
                fontSize = 11.sp
            )

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Frame Rate:", color = TextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(24, 30, 60).forEach { fps ->
                        val active = selectedFps == fps
                        Surface(
                            color = if (active) CyberCyan.copy(alpha = 0.16f) else StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) CyberCyan else CharcoalBorder),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectFps(fps) }
                                .testTag("fps_option_$fps")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$fps FPS",
                                    color = if (active) CyberCyan else TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Multi-Scene Video Merging Panel using zero-permission Android Photo Picker (PickVisualMedia).
 */
@Composable
fun MultiSceneMergerCard(
    sceneClips: List<SceneVideoClip>,
    projectSceneCount: Int,
    onAddSceneClipClick: () -> Unit,
    onMoveClipUp: (String) -> Unit,
    onRemoveClip: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, CharcoalBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("multi_scene_merger_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "MULTI-SCENE VIDEO MERGER",
                            color = CyberCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = if (sceneClips.isNotEmpty()) {
                                "${sceneClips.size} MP4 clip(s) queued for Media3 merge"
                            } else {
                                "Using $projectSceneCount project screenplay scene(s) or add MP4 clips"
                            },
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (sceneClips.isEmpty()) {
                Surface(
                    color = StudioSurfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CharcoalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MovieFilter, contentDescription = null, tint = NeonGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Attach 2+ MP4 clips via Android Photo Picker to merge them sequentially with Media3 Transformer, or render your current project timeline directly.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sceneClips.forEachIndexed { index, clip ->
                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CharcoalBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = CyberCyan.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "S${index + 1}",
                                        color = CyberCyan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = clip.title,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (clip.isFromProjectScene) "Project Scene Asset" else "Selected MP4 Clip",
                                        color = TextSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                                if (index > 0) {
                                    IconButton(
                                        onClick = { onMoveClipUp(clip.clipId) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowUpward,
                                            contentDescription = "Move scene clip up",
                                            tint = NeonGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onRemoveClip(clip.clipId) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Remove scene clip",
                                        tint = CrimsonRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onAddSceneClipClick,
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_scene_clip_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "ADD SCENE VIDEO CLIP (PHOTO PICKER)",
                    color = CyberCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Hindi Dialogue & Background Music (BGM) Synchronization Panel.
 */
@Composable
fun AudioAndBgmSyncCard(
    hindiDialogue: AudioSyncConfig,
    bgmSync: AudioSyncConfig,
    onPickHindiDialogue: () -> Unit,
    onClearHindiDialogue: () -> Unit,
    onHindiEnabledChange: (Boolean) -> Unit,
    onHindiVolumeChange: (Float) -> Unit,
    onHindiOffsetChange: (Long) -> Unit,
    onPickBgm: () -> Unit,
    onClearBgm: () -> Unit,
    onBgmEnabledChange: (Boolean) -> Unit,
    onBgmVolumeChange: (Float) -> Unit,
    onBgmOffsetChange: (Long) -> Unit,
    onBgmDuckingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, CharcoalBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("audio_bgm_sync_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = TrackVoiceColor, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "HINDI DIALOGUE & BGM AUDIO SYNC",
                    color = NeonGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
            }

            Spacer(Modifier.height(12.dp))

            // HINDI DIALOGUE TRACK SECTION
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Hindi Dialogue Audio (hi-IN)",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            color = TrackVoiceColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "VOX",
                                color = TrackVoiceColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = hindiDialogue.trackLabel,
                        color = if (hindiDialogue.hasSource) NeonEmerald else TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = hindiDialogue.enabled,
                    onCheckedChange = onHindiEnabledChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NeonGold,
                        checkedTrackColor = NeonGold.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.testTag("hindi_dialogue_toggle")
                )
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPickHindiDialogue,
                    border = BorderStroke(1.dp, TrackVoiceColor.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_hindi_dialogue_button")
                ) {
                    Icon(Icons.Default.AudioFile, contentDescription = null, tint = TrackVoiceColor, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PICK HINDI AUDIO", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                if (!hindiDialogue.trackUriOrPath.isNullOrBlank()) {
                    IconButton(
                        onClick = onClearHindiDialogue,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Clear Hindi audio", tint = CrimsonRed)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Dialogue Gain: ${(hindiDialogue.volume * 100).toInt()}%", color = TextSecondary, fontSize = 11.sp)
                Text("Sync Offset: ${hindiDialogue.syncOffsetMs} ms", color = CyberCyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            Slider(
                value = hindiDialogue.volume,
                onValueChange = onHindiVolumeChange,
                valueRange = 0f..1.5f,
                colors = SliderDefaults.colors(thumbColor = TrackVoiceColor, activeTrackColor = TrackVoiceColor),
                modifier = Modifier.testTag("hindi_volume_slider")
            )
            SyncOffsetStepperRow(
                offsetMs = hindiDialogue.syncOffsetMs,
                onOffsetChange = onHindiOffsetChange,
                tagPrefix = "hindi_offset"
            )

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = CharcoalBorder)
            Spacer(Modifier.height(12.dp))

            // BACKGROUND MUSIC (BGM) SECTION
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Background Music (BGM)",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            color = TrackAudioColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "SCORE",
                                color = TrackAudioColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = bgmSync.trackLabel,
                        color = if (bgmSync.hasSource) NeonEmerald else TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = bgmSync.enabled,
                    onCheckedChange = onBgmEnabledChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NeonEmerald,
                        checkedTrackColor = NeonEmerald.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.testTag("bgm_sync_toggle")
                )
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPickBgm,
                    border = BorderStroke(1.dp, TrackAudioColor.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_bgm_button")
                ) {
                    Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = TrackAudioColor, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PICK BGM TRACK", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                if (!bgmSync.trackUriOrPath.isNullOrBlank()) {
                    IconButton(
                        onClick = onClearBgm,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Clear BGM audio", tint = CrimsonRed)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("BGM Level: ${(bgmSync.volume * 100).toInt()}%", color = TextSecondary, fontSize = 11.sp)
                Text("BGM Offset: ${bgmSync.syncOffsetMs} ms", color = CyberCyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            Slider(
                value = bgmSync.volume,
                onValueChange = onBgmVolumeChange,
                valueRange = 0f..1.5f,
                colors = SliderDefaults.colors(thumbColor = TrackAudioColor, activeTrackColor = TrackAudioColor),
                modifier = Modifier.testTag("bgm_volume_slider")
            )
            SyncOffsetStepperRow(
                offsetMs = bgmSync.syncOffsetMs,
                onOffsetChange = onBgmOffsetChange,
                tagPrefix = "bgm_offset"
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Auto-Duck BGM under Hindi Dialogue (-55%)",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = bgmSync.autoDucking,
                    onCheckedChange = onBgmDuckingChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CyberCyan,
                        checkedTrackColor = CyberCyan.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.testTag("bgm_ducking_toggle")
                )
            }
        }
    }
}

@Composable
private fun SyncOffsetStepperRow(
    offsetMs: Long,
    onOffsetChange: (Long) -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(-250L to "-250ms", 0L to "0ms", 250L to "+250ms").forEach { (delta, label) ->
            OutlinedButton(
                onClick = {
                    val next = if (delta == 0L) 0L else (offsetMs + delta).coerceIn(-5000L, 5000L)
                    onOffsetChange(next)
                },
                border = BorderStroke(1.dp, CharcoalBorder),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("${tagPrefix}_${label}")
            ) {
                Text(label, color = TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

/**
 * Android Storage Permission & Gallery Save Configuration Card.
 */
@Composable
fun StoragePermissionAndGalleryCard(
    permissionStatus: StoragePermissionStatus,
    autoSaveToGallery: Boolean,
    galleryStatusMessage: String?,
    onAutoSaveChange: (Boolean) -> Unit,
    onRequestStoragePermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(
            1.dp,
            if (permissionStatus.isGranted) NeonEmerald.copy(alpha = 0.45f) else NeonAmber.copy(alpha = 0.7f)
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("storage_permission_gallery_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (permissionStatus.isGranted) Icons.Default.CheckCircle else Icons.Default.Security,
                        contentDescription = "Storage permission status",
                        tint = if (permissionStatus.isGranted) NeonEmerald else NeonAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = permissionStatus.statusTitle,
                            color = if (permissionStatus.isGranted) NeonEmerald else NeonAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = permissionStatus.statusDetail,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            if (permissionStatus.isLegacyPermissionRequired && !permissionStatus.isGranted) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onRequestStoragePermission,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = Color.Black),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("request_storage_permission_button")
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("GRANT GALLERY STORAGE PERMISSION", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = CharcoalBorder)
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Save Verified MP4 to Android Gallery",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Saves to Movies/BikashAIStudio only after MP4 verification succeeds",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }
                Switch(
                    checked = autoSaveToGallery,
                    onCheckedChange = onAutoSaveChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NeonEmerald,
                        checkedTrackColor = NeonEmerald.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.testTag("auto_save_gallery_toggle")
                )
            }

            if (!galleryStatusMessage.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = galleryStatusMessage,
                        color = CyberCyan,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
