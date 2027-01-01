package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.firestore.CinematicAspectRatio
import com.example.data.firestore.ExportCodec
import com.example.data.firestore.ExportFrameRate
import com.example.data.firestore.ExportResolution
import com.example.data.firestore.FirestoreExportPreset
import com.example.editor.ExportPresetCategory
import com.example.editor.KineMasterBuiltInPreset
import com.example.editor.KineMasterExportPresetCatalog
import com.example.ui.CinemaStudioViewModel.ExportPresetsUiState
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.KineOrange
import com.example.ui.theme.KineRed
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
import androidx.compose.foundation.layout.defaultMinSize

private enum class ExportPresetsPanelTab {
    QUICK_FORMATS,
    MY_SAVED,
    CUSTOM_BUILDER
}

/**
 * KineMaster Pro Export Presets Bottom Sheet Panel.
 *
 * Allows creators to load curated 4K, 1080p, and Social Media formats (Reels, TikTok, YouTube Shorts/4K),
 * create and persist custom rendering configurations to Cloud Firestore, manage saved presets, and
 * launch master video rendering directly from the KineMaster Pro editor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KineMasterExportPresetsSheet(
    uiState: ExportPresetsUiState,
    activePreset: FirestoreExportPreset?,
    timelineDurationMs: Long,
    isSignedIn: Boolean,
    isSaving: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onLoadPreset: (FirestoreExportPreset) -> Unit,
    onSavePreset: (FirestoreExportPreset, (FirestoreExportPreset) -> Unit) -> Unit,
    onSetDefaultPreset: (String) -> Unit,
    onDeletePreset: (String) -> Unit,
    onSeedStarterPresets: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onDismissFeedback: () -> Unit,
    onStartRender: (FirestoreExportPreset) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val effectiveActive = activePreset ?: KineMasterExportPresetCatalog.defaultFallbackPreset

    var activeTab by remember { mutableStateOf(ExportPresetsPanelTab.QUICK_FORMATS) }
    var selectedCategory by remember { mutableStateOf(ExportPresetCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    // Custom Builder form state (initialized from currently loaded preset)
    var editingPresetId by remember { mutableStateOf("") }
    var draftName by remember { mutableStateOf(effectiveActive.name) }
    var draftResolution by remember { mutableStateOf(ExportResolution.fromKey(effectiveActive.resolution)) }
    var draftFrameRate by remember { mutableStateOf(ExportFrameRate.fromFps(effectiveActive.frameRate)) }
    var draftAspectRatio by remember { mutableStateOf(CinematicAspectRatio.fromKey(effectiveActive.aspectRatio)) }
    var draftBitrateMbps by remember { mutableIntStateOf(effectiveActive.bitrateMbps.coerceIn(4, 150)) }
    var draftCodec by remember { mutableStateOf(ExportCodec.fromId(effectiveActive.codec)) }
    var draftColorProfile by remember { mutableStateOf(effectiveActive.colorProfile.ifBlank { KineMasterExportPresetCatalog.colorProfiles.first() }) }
    var draftIncludeSubtitles by remember { mutableStateOf(effectiveActive.includeSubtitles) }
    var draftIncludeTitleCard by remember { mutableStateOf(effectiveActive.includeTitleCard) }
    var draftIsDefault by remember { mutableStateOf(effectiveActive.isDefault) }

    fun populateBuilderFrom(preset: FirestoreExportPreset, preserveIdForEdit: Boolean) {
        editingPresetId = if (preserveIdForEdit) preset.presetId.ifBlank { preset.id } else ""
        draftName = if (preserveIdForEdit) preset.name else "${preset.name} (Custom)".take(80)
        draftResolution = ExportResolution.fromKey(preset.resolution)
        draftFrameRate = ExportFrameRate.fromFps(preset.frameRate)
        draftAspectRatio = CinematicAspectRatio.fromKey(preset.aspectRatio)
        draftBitrateMbps = preset.bitrateMbps.coerceIn(4, 150)
        draftCodec = ExportCodec.fromId(preset.codec)
        draftColorProfile = preset.colorProfile.ifBlank { KineMasterExportPresetCatalog.colorProfiles.first() }
        draftIncludeSubtitles = preset.includeSubtitles
        draftIncludeTitleCard = preset.includeTitleCard
        draftIsDefault = preset.isDefault
        activeTab = ExportPresetsPanelTab.CUSTOM_BUILDER
    }

    val savedCount = (uiState as? ExportPresetsUiState.Ready)?.presets?.size ?: 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        dragHandle = null,
        modifier = Modifier.testTag("km_export_presets_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 700.dp)
                .navigationBarsPadding()
        ) {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianCore)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = KineRed.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, KineRed.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.MovieCreation,
                            contentDescription = null,
                            tint = KineRed,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.km_export_presets_title),
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = stringResource(R.string.km_export_presets_subtitle),
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("km_export_presets_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.km_export_presets_close_desc),
                        tint = TextSecondary
                    )
                }
            }

            // 3-Tab Segmented Navigation Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBlack)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PanelTabButton(
                    label = stringResource(R.string.km_export_presets_tab_quick),
                    selected = activeTab == ExportPresetsPanelTab.QUICK_FORMATS,
                    onClick = { activeTab = ExportPresetsPanelTab.QUICK_FORMATS },
                    tag = "km_export_tab_quick",
                    modifier = Modifier.weight(1f)
                )
                PanelTabButton(
                    label = "${stringResource(R.string.km_export_presets_tab_saved)} ($savedCount)",
                    selected = activeTab == ExportPresetsPanelTab.MY_SAVED,
                    onClick = { activeTab = ExportPresetsPanelTab.MY_SAVED },
                    tag = "km_export_tab_saved",
                    modifier = Modifier.weight(1f)
                )
                PanelTabButton(
                    label = stringResource(R.string.km_export_presets_tab_custom),
                    selected = activeTab == ExportPresetsPanelTab.CUSTOM_BUILDER,
                    onClick = { activeTab = ExportPresetsPanelTab.CUSTOM_BUILDER },
                    tag = "km_export_tab_custom",
                    modifier = Modifier.weight(1f)
                )
            }

            // Live Feedback Banner (Status / Error)
            AnimatedVisibility(
                visible = statusMessage != null || errorMessage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val isError = errorMessage != null
                Surface(
                    color = if (isError) KineRed.copy(alpha = 0.18f) else NeonEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, if (isError) KineRed else NeonEmerald),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = errorMessage ?: statusMessage.orEmpty(),
                            color = if (isError) KineRed else NeonEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismissFeedback,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Dismiss notification",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Tab Body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (activeTab) {
                    ExportPresetsPanelTab.QUICK_FORMATS -> {
                        QuickFormatsTab(
                            selectedCategory = selectedCategory,
                            searchQuery = searchQuery,
                            activePreset = effectiveActive,
                            timelineDurationMs = timelineDurationMs,
                            onCategorySelect = { selectedCategory = it },
                            onSearchChange = { searchQuery = it },
                            onLoadPreset = onLoadPreset,
                            onCustomizePreset = { preset -> populateBuilderFrom(preset, preserveIdForEdit = false) }
                        )
                    }

                    ExportPresetsPanelTab.MY_SAVED -> {
                        SavedPresetsTab(
                            uiState = uiState,
                            selectedCategory = selectedCategory,
                            searchQuery = searchQuery,
                            activePreset = effectiveActive,
                            timelineDurationMs = timelineDurationMs,
                            isSaving = isSaving,
                            onCategorySelect = { selectedCategory = it },
                            onSearchChange = { searchQuery = it },
                            onGoogleSignIn = onGoogleSignIn,
                            onSeedStarterPresets = onSeedStarterPresets,
                            onCreateCustomClick = {
                                editingPresetId = ""
                                draftName = ""
                                activeTab = ExportPresetsPanelTab.CUSTOM_BUILDER
                            },
                            onLoadPreset = onLoadPreset,
                            onEditPreset = { preset -> populateBuilderFrom(preset, preserveIdForEdit = true) },
                            onSetDefault = onSetDefaultPreset,
                            onDelete = onDeletePreset
                        )
                    }

                    ExportPresetsPanelTab.CUSTOM_BUILDER -> {
                        CustomExportPresetBuilderTab(
                            editingPresetId = editingPresetId,
                            presetName = draftName,
                            resolution = draftResolution,
                            frameRate = draftFrameRate,
                            aspectRatio = draftAspectRatio,
                            bitrateMbps = draftBitrateMbps,
                            codec = draftCodec,
                            colorProfile = draftColorProfile,
                            includeSubtitles = draftIncludeSubtitles,
                            includeTitleCard = draftIncludeTitleCard,
                            isDefault = draftIsDefault,
                            timelineDurationMs = timelineDurationMs,
                            isSignedIn = isSignedIn,
                            isSaving = isSaving,
                            onNameChange = { draftName = it },
                            onResolutionChange = { draftResolution = it },
                            onFrameRateChange = { draftFrameRate = it },
                            onAspectRatioChange = { draftAspectRatio = it },
                            onBitrateChange = { draftBitrateMbps = it },
                            onCodecChange = { draftCodec = it },
                            onColorProfileChange = { draftColorProfile = it },
                            onIncludeSubtitlesChange = { draftIncludeSubtitles = it },
                            onIncludeTitleCardChange = { draftIncludeTitleCard = it },
                            onIsDefaultChange = { draftIsDefault = it },
                            onResetToNew = {
                                editingPresetId = ""
                                draftName = ""
                            },
                            onApplyOnly = { draft -> onLoadPreset(draft) },
                            onSaveToCloud = { draft ->
                                onSavePreset(draft) { saved ->
                                    onLoadPreset(saved)
                                    editingPresetId = ""
                                    activeTab = ExportPresetsPanelTab.MY_SAVED
                                }
                            },
                            onRequestSignIn = onGoogleSignIn
                        )
                    }
                }
            }

            HorizontalDivider(color = StudioCardBorder)

            // Sticky Bottom Active Preset & Render CTA Bar
            val activeEstSize = KineMasterExportPresetCatalog.formatEstimatedSize(
                KineMasterExportPresetCatalog.estimateFileSizeMb(effectiveActive.bitrateMbps, timelineDurationMs)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianCore)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = effectiveActive.name,
                        color = CinemaGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${effectiveActive.width}×${effectiveActive.height} • ${effectiveActive.frameRate}fps • ${effectiveActive.codec} • ~$activeEstSize",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = { onStartRender(effectiveActive) },
                    colors = ButtonDefaults.buttonColors(containerColor = KineRed, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("km_export_presets_render_cta")
                ) {
                    Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.km_export_presets_render_cta),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) CinemaGold.copy(alpha = 0.18f) else StudioSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) CinemaGold else StudioCardBorder
        ),
        modifier = modifier
            .height(40.dp)
            .clickable { onClick() }
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (selected) CinemaGold else TextSecondary,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PresetFilterStrip(
    selectedCategory: ExportPresetCategory,
    searchQuery: String,
    onCategorySelect: (ExportPresetCategory) -> Unit,
    onSearchChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.km_export_presets_search_placeholder),
                    fontSize = 12.sp,
                    color = TextMuted
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search", tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CinemaGold,
                unfocusedBorderColor = StudioCardBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = CinemaGold
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("km_export_presets_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExportPresetCategory.entries.forEach { category ->
                val isSelected = selectedCategory == category
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelect(category) },
                    label = { Text(category.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CinemaGold.copy(alpha = 0.2f),
                        selectedLabelColor = CinemaGold,
                        containerColor = StudioSurfaceVariant,
                        labelColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("km_export_cat_${category.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun QuickFormatsTab(
    selectedCategory: ExportPresetCategory,
    searchQuery: String,
    activePreset: FirestoreExportPreset,
    timelineDurationMs: Long,
    onCategorySelect: (ExportPresetCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onLoadPreset: (FirestoreExportPreset) -> Unit,
    onCustomizePreset: (FirestoreExportPreset) -> Unit
) {
    val filtered = remember(selectedCategory, searchQuery) {
        KineMasterExportPresetCatalog.filterBuiltIn(selectedCategory, searchQuery)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        PresetFilterStrip(
            selectedCategory = selectedCategory,
            searchQuery = searchQuery,
            onCategorySelect = onCategorySelect,
            onSearchChange = onSearchChange
        )

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.preset.presetId }) { item ->
                val isLoaded = activePreset.presetId == item.preset.presetId ||
                    (activePreset.name == item.preset.name &&
                        activePreset.width == item.preset.width &&
                        activePreset.height == item.preset.height &&
                        activePreset.frameRate == item.preset.frameRate)
                BuiltInPresetCard(
                    item = item,
                    isLoaded = isLoaded,
                    timelineDurationMs = timelineDurationMs,
                    onLoad = { onLoadPreset(item.preset) },
                    onCustomize = { onCustomizePreset(item.preset) }
                )
            }
        }
    }
}

@Composable
private fun BuiltInPresetCard(
    item: KineMasterBuiltInPreset,
    isLoaded: Boolean,
    timelineDurationMs: Long,
    onLoad: () -> Unit,
    onCustomize: () -> Unit
) {
    val accent = Color(item.accentColorHex)
    val estSize = KineMasterExportPresetCatalog.formatEstimatedSize(
        KineMasterExportPresetCatalog.estimateFileSizeMb(item.preset.bitrateMbps, timelineDurationMs)
    )

    Surface(
        color = if (isLoaded) accent.copy(alpha = 0.12f) else StudioSurfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isLoaded) 1.5.dp else 1.dp,
            color = if (isLoaded) accent else StudioCardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onLoad() }
            .testTag("km_export_builtin_${item.preset.presetId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AspectRatioFrameGlyph(
                aspectRatioKey = item.preset.aspectRatio,
                accentColor = accent,
                modifier = Modifier.size(width = 48.dp, height = 38.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = item.platformBadge,
                            color = accent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    if (isLoaded) {
                        Text(
                            text = stringResource(R.string.km_export_presets_loaded_badge),
                            color = NeonEmerald,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.preset.name,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.preset.width}×${item.preset.height} • ${item.preset.frameRate}fps • ${item.preset.codec} • ~$estSize",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.tagline,
                    color = TextMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(
                    onClick = onLoad,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLoaded) NeonEmerald else accent,
                        contentColor = StudioBackground
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = if (isLoaded) "Active" else stringResource(R.string.km_export_presets_load_cta),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                IconButton(
                    onClick = onCustomize,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("km_export_customize_${item.preset.presetId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = stringResource(R.string.km_export_presets_customize_desc),
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedPresetsTab(
    uiState: ExportPresetsUiState,
    selectedCategory: ExportPresetCategory,
    searchQuery: String,
    activePreset: FirestoreExportPreset,
    timelineDurationMs: Long,
    isSaving: Boolean,
    onCategorySelect: (ExportPresetCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onSeedStarterPresets: () -> Unit,
    onCreateCustomClick: () -> Unit,
    onLoadPreset: (FirestoreExportPreset) -> Unit,
    onEditPreset: (FirestoreExportPreset) -> Unit,
    onSetDefault: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    when (uiState) {
        is ExportPresetsUiState.Unauthenticated -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(40.dp))
                Text(
                    text = stringResource(R.string.km_export_presets_auth_banner_title),
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.km_export_presets_auth_banner_subtitle),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Button(
                    onClick = onGoogleSignIn,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = StudioBackground),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("km_export_presets_sign_in_btn")
                ) {
                    Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.export_presets_sign_in_google), fontWeight = FontWeight.Black)
                }
            }
        }

        is ExportPresetsUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(36.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = CinemaGold)
            }
        }

        is ExportPresetsUiState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.CloudOff, contentDescription = null, tint = KineRed, modifier = Modifier.size(36.dp))
                Text(uiState.message, color = KineRed, fontSize = 12.sp)
            }
        }

        is ExportPresetsUiState.Ready -> {
            val filtered = remember(uiState.presets, selectedCategory, searchQuery) {
                KineMasterExportPresetCatalog.filterSaved(uiState.presets, selectedCategory, searchQuery)
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                PresetFilterStrip(
                    selectedCategory = selectedCategory,
                    searchQuery = searchQuery,
                    onCategorySelect = onCategorySelect,
                    onSearchChange = onSearchChange
                )

                if (uiState.presets.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.CloudDone, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(36.dp))
                        Text(
                            text = stringResource(R.string.km_export_presets_empty_saved_title),
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.km_export_presets_empty_saved_tip),
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onCreateCustomClick,
                                border = BorderStroke(1.dp, CinemaGold),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Build Custom", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onSeedStarterPresets,
                                enabled = !isSaving,
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = StudioBackground),
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("km_export_seed_starters_btn")
                            ) {
                                Text(stringResource(R.string.export_presets_seed_button), fontSize = 12.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filtered, key = { it.presetId.ifBlank { it.id } }) { preset ->
                            val docId = preset.presetId.ifBlank { preset.id }
                            val isLoaded = activePreset.presetId == docId || activePreset.id == docId
                            SavedPresetItemCard(
                                preset = preset,
                                isLoaded = isLoaded,
                                timelineDurationMs = timelineDurationMs,
                                onLoad = { onLoadPreset(preset) },
                                onEdit = { onEditPreset(preset) },
                                onSetDefault = { onSetDefault(docId) },
                                onDelete = { onDelete(docId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedPresetItemCard(
    preset: FirestoreExportPreset,
    isLoaded: Boolean,
    timelineDurationMs: Long,
    onLoad: () -> Unit,
    onEdit: () -> Unit,
    onSetDefault: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = if (preset.aspectRatio == CinematicAspectRatio.VERTICAL_9_16.ratioKey) KineOrange else CinemaGold
    val estSize = KineMasterExportPresetCatalog.formatEstimatedSize(
        KineMasterExportPresetCatalog.estimateFileSizeMb(preset.bitrateMbps, timelineDurationMs)
    )
    val docId = preset.presetId.ifBlank { preset.id }

    Surface(
        color = if (isLoaded) accent.copy(alpha = 0.14f) else StudioSurfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isLoaded) 1.5.dp else 1.dp,
            color = if (isLoaded) accent else StudioCardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onLoad() }
            .testTag("km_export_saved_$docId")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AspectRatioFrameGlyph(
                    aspectRatioKey = preset.aspectRatio,
                    accentColor = accent,
                    modifier = Modifier.size(width = 44.dp, height = 34.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = preset.name,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (preset.isDefault) {
                            Surface(
                                color = CinemaGold.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "DEFAULT",
                                    color = CinemaGold,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${preset.formattedSpecSummary()} • ${preset.codec} • ~$estSize",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isLoaded) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Loaded preset",
                        tint = NeonEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onSetDefault,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (preset.isDefault) Icons.Default.Star else Icons.Default.StarOutline,
                            contentDescription = "Set default export preset",
                            tint = if (preset.isDefault) CinemaGold else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit saved export preset",
                            tint = CyberCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete saved export preset",
                            tint = KineRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                TextButton(
                    onClick = onLoad,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isLoaded) "Loaded in Editor" else "Load into Editor",
                        color = if (isLoaded) NeonEmerald else CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}
