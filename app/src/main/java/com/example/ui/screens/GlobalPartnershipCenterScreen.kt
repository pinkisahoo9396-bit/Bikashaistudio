package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.partnership26.ArchitectureReadinessTier
import com.example.partnership26.DRAFT_NON_BINDING_WATERMARK
import com.example.partnership26.PartnershipOperatingMode
import com.example.partnership26.PartnershipUiState
import com.example.partnership26.PartnershipViewModel
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.AdyaNeonOrange
import com.example.ui.theme.AdyaQuantumPurple
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import androidx.compose.foundation.layout.defaultMinSize

private data class PartnershipTabMeta(
    val index: Int,
    val label: String,
    val icon: ImageVector
)

private val PartnershipTabs = listOf(
    PartnershipTabMeta(0, "Dashboard", Icons.Default.Dashboard),
    PartnershipTabMeta(1, "Partners & Proposals", Icons.Default.Business),
    PartnershipTabMeta(2, "Agreements", Icons.Default.Description),
    PartnershipTabMeta(3, "Email & Agent", Icons.Default.Email),
    PartnershipTabMeta(4, "API & Admin", Icons.Default.AdminPanelSettings),
    PartnershipTabMeta(5, "Audit Log", Icons.Default.History)
)

@Composable
fun GlobalPartnershipCenterScreen(
    onBack: () -> Unit = {},
    injectedViewModel: PartnershipViewModel? = null,
    initialTabIndex: Int = 0
) {
    val context = LocalContext.current
    val viewModel = injectedViewModel ?: remember {
        PartnershipViewModel.createForContext(context = context, useWorkManager = true)
    }

    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTabIndex.coerceIn(0, PartnershipTabs.lastIndex)) }

    BackHandler { onBack() }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("partnership_center_screen"),
        containerColor = ObsidianCore,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(ObsidianCore)
        ) {
            val isWideScreen = maxWidth >= 840.dp

            Column(modifier = Modifier.fillMaxSize()) {
                PartnershipTopHeader(
                    uiState = uiState,
                    onBack = onBack,
                    onTogglePause = { viewModel.togglePauseAgent() },
                    onToggleStopEmails = { viewModel.toggleStopAllEmails() },
                    onRevokeEmailAccess = { viewModel.revokeEmailAccess() }
                )

                PartnershipStatusBanner(
                    uiState = uiState,
                    onDismiss = { viewModel.dismissBanner() }
                )

                if (isWideScreen) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            modifier = Modifier
                                .fillMaxHeight()
                                .testTag("partnership_tablet_nav_rail"),
                            containerColor = DeepCharcoal
                        ) {
                            PartnershipTabs.forEach { tab ->
                                NavigationRailItem(
                                    selected = selectedTab == tab.index,
                                    onClick = { selectedTab = tab.index },
                                    modifier = Modifier.testTag("partnership_tab_${tab.index}"),
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ObsidianCore,
                                        selectedTextColor = NeonGold,
                                        indicatorColor = NeonGold,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            PartnershipTabBody(
                                selectedTab = selectedTab,
                                uiState = uiState,
                                viewModel = viewModel
                            )
                        }
                    }
                } else {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = DeepCharcoal,
                        contentColor = NeonGold,
                        edgePadding = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("partnership_phone_tab_row")
                    ) {
                        PartnershipTabs.forEach { tab ->
                            Tab(
                                selected = selectedTab == tab.index,
                                onClick = { selectedTab = tab.index },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("partnership_tab_${tab.index}"),
                                text = {
                                    Text(
                                        text = tab.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selectedTab == tab.index) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selectedTab == tab.index) NeonGold else TextSecondary,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        PartnershipTabBody(
                            selectedTab = selectedTab,
                            uiState = uiState,
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PartnershipTabBody(
    selectedTab: Int,
    uiState: PartnershipUiState,
    viewModel: PartnershipViewModel
) {
    when (selectedTab) {
        0 -> PartnershipDashboardAndAuditTab(uiState = uiState, viewModel = viewModel)
        1 -> PartnershipPartnersAndProposalsTab(uiState = uiState, viewModel = viewModel)
        2 -> PartnershipDigitalAgreementsTab(uiState = uiState, viewModel = viewModel)
        3 -> PartnershipEmailAndAgentTab(uiState = uiState, viewModel = viewModel)
        4 -> PartnershipApiAndAdminTab(uiState = uiState, viewModel = viewModel)
        else -> PartnershipAuditLogTab(uiState = uiState)
    }
}

@Composable
private fun PartnershipTopHeader(
    uiState: PartnershipUiState,
    onBack: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleStopEmails: () -> Unit,
    onRevokeEmailAccess: () -> Unit
) {
    val cfg = uiState.agentConfig
    val mode = PartnershipOperatingMode.fromStored(cfg?.operatingMode ?: PartnershipOperatingMode.MANUAL.name)

    Surface(
        color = DeepCharcoal,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("partnership_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Studio", tint = NeonGold)
                    }
                    Column(modifier = Modifier.padding(start = 4.dp)) {
                        Text(
                            text = "GLOBAL AI PARTNERSHIP CENTER",
                            color = NeonGold,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Phases 26–28 • 10% Proposal System, Autonomous Agent & Architecture Audit",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                PartnershipStatusPill(
                    label = when {
                        cfg?.isEmailAccessRevoked == true -> "REVOKED"
                        cfg?.isAllEmailsStopped == true -> "EMAILS STOPPED"
                        cfg?.isAgentPaused == true -> "AGENT PAUSED"
                        else -> mode.name
                    },
                    color = when {
                        cfg?.isEmailAccessRevoked == true || cfg?.isAllEmailsStopped == true -> AdyaElectricRed
                        cfg?.isAgentPaused == true -> NeonAmber
                        else -> NeonEmerald
                    }
                )
            }

            // Phase 27 Section I Emergency Safety Controls Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onTogglePause,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("partnership_pause_agent_button"),
                    border = BorderStroke(1.dp, if (cfg?.isAgentPaused == true) NeonEmerald else NeonAmber)
                ) {
                    Icon(
                        imageVector = if (cfg?.isAgentPaused == true) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = null,
                        tint = if (cfg?.isAgentPaused == true) NeonEmerald else NeonAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (cfg?.isAgentPaused == true) "Resume Agent" else "Pause Agent",
                        color = if (cfg?.isAgentPaused == true) NeonEmerald else NeonAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onToggleStopEmails,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("partnership_stop_emails_button"),
                    border = BorderStroke(1.dp, AdyaElectricRed)
                ) {
                    Icon(Icons.Default.Block, contentDescription = null, tint = AdyaElectricRed, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (cfg?.isAllEmailsStopped == true) "Clear Email Stop" else "Stop All Emails",
                        color = AdyaElectricRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onRevokeEmailAccess,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("partnership_revoke_access_button"),
                    border = BorderStroke(1.dp, AdyaNeonOrange)
                ) {
                    Icon(Icons.Default.GppBad, contentDescription = null, tint = AdyaNeonOrange, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Revoke Email Access", color = AdyaNeonOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PartnershipStatusBanner(
    uiState: PartnershipUiState,
    onDismiss: () -> Unit
) {
    val err = uiState.errorMessage
    val msg = uiState.statusMessage
    if (err == null && msg == null) return

    val accent = if (err != null) AdyaElectricRed else NeonEmerald
    Surface(
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(if (err != null) "partnership_error_banner" else "partnership_status_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = err ?: msg.orEmpty(),
                color = TextPrimary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss notification", tint = accent)
            }
        }
    }
}

@Composable
private fun PartnershipDashboardAndAuditTab(
    uiState: PartnershipUiState,
    viewModel: PartnershipViewModel
) {
    val metrics = uiState.metrics
    val cfg = uiState.agentConfig
    val currentMode = PartnershipOperatingMode.fromStored(cfg?.operatingMode ?: PartnershipOperatingMode.MANUAL.name)
    val arch = uiState.architectureReport

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("partnership_dashboard_tab"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "non_binding_disclosure") {
            Surface(
                color = NeonGold.copy(alpha = 0.1f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = NeonGold)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = DRAFT_NON_BINDING_WATERMARK,
                            color = NeonGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "The 10% revenue-sharing partnership is a PROPOSAL ONLY. No company is marked approved or live-integrated until mutually negotiated, signed via a verified e-signature provider, and tested with authorized backend credentials.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        item(key = "dashboard_kpis") {
            PartnershipSectionCard(
                title = "Global Partnership & Agent Command KPIs",
                subtitle = "Real-time Room v19 ledger across target AI providers, proposals, agreements & inbox replies."
            ) {
                val rows = listOf(
                    Triple("Companies Discovered" to "${metrics.companiesDiscovered}", "Verified Contacts" to "${metrics.verifiedContacts}", "Total Proposals" to "${metrics.totalProposals}"),
                    Triple("Draft Agreements" to "${metrics.draftAgreements}", "Ready To Send" to "${metrics.proposalsReadyToSend}", "Sent Proposals" to "${metrics.sentProposals}"),
                    Triple("Companies Contacted" to "${metrics.companiesContacted}", "Responses Received" to "${metrics.responsesReceived}", "Auto Replies Sent" to "${metrics.automaticRepliesSent}"),
                    Triple("Owner Approval Req." to "${metrics.ownerApprovalRequired}", "Negotiating" to "${metrics.negotiationsInProgress}", "Agreements Pending" to "${metrics.agreementsPending}"),
                    Triple("Signed (Verified)" to "${metrics.agreementsSignedVerified}", "Approved Partners" to "${metrics.approvedPartnerships}", "Rejected Proposals" to "${metrics.rejectedProposals}"),
                    Triple(
                        "Sponsored Credits" to "$${String.format(Locale.US, "%.0f", metrics.sponsoredApiCreditsUsd)}",
                        "Live Integrations" to "${metrics.activeProviderIntegrations}",
                        "Sent Today" to "${cfg?.emailsSentToday ?: 0}/${cfg?.maxEmailsPerDay ?: 10}"
                    )
                )
                rows.forEach { (a, b, c) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PartnershipKpiTile(a.first, a.second, NeonGold, Modifier.weight(1f))
                        PartnershipKpiTile(b.first, b.second, CyberCyan, Modifier.weight(1f))
                        PartnershipKpiTile(c.first, c.second, NeonEmerald, Modifier.weight(1f))
                    }
                }
            }
        }

        item(key = "operating_mode_selector") {
            PartnershipSectionCard(
                title = "Phase 27 • Human Approval Operating Mode",
                subtitle = "Financial commitments, legal acceptance, final signatures, payment instructions & revenue-share edits ALWAYS require explicit owner approval."
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PartnershipOperatingMode.entries.forEach { mode ->
                        val selected = currentMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setOperatingMode(mode) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("partnership_mode_${mode.name.lowercase(Locale.ROOT)}"),
                            label = { Text(mode.displayTitle, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonGold,
                                selectedLabelColor = ObsidianCore,
                                containerColor = CharcoalElevated,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }
                Text(
                    text = currentMode.description,
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        if (arch != null) {
            item(key = "phase28_arch_header") {
                PartnershipSectionCard(
                    title = "Phase 28 • World-Class Global Production Architecture (12 Pillars)",
                    subtitle = "Honest separation of local functional systems vs. external APIs requiring verified credentials • ${arch.totalModularEngines} Modular Cinema Engines."
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Languages: ${arch.supportedLanguages.joinToString(" • ")} | Local Functional: ${arch.localFunctionalCount}/12 | API/Backend Needed: ${arch.apiNotConfiguredCount}/12",
                            color = CyberCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            items(arch.pillars.size, key = { idx -> "phase28_pillar_${arch.pillars[idx].code}" }) { idx ->
                val pillar = arch.pillars[idx]
                val tierColor = when (pillar.readinessTier) {
                    ArchitectureReadinessTier.LOCAL_FUNCTIONAL -> NeonEmerald
                    ArchitectureReadinessTier.LIVE_VERIFIED -> NeonGold
                    ArchitectureReadinessTier.CONFIGURED_PENDING_VERIFICATION -> CyberCyan
                    ArchitectureReadinessTier.API_NOT_CONFIGURED -> NeonAmber
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase28_pillar_${pillar.code}"),
                    color = CharcoalElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CharcoalBorder)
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
                                text = "${pillar.code}. ${pillar.title}",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            PartnershipStatusPill(label = pillar.readinessTier.displayLabel, color = tierColor)
                        }
                        Text(text = pillar.implementedComponents, color = TextSecondary, fontSize = 11.sp)
                        Text(text = pillar.honestyDisclosure, color = TextMuted, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PartnershipSectionCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = title, color = NeonGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, color = TextSecondary, fontSize = 11.sp)
            }
            HorizontalDivider(color = CharcoalBorder)
            content()
        }
    }
}

@Composable
internal fun PartnershipKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = CharcoalElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = value, color = accent, fontSize = 16.sp, fontWeight = FontWeight.Black, maxLines = 1)
            Text(text = label, color = TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun PartnershipStatusPill(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.65f))
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

@Composable
internal fun partnershipTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedBorderColor = NeonGold,
    unfocusedBorderColor = CharcoalBorder,
    focusedLabelColor = NeonGold,
    unfocusedLabelColor = TextSecondary,
    cursorColor = NeonGold,
    focusedContainerColor = CharcoalElevated,
    unfocusedContainerColor = CharcoalElevated
)
