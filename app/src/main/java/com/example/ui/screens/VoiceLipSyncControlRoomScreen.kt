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
import androidx.compose.material.icons.filled.RecordVoiceOver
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

private val PHASE16_TABS = listOf(
    "Dialogue & Lang",
    "Voice DNA & Consent",
    "Acting & Voice Lab",
    "Timeline & Auto",
    "Lip-Sync & QC"
)

@Composable
fun VoiceLipSyncControlRoomScreen(
    viewModel: CinemaStudioViewModel,
    initialTab: Int? = null,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    val projectId by viewModel.currentProjectId.collectAsState()
    val workspace by viewModel.phase16Workspace.collectAsState()
    val multilingualPreview by viewModel.phase16MultilingualPreview.collectAsState()
    val feedback by viewModel.phase16Feedback.collectAsState()
    val isBusy by viewModel.isPhase16Busy.collectAsState()
    val previewPlayingUri by viewModel.phase16PlayingAudioUri.collectAsState()
    val vmTab by viewModel.voiceLipSyncInitialTab.collectAsState()
    val projectAssets by viewModel.projectAssets.collectAsState()

    LaunchedEffect(projectId) {
        viewModel.refreshPhase16Workspace(projectId)
    }

    var selectedTab by remember(initialTab, vmTab) {
        mutableIntStateOf((initialTab ?: vmTab).coerceIn(0, PHASE16_TABS.lastIndex))
    }
    var sceneNum by remember { mutableIntStateOf(1) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("voice_lipsync_control_room_screen")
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
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Studio Dashboard",
                                        tint = CinemaGold
                                    )
                                }
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.RecordVoiceOver,
                                            contentDescription = null,
                                            tint = CyberCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.voice_lipsync_studio_title),
                                            color = TextPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.voice_lipsync_studio_subtitle),
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.refreshPhase16Workspace(projectId, sceneNum) },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh Workspace", tint = CyberCyan)
                            }
                        }

                        // Scene selector + Paid API Approval toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1, 2, 3, 4).forEach { s ->
                                    FilterChip(
                                        selected = sceneNum == s,
                                        onClick = {
                                            sceneNum = s
                                            viewModel.refreshPhase16Workspace(projectId, s)
                                        },
                                        label = { Text("Scene $s", fontSize = 11.sp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Approve Paid Cloud Voice / Lip-Sync Operations",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = workspace.paidGenerationApproved,
                                onCheckedChange = { viewModel.setPhase16PaidApproval(it) },
                                modifier = Modifier.testTag("vls_paid_approval_switch")
                            )
                        }

                        Button(
                            onClick = { viewModel.navigateTo(AppScreen.PHASE24_AUDIO_ENGINE) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("open_phase24_audio_studio_button")
                        ) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Open Phase 24 Supreme Voice, Music & Lip-Sync Engine",
                                color = StudioBackground,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PHASE16_TABS.forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    label = { Text(label, fontSize = 11.sp) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("vls_tab_$idx")
                                )
                            }
                        }
                    }
                }
            }

            if (isBusy) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = CyberCyan) }
            }

            feedback?.let { msg ->
                item {
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(msg, color = TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = { viewModel.clearPhase16Feedback() },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss feedback", tint = TextMuted)
                            }
                        }
                    }
                }
            }

            item {
                when (selectedTab) {
                    0 -> VlsDialogueDirectorTab(
                        projectId = projectId,
                        sceneNumber = sceneNum,
                        workspace = workspace,
                        multilingualPreview = multilingualPreview,
                        onGenerateDialogue = { viewModel.generatePhase16Dialogue(it) },
                        onEditOrApproveLine = { lineId, newText, approve ->
                            viewModel.editOrApprovePhase16Line(lineId, newText, approve)
                        },
                        onRegenerateLine = { lineId, emotion ->
                            viewModel.regeneratePhase16Line(lineId, emotion)
                        },
                        onPreviewAdaptation = { lineId, targetLang ->
                            viewModel.previewPhase16MultilingualAdaptation(lineId, targetLang)
                        },
                        onApplyAdaptation = { lineId, targetLang, text, approved ->
                            viewModel.applyPhase16MultilingualAdaptation(lineId, targetLang, text, approved)
                        }
                    )
                    1 -> VlsVoiceDnaAndConsentTab(
                        projectId = projectId,
                        workspace = workspace,
                        onSaveVoiceProfile = { charId, voiceId, lang, accent, pitch, speed, tone, texture, range, pron, prov ->
                            viewModel.savePhase16VoiceProfile(charId, voiceId, lang, accent, pitch, speed, tone, texture, range, pron, prov)
                        },
                        onGrantConsent = { charId, owner, granted, uri, prov ->
                            viewModel.registerPhase16VoiceConsent(charId, owner, granted, uri, prov)
                        },
                        onRevokeConsent = { viewModel.revokePhase16VoiceConsent(it) }
                    )
                    2 -> VlsActingAndVoiceGenTab(
                        projectId = projectId,
                        sceneNumber = sceneNum,
                        workspace = workspace,
                        previewPlayingUri = previewPlayingUri,
                        onGenerateActing = { em, st, note, prov ->
                            viewModel.generatePhase16ActingDirections(sceneNum, em, st, note, prov)
                        },
                        onGenerateVoiceLine = { lineId, prov ->
                            viewModel.synthesizePhase16VoiceLine(lineId, prov)
                        },
                        onToggleAudioPreview = { viewModel.togglePhase16AudioPreview(it) },
                        onExportMasterWav = { viewModel.exportPhase16AudioWav(it) }
                    )
                    3 -> VlsTimelineAndSceneAutoTab(
                        projectId = projectId,
                        sceneNumber = sceneNum,
                        workspace = workspace,
                        onAdjustTiming = { lineId, s, e -> viewModel.adjustPhase16LineTiming(lineId, s, e) },
                        onApproveSequence = { viewModel.approvePhase16DialogueSequence(it) },
                        onRunAutoSceneVoice = { sc, prov -> viewModel.runPhase16AutoSceneVoice(sc, prov) },
                        onApproveSceneVoiceJob = { viewModel.approvePhase16SceneJob(it) }
                    )
                    else -> VlsLipSyncContinuityQcTab(
                        projectId = projectId,
                        sceneNumber = sceneNum,
                        workspace = workspace,
                        onRunLipSync = { lineId, charId, vPath, aPath, prov ->
                            viewModel.runPhase16LipSyncJob(sceneNum, lineId, charId, vPath, aPath, prov)
                        },
                        onRunContinuityAndQc = { viewModel.runPhase16ContinuityAndQc(sceneNum) },
                        availableVideoAssets = projectAssets.filter { it.mediaType == "VIDEO" },
                        onOpenProviderSettings = { viewModel.navigateTo(AppScreen.PROVIDER_CONFIGURATION) },
                        onMuxTrackLocal = { lineId, charId, vPath, aPath ->
                            viewModel.muxDialogueAudioOntoVideo(sceneNum, lineId, charId, vPath, aPath)
                        },
                        onSaveOutputToTimeline = { uri, durSec ->
                            viewModel.saveAssetToProjectTimeline(
                                assetUri = uri,
                                title = "S$sceneNum Lip-Sync Master",
                                mediaType = "VIDEO",
                                durationSeconds = durSec.coerceAtLeast(1),
                                sceneNumber = sceneNum
                            )
                        }
                    )
                }
            }
        }
    }
}
