package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.data.models.TemplateEngineConfigMapper
import com.example.data.models.TemplateEngineConfiguration
import com.example.ui.AppScreen
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald

/**
 * Backward-compatible alias delegating to [TemplateGallery] so existing screens and tests
 * continue to work seamlessly while sharing the same preset-to-engine configuration mapping.
 */
@Composable
fun TemplateGalleryComponent(
    presets: List<ProjectTemplatePreset> = ProjectTemplateCatalog.presets,
    onInitializeTemplate: (
        preset: ProjectTemplatePreset,
        customTitle: String,
        customLanguage: String,
        customSynopsis: String,
        launchDestination: AppScreen
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    TemplateGallery(
        presets = presets,
        presetConfigurations = TemplateEngineConfigMapper.presetConfigurations,
        onQuickInitialize = { preset, _ ->
            onInitializeTemplate(
                preset,
                preset.name,
                preset.defaultLanguage,
                preset.defaultSynopsis,
                AppScreen.EDITOR
            )
        },
        onInitializeTemplate = { preset, _, customTitle, customLanguage, customSynopsis, destination ->
            onInitializeTemplate(preset, customTitle, customLanguage, customSynopsis, destination)
        },
        modifier = modifier
    )
}

/**
 * Compact horizontal Template Gallery strip embedded directly inside Project Gallery
 * so users can start a new film from a preset in a single tap or jump to the full gallery.
 */
@Composable
fun TemplateGalleryCompactStrip(
    presets: List<ProjectTemplatePreset> = ProjectTemplateCatalog.presets,
    onSelectPreset: (ProjectTemplatePreset) -> Unit,
    onBrowseAllTemplates: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("template_gallery_compact_strip"),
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
                Icon(
                    imageVector = Icons.Default.DashboardCustomize,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.template_gallery_strip_heading),
                    color = colorScheme.onSurface,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
            }

            TextButton(
                onClick = onBrowseAllTemplates,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("template_strip_browse_all_btn")
            ) {
                Text(
                    text = stringResource(R.string.template_gallery_strip_browse_all),
                    color = colorScheme.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(presets, key = { it.id }) { preset ->
                CompactTemplateQuickCard(
                    preset = preset,
                    onClick = { onSelectPreset(preset) }
                )
            }
        }
    }
}

@Composable
private fun CompactTemplateQuickCard(
    preset: ProjectTemplatePreset,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, colorScheme.outline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .width(228.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("template_quick_card_${preset.id}")
    ) {
        Column {
            TemplatePosterStage(
                preset = preset,
                aspectRatioValue = 16f / 9f,
                compact = true
            )
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = preset.name,
                    color = colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${preset.aspectRatio} • ${preset.targetFps}fps • ${preset.engineDefaults.size} Engines",
                    color = colorScheme.primary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.tagline,
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun TemplatePosterStage(
    preset: ProjectTemplatePreset,
    aspectRatioValue: Float,
    compact: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val paletteColors = remember(preset.id) {
        val parsed = preset.colorPaletteHex.map { hex ->
            parseGalleryHexColor(hex, colorScheme.surfaceVariant)
        }
        if (parsed.size >= 3) parsed else listOf(colorScheme.surfaceVariant, colorScheme.surface, colorScheme.primary)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatioValue)
            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        paletteColors[0],
                        paletteColors[1],
                        paletteColors.getOrElse(2) { paletteColors[1] }.copy(alpha = 0.72f)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(paletteColors.last().copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.80f, size.height * 0.30f),
                    radius = size.width * 0.48f
                ),
                radius = size.width * 0.48f,
                center = Offset(size.width * 0.80f, size.height * 0.30f)
            )

            val sprockets = if (compact) 8 else 10
            val spacing = size.width / sprockets
            val holeW = 6.dp.toPx()
            val holeH = 3.5.dp.toPx()
            for (i in 0 until sprockets) {
                val x = i * spacing + (spacing - holeW) / 2f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.12f),
                    topLeft = Offset(x, 5.dp.toPx()),
                    size = Size(holeW, holeH),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.09f),
                    topLeft = Offset(x, size.height - 9.dp.toPx()),
                    size = Size(holeW, holeH),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                )
            }

            val safeWidth = size.width * 0.82f
            val targetHeight = (safeWidth / preset.aspectRatioFloat).coerceAtMost(size.height * 0.62f)
            val left = (size.width - safeWidth) / 2f
            val top = (size.height - targetHeight) / 2f
            drawRect(
                color = Color.White.copy(alpha = 0.26f),
                topLeft = Offset(left, top),
                size = Size(safeWidth, targetHeight),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, colorScheme.background.copy(alpha = 0.90f))
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = colorScheme.background.copy(alpha = 0.78f),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(0.75.dp, colorScheme.primary.copy(alpha = 0.55f))
            ) {
                Text(
                    text = preset.genre.uppercase(),
                    color = colorScheme.primary,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Surface(
                color = colorScheme.background.copy(alpha = 0.78f),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = preset.aspectRatio,
                    color = CyberCyan,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        if (!compact) {
            Text(
                text = preset.visualStyle.uppercase(),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${preset.videoQuality} • ${preset.whiteBalanceKelvin}K",
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                paletteColors.take(4).forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(0.75.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    )
                }
            }
        }
    }
}

/**
 * Interactive Modal Bottom Sheet letting filmmakers inspect the exact mapped engine
 * configuration parameters inside a [TemplateEngineConfiguration], customize project
 * details, and initialize the project.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TemplateInitializationSheet(
    preset: ProjectTemplatePreset,
    configuration: TemplateEngineConfiguration = TemplateEngineConfigMapper.mapPresetToEngineConfiguration(preset),
    onDismiss: () -> Unit,
    onConfirmInitialize: (
        customTitle: String,
        customLanguage: String,
        customSynopsis: String,
        launchDestination: AppScreen
    ) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var projectTitle by remember(preset.id) { mutableStateOf(preset.name) }
    var projectLanguage by remember(preset.id) { mutableStateOf(preset.defaultLanguage) }
    var projectSynopsis by remember(preset.id) { mutableStateOf(preset.defaultSynopsis) }
    var selectedWorkspace by remember(preset.id) { mutableStateOf(AppScreen.EDITOR) }

    val workspaceChoices = listOf(
        Triple(AppScreen.EDITOR, "Film Editor", Icons.Default.MovieFilter),
        Triple(AppScreen.SCRIPT_TO_CINEMA, "Script Studio", Icons.Default.AutoStories),
        Triple(AppScreen.COMMAND_CENTER, "20 Engines", Icons.Default.AutoAwesome)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surface,
        contentColor = colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("template_init_sheet")
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.template_gallery_sheet_kicker),
                color = colorScheme.primary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
            Text(
                text = preset.name,
                color = colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "${configuration.renderProfileSummary} • ${preset.audioMixProfile}",
                color = colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )

            OutlinedTextField(
                value = projectTitle,
                onValueChange = { projectTitle = it },
                label = { Text(stringResource(R.string.template_gallery_sheet_title_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("template_init_title_input")
            )

            OutlinedTextField(
                value = projectLanguage,
                onValueChange = { projectLanguage = it },
                label = { Text(stringResource(R.string.template_gallery_sheet_language_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("template_init_language_input")
            )

            OutlinedTextField(
                value = projectSynopsis,
                onValueChange = { projectSynopsis = it },
                label = { Text(stringResource(R.string.template_gallery_sheet_synopsis_label)) },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("template_init_synopsis_input")
            )

            HorizontalDivider(color = colorScheme.outlineVariant)

            Text(
                text = "${stringResource(R.string.template_gallery_sheet_engine_heading)} (${configuration.configuredEngineCount} MAPPED)",
                color = CyberCyan,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                configuration.primaryConfiguredEngines.forEach { cfg ->
                    Surface(
                        color = colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.75.dp, colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("template_engine_default_${cfg.engineNumber}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Engine ${cfg.engineNumber.toString().padStart(2, '0')} • ${cfg.engineLabel}",
                                    color = colorScheme.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = cfg.status.uppercase(),
                                    color = NeonEmerald,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = cfg.defaultPrompt,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                            if (cfg.parameters.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    cfg.parameters.forEach { (key, value) ->
                                        Surface(
                                            color = colorScheme.surface,
                                            shape = RoundedCornerShape(5.dp),
                                            border = BorderStroke(0.5.dp, colorScheme.outline)
                                        ) {
                                            Text(
                                                text = "$key: $value",
                                                color = CyberCyan,
                                                fontSize = 9.sp,
                                                fontFamily = FontFamily.Monospace,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.template_gallery_sheet_workspace_label),
                color = colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                workspaceChoices.forEach { (screen, label, icon) ->
                    val isSelected = selectedWorkspace == screen
                    Surface(
                        color = if (isSelected) colorScheme.primary.copy(alpha = 0.18f) else colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) colorScheme.primary else colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedWorkspace = screen }
                            .testTag("template_workspace_${screen.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = label,
                                color = if (isSelected) colorScheme.primary else colorScheme.onSurface,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onConfirmInitialize(
                        projectTitle.trim().ifBlank { preset.name },
                        projectLanguage.trim().ifBlank { preset.defaultLanguage },
                        projectSynopsis.trim().ifBlank { preset.defaultSynopsis },
                        selectedWorkspace
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("template_init_confirm_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.template_gallery_sheet_confirm_cta),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}
