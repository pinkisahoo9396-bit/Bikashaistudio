package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.models.ProjectTemplateCatalog
import com.example.data.models.ProjectTemplatePreset
import com.example.data.models.TemplateCategory
import com.example.data.models.TemplateEngineConfigMapper
import com.example.data.models.TemplateEngineConfiguration
import com.example.ui.AppScreen
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald

/**
 * Primary Compose `TemplateGallery` component mapping predefined cinematic project presets
 * (e.g., Action Sequence, Drama Scene, TV Serial Pilot, Sci-Fi Noir) to their respective
 * [TemplateEngineConfiguration] settings across all 20 engines for quick initialization.
 *
 * Supports both:
 * - Instant one-tap initialization via [onQuickInitialize] using the mapped engine settings.
 * - Detailed engine-mapping inspection and title/workspace customization via [onInitializeTemplate].
 */
@Composable
fun TemplateGallery(
    presets: List<ProjectTemplatePreset> = ProjectTemplateCatalog.presets,
    presetConfigurations: Map<String, TemplateEngineConfiguration> = TemplateEngineConfigMapper.presetConfigurations,
    onQuickInitialize: (
        preset: ProjectTemplatePreset,
        configuration: TemplateEngineConfiguration
    ) -> Unit = { _, _ -> },
    onInitializeTemplate: (
        preset: ProjectTemplatePreset,
        configuration: TemplateEngineConfiguration,
        customTitle: String,
        customLanguage: String,
        customSynopsis: String,
        launchDestination: AppScreen
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var selectedCategory by remember { mutableStateOf(TemplateCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedPresetForSheet by remember { mutableStateOf<ProjectTemplatePreset?>(null) }

    val filteredPresets = remember(presets, selectedCategory, searchQuery) {
        val cleanQuery = searchQuery.trim()
        presets.filter { preset ->
            val matchesCat = selectedCategory == TemplateCategory.ALL || preset.category == selectedCategory
            val matchesQuery = cleanQuery.isBlank() ||
                preset.name.contains(cleanQuery, ignoreCase = true) ||
                preset.tagline.contains(cleanQuery, ignoreCase = true) ||
                preset.genre.contains(cleanQuery, ignoreCase = true) ||
                preset.aspectRatio.contains(cleanQuery, ignoreCase = true) ||
                preset.visualStyle.contains(cleanQuery, ignoreCase = true) ||
                preset.engineDefaults.any { it.engineLabel.contains(cleanQuery, ignoreCase = true) }
            matchesCat && matchesQuery
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .testTag("template_gallery_component")
    ) {
        val columns = when {
            maxWidth >= 900.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .testTag("template_gallery_grid"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "template_controls", span = { GridItemSpan(maxLineSpan) }) {
                TemplateGalleryControls(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it },
                    resultCount = filteredPresets.size,
                    totalCount = presets.size
                )
            }

            if (filteredPresets.isEmpty()) {
                item(key = "template_empty", span = { GridItemSpan(maxLineSpan) }) {
                    TemplateGalleryEmptyState(
                        onResetFilters = {
                            selectedCategory = TemplateCategory.ALL
                            searchQuery = ""
                        }
                    )
                }
            } else {
                items(
                    items = filteredPresets,
                    key = { it.id }
                ) { preset ->
                    val mappedConfig = remember(preset.id, presetConfigurations) {
                        presetConfigurations[preset.id]
                            ?: TemplateEngineConfigMapper.mapPresetToEngineConfiguration(preset)
                    }
                    CinematicTemplateCard(
                        preset = preset,
                        configuration = mappedConfig,
                        onQuickInitialize = { onQuickInitialize(preset, mappedConfig) },
                        onUseTemplate = { selectedPresetForSheet = preset },
                        onInspectTemplate = { selectedPresetForSheet = preset }
                    )
                }
            }
        }
    }

    selectedPresetForSheet?.let { preset ->
        val mappedConfig = remember(preset.id, presetConfigurations) {
            presetConfigurations[preset.id]
                ?: TemplateEngineConfigMapper.mapPresetToEngineConfiguration(preset)
        }
        TemplateInitializationSheet(
            preset = preset,
            configuration = mappedConfig,
            onDismiss = { selectedPresetForSheet = null },
            onConfirmInitialize = { customTitle, customLanguage, customSynopsis, destination ->
                selectedPresetForSheet = null
                onInitializeTemplate(
                    preset,
                    mappedConfig,
                    customTitle,
                    customLanguage,
                    customSynopsis,
                    destination
                )
            }
        )
    }
}

@Composable
private fun TemplateGalleryControls(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: TemplateCategory,
    onSelectCategory: (TemplateCategory) -> Unit,
    resultCount: Int,
    totalCount: Int
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CINEMATIC PROJECT PRESETS ($resultCount/$totalCount)",
                color = colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            )
            Surface(
                color = CyberCyan.copy(alpha = 0.14f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(0.75.dp, CyberCyan.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "20-ENGINE AUTO-MAP",
                    color = CyberCyan,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.template_gallery_search_placeholder),
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.testTag("template_gallery_clear_search_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.template_gallery_clear_search_desc),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colorScheme.primary,
                unfocusedBorderColor = colorScheme.outline,
                focusedTextColor = colorScheme.onSurface,
                unfocusedTextColor = colorScheme.onSurface,
                cursorColor = colorScheme.primary
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("template_gallery_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TemplateCategory.entries.forEach { category ->
                val selected = category == selectedCategory
                Surface(
                    color = if (selected) colorScheme.primary else colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) colorScheme.primary else colorScheme.outline
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectCategory(category) }
                        .testTag("template_category_${category.name.lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = category.displayName,
                            color = if (selected) colorScheme.onPrimary else colorScheme.onSurface,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CinematicTemplateCard(
    preset: ProjectTemplatePreset,
    configuration: TemplateEngineConfiguration = TemplateEngineConfigMapper.mapPresetToEngineConfiguration(preset),
    onQuickInitialize: () -> Unit = {},
    onUseTemplate: () -> Unit,
    onInspectTemplate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, colorScheme.outline),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onInspectTemplate)
            .testTag("template_card_${preset.id}")
    ) {
        Column {
            TemplatePosterStage(
                preset = preset,
                aspectRatioValue = 16f / 9f,
                compact = false
            )

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = preset.name,
                            color = colorScheme.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = NeonEmerald.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.75.dp, NeonEmerald.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "${configuration.configuredEngineCount} ENGINES",
                                color = NeonEmerald,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = preset.tagline,
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Mapped technical profile pills (Camera Rig / Color LUT / Runtime)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TemplateSpecPill(
                        icon = Icons.Default.Videocam,
                        label = "${configuration.sensorMotionConfig.targetFps}fps • ${preset.shutterAngleDegrees}° • ${configuration.sensorMotionConfig.preset.label}",
                        accent = CyberCyan
                    )
                    TemplateSpecPill(
                        icon = Icons.Default.Palette,
                        label = configuration.colorGradeConfig.lutName,
                        accent = CinemaGold
                    )
                    TemplateSpecPill(
                        icon = Icons.Default.GraphicEq,
                        label = "${preset.scenesCount} Scenes • ${preset.durationMinutes}m",
                        accent = NeonEmerald
                    )
                }

                // Explicit Engine Mapping Summary Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    configuration.primaryConfiguredEngines.take(4).forEach { cfg ->
                        Surface(
                            color = colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.75.dp, colorScheme.outline)
                        ) {
                            Text(
                                text = "#${cfg.engineNumber.toString().padStart(2, '0')} ${cfg.engineLabel}",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (configuration.primaryConfiguredEngines.size > 4) {
                        Surface(
                            color = colorScheme.primary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "+${configuration.primaryConfiguredEngines.size - 4} more",
                                color = colorScheme.primary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onQuickInitialize,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("template_quick_init_btn_${preset.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.template_gallery_quick_init_cta),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onUseTemplate,
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("template_use_btn_${preset.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.template_gallery_customize_cta),
                            color = colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onInspectTemplate,
                        border = BorderStroke(1.dp, colorScheme.outline),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("template_inspect_btn_${preset.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Inspect ${preset.name} mapped engine settings",
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateSpecPill(
    icon: ImageVector,
    label: String,
    accent: Color
) {
    Surface(
        color = accent.copy(alpha = 0.13f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.40f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                color = accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TemplateGalleryEmptyState(onResetFilters: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("template_gallery_empty_state")
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.DashboardCustomize,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = stringResource(R.string.template_gallery_empty_title),
                color = colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.template_gallery_empty_tip),
                color = colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
            TextButton(
                onClick = onResetFilters,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("template_gallery_reset_filters_btn")
            ) {
                Text(
                    text = stringResource(R.string.template_gallery_reset_filters),
                    color = colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
