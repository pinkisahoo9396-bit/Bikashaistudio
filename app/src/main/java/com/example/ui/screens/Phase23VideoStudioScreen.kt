package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.VideoAssetVaultEntity
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import com.example.video23.Phase23UiState
import com.example.video23.Phase23VideoViewModel
import com.example.video23.VideoProviderStatus

private data class Phase23TabSpec(
    val index: Int,
    val label: String,
    val testTag: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val PHASE23_TABS = listOf(
    Phase23TabSpec(0, "Studio", "phase23_tab_studio", Icons.Default.MovieCreation),
    Phase23TabSpec(1, "Scenes", "phase23_tab_scenes", Icons.Default.Theaters),
    Phase23TabSpec(2, "Queue", "phase23_tab_queue", Icons.Default.Schedule),
    Phase23TabSpec(3, "Vault", "phase23_tab_vault", Icons.Default.VideoLibrary),
    Phase23TabSpec(4, "Security", "phase23_tab_security", Icons.Default.Security)
)

@Composable
fun Phase23VideoStudioScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentProjectId by viewModel.currentProjectId.collectAsStateWithLifecycle()
    val phase23Vm = remember(context) {
        Phase23VideoViewModel.createForContext(context, currentProjectId)
    }

    LaunchedEffect(currentProjectId) {
        phase23Vm.bindProject(currentProjectId)
    }

    Phase23VideoStudioContent(
        viewModel = phase23Vm,
        onNavigateBack = { viewModel.navigateTo(AppScreen.VIDEO_STUDIO) },
        onOpenTimeline = { viewModel.navigateTo(AppScreen.TIMELINE_EDITOR) },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Phase23VideoStudioContent(
    viewModel: Phase23VideoViewModel,
    onNavigateBack: () -> Unit,
    onOpenTimeline: () -> Unit,
    modifier: Modifier = Modifier,
    enableNativePlayerInTests: Boolean = true
) {
    BackHandler { onNavigateBack() }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var clipToRename by remember { mutableStateOf<VideoAssetVaultEntity?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var clipToDelete by remember { mutableStateOf<VideoAssetVaultEntity?>(null) }

    val selectedProviderStatus = state.providerStatuses.firstOrNull { it.providerId == state.selectedProviderId }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(DeepCharcoal)
            .testTag("phase23_video_studio_screen"),
        containerColor = DeepCharcoal,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "REAL AI VIDEO ENGINE",
                            color = CinemaGold,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Phase 23 • Authorized Provider Control Center",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("phase23_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshProviderAvailability() },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("phase23_refresh_providers_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh provider status",
                            tint = CyberCyan
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianCore,
                    titleContentColor = TextPrimary
                )
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(DeepCharcoal)
        ) {
            val isExpanded = maxWidth >= 840.dp

            if (isExpanded) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = ObsidianCore,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        PHASE23_TABS.forEach { tab ->
                            NavigationRailItem(
                                selected = state.selectedTabIndex == tab.index,
                                onClick = { viewModel.selectTab(tab.index) },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, fontSize = 11.sp) },
                                modifier = Modifier.testTag(tab.testTag),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CinemaGold,
                                    selectedTextColor = CinemaGold,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                    indicatorColor = CharcoalElevated
                                )
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Phase23StatusStrip(
                            state = state,
                            selectedStatus = selectedProviderStatus?.status ?: VideoProviderStatus.API_NOT_CONFIGURED,
                            onDismissBanner = viewModel::clearBanner,
                            onOpenSecurity = { viewModel.selectTab(4) }
                        )
                        Phase23TabContent(
                            state = state,
                            viewModel = viewModel,
                            enableNativePlayerInTests = enableNativePlayerInTests,
                            onOpenTimeline = onOpenTimeline,
                            onRequestRename = { asset ->
                                clipToRename = asset
                                renameDraft = asset.title
                            },
                            onRequestDelete = { asset -> clipToDelete = asset }
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScrollableTabRow(
                        selectedTabIndex = state.selectedTabIndex,
                        containerColor = ObsidianBlack,
                        contentColor = CinemaGold,
                        edgePadding = 8.dp
                    ) {
                        PHASE23_TABS.forEach { tab ->
                            Tab(
                                selected = state.selectedTabIndex == tab.index,
                                onClick = { viewModel.selectTab(tab.index) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag(tab.testTag),
                                text = {
                                    Text(
                                        text = tab.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (state.selectedTabIndex == tab.index) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                selectedContentColor = CinemaGold,
                                unselectedContentColor = TextSecondary
                            )
                        }
                    }

                    Phase23StatusStrip(
                        state = state,
                        selectedStatus = selectedProviderStatus?.status ?: VideoProviderStatus.API_NOT_CONFIGURED,
                        onDismissBanner = viewModel::clearBanner,
                        onOpenSecurity = { viewModel.selectTab(4) }
                    )

                    Phase23TabContent(
                        state = state,
                        viewModel = viewModel,
                        enableNativePlayerInTests = enableNativePlayerInTests,
                        onOpenTimeline = onOpenTimeline,
                        onRequestRename = { asset ->
                            clipToRename = asset
                            renameDraft = asset.title
                        },
                        onRequestDelete = { asset -> clipToDelete = asset }
                    )
                }
            }
        }
    }

    // Paid Generation Cost Approval Confirmation Dialog (Task 3 / Task 10)
    val pendingReq = state.pendingPaidApprovalRequest
    val pendingCost = state.pendingCostEstimate
    if (pendingReq != null && pendingCost != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissPaidApprovalDialog,
            containerColor = ObsidianBlack,
            titleContentColor = CinemaGold,
            textContentColor = TextPrimary,
            modifier = Modifier.testTag("phase23_paid_approval_dialog"),
            title = {
                Text(
                    text = "Confirm Paid AI Video Generation",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Provider: ${pendingReq.providerId} (${pendingReq.modelId})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CyberCyan
                    )
                    Text(
                        text = "Output: ${pendingReq.generationKind.displayLabel} • ${pendingReq.durationSeconds}s • ${pendingReq.resolution} • ${pendingReq.aspectRatio}",
                        fontSize = 12.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = pendingCost.pricingDisclosure,
                        fontSize = 12.sp,
                        color = NeonAmber
                    )
                    Text(
                        text = "Paid cloud generation never executes without your explicit approval.",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmPaidGenerationAndSubmit,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = ObsidianCore),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase23_confirm_paid_submit_button")
                ) {
                    Text("Approve & Submit", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissPaidApprovalDialog,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Approved Clip Overwrite Protection Dialog (Task 7)
    val approvedClip = state.pendingApprovedOverwriteClip
    if (approvedClip != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissApprovedClipOverwrite,
            containerColor = ObsidianBlack,
            titleContentColor = NeonAmber,
            textContentColor = TextPrimary,
            modifier = Modifier.testTag("phase23_overwrite_approved_dialog"),
            title = { Text("Approved Scene Clip Protection", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "This scene already has an approved clip ('${approvedClip.title}', v${approvedClip.versionNumber}). " +
                        "Generating a new take will create a separate version and preserve history. Proceed?",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmApprovedClipOverwrite,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = ObsidianCore),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase23_confirm_overwrite_button")
                ) {
                    Text("Generate New Version", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissApprovedClipOverwrite,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Keep Approved Clip", color = TextSecondary)
                }
            }
        )
    }

    // Rename Clip Dialog (Task 9)
    val renameTarget = clipToRename
    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { clipToRename = null },
            containerColor = ObsidianBlack,
            titleContentColor = CinemaGold,
            textContentColor = TextPrimary,
            title = { Text("Rename Video Clip") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text("Clip Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase23_rename_clip_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameClip(renameTarget.assetId, renameDraft)
                        clipToRename = null
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Save Name")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { clipToRename = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Clip Confirmation Dialog (Task 9)
    val deleteTarget = clipToDelete
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { clipToDelete = null },
            containerColor = ObsidianBlack,
            titleContentColor = CrimsonRed,
            textContentColor = TextPrimary,
            modifier = Modifier.testTag("phase23_delete_clip_dialog"),
            title = { Text("Delete Video Clip?") },
            text = {
                Text(
                    text = "Permanently delete '${deleteTarget.title}' and its local MP4 file from the Asset Vault?",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteClipConfirmed(deleteTarget.assetId)
                        clipToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = TextPrimary),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase23_confirm_delete_clip_button")
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { clipToDelete = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun Phase23StatusStrip(
    state: Phase23UiState,
    selectedStatus: VideoProviderStatus,
    onDismissBanner: () -> Unit,
    onOpenSecurity: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = ObsidianBlack,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(
                1.dp,
                when (selectedStatus) {
                    VideoProviderStatus.READY -> NeonEmerald
                    VideoProviderStatus.API_NOT_CONFIGURED -> NeonAmber
                    VideoProviderStatus.QUOTA_EXCEEDED, VideoProviderStatus.FAILED -> CrimsonRed
                    else -> CyberCyan
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("phase23_provider_status_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STATUS: ${selectedStatus.displayLabel}",
                        color = if (selectedStatus == VideoProviderStatus.READY) NeonEmerald else NeonAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = if (state.backendConfig.backendBaseUrl.isBlank()) {
                            "Trusted HTTPS video backend not configured. Zero API secrets stored in APK."
                        } else {
                            "Backend: ${state.backendConfig.backendBaseUrl}"
                        },
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (selectedStatus != VideoProviderStatus.READY) {
                    TextButton(
                        onClick = onOpenSecurity,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Configure", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        val banner = state.bannerMessage
        if (!banner.isNullOrBlank()) {
            Surface(
                color = CharcoalElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase23_feedback_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = banner,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismissBanner,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss message",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Phase23TabContent(
    state: Phase23UiState,
    viewModel: Phase23VideoViewModel,
    enableNativePlayerInTests: Boolean,
    onOpenTimeline: () -> Unit,
    onRequestRename: (VideoAssetVaultEntity) -> Unit,
    onRequestDelete: (VideoAssetVaultEntity) -> Unit
) {
    when (state.selectedTabIndex) {
        0 -> Phase23StudioCreatorTab(state = state, viewModel = viewModel)
        1 -> Phase23ScenePipelineTab(state = state, viewModel = viewModel, onOpenTimeline = onOpenTimeline)
        2 -> Phase23JobQueueTab(state = state, viewModel = viewModel)
        3 -> Phase23AssetVaultTab(
            state = state,
            viewModel = viewModel,
            enableNativePlayerInTests = enableNativePlayerInTests,
            onOpenTimeline = onOpenTimeline,
            onRequestRename = onRequestRename,
            onRequestDelete = onRequestDelete
        )
        else -> Phase23BackendSecurityTab(state = state, viewModel = viewModel)
    }
}
