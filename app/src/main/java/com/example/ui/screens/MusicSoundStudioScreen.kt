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
import androidx.compose.material.icons.filled.LibraryMusic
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

private val PHASE17_TABS = listOf(
    "Music & BGM",
    "SFX, Atmos & ID",
    "Timeline & Director",
    "Mix & Audio QC",
    "Library & Export"
)

@Composable
fun MusicSoundStudioScreen(
    viewModel: CinemaStudioViewModel,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    val projectId by viewModel.currentProjectId.collectAsState()
    val workspace by viewModel.phase17Workspace.collectAsState()
    val feedback by viewModel.phase17Feedback.collectAsState()
    val isBusy by viewModel.isPhase17Busy.collectAsState()
    val playingPath by viewModel.phase16PlayingAudioUri.collectAsState()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, PHASE17_TABS.lastIndex)) }
    var sceneNum by remember { mutableIntStateOf(1) }

    LaunchedEffect(projectId, sceneNum) {
        viewModel.refreshPhase17Workspace(projectId, sceneNum)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("music_sound_studio_screen")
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
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Studio Dashboard", tint = CinemaGold)
                                }
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = stringResource(R.string.music_sound_studio_title),
                                            color = TextPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.music_sound_studio_subtitle),
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.refreshPhase17Workspace(projectId, sceneNum) },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh Music & Sound Workspace", tint = CyberCyan)
                            }
                        }

                        // Scene + Language selectors
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1, 2, 3, 4).forEach { s ->
                                FilterChip(
                                    selected = sceneNum == s,
                                    onClick = { sceneNum = s },
                                    label = { Text("Scene $s", fontSize = 11.sp) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                            listOf("Hindi", "English", "Odia").forEach { lang ->
                                FilterChip(
                                    selected = workspace.activeLanguage == lang,
                                    onClick = { viewModel.setPhase17Language(lang) },
                                    label = { Text(lang, fontSize = 11.sp) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Paid Cloud Music/SFX Approval", color = TextSecondary, fontSize = 11.sp)
                            Switch(
                                checked = workspace.paidGenerationApproved,
                                onCheckedChange = { viewModel.setPhase17PaidApproval(it) },
                                modifier = Modifier.testTag("mss_paid_approval_switch")
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Include Optional Narration Track", color = TextSecondary, fontSize = 11.sp)
                            Switch(
                                checked = workspace.includeOptionalNarration,
                                onCheckedChange = { viewModel.setPhase17IncludeNarration(it) }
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
                            Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Open Phase 24 Supreme Voice, Music & Lip-Sync Engine",
                                color = StudioBackground,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PHASE17_TABS.forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    label = { Text(label, fontSize = 11.sp) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mss_tab_$idx")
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
                                onClick = { viewModel.clearPhase17Feedback() },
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
                    0 -> MssMusicComposerAndBgmTab(
                        projectId = projectId,
                        sceneNumber = sceneNum,
                        workspace = workspace,
                        playingPath = playingPath,
                        onGenerateMusic = { req, parentId -> viewModel.generatePhase17Music(req, parentId) },
                        onGenerateBgm = { theme, inten, dur -> viewModel.generatePhase17Bgm(sceneNum, theme, inten, dur) },
                        onApproveAsset = { viewModel.approvePhase17AudioAsset(it) },
                        onTogglePreview = { viewModel.togglePhase16AudioPreview(it) },
                        onAddToTimeline = { track, asset -> viewModel.addPhase17AssetToTimeline(sceneNum, track, asset) }
                    )
                    1 -> MssSfxEnvironmentActionTab(
                        sceneNumber = sceneNum,
                        workspace = workspace,
                        playingPath = playingPath,
                        onGenerateSfx = { preset, inten -> viewModel.generatePhase17Sfx(sceneNum, preset, inten) },
                        onGenerateEnv = { preset, inten -> viewModel.generatePhase17Env(sceneNum, preset, inten) },
                        onGenerateActionCue = { preset, off, inten -> viewModel.generatePhase17ActionSound(sceneNum, preset, off, inten) },
                        onSaveCharacterAudioIdentity = { cid, motif, scale, inten ->
                            viewModel.savePhase17CharacterAudioIdentity(cid, motif, scale, inten)
                        },
                        onTogglePreview = { viewModel.togglePhase16AudioPreview(it) },
                        onAddToTimeline = { track, asset -> viewModel.addPhase17AssetToTimeline(sceneNum, track, asset) }
                    )
                    2 -> MssTimelineAndDirectorTab(
                        sceneNumber = sceneNum,
                        workspace = workspace,
                        onRunSceneDirector = { sc, approved -> viewModel.runPhase17SceneAudioDirector(sc, approved) },
                        onSyncPhase16Dialogues = { viewModel.syncPhase16DialoguesIntoPhase17Timeline() },
                        onUpdateClipMix = { id, v, p, loop, mute, solo, fi, fo, eL, eM, eH, cmp, rev, nr ->
                            viewModel.updatePhase17ClipMix(id, v, p, loop, mute, solo, fi, fo, eL, eM, eH, cmp, rev, nr)
                        },
                        onTrimClip = { id, s, e -> viewModel.trimPhase17Clip(id, s, e) },
                        onSplitClip = { id, mid -> viewModel.splitPhase17Clip(id, mid) },
                        onMoveClip = { id, off -> viewModel.movePhase17Clip(id, off) },
                        onDeleteClip = { viewModel.deletePhase17Clip(it) }
                    )
                    3 -> MssMixingAndQcTab(
                        sceneNumber = sceneNum,
                        workspace = workspace,
                        onUpdateClipMix = { id, v, p, loop, mute, solo, fi, fo, eL, eM, eH, cmp, rev, nr ->
                            viewModel.updatePhase17ClipMix(id, v, p, loop, mute, solo, fi, fo, eL, eM, eH, cmp, rev, nr)
                        },
                        onSaveApprovedMix = { label -> viewModel.renderAndSavePhase17Mix(sceneNum, label) },
                        onRunAudioQc = { viewModel.runPhase17QcAudit(sceneNum) }
                    )
                    else -> MssLibraryExportProviderTab(
                        workspace = workspace,
                        playingPath = playingPath,
                        onTogglePreview = { viewModel.togglePhase16AudioPreview(it) },
                        onDeleteAssetConfirmed = { viewModel.deletePhase17AssetConfirmed(it) },
                        onExportAudio = { scope, fmt, name -> viewModel.exportPhase17Audio(sceneNum, scope, fmt, name) },
                        onTestProvider = { viewModel.testPhase17AudioProvider(it) }
                    )
                }
            }
        }
    }
}
