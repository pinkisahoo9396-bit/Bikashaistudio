package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SceneGenerationWorkspaceScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    val context = LocalContext.current
    val currentProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val scenes by viewModel.currentScreenplayScenes.collectAsStateWithLifecycle()
    val shots by viewModel.currentStoryboardShots.collectAsStateWithLifecycle()
    val assets by viewModel.projectAssets.collectAsStateWithLifecycle()

    var selectedSceneNumber by remember { mutableStateOf(1) }

    val activeScene = scenes.find { it.sceneNumber == selectedSceneNumber }
    val activeShots = shots.filter { it.sceneNumber == selectedSceneNumber }
    val activeSceneAssets = assets.filter { it.sceneNumber == selectedSceneNumber || it.sceneId == activeScene?.id }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan)
                            )
                            Text(
                                text = "SCENE-TO-VIDEO PRODUCTION WORKSPACE",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                        Text(
                            text = "Project: ${currentProject.title} • Script to Keyframe to 24fps Master Clip",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.navigateTo(AppScreen.GENERATED_ASSETS_GALLERY) }) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Asset Gallery", tint = CinemaGold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = StudioBackground)
            )
        },
        containerColor = StudioBackground,
        modifier = modifier.fillMaxSize()
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Scene Navigation Selector Strip
            Text("SELECT SCENE TO PRODUCE", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val totalScenes = if (scenes.isNotEmpty()) scenes.size else 5
                items((1..totalScenes).toList()) { num ->
                    val isSelected = selectedSceneNumber == num
                    val hasApprovedClip = assets.any { it.sceneNumber == num && it.isApproved }

                    Surface(
                        color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else StudioCardBackground,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isSelected) NeonCyan else StudioCardBorder),
                        modifier = Modifier.clickable { selectedSceneNumber = num }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (hasApprovedClip) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(12.dp))
                            }
                            Text(
                                text = "Scene $num",
                                color = if (isSelected) NeonCyan else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            // 2. Scene Blueprint Card
            Surface(
                color = StudioCardBackground,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = CinemaGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "SCENE $selectedSceneNumber",
                                color = CinemaGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        Text(
                            text = "${activeScene?.intExt ?: "INT."} ${activeScene?.location ?: "NEO-KASHI CITADEL"} - ${activeScene?.timeOfDay ?: "NIGHT"}",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = activeScene?.sceneTitle ?: "THE CONVERGENCE POINT",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = activeScene?.actionDescription
                            ?: "Rain cascades over holographic billboard projections. The lead character stands at the precipice of the lower quarter observation platform, scanning the arriving transport pods.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    // Direction & Lighting
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            color = StudioBackground,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("CAMERA VECTORS", color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    activeShots.firstOrNull()?.cameraMovement ?: "Slow push-in with 24mm low-angle framing",
                                    color = NeonCyan,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Surface(
                            color = StudioBackground,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("LIGHTING SCHEME", color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    activeShots.firstOrNull()?.lighting ?: "Amber rim light, chiaroscuro 8:1, volumetric mist",
                                    color = CinemaGold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }

            // 3. Storyboard Prompts for Image & Video
            val firstShot = activeShots.firstOrNull()
            val imagePrompt = firstShot?.imageGenerationPrompt
                ?: "8k, photorealistic cinematic still, anamorphic 2.39:1 aspect ratio, cyberpunk Neo-Kashi rain market, amber neon glow, high dynamic range."
            val videoPrompt = firstShot?.videoGenerationPrompt
                ?: "Cinematic camera push-in at 24fps, rain particles interacting with neon volumetric mist, realistic atmospheric motion."

            Surface(
                color = StudioCardBackground,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("DERIVED STORYBOARD PROMPTS", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)

                    Text("KEYFRAME IMAGE PROMPT", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = imagePrompt,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )

                    Spacer(Modifier.height(4.dp))
                    Text("24FPS VIDEO MOTION PROMPT", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = videoPrompt,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
            }

            // 4. Quick Action Generation Launchers
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val jobId = viewModel.submitImageJob(
                            prompt = imagePrompt,
                            aspectRatio = "16:9",
                            resolution = "1K",
                            visualStyle = currentProject.visualStyle,
                            sceneId = activeScene?.id ?: "scene-$selectedSceneNumber"
                        )
                        viewModel.navigateTo(AppScreen.IMAGE_STUDIO)
                        Toast.makeText(context, "Generating Keyframe: $jobId", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = StudioBackground)
                    Spacer(Modifier.width(6.dp))
                    Text("GENERATE KEYFRAME", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        val jobId = viewModel.submitVideoJob(
                            prompt = videoPrompt,
                            aspectRatio = "16:9",
                            resolution = "1080p",
                            durationSeconds = 5,
                            sceneId = activeScene?.id ?: "scene-$selectedSceneNumber"
                        )
                        viewModel.navigateTo(AppScreen.VIDEO_STUDIO)
                        Toast.makeText(context, "Generating Scene Video: $jobId", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = StudioBackground)
                    Spacer(Modifier.width(6.dp))
                    Text("GENERATE VIDEO CLIP", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            // 5. Generated Assets for this Scene
            Text(
                text = "SCENE $selectedSceneNumber GENERATED ASSETS (${activeSceneAssets.size})",
                color = TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )

            if (activeSceneAssets.isEmpty()) {
                Surface(
                    color = StudioCardBackground,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("No rendered assets for Scene $selectedSceneNumber yet.", color = TextMuted, fontSize = 11.sp)
                        Text("Tap 'Generate Keyframe' or 'Generate Video Clip' above.", color = TextSecondary, fontSize = 10.sp)
                    }
                }
            } else {
                activeSceneAssets.forEach { asset ->
                    Surface(
                        color = StudioCardBackground,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (asset.isApproved) NeonEmerald else StudioCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = asset.thumbnailUri ?: asset.assetUri,
                                contentDescription = asset.title,
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(asset.title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("${asset.providerName} • ${asset.resolution}", color = TextSecondary, fontSize = 10.sp)
                                Text(
                                    text = if (asset.isApproved) "APPROVED FOR MASTER CUT" else "Draft Render",
                                    color = if (asset.isApproved) NeonEmerald else CinemaGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = {
                                    viewModel.setAssetApproved(asset.assetId, !asset.isApproved)
                                    Toast.makeText(context, if (!asset.isApproved) "Approved for Master Cut" else "Moved to drafts", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (asset.isApproved) NeonEmerald else StudioBackground
                                ),
                                border = BorderStroke(1.dp, if (asset.isApproved) NeonEmerald else CinemaGold),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (asset.isApproved) "Approved" else "Approve",
                                    color = if (asset.isApproved) StudioBackground else CinemaGold,
                                    fontSize = 10.sp,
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
