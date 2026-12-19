package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.*
import com.example.premiere49.Phase49GlobalPremiereUiState
import com.example.premiere49.Phase49GlobalPremiereViewModel
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun Phase49GlobalPremiereScreen(
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit = {},
    viewModel: Phase49GlobalPremiereViewModel = viewModel()
) {
    BackHandler { onBack() }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Premiere HQ",
        "Big-Screen TV",
        "Worldwide",
        "Marketing",
        "Partners",
        "Owner Control"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("phase49_global_premiere_screen")
    ) {
        val isWide = maxWidth >= 700.dp
        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = StudioSurface,
                    modifier = Modifier.testTag("phase49_navigation_rail")
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("phase49_back_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = CinemaGold
                        )
                    }
                    tabs.forEachIndexed { idx, label ->
                        NavigationRailItem(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            icon = {
                                Icon(
                                    imageVector = when (idx) {
                                        0 -> Icons.Default.Movie
                                        1 -> Icons.Default.Tv
                                        2 -> Icons.Default.Public
                                        3 -> Icons.Default.Campaign
                                        4 -> Icons.Default.Handshake
                                        else -> Icons.Default.VerifiedUser
                                    },
                                    contentDescription = label
                                )
                            },
                            label = { Text(label, fontSize = 10.sp, maxLines = 1) },
                            modifier = Modifier.testTag("phase49_rail_tab_$idx")
                        )
                    }
                }
                Phase49MainBody(
                    state = state,
                    selectedTab = selectedTab,
                    tabs = tabs,
                    onSelectTab = { selectedTab = it },
                    showTopTabs = false,
                    isWide = true,
                    onBack = onBack,
                    onOpenRoute = onOpenRoute,
                    viewModel = viewModel,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Phase49MainBody(
                state = state,
                selectedTab = selectedTab,
                tabs = tabs,
                onSelectTab = { selectedTab = it },
                showTopTabs = true,
                isWide = false,
                onBack = onBack,
                onOpenRoute = onOpenRoute,
                viewModel = viewModel,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun Phase49MainBody(
    state: Phase49GlobalPremiereUiState,
    selectedTab: Int,
    tabs: List<String>,
    onSelectTab: (Int) -> Unit,
    showTopTabs: Boolean,
    isWide: Boolean,
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit,
    viewModel: Phase49GlobalPremiereViewModel,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Cinematic Premiere Top Header
        Surface(color = StudioSurface, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceVariant,
                                StudioSurface,
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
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
                        if (showTopTabs) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("phase49_back_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Navigate back",
                                    tint = CinemaGold
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "PAABXSTREEM • GLOBAL PREMIERE & BIG-SCREEN TV",
                                color = CinemaGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Phase 49 Worldwide Release & Promotion Engine",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Suspension Status Pill
                    val suspended = state.control.emergencyReleaseSuspensionActive
                    Surface(
                        color = if (suspended) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("phase49_suspension_badge")
                    ) {
                        Text(
                            text = if (suspended) "RELEASE SUSPENDED" else "TZ: ${state.control.defaultTimezone}",
                            color = if (suspended) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onSecondaryContainer,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Honest Status Banner
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase49_status_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (state.isBusy) Icons.Default.Sync else Icons.Default.Verified,
                            contentDescription = "Status",
                            tint = if (state.control.emergencyReleaseSuspensionActive) MaterialTheme.colorScheme.error else CyberCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = state.statusBanner,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Cross-module quick bridges
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AssistChip(
                        onClick = { onOpenRoute("AI_COMPANY_BRAIN") },
                        label = { Text("AI Brain", fontSize = 11.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.Psychology, contentDescription = "Open AI Brain", modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("phase49_goto_brain_chip")
                    )
                    AssistChip(
                        onClick = { onOpenRoute("FINANCE_CEO") },
                        label = { Text("Finance CEO", fontSize = 11.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.AccountBalance, contentDescription = "Open Finance CEO", modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("phase49_goto_finance_chip")
                    )
                    AssistChip(
                        onClick = { onOpenRoute("PAABXSTREEM_OTT") },
                        label = { Text("PaAbXstreem", fontSize = 11.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.LiveTv, contentDescription = "Open PaAbXstreem", modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("phase49_goto_ott_chip")
                    )
                }
            }
        }

        if (showTopTabs) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = StudioSurface,
                contentColor = CinemaGold,
                edgePadding = 8.dp,
                modifier = Modifier.testTag("phase49_tab_row")
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { onSelectTab(idx) },
                        text = { Text(label, fontSize = 12.sp, maxLines = 1) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("phase49_tab_$idx")
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            val contentModifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isWide) 1180.dp else 700.dp)

            when (selectedTab) {
                0 -> PremiereHqTab(state = state, viewModel = viewModel, modifier = contentModifier)
                1 -> BigScreenTvExperienceTab(state = state, viewModel = viewModel, isWide = isWide, modifier = contentModifier)
                2 -> WorldwideTerritoriesTab(state = state, viewModel = viewModel, modifier = contentModifier)
                3 -> GlobalMarketingAndIntelTab(state = state, viewModel = viewModel, modifier = contentModifier)
                4 -> GlobalPartnersTab(state = state, viewModel = viewModel, modifier = contentModifier)
                else -> OwnerControlAndAuditTab(state = state, viewModel = viewModel, modifier = contentModifier)
            }
        }
    }
}

@Composable
private fun PremiereHqTab(
    state: Phase49GlobalPremiereUiState,
    viewModel: Phase49GlobalPremiereViewModel,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.testTag("phase49_hq_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section 12: ONE CLICK WORLDWIDE PREMIERE & PROMOTION Hero Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.5.dp, CinemaGold),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase49_one_click_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ONE CLICK WORLDWIDE PREMIERE & PROMOTION",
                        color = CinemaGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Executes all 12 autonomous stages: QC check, rights verification, OTT packaging, regional subtitle/dubbing prep, PaAbXstreem schedule, 10-asset promo kit, multi-territory rollout plan, Big-Screen TV showcase, audience & revenue transparency audit, and BIKASH AI CEO executive report.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    Button(
                        onClick = {
                            val targetId = state.plans.firstOrNull()?.premiereId ?: "prem49_surya_putra"
                            viewModel.runOneClickGlobalPremiere(targetId)
                        },
                        enabled = !state.isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CinemaGold,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("phase49_one_click_premiere_btn")
                    ) {
                        Icon(Icons.Default.RocketLaunch, contentDescription = "Launch Worldwide Premiere")
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (state.isBusy) "RUNNING 12-STEP GLOBAL PREMIERE..."
                            else "ONE CLICK WORLDWIDE PREMIERE & PROMOTION",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Completed Runs: ${state.control.totalOneClickPremiereRuns}",
                            color = CyberCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Owner: ${state.control.ownerName}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    if (state.control.lastOneClick12StepReport.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phase49_last_12step_report")
                        ) {
                            Text(
                                text = state.control.lastOneClick12StepReport,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Section 9: Honest Global Monetization Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PremiereKpiCard(
                    title = "Verified Actual Revenue",
                    value = String.format(Locale.US, "INR %.2f", state.control.verifiedActualPremiereRevenueInr),
                    subtitle = "No live gateway settlement yet",
                    accent = CyberCyan,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("phase49_verified_revenue_card")
                )
                PremiereKpiCard(
                    title = "Projected Estimate",
                    value = String.format(Locale.US, "INR %.2f", state.control.projectedPremiereRevenueInr),
                    subtitle = "Planning projection only (NOT actual)",
                    accent = CinemaGold,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("phase49_projected_revenue_card")
                )
            }
        }

        // Section 1 & 8: 11-Stage Movie Premiere Plans
        item {
            Text(
                text = "11-Stage OTT Premiere Pipelines (${state.plans.size})",
                color = CinemaGold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
        items(state.plans, key = { it.premiereId }) { plan ->
            PremierePlanCard(plan = plan, onVerifyLiveGate = { viewModel.testLivePlaybackGate(plan.premiereId) })
        }

        // Section 4: Global Premiere Event Manager (8 Event Types)
        item {
            Text(
                text = "Global Premiere Event Manager (${state.events.size} Event Tracks)",
                color = CinemaGold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        items(state.events, key = { it.eventId }) { event ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase49_event_card_${event.eventId}")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = event.eventTitle,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        HonestStatusChip(status = event.honestStatus)
                    }
                    Text(
                        text = "${event.eventType} • Scope: ${event.territoryScope} • ${event.scheduledDateTimeLabel} (${event.timezoneId})",
                        color = CyberCyan,
                        fontSize = 11.sp
                    )
                    Text(
                        text = event.notes,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PremierePlanCard(
    plan: Phase49MoviePremierePlanEntity,
    onVerifyLiveGate: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("phase49_plan_card_${plan.premiereId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plan.movieTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${plan.contentType} • ${plan.genre} • QC ${plan.qualityScorePercent}% • Target: ${plan.recommendedReleaseDateIst}",
                        color = CyberCyan,
                        fontSize = 11.sp
                    )
                }
                HonestStatusChip(status = plan.honestStatus)
            }

            // 11-Stage Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Stage ${plan.currentPipelineStageIndex}/11: ${plan.currentPipelineStageLabel}",
                        color = CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Promo Kit: ${plan.promoKitGeneratedCount}/10",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
                LinearProgressIndicator(
                    progress = { (plan.currentPipelineStageIndex.coerceIn(1, 11)) / 11f },
                    color = CinemaGold,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }

            Text(
                text = "Live Gate Checks: Rights=${yesNo(plan.rightsVerified)} | Master=${yesNo(plan.masterExportVerified)} | HLS/DASH=${yesNo(plan.transcodingHlsDashVerified)} | CDN=${yesNo(plan.storageAndCdnConfigured)} | Playback=${yesNo(plan.playbackVerified)} | LIVE=${yesNo(plan.liveVerified)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            OutlinedButton(
                onClick = onVerifyLiveGate,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("phase49_verify_live_btn_${plan.premiereId}")
            ) {
                Icon(Icons.Default.VerifiedUser, contentDescription = "Verify Live Playback Gate", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Verify Strict Live-Streaming Gate (HLS/DASH & Rights)", fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun PremiereKpiCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(title, color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, color = accent, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, lineHeight = 13.sp)
        }
    }
}

@Composable
fun HonestStatusChip(status: String) {
    val bg = when (status) {
        "LIVE_AND_VERIFIED", "APPROVED_BY_OWNER" -> Color(0xFF134E2E)
        "IMPLEMENTED", "TESTED" -> Color(0xFF133C4B)
        "OWNER_APPROVAL_REQUIRED", "AWAITING_OWNER_APPROVAL" -> Color(0xFF4A3512)
        "CONFIGURATION_REQUIRED" -> Color(0xFF2D2745)
        "FAILED", "REJECTED_BY_OWNER" -> Color(0xFF5A1A1A)
        else -> Color(0xFF2B2D36)
    }
    val fg = when (status) {
        "LIVE_AND_VERIFIED", "APPROVED_BY_OWNER" -> Color(0xFF7BF1A8)
        "IMPLEMENTED", "TESTED" -> CyberCyan
        "OWNER_APPROVAL_REQUIRED", "AWAITING_OWNER_APPROVAL" -> CinemaGold
        "CONFIGURATION_REQUIRED" -> Color(0xFFD0BCFF)
        "FAILED", "REJECTED_BY_OWNER" -> Color(0xFFFFB4AB)
        else -> Color(0xFFE0E2EC)
    }
    Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = status,
            color = fg,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}

private fun yesNo(flag: Boolean): String = if (flag) "OK" else "PENDING"
