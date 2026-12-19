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
import androidx.compose.material.icons.filled.Fingerprint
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

private val PHASE14_TABS = listOf(
    "Dashboard & Audit",
    "DNA & Locks",
    "Refs & Costumes",
    "Scene Memory & Voice",
    "Versions"
)

@Composable
fun CharacterConsistencyHubScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    LaunchedEffect(Unit) {
        viewModel.initializePhase14Hub()
    }

    val projectId by viewModel.currentProjectId.collectAsState()
    val profiles by viewModel.phase14Profiles.collectAsState()
    val references by viewModel.phase14References.collectAsState()
    val memories by viewModel.phase14SceneMemories.collectAsState()
    val costumes by viewModel.phase14Costumes.collectAsState()
    val voices by viewModel.phase14Voices.collectAsState()
    val versions by viewModel.phase14Versions.collectAsState()
    val auditResult by viewModel.phase14AuditResult.collectAsState()
    val dashboardSummary by viewModel.phase14DashboardSummary.collectAsState()
    val feedback by viewModel.phase14Feedback.collectAsState()
    val isBusy by viewModel.isPhase14Busy.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCharacterId by remember(profiles) {
        mutableStateOf(profiles.firstOrNull()?.characterId ?: "")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("character_consistency_hub_screen")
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
                                        .testTag("ch14_back_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Dashboard",
                                        tint = TextPrimary
                                    )
                                }
                                Icon(
                                    Icons.Default.Fingerprint,
                                    contentDescription = null,
                                    tint = NeonEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.character_consistency_hub_title),
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = stringResource(R.string.character_consistency_hub_subtitle),
                                        color = CinemaGold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.runConsistencyAuditPhase14() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("ch14_refresh_btn")
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Refresh Character Consistency",
                                    tint = NeonEmerald
                                )
                            }
                        }

                        if (!feedback.isNullOrBlank()) {
                            Surface(
                                color = NeonEmerald.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ch14_feedback_banner")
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
                                color = NeonEmerald,
                                trackColor = StudioSurfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (profiles.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                profiles.forEach { prof ->
                                    FilterChip(
                                        selected = selectedCharacterId == prof.characterId,
                                        onClick = { selectedCharacterId = prof.characterId },
                                        label = { Text("${prof.characterName} (v${prof.profileVersion})", fontSize = 10.sp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PHASE14_TABS.forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("ch14_tab_$idx"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonEmerald.copy(alpha = 0.22f),
                                        selectedLabelColor = NeonEmerald,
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
                    CharacterDashboardAndAuditTab(
                        summary = dashboardSummary,
                        auditResult = auditResult,
                        onRunAudit = { viewModel.runConsistencyAuditPhase14() }
                    )
                }
                1 -> item {
                    CharacterDnaAndLocksTab(
                        projectId = projectId,
                        selectedProfile = profiles.find { it.characterId == selectedCharacterId },
                        onSaveProfile = { prof, unlock -> viewModel.saveCharacterProfilePhase14(prof, unlock) },
                        onUpdateLocks = { id, upd, approve -> viewModel.updateCharacterLocksPhase14(id, upd, approve) }
                    )
                }
                2 -> item {
                    CharacterRefsAndCostumesTab(
                        selectedCharacterId = selectedCharacterId,
                        references = references.filter { selectedCharacterId.isBlank() || it.characterId == selectedCharacterId },
                        costumes = costumes.filter { selectedCharacterId.isBlank() || it.characterId == selectedCharacterId },
                        onAddReference = { charId, angle, uri -> viewModel.addCharacterReferencePhase14(charId, angle, uri) },
                        onDeleteReference = { refId, confirmed -> viewModel.deleteCharacterReferencePhase14(refId, confirmed) },
                        onSaveCostume = { charId, name, desc, start, end, just ->
                            viewModel.saveCostumeTimelinePhase14(charId, name, desc, start, end, just)
                        }
                    )
                }
                3 -> item {
                    CharacterMemoryAndVoiceTab(
                        projectId = projectId,
                        selectedCharacterId = selectedCharacterId,
                        memories = memories.filter { selectedCharacterId.isBlank() || it.characterId == selectedCharacterId },
                        voices = voices.filter { selectedCharacterId.isBlank() || it.characterId == selectedCharacterId },
                        onRecordMemory = { charId, scene, loc, cloth, cond, emo, props, inj, dlg ->
                            viewModel.recordSceneMemoryPhase14(charId, scene, loc, cloth, cond, emo, props, inj, dlg)
                        },
                        onSaveVoice = { viewModel.saveVoiceDnaPhase14(it) }
                    )
                }
                4 -> item {
                    CharacterVersionControlTab(
                        versions = versions.filter { selectedCharacterId.isBlank() || it.characterId == selectedCharacterId },
                        onRestoreVersion = { viewModel.restoreCharacterVersionPhase14(it) }
                    )
                }
            }
        }
    }
}
