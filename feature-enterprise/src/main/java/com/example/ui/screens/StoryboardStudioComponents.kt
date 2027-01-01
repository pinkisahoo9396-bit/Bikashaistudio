package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.GeneratedAssetEntity
import com.example.data.local.StoryboardShotEntity
import com.example.ui.theme.*

@Composable
fun StoryboardShotCard(
    shot: StoryboardShotEntity,
    renderedFrameAsset: GeneratedAssetEntity?,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    onRenderFrame: () -> Unit,
    onSendToImageStudio: () -> Unit,
    onSendToVideoStudio: () -> Unit,
    onCopyPrompt: (String) -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("storyboard_shot_s${shot.sceneNumber}_sh${shot.shotNumber}")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = CinemaGold.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "SCENE ${shot.sceneNumber} • SHOT ${shot.shotNumber}",
                            color = CinemaGold,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(4.dp)) {
                        Text(
                            text = shot.cameraAngle,
                            color = CyberCyan,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Shot", tint = CyberCyan, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = KineRed, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (renderedFrameAsset != null) {
                Surface(
                    color = StudioBackground,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(155.dp)
                ) {
                    Box {
                        AsyncImage(
                            model = renderedFrameAsset.thumbnailUri ?: renderedFrameAsset.assetUri,
                            contentDescription = "Storyboard Frame S${shot.sceneNumber} Sh${shot.shotNumber}",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Surface(
                            color = StudioBackground.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = "RENDERED FRAME • ${renderedFrameAsset.providerName}",
                                color = NeonEmerald,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = shot.visualDescription,
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp
            )

            Surface(
                color = StudioSurfaceVariant,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("CAMERA MOVEMENT", color = CinemaGold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            Text(shot.cameraMovement, color = TextPrimary, fontSize = 9.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("LIGHTING SETUP", color = NeonAmber, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            Text(shot.lighting, color = TextPrimary, fontSize = 9.sp)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("CHARACTER POSITIONING", color = CyberCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            Text(shot.characterPositioning, color = TextPrimary, fontSize = 9.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ENVIRONMENT", color = NeonEmerald, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            Text(shot.environment, color = TextPrimary, fontSize = 9.sp)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = StudioBackground,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("AI IMAGE GENERATION PROMPT", color = CinemaGold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { onCopyPrompt(shot.imageGenerationPrompt) }, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Image Prompt", tint = CinemaGold, modifier = Modifier.size(13.dp))
                            }
                        }
                        Text(
                            text = shot.imageGenerationPrompt,
                            color = TextSecondary,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 13.sp
                        )
                    }
                }

                Surface(
                    color = StudioBackground,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("AI VIDEO MOTION PROMPT (24FPS)", color = CyberCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { onCopyPrompt(shot.videoGenerationPrompt) }, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Video Prompt", tint = CyberCyan, modifier = Modifier.size(13.dp))
                            }
                        }
                        Text(
                            text = shot.videoGenerationPrompt,
                            color = TextSecondary,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 13.sp
                        )
                    }
                }
            }

            // Production Handoff Action Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRenderFrame,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("storyboard_render_s${shot.sceneNumber}_sh${shot.shotNumber}")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (renderedFrameAsset != null) "Re-Render Frame" else "Render Frame", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onSendToImageStudio,
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.7f)),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Image Studio", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onSendToVideoStudio,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Video Studio", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun EditStoryboardShotDialog(
    shot: StoryboardShotEntity,
    onDismiss: () -> Unit,
    onSave: (StoryboardShotEntity) -> Unit
) {
    var visualDesc by remember(shot) { mutableStateOf(shot.visualDescription) }
    var angle by remember(shot) { mutableStateOf(shot.cameraAngle) }
    var movement by remember(shot) { mutableStateOf(shot.cameraMovement) }
    var lighting by remember(shot) { mutableStateOf(shot.lighting) }
    var imgPrompt by remember(shot) { mutableStateOf(shot.imageGenerationPrompt) }
    var vidPrompt by remember(shot) { mutableStateOf(shot.videoGenerationPrompt) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = { Text("EDIT S${shot.sceneNumber} SHOT ${shot.shotNumber}", color = CinemaGold, fontSize = 13.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = visualDesc, onValueChange = { visualDesc = it }, label = { Text("Visual Description") }, minLines = 2)
                OutlinedTextField(value = angle, onValueChange = { angle = it }, label = { Text("Camera Angle") }, singleLine = true)
                OutlinedTextField(value = movement, onValueChange = { movement = it }, label = { Text("Camera Movement") }, singleLine = true)
                OutlinedTextField(value = lighting, onValueChange = { lighting = it }, label = { Text("Lighting Setup") }, singleLine = true)
                OutlinedTextField(value = imgPrompt, onValueChange = { imgPrompt = it }, label = { Text("Image Prompt") }, minLines = 2)
                OutlinedTextField(value = vidPrompt, onValueChange = { vidPrompt = it }, label = { Text("Video Motion Prompt") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        shot.copy(
                            visualDescription = visualDesc,
                            cameraAngle = angle,
                            cameraMovement = movement,
                            lighting = lighting,
                            imageGenerationPrompt = imgPrompt,
                            videoGenerationPrompt = vidPrompt
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground)
            ) { Text("Save Shot", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
