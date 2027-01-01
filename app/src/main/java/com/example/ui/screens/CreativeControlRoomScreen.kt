package com.example.ui.screens

import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

private val CREATIVE_CONTROL_TABS = listOf(
    "Director & Story 2.0",
    "Shot & Performance",
    "Regen & Versions",
    "Prompt Studio",
    "Quality & Continuity",
    "16 Agents & Review"
)

@Composable
fun CreativeControlRoomScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshCreativeControlRoom(1)
    }

    val directorRecs by viewModel.phase11DirectorRecommendations.collectAsStateWithLifecycle()
    val storyReport by viewModel.phase11StoryReport.collectAsStateWithLifecycle()
    val hollywoodShots by viewModel.phase11HollywoodShots.collectAsStateWithLifecycle()
    val performances by viewModel.phase11CharacterPerformances.collectAsStateWithLifecycle()
    val pendingProposal by viewModel.phase11PendingProposal.collectAsStateWithLifecycle()
    val revisionHistory by viewModel.phase11RevisionHistory.collectAsStateWithLifecycle()
    val agents by viewModel.phase11CollaborationAgents.collectAsStateWithLifecycle()
    val qualityReport by viewModel.phase11QualityReport.collectAsStateWithLifecycle()
    val optimizationReport by viewModel.phase11OptimizationReport.collectAsStateWithLifecycle()
    val continuityFindings by viewModel.phase11ContinuityFindings.collectAsStateWithLifecycle()
    val savedPrompts by viewModel.phase11SavedPrompts.collectAsStateWithLifecycle()
    val movieReview by viewModel.phase11MovieReview.collectAsStateWithLifecycle()
    val feedback by viewModel.phase11ActionFeedback.collectAsStateWithLifecycle()
    val isBusy by viewModel.isPhase11Busy.collectAsStateWithLifecycle()
    val scenes by viewModel.screenplayScenes.collectAsStateWithLifecycle()
    val initialTab by viewModel.creativeControlRoomInitialTab.collectAsStateWithLifecycle()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, CREATIVE_CONTROL_TABS.lastIndex)) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("creative_control_room_screen")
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                        .testTag("p11_back_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Dashboard",
                                        tint = TextPrimary
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.creative_control_room_title),
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = stringResource(R.string.creative_control_room_subtitle),
                                        color = CinemaGold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            if (isBusy) {
                                CircularProgressIndicator(
                                    color = CyberCyan,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                IconButton(
                                    onClick = { viewModel.refreshCreativeControlRoom(1) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("p11_refresh_btn")
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Refresh Cinema Intelligence 2.0",
                                        tint = CyberCyan
                                    )
                                }
                            }
                        }

                        feedback?.let { msg ->
                            Surface(
                                color = CyberCyan.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.5.dp, CyberCyan.copy(alpha = 0.5f)),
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
                                        fontSize = 10.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { viewModel.clearPhase11Feedback() },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Dismiss Notice",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(16.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CREATIVE_CONTROL_TABS.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("p11_tab_$idx")
                        )
                    }
                }
            }

            item {
                when (selectedTab) {
                    0 -> DirectorAndStory2Tab(
                        viewModel = viewModel,
                        storyReport = storyReport,
                        directorRecs = directorRecs,
                        isBusy = isBusy
                    )
                    1 -> ShotAndPerformanceTab(
                        viewModel = viewModel,
                        scenes = scenes,
                        shots = hollywoodShots,
                        performances = performances
                    )
                    2 -> RegenerationAndVersionsTab(
                        viewModel = viewModel,
                        scenes = scenes,
                        pendingProposal = pendingProposal,
                        revisionHistory = revisionHistory,
                        isBusy = isBusy
                    )
                    3 -> MultilingualPromptStudioTab(
                        viewModel = viewModel,
                        scenes = scenes,
                        savedPrompts = savedPrompts,
                        isBusy = isBusy
                    )
                    4 -> QualityOptimizerAndContinuityTab(
                        viewModel = viewModel,
                        qualityReport = qualityReport,
                        optimizationReport = optimizationReport,
                        continuityFindings = continuityFindings
                    )
                    5 -> CollaborationAndMovieReviewTab(
                        viewModel = viewModel,
                        agents = agents,
                        movieReview = movieReview
                    )
                }
            }
        }
    }
}
