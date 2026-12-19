package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.VfxAssetEntity
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import com.example.vfx18.*

data class VfxControlRoomCallbacks(
    val onBack: () -> Unit = {},
    val onRunQc: (Int) -> Unit = {},
    val onSelectScene: (Int) -> Unit = {},
    val onTogglePaidConsent: (Boolean) -> Unit = {},
    val onDismissFeedback: () -> Unit = {},
    val onSelectSection: (VfxWorkspaceSection) -> Unit = {},
    val onSelectEffectCategory: (VfxEffectCategory) -> Unit = {},
    val onGenerateSpecialEffect: (Int, VfxEffectPreset) -> Unit = { _, _ -> },
    val onCreateCgiAsset: (Int, CgiAssetType, String, String, String) -> Unit = { _, _, _, _, _ -> },
    val onImportCustomAsset: (Int, Uri) -> Unit = { _, _ -> },
    val onSearchLibrary: (String) -> Unit = {},
    val onFilterLibrary: (VfxLibraryCategory) -> Unit = {},
    val onToggleFavorite: (String) -> Unit = {},
    val onReuseLibraryAsset: (Int, VfxAssetEntity) -> Unit = { _, _ -> },
    val onAddCompositeLayer: (Int, String, Boolean) -> Unit = { _, _, _ -> },
    val onRefreshPreview: (Int, Long) -> Unit = { _, _ -> },
    val onUpdateLayer: (String, Float?, Float?, Float?, Float?, String?, Boolean?) -> Unit = { _, _, _, _, _, _, _ -> },
    val onMoveLayerZ: (String, Int) -> Unit = { _, _ -> },
    val onUndoTimeline: (Int) -> Unit = {},
    val onRedoTimeline: (Int) -> Unit = {},
    val onSaveTimelineKeyframes: (String, Long, Long, VfxTimelineKeyframe) -> Unit = { _, _, _, _ -> },
    val onDuplicateTimelineItem: (String) -> Unit = {},
    val onReplaceTimelineItem: (String, VfxEffectPreset) -> Unit = { _, _ -> },
    val onAnalyzeSceneVfx: (Int) -> Unit = {},
    val onRespondRecommendation: (String, String, String) -> Unit = { _, _, _ -> },
    val onEnqueueRender: (Int, String, VfxRenderFormatCapability) -> Unit = { _, _, _ -> },
    val onCancelRender: (String) -> Unit = {},
    val onRetryRender: (String, Boolean) -> Unit = { _, _ -> },
    val onTestProvider: (String) -> Unit = {}
)

@Composable
fun VfxControlRoomScreen(
    viewModel: CinemaStudioViewModel,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    val snapshot by viewModel.phase18Workspace.collectAsState()
    val feedback by viewModel.phase18Feedback.collectAsState()
    val isBusy by viewModel.isPhase18Busy.collectAsState()
    val projectId by viewModel.currentProjectId.collectAsState()

    LaunchedEffect(projectId) {
        viewModel.refreshPhase18Workspace(projectId)
    }

    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    val callbacks = remember(viewModel) {
        VfxControlRoomCallbacks(
            onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
            onRunQc = { viewModel.runPhase18QcAudit(it) },
            onSelectScene = { viewModel.selectPhase18Scene(it) },
            onTogglePaidConsent = { viewModel.setPhase18PaidConsent(it) },
            onDismissFeedback = { viewModel.clearPhase18Feedback() },
            onSelectSection = { viewModel.setPhase18Section(it) },
            onSelectEffectCategory = { viewModel.setPhase18EffectCategory(it) },
            onGenerateSpecialEffect = { s, p -> viewModel.generatePhase18SpecialEffect(s, p) },
            onCreateCgiAsset = { s, t, title, rig, fmt -> viewModel.createPhase18CgiAsset(s, t, title, rig, fmt) },
            onImportCustomAsset = { s, uri -> viewModel.importPhase18CustomAsset(s, uri) },
            onSearchLibrary = { viewModel.setPhase18LibrarySearch(it) },
            onFilterLibrary = { viewModel.setPhase18LibraryFilter(it) },
            onToggleFavorite = { viewModel.togglePhase18AssetFavorite(it) },
            onReuseLibraryAsset = { s, a -> viewModel.reusePhase18LibraryAsset(s, a) },
            onAddCompositeLayer = { s, role, chroma -> viewModel.addPhase18CompositeLayer(s, role, chroma) },
            onRefreshPreview = { s, t -> viewModel.refreshPhase18CompositePreview(s, t) },
            onUpdateLayer = { id, op, sc, rot, tmp, mask, chroma ->
                viewModel.updatePhase18Layer(id, op, sc, rot, tmp, mask, chroma)
            },
            onMoveLayerZ = { id, d -> viewModel.movePhase18LayerZ(id, d) },
            onUndoTimeline = { viewModel.undoPhase18Timeline(it) },
            onRedoTimeline = { viewModel.redoPhase18Timeline(it) },
            onSaveTimelineKeyframes = { id, st, dur, kf -> viewModel.updatePhase18TimelineKeyframes(id, st, dur, kf) },
            onDuplicateTimelineItem = { viewModel.duplicatePhase18TimelineItem(it) },
            onReplaceTimelineItem = { id, p -> viewModel.replacePhase18TimelineItem(id, p) },
            onAnalyzeSceneVfx = { viewModel.analyzePhase18SceneVfx(it) },
            onRespondRecommendation = { id, dec, notes -> viewModel.respondPhase18Recommendation(id, dec, notes) },
            onEnqueueRender = { s, pid, cap -> viewModel.enqueuePhase18RenderJob(s, pid, cap) },
            onCancelRender = { viewModel.cancelPhase18RenderJob(it) },
            onRetryRender = { id, fb -> viewModel.retryPhase18RenderJob(id, fb) },
            onTestProvider = { viewModel.testPhase18Provider(it) }
        )
    }

    VfxControlRoomContent(
        snapshot = snapshot,
        feedback = feedback,
        isBusy = isBusy,
        callbacks = callbacks,
        initialTab = initialTab,
        modifier = modifier
    )
}

@Composable
fun VfxControlRoomContent(
    snapshot: VfxControlRoomSnapshot,
    feedback: String?,
    isBusy: Boolean,
    callbacks: VfxControlRoomCallbacks,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("vfx_control_room_screen")
    ) {
        Surface(color = StudioSurface, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = callbacks.onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("vfx_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Studio Dashboard",
                            tint = TextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.vfx_control_room_title),
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.vfx_control_room_subtitle),
                            color = CinemaGold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = { callbacks.onRunQc(snapshot.selectedSceneNumber) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vfx_quick_qc_button"),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CyberCyan.copy(alpha = 0.16f),
                            contentColor = CyberCyan
                        )
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Run QC", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, StudioCardBorder)
                    ) {
                        Text(
                            text = "Project: ${snapshot.projectTitle.take(20)}",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    snapshot.availableScenes.forEach { sceneNum ->
                        FilterChip(
                            selected = sceneNum == snapshot.selectedSceneNumber,
                            onClick = { callbacks.onSelectScene(sceneNum) },
                            label = { Text("Scene $sceneNum", fontSize = 11.sp) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("vfx_scene_chip_$sceneNum")
                        )
                    }
                    FilterChip(
                        selected = snapshot.paidGenerationApproved,
                        onClick = { callbacks.onTogglePaidConsent(!snapshot.paidGenerationApproved) },
                        label = {
                            Text(
                                if (snapshot.paidGenerationApproved) "Paid Cloud Approved" else "Approve Paid Cloud",
                                fontSize = 11.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (snapshot.paidGenerationApproved) Icons.Default.CheckCircle else Icons.Default.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vfx_paid_consent_chip")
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

        if (!feedback.isNullOrBlank()) {
            Surface(
                color = CinemaGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("vfx_feedback_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = feedback,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = callbacks.onDismissFeedback) {
                        Text("Dismiss", color = CinemaGold, fontSize = 11.sp)
                    }
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = StudioSurface,
            contentColor = CinemaGold,
            edgePadding = 8.dp
        ) {
            VfxWorkspaceSection.entries.forEachIndexed { idx, section ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = {
                        selectedTab = idx
                        callbacks.onSelectSection(section)
                    },
                    text = {
                        Text(
                            text = section.title,
                            fontSize = 12.sp,
                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier.testTag("vfx_tab_$idx")
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> VfxStudioAndSpecialFxTab(snapshot = snapshot, callbacks = callbacks)
                1 -> VfxCgiAndLibraryTab(snapshot = snapshot, callbacks = callbacks)
                2 -> VfxCompositorAndTimelineTab(snapshot = snapshot, callbacks = callbacks)
                else -> VfxDirectorRenderQcTab(snapshot = snapshot, callbacks = callbacks)
            }
        }
    }
}
