package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.editor.*
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.components.CinemaVideoPlayerBox
import com.example.ui.theme.*
import java.io.File
import java.util.Locale
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.automirrored.filled.VolumeUp

/**
 * ENGINE 19: SUPREME AUTOMATIC FILM EDITOR & TIMELINE STUDIO (PHASE 5)
 *
 * Professional 9-track timeline editor, missing assets inspector, automatic film assembly,
 * transitions, color grading presets, and master cinema rendering engine.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupremeFilmEditorScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val timelineClips by viewModel.editorTimelineClips.collectAsStateWithLifecycle()
    val missingReport by viewModel.missingAssetsReport.collectAsStateWithLifecycle()
    val isAuditing by viewModel.isAuditingAssets.collectAsStateWithLifecycle()
    val isAssembling by viewModel.isAssemblingFilm.collectAsStateWithLifecycle()
    val activeColorGrading by viewModel.activeColorGradingPreset.collectAsStateWithLifecycle()
    val masterProgress by viewModel.masterRenderProgress.collectAsStateWithLifecycle()
    val isRendering by viewModel.isMasterRendering.collectAsStateWithLifecycle()
    val renderError by viewModel.masterRenderError.collectAsStateWithLifecycle()
    val exportedMasterFile by viewModel.lastExportedMasterFile.collectAsStateWithLifecycle()

    var activeTab by remember { mutableIntStateOf(0) } // 0: Timeline, 1: Auto Assembly & Audit, 2: Color Grading, 3: Master Render
    var selectedTrackFilter by remember { mutableStateOf<EditorTrackType?>(null) }
    var selectedTransition by remember { mutableStateOf(CinematicTransition.CROSS_DISSOLVE) }

    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    LaunchedEffect(Unit) {
        viewModel.auditMissingAssets()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepCharcoal,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "ENGINE 19: FILM EDITOR",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = TextPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                color = NeonGold.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    "9-TRACK TIMELINE",
                                    color = NeonGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            "${activeProject.title} • ${timelineClips.size} Timeline Elements",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                        modifier = Modifier.testTag("film_editor_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.auditMissingAssets() },
                        modifier = Modifier.testTag("film_editor_audit_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Rule, contentDescription = "Audit Assets", tint = CyberCyan)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBlack)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // STUDIO WORKSPACE NAVIGATION TABS
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = ObsidianBlack,
                contentColor = NeonGold,
                divider = { HorizontalDivider(color = CharcoalBorder) }
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("9-TRACK TIMELINE", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.ViewTimeline, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("AUTO ASSEMBLY", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text("COLOR GRADING", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    text = { Text("MASTER RENDER", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.MovieFilter, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }

            when (activeTab) {
                0 -> TimelineWorkspaceView(
                    clips = timelineClips,
                    selectedFilter = selectedTrackFilter,
                    onFilterChange = { selectedTrackFilter = it },
                    onDeleteClip = { viewModel.deleteTimelineClip(it) },
                    onVolumeChange = { id, vol -> viewModel.updateClipVolume(id, vol) },
                    onTransitionChange = { id, trans -> viewModel.updateClipTransition(id, trans) },
                    onOpenCanvas = { viewModel.navigateTo(AppScreen.TIMELINE_EDITOR) }
                )
                1 -> AutoAssemblyView(
                    report = missingReport,
                    isAuditing = isAuditing,
                    isAssembling = isAssembling,
                    onRefreshAudit = { viewModel.auditMissingAssets() },
                    onAssemble = { options -> viewModel.runAutoAssembly(options) }
                )
                2 -> ColorGradingStudioView(
                    activePreset = activeColorGrading,
                    onSelectPreset = { viewModel.setColorGradingPreset(it) }
                )
                3 -> MasterRenderView(
                    clipsCount = timelineClips.size,
                    isRendering = isRendering,
                    progress = masterProgress,
                    error = renderError,
                    exportedFile = exportedMasterFile,
                    activePreset = activeColorGrading,
                    onStartRender = { profile -> viewModel.startMasterRender(profile) },
                    context = context
                )
            }
        }
    }
}

// ==========================================
// TAB 0: 9-TRACK TIMELINE WORKSPACE VIEW
// ==========================================
@Composable
private fun TimelineWorkspaceView(
    clips: List<EditorTimelineClip>,
    selectedFilter: EditorTrackType?,
    onFilterChange: (EditorTrackType?) -> Unit,
    onDeleteClip: (String) -> Unit,
    onVolumeChange: (String, Float) -> Unit,
    onTransitionChange: (String, CinematicTransition) -> Unit,
    onOpenCanvas: () -> Unit = {}
) {
    val filteredClips = if (selectedFilter != null) {
        clips.filter { it.trackType == selectedFilter }
    } else clips

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Multi-Track Interactive Canvas Launcher
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenCanvas() }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = NeonGold.copy(alpha = 0.15f),
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.ViewTimeline, contentDescription = null, tint = NeonGold, modifier = Modifier.size(22.dp))
                            }
                        }
                        Column {
                            Text("LAUNCH 9-TRACK TIMELINE CANVAS", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Interactive horizontal drag & drop, snapping, scrub playhead, monitor preview", color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = NeonGold, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Track filters horizontal scroll
        item {
            Text("TIMELINE TRACK FILTER", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { onFilterChange(null) },
                    label = { Text("All 9 Tracks (${clips.size})", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonGold,
                        selectedLabelColor = Color.Black
                    )
                )
                EditorTrackType.entries.forEach { track ->
                    FilterChip(
                        selected = selectedFilter == track,
                        onClick = { onFilterChange(track) },
                        label = { Text("${track.title.take(15)}...", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(android.graphics.Color.parseColor(track.colorHex)),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        if (filteredClips.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    border = BorderStroke(1.dp, CharcoalBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.MovieFilter, contentDescription = null, tint = NeonGold, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("No Clips On Timeline", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Tap 'Auto Assembly' tab to automatically populate the 9-track timeline from your screenplay and generated assets.",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        } else {
            items(filteredClips, key = { it.clipId }) { clip ->
                TimelineClipCard(
                    clip = clip,
                    onDelete = { onDeleteClip(clip.clipId) },
                    onVolumeChange = { onVolumeChange(clip.clipId, it) },
                    onTransitionChange = { onTransitionChange(clip.clipId, it) }
                )
            }
        }

        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
private fun TimelineClipCard(
    clip: EditorTimelineClip,
    onDelete: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onTransitionChange: (CinematicTransition) -> Unit
) {
    val trackColor = remember(clip.trackType) {
        Color(android.graphics.Color.parseColor(clip.trackType.colorHex))
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, trackColor.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(trackColor)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        clip.title,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = TextSecondary, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    clip.trackType.title,
                    color = trackColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Start: ${clip.startOffsetMs / 1000}s • Duration: ${clip.durationMs / 1000}s",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            if (clip.subtitleText.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "\"${clip.subtitleText}\"",
                        color = NeonGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = CharcoalBorder)
            Spacer(Modifier.height(6.dp))

            // Volume & Transition controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${(clip.volume * 100).toInt()}% Vol", color = TextSecondary, fontSize = 11.sp)
                }

                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(0.5.dp, CharcoalBorder)
                ) {
                    Text(
                        "Transition: ${clip.transition.displayName}",
                        color = CyberCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

// ==========================================
// TAB 1: AUTOMATIC ASSEMBLY & AUDIT VIEW
// ==========================================
@Composable
private fun AutoAssemblyView(
    report: MissingAssetsReport?,
    isAuditing: Boolean,
    isAssembling: Boolean,
    onRefreshAudit: () -> Unit,
    onAssemble: (AutoAssemblyOptions) -> Unit
) {
    var includeTitle by remember { mutableStateOf(true) }
    var includeCensor by remember { mutableStateOf(true) }
    var includeSubtitles by remember { mutableStateOf(true) }
    var selectedTransition by remember { mutableStateOf(CinematicTransition.CROSS_DISSOLVE) }
    var selectedGrading by remember { mutableStateOf(ColorGradingPreset.HOLLYWOOD_CINEMATIC) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ASSETS AUDIT REPORT CARD
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(1.dp, if (report?.missingSceneNumbers?.isEmpty() == true) NeonEmerald else NeonAmber),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (report?.missingSceneNumbers?.isEmpty() == true) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (report?.missingSceneNumbers?.isEmpty() == true) NeonEmerald else NeonAmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("PROJECT ASSET AUDIT REPORT", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        if (isAuditing) {
                            CircularProgressIndicator(color = NeonGold, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            IconButton(onClick = onRefreshAudit, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    if (report != null) {
                        Text(
                            "Total Scenes: ${report.totalScenes} • Complete: ${report.completedScenesCount} • Generated Clips: ${report.generatedClipsCount}",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )

                        if (report.missingSceneNumbers.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = CrimsonRed.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        "ATTENTION: ${report.missingSceneNumbers.size} scene(s) have missing video or dialogue assets:",
                                        color = CrimsonRed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    report.missingAssetTypes.forEach { (sceneNum, items) ->
                                        Text("• Scene $sceneNum: missing ${items.joinToString(", ")}", color = TextPrimary, fontSize = 11.sp)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text("Auto-Assembly will insert procedural keyframe placeholders for missing assets.", color = TextSecondary, fontSize = 10.sp)
                                }
                            }
                        } else {
                            Spacer(Modifier.height(6.dp))
                            Text("100% of required scene assets are verified and locked.", color = NeonEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // ASSEMBLY CONFIGURATION PANEL
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(1.dp, CharcoalBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("AUTOMATIC ASSEMBLY OPTIONS", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Add Hollywood Studio Opening Title Card", color = TextPrimary, fontSize = 12.sp)
                        Switch(checked = includeTitle, onCheckedChange = { includeTitle = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Add CBFC Indian Censor Board Certificate Card", color = TextPrimary, fontSize = 12.sp)
                        Switch(checked = includeCensor, onCheckedChange = { includeCensor = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Burn-in Multilingual Dialogue Subtitles", color = TextPrimary, fontSize = 12.sp)
                        Switch(checked = includeSubtitles, onCheckedChange = { includeSubtitles = it })
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("DEFAULT SCENE TRANSITION", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CinematicTransition.entries.forEach { trans ->
                            FilterChip(
                                selected = selectedTransition == trans,
                                onClick = { selectedTransition = trans },
                                label = { Text(trans.displayName, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }

        // TRIGGER AUTO ASSEMBLY BUTTON
        item {
            Button(
                onClick = {
                    onAssemble(
                        AutoAssemblyOptions(
                            includeTitleCard = includeTitle,
                            includeCensorCertificate = includeCensor,
                            includeSubtitles = includeSubtitles,
                            defaultTransition = selectedTransition,
                            colorGradingPreset = selectedGrading
                        )
                    )
                },
                enabled = !isAssembling,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonGold,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("run_auto_assembly_button")
            ) {
                if (isAssembling) {
                    CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("AUTOMATIC FILM ASSEMBLY IN PROGRESS...", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("ASSEMBLE 9-TRACK EDITABLE TIMELINE", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
            }
        }

        item { Spacer(Modifier.height(30.dp)) }
    }
}

// ==========================================
// TAB 2: COLOR GRADING STUDIO VIEW
// ==========================================
@Composable
private fun ColorGradingStudioView(
    activePreset: ColorGradingPreset,
    onSelectPreset: (ColorGradingPreset) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("CINEMATIC COLOR GRADING SUITE", color = NeonGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Selected Look: ${activePreset.title}\n${activePreset.description}",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        items(ColorGradingPreset.entries) { preset ->
            val isSelected = activePreset == preset
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) StudioSurfaceVariant else ObsidianBlack
                ),
                border = BorderStroke(1.dp, if (isSelected) NeonGold else CharcoalBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectPreset(preset) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.title, color = if (isSelected) NeonGold else TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(preset.description, color = TextSecondary, fontSize = 11.sp)
                    }
                    if (isSelected) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonGold, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        item { Spacer(Modifier.height(30.dp)) }
    }
}

// ==========================================
// TAB 3: MASTER RENDER VIEW
// ==========================================
@Composable
private fun MasterRenderView(
    clipsCount: Int,
    isRendering: Boolean,
    progress: CinemaRenderProgress?,
    error: String?,
    exportedFile: File?,
    activePreset: ColorGradingPreset,
    onStartRender: (CinemaRenderProfile) -> Unit,
    context: android.content.Context
) {
    var selectedRes by remember { mutableStateOf("1080p Cinema Master (1920x1080)") }
    var selectedFps by remember { mutableIntStateOf(24) }
    var selectedBitrate by remember { mutableIntStateOf(12) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Master Render Configuration
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(1.dp, CharcoalBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("MASTER RENDER SPECIFICATION", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(10.dp))

                    Text("TARGET RESOLUTION", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    listOf("720p HD (1280x720)", "1080p Cinema Master (1920x1080)", "4K UHD Master (3840x2160)").forEach { res ->
                        val isSel = selectedRes == res
                        Surface(
                            color = if (isSel) NeonGold.copy(alpha = 0.15f) else StudioSurfaceVariant,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, if (isSel) NeonGold else CharcoalBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .padding(vertical = 3.dp)
                                .clickable { selectedRes = res }
                        ) {
                            Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                                Text(res, color = if (isSel) NeonGold else TextPrimary, fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("FRAME RATE", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(24 to "24 FPS (35mm)", 30 to "30 FPS", 60 to "60 FPS (HFR)").forEach { (fps, lbl) ->
                            FilterChip(
                                selected = selectedFps == fps,
                                onClick = { selectedFps = fps },
                                label = { Text(lbl, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }

        // LIVE RENDERING PROGRESS CARD
        if (isRendering && progress != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    border = BorderStroke(1.5.dp, NeonGold),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("HARDWARE RENDERING IN PROGRESS", color = NeonGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${progress.progressPercent}%", color = NeonGold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        }

                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress.progressPercent / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = NeonGold,
                            trackColor = StudioSurfaceVariant
                        )

                        Spacer(Modifier.height(10.dp))
                        Text(progress.stageMessage, color = TextPrimary, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Frame: ${progress.currentFrame} / ${progress.totalFrames}", color = TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Text("Speed: ${progress.currentFps} FPS", color = CyberCyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Text("Est: ${progress.estimatedRemainingSeconds}s", color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // RENDER ERROR & RETRY CARD
        if (!isRendering && !error.isNullOrBlank()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    border = BorderStroke(1.5.dp, KineRed),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = KineRed, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("MASTER RENDER FAILED", color = KineRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Text(error, color = TextPrimary, fontSize = 12.sp)
                        Text(
                            "Your original movie project and timeline edits remain safely preserved.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                        Button(
                            onClick = {
                                val (w, h) = when {
                                    selectedRes.contains("1920") -> 1920 to 1080
                                    selectedRes.contains("3840") -> 3840 to 2160
                                    else -> 1280 to 720
                                }
                                onStartRender(
                                    CinemaRenderProfile(
                                        width = w,
                                        height = h,
                                        fps = selectedFps,
                                        bitRate = selectedBitrate * 1024 * 1024,
                                        colorGrading = activePreset
                                    )
                                )
                            },
                            enabled = clipsCount > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = StudioBackground),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("retry_master_render_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("RETRY RENDER", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // COMPLETED MASTER ACTIONS
        if (exportedFile != null && exportedFile.exists()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    border = BorderStroke(1.5.dp, NeonEmerald),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("MASTER MOVIE EXPORT COMPLETE", color = NeonEmerald, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("File: ${exportedFile.name}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Size: ${String.format(Locale.US, "%.2f MB", exportedFile.length() / (1024f * 1024f))}", color = TextSecondary, fontSize = 11.sp)

                        Spacer(Modifier.height(10.dp))
                        CinemaVideoPlayerBox(
                            videoUriString = Uri.fromFile(exportedFile).toString(),
                            badgeLabel = "MASTER MP4 • ${String.format(Locale.US, "%.2f MB", exportedFile.length() / (1024f * 1024f))}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .testTag("master_export_inline_player")
                        )

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    try {
                                        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", exportedFile)
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "video/mp4")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Play Cinema Master"))
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            "Unable to open MP4 externally: ${e.message ?: "No compatible player found"}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = StudioBackground),
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PLAY MOVIE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    try {
                                        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", exportedFile)
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "video/mp4"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Cinema Master MP4"))
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            "Unable to share MP4: ${e.message ?: "No compatible app found"}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = StudioBackground),
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("SHARE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // TRIGGER MASTER RENDER BUTTON
        item {
            Button(
                onClick = {
                    val (w, h) = when {
                        selectedRes.contains("1920") -> 1920 to 1080
                        selectedRes.contains("3840") -> 3840 to 2160
                        else -> 1280 to 720
                    }
                    onStartRender(
                        CinemaRenderProfile(
                            width = w,
                            height = h,
                            fps = selectedFps,
                            bitRate = selectedBitrate * 1024 * 1024,
                            colorGrading = activePreset
                        )
                    )
                },
                enabled = !isRendering && clipsCount > 0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonGold,
                    contentColor = StudioBackground
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_master_render_button")
            ) {
                if (isRendering) {
                    CircularProgressIndicator(color = StudioBackground, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("RENDERING CINEMA MASTER...", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                } else {
                    Icon(Icons.Default.MovieFilter, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("RENDER & EXPORT MASTER MP4", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
            }
        }

        item { Spacer(Modifier.height(30.dp)) }
    }
}
