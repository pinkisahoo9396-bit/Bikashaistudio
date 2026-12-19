package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.findActivity
import com.example.data.firestore.CinematicAspectRatio
import com.example.data.firestore.ExportCodec
import com.example.data.firestore.ExportFrameRate
import com.example.data.firestore.ExportResolution
import com.example.data.firestore.FirestoreExportPreset
import com.example.data.firestore.computeExportDimensions
import com.example.data.firestore.recommendedBitrateMbps
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.CinemaStudioViewModel.ExportPresetsUiState
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.AdyaNeonOrange
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioCardBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * Cinema Export Presets Configuration Screen backed by Cloud Firestore (`/users/{userId}/export_presets`).
 *
 * Allows authenticated creators to toggle between 4K & 1080p resolution tiers, 24/30/60 fps cadences,
 * and theatrical/streaming aspect ratios (2.39:1, 1.85:1, 16:9, 1.90:1, 9:16) with live framing preview,
 * and persist or apply presets directly to Engine 20: Cinema Rendering Engine.
 */
@Composable
fun CinemaExportPresetsScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val presetsUiState by viewModel.exportPresetsUiState.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val activePreset by viewModel.activeExportPreset.collectAsState()
    val isSaving by viewModel.isSavingExportPreset.collectAsState()
    val statusMessage by viewModel.exportPresetStatusMessage.collectAsState()
    val errorMessage by viewModel.exportPresetErrorMessage.collectAsState()
    val authStatusMessage by viewModel.googleSignInStatusMessage.collectAsState()
    val authErrorMessage by viewModel.googleSignInError.collectAsState()

    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    CinemaExportPresetsContent(
        uiState = presetsUiState,
        isSignedIn = currentUser != null,
        userDisplayLabel = currentUser?.email ?: currentUser?.displayName,
        activePreset = activePreset,
        isSaving = isSaving,
        statusMessage = statusMessage ?: authStatusMessage,
        errorMessage = errorMessage ?: authErrorMessage,
        onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
        onNavigateToRender = { viewModel.navigateToEngine(20) },
        onGoogleSignIn = {
            context.findActivity()?.let { activity ->
                viewModel.signInWithGoogle(activity)
            }
        },
        onSavePreset = { preset, onSaved ->
            viewModel.saveExportPreset(preset, onSaved)
        },
        onApplyPreset = { preset ->
            viewModel.applyExportPreset(preset)
        },
        onSetDefaultPreset = { presetId ->
            viewModel.setDefaultExportPreset(presetId)
        },
        onDeletePreset = { presetId ->
            viewModel.deleteExportPreset(presetId)
        },
        onSeedStarterPresets = {
            viewModel.seedStarterExportPresets()
        },
        onDismissFeedback = {
            viewModel.clearExportPresetFeedback()
            viewModel.clearGoogleAuthFeedback()
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CinemaExportPresetsContent(
    uiState: ExportPresetsUiState,
    isSignedIn: Boolean,
    userDisplayLabel: String?,
    activePreset: FirestoreExportPreset?,
    isSaving: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onBack: () -> Unit,
    onNavigateToRender: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSavePreset: (FirestoreExportPreset, (FirestoreExportPreset) -> Unit) -> Unit,
    onApplyPreset: (FirestoreExportPreset) -> Unit,
    onSetDefaultPreset: (String) -> Unit,
    onDeletePreset: (String) -> Unit,
    onSeedStarterPresets: () -> Unit,
    onDismissFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingPresetId by remember { mutableStateOf("") }
    var presetName by remember { mutableStateOf("4K Anamorphic Scope 24p") }
    var selectedResolution by remember { mutableStateOf(ExportResolution.UHD_4K) }
    var selectedFrameRate by remember { mutableStateOf(ExportFrameRate.FPS_24) }
    var selectedAspectRatio by remember { mutableStateOf(CinematicAspectRatio.SCOPE_239) }
    var selectedCodec by remember { mutableStateOf(ExportCodec.H265_HEVC) }
    var bitrateMbps by remember { mutableIntStateOf(35) }
    var includeSubtitles by remember { mutableStateOf(true) }
    var includeTitleCard by remember { mutableStateOf(true) }
    var setAsDefault by remember { mutableStateOf(true) }

    val (computedWidth, computedHeight) = remember(selectedResolution, selectedAspectRatio) {
        computeExportDimensions(selectedResolution, selectedAspectRatio)
    }

    fun loadPresetIntoEditor(preset: FirestoreExportPreset) {
        editingPresetId = preset.presetId.ifBlank { preset.id }
        presetName = preset.name
        selectedResolution = ExportResolution.fromKey(preset.resolution)
        selectedFrameRate = ExportFrameRate.fromFps(preset.frameRate)
        selectedAspectRatio = CinematicAspectRatio.fromKey(preset.aspectRatio)
        selectedCodec = ExportCodec.fromId(preset.codec)
        bitrateMbps = preset.bitrateMbps.coerceIn(4, 150)
        includeSubtitles = preset.includeSubtitles
        includeTitleCard = preset.includeTitleCard
        setAsDefault = preset.isDefault
    }

    fun resetEditorForNew() {
        editingPresetId = ""
        presetName = "${selectedResolution.key} ${selectedAspectRatio.label} ${selectedFrameRate.fps}p"
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("cinema_export_presets_screen"),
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
                                text = stringResource(R.string.export_presets_title),
                                color = TextPrimary,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = if (isSignedIn) NeonEmerald.copy(alpha = 0.16f) else CinemaGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSignedIn) NeonEmerald.copy(alpha = 0.5f) else CinemaGold.copy(alpha = 0.5f)
                                )
                            ) {
                                Text(
                                    text = if (isSignedIn) "FIRESTORE SYNC" else "AUTH REQUIRED",
                                    color = if (isSignedIn) NeonEmerald else CinemaGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.export_presets_subtitle),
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
                        modifier = Modifier.testTag("export_presets_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Dashboard",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onNavigateToRender,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("export_presets_open_render_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MovieFilter,
                            contentDescription = null,
                            tint = NeonGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Render",
                            color = NeonGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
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
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .testTag("export_presets_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Status / Error Feedback Banner
                if (!statusMessage.isNullOrBlank() || !errorMessage.isNullOrBlank()) {
                    item(key = "feedback_banner") {
                        val isError = !errorMessage.isNullOrBlank()
                        val accent = if (isError) AdyaElectricRed else NeonEmerald
                        Surface(
                            color = accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_preset_feedback_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isError) Icons.Default.CloudOff else Icons.Default.CloudDone,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = errorMessage ?: statusMessage.orEmpty(),
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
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

                // Live Framing Viewport Preview Monitor
                item(key = "framing_preview") {
                    CinemaFramePreviewMonitor(
                        resolution = selectedResolution,
                        frameRate = selectedFrameRate,
                        aspectRatio = selectedAspectRatio,
                        codec = selectedCodec,
                        bitrateMbps = bitrateMbps,
                        widthPx = computedWidth,
                        heightPx = computedHeight
                    )
                }

                // Preset Builder & Parameter Toggles Card
                item(key = "preset_configurator") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                        border = BorderStroke(1.dp, StudioCardBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AspectRatio,
                                        contentDescription = null,
                                        tint = CinemaGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (editingPresetId.isBlank()) "NEW EXPORT PRESET" else "EDITING SAVED PRESET",
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.6.sp
                                    )
                                }
                                if (editingPresetId.isNotBlank()) {
                                    TextButton(
                                        onClick = { resetEditorForNew() },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("new_preset_mode_button")
                                    ) {
                                        Text("+ Create New", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Preset Name
                            OutlinedTextField(
                                value = presetName,
                                onValueChange = { presetName = it.take(80) },
                                label = { Text("Preset Name", color = TextSecondary, fontSize = 11.sp) },
                                placeholder = { Text("e.g., 4K Theatrical Anamorphic 24fps", color = TextMuted, fontSize = 12.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CinemaGold,
                                    unfocusedBorderColor = CharcoalBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    cursorColor = CinemaGold
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("preset_name_input")
                            )

                            // 1. Resolution Toggle (4K vs 1080p)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeaderRow(
                                    title = "MASTER RESOLUTION TIER",
                                    badge = "${computedWidth}×${computedHeight} PX"
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ExportResolution.entries.forEach { tier ->
                                        val isSelected = selectedResolution == tier
                                        ResolutionToggleCard(
                                            tier = tier,
                                            isSelected = isSelected,
                                            onClick = {
                                                selectedResolution = tier
                                                bitrateMbps = recommendedBitrateMbps(tier, selectedFrameRate)
                                                if (editingPresetId.isBlank()) {
                                                    presetName = "${tier.key} ${selectedAspectRatio.label} ${selectedFrameRate.fps}p"
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("resolution_toggle_${tier.key.lowercase()}")
                                        )
                                    }
                                }
                            }

                            // 2. Frame Rate Selector (24 / 30 / 60 fps)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeaderRow(
                                    title = "FRAME RATE CADENCE",
                                    badge = selectedFrameRate.description.uppercase()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ExportFrameRate.entries.forEach { fpsOption ->
                                        val isSelected = selectedFrameRate == fpsOption
                                        FrameRateToggleChip(
                                            option = fpsOption,
                                            isSelected = isSelected,
                                            onClick = {
                                                selectedFrameRate = fpsOption
                                                bitrateMbps = recommendedBitrateMbps(selectedResolution, fpsOption)
                                                if (editingPresetId.isBlank()) {
                                                    presetName = "${selectedResolution.key} ${selectedAspectRatio.label} ${fpsOption.fps}p"
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("fps_toggle_${fpsOption.fps}")
                                        )
                                    }
                                }
                            }

                            // 3. Cinematic Aspect Ratio Toggle
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeaderRow(
                                    title = "CINEMATIC ASPECT RATIO",
                                    badge = selectedAspectRatio.ratioKey
                                )
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    maxItemsInEachRow = 2
                                ) {
                                    CinematicAspectRatio.entries.forEach { ratio ->
                                        val isSelected = selectedAspectRatio == ratio
                                        val (w, h) = computeExportDimensions(selectedResolution, ratio)
                                        val safeTag = ratio.ratioKey.replace(":", "_").replace(".", "_")
                                        AspectRatioToggleCard(
                                            ratio = ratio,
                                            dimensionsLabel = "${w}×${h}",
                                            isSelected = isSelected,
                                            onClick = {
                                                selectedAspectRatio = ratio
                                                if (editingPresetId.isBlank()) {
                                                    presetName = "${selectedResolution.key} ${ratio.label} ${selectedFrameRate.fps}p"
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("aspect_ratio_$safeTag")
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = CharcoalBorder)

                            // 4. Codec & Target Bitrate
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeaderRow(
                                    title = "MASTER CODEC & BITRATE",
                                    badge = "$bitrateMbps MBPS"
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ExportCodec.entries.forEach { codec ->
                                        val isSelected = selectedCodec == codec
                                        Surface(
                                            color = if (isSelected) CyberCyan.copy(alpha = 0.16f) else StudioSurfaceVariant,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, if (isSelected) CyberCyan else CharcoalBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { selectedCodec = codec }
                                                .testTag("codec_chip_${codec.id.lowercase().replace(" ", "_").replace(".", "")}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = codec.id,
                                                    color = if (isSelected) CyberCyan else TextSecondary,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                Slider(
                                    value = bitrateMbps.toFloat(),
                                    onValueChange = { bitrateMbps = it.roundToInt().coerceIn(4, 150) },
                                    valueRange = 4f..120f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = CinemaGold,
                                        activeTrackColor = CinemaGold,
                                        inactiveTrackColor = CharcoalElevated
                                    ),
                                    modifier = Modifier.testTag("preset_bitrate_slider")
                                )
                            }

                            // 5. Pipeline Switches
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                PresetSwitchRow(
                                    icon = Icons.Default.Subtitles,
                                    title = "Burn-in Multilingual Subtitles",
                                    checked = includeSubtitles,
                                    onCheckedChange = { includeSubtitles = it }
                                )
                                PresetSwitchRow(
                                    icon = Icons.Default.Title,
                                    title = "Prepend Studio Title Card",
                                    checked = includeTitleCard,
                                    onCheckedChange = { includeTitleCard = it }
                                )
                                PresetSwitchRow(
                                    icon = Icons.Default.Star,
                                    title = "Set as Default Studio Preset",
                                    checked = setAsDefault,
                                    onCheckedChange = { setAsDefault = it }
                                )
                            }

                            // 6. Save to Firestore / Google Sign-In Gate Action
                            if (isSignedIn) {
                                Button(
                                    onClick = {
                                        val draft = FirestoreExportPreset(
                                            id = editingPresetId,
                                            presetId = editingPresetId,
                                            name = presetName.trim().ifBlank {
                                                "${selectedResolution.key} ${selectedAspectRatio.label} ${selectedFrameRate.fps}p"
                                            },
                                            resolution = selectedResolution.key,
                                            frameRate = selectedFrameRate.fps,
                                            aspectRatio = selectedAspectRatio.ratioKey,
                                            width = computedWidth,
                                            height = computedHeight,
                                            bitrateMbps = bitrateMbps,
                                            codec = selectedCodec.id,
                                            colorProfile = if (selectedCodec == ExportCodec.AV1_10BIT) {
                                                "Dolby Vision 10-bit HDR"
                                            } else if (selectedResolution == ExportResolution.UHD_4K) {
                                                "ACEScg 10-bit Rec.2020"
                                            } else {
                                                "Rec.709 Studio Standard"
                                            },
                                            includeSubtitles = includeSubtitles,
                                            includeTitleCard = includeTitleCard,
                                            isDefault = setAsDefault
                                        )
                                        onSavePreset(draft) { saved ->
                                            editingPresetId = saved.presetId
                                        }
                                    },
                                    enabled = !isSaving,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CinemaGold,
                                        contentColor = StudioBackground,
                                        disabledContainerColor = StudioSurfaceVariant,
                                        disabledContentColor = TextSecondary
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("save_preset_firestore_btn")
                                ) {
                                    if (isSaving) {
                                        CircularProgressIndicator(
                                            color = StudioBackground,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("SAVING TO FIRESTORE...", fontSize = 12.sp, fontWeight = FontWeight.Black)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.CloudUpload,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (editingPresetId.isBlank()) {
                                                stringResource(R.string.export_presets_save_button).uppercase()
                                            } else {
                                                stringResource(R.string.export_presets_update_button).uppercase()
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            } else {
                                Button(
                                    onClick = onGoogleSignIn,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CinemaGold,
                                        contentColor = StudioBackground
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("save_gate_signin_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "SIGN IN WITH GOOGLE TO SAVE TO FIRESTORE",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }
                }

                // Saved Firestore Presets Section Header
                item(key = "saved_presets_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "SAVED FIRESTORE EXPORT PRESETS",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = userDisplayLabel?.let { "Synced to $it" }
                                    ?: "Cloud persistence via Google Sign-In",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                        if (isSignedIn) {
                            OutlinedButton(
                                onClick = onSeedStarterPresets,
                                enabled = !isSaving,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("seed_starter_presets_btn")
                            ) {
                                Text(
                                    text = "+ Starters",
                                    color = CyberCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // State-driven Saved Presets Body
                when (uiState) {
                    is ExportPresetsUiState.Unauthenticated -> {
                        item(key = "auth_gate_card") {
                            Surface(
                                color = StudioSurface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("export_presets_auth_gate_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(CinemaGold.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Authentication Required",
                                            tint = CinemaGold,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.export_presets_auth_title),
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(R.string.export_presets_auth_subtitle),
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )
                                    Button(
                                        onClick = onGoogleSignIn,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CinemaGold,
                                            contentColor = StudioBackground
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("export_presets_google_signin_btn")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.export_presets_sign_in_google),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is ExportPresetsUiState.Loading -> {
                        item(key = "presets_loading") {
                            Surface(
                                color = ObsidianBlack,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CharcoalBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = CinemaGold,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = "Synchronizing export presets from Cloud Firestore...",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    is ExportPresetsUiState.Error -> {
                        item(key = "presets_error") {
                            Surface(
                                color = AdyaElectricRed.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AdyaElectricRed),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Cloud Sync Error",
                                        color = AdyaElectricRed,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = uiState.message,
                                        color = TextPrimary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    is ExportPresetsUiState.Ready -> {
                        if (uiState.presets.isEmpty()) {
                            item(key = "presets_empty") {
                                Surface(
                                    color = StudioSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CharcoalBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("export_presets_empty_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.HighQuality,
                                            contentDescription = null,
                                            tint = CyberCyan,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Text(
                                            text = "No Cloud Export Presets Saved Yet",
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Save your custom configuration above or load 3 curated theatrical & streaming presets.",
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                        OutlinedButton(
                                            onClick = onSeedStarterPresets,
                                            border = BorderStroke(1.dp, CinemaGold),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.export_presets_seed_button),
                                                color = CinemaGold,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            items(
                                items = uiState.presets,
                                key = { it.presetId.ifBlank { it.id } }
                            ) { preset ->
                                val presetKey = preset.presetId.ifBlank { preset.id }
                                val isApplied = activePreset?.let {
                                    it.presetId == presetKey || it.id == presetKey
                                } ?: false
                                SavedExportPresetCard(
                                    preset = preset,
                                    isApplied = isApplied,
                                    onEdit = { loadPresetIntoEditor(preset) },
                                    onApply = { onApplyPreset(preset) },
                                    onSetDefault = { onSetDefaultPreset(presetKey) },
                                    onDelete = { onDeletePreset(presetKey) }
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(28.dp)) }
            }
        }
    }
}

@Composable
private fun CinemaFramePreviewMonitor(
    resolution: ExportResolution,
    frameRate: ExportFrameRate,
    aspectRatio: CinematicAspectRatio,
    codec: ExportCodec,
    bitrateMbps: Int,
    widthPx: Int,
    heightPx: Int
) {
    val animatedAspect by animateFloatAsState(
        targetValue = aspectRatio.decimalRatio,
        label = "preview_aspect_ratio"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianCore),
        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cinema_frame_preview_monitor")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(NeonEmerald)
                    )
                    Text(
                        text = "DIRECTOR MONITOR PREVIEW",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
                Text(
                    text = "${widthPx} × ${heightPx} • ${frameRate.fps} FPS",
                    color = CinemaGold,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("preview_computed_dimensions")
                )
            }

            // Letterboxed/Pillarboxed viewport container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black)
                    .border(1.dp, CharcoalBorder, RoundedCornerShape(10.dp))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val isPortrait = animatedAspect < 1f
                    val frameModifier = if (isPortrait) {
                        Modifier
                            .fillMaxHeight()
                            .aspectRatio(animatedAspect, matchHeightConstraintsFirst = true)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(animatedAspect, matchHeightConstraintsFirst = false)
                            .heightIn(max = maxHeight)
                    }

                    Box(
                        modifier = frameModifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF1A2234),
                                        Color(0xFF0E141F),
                                        Color(0xFF281912)
                                    )
                                )
                            )
                            .border(1.5.dp, CinemaGold.copy(alpha = 0.85f), RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = aspectRatio.ratioKey,
                                color = CinemaGold,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "${resolution.key} • ${aspectRatio.description}",
                                color = TextPrimary,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SpecReadoutPill("RES", resolution.badge, CinemaGold)
                SpecReadoutPill("FPS", frameRate.label.uppercase(), CyberCyan)
                SpecReadoutPill("CODEC", codec.id, NeonEmerald)
                SpecReadoutPill("RATE", "$bitrateMbps Mbps", AdyaNeonOrange)
            }
        }
    }
}

@Composable
private fun SpecReadoutPill(label: String, value: String, color: Color) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.5.dp, CharcoalBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            Text(value, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SectionHeaderRow(title: String, badge: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
        Text(
            text = badge,
            color = CinemaGold,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ResolutionToggleCard(
    tier: ExportResolution,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) CinemaGold.copy(alpha = 0.16f) else StudioSurfaceVariant,
        label = "res_bg"
    )
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, if (isSelected) CinemaGold else CharcoalBorder),
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tier.key,
                    color = if (isSelected) CinemaGold else TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Selected resolution",
                        tint = CinemaGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = tier.label,
                color = TextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FrameRateToggleChip(
    option: ExportFrameRate,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isSelected) CyberCyan.copy(alpha = 0.16f) else StudioSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, if (isSelected) CyberCyan else CharcoalBorder),
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = option.label,
                color = if (isSelected) CyberCyan else TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = when (option) {
                    ExportFrameRate.FPS_24 -> "Cinema"
                    ExportFrameRate.FPS_30 -> "Broadcast"
                    ExportFrameRate.FPS_60 -> "High Motion"
                },
                color = TextSecondary,
                fontSize = 9.sp
            )
        }
    }
}

@Composable
private fun AspectRatioToggleCard(
    ratio: CinematicAspectRatio,
    dimensionsLabel: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isSelected) CinemaGold.copy(alpha = 0.16f) else StudioSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, if (isSelected) CinemaGold else CharcoalBorder),
        modifier = modifier
            .heightIn(min = 66.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = ratio.ratioKey,
                color = if (isSelected) CinemaGold else TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = ratio.label.removePrefix("${ratio.ratioKey} "),
                color = TextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = dimensionsLabel,
                color = if (isSelected) NeonEmerald else TextMuted,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PresetSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) CinemaGold else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CinemaGold,
                checkedTrackColor = CinemaGold.copy(alpha = 0.3f),
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = StudioSurfaceVariant
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedExportPresetCard(
    preset: FirestoreExportPreset,
    isApplied: Boolean,
    onEdit: () -> Unit,
    onApply: () -> Unit,
    onSetDefault: () -> Unit,
    onDelete: () -> Unit
) {
    val presetKey = preset.presetId.ifBlank { preset.id }
    val borderColor = when {
        preset.isDefault -> CinemaGold
        isApplied -> NeonEmerald
        else -> CharcoalBorder
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.75f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_preset_card_$presetKey")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = preset.name,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (preset.isDefault) {
                            Surface(
                                color = CinemaGold.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "DEFAULT",
                                    color = CinemaGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isApplied) {
                            Surface(
                                color = NeonEmerald.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "ACTIVE",
                                    color = NeonEmerald,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${preset.width}×${preset.height} • ${preset.codec} • ${preset.bitrateMbps} Mbps",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                IconButton(
                    onClick = onSetDefault,
                    modifier = Modifier.testTag("preset_default_btn_$presetKey")
                ) {
                    Icon(
                        imageVector = if (preset.isDefault) Icons.Default.Star else Icons.Default.StarOutline,
                        contentDescription = "Set as Default Preset",
                        tint = if (preset.isDefault) CinemaGold else TextSecondary
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PresetTagBadge(preset.resolution, CinemaGold)
                PresetTagBadge("${preset.frameRate} fps", CyberCyan)
                PresetTagBadge(preset.aspectRatio, NeonEmerald)
                PresetTagBadge(preset.colorProfile, TextSecondary)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onApply,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isApplied) NeonEmerald else CinemaGold,
                        contentColor = StudioBackground
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("preset_apply_btn_$presetKey")
                ) {
                    Icon(
                        imageVector = if (isApplied) Icons.Default.Check else Icons.Default.MovieFilter,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isApplied) "APPLIED TO RENDER" else "APPLY PRESET",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("preset_edit_btn_$presetKey")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Preset",
                        tint = CyberCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("preset_delete_btn_$presetKey")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete Preset",
                        tint = AdyaElectricRed
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetTagBadge(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
