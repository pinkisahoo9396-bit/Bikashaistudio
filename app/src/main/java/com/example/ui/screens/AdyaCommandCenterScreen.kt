package com.example.ui.screens

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.models.*
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

@Composable
fun AdyaCommandCenterScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val processes by viewModel.automatedProcesses.collectAsStateWithLifecycle()
    val telemetry by viewModel.commandTelemetry.collectAsStateWithLifecycle()
    val sensorData by viewModel.sensorData.collectAsStateWithLifecycle()
    val storyboardShots by viewModel.storyboardShots.collectAsStateWithLifecycle()
    val activeStyle by viewModel.activeFilmStyle.collectAsStateWithLifecycle()
    val activeLightingStyle by viewModel.activeLightingStyle.collectAsStateWithLifecycle()
    val availableLightingStyles by viewModel.availableLightingStyles.collectAsStateWithLifecycle()
    val motionBlurState by viewModel.motionBlurState.collectAsStateWithLifecycle()
    val audioMixingState by viewModel.audioMixingState.collectAsStateWithLifecycle()
    val projectMetadata by viewModel.projectMetadata.collectAsStateWithLifecycle()
    val exportTemplates by viewModel.exportTemplates.collectAsStateWithLifecycle()
    val activeExportTemplateId by viewModel.activeExportTemplateId.collectAsStateWithLifecycle()
    val aiPartnerAgreements by viewModel.aiPartnerAgreements.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf(ProcessCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showNewJobDialog by remember { mutableStateOf(false) }

    val filteredProcesses = remember(processes, selectedCategory, searchQuery) {
        processes.filter { proc ->
            val matchesCategory = (selectedCategory == ProcessCategory.ALL || proc.category == selectedCategory)
            val matchesSearch = searchQuery.isBlank() ||
                    proc.name.contains(searchQuery, ignoreCase = true) ||
                    proc.targetAsset.contains(searchQuery, ignoreCase = true) ||
                    proc.description.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Banner
            item {
                CommandCenterHeader(
                    isTurboMode = telemetry.isTurboMode,
                    activeTasks = processes.count { it.status == ProcessStatus.RUNNING },
                    onToggleTurbo = { viewModel.toggleTurboMode() },
                    onPauseAll = { viewModel.pauseAllProcesses() },
                    onResumeAll = { viewModel.resumeAllProcesses() },
                    onNewJobClick = { showNewJobDialog = true }
                )
            }

            // Real-Time System Telemetry Gauges
            item {
                TelemetryOverviewGrid(
                    telemetry = telemetry,
                    sensorPitch = sensorData.pitch,
                    sensorRoll = sensorData.roll
                )
            }

            // Visual Storyboard Preview Module (Script-to-Cinema AI Sequence)
            item {
                VisualStoryboardPreviewModule(
                    storyboardShots = storyboardShots,
                    activeStyle = activeStyle,
                    onRegenerate = {
                        viewModel.generateFullMovieStoryboard(
                            scriptPrompt = "Command Center Auto-Direct",
                            style = activeStyle
                        )
                    },
                    onDirectShot = {
                        viewModel.navigateTo(com.example.ui.AppScreen.AI_STUDIO)
                    }
                )
            }

            // Lighting Cinematic Engine Module (AI Scene Synthesis Phase)
            item {
                LightingCinematicEngineModule(
                    activeLighting = activeLightingStyle,
                    availableStyles = availableLightingStyles,
                    onSelectStyle = { viewModel.selectLightingStyle(it) },
                    onUpdateVolumetric = { viewModel.updateLightingVolumetric(it) },
                    onUpdateKelvin = { viewModel.updateLightingKelvin(it) }
                )
            }

            // Cinematic Motion Blur Module (AI Scene Synthesis Phase)
            item {
                CinematicMotionBlurControlModule(
                    motionBlur = motionBlurState,
                    onToggle = { viewModel.toggleCinematicMotionBlur() },
                    onUpdateIntensity = { viewModel.updateMotionBlurIntensity(it) },
                    onSelectShutterAngle = { viewModel.setMotionBlurShutterAngle(it) }
                )
            }

            // Audio Mixing Engine Module (AI Scene Synthesis Phase)
            item {
                AudioMixingEngineModule(
                    audioMix = audioMixingState,
                    onUpdateBgmVolume = { viewModel.updateBgmVolume(it) },
                    onUpdateDialogueVolume = { viewModel.updateDialogueVolume(it) },
                    onUpdateSfxVolume = { viewModel.updateSfxVolume(it) },
                    onUpdateMasterVolume = { viewModel.updateMasterVolume(it) },
                    onToggleMute = { viewModel.toggleChannelMute(it) },
                    onToggleAutoDucking = { viewModel.toggleAutoDucking() },
                    onToggleDolbyAtmos = { viewModel.toggleDolbyAtmos() },
                    onToggleVocalClarity = { viewModel.toggleVocalClarity() },
                    onApplyPreset = { viewModel.applyAudioSoundscapePreset(it) }
                )
            }

            // Project Metadata Management Interface (Library Organization & Credits)
            item {
                ProjectMetadataManagementModule(
                    metadata = projectMetadata,
                    onUpdateMetadata = { title, director, date, prodComp, synopsis, category ->
                        viewModel.updateProjectMetadata(title, director, date, prodComp, synopsis, category)
                    },
                    onAddGenreTag = { viewModel.addGenreTag(it) },
                    onRemoveGenreTag = { viewModel.removeGenreTag(it) }
                )
            }

            // Cinematic Export Templates / Preset Manager Module
            item {
                CinematicExportTemplatesModule(
                    templates = exportTemplates,
                    activeTemplateId = activeExportTemplateId,
                    currentLighting = activeLightingStyle,
                    currentBlur = motionBlurState,
                    currentAudio = audioMixingState,
                    onApplyTemplate = { viewModel.applyExportTemplate(it) },
                    onSaveCurrentTemplate = { name, desc, cat ->
                        viewModel.saveCurrentAsExportTemplate(name, desc, cat)
                    },
                    onDeleteTemplate = { viewModel.deleteExportTemplate(it) }
                )
            }

            // AI Video Engine Company Partnership & 10% Revenue Share Agreement Hub
            item {
                AiVideoPartnershipModule(
                    agreements = aiPartnerAgreements,
                    onUpdateShare = { id, share -> viewModel.updateAiPartnerRevenueShare(id, share) },
                    onSignAgreement = { viewModel.signAiPartnerAgreement(it) },
                    onRequestToken = { viewModel.requestFreeAccessKey(it) },
                    onProposePartner = { name, engine, share ->
                        viewModel.addCustomAiPartner(name, engine, share)
                    }
                )
            }

            // Filter Tabs & Search
            item {
                CategoryFilterSection(
                    selectedCategory = selectedCategory,
                    processes = processes,
                    onSelectCategory = { selectedCategory = it }
                )
            }

            // Section Title
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ACTIVE AUTOMATED PIPELINES (${filteredProcesses.size})",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (telemetry.isTurboMode) AdyaNeonOrange else NeonEmerald)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (telemetry.isTurboMode) "TURBO: 2.4x" else "REAL-TIME SYNC",
                                color = TextPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Automated Processes List
            if (filteredProcesses.isEmpty()) {
                item {
                    EmptyProcessPlaceholder(selectedCategory = selectedCategory)
                }
            } else {
                items(
                    items = filteredProcesses,
                    key = { it.id }
                ) { process ->
                    AutomatedProcessCard(
                        process = process,
                        onToggleStatus = { viewModel.toggleProcess(process.id) }
                    )
                }
            }
        }

        // New Automated Job Dialog
        if (showNewJobDialog) {
            NewJobDialog(
                onDismiss = { showNewJobDialog = false },
                onDeployJob = { name, category, desc, asset ->
                    viewModel.queueNewJob(name, category, desc, asset)
                    showNewJobDialog = false
                }
            )
        }
    }
}

@Composable
private fun CommandCenterHeader(
    isTurboMode: Boolean,
    activeTasks: Int,
    onToggleTurbo: () -> Unit,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onNewJobClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(16.dp)),
        color = StudioSurface,
        shape = RoundedCornerShape(16.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(
                listOf(AdyaCyberCyan.copy(alpha = 0.7f), AdyaQuantumPurple.copy(alpha = 0.7f))
            )
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(AdyaElectricRed, AdyaNeonOrange)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Dashboard,
                            contentDescription = "Command Center",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "ADYA AI COMMAND CENTER",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "Automated Render, Scene Synthesis & Asset Engine",
                            color = AdyaCyberCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Master Online Status Pill
                Surface(
                    color = NeonEmerald.copy(alpha = 0.15f * pulseGlow + 0.1f),
                    shape = RoundedCornerShape(20.dp),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = Brush.linearGradient(listOf(NeonEmerald, CyberCyan))
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(NeonEmerald)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "$activeTasks ACTIVE",
                            color = NeonEmerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Quick Actions Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Turbo Mode Toggle Button
                Button(
                    onClick = onToggleTurbo,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("turbo_boost_toggle"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTurboMode) AdyaNeonOrange else StudioSurfaceVariant
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (isTurboMode) Icons.Default.Bolt else Icons.Default.FlashOn,
                        contentDescription = "Turbo",
                        tint = if (isTurboMode) Color.White else AdyaNeonOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isTurboMode) "TURBO ACTIVE" else "BOOST TURBO",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isTurboMode) Color.White else TextPrimary
                    )
                }

                // Pause / Resume All
                OutlinedButton(
                    onClick = { if (activeTasks > 0) onPauseAll() else onResumeAll() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pause_resume_all_button"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (activeTasks > 0) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Toggle",
                        tint = CinemaGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (activeTasks > 0) "Pause All" else "Resume",
                        fontSize = 11.sp,
                        color = CinemaGold,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // New Job Dispatch
                Button(
                    onClick = onNewJobClick,
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("new_automated_job_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdyaCyberCyan
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddCircle,
                        contentDescription = "New Job",
                        tint = StudioBackground,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "+ Queue Job",
                        fontSize = 11.sp,
                        color = StudioBackground,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryOverviewGrid(
    telemetry: CommandTelemetry,
    sensorPitch: Float,
    sensorRoll: Float
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // GPU Compute
        TelemetryMetricCard(
            modifier = Modifier.weight(1f),
            title = "GPU RENDER",
            value = "${telemetry.gpuLoadPercent}%",
            subValue = "${telemetry.renderThroughputFps} FPS 4K",
            icon = Icons.Default.Memory,
            accentColor = CyberCyan,
            progress = telemetry.gpuLoadPercent / 100f
        )

        // Neural NPU
        TelemetryMetricCard(
            modifier = Modifier.weight(1f),
            title = "NEURAL NPU",
            value = "${telemetry.npuNeuralTflops} TF",
            subValue = "${telemetry.activeWorkers} Threads",
            icon = Icons.Default.AutoAwesome,
            accentColor = AdyaQuantumPurple,
            progress = 0.88f
        )

        // Memory / Buffer
        TelemetryMetricCard(
            modifier = Modifier.weight(1f),
            title = "RAM CACHE",
            value = "${telemetry.ramAllocatedMb}M",
            subValue = "${telemetry.totalTasksCompleted} Done",
            icon = Icons.Default.Storage,
            accentColor = CinemaGold,
            progress = (telemetry.ramAllocatedMb / 4096f).coerceIn(0f, 1f)
        )
    }
}

@Composable
private fun TelemetryMetricCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subValue: String,
    icon: ImageVector,
    accentColor: Color,
    progress: Float
) {
    Surface(
        modifier = modifier,
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.verticalGradient(
                listOf(accentColor.copy(alpha = 0.4f), Color.Transparent)
            )
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(13.dp)
                )
            }

            Text(
                text = value,
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )

            // Mini Progress bar
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = accentColor,
                trackColor = StudioSurfaceVariant
            )

            Text(
                text = subValue,
                color = accentColor,
                fontSize = 8.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun CategoryFilterSection(
    selectedCategory: ProcessCategory,
    processes: List<AutomatedProcess>,
    onSelectCategory: (ProcessCategory) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProcessCategory.values().forEach { category ->
            val isSelected = category == selectedCategory
            val count = if (category == ProcessCategory.ALL) {
                processes.size
            } else {
                processes.count { it.category == category }
            }

            val categoryColor = when (category) {
                ProcessCategory.ALL -> CinemaGold
                ProcessCategory.BACKGROUND_RENDERING -> CyberCyan
                ProcessCategory.SCENE_SYNTHESIS -> AdyaQuantumPurple
                ProcessCategory.ASSET_INGESTION -> AdyaNeonOrange
                ProcessCategory.SENSOR_SYNC -> NeonEmerald
                ProcessCategory.HEALING -> AdyaElectricRed
            }

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectCategory(category) }
                    .testTag("filter_category_${category.name.lowercase()}"),
                color = if (isSelected) categoryColor.copy(alpha = 0.22f) else StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = Brush.linearGradient(
                        if (isSelected) listOf(categoryColor, categoryColor.copy(alpha = 0.5f))
                        else listOf(StudioCardBorder, StudioCardBorder)
                    )
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val iconVector = when (category) {
                        ProcessCategory.ALL -> Icons.Default.Hub
                        ProcessCategory.BACKGROUND_RENDERING -> Icons.Default.MovieFilter
                        ProcessCategory.SCENE_SYNTHESIS -> Icons.Default.AutoAwesome
                        ProcessCategory.ASSET_INGESTION -> Icons.Default.CloudDownload
                        ProcessCategory.SENSOR_SYNC -> Icons.Default.Sensors
                        ProcessCategory.HEALING -> Icons.Default.Security
                    }

                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = if (isSelected) categoryColor else TextMuted,
                        modifier = Modifier.size(14.dp)
                    )

                    Text(
                        text = category.label,
                        color = if (isSelected) TextPrimary else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )

                    Surface(
                        color = if (isSelected) categoryColor else StudioSurfaceVariant,
                        shape = CircleShape
                    ) {
                        Text(
                            text = count.toString(),
                            color = if (isSelected) Color.Black else TextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutomatedProcessCard(
    process: AutomatedProcess,
    onToggleStatus: () -> Unit
) {
    val categoryColor = when (process.category) {
        ProcessCategory.ALL -> CinemaGold
        ProcessCategory.BACKGROUND_RENDERING -> CyberCyan
        ProcessCategory.SCENE_SYNTHESIS -> AdyaQuantumPurple
        ProcessCategory.ASSET_INGESTION -> AdyaNeonOrange
        ProcessCategory.SENSOR_SYNC -> NeonEmerald
        ProcessCategory.HEALING -> AdyaElectricRed
    }

    val animatedProgress by animateFloatAsState(
        targetValue = process.progress,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "progress_${process.id}"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("process_card_${process.id}"),
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(
                listOf(categoryColor.copy(alpha = 0.5f), StudioCardBorder)
            )
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Category Tag, Target Asset, and Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = categoryColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = process.category.label.uppercase(),
                            color = categoryColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = "•  ${process.targetAsset}",
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }

                // Process Status Badge
                Surface(
                    color = when (process.status) {
                        ProcessStatus.RUNNING -> categoryColor.copy(alpha = 0.2f)
                        ProcessStatus.PAUSED -> CinemaGold.copy(alpha = 0.2f)
                        ProcessStatus.COMPLETED -> NeonEmerald.copy(alpha = 0.2f)
                        ProcessStatus.QUEUED -> TextMuted.copy(alpha = 0.2f)
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = process.status.label.uppercase(),
                        color = when (process.status) {
                            ProcessStatus.RUNNING -> categoryColor
                            ProcessStatus.PAUSED -> CinemaGold
                            ProcessStatus.COMPLETED -> NeonEmerald
                            ProcessStatus.QUEUED -> TextSecondary
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // Process Title & Description
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = process.name,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = process.description,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }

            // Real-Time Animated Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${(animatedProgress * 100).toInt()}%",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (process.status == ProcessStatus.COMPLETED) "COMPLETE" else "ETA: ${process.etaSeconds}s",
                            color = if (process.status == ProcessStatus.COMPLETED) NeonEmerald else TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = "${process.allocatedThreads} THREADS",
                        color = categoryColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Custom Gradient Progress Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(StudioSurfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(categoryColor.copy(alpha = 0.8f), categoryColor)
                                )
                            )
                    )
                }
            }

            // Footer: Real-time speed telemetry and Play/Pause control
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = "Speed",
                        tint = categoryColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = process.speedMetric,
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Interactive Toggle Button (Pause/Resume/Restart)
                IconButton(
                    onClick = onToggleStatus,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .background(StudioSurfaceVariant)
                        .testTag("process_action_${process.id}")
                ) {
                    Icon(
                        imageVector = when (process.status) {
                            ProcessStatus.RUNNING -> Icons.Default.Pause
                            ProcessStatus.PAUSED -> Icons.Default.PlayArrow
                            ProcessStatus.COMPLETED -> Icons.Default.Replay
                            ProcessStatus.QUEUED -> Icons.Default.PlayArrow
                        },
                        contentDescription = "Action",
                        tint = if (process.status == ProcessStatus.COMPLETED) NeonEmerald else categoryColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyProcessPlaceholder(selectedCategory: ProcessCategory) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = NeonEmerald,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "All pipelines in ${selectedCategory.label} completed",
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Use '+ Queue Job' to dispatch an automated task to the engine.",
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun NewJobDialog(
    onDismiss: () -> Unit,
    onDeployJob: (name: String, category: ProcessCategory, desc: String, targetAsset: String) -> Unit
) {
    var jobName by remember { mutableStateOf("4K HDR Neural Render") }
    var selectedCat by remember { mutableStateOf(ProcessCategory.BACKGROUND_RENDERING) }
    var targetAsset by remember { mutableStateOf("Master Film Climax - 60 FPS") }
    var description by remember { mutableStateOf("Autonomous multi-pass neural frame synthesis and HDR tone mapping.") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp)),
            color = StudioSurface,
            shape = RoundedCornerShape(16.dp),
            border = CardDefaults.outlinedCardBorder().copy(
                brush = Brush.horizontalGradient(listOf(AdyaCyberCyan, AdyaQuantumPurple))
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "QUEUE AUTOMATED JOB",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Preset Chips
                Text(
                    text = "QUICK PRESETS",
                    color = TextSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PresetJobChip("8K CineRender") {
                        jobName = "8K Ultra Multi-Pass CineRender"
                        selectedCat = ProcessCategory.BACKGROUND_RENDERING
                        targetAsset = "Sequence 05 - Master 8K"
                        description = "Ultra high-definition render with ray-traced shadows and lossless AV1."
                    }
                    PresetJobChip("Neural Scene") {
                        jobName = "Neural Scene Synthesis #09"
                        selectedCat = ProcessCategory.SCENE_SYNTHESIS
                        targetAsset = "Scene 09: Himalayan Temple"
                        description = "Volumetric snow simulation with realistic cinematic lighting."
                    }
                    PresetJobChip("Wardrobe Rig") {
                        jobName = "Neural Dress & Mesh Rigging"
                        selectedCat = ProcessCategory.ASSET_INGESTION
                        targetAsset = "Heroine Wardrobe: Silk Saree"
                        description = "Synthesizing 33-point body skeletal landmarks and high-res fabric uv maps."
                    }
                    PresetJobChip("Voice Dubbing") {
                        jobName = "Bikash Voice Clone Synthesis"
                        selectedCat = ProcessCategory.ASSET_INGESTION
                        targetAsset = "Odia + Hindi Climax Dialogue"
                        description = "Synthesizing Bikash Kumar Naik's authoritative vocal model into audio stems."
                    }
                }

                // Job Name
                OutlinedTextField(
                    value = jobName,
                    onValueChange = { jobName = it },
                    label = { Text("Job Name", fontSize = 11.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("job_name_input"),
                    singleLine = true
                )

                // Target Asset
                OutlinedTextField(
                    value = targetAsset,
                    onValueChange = { targetAsset = it },
                    label = { Text("Target Asset / Scene", fontSize = 11.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("job_target_asset_input"),
                    singleLine = true
                )

                // Category Selector
                Text(
                    text = "CATEGORY: ${selectedCat.label}",
                    color = AdyaCyberCyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant)
                    ) {
                        Text("Cancel", color = TextSecondary, fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            if (jobName.isNotBlank() && targetAsset.isNotBlank()) {
                                onDeployJob(jobName, selectedCat, description, targetAsset)
                            }
                        },
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("deploy_job_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = AdyaCyberCyan)
                    ) {
                        Text("Deploy to Engine", color = StudioBackground, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetJobChip(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            color = AdyaCyberCyan,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

// =========================================================================
// VISUAL STORYBOARD PREVIEW MODULE (SCRIPT-TO-CINEMA THUMBNAIL SEQUENCES)
// =========================================================================

@Composable
private fun VisualStoryboardPreviewModule(
    storyboardShots: List<StoryboardShot>,
    activeStyle: FilmStylePreset,
    onRegenerate: () -> Unit,
    onDirectShot: (StoryboardShot) -> Unit
) {
    var selectedShotId by remember(storyboardShots) {
        mutableStateOf(storyboardShots.firstOrNull()?.id ?: "")
    }
    val currentShot = storyboardShots.find { it.id == selectedShotId } ?: storyboardShots.firstOrNull()

    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        shape = RoundedCornerShape(12.dp),
        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
            brush = Brush.horizontalGradient(listOf(CinemaGold.copy(alpha = 0.8f), AdyaCyberCyan.copy(alpha = 0.8f)))
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("visual_storyboard_preview_module")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Brush.linearGradient(listOf(AdyaElectricRed, CinemaGold))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Script-to-Cinema",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "SCRIPT-TO-CINEMA STORYBOARD PREVIEW",
                            color = TextPrimary,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "Mayaavi AI Engine • 100% Character Consistency • 6-DoF Sensor Motion",
                            color = CinemaGold,
                            fontSize = 8.sp
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        color = AdyaCyberCyan.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "${storyboardShots.size} SHOTS",
                            color = AdyaCyberCyan,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }

                    IconButton(
                        onClick = onRegenerate,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("regenerate_command_center_storyboard_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Regenerate Storyboard Sequence",
                            tint = CinemaGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Film Style & Biometric Lock Badges Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Style: ", color = TextSecondary, fontSize = 8.sp)
                        Text(activeStyle.title, color = CinemaGold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Aspect Ratio: ", color = TextSecondary, fontSize = 8.sp)
                        Text(activeStyle.aspectRatio, color = AdyaCyberCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    color = NeonEmerald.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = "Locked", tint = NeonEmerald, modifier = Modifier.size(10.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Identity: 100% Biometric Locked", color = NeonEmerald, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Visual Thumbnail Sequences Horizontal Strip
            Text(
                text = "NEURAL CINEMATIC THUMBNAIL SEQUENCES (TAP TO INSPECT)",
                color = TextSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("command_center_storyboard_strip"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                storyboardShots.forEach { shot ->
                    val isSelected = (shot.id == selectedShotId)
                    StoryboardThumbnailCard(
                        shot = shot,
                        isSelected = isSelected,
                        onClick = { selectedShotId = shot.id }
                    )
                }
            }

            // Selected Shot Detailed Inspector
            if (currentShot != null) {
                SelectedShotInspectorCard(
                    shot = currentShot,
                    onDirectShot = { onDirectShot(currentShot) }
                )
            }
        }
    }
}

@Composable
private fun StoryboardThumbnailCard(
    shot: StoryboardShot,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val gradientBrush = getBackgroundGradientForShot(shot.background)

    Card(
        modifier = Modifier
            .width(180.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .testTag("storyboard_thumb_${shot.id}"),
        shape = RoundedCornerShape(8.dp),
        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
            brush = if (isSelected) {
                Brush.horizontalGradient(listOf(AdyaNeonOrange, CinemaGold))
            } else {
                Brush.horizontalGradient(listOf(StudioCardBorder, StudioCardBorder))
            },
            width = if (isSelected) 2.dp else 1.dp
        ),
        colors = CardDefaults.cardColors(containerColor = StudioBackground)
    ) {
        Column {
            // Simulated 16:9 / Anamorphic Frame with dynamic gradient and camera overlays
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .background(gradientBrush)
            ) {
                // Letterbox black bars (simulating 2.39:1 / 16:9 cinema frame)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(Color.Black.copy(alpha = 0.75f))
                        .align(Alignment.TopCenter)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(Color.Black.copy(alpha = 0.75f))
                        .align(Alignment.BottomCenter)
                )

                // Top Scene Tag & Shot Counter
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 10.dp)
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Text(
                            text = "S${shot.sceneNumber}:SHOT ${shot.shotNumber}",
                            color = CinemaGold,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }

                    Surface(
                        color = NeonEmerald.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = "Lock", tint = NeonEmerald, modifier = Modifier.size(7.dp))
                            Text(" 100%", color = NeonEmerald, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Center Composition Graphic (Lens / Subject Visual Wireframe)
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = when {
                            shot.shotType.contains("Low Angle", ignoreCase = true) -> Icons.Default.VerticalAlignTop
                            shot.shotType.contains("Macro", ignoreCase = true) -> Icons.Default.CenterFocusStrong
                            shot.shotType.contains("Two-Shot", ignoreCase = true) -> Icons.Default.People
                            shot.shotType.contains("Drone", ignoreCase = true) -> Icons.Default.Flight
                            else -> Icons.Default.Videocam
                        },
                        contentDescription = "Composition",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = shot.shotType.take(16),
                        color = Color.White,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Bottom Camera Motion Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 10.dp)
                        .align(Alignment.BottomStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Text(
                            text = shot.cameraMotion.take(15) + "...",
                            color = AdyaCyberCyan,
                            fontSize = 7.sp,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = "00:0${shot.shotNumber * 3}s",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 7.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Thumbnail Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isSelected) StudioSurfaceVariant else StudioSurface)
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = shot.title,
                    color = if (isSelected) CinemaGold else TextPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = shot.background.take(24),
                    color = TextSecondary,
                    fontSize = 7.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SelectedShotInspectorCard(
    shot: StoryboardShot,
    onDirectShot: () -> Unit
) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
            brush = Brush.horizontalGradient(listOf(StudioCardBorder, CinemaGold.copy(alpha = 0.4f)))
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_shot_inspector")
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = AdyaElectricRed,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "INSPECTOR: SCENE ${shot.sceneNumber} • SHOT ${shot.shotNumber}",
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = shot.title,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onDirectShot,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("direct_in_mayaavi_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.MovieFilter,
                        contentDescription = "Direct",
                        tint = Color.Black,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Direct Shot", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Dialogue Box
            Surface(
                color = StudioBackground,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Dialogue Script (Voice Clone Synced):",
                            color = AdyaCyberCyan,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Bikash Voice Clone",
                            color = RoyalPurple,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = shot.dialogueScript,
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                }
            }

            // Specs Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Text("Lens & Framing", color = TextSecondary, fontSize = 7.sp)
                        Text(shot.shotType, color = CinemaGold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Text("Sensor Motion Angle", color = TextSecondary, fontSize = 7.sp)
                        Text(shot.cameraMotion, color = AdyaCyberCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // VFX & Actor tags
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(color = CinemaGold.copy(alpha = 0.15f), shape = RoundedCornerShape(4.dp)) {
                    Text("Actor: ${shot.characterLocked}", color = CinemaGold, fontSize = 7.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                }
                Surface(color = RoyalPurple.copy(alpha = 0.15f), shape = RoundedCornerShape(4.dp)) {
                    Text("Wardrobe: ${shot.wardrobe}", color = RoyalPurple, fontSize = 7.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                }
                Surface(color = NeonEmerald.copy(alpha = 0.15f), shape = RoundedCornerShape(4.dp)) {
                    Text("VFX: ${shot.vfxNotes.take(28)}...", color = NeonEmerald, fontSize = 7.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                }
            }
        }
    }
}

private fun getBackgroundGradientForShot(background: String): Brush {
    return when {
        background.contains("Night City", ignoreCase = true) -> Brush.linearGradient(
            listOf(Color(0xFF0F172A), Color(0xFF1E3A8A), Color(0xFF06B6D4), Color(0xFF020617))
        )
        background.contains("Palace", ignoreCase = true) -> Brush.linearGradient(
            listOf(Color(0xFF451A03), Color(0xFFB45309), Color(0xFFF59E0B), Color(0xFF78350F))
        )
        background.contains("Desert", ignoreCase = true) -> Brush.linearGradient(
            listOf(Color(0xFF7C2D12), Color(0xFFEA580C), Color(0xFFF97316), Color(0xFF431407))
        )
        background.contains("Alps", ignoreCase = true) -> Brush.linearGradient(
            listOf(Color(0xFF312E81), Color(0xFF6366F1), Color(0xFFA855F7), Color(0xFF1E1B4B))
        )
        background.contains("Cyberpunk", ignoreCase = true) -> Brush.linearGradient(
            listOf(Color(0xFF030712), Color(0xFF701A75), Color(0xFF06B6D4), Color(0xFF1E1B4B))
        )
        else -> Brush.linearGradient(
            listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF0284C7), Color(0xFF0F172A))
        )
    }
}

@Composable
fun LightingCinematicEngineModule(
    activeLighting: LightingStyle,
    availableStyles: List<LightingStyle>,
    onSelectStyle: (LightingStyle) -> Unit,
    onUpdateVolumetric: (Float) -> Unit,
    onUpdateKelvin: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lighting_cinematic_engine_module"),
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(activeLighting.accentColorHex).copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(activeLighting.accentColorHex).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LightMode,
                            contentDescription = "Lighting Cinematic Engine",
                            tint = Color(activeLighting.accentColorHex),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "LIGHTING CINEMATIC ENGINE",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Surface(
                                color = CinemaGold.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.5.dp, CinemaGold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "AI Scene Synthesis Phase",
                                    color = CinemaGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Multi-pass ray-traced photon bouncing, volumetric fog & spectral color grading",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }

                // Ray-traced Bounces telemetry badge
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, StudioCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(NeonEmerald)
                        )
                        Text(
                            text = "${activeLighting.rayTracedBounces} Bounces",
                            color = NeonEmerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Active Style Banner Preview Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color(activeLighting.accentColorHex).copy(alpha = 0.35f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(getLightingGradient(activeLighting))
                        .padding(12.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeLighting.name,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = Color.Black.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${activeLighting.colorTemperatureKelvin}K",
                                    color = Color(activeLighting.accentColorHex),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "${activeLighting.category} • Fill Ratio ${activeLighting.fillRatio} • Key Angle ${activeLighting.keyLightAngleDegrees}°",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Text(
                            text = activeLighting.cinematicDescription,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )

                        // Param Pill Badges
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ParamPillBadge("Volumetric Fog: ${(activeLighting.volumetricDensity * 100).toInt()}%")
                            ParamPillBadge("Rim Light: ${(activeLighting.rimLightIntensity * 100).toInt()}%")
                            ParamPillBadge("Shadow Hardness: ${(activeLighting.shadowHardness * 100).toInt()}%")
                            ParamPillBadge("Prompt: ${activeLighting.promptTag}")
                        }
                    }
                }
            }

            // Presets Horizontal Row (1-Click Selection)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "SELECT CINEMATIC LIGHTING PRESET (ONE-CLICK):",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableStyles.forEach { style ->
                        val isSelected = style.id == activeLighting.id
                        val accent = Color(style.accentColorHex)

                        Surface(
                            modifier = Modifier
                                .width(150.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectStyle(style) }
                                .testTag("lighting_style_${style.id}"),
                            color = if (isSelected) StudioSurfaceVariant else StudioSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 0.5.dp,
                                color = if (isSelected) accent else StudioCardBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    if (isSelected) {
                                        Surface(
                                            color = accent.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "ACTIVE",
                                                color = accent,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = style.name,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )

                                Text(
                                    text = "${style.colorTemperatureKelvin}K • ${style.category}",
                                    color = TextMuted,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )

                                Text(
                                    text = style.cinematicDescription,
                                    color = TextSecondary,
                                    fontSize = 8.5.sp,
                                    lineHeight = 11.sp,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }

            // Live Fine-Tuning Sliders
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = StudioSurfaceVariant,
                border = BorderStroke(0.5.dp, StudioCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "LIVE SCENE SYNTHESIS PARAMETERS:",
                        color = TextMuted,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )

                    // Volumetric Fog Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Volumetric Atmosphere Fog Density",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                            Text(
                                text = "${(activeLighting.volumetricDensity * 100).toInt()}%",
                                color = Color(activeLighting.accentColorHex),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = activeLighting.volumetricDensity,
                            onValueChange = onUpdateVolumetric,
                            valueRange = 0.0f..1.0f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .testTag("volumetric_fog_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = Color(activeLighting.accentColorHex),
                                activeTrackColor = Color(activeLighting.accentColorHex)
                            )
                        )
                    }

                    // Color Temp Kelvin Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Color Temperature (Kelvin Spectrum)",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                            Text(
                                text = "${activeLighting.colorTemperatureKelvin}K",
                                color = Color(activeLighting.accentColorHex),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = activeLighting.colorTemperatureKelvin.toFloat(),
                            onValueChange = { onUpdateKelvin(it.toInt()) },
                            valueRange = 1800f..10000f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .testTag("color_kelvin_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = Color(activeLighting.accentColorHex),
                                activeTrackColor = Color(activeLighting.accentColorHex)
                            )
                        )
                    }
                }
            }

            // Apply Button & Live Feedback Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onSelectStyle(activeLighting) },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("apply_lighting_to_synthesis_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = AdyaNeonOrange),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Apply ${activeLighting.name} to Scene Synthesis",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "⚡ Actively linked to 'proc-scene-synth' (Neural Scene Synthesis & Extrapolation) pipeline & Storyboard VFX notes.",
                color = TextMuted,
                fontSize = 9.sp
            )
        }
    }
}

@Composable
private fun ParamPillBadge(label: String) {
    Surface(
        color = Color.Black.copy(alpha = 0.5f),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f))
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 9.sp,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

private fun getLightingGradient(style: LightingStyle): Brush {
    return when (style.id) {
        "noir" -> Brush.linearGradient(
            listOf(Color(0xFF111827), Color(0xFF1F2937), Color(0xFF374151), Color(0xFF030712))
        )
        "golden_hour" -> Brush.linearGradient(
            listOf(Color(0xFF78350F), Color(0xFFB45309), Color(0xFFD97706), Color(0xFF451A03))
        )
        "scifi_neon" -> Brush.linearGradient(
            listOf(Color(0xFF0F172A), Color(0xFF0369A1), Color(0xFF701A75), Color(0xFF083344))
        )
        "volumetric_moonlight" -> Brush.linearGradient(
            listOf(Color(0xFF0F172A), Color(0xFF1E3A8A), Color(0xFF1E293B), Color(0xFF020617))
        )
        "high_key_studio" -> Brush.linearGradient(
            listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF475569), Color(0xFF0F172A))
        )
        "ember_firelight" -> Brush.linearGradient(
            listOf(Color(0xFF7C2D12), Color(0xFFC2410C), Color(0xFF9A3412), Color(0xFF431407))
        )
        else -> Brush.linearGradient(
            listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF0284C7), Color(0xFF0F172A))
        )
    }
}

@Composable
fun CinematicMotionBlurControlModule(
    motionBlur: CinematicMotionBlurState,
    onToggle: () -> Unit,
    onUpdateIntensity: (Float) -> Unit,
    onSelectShutterAngle: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cinematic_motion_blur_module"),
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (motionBlur.isEnabled) AdyaCyberCyan.copy(alpha = 0.6f) else StudioCardBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with Switch Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (motionBlur.isEnabled) AdyaCyberCyan.copy(alpha = 0.2f)
                                else StudioSurfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SlowMotionVideo,
                            contentDescription = "Cinematic Motion Blur",
                            tint = if (motionBlur.isEnabled) AdyaCyberCyan else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "CINEMATIC MOTION BLUR",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Surface(
                                color = if (motionBlur.isEnabled) AdyaCyberCyan.copy(alpha = 0.18f) else StudioSurfaceVariant,
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.5.dp, if (motionBlur.isEnabled) AdyaCyberCyan.copy(alpha = 0.5f) else StudioCardBorder)
                            ) {
                                Text(
                                    text = if (motionBlur.isEnabled) "Optical Flow Active" else "Bypassed",
                                    color = if (motionBlur.isEnabled) AdyaCyberCyan else TextMuted,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "AI Scene Synthesis Phase • Natural 180° Rotary Shutter Motion Smoothing",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }

                // Toggle Switch
                Switch(
                    checked = motionBlur.isEnabled,
                    onCheckedChange = { onToggle() },
                    modifier = Modifier.testTag("cinematic_motion_blur_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AdyaCyberCyan,
                        uncheckedThumbColor = TextMuted,
                        uncheckedTrackColor = StudioSurfaceVariant
                    )
                )
            }

            AnimatedVisibility(
                visible = motionBlur.isEnabled,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Active Status Highlight Banner
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, AdyaCyberCyan.copy(alpha = 0.35f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF032B44),
                                            Color(0xFF063B5D),
                                            Color(0xFF0F172A)
                                        )
                                    )
                                )
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = motionBlur.presetName,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        color = AdyaCyberCyan.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(0.5.dp, AdyaCyberCyan)
                                    ) {
                                        Text(
                                            text = "${(motionBlur.intensity * 100).toInt()}% Intensity • ${motionBlur.shutterAngleDegrees}°",
                                            color = AdyaCyberCyan,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = motionBlur.description,
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ParamPillBadge("Optical Flow: ${motionBlur.opticalFlowSubsamples} Subsamples")
                                    ParamPillBadge("Rotary Shutter: ${motionBlur.shutterAngleDegrees}° Angle")
                                    ParamPillBadge("6-DoF Sensor Coupled")
                                }
                            }
                        }
                    }

                    // Shutter Angle Presets (One-Click)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ROTARY SHUTTER ANGLE PRESETS (ONE-CLICK):",
                            color = TextMuted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val shutterPresets = listOf(
                                Triple(90, "90° Action Crisp", "Fast action / minimal blur"),
                                Triple(180, "180° Cinema Standard", "Hollywood 24FPS natural motion"),
                                Triple(270, "270° Fluid Dream", "Dreamy fluid camera pans"),
                                Triple(360, "360° Max Streak", "Full exposure speed streaks")
                            )

                            shutterPresets.forEach { (angle, title, desc) ->
                                val isSelected = motionBlur.shutterAngleDegrees == angle
                                Surface(
                                    modifier = Modifier
                                        .width(140.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectShutterAngle(angle) }
                                        .testTag("motion_blur_shutter_$angle"),
                                    color = if (isSelected) StudioSurfaceVariant else StudioSurface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 0.5.dp,
                                        color = if (isSelected) AdyaCyberCyan else StudioCardBorder
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${angle}°",
                                                color = if (isSelected) AdyaCyberCyan else TextPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (isSelected) {
                                                Surface(
                                                    color = AdyaCyberCyan.copy(alpha = 0.2f),
                                                    shape = RoundedCornerShape(3.dp)
                                                ) {
                                                    Text(
                                                        text = "ACTIVE",
                                                        color = AdyaCyberCyan,
                                                        fontSize = 7.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = title.replace("${angle}° ", ""),
                                            color = if (isSelected) TextPrimary else TextSecondary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = desc,
                                            color = TextMuted,
                                            fontSize = 8.sp,
                                            lineHeight = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Intensity Slider Control
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = StudioSurfaceVariant,
                        border = BorderStroke(0.5.dp, StudioCardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Motion Blur Intensity",
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Sub-pixel temporal vector blending magnitude",
                                        color = TextSecondary,
                                        fontSize = 8.5.sp
                                    )
                                }
                                Surface(
                                    color = AdyaCyberCyan.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "${(motionBlur.intensity * 100).toInt()}%",
                                        color = AdyaCyberCyan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Slider(
                                value = motionBlur.intensity,
                                onValueChange = onUpdateIntensity,
                                valueRange = 0.0f..1.0f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(28.dp)
                                    .testTag("motion_blur_intensity_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = AdyaCyberCyan,
                                    activeTrackColor = AdyaCyberCyan,
                                    inactiveTrackColor = StudioCardBorder
                                )
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("0% Sharp", color = TextMuted, fontSize = 8.5.sp)
                                Text("50% Filmic (180°)", color = TextSecondary, fontSize = 8.5.sp)
                                Text("100% Maximum Streak", color = TextMuted, fontSize = 8.5.sp)
                            }

                            // Visual Shutter Streak Preview
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(StudioBackground)
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                val streakWidthFraction = (motionBlur.intensity * 0.9f + 0.1f).coerceIn(0.1f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(streakWidthFraction)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    AdyaCyberCyan.copy(alpha = 0.1f),
                                                    AdyaCyberCyan.copy(alpha = 0.8f),
                                                    AdyaCyberCyan
                                                )
                                            )
                                        )
                                )
                            }
                        }
                    }
                }
            }

            if (!motionBlur.isEnabled) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = StudioSurfaceVariant,
                    border = BorderStroke(0.5.dp, StudioCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = "Motion Blur Bypassed",
                                color = TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Zero temporal shutter drag. AI Scene Synthesis renders pin-sharp individual frames.",
                                color = TextMuted,
                                fontSize = 8.5.sp
                            )
                        }
                    }
                }
            }

            Text(
                text = "⚡ Actively controls AI Scene Synthesis pipeline ('proc-scene-synth') optical flow velocity vectors.",
                color = TextMuted,
                fontSize = 9.sp
            )
        }
    }
}

@Composable
fun AudioMixingEngineModule(
    audioMix: AudioMixingEngineState,
    onUpdateBgmVolume: (Float) -> Unit,
    onUpdateDialogueVolume: (Float) -> Unit,
    onUpdateSfxVolume: (Float) -> Unit,
    onUpdateMasterVolume: (Float) -> Unit,
    onToggleMute: (AudioChannelType) -> Unit,
    onToggleAutoDucking: () -> Unit,
    onToggleDolbyAtmos: () -> Unit,
    onToggleVocalClarity: () -> Unit,
    onApplyPreset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("audio_mixing_engine_module"),
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, RoyalPurple.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(RoyalPurple.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Audiotrack,
                            contentDescription = "Audio Mixing Engine",
                            tint = RoyalPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "AUDIO MIXING ENGINE",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Surface(
                                color = CinemaGold.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.5.dp, CinemaGold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "AI Scene Synthesis Phase",
                                    color = CinemaGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Real-time DSP Balancing: Background Music, Dialogue Presence & SFX Foley",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }

                // Master Preset Badge
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, StudioCardBorder)
                ) {
                    Text(
                        text = audioMix.activeSoundscapePreset,
                        color = RoyalPurple,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Quick Soundscape Preset Selector (One-Click)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "SELECT SCENE SOUNDSCAPE PRESET (ONE-CLICK):",
                    color = TextMuted,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val presets = listOf(
                        "Cinematic Blockbuster 7.1",
                        "Intimate Dialogue Focus",
                        "High-Energy Action SFX",
                        "Lyrical Bollywood Melody"
                    )

                    presets.forEach { preset ->
                        val isSelected = audioMix.activeSoundscapePreset == preset
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onApplyPreset(preset) }
                                .testTag("audio_preset_${preset.replace(" ", "_")}"),
                            color = if (isSelected) StudioSurfaceVariant else StudioSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 0.5.dp,
                                color = if (isSelected) RoyalPurple else StudioCardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) RoyalPurple else TextMuted)
                                )
                                Text(
                                    text = preset,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            // DSP Feature Toggles (Smart Ducking, Dolby Atmos, Vocal Clarity)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DspToggleChip(
                    label = "Smart Dialogue Ducking",
                    isActive = audioMix.isAutoDuckingEnabled,
                    onClick = onToggleAutoDucking,
                    activeColor = CinemaGold
                )
                DspToggleChip(
                    label = "7.1 Dolby Atmos Surround",
                    isActive = audioMix.isDolbyAtmosSurround,
                    onClick = onToggleDolbyAtmos,
                    activeColor = AdyaCyberCyan
                )
                DspToggleChip(
                    label = "AI Vocal Clarity (+3dB)",
                    isActive = audioMix.isVocalClarityBoost,
                    onClick = onToggleVocalClarity,
                    activeColor = NeonEmerald
                )
            }

            // Real-Time 3 Channel Mixing Faders
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // 1. Background Music (BGM) Channel
                AudioChannelFaderStrip(
                    channelName = "Background Music (BGM)",
                    channelType = AudioChannelType.BGM,
                    volume = audioMix.bgmChannel.volume,
                    isMuted = audioMix.bgmChannel.isMuted,
                    accentColor = AdyaQuantumPurple,
                    sliderTestTag = "audio_bgm_slider",
                    muteTestTag = "audio_bgm_mute_btn",
                    onVolumeChange = onUpdateBgmVolume,
                    onToggleMute = { onToggleMute(AudioChannelType.BGM) }
                )

                // 2. Dialogue & Voiceover Channel
                AudioChannelFaderStrip(
                    channelName = "Dialogue & Actor Speech",
                    channelType = AudioChannelType.DIALOGUE,
                    volume = audioMix.dialogueChannel.volume,
                    isMuted = audioMix.dialogueChannel.isMuted,
                    accentColor = CinemaGold,
                    sliderTestTag = "audio_dialogue_slider",
                    muteTestTag = "audio_dialogue_mute_btn",
                    onVolumeChange = onUpdateDialogueVolume,
                    onToggleMute = { onToggleMute(AudioChannelType.DIALOGUE) }
                )

                // 3. Sound Effects (SFX & Foley) Channel
                AudioChannelFaderStrip(
                    channelName = "Sound Effects (SFX / Foley)",
                    channelType = AudioChannelType.SFX,
                    volume = audioMix.sfxChannel.volume,
                    isMuted = audioMix.sfxChannel.isMuted,
                    accentColor = NeonEmerald,
                    sliderTestTag = "audio_sfx_slider",
                    muteTestTag = "audio_sfx_mute_btn",
                    onVolumeChange = onUpdateSfxVolume,
                    onToggleMute = { onToggleMute(AudioChannelType.SFX) }
                )
            }

            // Master Output Fader & TruePeak Limiter
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = StudioSurfaceVariant,
                border = BorderStroke(0.5.dp, StudioCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "MASTER OUTPUT BUS",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Surface(
                                color = if (audioMix.isMasterMuted) AdyaElectricRed.copy(alpha = 0.2f) else NeonEmerald.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (audioMix.isMasterMuted) "MUTED" else "ACTIVE",
                                    color = if (audioMix.isMasterMuted) AdyaElectricRed else NeonEmerald,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${(audioMix.masterVolume * 100).toInt()}%",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { onToggleMute(AudioChannelType.MASTER) }
                                    .testTag("audio_master_mute_btn"),
                                color = if (audioMix.isMasterMuted) AdyaElectricRed else StudioSurface,
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.5.dp, if (audioMix.isMasterMuted) AdyaElectricRed else StudioCardBorder)
                            ) {
                                Text(
                                    text = if (audioMix.isMasterMuted) "UNMUTE" else "MUTE",
                                    color = if (audioMix.isMasterMuted) Color.White else TextMuted,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Slider(
                        value = audioMix.masterVolume,
                        onValueChange = onUpdateMasterVolume,
                        valueRange = 0.0f..1.0f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .testTag("audio_master_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = StudioCardBorder
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "-0.2 dBFS Peak Safe • ${audioMix.sampleRateKhz} kHz / 24-bit Broadcast PCM",
                            color = TextMuted,
                            fontSize = 8.5.sp
                        )
                        Text(
                            text = "Limiter Active",
                            color = NeonEmerald,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Text(
                text = "⚡ Real-time synchronization: Controls timeline audio/voice stems & updates Neural Scene Synthesis pipeline.",
                color = TextMuted,
                fontSize = 9.sp
            )
        }
    }
}

@Composable
private fun AudioChannelFaderStrip(
    channelName: String,
    channelType: AudioChannelType,
    volume: Float,
    isMuted: Boolean,
    accentColor: Color,
    sliderTestTag: String,
    muteTestTag: String,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = StudioSurfaceVariant,
        border = BorderStroke(0.5.dp, StudioCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isMuted) TextMuted else accentColor)
                    )
                    Text(
                        text = channelName,
                        color = if (isMuted) TextMuted else TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isMuted) "0% (Muted)" else "${(volume * 100).toInt()}%",
                        color = if (isMuted) TextMuted else accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onToggleMute() }
                            .testTag(muteTestTag),
                        color = if (isMuted) AdyaElectricRed else StudioSurface,
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(0.5.dp, if (isMuted) AdyaElectricRed else StudioCardBorder)
                    ) {
                        Text(
                            text = if (isMuted) "UNMUTE" else "MUTE",
                            color = if (isMuted) Color.White else TextMuted,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Slider(
                value = volume,
                onValueChange = onVolumeChange,
                valueRange = 0.0f..1.0f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .testTag(sliderTestTag),
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = StudioCardBorder
                )
            )

            // Live LED VU Meter Bar Simulation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(StudioBackground),
                contentAlignment = Alignment.CenterStart
            ) {
                val meterFraction = if (isMuted) 0.0f else (volume * 0.95f).coerceIn(0.05f, 1.0f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(meterFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    NeonEmerald,
                                    NeonEmerald,
                                    CinemaGold,
                                    if (volume > 0.85f) AdyaElectricRed else CinemaGold
                                )
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun DspToggleChip(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    activeColor: Color
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClick() },
        color = if (isActive) activeColor.copy(alpha = 0.15f) else StudioSurfaceVariant,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(
            width = if (isActive) 1.dp else 0.5.dp,
            color = if (isActive) activeColor else StudioCardBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (isActive) activeColor else TextMuted)
            )
            Text(
                text = label,
                color = if (isActive) activeColor else TextSecondary,
                fontSize = 9.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
fun ProjectMetadataManagementModule(
    metadata: CinematicProjectMetadata,
    onUpdateMetadata: (String, String, String, String, String, String) -> Unit,
    onAddGenreTag: (String) -> Unit,
    onRemoveGenreTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isEditingDetails by remember { mutableStateOf(false) }
    var customTagInput by remember { mutableStateOf("") }

    var editTitle by remember(metadata) { mutableStateOf(metadata.projectTitle) }
    var editDirector by remember(metadata) { mutableStateOf(metadata.directorCredit) }
    var editDate by remember(metadata) { mutableStateOf(metadata.productionDate) }
    var editCompany by remember(metadata) { mutableStateOf(metadata.productionCompany) }
    var editCategory by remember(metadata) { mutableStateOf(metadata.libraryCategory) }
    var editSynopsis by remember(metadata) { mutableStateOf(metadata.synopsis) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("project_metadata_module"),
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CinemaGold.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Movie,
                            contentDescription = "Project Metadata Management",
                            tint = CinemaGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "PROJECT METADATA & LIBRARY",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Surface(
                                color = CinemaGold.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.5.dp, CinemaGold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = metadata.libraryCategory,
                                    color = CinemaGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Custom Genre Tags, Production Dates & Director Credits for Studio Cataloging",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }

                // Edit Toggle Button
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { isEditingDetails = !isEditingDetails }
                        .testTag("edit_metadata_toggle_btn"),
                    color = if (isEditingDetails) CinemaGold else StudioSurfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(0.5.dp, if (isEditingDetails) CinemaGold else StudioCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isEditingDetails) Icons.Default.Check else Icons.Default.Edit,
                            contentDescription = null,
                            tint = if (isEditingDetails) StudioBackground else CinemaGold,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isEditingDetails) "Done" else "Edit Details",
                            color = if (isEditingDetails) StudioBackground else TextPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Current Metadata Overview Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.35f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF332005),
                                    Color(0xFF452203),
                                    Color(0xFF0F172A)
                                )
                            )
                        )
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = metadata.projectTitle,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = CinemaGold.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.5.dp, CinemaGold)
                            ) {
                                Text(
                                    text = metadata.certificationRating,
                                    color = CinemaGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Director: ${metadata.directorCredit}",
                                color = CinemaGold,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Prod Date: ${metadata.productionDate}",
                                color = TextSecondary,
                                fontSize = 10.5.sp
                            )
                        }

                        Text(
                            text = "Studio: ${metadata.productionCompany} • ${metadata.releaseWindow}",
                            color = TextMuted,
                            fontSize = 9.5.sp
                        )

                        Text(
                            text = metadata.synopsis,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            // Custom Genre Tags Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CUSTOM GENRE TAGS (${metadata.genreTags.size} ATTACHED):",
                        color = TextMuted,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Click ✕ to remove tag",
                        color = TextMuted,
                        fontSize = 8.5.sp
                    )
                }

                // Attached Genre Tags Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    metadata.genreTags.forEach { tag ->
                        Surface(
                            color = CinemaGold.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.5.dp, CinemaGold.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = tag,
                                    color = CinemaGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .clickable { onRemoveGenreTag(tag) }
                                        .testTag("remove_genre_${tag}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove $tag",
                                        tint = CinemaGold,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Add Custom Tag Input Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customTagInput,
                        onValueChange = { customTagInput = it },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("custom_genre_input"),
                        placeholder = { Text("Add custom tag (e.g. Space Opera, Neo-Noir)...", fontSize = 10.sp, color = TextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CinemaGold,
                            unfocusedBorderColor = StudioCardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = CinemaGold
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Button(
                        onClick = {
                            if (customTagInput.isNotBlank()) {
                                onAddGenreTag(customTagInput)
                                customTagInput = ""
                            }
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_custom_genre_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = StudioBackground,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Add Tag",
                            color = StudioBackground,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Quick Suggested Tags
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "QUICK-ATTACH SUGGESTED GENRES:",
                        color = TextMuted,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SUGGESTED_GENRE_TAGS.filterNot { tag ->
                            metadata.genreTags.any { it.equals(tag, ignoreCase = true) }
                        }.forEach { tag ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onAddGenreTag(tag) }
                                    .testTag("suggested_genre_${tag}"),
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.5.dp, StudioCardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = tag,
                                        color = TextSecondary,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Expandable Metadata Editor Form
            AnimatedVisibility(
                visible = isEditingDetails,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = StudioSurfaceVariant,
                    border = BorderStroke(0.5.dp, StudioCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "EDIT PRODUCTION METADATA & CREDITS:",
                            color = CinemaGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )

                        // Project Title
                        Column {
                            Text("Project Title", color = TextSecondary, fontSize = 9.sp)
                            OutlinedTextField(
                                value = editTitle,
                                onValueChange = { editTitle = it },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("project_title_input"),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CinemaGold,
                                    unfocusedBorderColor = StudioCardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                        }

                        // Director Credits
                        Column {
                            Text("Director Credits", color = TextSecondary, fontSize = 9.sp)
                            OutlinedTextField(
                                value = editDirector,
                                onValueChange = { editDirector = it },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("director_credit_input"),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CinemaGold,
                                    unfocusedBorderColor = StudioCardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                        }

                        // Production Date
                        Column {
                            Text("Production Date (YYYY-MM-DD)", color = TextSecondary, fontSize = 9.sp)
                            OutlinedTextField(
                                value = editDate,
                                onValueChange = { editDate = it },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("production_date_input"),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CinemaGold,
                                    unfocusedBorderColor = StudioCardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                        }

                        // Production Studio / Company
                        Column {
                            Text("Production Studio / Company", color = TextSecondary, fontSize = 9.sp)
                            OutlinedTextField(
                                value = editCompany,
                                onValueChange = { editCompany = it },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("production_company_input"),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CinemaGold,
                                    unfocusedBorderColor = StudioCardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                        }

                        // Library Organization Category
                        Column {
                            Text("Library Organization Category", color = TextSecondary, fontSize = 9.sp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val categories = listOf("Master Feature Films", "Theatrical Teasers", "Series & Episodes", "Archive Vault")
                                categories.forEach { cat ->
                                    val isSelected = editCategory == cat
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { editCategory = cat }
                                            .testTag("category_${cat.replace(" ", "_")}"),
                                        color = if (isSelected) CinemaGold.copy(alpha = 0.2f) else StudioSurface,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(0.5.dp, if (isSelected) CinemaGold else StudioCardBorder)
                                    ) {
                                        Text(
                                            text = cat,
                                            color = if (isSelected) CinemaGold else TextSecondary,
                                            fontSize = 9.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Synopsis
                        Column {
                            Text("Cinematic Synopsis", color = TextSecondary, fontSize = 9.sp)
                            OutlinedTextField(
                                value = editSynopsis,
                                onValueChange = { editSynopsis = it },
                                modifier = Modifier.fillMaxWidth().height(64.dp).testTag("project_synopsis_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CinemaGold,
                                    unfocusedBorderColor = StudioCardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                        }

                        // Save Button
                        Button(
                            onClick = {
                                onUpdateMetadata(editTitle, editDirector, editDate, editCompany, editSynopsis, editCategory)
                                isEditingDetails = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .testTag("save_project_metadata_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = null,
                                tint = StudioBackground,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Save & Sync to Studio Library",
                                color = StudioBackground,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Text(
                text = "⚡ Real-time synchronization: Attaches metadata to master package, Censor Certificate & PaAbStream library.",
                color = TextMuted,
                fontSize = 9.sp
            )
        }
    }
}

@Composable
fun CinematicExportTemplatesModule(
    templates: List<CinematicExportTemplate>,
    activeTemplateId: String?,
    currentLighting: LightingStyle,
    currentBlur: CinematicMotionBlurState,
    currentAudio: AudioMixingEngineState,
    onApplyTemplate: (String) -> Unit,
    onSaveCurrentTemplate: (String, String, String) -> Unit,
    onDeleteTemplate: (String) -> Unit
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var saveName by remember { mutableStateOf("") }
    var saveDesc by remember { mutableStateOf("") }
    var saveCategory by remember { mutableStateOf("Creator Custom") }

    val categories = remember(templates) {
        listOf("All") + templates.map { it.category }.distinct()
    }

    val filteredTemplates = remember(templates, selectedCategoryFilter) {
        if (selectedCategoryFilter == "All") templates
        else templates.filter { it.category == selectedCategoryFilter }
    }

    Surface(
        color = StudioCardBackground,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cinematic_export_templates_module")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CinemaGold.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = CinemaGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "CINEMATIC EXPORT TEMPLATES",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "Preset Manager: Lighting + Blur + Audio Mixing Multi-Project Consistency",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }

                Button(
                    onClick = {
                        saveName = "Template ${templates.size + 1} (${currentLighting.name.take(12)})"
                        saveDesc = "Custom template based on ${currentLighting.name}, ${currentBlur.presetName} & ${currentAudio.activeSoundscapePreset}"
                        showSaveDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("save_current_as_template_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = StudioBackground,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Save Current",
                        color = StudioBackground,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { category ->
                    val isSelected = category == selectedCategoryFilter
                    Surface(
                        color = if (isSelected) CinemaGold.copy(alpha = 0.2f) else StudioSurfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) CinemaGold else Color.Transparent
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedCategoryFilter = category }
                    ) {
                        Text(
                            text = category,
                            color = if (isSelected) CinemaGold else TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Save Template Dialog / Expandable Form
            if (showSaveDialog) {
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SAVE CURRENT SYNTHESIS AS TEMPLATE",
                                color = CinemaGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )

                            IconButton(
                                onClick = { showSaveDialog = false },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cancel",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Snapshot summary
                        Surface(
                            color = StudioCardBackground,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "Current Setup Snapshot:",
                                    color = TextMuted,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "• Lighting: ${currentLighting.name} (${currentLighting.colorTemperatureKelvin}K, ${(currentLighting.volumetricDensity * 100).toInt()}% Vol)",
                                    color = TextSecondary,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "• Motion Blur: ${currentBlur.presetName} (${(currentBlur.intensity * 100).toInt()}%, ${currentBlur.shutterAngleDegrees}° Shutter)",
                                    color = TextSecondary,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "• Audio Mix: BGM ${(currentAudio.bgmChannel.volume * 100).toInt()}% | Dialogue ${(currentAudio.dialogueChannel.volume * 100).toInt()}% | SFX ${(currentAudio.sfxChannel.volume * 100).toInt()}% [${currentAudio.activeSoundscapePreset}]",
                                    color = TextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        OutlinedTextField(
                            value = saveName,
                            onValueChange = { saveName = it },
                            label = { Text("Template Name", fontSize = 10.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("template_name_input"),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = TextPrimary),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CinemaGold,
                                unfocusedBorderColor = StudioCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        OutlinedTextField(
                            value = saveDesc,
                            onValueChange = { saveDesc = it },
                            label = { Text("Template Description / Notes", fontSize = 10.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("template_desc_input"),
                            singleLine = false,
                            maxLines = 2,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = TextPrimary),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CinemaGold,
                                unfocusedBorderColor = StudioCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        OutlinedTextField(
                            value = saveCategory,
                            onValueChange = { saveCategory = it },
                            label = { Text("Category (e.g., Hollywood Sci-Fi, Bollywood Drama, Action)", fontSize = 10.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("template_category_input"),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = TextPrimary),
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
                            TextButton(
                                onClick = { showSaveDialog = false }
                            ) {
                                Text("Cancel", color = TextSecondary, fontSize = 11.sp)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    if (saveName.isNotBlank()) {
                                        onSaveCurrentTemplate(saveName, saveDesc, saveCategory)
                                        showSaveDialog = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("confirm_save_template_btn")
                            ) {
                                Text("Register Template", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Templates Cards List
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                filteredTemplates.forEach { template ->
                    val isActive = template.id == activeTemplateId

                    Surface(
                        color = if (isActive) CinemaGold.copy(alpha = 0.08f) else StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isActive) CinemaGold else StudioCardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Top Row: Title, Category & Active Badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = template.name,
                                            color = if (isActive) CinemaGold else TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Surface(
                                            color = StudioCardBackground,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = template.category,
                                                color = TextSecondary,
                                                fontSize = 9.sp,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }

                                        if (template.isBuiltIn) {
                                            Surface(
                                                color = NeonCyan.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "MASTER",
                                                    color = NeonCyan,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = template.description,
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 2
                                    )
                                }

                                if (isActive) {
                                    Surface(
                                        color = CinemaGold,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "ACTIVE",
                                            color = StudioBackground,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            // Specs Grid Badges
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = StudioCardBackground,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Text(text = "💡 ${template.lightingKelvin}K • ${(template.lightingVolumetric * 100).toInt()}% Vol", color = AdyaNeonOrange, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Surface(
                                    color = StudioCardBackground,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Text(text = "🌀 ${template.motionBlurShutterAngle}° Blur (${(template.motionBlurIntensity * 100).toInt()}%)", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Surface(
                                    color = StudioCardBackground,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Text(text = "🔊 BGM ${(template.audioBgmVolume * 100).toInt()}% | Dlg ${(template.audioDialogueVolume * 100).toInt()}% | SFX ${(template.audioSfxVolume * 100).toInt()}%", color = NeonEmerald, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                if (template.audioDolbyAtmos) {
                                    Surface(
                                        color = StudioCardBackground,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(text = "🎧 Atmos 7.1", color = TextPrimary, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp))
                                    }
                                }
                            }

                            // Action Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Created: ${template.creationTimestamp}",
                                    color = TextMuted,
                                    fontSize = 9.sp
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (!template.isBuiltIn) {
                                        OutlinedButton(
                                            onClick = { onDeleteTemplate(template.id) },
                                            modifier = Modifier
                                                .height(30.dp)
                                                .testTag("delete_template_${template.id}"),
                                            shape = RoundedCornerShape(6.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TrackSubtitleColor),
                                            border = BorderStroke(1.dp, TrackSubtitleColor.copy(alpha = 0.5f))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Delete", fontSize = 9.sp)
                                        }
                                    }

                                    Button(
                                        onClick = { onApplyTemplate(template.id) },
                                        modifier = Modifier
                                            .height(30.dp)
                                            .testTag("apply_template_${template.id}"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isActive) NeonEmerald else CinemaGold
                                        ),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isActive) Icons.Default.Check else Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = StudioBackground,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isActive) "Applied & Active" else "Apply Template",
                                            color = StudioBackground,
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

            Text(
                text = "💡 Export Templates enforce full audio-visual consistency across episodes, trailers and full feature films.",
                color = TextMuted,
                fontSize = 9.sp
            )
        }
    }
}

@Composable
fun AiVideoPartnershipModule(
    agreements: List<AiVideoPartnerAgreement>,
    onUpdateShare: (String, Float) -> Unit,
    onSignAgreement: (String) -> Unit,
    onRequestToken: (String) -> Unit,
    onProposePartner: (String, String, Float) -> Unit
) {
    var showProposeDialog by remember { mutableStateOf(false) }
    var newCompanyName by remember { mutableStateOf("") }
    var newEngineModel by remember { mutableStateOf("") }
    var newRevenueShare by remember { mutableFloatStateOf(10.0f) }

    Surface(
        color = StudioCardBackground,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_video_partnership_module")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonCyan.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Handshake,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "AI VIDEO ENGINE PARTNERSHIP & 10% REVENUE SHARE HUB",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = "समझौता & फ्री एक्सेस: 10% Royalties for 100% Free Enterprise Video Synthesis",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }

                Button(
                    onClick = { showProposeDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("propose_ai_partner_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = StudioBackground,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "New Samjhauta",
                        color = StudioBackground,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // High-Level KPI Summary Banner
            Surface(
                color = StudioSurfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "GUARANTEED ROYALTY", color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        Text(text = "10.0% Commercial Share", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(text = "Paid to Partner AI Studios", color = TextSecondary, fontSize = 8.sp)
                    }

                    Box(modifier = Modifier.width(1.dp).height(28.dp).background(StudioCardBorder))

                    Column {
                        Text(text = "ACCESS LEVEL", color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        Text(text = "100% FREE ACCESS", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(text = "Zero Token Cost / Uncapped", color = TextSecondary, fontSize = 8.sp)
                    }

                    Box(modifier = Modifier.width(1.dp).height(28.dp).background(StudioCardBorder))

                    Column {
                        Text(text = "ACTIVE CONTRACTS", color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        Text(text = "${agreements.size} AI Studios", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(text = "Runway, Sora, Luma, Kling, Veo", color = TextSecondary, fontSize = 8.sp)
                    }
                }
            }

            // Propose Partner Dialog / Form
            if (showProposeDialog) {
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PROPOSE NEW AI VIDEO COMPANY SAMJHAUTA",
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )

                            IconButton(
                                onClick = { showProposeDialog = false },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cancel",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = newCompanyName,
                            onValueChange = { newCompanyName = it },
                            label = { Text("AI Company Name (e.g., Pika Labs, Midjourney Video, ByteDance)", fontSize = 10.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_partner_name_input"),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = TextPrimary),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = StudioCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        OutlinedTextField(
                            value = newEngineModel,
                            onValueChange = { newEngineModel = it },
                            label = { Text("AI Video Engine Model (e.g., Pika 2.0 HD, MagicVideo 4K)", fontSize = 10.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_partner_engine_input"),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = TextPrimary),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = StudioCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Revenue Share: ${String.format(java.util.Locale.US, "%.1f", newRevenueShare)}% (Standard: 10%)",
                                color = CinemaGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Button(
                                    onClick = { newRevenueShare = 10.0f },
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold.copy(alpha = 0.2f)),
                                    shape = RoundedCornerShape(4.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier.height(24.dp)
                                ) {
                                    Text("Lock 10%", color = CinemaGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Surface(
                            color = StudioCardBackground,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "🤝 Agreement Clause: \"In exchange for ${String.format(java.util.Locale.US, "%.1f", newRevenueShare)}% gross royalties, AI partner provides 100% Free Uncapped Enterprise API access & Dedicated GPU clusters.\"",
                                color = TextSecondary,
                                fontSize = 9.sp,
                                modifier = Modifier.padding(8.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { showProposeDialog = false }) {
                                Text("Cancel", color = TextSecondary, fontSize = 11.sp)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    if (newCompanyName.isNotBlank()) {
                                        onProposePartner(newCompanyName, newEngineModel, newRevenueShare)
                                        showProposeDialog = false
                                        newCompanyName = ""
                                        newEngineModel = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("confirm_ai_partner_btn")
                            ) {
                                Text("Sign & Execute Samjhauta", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // List of Partner Agreements
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                agreements.forEach { agreement ->
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StudioCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Top Row: Company Name, Engine & Status Badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = agreement.companyName,
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Surface(
                                            color = Color(agreement.contractStatus.badgeColorHex).copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = agreement.contractStatus.label,
                                                color = Color(agreement.contractStatus.badgeColorHex),
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Engine: ${agreement.modelEngine} • GPU: ${agreement.dedicatedGpuCluster}",
                                        color = TextSecondary,
                                        fontSize = 10.sp
                                    )
                                }

                                Surface(
                                    color = CinemaGold.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "${String.format(java.util.Locale.US, "%.1f", agreement.revenueSharePercent)}% SHARE",
                                        color = CinemaGold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            // Contract Clause Banner
                            Surface(
                                color = StudioCardBackground,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = "📜 Partnership Agreement Clause:",
                                        color = TextMuted,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = agreement.contractClause,
                                        color = TextSecondary,
                                        fontSize = 9.sp
                                    )
                                }
                            }

                            // Free Access Token & Telemetry Row
                            Surface(
                                color = NeonEmerald.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VpnKey,
                                                contentDescription = null,
                                                tint = NeonEmerald,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "FREE ACCESS TOKEN:",
                                                color = NeonEmerald,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = agreement.freeAccessToken,
                                            color = TextPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.testTag("access_token_${agreement.id}")
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "100% FREE TIER",
                                            color = NeonEmerald,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${agreement.freeFramesRendered} Frames Free",
                                            color = TextSecondary,
                                            fontSize = 8.sp
                                        )
                                    }
                                }
                            }

                            // Controls Row: Revenue Share adjustment & Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Share Adjustment Buttons
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(text = "Share:", color = TextMuted, fontSize = 9.sp)

                                    OutlinedButton(
                                        onClick = {
                                            onUpdateShare(agreement.id, 10.0f)
                                        },
                                        modifier = Modifier
                                            .height(26.dp)
                                            .testTag("set_share_10_${agreement.id}"),
                                        shape = RoundedCornerShape(4.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (agreement.revenueSharePercent == 10.0f) CinemaGold.copy(alpha = 0.2f) else Color.Transparent
                                        ),
                                        border = BorderStroke(1.dp, if (agreement.revenueSharePercent == 10.0f) CinemaGold else StudioCardBorder)
                                    ) {
                                        Text("10% Standard", color = if (agreement.revenueSharePercent == 10.0f) CinemaGold else TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            onUpdateShare(agreement.id, (agreement.revenueSharePercent - 1.0f).coerceAtLeast(5.0f))
                                        },
                                        modifier = Modifier.height(26.dp),
                                        shape = RoundedCornerShape(4.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp),
                                        border = BorderStroke(1.dp, StudioCardBorder)
                                    ) {
                                        Text("-1%", color = TextSecondary, fontSize = 8.sp)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            onUpdateShare(agreement.id, (agreement.revenueSharePercent + 1.0f).coerceAtMost(30.0f))
                                        },
                                        modifier = Modifier.height(26.dp),
                                        shape = RoundedCornerShape(4.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp),
                                        border = BorderStroke(1.dp, StudioCardBorder)
                                    ) {
                                        Text("+1%", color = TextSecondary, fontSize = 8.sp)
                                    }
                                }

                                // Action Buttons: Refresh Token / Re-Sign
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(
                                        onClick = { onRequestToken(agreement.id) },
                                        modifier = Modifier
                                            .height(28.dp)
                                            .testTag("refresh_token_${agreement.id}"),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            tint = NeonEmerald,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("Free Key", color = NeonEmerald, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                    }

                                    Button(
                                        onClick = { onSignAgreement(agreement.id) },
                                        modifier = Modifier
                                            .height(28.dp)
                                            .testTag("sign_agreement_${agreement.id}"),
                                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = StudioBackground,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("Seal 10%", color = StudioBackground, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "⚡ Revenue Share Escrow: 10% royalties are auto-calculated and withheld during commercial movie monetization while AI video synthesis remains 100% free.",
                color = TextMuted,
                fontSize = 9.sp
            )
        }
    }
}

