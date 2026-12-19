package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.ColorGradeFilmGenre
import com.example.ai.SuggestedColorGradePreset
import com.example.data.local.EditColorGradeEntity
import com.example.editor19.VideoFrameExtractor
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.CinemaStudioViewModel.AiColorGradeUiState
import com.example.ui.components.ColorGradeFrameMonitorCard
import com.example.ui.components.ColorMatrixFineTuneCard
import com.example.ui.components.LightingDiagnosisCard
import com.example.ui.components.SuggestedColorPresetCard
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioCardBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * AI Cinematic Color Grade Engine screen powered by Firebase AI Logic (`gemini-3.8-flash`).
 * Uses the zero-permission Android Photo Picker (`PickVisualMedia`) to extract video or image
 * frames, analyzes them with Gemini Vision, and previews/applies genre-inspired LUT presets.
 */
@Composable
fun AiCinematicColorGradeScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val uiState by viewModel.aiColorGradeState.collectAsState()
    val activeGrade by viewModel.aiColorGradeActiveGrade.collectAsState()
    val statusMessage by viewModel.aiColorGradeStatusMessage.collectAsState()
    val activeProject by viewModel.activeProject.collectAsState()
    val projectAssets by viewModel.projectAssets.collectAsState()

    var frameBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedMediaUri by remember { mutableStateOf<Uri?>(null) }
    var sourceLabel by remember { mutableStateOf<String?>(null) }
    var isVideoSource by remember { mutableStateOf(false) }
    var videoDurationMs by remember { mutableLongStateOf(0L) }
    var frameTimestampMs by remember { mutableLongStateOf(0L) }
    var frameLoadError by remember { mutableStateOf<String?>(null) }
    var scrubJob by remember { mutableStateOf<Job?>(null) }

    val latestVisualAsset = remember(projectAssets) {
        projectAssets.firstOrNull { asset ->
            asset.assetUri.isNotBlank() &&
                (asset.mediaType.equals("VIDEO", ignoreCase = true) ||
                    asset.mediaType.equals("IMAGE", ignoreCase = true))
        }
    }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                frameLoadError = null
                val extracted = VideoFrameExtractor.extractFrameFromUri(
                    context = context,
                    uri = uri,
                    timestampMs = 0L
                )
                extracted.onSuccess { frame ->
                    frameBitmap = frame.bitmap
                    selectedMediaUri = frame.sourceUri
                    sourceLabel = frame.sourceLabel
                    isVideoSource = frame.isVideo
                    videoDurationMs = frame.durationMs
                    frameTimestampMs = frame.timestampMs
                }.onFailure { err ->
                    frameLoadError = err.localizedMessage ?: "Failed extracting frame from selected media."
                }
            }
        }
    }

    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    AiCinematicColorGradeContent(
        uiState = uiState,
        activeGrade = activeGrade,
        projectTitle = activeProject.title,
        statusMessage = statusMessage,
        frameBitmap = frameBitmap,
        sourceLabel = sourceLabel,
        isVideo = isVideoSource,
        videoDurationMs = videoDurationMs,
        frameTimestampMs = frameTimestampMs,
        frameLoadError = frameLoadError,
        hasStudioAsset = latestVisualAsset != null,
        onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
        onPickMedia = {
            mediaPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
            )
        },
        onLoadStudioAsset = {
            val asset = latestVisualAsset ?: return@AiCinematicColorGradeContent
            coroutineScope.launch {
                frameLoadError = null
                val rawUri = asset.assetUri
                val result = if (rawUri.startsWith("content://") || rawUri.startsWith("file://")) {
                    VideoFrameExtractor.extractFrameFromUri(context, Uri.parse(rawUri), 0L)
                } else {
                    VideoFrameExtractor.extractFrameFromLocalPath(rawUri, 0L)
                }
                result.onSuccess { frame ->
                    frameBitmap = frame.bitmap
                    selectedMediaUri = frame.sourceUri
                    sourceLabel = "${asset.title} (Studio)"
                    isVideoSource = frame.isVideo
                    videoDurationMs = frame.durationMs
                    frameTimestampMs = frame.timestampMs
                }.onFailure { err ->
                    frameLoadError = err.localizedMessage ?: "Could not load frame from studio asset."
                }
            }
        },
        onScrubVideoTimestamp = { targetMs ->
            frameTimestampMs = targetMs
            val uri = selectedMediaUri ?: return@AiCinematicColorGradeContent
            scrubJob?.cancel()
            scrubJob = coroutineScope.launch {
                val res = VideoFrameExtractor.extractFrameFromUri(
                    context = context,
                    uri = uri,
                    timestampMs = targetMs
                )
                res.onSuccess { frame ->
                    frameBitmap = frame.bitmap
                    frameTimestampMs = frame.timestampMs
                }
            }
        },
        onAnalyzeFrame = { genres, intent ->
            val bmp = frameBitmap ?: return@AiCinematicColorGradeContent
            viewModel.analyzeVideoFrameForColorGrade(
                frameBitmap = bmp,
                targetGenres = genres,
                sceneIntent = intent
            )
        },
        onSelectPreset = { preset ->
            viewModel.selectSuggestedColorPreset(preset)
        },
        onUpdateGrade = { updated ->
            viewModel.updateAiColorGradePreview(updated)
        },
        onApplyGradeToProject = {
            viewModel.applyAiColorGradeToProject(activeGrade, navigateToPostProd = false)
        },
        onOpenPostProduction = {
            viewModel.applyAiColorGradeToProject(activeGrade, navigateToPostProd = true)
        },
        onDismissFeedback = {
            frameLoadError = null
            viewModel.clearAiColorGradeFeedback()
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiCinematicColorGradeContent(
    uiState: AiColorGradeUiState,
    activeGrade: EditColorGradeEntity,
    projectTitle: String,
    statusMessage: String?,
    frameBitmap: Bitmap?,
    sourceLabel: String?,
    isVideo: Boolean,
    videoDurationMs: Long,
    frameTimestampMs: Long,
    frameLoadError: String?,
    hasStudioAsset: Boolean,
    onBack: () -> Unit,
    onPickMedia: () -> Unit,
    onLoadStudioAsset: () -> Unit,
    onScrubVideoTimestamp: (Long) -> Unit,
    onAnalyzeFrame: (selectedGenres: List<String>, sceneIntent: String) -> Unit,
    onSelectPreset: (SuggestedColorGradePreset) -> Unit,
    onUpdateGrade: (EditColorGradeEntity) -> Unit,
    onApplyGradeToProject: () -> Unit,
    onOpenPostProduction: () -> Unit,
    onDismissFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedGenres by remember {
        mutableStateOf(
            setOf(
                ColorGradeFilmGenre.NEO_NOIR_THRILLER.displayName,
                ColorGradeFilmGenre.SCI_FI_ANAMORPHIC.displayName,
                ColorGradeFilmGenre.GOLDEN_HOUR_DRAMA.displayName
            )
        )
    }
    var sceneIntent by remember { mutableStateOf("") }
    var showOriginal by remember { mutableStateOf(false) }

    val isAnalyzing = uiState is AiColorGradeUiState.Analyzing

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("ai_color_grade_screen"),
        containerColor = DeepCharcoal,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.ai_color_grade_title),
                                color = TextPrimary,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = CinemaGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "GEMINI VISION",
                                    color = CinemaGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Project: $projectTitle • ${stringResource(R.string.ai_color_grade_subtitle)}",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ai_color_grade_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Studio Dashboard",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBlack)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(StudioBackground),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 780.dp)
                    .fillMaxWidth()
                    .testTag("ai_color_grade_list"),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Status or local media extraction error banner
                if (!statusMessage.isNullOrBlank() || !frameLoadError.isNullOrBlank()) {
                    item(key = "feedback_banner") {
                        val isError = !frameLoadError.isNullOrBlank()
                        val accent = if (isError) AdyaElectricRed else NeonEmerald
                        Surface(
                            color = accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("color_grade_feedback_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = frameLoadError ?: statusMessage.orEmpty(),
                                        color = TextPrimary,
                                        fontSize = 12.sp
                                    )
                                }
                                TextButton(
                                    onClick = onDismissFeedback,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Dismiss", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // 1. Live Video Frame Preview Monitor + Photo Picker + Scrubber
                item(key = "monitor") {
                    ColorGradeFrameMonitorCard(
                        frameBitmap = frameBitmap,
                        sourceLabel = sourceLabel,
                        isVideo = isVideo,
                        videoDurationMs = videoDurationMs,
                        frameTimestampMs = frameTimestampMs,
                        activeGrade = activeGrade,
                        showOriginal = showOriginal,
                        hasStudioAsset = hasStudioAsset,
                        onToggleOriginal = { showOriginal = !showOriginal },
                        onPickMedia = onPickMedia,
                        onLoadStudioAsset = onLoadStudioAsset,
                        onScrubVideoTimestamp = onScrubVideoTimestamp
                    )
                }

                // 2. Film Genre Inspiration Selector & Gemini Analyze Trigger
                item(key = "genre_controls") {
                    Surface(
                        color = StudioSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CharcoalBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("color_grade_controls_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = null,
                                    tint = CinemaGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.ai_color_grade_genre_heading),
                                    color = CinemaGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.7.sp
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ColorGradeFilmGenre.entries.forEach { genre ->
                                    val isChosen = selectedGenres.contains(genre.displayName)
                                    Surface(
                                        color = if (isChosen) CinemaGold.copy(alpha = 0.18f) else ObsidianCore,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isChosen) CinemaGold else CharcoalBorder
                                        ),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 40.dp)
                                            .clickable {
                                                selectedGenres = if (isChosen && selectedGenres.size > 1) {
                                                    selectedGenres - genre.displayName
                                                } else if (!isChosen && selectedGenres.size < 4) {
                                                    selectedGenres + genre.displayName
                                                } else {
                                                    selectedGenres
                                                }
                                            }
                                            .testTag("color_grade_genre_${genre.name}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = genre.displayName,
                                                color = if (isChosen) CinemaGold else TextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = sceneIntent,
                                onValueChange = { sceneIntent = it },
                                label = { Text(stringResource(R.string.ai_color_grade_intent_label), fontSize = 12.sp) },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.ai_color_grade_intent_placeholder),
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CinemaGold,
                                    unfocusedBorderColor = StudioCardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedLabelColor = CinemaGold,
                                    unfocusedLabelColor = TextSecondary,
                                    focusedContainerColor = ObsidianCore,
                                    unfocusedContainerColor = ObsidianCore
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("color_grade_intent_input")
                            )

                            Button(
                                onClick = {
                                    showOriginal = false
                                    onAnalyzeFrame(selectedGenres.toList(), sceneIntent)
                                },
                                enabled = frameBitmap != null && !isAnalyzing,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CinemaGold,
                                    contentColor = ObsidianBlack,
                                    disabledContainerColor = StudioSurfaceVariant,
                                    disabledContentColor = TextMuted
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("color_grade_analyze_btn")
                            ) {
                                if (isAnalyzing) {
                                    CircularProgressIndicator(
                                        color = ObsidianBlack,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    text = stringResource(R.string.ai_color_grade_analyze_cta),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            if (isAnalyzing) {
                                Surface(
                                    color = ObsidianBlack,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("color_grade_loading_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = CyberCyan,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.ai_color_grade_analyzing),
                                            color = TextPrimary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            if (uiState is AiColorGradeUiState.Error) {
                                Surface(
                                    color = AdyaElectricRed.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, AdyaElectricRed.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("color_grade_error_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = uiState.message,
                                            color = TextPrimary,
                                            fontSize = 12.sp
                                        )
                                        if (frameBitmap != null) {
                                            TextButton(
                                                onClick = { onAnalyzeFrame(selectedGenres.toList(), sceneIntent) },
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Refresh,
                                                    contentDescription = null,
                                                    tint = CinemaGold,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("Retry Analysis", color = CinemaGold, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Gemini Vision Lighting Diagnosis & Genre-Inspired Presets
                if (uiState is AiColorGradeUiState.Success) {
                    item(key = "lighting_diagnosis") {
                        LightingDiagnosisCard(
                            frameSummary = uiState.analysis.frameSummary,
                            diagnosis = uiState.analysis.lightingDiagnosis
                        )
                    }

                    item(key = "presets_heading") {
                        Text(
                            text = "${stringResource(R.string.ai_color_grade_presets_heading)} (${uiState.analysis.presets.size})",
                            color = CinemaGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(
                        items = uiState.analysis.presets,
                        key = { it.presetId }
                    ) { preset ->
                        SuggestedColorPresetCard(
                            preset = preset,
                            isSelected = preset.presetId == uiState.selectedPresetId,
                            onSelect = {
                                showOriginal = false
                                onSelectPreset(preset)
                            }
                        )
                    }
                }

                // 4. Live Color Matrix Fine-Tune & Project Apply Controls
                item(key = "finetune_console") {
                    ColorMatrixFineTuneCard(
                        activeGrade = activeGrade,
                        onUpdateGrade = { updated ->
                            showOriginal = false
                            onUpdateGrade(updated)
                        },
                        onApplyToProject = onApplyGradeToProject,
                        onOpenPostProduction = onOpenPostProduction
                    )
                }
            }
        }
    }
}
