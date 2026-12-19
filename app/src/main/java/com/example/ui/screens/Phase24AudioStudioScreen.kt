package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio24.AudioProviderStatus
import com.example.audio24.ElevenLabsVoiceProxyAdapter
import com.example.audio24.Phase24AudioViewModel
import com.example.audio24.Phase24UiState
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.components.Phase24Media3AudioPlayer
import com.example.ui.theme.*

private data class Phase24TabSpec(
    val index: Int,
    val label: String,
    val testTag: String,
    val icon: ImageVector
)

private val PHASE24_TABS = listOf(
    Phase24TabSpec(0, "Voice", "phase24_tab_voice", Icons.Default.RecordVoiceOver),
    Phase24TabSpec(1, "Music", "phase24_tab_music", Icons.Default.LibraryMusic),
    Phase24TabSpec(2, "Sound FX", "phase24_tab_sfx", Icons.Default.GraphicEq),
    Phase24TabSpec(3, "Lip-Sync", "phase24_tab_lipsync", Icons.Default.FaceRetouchingNatural),
    Phase24TabSpec(4, "Timeline", "phase24_tab_timeline", Icons.Default.ViewTimeline),
    Phase24TabSpec(5, "Workflow & API", "phase24_tab_workflow", Icons.Default.Security)
)

@Composable
fun Phase24AudioStudioScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentProjectId by viewModel.currentProjectId.collectAsStateWithLifecycle()
    val phase24Vm = remember(context) {
        Phase24AudioViewModel.createForContext(context, currentProjectId)
    }

    LaunchedEffect(currentProjectId) {
        phase24Vm.bindProject(currentProjectId)
    }

    Phase24AudioStudioContent(
        viewModel = phase24Vm,
        onNavigateBack = { viewModel.navigateTo(AppScreen.VOICE_LIPSYNC_CONTROL_ROOM) },
        onOpenVideoEngine = { viewModel.navigateTo(AppScreen.PHASE23_VIDEO_ENGINE) },
        onOpenFilmEditor = { viewModel.navigateTo(AppScreen.POST_PRODUCTION_STUDIO) },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Phase24AudioStudioContent(
    viewModel: Phase24AudioViewModel,
    onNavigateBack: () -> Unit,
    onOpenVideoEngine: () -> Unit,
    onOpenFilmEditor: () -> Unit,
    modifier: Modifier = Modifier,
    enableNativePlayerInTests: Boolean = true
) {
    BackHandler { onNavigateBack() }

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(DeepCharcoal)
            .testTag("phase24_audio_studio_screen"),
        containerColor = DeepCharcoal,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.phase24_audio_studio_title),
                            color = CinemaGold,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.phase24_audio_studio_subtitle),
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
                            .testTag("phase24_back_button")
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
                        onClick = { viewModel.refreshProviderStatuses() },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("phase24_refresh_providers_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh audio providers",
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
                        PHASE24_TABS.forEach { tab ->
                            NavigationRailItem(
                                selected = state.selectedTabIndex == tab.index,
                                onClick = { viewModel.selectTab(tab.index) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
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
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Phase24HeaderStatusBar(
                            state = state,
                            enableNativePlayer = enableNativePlayerInTests,
                            onSelectScene = viewModel::selectScene,
                            onClosePlayer = viewModel::clearPreviewAudio,
                            onDismissBanner = viewModel::clearBanner,
                            onOpenWorkflowApi = { viewModel.selectTab(5) }
                        )
                        Phase24TabRouter(
                            state = state,
                            viewModel = viewModel,
                            onOpenVideoEngine = onOpenVideoEngine,
                            onOpenFilmEditor = onOpenFilmEditor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScrollableTabRow(
                        selectedTabIndex = state.selectedTabIndex,
                        containerColor = ObsidianCore,
                        contentColor = CinemaGold,
                        edgePadding = 8.dp
                    ) {
                        PHASE24_TABS.forEach { tab ->
                            Tab(
                                selected = state.selectedTabIndex == tab.index,
                                onClick = { viewModel.selectTab(tab.index) },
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
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag(tab.testTag)
                            )
                        }
                    }
                    Phase24HeaderStatusBar(
                        state = state,
                        enableNativePlayer = enableNativePlayerInTests,
                        onSelectScene = viewModel::selectScene,
                        onClosePlayer = viewModel::clearPreviewAudio,
                        onDismissBanner = viewModel::clearBanner,
                        onOpenWorkflowApi = { viewModel.selectTab(5) }
                    )
                    Phase24TabRouter(
                        state = state,
                        viewModel = viewModel,
                        onOpenVideoEngine = onOpenVideoEngine,
                        onOpenFilmEditor = onOpenFilmEditor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    // Paid Cloud Generation Cost Approval Dialog
    state.pendingPaidJobRequest?.let { pending ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissPaidJobApproval() },
            containerColor = StudioSurface,
            title = {
                Text(
                    text = "Approve Paid Cloud Audio Job?",
                    color = CinemaGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pending.summaryTitle, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(pending.payloadDescription, color = TextSecondary, fontSize = 12.sp)
                    HorizontalDivider(color = StudioCardBorder)
                    val costText = if (pending.costEstimate.isVerifiedPricingAvailable && pending.costEstimate.estimatedCostUsd != null) {
                        "Verified Estimate: $${"%.4f".format(pending.costEstimate.estimatedCostUsd)} USD"
                    } else {
                        "Verified Provider Pricing Unavailable"
                    }
                    Text(costText, color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(pending.costEstimate.pricingDisclosure, color = TextSecondary, fontSize = 11.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmAndExecutePaidCloudJob() },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase24_confirm_paid_job_button")
                ) {
                    Text("Approve & Submit", color = DeepCharcoal, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { viewModel.dismissPaidJobApproval() },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase24_cancel_paid_job_button")
                ) {
                    Text("Cancel", color = TextPrimary)
                }
            }
        )
    }

    // Voice Cloning Explicit Consent Dialog
    state.cloningConsentTargetProfileId?.let { targetId ->
        var ownerName by remember(targetId) { mutableStateOf("") }
        var statement by remember(targetId) { mutableStateOf("") }
        var confirmed by remember(targetId) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { viewModel.dismissVoiceCloningConsentDialog() },
            containerColor = StudioSurface,
            title = {
                Text("Authorized Voice Cloning Consent", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Voice cloning is blocked unless an authorized provider (e.g. ElevenLabs via trusted HTTPS proxy) is READY and explicit written consent from the voice owner is recorded.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text("Voice Owner Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("phase24_cloning_owner_input")
                    )
                    OutlinedTextField(
                        value = statement,
                        onValueChange = { statement = it },
                        label = { Text("Written Consent Statement") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("phase24_cloning_statement_input")
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = confirmed,
                            onCheckedChange = { confirmed = it },
                            modifier = Modifier.testTag("phase24_cloning_consent_checkbox")
                        )
                        Text(
                            text = "I confirm explicit authorization and legal permission from the voice owner.",
                            color = TextPrimary,
                            fontSize = 11.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitVoiceCloningConsent(
                            profileId = targetId,
                            providerId = ElevenLabsVoiceProxyAdapter.PROVIDER_ID,
                            ownerName = ownerName,
                            statement = statement,
                            confirmed = confirmed
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("phase24_submit_cloning_consent_button")
                ) {
                    Text("Verify & Record", color = DeepCharcoal, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { viewModel.dismissVoiceCloningConsentDialog() },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Cancel", color = TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun Phase24HeaderStatusBar(
    state: Phase24UiState,
    enableNativePlayer: Boolean,
    onSelectScene: (Int) -> Unit,
    onClosePlayer: () -> Unit,
    onDismissBanner: () -> Unit,
    onOpenWorkflowApi: () -> Unit
) {
    val unconfiguredCount = state.providerStatuses.count { it.status == AudioProviderStatus.API_NOT_CONFIGURED }
    val readyCount = state.providerStatuses.count { it.status == AudioProviderStatus.READY }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Scene:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    (1..5).forEach { scene ->
                        FilterChip(
                            selected = state.selectedSceneNumber == scene,
                            onClick = { onSelectScene(scene) },
                            label = { Text("S$scene", fontSize = 11.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase24_scene_chip_$scene")
                        )
                    }
                }
                TextButton(
                    onClick = onOpenWorkflowApi,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase24_provider_summary_button")
                ) {
                    Text(
                        text = if (unconfiguredCount > 0) "$readyCount Ready • $unconfiguredCount Unconfigured" else "$readyCount Ready",
                        color = if (unconfiguredCount > 0) CinemaGold else NeonEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        state.activePreviewAudioPath?.let { path ->
            Phase24Media3AudioPlayer(
                audioFilePath = path,
                label = state.activePreviewLabel ?: "Audio Preview",
                onClose = onClosePlayer,
                enableNativePlayer = enableNativePlayer
            )
        }

        state.bannerMessage?.let { msg ->
            Surface(
                color = CharcoalElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase24_feedback_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = msg,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismissBanner,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss message", tint = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun Phase24TabRouter(
    state: Phase24UiState,
    viewModel: Phase24AudioViewModel,
    onOpenVideoEngine: () -> Unit,
    onOpenFilmEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (state.selectedTabIndex) {
            0 -> Phase24VoiceStudioTab(state = state, viewModel = viewModel)
            1 -> Phase24MusicComposerTab(state = state, viewModel = viewModel)
            2 -> Phase24SoundDesignTab(state = state, viewModel = viewModel)
            3 -> Phase24LipSyncTab(state = state, viewModel = viewModel, onOpenVideoEngine = onOpenVideoEngine)
            4 -> Phase24AudioTimelineTab(state = state, viewModel = viewModel)
            else -> Phase24WorkflowAndApiTab(
                state = state,
                viewModel = viewModel,
                onOpenVideoEngine = onOpenVideoEngine,
                onOpenFilmEditor = onOpenFilmEditor
            )
        }
    }
}
