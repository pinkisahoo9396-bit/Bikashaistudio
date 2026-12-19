package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.StoryboardShotEntity
import com.example.data.models.GenerationMediaType
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

/**
 * ENGINE 09: AI STORYBOARD STUDIO
 *
 * Scene-by-scene storyboard pre-visualization and execution:
 * - 1-Tap AI Scene Coverage batch generation (Wide, Tracking, OTS, Close-Up)
 * - Editable visual descriptions, camera angles, lighting & diffusion prompts
 * - Direct Frame Rendering via active Image Provider (persisted by scene/shot)
 * - Direct handoff into Cinematography, Image Studio, and Video Studio
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryboardStudioScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler { viewModel.navigateTo(AppScreen.DASHBOARD) }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val shots by viewModel.currentStoryboardShots.collectAsStateWithLifecycle()
    val projectAssets by viewModel.projectAssets.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isStoryboardGenerating.collectAsStateWithLifecycle()
    val generationError by viewModel.storyboardGenerationError.collectAsStateWithLifecycle()
    val scenes by viewModel.currentScreenplayScenes.collectAsStateWithLifecycle()
    val characters by viewModel.currentCharacterDnaList.collectAsStateWithLifecycle()

    var selectedSceneFilter by remember { mutableIntStateOf(0) } // 0 = all
    var showAddShotDialog by remember { mutableStateOf(false) }
    var editingShot by remember { mutableStateOf<StoryboardShotEntity?>(null) }

    var targetSceneNumber by remember { mutableIntStateOf(1) }
    var targetShotNumber by remember { mutableIntStateOf(1) }
    var shotContext by remember { mutableStateOf("Low-angle establishing master shot as protagonist steps into the neon rain") }

    val sceneNumbers = remember(shots, scenes) {
        val fromShots = shots.map { it.sceneNumber }
        val fromScenes = scenes.map { it.sceneNumber }
        listOf(0) + (fromShots + fromScenes + listOf(1)).distinct().sorted()
    }

    val filteredShots = remember(shots, selectedSceneFilter) {
        if (selectedSceneFilter == 0) shots else shots.filter { it.sceneNumber == selectedSceneFilter }
    }

    val imageAssetsBySceneShot = remember(projectAssets) {
        projectAssets
            .filter { it.mediaType == GenerationMediaType.IMAGE.name && it.sceneNumber != null && it.shotNumber != null }
            .sortedByDescending { it.createdAt }
            .associateBy { Pair(it.sceneNumber!!, it.shotNumber!!) }
    }

    val activeSceneForBatch = if (selectedSceneFilter > 0) selectedSceneFilter else (scenes.firstOrNull()?.sceneNumber ?: 1)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(CinemaGold))
                            Text(
                                text = "ENGINE 09: AI STORYBOARD",
                                color = CinemaGold,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                        Text("${project.title} • ${shots.size} Shot(s)", color = TextSecondary, fontSize = 11.sp)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.openCreativeControlRoom(1) },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = "Cinematography Rig", tint = CyberCyan)
                    }
                    IconButton(
                        onClick = { viewModel.navigateTo(AppScreen.GENERATED_ASSETS_GALLERY) },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Assets Gallery", tint = CinemaGold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = StudioBackground)
            )
        },
        containerColor = StudioBackground,
        modifier = modifier
            .fillMaxSize()
            .testTag("storyboard_studio_screen")
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Scene-by-Scene Visual Storyboard Pre-Viz",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Generate complete 4-shot scene coverage (Wide, Tracking, OTS, Close-Up), render keyframes via Gemini Nano Banana, or send straight to Video Studio.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    viewModel.generateStoryboardSceneCoverage(
                                        sceneNumber = activeSceneForBatch,
                                        visualStyle = project.visualStyle
                                    )
                                },
                                enabled = !isGenerating,
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("storyboard_auto_coverage_btn")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Auto Coverage S$activeSceneForBatch", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    targetSceneNumber = if (selectedSceneFilter > 0) selectedSceneFilter else 1
                                    val existingInScene = shots.filter { it.sceneNumber == targetSceneNumber }
                                    targetShotNumber = (existingInScene.maxOfOrNull { it.shotNumber } ?: 0) + 1
                                    showAddShotDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("storyboard_new_shot_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Shot", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sceneNumbers.forEach { scNum ->
                        val isSel = scNum == selectedSceneFilter
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedSceneFilter = scNum },
                            label = {
                                Text(
                                    text = if (scNum == 0) "All Scenes (${shots.size})" else "Scene $scNum",
                                    fontSize = 10.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }

            if (isGenerating) {
                item {
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = CinemaGold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Synthesizing storyboard framing, lighting & 24fps motion prompts...",
                                color = TextPrimary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            generationError?.let { err ->
                item {
                    Surface(
                        color = KineRed.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, KineRed.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = err, color = TextPrimary, fontSize = 10.sp, modifier = Modifier.weight(1f))
                            TextButton(
                                onClick = {
                                    viewModel.generateStoryboardSceneCoverage(activeSceneForBatch, project.visualStyle)
                                }
                            ) {
                                Text("Retry", color = CinemaGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (filteredShots.isEmpty() && !isGenerating) {
                item {
                    Surface(
                        color = StudioSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StudioCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(40.dp))
                            Text("No Storyboard Shots Found", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Tap 'Auto Coverage S$activeSceneForBatch' or 'New Shot' to build camera angles and diffusion prompts.",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            } else {
                items(filteredShots, key = { "${it.projectId}_s${it.sceneNumber}_sh${it.shotNumber}" }) { shotEntity ->
                    val frameAsset = imageAssetsBySceneShot[Pair(shotEntity.sceneNumber, shotEntity.shotNumber)]
                    StoryboardShotCard(
                        shot = shotEntity,
                        renderedFrameAsset = frameAsset,
                        onDelete = {
                            viewModel.deleteStoryboardShot(shotEntity.sceneNumber, shotEntity.shotNumber)
                        },
                        onEdit = { editingShot = shotEntity },
                        onRenderFrame = {
                            val jobId = viewModel.generateStoryboardShotImage(shotEntity, project.visualStyle)
                            Toast.makeText(context, "Rendering frame S${shotEntity.sceneNumber}.${shotEntity.shotNumber} ($jobId)", Toast.LENGTH_SHORT).show()
                        },
                        onSendToImageStudio = {
                            viewModel.openImageStudioWithHandoff(
                                prompt = shotEntity.imageGenerationPrompt.ifBlank { shotEntity.visualDescription },
                                lightingAndCamera = "${shotEntity.cameraAngle} • ${shotEntity.lighting}",
                                visualStyle = project.visualStyle,
                                referenceImageUri = frameAsset?.assetUri,
                                sceneNumber = shotEntity.sceneNumber,
                                shotNumber = shotEntity.shotNumber,
                                sourceLabel = "Storyboard S${shotEntity.sceneNumber} Sh${shotEntity.shotNumber}"
                            )
                        },
                        onSendToVideoStudio = {
                            viewModel.openVideoStudioWithHandoff(
                                prompt = shotEntity.videoGenerationPrompt.ifBlank { shotEntity.visualDescription },
                                firstFrameUri = frameAsset?.assetUri,
                                cameraMovement = shotEntity.cameraMovement,
                                lightingAndAtmosphere = shotEntity.lighting,
                                sceneNumber = shotEntity.sceneNumber,
                                shotNumber = shotEntity.shotNumber,
                                sourceLabel = "Storyboard S${shotEntity.sceneNumber} Sh${shotEntity.shotNumber}"
                            )
                        },
                        onCopyPrompt = { p ->
                            clipboardManager.setText(AnnotatedString(p))
                            Toast.makeText(context, "Prompt copied", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }

        if (showAddShotDialog) {
            AlertDialog(
                onDismissRequest = { showAddShotDialog = false },
                containerColor = StudioSurface,
                title = { Text("GENERATE STORYBOARD SHOT", color = CinemaGold, fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 350.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = targetSceneNumber.toString(),
                                onValueChange = { targetSceneNumber = it.toIntOrNull() ?: 1 },
                                label = { Text("Scene #", fontSize = 10.sp) },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = targetShotNumber.toString(),
                                onValueChange = { targetShotNumber = it.toIntOrNull() ?: 1 },
                                label = { Text("Shot #", fontSize = 10.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = shotContext,
                            onValueChange = { shotContext = it },
                            label = { Text("Visual Action & Focal Point", fontSize = 10.sp) },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (shotContext.isNotBlank()) {
                                viewModel.generateStoryboardShot(
                                    sceneNumber = targetSceneNumber,
                                    shotNumber = targetShotNumber,
                                    sceneContext = shotContext,
                                    characterNames = characters.map { it.name }.takeIf { it.isNotEmpty() } ?: listOf("Protagonist"),
                                    visualStyle = project.visualStyle
                                )
                                showAddShotDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Synthesize Shot", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddShotDialog = false }) {
                        Text("Cancel", color = TextSecondary, fontSize = 11.sp)
                    }
                }
            )
        }

        editingShot?.let { shot ->
            EditStoryboardShotDialog(
                shot = shot,
                onDismiss = { editingShot = null },
                onSave = { updated ->
                    viewModel.updateStoryboardShot(updated)
                    editingShot = null
                }
            )
        }
    }
}
