package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mayavi51.Phase51LegalMayaviUiState
import com.example.mayavi51.Phase51LegalMayaviViewModel
import com.example.ui.theme.*

@Composable
fun Phase51LegalMayaviScreen(
    onBack: () -> Unit,
    onNavigateModule: (String) -> Unit = {},
    viewModel: Phase51LegalMayaviViewModel = viewModel()
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var cameraPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraPermissionStatusNote by remember {
        mutableStateOf(
            if (cameraPermissionGranted) "Device Camera permission granted for guided Full-Body capture."
            else "Camera permission not yet requested — tap Request Camera or use Zero-Permission Photo Picker."
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraPermissionGranted = granted
        cameraPermissionStatusNote = if (granted) {
            "Camera permission granted! Follow 2.5m full-body framing guidance to capture 5 angles."
        } else {
            "Camera permission denied. You can still use the zero-permission Android Photo Picker."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.recordFullBodyCapture(
                subjectLabel = "Authorized Actor Picked",
                sourceType = "ZERO_PERMISSION_PHOTO_PICKER",
                photoUri = uri.toString()
            )
            cameraPermissionStatusNote = "Selected authorized media via zero-permission Android Photo Picker."
        }
    }

    val tabs = remember {
        listOf(
            MayaviTabSpec("Mayavi 14-Step", Icons.Default.AutoAwesome, "phase51_tab_0"),
            MayaviTabSpec("Legal & Play", Icons.Default.Gavel, "phase51_tab_1"),
            MayaviTabSpec("Char & Cam", Icons.Default.CameraAlt, "phase51_tab_2"),
            MayaviTabSpec("VFX & Sound", Icons.Default.MovieFilter, "phase51_tab_3"),
            MayaviTabSpec("Google & AI", Icons.Default.Hub, "phase51_tab_4"),
            MayaviTabSpec("Safety & Owner", Icons.Default.Shield, "phase51_tab_5")
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("phase51_legal_mayavi_screen")
    ) {
        val isExpanded = maxWidth >= 700.dp

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = StudioSurface,
                    modifier = Modifier.fillMaxHeight().testTag("phase51_tablet_nav_rail")
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("phase51_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CinemaGold)
                    }
                    Spacer(Modifier.height(8.dp))
                    tabs.forEachIndexed { idx, tab ->
                        NavigationRailItem(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = StudioBackground,
                                selectedTextColor = CinemaGold,
                                indicatorColor = CinemaGold,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Phase51HeaderBar(
                        state = state,
                        showBackButton = false,
                        onBack = onBack,
                        onNavigateModule = onNavigateModule,
                        onOpenSafetyTab = { selectedTab = 5 }
                    )
                    Spacer(Modifier.height(10.dp))
                    Phase51TabContent(
                        selectedTab = selectedTab,
                        state = state,
                        viewModel = viewModel,
                        cameraPermissionGranted = cameraPermissionGranted,
                        cameraStatusNote = cameraPermissionStatusNote,
                        onRequestCameraPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                        onLaunchPhotoPicker = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Phase51HeaderBar(
                    state = state,
                    showBackButton = true,
                    onBack = onBack,
                    onNavigateModule = onNavigateModule,
                    onOpenSafetyTab = { selectedTab = 5 }
                )
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = StudioSurface,
                    contentColor = CinemaGold,
                    edgePadding = 12.dp,
                    modifier = Modifier.testTag("phase51_phone_tabs")
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(tab.label, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal) },
                            icon = { Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(18.dp)) },
                            selectedContentColor = CinemaGold,
                            unselectedContentColor = TextSecondary,
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Phase51TabContent(
                        selectedTab = selectedTab,
                        state = state,
                        viewModel = viewModel,
                        cameraPermissionGranted = cameraPermissionGranted,
                        cameraStatusNote = cameraPermissionStatusNote,
                        onRequestCameraPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                        onLaunchPhotoPicker = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
            }
        }
    }
}

private data class MayaviTabSpec(
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
private fun Phase51HeaderBar(
    state: Phase51LegalMayaviUiState,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onNavigateModule: (String) -> Unit,
    onOpenSafetyTab: () -> Unit
) {
    val headerGradient = Brush.horizontalGradient(
        listOf(
            MaterialTheme.colorScheme.surfaceVariant,
            StudioSurface,
            MaterialTheme.colorScheme.surfaceContainerHigh
        )
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerGradient)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (showBackButton) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).testTag("phase51_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CinemaGold)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SUPREME LEGAL & MAYAVI AI STUDIO",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = CinemaGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "BIKASH AI STUDIO • Phase 51 • Owner: ${state.control.ownerName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AssistChip(
                onClick = onOpenSafetyTab,
                modifier = Modifier.testTag("phase51_ai_disclosed_chip"),
                label = {
                    Text(
                        text = if (state.control.emergencyShutdownActive) "HALTED" else "AI DISCLOSED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (state.control.emergencyShutdownActive) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        StudioBackground
                    },
                    labelColor = if (state.control.emergencyShutdownActive) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        NeonEmerald
                    }
                )
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = state.statusBanner,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("phase51_status_banner")
        )
        Spacer(Modifier.height(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            Phase51QuickNavChip("AI Brain", Icons.Default.Psychology) { onNavigateModule("AI_COMPANY_BRAIN") }
            Phase51QuickNavChip("Global Infra", Icons.Default.Dns) { onNavigateModule("GLOBAL_INFRA") }
            Phase51QuickNavChip("Premiere", Icons.Default.Movie) { onNavigateModule("GLOBAL_PREMIERE") }
            Phase51QuickNavChip("Finance CEO", Icons.Default.AccountBalance) { onNavigateModule("FINANCE_CEO") }
        }
    }
}

@Composable
private fun Phase51QuickNavChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    FilterChip(
        selected = false,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        leadingIcon = { Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp), tint = CyberCyan) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = StudioBackground,
            labelColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

@Composable
private fun Phase51TabContent(
    selectedTab: Int,
    state: Phase51LegalMayaviUiState,
    viewModel: Phase51LegalMayaviViewModel,
    cameraPermissionGranted: Boolean,
    cameraStatusNote: String,
    onRequestCameraPermission: () -> Unit,
    onLaunchPhotoPicker: () -> Unit
) {
    when (selectedTab) {
        0 -> MayaviMasterTransformTab(state = state, viewModel = viewModel)
        1 -> LegalAndPlayComplianceTab(state = state, viewModel = viewModel)
        2 -> CharacterGalleryAndFullBodyCamTab(
            state = state,
            viewModel = viewModel,
            cameraPermissionGranted = cameraPermissionGranted,
            cameraStatusNote = cameraStatusNote,
            onRequestCameraPermission = onRequestCameraPermission,
            onLaunchPhotoPicker = onLaunchPhotoPicker
        )
        3 -> CostumeEnvironmentAndSoundTab(state = state, viewModel = viewModel)
        4 -> GooglePartnershipAndAiModelsTab(state = state, viewModel = viewModel)
        else -> SafetyAndOwnerControlTab(state = state, viewModel = viewModel)
    }
}

@Composable
private fun MayaviMasterTransformTab(
    state: Phase51LegalMayaviUiState,
    viewModel: Phase51LegalMayaviViewModel
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("phase51_mayavi_hq_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, CinemaGold),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MAYAVI SUPREME CINEMATIC TRANSFORMATION STUDIO",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = CinemaGold
                    )
                    Text(
                        text = "Recommended First Step: Validate the 30-Second Original Pilot Film before scaling to a 90-minute feature. Original source is always preserved separately with reversible history & mandatory AI/manipulated-media disclosure.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Phase51MetricBadge("Runs: ${state.control.totalMasterTransformRuns}", CyberCyan)
                        Phase51MetricBadge("Scenes: ${state.scenes.size}", NeonGold)
                        Phase51MetricBadge("AI Models: ${state.aiModelProviders.size}", NeonEmerald)
                    }
                    Button(
                        onClick = { viewModel.runOneClickMayaviPilot() },
                        enabled = !state.isBusy && !state.control.emergencyShutdownActive,
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("phase51_one_click_mayavi_btn")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Run 14-Step Mayavi Transformation")
                        Spacer(Modifier.width(8.dp))
                        Text("ONE CLICK MAYAVI CINEMATIC TRANSFORMATION (30s PILOT)", fontWeight = FontWeight.ExtraBold)
                    }
                    if (state.control.lastMasterTransformReport.isNotBlank()) {
                        Surface(
                            color = StudioBackground,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.control.lastMasterTransformReport,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "ACTIVE FILM TRANSFORMATION PROJECTS (ORIGINAL PRESERVED)",
                style = MaterialTheme.typography.labelLarge,
                color = CyberCyan,
                fontWeight = FontWeight.Bold
            )
        }

        items(state.projects, key = { it.projectId }) { proj ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, if (proj.is30SecondPilotTest) NeonEmerald else MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = proj.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Phase51StatusPill(proj.honestStatus)
                    }
                    Text(
                        text = "Duration: ${proj.durationSeconds}s • 14-Step Progress: ${proj.current14StepIndex}/14 • Visual QC: ${proj.visualConsistencyQcScore}% • Audio QC: ${proj.audioSyncQcScore}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberCyan
                    )
                    Text(
                        text = "Original Preserved Separately: ${if (proj.originalSourcePreservedSeparately) "YES (${proj.originalSourceUri})" else "NO"} • History v${proj.reversibleHistoryVersion}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonEmerald
                    )
                    Text(
                        text = "AI Disclosure: ${proj.manipulatedMediaDisclosureText}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = proj.lastSnapshotNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (proj.is30SecondPilotTest) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.rollbackPilotToOriginal() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("phase51_rollback_pilot_btn")
                            ) {
                                Icon(Icons.Default.History, contentDescription = "Rollback to Original", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Rollback Original")
                            }
                            Button(
                                onClick = { viewModel.insertCharacterIntoFirstScene("CHAR_ADYA_ORIGINAL_AI") },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("phase51_insert_scene_btn")
                            ) {
                                Icon(Icons.Default.GroupAdd, contentDescription = "Insert Character into Scene", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Insert Scene 1")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "SCENE TRACKING, CONTINUITY & MULTI-CHARACTER TIMELINE",
                style = MaterialTheme.typography.labelLarge,
                color = CinemaGold,
                fontWeight = FontWeight.Bold
            )
        }

        items(state.scenes, key = { it.sceneTransformId }) { sc ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Scene ${sc.sceneNumber}: ${sc.sceneTitle} (${sc.timecodeRange})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = CinemaGold
                    )
                    Text("Detected: ${sc.detectedCharactersCsv} • Replaced: ${sc.replacedCharacterCode ?: "Original"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    if (sc.insertedCharactersCsv.isNotBlank()) {
                        Text("Inserted Multi-Characters: ${sc.insertedCharactersCsv}", style = MaterialTheme.typography.bodySmall, color = NeonEmerald)
                    }
                    Text("Lighting/Shadow: ${sc.lightingAndShadowMatchNote}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("Scale/Posture: ${sc.scaleAndPostureMatchNote} • Continuity: ${sc.continuityScorePercent}%", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                }
            }
        }
    }
}

@Composable
fun Phase51MetricBadge(text: String, color: Color) {
    Surface(
        color = StudioBackground,
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun Phase51StatusPill(status: String) {
    val color = when (status) {
        "IMPLEMENTED_AND_TESTED", "LIVE_AND_VERIFIED" -> NeonEmerald
        "LOCAL_OR_SIMULATED", "GRANT_APPLICATION_PREPARED" -> CyberCyan
        "GPU_MODEL_REQUIRED", "OWNER_APPROVAL_REQUIRED", "CONFIGURATION_REQUIRED" -> CinemaGold
        else -> MaterialTheme.colorScheme.error
    }
    Surface(
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = status.replace("_", " "),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
