package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.repository.ProjectGalleryItem
import com.example.ui.AppScreen
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald

/**
 * Parses a hex swatch string into a Compose [Color] safely with a cinema-themed fallback.
 */
internal fun parseGalleryHexColor(hex: String, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex.trim())) }.getOrDefault(fallback)

/**
 * Shared 16:9 / anamorphic thumbnail stage for a Room-stored cinematic project.
 * Renders a real Coil thumbnail preview when the project has stored frame/asset URIs,
 * layered seamlessly over an atmospheric genre-graded cinema poster canvas with
 * 35mm sprocket markings, viewfinder reticles, and color-grade palette swatches.
 */
@Composable
fun CinematicProjectThumbnailStage(
    project: ProjectGalleryItem,
    isActive: Boolean,
    aspectRatioValue: Float = 16f / 9f,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val paletteColors = remember(project.projectId, project.colorPaletteHex) {
        val parsed = project.colorPaletteHex.mapNotNull { hex ->
            runCatching { Color(android.graphics.Color.parseColor(hex.trim())) }.getOrNull()
        }
        when {
            parsed.size >= 3 -> parsed.take(4)
            parsed.size == 2 -> listOf(parsed[0], parsed[1], colorScheme.surface)
            else -> listOf(colorScheme.surfaceVariant, colorScheme.surface, colorScheme.background)
        }
    }
    val gradientStops = remember(paletteColors) {
        listOf(
            paletteColors.getOrElse(0) { Color(0xFF0E141E) },
            paletteColors.getOrElse(1) { Color(0xFF1A283A) },
            paletteColors.getOrElse(2) { Color(0xFF121212) }.copy(alpha = 0.85f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatioValue)
            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
            .background(Brush.linearGradient(gradientStops))
    ) {
        // Atmospheric cinema backdrop: subtle lens glow, anamorphic crop guides & 35mm sprockets
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Soft diagonal warm/cyan anamorphic flare
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        paletteColors.last().copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.78f, size.height * 0.28f),
                    radius = size.width * 0.45f
                ),
                radius = size.width * 0.45f,
                center = Offset(size.width * 0.78f, size.height * 0.28f)
            )

            // 35mm sprocket perforations along top & bottom film borders
            val sprocketCount = 10
            val spacing = size.width / sprocketCount
            val holeW = 7.dp.toPx()
            val holeH = 4.dp.toPx()
            for (i in 0 until sprocketCount) {
                val x = i * spacing + (spacing - holeW) / 2f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.10f),
                    topLeft = Offset(x, 6.dp.toPx()),
                    size = Size(holeW, holeH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.08f),
                    topLeft = Offset(x, size.height - 10.dp.toPx()),
                    size = Size(holeW, holeH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }

            // Viewfinder corner reticles (2.39:1 cinema safe zone)
            val mX = size.width * 0.08f
            val mY = size.height * 0.16f
            val arm = 12.dp.toPx()
            val reticleColor = Color.White.copy(alpha = 0.24f)
            val stroke = 1.2.dp.toPx()
            // Top-left
            drawLine(reticleColor, Offset(mX, mY), Offset(mX + arm, mY), stroke)
            drawLine(reticleColor, Offset(mX, mY), Offset(mX, mY + arm), stroke)
            // Top-right
            drawLine(reticleColor, Offset(size.width - mX, mY), Offset(size.width - mX - arm, mY), stroke)
            drawLine(reticleColor, Offset(size.width - mX, mY), Offset(size.width - mX, mY + arm), stroke)
            // Bottom-left
            drawLine(reticleColor, Offset(mX, size.height - mY), Offset(mX + arm, size.height - mY), stroke)
            drawLine(reticleColor, Offset(mX, size.height - mY), Offset(mX, size.height - mY - arm), stroke)
            // Bottom-right
            drawLine(reticleColor, Offset(size.width - mX, size.height - mY), Offset(size.width - mX - arm, size.height - mY), stroke)
            drawLine(reticleColor, Offset(size.width - mX, size.height - mY), Offset(size.width - mX, size.height - mY - arm), stroke)
        }

        // Real project thumbnail frame loaded via Coil when a Room asset URI exists
        val thumbnailUri = project.primaryThumbnailUri
        if (!thumbnailUri.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(thumbnailUri)
                    .crossfade(true)
                    .build(),
                contentDescription = "${project.title} preview thumbnail",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("project_gallery_thumb_img_${project.projectId}")
            )
        } else {
            // Centered theatrical clapperboard monogram when no generated frame exists yet
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colorScheme.background.copy(alpha = 0.65f))
                        .border(1.dp, colorScheme.primary.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = project.visualStyle.uppercase(),
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
        }

        // Bottom contrast scrim for legible metadata overlays
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, colorScheme.background.copy(alpha = 0.92f))
                    )
                )
        )

        // Top overlay pills: ACTIVE + Genre on left, Video Quality + Frame count on right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isActive) {
                    Surface(
                        color = colorScheme.primary,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "ACTIVE",
                            color = colorScheme.onPrimary,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Surface(
                    color = colorScheme.background.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(0.75.dp, colorScheme.primary.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = project.genre.uppercase(),
                        color = colorScheme.primary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (project.generatedAssetsCount > 0) {
                    Surface(
                        color = colorScheme.background.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(0.75.dp, NeonEmerald.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "${project.generatedAssetsCount} FRAMES",
                            color = NeonEmerald,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Surface(
                    color = colorScheme.background.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = project.videoQuality,
                        color = CyberCyan,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Bottom overlay bar: runtime/scenes + active color grade palette swatches
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${project.durationMinutes}m • ${project.scenesCount} Scenes • ${project.language}",
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Color-grade swatch strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                paletteColors.take(4).forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(0.75.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    )
                }
            }
        }
    }
}

/**
 * Full-span Featured "Continue Editing" Hero Card at the top of the Project Gallery.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeaturedContinueEditingCard(
    project: ProjectGalleryItem,
    isActive: Boolean,
    onResumeEditing: () -> Unit,
    onResumeWorkspace: (AppScreen) -> Unit,
    onChooseWorkspace: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.25.dp, colorScheme.primary.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("project_gallery_featured_card")
    ) {
        Column {
            CinematicProjectThumbnailStage(
                project = project,
                isActive = isActive,
                aspectRatioValue = 2.0f
            )

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.project_gallery_featured_kicker),
                            color = colorScheme.primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = project.title,
                            color = colorScheme.onSurface,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${project.completionPercent}%",
                        color = NeonEmerald,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black
                    )
                }

                if (project.synopsis.isNotBlank()) {
                    Text(
                        text = project.synopsis,
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                LinearProgressIndicator(
                    progress = { project.completionPercent / 100f },
                    color = NeonEmerald,
                    trackColor = colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )

                ProductionDataBadgesRow(project = project)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onResumeEditing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("project_gallery_featured_resume_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MovieFilter,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.project_gallery_resume_cta),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    OutlinedButton(
                        onClick = onChooseWorkspace,
                        border = BorderStroke(1.dp, colorScheme.outline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("project_gallery_featured_workspace_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = stringResource(R.string.project_gallery_choose_workspace),
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Quick-jump editing shortcuts
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickWorkspaceChip(
                        label = "Timeline",
                        icon = Icons.Default.ViewTimeline,
                        tint = CyberCyan,
                        onClick = { onResumeWorkspace(AppScreen.TIMELINE_EDITOR) },
                        testTag = "featured_quick_timeline_btn"
                    )
                    QuickWorkspaceChip(
                        label = "Script-to-Cinema",
                        icon = Icons.Default.AutoStories,
                        tint = CinemaGold,
                        onClick = { onResumeWorkspace(AppScreen.SCRIPT_TO_CINEMA) },
                        testTag = "featured_quick_script_btn"
                    )
                    QuickWorkspaceChip(
                        label = "AI Color Grade",
                        icon = Icons.Default.Palette,
                        tint = NeonEmerald,
                        onClick = { onResumeWorkspace(AppScreen.AI_COLOR_GRADE) },
                        testTag = "featured_quick_grade_btn"
                    )
                }
            }
        }
    }
}

/**
 * Individual Project Gallery Thumbnail Preview Card rendered inside the adaptive grid.
 */
@Composable
fun ProjectGalleryThumbnailCard(
    project: ProjectGalleryItem,
    isActive: Boolean,
    onSelectProject: () -> Unit,
    onResumeEditing: () -> Unit,
    onDeleteProject: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) colorScheme.primary else colorScheme.outline
        ),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 4.dp else 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onSelectProject)
            .testTag("project_gallery_card_${project.projectId}")
    ) {
        Column {
            CinematicProjectThumbnailStage(
                project = project,
                isActive = isActive,
                aspectRatioValue = 16f / 9f
            )

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = project.title,
                            color = colorScheme.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Dir. ${project.director} • ${project.lastEditedLabel}",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onDeleteProject,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("project_gallery_delete_${project.projectId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete ${project.title}",
                            tint = AdyaElectricRed.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (project.synopsis.isNotBlank()) {
                    Text(
                        text = project.synopsis,
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Completion progress
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = project.status,
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${project.completionPercent}%",
                            color = NeonEmerald,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { project.completionPercent / 100f },
                        color = NeonEmerald,
                        trackColor = colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                }

                // Room-persisted production badges (Script, Sensor Motion, Color Grade)
                ProductionDataBadgesRow(project = project)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onResumeEditing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("project_gallery_resume_${project.projectId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.project_gallery_resume_cta),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onSelectProject,
                        border = BorderStroke(1.dp, colorScheme.outline),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("project_gallery_workspaces_${project.projectId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Choose editing workspace for ${project.title}",
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductionDataBadgesRow(project: ProjectGalleryItem) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (project.hasScript) {
            GalleryMetaPill(
                icon = Icons.Default.Description,
                label = "${project.scriptWordCount}w Script",
                accent = CinemaGold
            )
        }
        if (project.hasSensorMotion) {
            GalleryMetaPill(
                icon = Icons.Default.Sensors,
                label = "Motion Saved",
                accent = CyberCyan
            )
        }
        if (project.activeColorGradePreset.isNotBlank() && project.activeColorGradePreset != "Neutral Monitor") {
            GalleryMetaPill(
                icon = Icons.Default.Palette,
                label = project.activeColorGradePreset,
                accent = NeonEmerald
            )
        } else if (project.savedColorGradeCount > 0) {
            GalleryMetaPill(
                icon = Icons.Default.Palette,
                label = "${project.savedColorGradeCount} Grades",
                accent = NeonEmerald
            )
        }
    }
}

@Composable
private fun GalleryMetaPill(
    icon: ImageVector,
    label: String,
    accent: Color
) {
    Surface(
        color = accent.copy(alpha = 0.13f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.4f))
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
private fun QuickWorkspaceChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.75.dp, tint.copy(alpha = 0.4f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = colorScheme.onSurface,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * Modal Bottom Sheet allowing the director to inspect a Room project's persisted assets
 * and choose the exact studio workspace where they want to resume editing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResumeWorkflowBottomSheet(
    project: ProjectGalleryItem,
    onDismiss: () -> Unit,
    onResumeInWorkspace: (AppScreen) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surface,
        contentColor = colorScheme.onSurface,
        modifier = Modifier.testTag("project_gallery_resume_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.project_gallery_resume_sheet_title),
                color = colorScheme.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )

            Text(
                text = project.title,
                color = colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "${project.genre} • ${project.durationMinutes}m • ${project.scenesCount} Scenes • Grade: ${project.activeColorGradePreset}",
                color = colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )

            ProductionDataBadgesRow(project = project)

            HorizontalDivider(color = colorScheme.outlineVariant)

            val destinations = listOf(
                Triple(
                    AppScreen.EDITOR,
                    "Professional Film Editor",
                    "Resume cuts, transitions, and master playback"
                ) to Icons.Default.MovieFilter,
                Triple(
                    AppScreen.TIMELINE_EDITOR,
                    "Multi-Track Timeline",
                    "Edit video clips, audio tracks, and timing"
                ) to Icons.Default.ViewTimeline,
                Triple(
                    AppScreen.SCRIPT_TO_CINEMA,
                    "Script-to-Cinema",
                    if (project.hasScript) "Continue ${project.scriptWordCount}-word script & breakdown"
                    else "Write film script & generate shot list"
                ) to Icons.Default.AutoStories,
                Triple(
                    AppScreen.AI_COLOR_GRADE,
                    "AI Cinematic Color Grade",
                    "Active preset: ${project.activeColorGradePreset}"
                ) to Icons.Default.Palette,
                Triple(
                    AppScreen.POST_PRODUCTION_STUDIO,
                    "Post-Production Studio",
                    "Color, audio mix, subtitles, and 4K render"
                ) to Icons.Default.MovieCreation,
                Triple(
                    AppScreen.COMMAND_CENTER,
                    "AI Command Center",
                    "Orchestrate all 20 Supreme Cinema Engines"
                ) to Icons.Default.Analytics
            )

            destinations.forEach { (info, icon) ->
                val (screen, title, subtitle) = info
                val isPrimary = screen == AppScreen.EDITOR
                Surface(
                    color = if (isPrimary) colorScheme.primary.copy(alpha = 0.14f) else colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isPrimary) colorScheme.primary.copy(alpha = 0.6f) else colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onResumeInWorkspace(screen) }
                        .testTag("resume_workspace_${screen.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isPrimary) colorScheme.primary else colorScheme.surface
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isPrimary) colorScheme.onPrimary else colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                color = colorScheme.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = subtitle,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Open $title",
                            tint = if (isPrimary) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
