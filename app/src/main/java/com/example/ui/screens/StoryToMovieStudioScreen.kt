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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Theaters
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
import com.example.automation15.*
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

private val PHASE15_TABS = listOf(
    "Wizard & Cost",
    "Story & Script",
    "Prep & Shots",
    "Production & Audio",
    "QC, Export & History"
)

@Composable
fun StoryToMovieStudioScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    val projectId by viewModel.currentProjectId.collectAsState()
    val workspace by viewModel.phase15Workspace.collectAsState()
    val feedback by viewModel.phase15Feedback.collectAsState()
    val isBusy by viewModel.isPhase15Busy.collectAsState()
    val exportProgress by viewModel.phase15ExportProgress.collectAsState()
    val profiles by viewModel.phase14Profiles.collectAsState()

    LaunchedEffect(projectId) {
        viewModel.refreshPhase15Workspace(projectId)
    }

    var selectedTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("story_to_movie_studio_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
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
                                        .testTag("s2m_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Studio Dashboard",
                                        tint = CinemaGold
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Theaters,
                                    contentDescription = null,
                                    tint = CyberCyan
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.story_to_movie_studio_title),
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = stringResource(R.string.story_to_movie_studio_subtitle),
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            IconButton(
                                onClick = { viewModel.refreshPhase15Workspace(projectId) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("s2m_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh Story-to-Movie Workspace",
                                    tint = NeonGold
                                )
                            }
                        }

                        workspace.workflow?.let { wf ->
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "${wf.movieTitle} • ${wf.language} • ${wf.targetDurationMinutes}m • Stage: ${wf.currentStage}",
                                        color = CinemaGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Status: ${wf.executionStatus} • Scenes: ${wf.completedScenesCount}/${wf.totalScenesPlanned} • ${wf.statusMessage}",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        if (isBusy) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = CinemaGold,
                                trackColor = StudioSurfaceVariant
                            )
                        }

                        feedback?.let { msg ->
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = msg,
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { viewModel.clearPhase15Feedback() },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Dismiss feedback",
                                            tint = TextMuted
                                        )
                                    }
                                }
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PHASE15_TABS.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            label = { Text(label, fontSize = 12.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("s2m_tab_$idx")
                        )
                    }
                }
            }

            item {
                when (selectedTab) {
                    0 -> S2MWizardAndCostTab(
                        projectId = projectId,
                        workspace = workspace,
                        characterProfiles = profiles,
                        onSaveWizard = { viewModel.saveWizardProjectPhase15(it) },
                        onApprovePaid = { viewModel.approvePaidGenerationPhase15(it) }
                    )
                    1 -> S2MStoryAndScreenplayTab(
                        projectId = projectId,
                        workspace = workspace,
                        onDevelopStory = { viewModel.developStoryPhase15() },
                        onSaveApproveStory = { bp, app -> viewModel.updateAndApproveStoryPhase15(bp, app) },
                        onGenerateScreenplay = { viewModel.generateScreenplayPhase15() },
                        onApproveScreenplay = { viewModel.approveScreenplayPhase15() }
                    )
                    2 -> S2MPrepAndStoryboardTab(
                        workspace = workspace,
                        onPrepareBreakdownsAndShots = { viewModel.buildBreakdownsAndStoryboardPhase15() }
                    )
                    3 -> S2MProductionAndAudioTab(
                        workspace = workspace,
                        onStartProduction = { viewModel.startProductionPhase15() },
                        onPauseProduction = { viewModel.pauseProductionPhase15() },
                        onCancelProduction = { viewModel.cancelProductionPhase15() },
                        onRetryFailed = { viewModel.retryFailedStepsPhase15() }
                    )
                    4 -> S2MQcExportAndHistoryTab(
                        workspace = workspace,
                        exportProgress = exportProgress,
                        onRunExport = { viewModel.runExportPhase15(it) },
                        onReopenProject = { viewModel.reopenMovieProjectPhase15(it) }
                    )
                }
            }
        }
    }
}
