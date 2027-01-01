package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.premiere49.Phase49GlobalPremiereUiState
import com.example.premiere49.Phase49GlobalPremiereViewModel
import com.example.ui.theme.*
import java.util.Locale
import androidx.compose.material.icons.automirrored.filled.ScheduleSend

/**
 * Tab 1 (Sections 3 & 13): Big-Screen Cinema / Smart TV Experience + Streaming Infrastructure Matrix.
 * Supports Android TV / Google TV D-Pad focus highlights, 16:9 hero banner, 4K badge,
 * multilingual audio/subtitles, profiles, watchlist, and honest cloud infrastructure status.
 */
@Composable
fun BigScreenTvExperienceTab(
    state: Phase49GlobalPremiereUiState,
    viewModel: Phase49GlobalPremiereViewModel,
    isWide: Boolean,
    modifier: Modifier = Modifier
) {
    val featured = state.plans.firstOrNull()
    val audioTracks = listOf("Hindi (Original)", "English", "Tamil", "Telugu", "Spanish", "Japanese")
    val subtitleTracks = listOf("English", "Hindi", "Arabic", "French", "Off")
    val profiles = listOf("Bikash (Owner Cinema)", "Family Cinema", "Global Preview")

    LazyColumn(
        modifier = modifier.testTag("phase49_bigscreen_tv_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 16:9 Big-Screen Cinema Premiere Showcase Hero
        item {
            var heroFocused by remember { mutableStateOf(false) }
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(
                    width = if (heroFocused) 3.dp else 1.5.dp,
                    color = if (heroFocused) CinemaGold else CinemaGold.copy(alpha = 0.55f)
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { heroFocused = it.isFocused }
                    .focusable()
                    .testTag("phase49_tv_hero_showcase")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (isWide) 220.dp else 185.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0E1324), Color(0xFF1D132B), Color(0xFF0D2832))
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = CinemaGold, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "PAABXSTREEM BIG-SCREEN 4K UHD",
                                    color = Color.Black,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            HonestStatusChip(status = featured?.honestStatus ?: "CONFIGURATION_REQUIRED")
                        }
                        Text(
                            text = featured?.movieTitle ?: "Surya Putra: Dawn of Bharat",
                            color = Color.White,
                            fontSize = if (isWide) 24.sp else 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Remote D-Pad Focus Ready • Audio: ${state.control.selectedAudioLanguage} • Subtitles: ${state.control.selectedSubtitleLanguage} • Profile: ${state.control.activeViewerProfileName}",
                            color = CyberCyan,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Honest Playback Note: UI & D-Pad showcase is IMPLEMENTED locally. Live 4K HLS/DASH global streaming requires Cloud CDN, Transcoding, and DRM packaging (CONFIGURATION_REQUIRED).",
                            color = Color(0xFFD0D5E2),
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Button(
                                onClick = {
                                    featured?.let { viewModel.testLivePlaybackGate(it.premiereId) }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CinemaGold,
                                    contentColor = Color.Black
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("phase49_tv_play_premiere_btn")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Test Premiere Playback")
                                Spacer(Modifier.width(6.dp))
                                Text("Premiere Playback Check", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { viewModel.updateBigScreenPrefs(addWatchlist = true) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("phase49_tv_watchlist_btn")
                            ) {
                                Icon(Icons.Default.BookmarkAdd, contentDescription = "Add to Watchlist")
                                Spacer(Modifier.width(6.dp))
                                Text("Watchlist (${state.control.watchlistCount})", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // User Profile, Multilingual Audio & Subtitle Controls
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Big-Screen Viewer Profile, Audio & Subtitles", color = CinemaGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(profiles) { profile ->
                            FilterChip(
                                selected = state.control.activeViewerProfileName == profile,
                                onClick = { viewModel.updateBigScreenPrefs(profileName = profile) },
                                label = { Text(profile, fontSize = 11.sp) },
                                modifier = Modifier.testTag("phase49_profile_chip_${profile.take(6)}")
                            )
                        }
                    }
                    Text("Multilingual Audio Track", color = TextSecondary, fontSize = 11.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(audioTracks) { lang ->
                            FilterChip(
                                selected = state.control.selectedAudioLanguage == lang,
                                onClick = { viewModel.updateBigScreenPrefs(audioLanguage = lang) },
                                label = { Text(lang, fontSize = 11.sp) },
                                modifier = Modifier.testTag("phase49_audio_chip_${lang.take(6)}")
                            )
                        }
                    }
                    Text("Subtitle Controls", color = TextSecondary, fontSize = 11.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(subtitleTracks) { sub ->
                            FilterChip(
                                selected = state.control.selectedSubtitleLanguage == sub,
                                onClick = { viewModel.updateBigScreenPrefs(subtitleLanguage = sub) },
                                label = { Text(sub, fontSize = 11.sp) },
                                modifier = Modifier.testTag("phase49_sub_chip_$sub")
                            )
                        }
                    }
                }
            }
        }

        // Continue Watching & Movie Collections (D-Pad Focusable Cards)
        item {
            Text(
                text = "Continue Watching & Big-Screen Collections (D-Pad Focusable)",
                color = CinemaGold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.plans, key = { it.premiereId }) { plan ->
                    var cardFocused by remember { mutableStateOf(false) }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = StudioSurface),
                        border = BorderStroke(
                            if (cardFocused) 2.5.dp else 1.dp,
                            if (cardFocused) CyberCyan else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .width(230.dp)
                            .onFocusChanged { cardFocused = it.isFocused }
                            .focusable()
                            .clickable { viewModel.testLivePlaybackGate(plan.premiereId) }
                            .testTag("phase49_tv_collection_card_${plan.premiereId}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(plan.movieTitle, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${plan.genre} • Stage ${plan.currentPipelineStageIndex}/11", color = CyberCyan, fontSize = 11.sp)
                            HonestStatusChip(status = plan.honestStatus)
                        }
                    }
                }
            }
        }

        // Section 3 & 13: Big-Screen Ecosystems & Cloud Streaming Infrastructure Matrix
        item {
            Text(
                text = "Big-Screen Platforms & Technical Infrastructure Matrix (${state.bigScreenInfra.size})",
                color = CinemaGold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
        items(state.bigScreenInfra, key = { it.componentId }) { infra ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase49_infra_card_${infra.componentId}")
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
                            text = infra.platformOrLayerName,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        HonestStatusChip(status = infra.honestStatus)
                    }
                    Text(
                        text = "${infra.category} • 4K=${if (infra.supports4kPresentation) "Ready" else "N/A"} • D-Pad=${if (infra.supportsRemoteDpadNav) "Ready" else "N/A"} • Audio/Subs=${if (infra.supportsMultilingualAudioSubtitles) "Ready" else "N/A"}",
                        color = CyberCyan,
                        fontSize = 11.sp
                    )
                    Text(infra.externalDependencyNote, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 15.sp)
                    Text("Budget Guard: ${infra.budgetGuardNote}", color = CinemaGold, fontSize = 10.sp)
                }
            }
        }
    }
}

/**
 * Tab 2 (Section 2 & 9): Worldwide OTT Release Manager (10 Territories + Geo-Rights Guard).
 */
@Composable
fun WorldwideTerritoriesTab(
    state: Phase49GlobalPremiereUiState,
    viewModel: Phase49GlobalPremiereViewModel,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.testTag("phase49_territories_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Worldwide OTT Release Manager (${state.territories.size} Global Territories)",
                color = CinemaGold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Zero-Trust Geo-Rights Rule: Distribution is strictly blocked in any territory until rights are verified and approved by Owner.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
        items(state.territories, key = { it.territoryId }) { t ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase49_territory_card_${t.territoryCode}")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${t.territoryName} (${t.territoryCode})",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        HonestStatusChip(status = t.honestStatus)
                    }
                    Text(
                        text = "TZ: ${t.timezoneId} • Age Rating: ${t.regionalAgeRating} • Window: ${t.scheduledReleaseWindowLocal}",
                        color = CyberCyan,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Subs: ${t.subtitleLanguagesCsv} | Dubbing: ${t.dubbingLanguagesCsv}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "Regional Pricing Plan (Proposed): SVOD %s %.2f/mo • PPV %s %.2f • Rights Verified: %s",
                            t.currencyCode, t.suggestedSvodMonthlyPrice,
                            t.currencyCode, t.suggestedPpvRentalPrice,
                            if (t.rightsVerified) "YES" else "NO (BLOCKED)"
                        ),
                        color = CinemaGold,
                        fontSize = 11.sp
                    )
                    OutlinedButton(
                        onClick = { viewModel.testTerritoryRightsGate(t.territoryCode) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("phase49_territory_gate_btn_${t.territoryCode}")
                    ) {
                        Icon(Icons.Default.Gavel, contentDescription = "Verify Territory Rights", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Verify & Enforce ${t.territoryCode} Geo-Rights Gate", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

/**
 * Tab 3 (Sections 5, 6, 7 & 10): Autonomous Global Marketing CEO, 10 Channels, Scheduler & Audience Intel.
 */
@Composable
fun GlobalMarketingAndIntelTab(
    state: Phase49GlobalPremiereUiState,
    viewModel: Phase49GlobalPremiereViewModel,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.testTag("phase49_marketing_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("AI Promotion Scheduler (Default: Asia/Kolkata)", color = CyberCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Prepares daily trailer/clip/countdown queues for global timezones. Zero paid ad spend without Owner approval; zero unauthenticated external posting.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                    Button(
                        onClick = { viewModel.runPromotionSchedulerNow() },
                        enabled = !state.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("phase49_run_scheduler_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ScheduleSend, contentDescription = "Run Promotion Scheduler")
                        Spacer(Modifier.width(8.dp))
                        Text("Run Asia/Kolkata Promotion Sweep Now", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    if (state.control.lastDailyMarketingReport.isNotBlank()) {
                        Text(
                            text = state.control.lastDailyMarketingReport,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        item {
            Text("Autonomous Global Marketing Channels (${state.campaigns.size})", color = CinemaGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        items(state.campaigns, key = { it.campaignId }) { c ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase49_campaign_card_${c.channelCode}")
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
                        Text(c.channelDisplayName, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        HonestStatusChip(status = c.honestStatus)
                    }
                    Text(
                        text = "${c.timezoneId} • ${c.scheduledWindowLabel} • PaidAd=${if (c.isPaidAdvertising) "YES (INR ${c.proposedBudgetInr.toInt()} — Needs Owner)" else "Organic"}",
                        color = CyberCyan,
                        fontSize = 11.sp
                    )
                    Text("Assets: ${c.assetTypesCsv}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    OutlinedButton(
                        onClick = { viewModel.testCampaignActivation(c.campaignId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("phase49_campaign_gate_btn_${c.channelCode}")
                    ) {
                        Text("Check API / Paid Budget / Permission Gate", fontSize = 11.sp)
                    }
                }
            }
        }

        item {
            Text(
                text = "Global Audience Intelligence (Honest Zero-Fabrication Data)",
                color = CinemaGold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        items(state.audienceIntel, key = { it.intelId }) { intel ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase49_intel_card_${intel.territoryCode}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Territory: ${intel.territoryCode}", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        HonestStatusChip(status = intel.dataProvenance)
                    }
                    Text(
                        text = "Verified Trailer Views: ${intel.verifiedTrailerViews} • Retention: ${intel.verifiedRetentionPercent?.let { "$it%" } ?: "N/A (No live telemetry)"} • Conversion: ${intel.verifiedSubscriptionConversionPercent?.let { "$it%" } ?: "N/A"}",
                        color = CyberCyan,
                        fontSize = 11.sp
                    )
                    Text(intel.strategicRecommendation, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
            }
        }
    }
}

/**
 * Tab 4 (Section 11): Global Distribution Partnership Agent (6 Tracks, partnership.bikashaistudio@gmail.com).
 */
@Composable
fun GlobalPartnersTab(
    state: Phase49GlobalPremiereUiState,
    viewModel: Phase49GlobalPremiereViewModel,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.testTag("phase49_partners_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Global Distribution Partnership Agent (${state.partners.size} Tracks)", color = CinemaGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "Official Business Contact: ${state.control.officialContactEmail} • AI prepares proposals only; NEVER signs contracts or grants distribution rights without Owner approval.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
        items(state.partners, key = { it.partnerId }) { p ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase49_partner_card_${p.partnerId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(p.partnerName, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        HonestStatusChip(status = p.responseStatus)
                    }
                    Text("${p.partnerCategory} • Email: ${p.contactEmailUsed}", color = CyberCyan, fontSize = 11.sp)
                    Text(p.proposalSummary, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 15.sp)
                    OutlinedButton(
                        onClick = { viewModel.preparePartnerProposal(p.partnerId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("phase49_prepare_proposal_btn_${p.partnerId}")
                    ) {
                        Icon(Icons.Default.Description, contentDescription = "Prepare Partner Proposal", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Prepare Proposal (Contract Locked for Owner)", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

/**
 * Tab 5 (Section 14): Emergency Release Suspension Kill Switch, Owner Approval Gates & Immutable Audit Trail.
 */
@Composable
fun OwnerControlAndAuditTab(
    state: Phase49GlobalPremiereUiState,
    viewModel: Phase49GlobalPremiereViewModel,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.testTag("phase49_owner_control_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Emergency Release Suspension Kill Switch
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (state.control.emergencyReleaseSuspensionActive) MaterialTheme.colorScheme.errorContainer
                    else StudioSurface
                ),
                border = BorderStroke(
                    1.5.dp,
                    if (state.control.emergencyReleaseSuspensionActive) MaterialTheme.colorScheme.error else CinemaGold
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Emergency Release Suspension",
                            color = if (state.control.emergencyReleaseSuspensionActive) MaterialTheme.colorScheme.onErrorContainer else CinemaGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Immediately pauses all scheduled global premieres, OTT releases, and autonomous promotions across PaAbXstreem.",
                            color = if (state.control.emergencyReleaseSuspensionActive) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = state.control.emergencyReleaseSuspensionActive,
                        onCheckedChange = { viewModel.toggleEmergencyReleaseSuspension(it) },
                        modifier = Modifier.testTag("phase49_emergency_suspend_switch")
                    )
                }
            }
        }

        // Owner Approval Gates
        item {
            Text("Owner Approval Gates — ${state.control.ownerName} (${state.approvalGates.size})", color = CinemaGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        items(state.approvalGates, key = { it.gateId }) { gate ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase49_gate_card_${gate.gateId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(gate.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        HonestStatusChip(status = gate.status)
                    }
                    Text(gate.hindiExplanation, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Text(
                        text = String.format(Locale.US, "Category: %s • Est. Cost: INR %.2f • By: %s", gate.category, gate.estimatedCostInr, gate.requestedBy),
                        color = CyberCyan,
                        fontSize = 11.sp
                    )
                    if (gate.status == "OWNER_APPROVAL_REQUIRED") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.resolveGate(gate.gateId, approve = true) },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("phase49_approve_gate_${gate.gateId}")
                            ) {
                                Text("Approve", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { viewModel.resolveGate(gate.gateId, approve = false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("phase49_reject_gate_${gate.gateId}")
                            ) {
                                Text("Reject", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Immutable Audit Trail
        item {
            Text("Global Premiere & Rights Audit Trail (${state.auditLogs.size})", color = CinemaGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        items(state.auditLogs.take(25), key = { it.auditId }) { log ->
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase49_audit_${log.auditId}")
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${log.category} • ${log.actor} • [${log.severity}]", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(log.summary, color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                }
            }
        }
    }
}
