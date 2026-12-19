package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.FileObserver
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface ReadmeCoverageUiState {
    data object Loading : ReadmeCoverageUiState
    data class Ready(
        val badge: ParsedCoverageBadge,
        val readme: ParsedReadmeDocument?
    ) : ReadmeCoverageUiState

    data class Error(
        val message: String,
        val readme: ParsedReadmeDocument?
    ) : ReadmeCoverageUiState
}

/**
 * Dynamically renders the parsed `cinema-engine-coverage.svg` shields.io badge using Compose Canvas.
 * Geometry, segment split widths, rounded corner radius, colors, gloss gradient, and text values
 * are all driven directly from the parsed SVG DOM rather than hardcoded values.
 */
@Composable
fun DynamicSvgCoverageBadge(
    badge: ParsedCoverageBadge,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val leftColor = remember(badge.leftFillHex) {
        CoverageBadgeSvgParser.parseHexColor(badge.leftFillHex, Color(0xFF555555))
    }
    val rightColor = remember(badge.rightFillHex) {
        CoverageBadgeSvgParser.parseHexColor(badge.rightFillHex, NeonEmerald)
    }
    val textColor = remember(badge.textFillHex) {
        CoverageBadgeSvgParser.parseHexColor(badge.textFillHex, Color.White)
    }
    val aspectRatio = remember(badge.totalWidth, badge.height) {
        (badge.totalWidth / badge.height).coerceIn(4f, 24f)
    }
    val leftRatio = remember(badge.leftWidth, badge.totalWidth) {
        (badge.leftWidth / badge.totalWidth).coerceIn(0.35f, 0.90f)
    }

    BoxWithConstraints(
        modifier = modifier
            .semantics { contentDescription = badge.ariaLabel }
            .testTag("jacoco_coverage_svg_badge")
    ) {
        val targetHeight = (maxWidth / aspectRatio).coerceIn(26.dp, 34.dp)
        val targetWidth = (targetHeight * aspectRatio).coerceAtMost(maxWidth)

        Canvas(
            modifier = Modifier
                .width(targetWidth)
                .height(targetHeight)
        ) {
            val scaleY = size.height / badge.height.coerceAtLeast(1f)
            val cornerPx = (badge.cornerRadius * scaleY).coerceIn(0f, size.height / 2f)
            val splitX = size.width * leftRatio

            val clipShape = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(Offset.Zero, size),
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                )
            }

            clipPath(clipShape) {
                // Left label segment (<rect width="$labelWidth" fill="#555"/>)
                drawRect(
                    color = leftColor,
                    topLeft = Offset.Zero,
                    size = Size(splitX, size.height)
                )
                // Right coverage value segment (<rect x="$labelWidth" width="$valueWidth" fill="$badgeColor"/>)
                drawRect(
                    color = rightColor,
                    topLeft = Offset(splitX, 0f),
                    size = Size(size.width - splitX, size.height)
                )
                // Vertical shields.io linear gloss (<linearGradient id="s">)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFBBBBBB).copy(alpha = 0.14f),
                            Color.Black.copy(alpha = 0.14f)
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = size
                )
            }

            val baseFontSp = (size.height * 0.44f / density).coerceIn(9.5f, 12.5f).sp
            val labelStyle = TextStyle(
                color = textColor,
                fontSize = baseFontSp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.SansSerif
            )
            val valueStyle = TextStyle(
                color = textColor,
                fontSize = baseFontSp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif
            )
            val shadowColor = Color(0xFF010101).copy(alpha = 0.32f)
            val shadowOffsetPx = (1.0f * scaleY).coerceAtLeast(1f)

            val labelLayout = textMeasurer.measure(
                text = badge.label,
                style = labelStyle,
                maxLines = 1,
                softWrap = false
            )
            val valueLayout = textMeasurer.measure(
                text = badge.valueText,
                style = valueStyle,
                maxLines = 1,
                softWrap = false
            )

            val labelX = ((splitX - labelLayout.size.width) / 2f).coerceAtLeast(4f)
            val labelY = (size.height - labelLayout.size.height) / 2f
            drawText(
                textLayoutResult = labelLayout,
                color = shadowColor,
                topLeft = Offset(labelX, labelY + shadowOffsetPx)
            )
            drawText(
                textLayoutResult = labelLayout,
                color = textColor,
                topLeft = Offset(labelX, labelY)
            )

            val rightSegmentWidth = size.width - splitX
            val valueX = splitX + ((rightSegmentWidth - valueLayout.size.width) / 2f).coerceAtLeast(3f)
            val valueY = (size.height - valueLayout.size.height) / 2f
            drawText(
                textLayoutResult = valueLayout,
                color = shadowColor,
                topLeft = Offset(valueX, valueY + shadowOffsetPx)
            )
            drawText(
                textLayoutResult = valueLayout,
                color = textColor,
                topLeft = Offset(valueX, valueY)
            )
        }
    }
}

/**
 * Interactive README & Engine Code Quality component that reads `cinema-engine-coverage.svg`
 * and `README.md` dynamically at runtime, renders the exact JaCoCo line coverage SVG badge,
 * monitors live device badge overrides via FileObserver, and exposes expandable README & SVG views.
 */
@Composable
fun ReadmeCoverageCard(
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    onOpenDiagnostics: (() -> Unit)? = null,
    onOpenTelemetry: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var reloadTrigger by remember { mutableIntStateOf(0) }
    var uiState by remember { mutableStateOf<ReadmeCoverageUiState>(ReadmeCoverageUiState.Loading) }
    var showReadmeDetails by remember { mutableStateOf(initiallyExpanded) }
    var showRawSvg by remember { mutableStateOf(false) }

    // Live file observer for runtime updates dropped into filesDir/docs/badges
    DisposableEffect(context) {
        val watchDir = File(context.filesDir, "docs/badges")
        val observer: FileObserver? = if (watchDir.exists() && watchDir.isDirectory) {
            val mask = FileObserver.CLOSE_WRITE or FileObserver.MOVED_TO or FileObserver.CREATE or FileObserver.MODIFY
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                object : FileObserver(watchDir, mask) {
                    override fun onEvent(event: Int, path: String?) {
                        if (path == null || path.endsWith("cinema-engine-coverage.svg")) {
                            reloadTrigger++
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                object : FileObserver(watchDir.absolutePath, mask) {
                    override fun onEvent(event: Int, path: String?) {
                        if (path == null || path.endsWith("cinema-engine-coverage.svg")) {
                            reloadTrigger++
                        }
                    }
                }
            }.also { it.startWatching() }
        } else {
            null
        }
        onDispose {
            observer?.stopWatching()
        }
    }

    LaunchedEffect(reloadTrigger) {
        uiState = ReadmeCoverageUiState.Loading
        val (badgeResult, readmeResult) = withContext(Dispatchers.IO) {
            CoverageBadgeRepository.loadCoverageBadge(context) to
                CoverageBadgeRepository.loadReadmeDocument(context)
        }
        val parsedReadme = readmeResult.getOrNull()
        uiState = badgeResult.fold(
            onSuccess = { badge ->
                ReadmeCoverageUiState.Ready(badge = badge, readme = parsedReadme)
            },
            onFailure = { err ->
                ReadmeCoverageUiState.Error(
                    message = err.message ?: "Failed to read cinema-engine-coverage.svg",
                    readme = parsedReadme
                )
            }
        )
    }

    val accentColor = when (val state = uiState) {
        is ReadmeCoverageUiState.Ready -> CoverageBadgeSvgParser.parseHexColor(state.badge.rightFillHex, NeonEmerald)
        is ReadmeCoverageUiState.Error -> AdyaElectricRed
        ReadmeCoverageUiState.Loading -> CyberCyan
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("readme_coverage_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = accentColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Engine Coverage Quality",
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "README.md • CODE QUALITY",
                            color = NeonGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.7.sp
                        )
                        Text(
                            text = "Live JaCoCo SVG Badge Reader",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { reloadTrigger++ },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("readme_refresh_coverage_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reload cinema-engine-coverage.svg",
                        tint = CyberCyan
                    )
                }
            }

            when (val state = uiState) {
                ReadmeCoverageUiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioSurfaceVariant)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = CyberCyan
                        )
                        Text(
                            text = "Parsing docs/badges/cinema-engine-coverage.svg...",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                is ReadmeCoverageUiState.Error -> {
                    Surface(
                        color = AdyaElectricRed.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AdyaElectricRed.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = "SVG Load Error",
                                    tint = AdyaElectricRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Coverage SVG Unavailable",
                                    color = AdyaElectricRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = state.message,
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                            OutlinedButton(
                                onClick = { reloadTrigger++ },
                                border = BorderStroke(1.dp, AdyaElectricRed),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("readme_retry_svg_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Retry Reading SVG", color = TextPrimary, fontSize = 12.sp)
                            }
                        }
                    }
                }

                is ReadmeCoverageUiState.Ready -> {
                    val badge = state.badge
                    val readme = state.readme
                    val formattedTime = remember(badge.lastUpdatedEpochMs) {
                        SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(Date(badge.lastUpdatedEpochMs))
                    }

                    // Dynamic SVG Badge Showcase Panel
                    Surface(
                        color = ObsidianCore,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StudioCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = badge.sourcePath.substringAfterLast('/'),
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Surface(
                                    color = accentColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(0.5.dp, accentColor.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = badge.qualityTier.label,
                                        color = accentColor,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.6.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            // Dynamically drawn SVG badge from cinema-engine-coverage.svg
                            DynamicSvgCoverageBadge(
                                badge = badge,
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Coverage progress bar reflecting exact parsed percentage
                            val progress = ((badge.coveragePercent ?: 0f) / 100f).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = badge.qualityTier.guidance,
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = badge.valueText,
                                        color = accentColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.testTag("jacoco_coverage_value_text")
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = accentColor,
                                    trackColor = StudioSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                            }

                            // SVG DOM Telemetry Metadata Chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MetadataChip(
                                    label = "Source",
                                    value = badge.sourceType.displayLabel,
                                    accent = CyberCyan
                                )
                                MetadataChip(
                                    label = "Canvas",
                                    value = "${badge.totalWidth.toInt()}x${badge.height.toInt()} SVG",
                                    accent = NeonGold
                                )
                                MetadataChip(
                                    label = "Fill",
                                    value = badge.rightFillHex.uppercase(Locale.US),
                                    accent = accentColor
                                )
                                MetadataChip(
                                    label = "Synced",
                                    value = formattedTime,
                                    accent = TextSecondary
                                )
                            }
                        }
                    }

                    // README Project Summary
                    if (readme != null && readme.summary.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = readme.projectTitle,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = readme.summary,
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    // Toggle Action Row (README Details + Raw SVG Inspector)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showReadmeDetails = !showReadmeDetails },
                            border = BorderStroke(
                                1.dp,
                                if (showReadmeDetails) NeonGold else StudioCardBorder
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("readme_toggle_docs_btn")
                        ) {
                            Icon(
                                imageVector = if (showReadmeDetails) Icons.Default.ExpandLess else Icons.Default.Description,
                                contentDescription = null,
                                tint = if (showReadmeDetails) NeonGold else TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (showReadmeDetails) "Hide README" else "README Docs",
                                color = if (showReadmeDetails) NeonGold else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = { showRawSvg = !showRawSvg },
                            border = BorderStroke(
                                1.dp,
                                if (showRawSvg) CyberCyan else StudioCardBorder
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("readme_toggle_svg_btn")
                        ) {
                            Icon(
                                imageVector = if (showRawSvg) Icons.Default.ExpandLess else Icons.Default.Code,
                                contentDescription = null,
                                tint = if (showRawSvg) CyberCyan else TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (showRawSvg) "Hide SVG" else "Inspect SVG",
                                color = if (showRawSvg) CyberCyan else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    // Expandable README Content parsed directly from README.md
                    AnimatedVisibility(visible = showReadmeDetails && readme != null) {
                        if (readme != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioSurfaceVariant)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (readme.capabilities.isNotEmpty()) {
                                    Text(
                                        text = "KEY CAPABILITIES",
                                        color = NeonGold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.6.sp
                                    )
                                    readme.capabilities.forEach { cap ->
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 5.dp)
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(CyberCyan)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = cap.title,
                                                    color = TextPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = cap.detail,
                                                    color = TextSecondary,
                                                    fontSize = 10.sp,
                                                    lineHeight = 14.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                if (readme.toolchain.isNotEmpty()) {
                                    HorizontalDivider(color = StudioCardBorder)
                                    Text(
                                        text = "TOOLCHAIN & REQUIREMENTS",
                                        color = CyberCyan,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.6.sp
                                    )
                                    readme.toolchain.forEach { item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(item.label, color = TextSecondary, fontSize = 10.sp)
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = item.value,
                                                color = TextPrimary,
                                                fontSize = 10.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                val keyCommands = remember(readme.commands) {
                                    readme.commands.filter { cmd ->
                                        cmd.command.contains("jacoco", ignoreCase = true) ||
                                            cmd.command.contains("CoverageBadge", ignoreCase = true) ||
                                            cmd.command.contains("testCinemaEngine", ignoreCase = true) ||
                                            cmd.command.contains("pitest", ignoreCase = true)
                                    }.ifEmpty { readme.commands.take(4) }
                                }
                                if (keyCommands.isNotEmpty()) {
                                    HorizontalDivider(color = StudioCardBorder)
                                    Text(
                                        text = "COVERAGE & VERIFICATION COMMANDS",
                                        color = accentColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.6.sp
                                    )
                                    keyCommands.forEach { cmd ->
                                        Surface(
                                            color = ObsidianCore,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(0.5.dp, StudioCardBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    copyTextToClipboard(context, "Gradle Command", cmd.command)
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = cmd.command,
                                                        color = accentColor,
                                                        fontSize = 10.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = cmd.description,
                                                        color = TextSecondary,
                                                        fontSize = 9.sp,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Default.ContentCopy,
                                                    contentDescription = "Copy ${cmd.command}",
                                                    tint = TextSecondary,
                                                    modifier = Modifier
                                                        .padding(start = 8.dp)
                                                        .size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Expandable Raw SVG XML Inspector
                    AnimatedVisibility(visible = showRawSvg) {
                        Surface(
                            color = ObsidianCore,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("readme_raw_svg_viewer")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "RAW SVG (${badge.rawSvgXml.length} bytes)",
                                        color = CyberCyan,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    TextButton(
                                        onClick = {
                                            copyTextToClipboard(context, "Coverage SVG", badge.rawSvgXml)
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("readme_copy_svg_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy raw SVG",
                                            tint = CyberCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy SVG", color = CyberCyan, fontSize = 11.sp)
                                    }
                                }
                                Text(
                                    text = badge.rawSvgXml,
                                    color = TextPrimary,
                                    fontSize = 9.sp,
                                    lineHeight = 13.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                )
                            }
                        }
                    }

                    // Optional quick links into Engine Diagnostics & Telemetry
                    if (onOpenDiagnostics != null || onOpenTelemetry != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onOpenDiagnostics != null) {
                                Button(
                                    onClick = onOpenDiagnostics,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonGold,
                                        contentColor = StudioBackground
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("readme_open_diagnostics_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Analytics,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Engine Audit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (onOpenTelemetry != null) {
                                OutlinedButton(
                                    onClick = onOpenTelemetry,
                                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("readme_open_telemetry_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MonitorHeart,
                                        contentDescription = null,
                                        tint = CyberCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Telemetry", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetadataChip(
    label: String,
    value: String,
    accent: Color
) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.5.dp, StudioCardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = "$label:", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(text = value, color = accent, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied to clipboard", Toast.LENGTH_SHORT).show()
}
