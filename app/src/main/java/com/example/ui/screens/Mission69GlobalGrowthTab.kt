package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.supremeceo42.AllInOneOrchestratorReport
import com.example.supremeceo42.AutonomousCompanyOsSnapshot
import com.example.supremeceo42.AuthorizedGmailService
import com.example.supremeceo42.CompanyGlobalGrowthProfileSnapshot
import com.example.supremeceo42.GmailOAuthStateSnapshot
import com.example.supremeceo42.InternationalMarketRegionSummary
import com.example.supremeceo42.Mission69AcceptanceSnapshot
import com.example.supremeceo42.Mission69CanonicalStatus
import com.example.supremeceo42.Mission69GenuineFilmState
import com.example.supremeceo42.Mission69PhaseRow
import com.example.ui.screens.mayavinextgen.MayaviAllRounderCommandCard
import com.example.ui.screens.mission87.Mission87DigitalHumanCard
import java.util.Locale
import androidx.compose.material.icons.automirrored.filled.TrendingUp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Mission69GlobalGrowthTab(
    mission69: Mission69AcceptanceSnapshot?,
    globalProfile: CompanyGlobalGrowthProfileSnapshot?,
    isBusy: Boolean,
    onRunMission69Acceptance: () -> Unit,
    onRunGlobalGrowthCycle: () -> Unit,
    onRefreshAll: () -> Unit,
    onOpenRoute: (String) -> Unit,
    genuineFilmState: Mission69GenuineFilmState? = null,
    onImportBundledFilm: () -> Unit = {},
    onImportFromSafUri: (android.net.Uri) -> Unit = {},
    onDownloadRemoteFilm: (String) -> Unit = {},
    onExportFilmToGallery: () -> Unit = {},
    onFilmPlaybackEvent: (String) -> Unit = {},
    companyOsHealth: AutonomousCompanyOsSnapshot? = null,
    allInOneStatus: AllInOneOrchestratorReport? = null,
    onRunAllInOne: () -> Unit = {},
    gmailOAuthStatus: GmailOAuthStateSnapshot = AuthorizedGmailService.currentSnapshot(),
    onGmailResolved: (GmailOAuthStateSnapshot, String, String) -> Unit = { _, _, _ -> },
    onSendOwnerReportEmail: () -> Unit = {},
    onDisconnectGmail: () -> Unit = {},
    onDisconnectGmailRole: (com.example.supremeceo42.StudioAccountRole?) -> Unit = { _ -> onDisconnectGmail() }
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("m69_global_growth_list")
    ) {
        item(key = "m69_profile_header") {
            CompanyGlobalProfileCard(
                profile = globalProfile,
                isBusy = isBusy,
                onRunGlobalGrowthCycle = onRunGlobalGrowthCycle,
                onRefreshAll = onRefreshAll
            )
        }

        item(key = "m69_quick_routes") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ग्लोबल रिलीज़ व कंट्रोल हब",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickRouteButton("ग्लोबल प्रीमियर", "GLOBAL_PREMIERE", "m69_route_global_premiere", onOpenRoute)
                        QuickRouteButton("मार्केटिंग व आय", "MARKETING_REVENUE", "m69_route_marketing", onOpenRoute)
                        QuickRouteButton("ट्रेज़री M68", "TREASURY_M68", "m69_route_treasury", onOpenRoute)
                        QuickRouteButton("Empire OS", "EMPIRE_OS", "m69_route_empire_os", onOpenRoute)
                        QuickRouteButton("PaAbXstreem OTT", "PAABXSTREEM_OTT", "m69_route_paabxstreem", onOpenRoute)
                        QuickRouteButton("ग्लोबल पार्टनरशिप", "GLOBAL_PARTNERSHIPS", "m69_route_partnerships", onOpenRoute)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    Text(
                        text = "वर्ल्ड-क्लास सिनेमा क्रू • लॉन्ग-ड्यूरेशन सीरियल व JSON इंजन",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickRouteButton("डायरेक्टर कंसोल", "AI_DIRECTOR_CONSOLE", "m69_route_director", onOpenRoute)
                        QuickRouteButton("कैमरामैन / सिनेमेटोग्राफी", "CINEMATOGRAPHY", "m69_route_cinematography", onOpenRoute)
                        QuickRouteButton("स्टोरीबोर्ड", "STORYBOARD", "m69_route_storyboard", onOpenRoute)
                        QuickRouteButton("VFX कंट्रोल रूम", "VFX_ROOM", "m69_route_vfx", onOpenRoute)
                        QuickRouteButton("म्यूजिक व साउंड", "MUSIC_STUDIO", "m69_route_music", onOpenRoute)
                        QuickRouteButton("JSON स्क्रिप्ट इंजन", "SCRIPT_TO_CINEMA", "m69_route_script_json", onOpenRoute)
                        QuickRouteButton("AI सीरियल / सीरीज़", "SERIAL_TV_NETWORK", "m69_route_serial_tv", onOpenRoute)
                        QuickRouteButton("वन-क्लिक मूवी (20-Step)", "PHASE25_MOVIE_ORCHESTRATOR", "m69_route_one_click_movie", onOpenRoute)
                        QuickRouteButton("मूवी ट्रांसफ़ॉर्मेशन M73", "MOVIE_TRANSFORMATION_STUDIO", "m69_route_movie_transform", onOpenRoute)
                    }
                }
            }
        }

        if (globalProfile != null && globalProfile.territories.isNotEmpty()) {
            item(key = "m69_territories_header") {
                Text(
                    text = "इंटरनेशनल मार्केट रेडीनेस (${globalProfile.totalTerritories} देश/क्षेत्र)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(globalProfile.territories, key = { it.territoryCode }) { region ->
                InternationalTerritoryRowCard(region = region)
            }
        }

        item(key = "m69_genuine_film_player") {
            Mission69GenuineFilmPlayerCard(
                filmState = genuineFilmState,
                isBusy = isBusy,
                onImportBundledFilm = onImportBundledFilm,
                onImportFromSafUri = onImportFromSafUri,
                onDownloadRemoteFilm = onDownloadRemoteFilm,
                onExportToGallery = onExportFilmToGallery,
                onPlaybackEvent = onFilmPlaybackEvent
            )
        }

        item(key = "company_os_health_matrix") {
            AutonomousCompanyOsHealthCard(
                snapshot = companyOsHealth,
                isBusy = isBusy,
                onRefresh = onRefreshAll,
                allInOneStatus = allInOneStatus,
                onRunAllInOne = onRunAllInOne,
                gmailOAuthStatus = gmailOAuthStatus,
                onGmailResolved = onGmailResolved,
                onSendOwnerReportEmail = onSendOwnerReportEmail,
                onDisconnectGmail = onDisconnectGmail,
                onDisconnectGmailRole = onDisconnectGmailRole
            )
        }

        item(key = "autonomous_ai_company_command") {
            AutonomousCompanyCommandCard(
                gmailOAuthConnected = gmailOAuthStatus.isAuthorizedOnDevice
            )
        }

        item(key = "mayavi_all_rounder_command") {
            MayaviAllRounderCommandCard(
                onOpenRoute = onOpenRoute
            )
        }

        item(key = "mission87_digital_human") {
            Mission87DigitalHumanCard()
        }

        item(key = "m69_acceptance_header") {
            Mission69AcceptanceHeaderCard(
                snapshot = mission69,
                isBusy = isBusy,
                onRunMission69Acceptance = onRunMission69Acceptance
            )
        }

        if (mission69 != null && mission69.phases.isNotEmpty()) {
            items(mission69.phases, key = { it.phaseId }) { phase ->
                Mission69PhaseItemRow(phase = phase)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompanyGlobalProfileCard(
    profile: CompanyGlobalGrowthProfileSnapshot?,
    isBusy: Boolean,
    onRunGlobalGrowthCycle: () -> Unit,
    onRefreshAll: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("m69_company_profile_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = "Bikash AI Studio Global Company Profile",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile?.companyName ?: "BIKASH AI STUDIO",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${profile?.engineName ?: "ADYA SUPREME CINEMA ENGINE"} • इंटरनेशनल ग्रोथ प्रोफ़ाइल",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadgeChip(
                    label = profile?.honestStatusLabel ?: "READY_ZERO_COST_CAP",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            HorizontalDivider()

            ProfileInfoLine(
                icon = Icons.Default.Business,
                label = "मालिक (Owner)",
                value = profile?.ownerName ?: "Bikash Kumar Naik"
            )
            ProfileInfoLine(
                icon = Icons.Default.MovieCreation,
                label = "OTT नेटवर्क",
                value = "${profile?.primaryOttPlatform ?: "PaAbXstreem"} • ${profile?.isolatedAdultPlatform ?: "MISS U TOO X (18+ Isolated)"}"
            )
            ProfileInfoLine(
                icon = Icons.Default.Language,
                label = "ग्लोबल भाषाएँ (${profile?.supportedLanguagesCount ?: 14}+)",
                value = profile?.supportedLanguagesSummary
                    ?: "Hindi, English, Odia, Bengali, Tamil, Telugu, Marathi, Kannada, Malayalam, Punjabi, Gujarati, Spanish, French, Arabic"
            )
            ProfileInfoLine(
                icon = Icons.Default.Shield,
                label = "पार्टनरशिप ईमेल",
                value = profile?.partnershipEmail ?: "partnership.bikashaistudio@gmail.com"
            )

            if (profile != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "इंटरनेशनल बिज़नेस ग्रोथ डैशबोर्ड (Real Room v40)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricPill("मार्केट", "${profile.totalTerritories} देश (${profile.rightsVerifiedTerritories} OK)")
                            MetricPill("मार्केटिंग चैनल", "${profile.totalMarketingChannels} (${profile.apiConnectedMarketingChannels} API)")
                            MetricPill("पार्टनर ट्रैक", "${profile.preparedPartnerProposals}/${profile.totalPartnerTracks}")
                            MetricPill("Sub-CEOs", "${profile.subCeosCount} • ${profile.intelligencePillarsCount} पिलर्स")
                            MetricPill("ट्रेज़री मोड", profile.treasuryBudgetMode)
                            MetricPill("सत्यापित आय", "₹${String.format(Locale.US, "%.2f", profile.treasuryVerifiedRevenueInr)}")
                            MetricPill("खर्च योग्य शेष", "₹${String.format(Locale.US, "%.2f", profile.treasurySpendableInr)}")
                            MetricPill("विस्तार प्रस्ताव", "${profile.expansionEligibleCount}/${profile.expansionProposalsTotal} पात्र")
                        }
                        Text(
                            text = profile.summaryHindi,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRunGlobalGrowthCycle,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("m69_run_global_growth_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = "Run global market growth cycle",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("ग्लोबल मार्केट रिपोर्ट चलाएँ", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onRefreshAll,
                    enabled = !isBusy,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("m69_refresh_global_profile_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh profile and Mission 69 status",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InternationalTerritoryRowCard(region: InternationalMarketRegionSummary) {
    val allowed = region.rightsVerified && region.distributionAllowed
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("m69_territory_${region.territoryCode.lowercase(Locale.US)}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${region.territoryCode} • ${region.territoryName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "भाषाएँ: ${region.languagesCsv} • रेटिंग: ${region.ageRating} • ${region.currencyCode} ${String.format(Locale.US, "%.2f", region.suggestedSvodMonthlyPrice)}/माह",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusBadgeChip(
                label = if (allowed) "RIGHTS_OK" else "RIGHTS_GATE",
                containerColor = if (allowed) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                contentColor = if (allowed) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                }
            )
        }
    }
}

@Composable
private fun Mission69AcceptanceHeaderCard(
    snapshot: Mission69AcceptanceSnapshot?,
    isBusy: Boolean,
    onRunMission69Acceptance: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("m69_acceptance_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MovieCreation,
                    contentDescription = "Mission 69 first real AI short film acceptance",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mission 69: पहली AI शॉर्ट फिल्म स्वीकृति",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = snapshot?.shortFilmTitle ?: "Adya: First Dawn (अद्या: पहली सुबह) • 32s",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadgeChip(
                    label = if (snapshot?.genuineAiFilmAccepted == true) "LIVE_VERIFIED" else "PENDING_GPU_DEVICE",
                    containerColor = if (snapshot?.genuineAiFilmAccepted == true) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    contentColor = if (snapshot?.genuineAiFilmAccepted == true) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = snapshot?.honestSummaryHindi
                            ?: "नियोजन, कहानी, कैरेक्टर DNA व FFmpeg तकनीकी प्रमाण ₹0.00 में तैयार। असली AI GPU वीडियो और असली फ़ोन प्लेबैक अभी लंबित हैं।",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "खर्च सीमा: ${snapshot?.budgetCapMode ?: "ZERO_COST_CAP"} • वास्तविक खर्च: ₹${String.format(Locale.US, "%.2f", snapshot?.actualCostInr ?: 0.0)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onRunMission69Acceptance,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("m69_run_acceptance_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = "Run Mission 69 zero-cost acceptance check",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Mission 69 जांच चलाएँ (₹0.00 कैप)")
            }
        }
    }
}

@Composable
private fun Mission69PhaseItemRow(phase: Mission69PhaseRow) {
    val (bg, fg) = when (phase.status) {
        Mission69CanonicalStatus.LIVE_VERIFIED ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        Mission69CanonicalStatus.AUTOMATED_TEST_PASSED,
        Mission69CanonicalStatus.IMPLEMENTED,
        Mission69CanonicalStatus.CONFIGURED ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        Mission69CanonicalStatus.OWNER_SETUP_REQUIRED,
        Mission69CanonicalStatus.BLOCKED,
        Mission69CanonicalStatus.FAILED ->
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        Mission69CanonicalStatus.NOT_STARTED ->
            MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val icon = if (phase.status == Mission69CanonicalStatus.LIVE_VERIFIED ||
        phase.status == Mission69CanonicalStatus.AUTOMATED_TEST_PASSED
    ) {
        Icons.Default.CheckCircle
    } else {
        Icons.Default.Warning
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("m69_phase_${phase.phaseId.lowercase(Locale.US)}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = phase.status.label,
                tint = fg,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = phase.titleHindi,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = phase.detailHindi,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                StatusBadgeChip(label = phase.status.label, containerColor = bg, contentColor = fg)
            }
        }
    }
}

@Composable
private fun ProfileInfoLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StatusBadgeChip(
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun QuickRouteButton(
    label: String,
    routeId: String,
    tag: String,
    onOpenRoute: (String) -> Unit
) {
    OutlinedButton(
        onClick = { onOpenRoute(routeId) },
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Text(label, maxLines = 1)
    }
}
