package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.*
import com.example.vfx18.VfxCatalog
import com.example.vfx18.VfxControlRoomSnapshot
import com.example.vfx18.VfxTimelineKeyframe
import java.io.File

@Composable
fun VfxCompositorAndTimelineTab(
    snapshot: VfxControlRoomSnapshot,
    callbacks: VfxControlRoomCallbacks
) {
    val layers = snapshot.compositeLayers
    val timelineItems = snapshot.timelineItems
    var selectedLayerId by remember(layers) {
        mutableStateOf(layers.lastOrNull { it.layerRole != "ORIGINAL_VIDEO" }?.layerId ?: layers.firstOrNull()?.layerId)
    }
    val activeLayer = layers.find { it.layerId == selectedLayerId } ?: layers.lastOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .testTag("vfx_tab2_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth().testTag("vfx_compositor_preview_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("COMPOSITING WORKSPACE PREVIEW", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        Text("t=${snapshot.previewTimeMs}ms", color = CyberCyan, fontSize = 10.sp)
                    }
                    val compositorPreviewPath = snapshot.compositorPreviewPath
                    if (!compositorPreviewPath.isNullOrBlank() && File(compositorPreviewPath).exists()) {
                        AsyncImage(
                            model = File(compositorPreviewPath),
                            contentDescription = "Live Composited VFX Frame",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioBackground)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioBackground),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Apply a VFX or add a Layer to preview composite frame", color = TextSecondary, fontSize = 11.sp)
                        }
                    }

                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AdyaNeonOrange.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().testTag("vfx_honest_gating_banner")
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Optical-Flow Motion Tracking & Neural Rotoscoping: DISABLED (Backend Service Not Configured)",
                                color = AdyaNeonOrange,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Chroma Key (Green/Blue Screen), Alpha Transparency, Z-Order, Position/Scale/Rotation, Mask Feather, and ColorMatrix Correction run genuinely on-device.",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { callbacks.onAddCompositeLayer(snapshot.selectedSceneNumber, "FOREGROUND", true) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("vfx_add_chromakey_layer_btn")
                        ) {
                            Text("+ Chroma Key Layer", fontSize = 11.sp, color = NeonEmerald)
                        }
                        Button(
                            onClick = { callbacks.onRefreshPreview(snapshot.selectedSceneNumber, snapshot.previewTimeMs) },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("vfx_refresh_preview_btn")
                        ) {
                            Text("Render Preview", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("LAYER STACK & CONTROLS (${layers.size})", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        layers.forEach { layer ->
                            FilterChip(
                                selected = activeLayer?.layerId == layer.layerId,
                                onClick = { selectedLayerId = layer.layerId },
                                label = { Text("Z${layer.zOrder}: ${layer.layerName.take(18)}", fontSize = 10.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    if (activeLayer != null) {
                        var opacity by remember(activeLayer.layerId, activeLayer.opacity) { mutableFloatStateOf(activeLayer.opacity) }
                        var scale by remember(activeLayer.layerId, activeLayer.scale) { mutableFloatStateOf(activeLayer.scale) }
                        var rot by remember(activeLayer.layerId, activeLayer.rotationDeg) { mutableFloatStateOf(activeLayer.rotationDeg) }
                        var temp by remember(activeLayer.layerId, activeLayer.tempAdjust) { mutableFloatStateOf(activeLayer.tempAdjust) }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = activeLayer.chromaKeyEnabled,
                                onClick = {
                                    callbacks.onUpdateLayer(
                                        activeLayer.layerId,
                                        null, null, null, null, null,
                                        !activeLayer.chromaKeyEnabled
                                    )
                                },
                                label = { Text(if (activeLayer.chromaKeyEnabled) "Chroma Key ON" else "Chroma Key OFF", fontSize = 10.sp) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("vfx_toggle_chromakey")
                            )
                            FilterChip(
                                selected = activeLayer.maskShape != "NONE",
                                onClick = {
                                    val nextMask = if (activeLayer.maskShape == "NONE") "RADIAL_VIGNETTE" else "NONE"
                                    callbacks.onUpdateLayer(activeLayer.layerId, null, null, null, null, nextMask, null)
                                },
                                label = { Text("Mask: ${activeLayer.maskShape}", fontSize = 10.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            IconButton(
                                onClick = { callbacks.onMoveLayerZ(activeLayer.layerId, -1) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Move Layer Down", tint = TextPrimary)
                            }
                            IconButton(
                                onClick = { callbacks.onMoveLayerZ(activeLayer.layerId, +1) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Move Layer Up", tint = TextPrimary)
                            }
                        }

                        Text("Opacity: ${(opacity * 100).toInt()}% • Scale: ${"%.2f".format(scale)}x • Rotation: ${rot.toInt()}°", color = TextSecondary, fontSize = 10.sp)
                        Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.05f..1f)
                        Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.3f..2.2f)
                        Slider(value = rot, onValueChange = { rot = it }, valueRange = -180f..180f)
                        Text("Color Temp Correction: ${"%.2f".format(temp)}", color = TextSecondary, fontSize = 10.sp)
                        Slider(value = temp, onValueChange = { temp = it }, valueRange = -0.6f..0.6f)

                        Button(
                            onClick = {
                                callbacks.onUpdateLayer(
                                    activeLayer.layerId,
                                    opacity, scale, rot, temp, null, null
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("vfx_apply_layer_edits_btn")
                        ) {
                            Text("Apply Layer Transform & Color Grading", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("VFX TIMELINE & KEYFRAMES", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalIconButton(
                                onClick = { callbacks.onUndoTimeline(snapshot.selectedSceneNumber) },
                                enabled = snapshot.canUndoTimeline,
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("vfx_timeline_undo_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo Timeline")
                            }
                            FilledTonalIconButton(
                                onClick = { callbacks.onRedoTimeline(snapshot.selectedSceneNumber) },
                                enabled = snapshot.canRedoTimeline,
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("vfx_timeline_redo_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo Timeline")
                            }
                        }
                    }
                    Text("Version snapshots saved: ${snapshot.timelineVersions.size}", color = TextSecondary, fontSize = 10.sp)
                }
            }
        }

        items(timelineItems, key = { it.itemId }) { item ->
            var endOpacity by remember(item.itemId, item.keyframesJson) {
                mutableFloatStateOf(VfxTimelineKeyframe.fromCompactJson(item.keyframesJson).endOpacity)
            }
            var endScale by remember(item.itemId, item.keyframesJson) {
                mutableFloatStateOf(VfxTimelineKeyframe.fromCompactJson(item.keyframesJson).endScale)
            }
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth().testTag("vfx_timeline_item_${item.itemId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Layer ${item.layerIndex}: ${item.effectTitle}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("${item.startTimeMs}ms -> ${item.endTimeMs}ms", color = CyberCyan, fontSize = 10.sp)
                    }
                    Text("End Keyframe Opacity: ${(endOpacity * 100).toInt()}% • Scale: ${"%.2f".format(endScale)}x", color = TextSecondary, fontSize = 10.sp)
                    Slider(value = endOpacity, onValueChange = { endOpacity = it }, valueRange = 0.1f..1f)
                    Slider(value = endScale, onValueChange = { endScale = it }, valueRange = 0.5f..2.2f)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                val baseKf = VfxTimelineKeyframe.fromCompactJson(item.keyframesJson)
                                callbacks.onSaveTimelineKeyframes(
                                    item.itemId,
                                    item.startTimeMs,
                                    item.durationMs,
                                    baseKf.copy(endOpacity = endOpacity, endScale = endScale)
                                )
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Save KF", fontSize = 10.sp)
                        }
                        OutlinedButton(
                            onClick = { callbacks.onDuplicateTimelineItem(item.itemId) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("vfx_dup_${item.itemId}")
                        ) {
                            Text("Duplicate", fontSize = 10.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val nextPreset = VfxCatalog.ALL_30_EFFECTS.firstOrNull { it.code != item.effectCode }
                                    ?: VfxCatalog.ALL_30_EFFECTS.first()
                                callbacks.onReplaceTimelineItem(item.itemId, nextPreset)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("vfx_replace_${item.itemId}")
                        ) {
                            Text("Replace", fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}
