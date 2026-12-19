package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

private val PHASE13_TABS = listOf(
    "Studio",
    "Styles",
    "Realism & Enhance",
    "Versions & QC",
    "Clip Planner"
)

@Composable
fun VisualProductionStudioScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    LaunchedEffect(Unit) {
        viewModel.initializePhase13Studio()
    }

    val projectId by viewModel.currentProjectId.collectAsState()
    val capabilities by viewModel.phase13ProviderCapabilities.collectAsState()
    val presets by viewModel.phase13StylePresets.collectAsState()
    val versions by viewModel.phase13AssetVersions.collectAsState()
    val qcReports by viewModel.phase13QcReports.collectAsState()
    val realismReport by viewModel.phase13LatestRealismReport.collectAsState()
    val continuityInspection by viewModel.phase13LatestContinuity.collectAsState()
    val clipPlan by viewModel.phase13ClipPlan.collectAsState()
    val profiles by viewModel.phase14Profiles.collectAsState()
    val feedback by viewModel.phase13Feedback.collectAsState()
    val isBusy by viewModel.isPhase13Busy.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("visual_production_studio_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                IconButton(
                                    onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("vp_back_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Dashboard",
                                        tint = TextPrimary
                                    )
                                }
                                Icon(
                                    Icons.Default.MovieCreation,
                                    contentDescription = null,
                                    tint = CyberCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.visual_production_studio_title),
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = stringResource(R.string.visual_production_studio_subtitle),
                                        color = CinemaGold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.initializePhase13Studio() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("vp_refresh_btn")
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Refresh Visual Studio",
                                    tint = CyberCyan
                                )
                            }
                        }

                        if (!feedback.isNullOrBlank()) {
                            Surface(
                                color = CyberCyan.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vp_feedback_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = feedback ?: "",
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Feedback indicator",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        if (isBusy) {
                            LinearProgressIndicator(
                                color = CinemaGold,
                                trackColor = StudioSurfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PHASE13_TABS.forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("vp_tab_$idx"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CinemaGold.copy(alpha = 0.22f),
                                        selectedLabelColor = CinemaGold,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> item {
                    VisualStudioComposeTab(
                        projectId = projectId,
                        capabilities = capabilities,
                        presets = presets,
                        profiles = profiles,
                        continuityInspection = continuityInspection,
                        onSubmitProduction = { req -> viewModel.submitPhase13VisualProduction(req) }
                    )
                }
                1 -> item {
                    VisualStylesLibraryTab(
                        presets = presets,
                        onSaveCustomPreset = { name, cat, desc, light, pal, cam, neg ->
                            viewModel.saveCustomPresetPhase13(name, cat, desc, light, pal, cam, neg)
                        }
                    )
                }
                2 -> item {
                    VisualRealismAndEnhanceTab(
                        versions = versions,
                        realismReport = realismReport,
                        onAnalyzeVersion = { viewModel.analyzeVersionRealismAndQcPhase13(it) },
                        onApplyEnhancement = { ver, op, res, ar ->
                            viewModel.applyEnhancementPhase13(ver, op, res, ar)
                        }
                    )
                }
                3 -> item {
                    VisualVersionsAndQcTab(
                        versions = versions,
                        qcReports = qcReports,
                        onApprove = { viewModel.approveVersionPhase13(it) },
                        onReject = { id, rsn -> viewModel.rejectVersionPhase13(id, rsn) },
                        onRestore = { id, overwrite -> viewModel.restoreVersionPhase13(id, overwrite) },
                        onInspectQc = { viewModel.analyzeVersionRealismAndQcPhase13(it) }
                    )
                }
                4 -> item {
                    VisualClipPlannerTab(
                        capabilities = capabilities,
                        clipPlan = clipPlan,
                        onPlanClips = { providerId, totalSecs ->
                            viewModel.planClipsPhase13(providerId, totalSecs)
                        }
                    )
                }
            }
        }
    }
}
