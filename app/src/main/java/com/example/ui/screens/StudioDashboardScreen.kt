package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.EngineProjectStateEntity
import com.example.data.models.EngineModule
import com.example.data.models.MovieProject
import com.example.data.models.SensorMotionData
import com.example.data.repository.SyncState
import com.example.ecosystem.CinemaEngineRegistry
import com.example.ecosystem.RegistryManager
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.components.CinemaEngineRegistryDashboardWidget
import com.example.ui.components.ProjectThumbnail
import com.example.ui.components.RecentProjectsSection
import com.example.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale

/**
 * Professional Cinematic 'Studio Dashboard' Composable for the Adya Supreme Cinema Engine.
 * Uses a LazyVerticalGrid with custom spans to seamlessly present:
 * 1. Studio Hero Brand Banner
 * 2. Real-Time Adya Supreme System Status & 6-DoF Sensor Telemetry
 * 3. Engine Hardware Cluster Nodes
 * 4. Studio Workspaces Quick Navigation Row
 * 5. Cinematic Film Project Thumbnails Carousel
 * 6. 20 Engine Modules Navigation Grid with search and category filtering
 */
@Composable
fun StudioDashboard(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val supremeEngines by viewModel.supremeEngines.collectAsStateWithLifecycle()
    val telemetry by viewModel.commandTelemetry.collectAsStateWithLifecycle()
    val activeStyle by viewModel.activeFilmStyle.collectAsStateWithLifecycle()
    val sensorData by viewModel.sensorData.collectAsStateWithLifecycle()
    val engineStates by viewModel.engineStates.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val unified20Engines by viewModel.unified20Engines.collectAsStateWithLifecycle()
    val registryStatuses by RegistryManager.statusesFlow.collectAsStateWithLifecycle()

    val registryEntries = remember(unified20Engines, registryStatuses) {
        CinemaEngineRegistry.resolveWithLiveTelemetry(unified20Engines, registryStatuses)
    }

    LaunchedEffect(Unit) {
        if (unified20Engines.isEmpty()) {
            viewModel.refreshMasterControlEcosystem()
        }
    }

    var selectedEngineCategory by remember { mutableStateOf("All Engines") }
    var engineSearchQuery by remember { mutableStateOf("") }

    val categories = remember(supremeEngines) {
        listOf("All Engines") + supremeEngines.map { it.category }.distinct()
    }

    val filteredEngines = remember(supremeEngines, selectedEngineCategory, engineSearchQuery) {
        supremeEngines.filter { engine ->
            val matchesCat = selectedEngineCategory == "All Engines" || engine.category == selectedEngineCategory
            val matchesQuery = engineSearchQuery.isBlank() ||
                    engine.title.contains(engineSearchQuery, ignoreCase = true) ||
                    engine.subtitle.contains(engineSearchQuery, ignoreCase = true) ||
                    engine.description.contains(engineSearchQuery, ignoreCase = true) ||
                    engine.engineNumber.toString() == engineSearchQuery.trim()
            matchesCat && matchesQuery
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("studio_dashboard_screen")
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Full-Span Header: Studio Hero Brand Banner
            item(span = { GridItemSpan(maxLineSpan) }) {
                StudioHeroBanner(
                    onNewMovieClick = { viewModel.navigateTo(AppScreen.ONE_CLICK_STUDIO) },
                    onDirectorClick = { viewModel.navigateTo(AppScreen.AI_STUDIO) },
                    onModelsHubClick = { viewModel.navigateTo(AppScreen.AI_MODELS_HUB) },
                    onEnginesClick = { viewModel.navigateTo(AppScreen.SUPREME_ENGINES) }
                )
            }

            // 2. Full-Span Header: Real-Time System Status & 6-DoF Sensor Telemetry
            item(span = { GridItemSpan(maxLineSpan) }) {
                AdyaSupremeSystemStatusIndicator(
                    gpuPercent = telemetry.gpuLoadPercent,
                    npuTflops = telemetry.npuNeuralTflops,
                    fps = telemetry.renderThroughputFps,
                    activeWorkers = telemetry.activeWorkers,
                    activeStyleTitle = activeStyle.title,
                    isTurboMode = telemetry.isTurboMode,
                    sensorData = sensorData,
                    syncState = syncState
                )
            }

            // 3. Full-Span Header: Engine System Cluster Status Cards
            item(span = { GridItemSpan(maxLineSpan) }) {
                StudioSystemStatusSection(
                    activeWorkers = telemetry.activeWorkers,
                    fps = telemetry.renderThroughputFps,
                    gpuLoad = telemetry.gpuLoadPercent,
                    onNavigateToEngine = { viewModel.navigateToEngine(it) }
                )
            }

            // 4. Full-Span Header: Quick Studio Workspaces Shortcuts Row
            item(span = { GridItemSpan(maxLineSpan) }) {
                StudioQuickShortcutsRow(
                    onNavigate = { viewModel.navigateTo(it) },
                    onEngineNavigate = { viewModel.navigateToEngine(it) }
                )
            }

            // 5. Full-Span Header: Cinematic Film Projects & Thumbnails Carousel from Firestore
            item(span = { GridItemSpan(maxLineSpan) }) {
                RecentProjectsSection(viewModel = viewModel)
            }

            // 5b. Full-Span Header: Phase 12 Cinema Engine Registry Readiness Matrix Visualizer
            item(span = { GridItemSpan(maxLineSpan) }) {
                CinemaEngineRegistryDashboardWidget(
                    entries = registryEntries,
                    onOpenEngineWorkspace = { viewModel.navigateTo(it) },
                    onOpenFullRegistry = { viewModel.navigateTo(AppScreen.CINEMA_ENGINE_REGISTRY) }
                )
            }

            // 6. Full-Span Header: 20 Engine Modules Navigation Grid Title & Filters
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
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
                                    text = "20 ENGINE MODULES NAVIGATION GRID",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            }
                            Text(
                                text = "Professional Dark-Themed Cinematic Modules • 100% Neural Connected",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }

                        Surface(
                            color = CinemaGold.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "${filteredEngines.size} / 20 ACTIVE",
                                color = CinemaGold,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Live Engine Search Input Field
                    OutlinedTextField(
                        value = engineSearchQuery,
                        onValueChange = { engineSearchQuery = it },
                        placeholder = { Text("Search 20 engines (e.g. Director, VFX, Voice, 12)...", fontSize = 10.sp, color = TextMuted) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(16.dp)) },
                        trailingIcon = {
                            if (engineSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { engineSearchQuery = "" }, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(14.dp))
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = TextPrimary),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CinemaGold,
                            unfocusedBorderColor = StudioCardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("dashboard_engine_search_input")
                    )

                    // Engine Category Filter Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSelected = cat == selectedEngineCategory
                            val count = if (cat == "All Engines") supremeEngines.size else supremeEngines.count { it.category == cat }
                            Surface(
                                color = if (isSelected) CinemaGold.copy(alpha = 0.2f) else StudioSurfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (isSelected) CinemaGold else Color.Transparent),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedEngineCategory = cat }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = cat,
                                        color = if (isSelected) CinemaGold else TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Surface(
                                        color = if (isSelected) CinemaGold.copy(alpha = 0.3f) else StudioCardBorder,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = count.toString(),
                                            color = if (isSelected) CinemaGold else TextMuted,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. The 20 Engine Module Cinematic Grid Cards
            if (filteredEngines.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.SearchOff, contentDescription = null, tint = TextMuted, modifier = Modifier.size(32.dp))
                            Text("No engines matching \"$engineSearchQuery\"", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Try searching for Director, Story, Video, Voice, VFX, or Render", color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            } else {
                items(items = filteredEngines, key = { it.id }) { engine ->
                    val state = engineStates.find { it.engineNumber == engine.engineNumber }
                    SupremeEngineGridCard(
                        engine = engine,
                        persistedState = state,
                        onClick = { viewModel.navigateToEngine(engine.engineNumber) }
                    )
                }
            }
        }
    }
}

/**
 * Backwards-compatibility alias for StudioDashboardScreen
 */
@Composable
fun StudioDashboardScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    StudioDashboard(viewModel = viewModel, modifier = modifier)
}

@Composable
private fun StudioHeroBanner(
    onNewMovieClick: () -> Unit,
    onDirectorClick: () -> Unit,
    onModelsHubClick: () -> Unit,
    onEnginesClick: () -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = CinemaGold.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "HOLLYWOOD & BOLLYWOOD CINEMA STUDIO",
                            color = CinemaGold,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "BIKASH AI STUDIO",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )

                    Text(
                        text = "ADYA SUPREME CINEMA ENGINE v4.8",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(CinemaGold, KineOrange, KineRed))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MovieFilter,
                        contentDescription = null,
                        tint = StudioBackground,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Text(
                text = "Professional AI Movie Production Studio orchestrating autonomous scriptwriting, character DNA consistency, neural video diffusion, and multi-track master cinema export.",
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            // Primary Call to Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onNewMovieClick,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("dashboard_create_movie_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesomeMotion,
                        contentDescription = null,
                        tint = StudioBackground,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "1-Click Movie",
                        color = StudioBackground,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onEnginesClick,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CinemaGold),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("dashboard_20_engines_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = CinemaGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "20 Engines",
                        color = CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(
                    onClick = onModelsHubClick,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioSurfaceVariant)
                        .testTag("dashboard_models_hub_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.IntegrationInstructions,
                        contentDescription = "AI Models Hub",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Real-Time System Status & Hardware Telemetry Indicator for Adya Supreme Cinema Engine.
 */
@Composable
private fun AdyaSupremeSystemStatusIndicator(
    gpuPercent: Int,
    npuTflops: Float,
    fps: Int,
    activeWorkers: Int,
    activeStyleTitle: String,
    isTurboMode: Boolean,
    sensorData: SensorMotionData,
    syncState: SyncState
) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth().testTag("system_status_indicator")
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
                        text = "ADYA SUPREME ENGINE — REAL-TIME TELEMETRY",
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }

                Surface(
                    color = NeonEmerald.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = if (isTurboMode) "TURBO ACCEL" else "SYSTEMS NOMINAL",
                        color = NeonEmerald,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Real-Time Hardware Status Indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("NEURAL GPU", color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text("$gpuPercent% LOAD", color = AdyaNeonOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Box(modifier = Modifier.width(1.dp).height(24.dp).background(StudioCardBorder))

                Column {
                    Text("NPU COMPUTE", color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text("${npuTflops} TFLOPS", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Box(modifier = Modifier.width(1.dp).height(24.dp).background(StudioCardBorder))

                Column {
                    Text("RENDER FPS", color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text("$fps FPS", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Box(modifier = Modifier.width(1.dp).height(24.dp).background(StudioCardBorder))

                Column {
                    Text("AI WORKERS", color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text("$activeWorkers PODS", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // 6-DoF Direct Sensor Motion & Horizon Calibration
            Surface(
                color = StudioBackground.copy(alpha = 0.6f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(0.5.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Sensors,
                            contentDescription = null,
                            tint = if (sensorData.isStabilized) NeonEmerald else CinemaGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "6-DoF Sensor Horizon: P=${String.format(Locale.US, "%.1f", sensorData.pitch)}° R=${String.format(Locale.US, "%.1f", sensorData.roll)}°",
                            color = TextSecondary,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Text(
                        text = if (sensorData.isStabilized) "STABILIZED" else "ACTIVE",
                        color = if (sensorData.isStabilized) NeonEmerald else CinemaGold,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 20 Engine Cluster Status Radar Strip
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "20-MODULE NEURAL PIPELINE STATUS",
                        color = TextMuted,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "20/20 CORES ONLINE",
                        color = NeonEmerald,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 20 Connected Engine Dots Indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (i in 1..20) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(NeonEmerald)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSystemStatusSection(
    activeWorkers: Int,
    fps: Int,
    gpuLoad: Int,
    onNavigateToEngine: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ENGINE CLUSTER STATUS",
                color = TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )

            Surface(
                color = NeonEmerald.copy(alpha = 0.15f),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = "ALL 20 ENGINES NOMINAL",
                    color = NeonEmerald,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Card 1: AI Diffusion & Video Nodes
            StatusCard(
                modifier = Modifier.weight(1f),
                title = "Video Nodes",
                status = "Veo & Seedance Active",
                metric = "$activeWorkers Pods",
                metricColor = NeonCyan,
                icon = Icons.Default.MovieCreation,
                onClick = { onNavigateToEngine(12) }
            )

            // Card 2: Biometric Consistency Mesh
            StatusCard(
                modifier = Modifier.weight(1f),
                title = "Character Lock",
                status = "512-Point Topology",
                metric = "100% Identity",
                metricColor = CinemaGold,
                icon = Icons.Default.Fingerprint,
                onClick = { onNavigateToEngine(6) }
            )

            // Card 3: 4K Render Engine
            StatusCard(
                modifier = Modifier.weight(1f),
                title = "Render Master",
                status = "AV1 10-bit HDR",
                metric = "$fps FPS",
                metricColor = NeonEmerald,
                icon = Icons.Default.HighQuality,
                onClick = { onNavigateToEngine(20) }
            )
        }
    }
}

@Composable
private fun StatusCard(
    modifier: Modifier = Modifier,
    title: String,
    status: String,
    metric: String,
    metricColor: Color,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = metricColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = metric,
                    color = metricColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = status,
                color = TextMuted,
                fontSize = 8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}



@Composable
private fun StudioQuickShortcutsRow(
    onNavigate: (AppScreen) -> Unit,
    onEngineNavigate: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "STUDIO WORKSPACES",
            color = TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShortcutChip(
                label = "AI Video Studio",
                icon = Icons.Default.MovieCreation,
                accentColor = NeonCyan,
                onClick = { onNavigate(AppScreen.VIDEO_STUDIO) }
            )
            ShortcutChip(
                label = "Real Video Engine",
                icon = Icons.Default.Videocam,
                accentColor = CinemaGold,
                onClick = { onNavigate(AppScreen.PHASE23_VIDEO_ENGINE) }
            )
            ShortcutChip(
                label = "Video & Asset Vault",
                icon = Icons.Default.PhotoLibrary,
                accentColor = NeonEmerald,
                onClick = { onNavigate(AppScreen.GENERATED_ASSETS_GALLERY) }
            )
            ShortcutChip(
                label = "Growth & Revenue",
                icon = Icons.Default.Campaign,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.MARKETING_REVENUE_CENTER) }
            )
            ShortcutChip(
                label = "Mayavi QA CEO",
                icon = Icons.Default.VerifiedUser,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.MAYAVI_TESTING_ECOSYSTEM) }
            )
            ShortcutChip(
                label = "Autonomous QA",
                icon = Icons.Default.Devices,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.AUTONOMOUS_QA_CENTER) }
            )
            ShortcutChip(
                label = "Zero-Cost Genius",
                icon = Icons.Default.Bolt,
                accentColor = NeonEmerald,
                onClick = { onNavigate(AppScreen.ZERO_COST_GENIUS) }
            )
            ShortcutChip(
                label = "Legal & Mayavi AI",
                icon = Icons.Default.Gavel,
                accentColor = CinemaGold,
                onClick = { onNavigate(AppScreen.LEGAL_MAYAVI_STUDIO) }
            )
            ShortcutChip(
                label = "Global Infra & Tech",
                icon = Icons.Default.Dns,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.GLOBAL_INFRA_CENTER) }
            )
            ShortcutChip(
                label = "Global Premiere & TV",
                icon = Icons.Default.Public,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.GLOBAL_PREMIERE_CENTER) }
            )
            ShortcutChip(
                label = "AI Company Brain",
                icon = Icons.Default.Hub,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.AI_COMPANY_BRAIN) }
            )
            ShortcutChip(
                label = "Finance CEO",
                icon = Icons.Default.AccountBalance,
                accentColor = NeonEmerald,
                onClick = { onNavigate(AppScreen.FINANCE_CEO_CENTER) }
            )
            ShortcutChip(
                label = "Free GPU & Grants",
                icon = Icons.Default.Memory,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.GPU_GRANTS_CENTER) }
            )
            ShortcutChip(
                label = "Serial TV Network",
                icon = Icons.Default.LiveTv,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.SERIAL_TV_NETWORK) }
            )
            ShortcutChip(
                label = "Supreme AI CEO",
                icon = Icons.Default.AutoAwesome,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.SUPREME_AI_CEO) }
            )
            ShortcutChip(
                label = "Empire OS",
                icon = Icons.Default.Public,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.EMPIRE_OS) }
            )
            ShortcutChip(
                label = "PaAbXstreem OTT",
                icon = Icons.Default.LiveTv,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.PAABXSTREEM_OTT) }
            )
            ShortcutChip(
                label = "MISS U TOO X (18+)",
                icon = Icons.Default.LiveTv,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.MISS_U_TOO_X_OTT) }
            )
            ShortcutChip(
                label = "Supreme Film Studio",
                icon = Icons.Default.MovieCreation,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.SUPREME_MOVIE_STUDIO) }
            )
            ShortcutChip(
                label = "Movie Transform M73",
                icon = Icons.Default.AutoFixHigh,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.MOVIE_TRANSFORMATION_STUDIO) }
            )
            ShortcutChip(
                label = "Samyam Super Brain",
                icon = Icons.Default.Psychology,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.SUPREME_SAMYAM_BRAIN) }
            )
            ShortcutChip(
                label = "Mayavi Intel AI",
                icon = Icons.Default.Public,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.MAYAVI_DIGITAL_INTELLIGENCE) }
            )
            ShortcutChip(
                label = "Mayavi Cinema AI",
                icon = Icons.Default.MovieCreation,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.MAYAVI_CINEMA_ECOSYSTEM) }
            )
            ShortcutChip(
                label = "Self-Evolving AI",
                icon = Icons.Default.Build,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.SELF_EVOLVING_INTELLIGENCE) }
            )
            ShortcutChip(
                label = "Real-World Ops",
                icon = Icons.Default.Hub,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.REAL_WORLD_OPERATIONS_CENTER) }
            )
            ShortcutChip(
                label = "AI CEO Command",
                icon = Icons.Default.AutoAwesome,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.AI_CEO_COMMAND_CENTER) }
            )
            ShortcutChip(
                label = "Global Partnerships",
                icon = Icons.Default.Public,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.GLOBAL_PARTNERSHIP_CENTER) }
            )
            ShortcutChip(
                label = "Project Gallery",
                icon = Icons.Default.PhotoLibrary,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.PROJECT_GALLERY) }
            )
            ShortcutChip(
                label = "Story-to-Movie Studio",
                icon = Icons.Default.Theaters,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.STORY_TO_MOVIE_STUDIO) }
            )
            ShortcutChip(
                label = "Voice & Lip-Sync Studio",
                icon = Icons.Default.RecordVoiceOver,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.VOICE_LIPSYNC_CONTROL_ROOM) }
            )
            ShortcutChip(
                label = "Music & Sound Studio",
                icon = Icons.Default.LibraryMusic,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.MUSIC_SOUND_STUDIO) }
            )
            ShortcutChip(
                label = "VFX Control Room",
                icon = Icons.Default.BlurOn,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.VFX_CONTROL_ROOM) }
            )
            ShortcutChip(
                label = "Post-Production Studio",
                icon = Icons.Default.MovieFilter,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.POST_PRODUCTION_STUDIO) }
            )
            ShortcutChip(
                label = "Master Control Hub",
                icon = Icons.Default.Hub,
                accentColor = NeonGold,
                onClick = { onNavigate(AppScreen.MASTER_CONTROL_ECOSYSTEM) }
            )
            ShortcutChip(
                label = "Visual Production Studio",
                icon = Icons.Default.MovieCreation,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.VISUAL_PRODUCTION_STUDIO) }
            )
            ShortcutChip(
                label = "Character DNA Hub",
                icon = Icons.Default.Fingerprint,
                accentColor = NeonEmerald,
                onClick = { onNavigate(AppScreen.CHARACTER_CONSISTENCY_HUB) }
            )
            ShortcutChip(
                label = "Engine Readiness",
                icon = Icons.Default.Verified,
                accentColor = NeonEmerald,
                onClick = { onNavigate(AppScreen.CINEMA_ENGINE_REGISTRY) }
            )
            ShortcutChip(
                label = "AI Director Control Center",
                icon = Icons.Default.AutoAwesome,
                accentColor = CinemaGold,
                onClick = { onNavigate(AppScreen.PRODUCTION_CONTROL_CENTER) }
            )
            ShortcutChip(
                label = "Creative Control Room 2.0",
                icon = Icons.Default.AutoFixHigh,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.CREATIVE_CONTROL_ROOM) }
            )
            ShortcutChip(
                label = "20-Engine Production Mgr",
                icon = Icons.Default.PrecisionManufacturing,
                accentColor = CinemaGold,
                onClick = { onNavigate(AppScreen.PRODUCTION_MANAGER) }
            )
            ShortcutChip(
                label = "20-Engine Diagnostics",
                icon = Icons.Default.Analytics,
                accentColor = NeonEmerald,
                onClick = { onNavigate(AppScreen.DIAGNOSTIC_REPORT) }
            )
            ShortcutChip(
                label = "Production Dashboard",
                icon = Icons.Default.Speed,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.PRODUCTION_DASHBOARD) }
            )
            ShortcutChip(
                label = "API Usage Telemetry",
                icon = Icons.Default.BarChart,
                accentColor = NeonEmerald,
                onClick = { onNavigate(AppScreen.API_DASHBOARD) }
            )
            ShortcutChip(
                label = "Engine Telemetry Charts",
                icon = Icons.Default.Timeline,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.ENGINE_TELEMETRY) }
            )
            ShortcutChip(
                label = "Export Presets (4K/1080p)",
                icon = Icons.Default.AspectRatio,
                accentColor = CinemaGold,
                onClick = { onNavigate(AppScreen.EXPORT_PRESETS) }
            )
            ShortcutChip(
                label = "Project Dashboard",
                icon = Icons.Default.FolderSpecial,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.PROJECT_DASHBOARD) }
            )
            ShortcutChip(
                label = "Script-to-Cinema AI",
                icon = Icons.Default.AutoStories,
                accentColor = CinemaGold,
                onClick = { onNavigate(AppScreen.SCRIPT_TO_CINEMA) }
            )
            ShortcutChip(
                label = "AI Color Grade",
                icon = Icons.Default.Palette,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.AI_COLOR_GRADE) }
            )
            ShortcutChip(
                label = "Profile & Credits",
                icon = Icons.Default.AccountCircle,
                accentColor = CinemaGold,
                onClick = { onNavigate(AppScreen.USER_DASHBOARD) }
            )
            ShortcutChip(
                label = "Subscriptions & Plans",
                icon = Icons.Default.Stars,
                accentColor = CyberCyan,
                onClick = { onNavigate(AppScreen.SUBSCRIPTION) }
            )
            ShortcutChip(
                label = "Admin Console",
                icon = Icons.Default.AdminPanelSettings,
                accentColor = NeonEmerald,
                onClick = { onNavigate(AppScreen.ADMIN_DASHBOARD) }
            )
            ShortcutChip(
                label = "About Studio & Version",
                icon = Icons.Default.Info,
                accentColor = KineRed,
                onClick = { onNavigate(AppScreen.ABOUT_APP) }
            )
            ShortcutChip(
                label = "Story Studio",
                icon = Icons.AutoMirrored.Filled.MenuBook,
                accentColor = CinemaGold,
                onClick = { onEngineNavigate(2) }
            )
            ShortcutChip(
                label = "Screenplay",
                icon = Icons.Default.Description,
                accentColor = NeonCyan,
                onClick = { onEngineNavigate(3) }
            )
            ShortcutChip(
                label = "Hindi Dialogue",
                icon = Icons.Default.Forum,
                accentColor = NeonEmerald,
                onClick = { onEngineNavigate(4) }
            )
            ShortcutChip(
                label = "Character DNA",
                icon = Icons.Default.Fingerprint,
                accentColor = RoyalPurple,
                onClick = { onEngineNavigate(5) }
            )
            ShortcutChip(
                label = "Storyboard",
                icon = Icons.Default.PhotoLibrary,
                accentColor = NeonEmerald,
                onClick = { onEngineNavigate(9) }
            )
            ShortcutChip(
                label = "Cinematography",
                icon = Icons.Default.Videocam,
                accentColor = AdyaNeonOrange,
                onClick = { onEngineNavigate(10) }
            )
            ShortcutChip(
                label = "AI Image Studio",
                icon = Icons.Default.Image,
                accentColor = CinemaGold,
                onClick = { onNavigate(AppScreen.IMAGE_STUDIO) }
            )
            ShortcutChip(
                label = "Scene Workspace",
                icon = Icons.Default.Theaters,
                accentColor = NeonEmerald,
                onClick = { onNavigate(AppScreen.SCENE_GENERATION_WORKSPACE) }
            )
            ShortcutChip(
                label = "Model Hub",
                icon = Icons.Default.Hub,
                accentColor = NeonCyan,
                onClick = { onNavigate(AppScreen.MODEL_SELECTION) }
            )
            ShortcutChip(
                label = "Job Queue",
                icon = Icons.Default.Schedule,
                accentColor = CrimsonRed,
                onClick = { onNavigate(AppScreen.GENERATION_QUEUE) }
            )
            ShortcutChip(
                label = "Film Editor",
                icon = Icons.Default.MovieFilter,
                accentColor = CinemaGold,
                onClick = { onNavigate(AppScreen.EDITOR) }
            )
            ShortcutChip(
                label = "Rendering Studio",
                icon = Icons.Default.HighQuality,
                accentColor = NeonCyan,
                onClick = { onEngineNavigate(20) }
            )
            ShortcutChip(
                label = "Voice Studio",
                icon = Icons.Default.Mic,
                accentColor = RoyalPurple,
                onClick = { onEngineNavigate(13) }
            )
            ShortcutChip(
                label = "Music & SFX",
                icon = Icons.Default.MusicNote,
                accentColor = NeonEmerald,
                onClick = { onEngineNavigate(15) }
            )
        }
    }
}

@Composable
private fun ShortcutChip(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                color = TextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * 2-Column Grid Card Component for 20 Engine Modules Navigation Grid.
 * Displays index, category, title, subtitle, and persisted Room/Firestore status.
 */
@Composable
private fun SupremeEngineGridCard(
    engine: EngineModule,
    persistedState: EngineProjectStateEntity?,
    onClick: () -> Unit
) {
    val engineIcon = getEngineIcon(engine.engineNumber)
    val accentColor = getEngineAccentColor(engine.category)

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("engine_grid_card_${engine.engineNumber}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Engine Number Badge with Accent Tint
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(accentColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d", engine.engineNumber),
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                // Persistence / Status Chip
                Surface(
                    color = if (persistedState?.isSyncedToFirestore == true) NeonEmerald.copy(alpha = 0.15f) else CinemaGold.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    val statusText = when {
                        persistedState?.isSyncedToFirestore == true -> "SYNCED"
                        persistedState != null && persistedState.executionCount > 0 -> "${persistedState.executionCount} RUNS"
                        else -> "ONLINE"
                    }
                    Text(
                        text = statusText,
                        color = if (persistedState?.isSyncedToFirestore == true) NeonEmerald else CinemaGold,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = engineIcon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = engine.title,
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = engine.subtitle,
                color = NeonCyan,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = engine.description,
                color = TextSecondary,
                fontSize = 8.sp,
                maxLines = 2,
                lineHeight = 11.sp,
                overflow = TextOverflow.Ellipsis
            )

            // Bottom Category Tag & Arrow
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(3.dp)
                ) {
                    Text(
                        text = engine.category,
                        color = TextMuted,
                        fontSize = 7.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }

                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open",
                    tint = accentColor,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

/**
 * Returns distinct Material icon for each of the 20 engines.
 */
private fun getEngineIcon(engineNumber: Int): ImageVector {
    return when (engineNumber) {
        1 -> Icons.Default.AutoAwesome
        2 -> Icons.AutoMirrored.Filled.MenuBook
        3 -> Icons.Default.Description
        4 -> Icons.Default.Forum
        5 -> Icons.Default.Fingerprint
        6 -> Icons.Default.Face
        7 -> Icons.Default.Public
        8 -> Icons.Default.Theaters
        9 -> Icons.Default.PhotoLibrary
        10 -> Icons.Default.Videocam
        11 -> Icons.Default.Image
        12 -> Icons.Default.MovieFilter
        13 -> Icons.Default.Mic
        14 -> Icons.Default.RecordVoiceOver
        15 -> Icons.Default.MusicNote
        16 -> Icons.AutoMirrored.Filled.VolumeUp
        17 -> Icons.Default.BlurOn
        18 -> Icons.Default.VerifiedUser
        19 -> Icons.Default.Tune
        20 -> Icons.Default.HighQuality
        else -> Icons.Default.AutoAwesome
    }
}

/**
 * Returns distinct accent color per category for high-contrast visual scanning.
 */
private fun getEngineAccentColor(category: String): Color {
    return when {
        category.contains("Direction", ignoreCase = true) -> CinemaGold
        category.contains("Writing", ignoreCase = true) -> NeonCyan
        category.contains("Character", ignoreCase = true) -> RoyalPurple
        category.contains("Cinematography", ignoreCase = true) || category.contains("Visual", ignoreCase = true) -> AdyaNeonOrange
        category.contains("Pre-Vis", ignoreCase = true) || category.contains("Art", ignoreCase = true) -> NeonEmerald
        category.contains("Audio", ignoreCase = true) || category.contains("Music", ignoreCase = true) -> NeonEmerald
        category.contains("Post", ignoreCase = true) || category.contains("Edit", ignoreCase = true) -> CinemaGold
        category.contains("Quality", ignoreCase = true) -> CyberCyan
        category.contains("Export", ignoreCase = true) -> NeonCyan
        else -> CinemaGold
    }
}
