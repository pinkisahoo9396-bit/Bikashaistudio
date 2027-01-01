package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ScreenplaySceneEntity
import com.example.data.models.SceneDialogue
import com.example.data.models.ScreenplayScene
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import org.json.JSONArray
import org.json.JSONObject

/**
 * 2. SCREENPLAY ENGINE SCREEN
 *
 * Professional Screenplay Editor with full standard formatting:
 * - Scene number, Scene title, INT./EXT., Location, Time of Day
 * - Character names, Action description, Dialogue delivery instructions, Emotional direction, Transitions
 * - Edit in-place, regenerate with AI, add/delete scenes, and export full screenplay as text.
 */
@Composable
fun ScreenplayEditorScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scenes by viewModel.currentScreenplayScenes.collectAsState()
    val isGenerating by viewModel.isScreenplayGenerating.collectAsState()
    val generationError by viewModel.screenplayGenerationError.collectAsState()
    val isStoryApproved by viewModel.isCurrentStoryApproved.collectAsState()
    val approvedScenes by viewModel.approvedScreenplayScenes.collectAsState()
    val phase22Feedback by viewModel.phase22Feedback.collectAsState()
    val activeProjectId by viewModel.currentProjectId.collectAsState()
    val movieProjects by viewModel.movieProjects.collectAsState()

    val currentProject = remember(movieProjects, activeProjectId) {
        movieProjects.find { it.id == activeProjectId }
    }

    var selectedSceneNumber by remember { mutableIntStateOf(1) }
    var showAddSceneDialog by remember { mutableStateOf(false) }
    var newScenePremise by remember { mutableStateOf("") }
    var newSceneNumberInput by remember { mutableIntStateOf(1) }

    var editingScene by remember { mutableStateOf<ScreenplayScene?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportedScreenplayText by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("screenplay_editor_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(CinemaGold)
                                )
                                Text(
                                    text = "ENGINE 03: SCREENPLAY GENERATOR",
                                    color = CinemaGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = {
                                        viewModel.exportScreenplayText(activeProjectId) { script ->
                                            exportedScreenplayText = script
                                            showExportDialog = true
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold.copy(alpha = 0.2f)),
                                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.4f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Export Script", color = CinemaGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        newSceneNumberInput = if (scenes.isEmpty()) 1 else (scenes.maxOfOrNull { it.sceneNumber } ?: 0) + 1
                                        newScenePremise = ""
                                        showAddSceneDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("New Scene", color = StudioBackground, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Text(
                            text = currentProject?.title ?: "SCREENPLAY MASTER",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Industry-standard screenplay structures with scene headings (INT./EXT.), blocking action, delivery directions, dialogue, and transitions.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )

                        // Phase 22: Convert Approved Story -> Continuous Screenplay
                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isStoryApproved) NeonEmerald.copy(alpha = 0.6f) else CinemaGold.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isStoryApproved) "APPROVED STORY READY" else "APPROVE STORY FIRST",
                                        color = if (isStoryApproved) NeonEmerald else CinemaGold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = "${approvedScenes.size}/${scenes.size} scenes approved for Director",
                                        color = TextSecondary,
                                        fontSize = 9.sp
                                    )
                                }
                                Button(
                                    onClick = { viewModel.convertApprovedStoryToScreenplay(sceneCount = 3) },
                                    enabled = !isGenerating,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isStoryApproved) NeonEmerald else CinemaGold.copy(alpha = 0.35f)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("convert_approved_story_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (isStoryApproved) StudioBackground else TextPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "CONVERT APPROVED STORY → SCREENPLAY (GEMINI)",
                                        color = if (isStoryApproved) StudioBackground else TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                phase22Feedback?.let { msg ->
                                    Text(msg, color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // Scene Selector Quick Rail
            if (scenes.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "SCENES IN SCRIPT (${scenes.size})",
                            color = TextMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            scenes.forEach { sc ->
                                val isSelected = sc.sceneNumber == selectedSceneNumber
                                Surface(
                                    color = if (isSelected) CinemaGold else StudioSurfaceVariant,
                                    shape = RoundedCornerShape(6.dp),
                                    border = if (isSelected) BorderStroke(1.dp, CinemaGold) else null,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { selectedSceneNumber = sc.sceneNumber }
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        Text(
                                            text = "SCENE ${sc.sceneNumber}",
                                            color = if (isSelected) StudioBackground else CinemaGold,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${sc.intExt} ${sc.location.take(16)}",
                                            color = if (isSelected) StudioBackground.copy(alpha = 0.8f) else TextSecondary,
                                            fontSize = 8.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // AI Scene Generation Card (if generating or dialog opened)
            if (showAddSceneDialog) {
                item {
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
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
                                Text(
                                    text = "AI GENERATE SCENE $newSceneNumberInput",
                                    color = CinemaGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = { showAddSceneDialog = false },
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }

                            OutlinedTextField(
                                value = newScenePremise,
                                onValueChange = { newScenePremise = it },
                                label = { Text("Scene Action, Characters & Dramatic Tension", fontSize = 10.sp) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CinemaGold,
                                    unfocusedBorderColor = StudioCardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { showAddSceneDialog = false }) {
                                    Text("Cancel", color = TextSecondary, fontSize = 11.sp)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        if (newScenePremise.isNotBlank()) {
                                            viewModel.generateScreenplayScene(
                                                sceneNumber = newSceneNumberInput,
                                                scenePremise = newScenePremise,
                                                movieTitle = currentProject?.title ?: "Cinema Project",
                                                genre = currentProject?.genre ?: "Sci-Fi",
                                                language = currentProject?.language ?: "Hindi"
                                            )
                                            showAddSceneDialog = false
                                        }
                                    },
                                    enabled = !isGenerating && newScenePremise.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Generate Scene via Gemini", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Loading / Error indicator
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
                                text = "Writing standard screenplay format via Firebase AI Logic...",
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
                        Text(
                            text = err,
                            color = TextPrimary,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            // Display Scenes List
            if (scenes.isEmpty() && !isGenerating) {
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(40.dp))
                            Text("No Screenplay Scenes Generated Yet", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Click 'New Scene' above to prompt Firebase AI Logic to construct the opening sequence, or initialize from the Story Intelligence engine.",
                                color = TextSecondary,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                            Button(
                                onClick = {
                                    newSceneNumberInput = 1
                                    newScenePremise = "Anamorphic opening sequence in Neo-Kashi establishing the quantum countdown."
                                    showAddSceneDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("Generate Scene 1", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(scenes, key = { "${it.projectId}_${it.sceneNumber}" }) { sceneEntity ->
                    val isSceneApproved = sceneEntity.sceneNumber in approvedScenes
                    ScreenplaySceneCard(
                        scene = sceneEntity,
                        isApprovedForDirector = isSceneApproved,
                        onToggleApproval = {
                            viewModel.toggleScreenplaySceneApproval(sceneEntity.sceneNumber, !isSceneApproved)
                        },
                        onEdit = {
                            // Parse scene into domain model for editing
                            val dialogues = parseDialogues(sceneEntity.dialoguesJson)
                            val characters = parseCharacters(sceneEntity.characterNamesJson)
                            editingScene = ScreenplayScene(
                                id = sceneEntity.id,
                                projectId = sceneEntity.projectId,
                                sceneNumber = sceneEntity.sceneNumber,
                                sceneTitle = sceneEntity.sceneTitle,
                                intExt = sceneEntity.intExt,
                                location = sceneEntity.location,
                                timeOfDay = sceneEntity.timeOfDay,
                                characterNames = characters,
                                actionDescription = sceneEntity.actionDescription,
                                dialogues = dialogues,
                                emotionalDirection = sceneEntity.emotionalDirection,
                                sceneTransition = sceneEntity.sceneTransition
                            )
                        },
                        onRegenerate = {
                            viewModel.regenerateScreenplaySceneWithContinuity(
                                sceneNumber = sceneEntity.sceneNumber,
                                customInstruction = "Maintain story, character, and world continuity while deepening dramatic tension."
                            )
                        },
                        onDelete = {
                            viewModel.deleteScreenplayScene(sceneEntity.sceneNumber)
                        },
                        onOpenDialogueStudio = {
                            viewModel.navigateTo(AppScreen.DIALOGUE_STUDIO)
                        }
                    )
                }
            }
        }

        // Edit Scene Dialog
        editingScene?.let { sc ->
            var editTitle by remember { mutableStateOf(sc.sceneTitle) }
            var editIntExt by remember { mutableStateOf(sc.intExt) }
            var editLocation by remember { mutableStateOf(sc.location) }
            var editTimeOfDay by remember { mutableStateOf(sc.timeOfDay) }
            var editAction by remember { mutableStateOf(sc.actionDescription) }
            var editTransition by remember { mutableStateOf(sc.sceneTransition) }

            AlertDialog(
                onDismissRequest = { editingScene = null },
                containerColor = StudioSurface,
                title = {
                    Text("EDIT SCENE ${sc.sceneNumber}", color = CinemaGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = editTitle,
                            onValueChange = { editTitle = it },
                            label = { Text("Scene Title", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = editIntExt,
                                onValueChange = { editIntExt = it },
                                label = { Text("INT./EXT.", fontSize = 10.sp) },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = editTimeOfDay,
                                onValueChange = { editTimeOfDay = it },
                                label = { Text("Time of Day", fontSize = 10.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = editLocation,
                            onValueChange = { editLocation = it },
                            label = { Text("Location", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editAction,
                            onValueChange = { editAction = it },
                            label = { Text("Action Description", fontSize = 10.sp) },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editTransition,
                            onValueChange = { editTransition = it },
                            label = { Text("Transition (e.g. CUT TO:)", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val updated = sc.copy(
                                sceneTitle = editTitle,
                                intExt = editIntExt,
                                location = editLocation,
                                timeOfDay = editTimeOfDay,
                                actionDescription = editAction,
                                sceneTransition = editTransition
                            )
                            viewModel.saveScreenplayScene(updated)
                            editingScene = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold)
                    ) {
                        Text("Save Changes", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingScene = null }) {
                        Text("Cancel", color = TextSecondary, fontSize = 11.sp)
                    }
                }
            )
        }

        // Export Screenplay Dialog
        if (showExportDialog) {
            AlertDialog(
                onDismissRequest = { showExportDialog = false },
                containerColor = StudioSurface,
                title = {
                    Text("EXPORTED SCREENPLAY (.TXT)", color = CinemaGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 350.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = exportedScreenplayText,
                            color = TextPrimary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 14.sp
                        )
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(exportedScreenplayText))
                                showExportDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy to Clipboard", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, exportedScreenplayText)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Screenplay Script"))
                                showExportDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showExportDialog = false }) {
                        Text("Close", color = TextSecondary, fontSize = 11.sp)
                    }
                }
            )
        }
    }
}

@Composable
private fun ScreenplaySceneCard(
    scene: ScreenplaySceneEntity,
    isApprovedForDirector: Boolean,
    onToggleApproval: () -> Unit,
    onEdit: () -> Unit,
    onRegenerate: () -> Unit,
    onDelete: () -> Unit,
    onOpenDialogueStudio: () -> Unit
) {
    val dialogues = remember(scene.dialoguesJson) { parseDialogues(scene.dialoguesJson) }
    val characters = remember(scene.characterNamesJson) { parseCharacters(scene.characterNamesJson) }

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth().testTag("screenplay_scene_${scene.sceneNumber}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Scene Header Line (Slugline)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = CinemaGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "SCENE ${scene.sceneNumber}",
                                color = CinemaGold,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "${scene.intExt} ${scene.location} - ${scene.timeOfDay}",
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        text = scene.sceneTitle,
                        color = TextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Scene", tint = CinemaGold, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onRegenerate, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Refresh, contentDescription = "Regenerate Scene", tint = CyberCyan, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Scene", tint = KineRed, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Characters Tag Row
            if (characters.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    characters.forEach { ch ->
                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = ch.uppercase(),
                                color = TextSecondary,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Action Description
            Text(
                text = scene.actionDescription,
                color = TextPrimary,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                fontFamily = FontFamily.Monospace
            )

            // Dialogues in Standard Screenplay Layout
            if (dialogues.isNotEmpty()) {
                Surface(
                    color = StudioSurfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dialogues.forEach { dlg ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = dlg.character.uppercase(),
                                    color = CinemaGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                if (dlg.deliveryInstruction.isNotBlank()) {
                                    val deliveryFmt = if (dlg.deliveryInstruction.startsWith("(") && dlg.deliveryInstruction.endsWith(")"))
                                        dlg.deliveryInstruction else "(${dlg.deliveryInstruction})"
                                    Text(
                                        text = deliveryFmt,
                                        color = TextSecondary,
                                        fontSize = 8.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Text(
                                    text = dlg.dialogueText,
                                    color = TextPrimary,
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Emotional Direction & Scene Transition
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tone: ${scene.emotionalDirection}",
                    color = TextMuted,
                    fontSize = 8.sp,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = scene.sceneTransition,
                    color = CinemaGold,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Phase 22 Per-Scene Approval for AI Film Director
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onToggleApproval,
                    border = BorderStroke(1.dp, if (isApprovedForDirector) NeonEmerald else CinemaGold.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isApprovedForDirector) NeonEmerald.copy(alpha = 0.16f) else Color.Transparent
                    ),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("approve_scene_${scene.sceneNumber}_button")
                ) {
                    Icon(
                        imageVector = if (isApprovedForDirector) Icons.Default.CheckCircle else Icons.Default.Verified,
                        contentDescription = null,
                        tint = if (isApprovedForDirector) NeonEmerald else CinemaGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isApprovedForDirector) "Approved for AI Director" else "Approve Scene for Director",
                        color = if (isApprovedForDirector) NeonEmerald else CinemaGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                TextButton(
                    onClick = onOpenDialogueStudio,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Dialogue →", color = CyberCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun parseDialogues(jsonString: String): List<SceneDialogue> {
    val list = mutableListOf<SceneDialogue>()
    try {
        val arr = JSONArray(jsonString)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                SceneDialogue(
                    character = obj.optString("character", "CHARACTER"),
                    dialogueText = obj.optString("dialogueText", "..."),
                    deliveryInstruction = obj.optString("deliveryInstruction", ""),
                    language = obj.optString("language", "Hindi"),
                    emotionalExpression = obj.optString("emotionalExpression", "")
                )
            )
        }
    } catch (e: Exception) {
        // Fallback
    }
    return list
}

private fun parseCharacters(jsonString: String): List<String> {
    val list = mutableListOf<String>()
    try {
        val arr = JSONArray(jsonString)
        for (i in 0 until arr.length()) {
            list.add(arr.getString(i))
        }
    } catch (e: Exception) {
        // Fallback
    }
    return list
}
