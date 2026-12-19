package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ecosystem.CinemaEngineRegistry
import com.example.ecosystem.CinemaEngineRegistryEntry
import com.example.ecosystem.EngineImplementationStatus
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import java.util.Locale

fun implementationStatusColor(status: EngineImplementationStatus): Color = when (status) {
    EngineImplementationStatus.IMPLEMENTED -> NeonEmerald
    EngineImplementationStatus.PARTIALLY_IMPLEMENTED -> CyberCyan
    EngineImplementationStatus.API_NOT_CONFIGURED -> AdyaNeonOrange
    EngineImplementationStatus.UI_ONLY -> NeonGold
    EngineImplementationStatus.NOT_IMPLEMENTED -> TextSecondary
    EngineImplementationStatus.FAILED_TEST -> AdyaElectricRed
}

/**
 * Dedicated full-screen Phase 12 20-Engine Readiness Registry screen wired into Navigation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CinemaEngineRegistryScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshMasterControlEcosystem()
    }

    val liveEntries by viewModel.unified20Engines.collectAsState()
    val isBusy by viewModel.isPhase12Busy.collectAsState()
    val feedback by viewModel.phase12Feedback.collectAsState()

    val resolvedEntries = remember(liveEntries) {
        CinemaEngineRegistry.resolveWithLiveTelemetry(liveEntries)
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<EngineImplementationStatus?>(null) }
    var selectedPhase by remember { mutableStateOf<String?>(null) }

    val filtered = remember(resolvedEntries, searchQuery, selectedStatus, selectedPhase) {
        filterRegistryEntries(resolvedEntries, searchQuery, selectedStatus, selectedPhase)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("cinema_engine_registry_screen"),
        containerColor = StudioBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = StudioSurface,
                    titleContentColor = TextPrimary
                ),
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("registry_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Studio Dashboard",
                            tint = TextPrimary
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.cinema_engine_registry_title),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.cinema_engine_registry_subtitle),
                            color = NeonGold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = CyberCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier
                                .padding(end = 14.dp)
                                .size(22.dp)
                        )
                    } else {
                        IconButton(
                            onClick = { viewModel.refreshMasterControlEcosystem() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("registry_refresh_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh 20-Engine Registry",
                                tint = CyberCyan
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            feedback?.let { msg ->
                item {
                    Surface(
                        color = CyberCyan.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.5.dp, CyberCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("registry_feedback_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = msg,
                                color = TextPrimary,
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.clearPhase12Feedback() },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss Message",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                CinemaEngineReadinessSummaryCard(
                    entries = resolvedEntries,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                CinemaEngineRegistryFilterControls(
                    entries = resolvedEntries,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    selectedStatus = selectedStatus,
                    onStatusSelect = { selectedStatus = it },
                    selectedPhase = selectedPhase,
                    onPhaseSelect = { selectedPhase = it }
                )
            }

            if (filtered.isEmpty()) {
                item {
                    CinemaEngineEmptyFilterCard(
                        onResetFilters = {
                            searchQuery = ""
                            selectedStatus = null
                            selectedPhase = null
                        }
                    )
                }
            } else {
                items(filtered, key = { it.engineNumber }) { entry ->
                    CinemaEngineRegistryItemCard(
                        entry = entry,
                        onExecutePing = { viewModel.executeEngineTaskFromMasterControl(it) },
                        onOpenEngineWorkspace = { viewModel.navigateTo(it) }
                    )
                }
            }
        }
    }
}

/**
 * Reusable embedded panel component for Master Control Hub or custom dashboards.
 */
@Composable
fun CinemaEngineRegistryPanel(
    entries: List<CinemaEngineRegistryEntry>,
    onExecutePing: ((Int) -> Unit)? = null,
    onOpenEngineWorkspace: (AppScreen) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<EngineImplementationStatus?>(null) }
    var selectedPhase by remember { mutableStateOf<String?>(null) }

    val filtered = remember(entries, searchQuery, selectedStatus, selectedPhase) {
        filterRegistryEntries(entries, searchQuery, selectedStatus, selectedPhase)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cinema_engine_registry_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CinemaEngineReadinessSummaryCard(entries = entries)

        CinemaEngineRegistryFilterControls(
            entries = entries,
            searchQuery = searchQuery,
            onSearchChange = { searchQuery = it },
            selectedStatus = selectedStatus,
            onStatusSelect = { selectedStatus = it },
            selectedPhase = selectedPhase,
            onPhaseSelect = { selectedPhase = it }
        )

        if (filtered.isEmpty()) {
            CinemaEngineEmptyFilterCard(
                onResetFilters = {
                    searchQuery = ""
                    selectedStatus = null
                    selectedPhase = null
                }
            )
        } else {
            filtered.forEach { entry ->
                CinemaEngineRegistryItemCard(
                    entry = entry,
                    onExecutePing = onExecutePing,
                    onOpenEngineWorkspace = onOpenEngineWorkspace
                )
            }
        }
    }
}

@Composable
fun CinemaEngineReadinessSummaryCard(
    entries: List<CinemaEngineRegistryEntry>,
    modifier: Modifier = Modifier
) {
    val readinessPercent = remember(entries) { CinemaEngineRegistry.computeReadinessPercent(entries) }
    val counts = remember(entries) { CinemaEngineRegistry.statusCounts(entries) }
    val implementedCount = counts[EngineImplementationStatus.IMPLEMENTED] ?: 0
    val partialCount = counts[EngineImplementationStatus.PARTIALLY_IMPLEMENTED] ?: 0
    val apiMissingCount = counts[EngineImplementationStatus.API_NOT_CONFIGURED] ?: 0
    val blockedOrFailed = (counts[EngineImplementationStatus.FAILED_TEST] ?: 0) +
        (counts[EngineImplementationStatus.NOT_IMPLEMENTED] ?: 0) +
        (counts[EngineImplementationStatus.UI_ONLY] ?: 0)

    val animatedSweep by animateFloatAsState(
        targetValue = (readinessPercent / 100f).coerceIn(0f, 1f) * 360f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "readiness_arc"
    )

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(listOf(NeonGold.copy(alpha = 0.65f), CyberCyan.copy(alpha = 0.45f)))
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cinema_registry_summary_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ObsidianBlack,
                            CharcoalElevated.copy(alpha = 0.65f)
                        )
                    )
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(84.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 8.dp.toPx()
                    drawArc(
                        color = CharcoalBorder,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(NeonGold, CyberCyan, NeonEmerald, NeonGold)),
                        startAngle = -90f,
                        sweepAngle = animatedSweep,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$readinessPercent%",
                        color = NeonGold,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.testTag("cinema_registry_readiness_pct")
                    )
                    Text(
                        text = "READY",
                        color = TextSecondary,
                        fontSize = 8.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "PHASE 12 • 20-ENGINE SYSTEM READINESS",
                    color = NeonGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = "${entries.size} Cinematic Engines mapped cleanly from Pre-Production to 4K Mastering.",
                    color = TextSecondary,
                    fontSize = 10.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReadinessStatPill("Implemented", implementedCount, NeonEmerald, Modifier.weight(1f))
                    ReadinessStatPill("Partial", partialCount, CyberCyan, Modifier.weight(1f))
                    ReadinessStatPill("No API", apiMissingCount, AdyaNeonOrange, Modifier.weight(1f))
                    if (blockedOrFailed > 0) {
                        ReadinessStatPill("Alert", blockedOrFailed, AdyaElectricRed, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadinessStatPill(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                color = accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CinemaEngineRegistryFilterControls(
    entries: List<CinemaEngineRegistryEntry>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedStatus: EngineImplementationStatus?,
    onStatusSelect: (EngineImplementationStatus?) -> Unit,
    selectedPhase: String?,
    onPhaseSelect: (String?) -> Unit
) {
    val phases = remember(entries) { entries.map { it.pipelinePhase }.distinct() }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "Search Engines", tint = CyberCyan)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear Search", tint = TextSecondary)
                    }
                }
            },
            label = { Text("Search 20 Cinema Engines (name, category, #)", fontSize = 11.sp) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cinema_registry_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedStatus == null,
                onClick = { onStatusSelect(null) },
                label = { Text("All (${entries.size})", fontSize = 10.sp) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("cinema_registry_filter_all")
            )
            EngineImplementationStatus.entries.forEach { st ->
                val count = entries.count { it.status == st }
                val tag = "cinema_registry_filter_${st.name.lowercase(Locale.ROOT)}"
                FilterChip(
                    selected = selectedStatus == st,
                    onClick = { onStatusSelect(if (selectedStatus == st) null else st) },
                    label = { Text("${st.displayLabel} ($count)", fontSize = 10.sp) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag(tag)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedPhase == null,
                onClick = { onPhaseSelect(null) },
                label = { Text("All Phases", fontSize = 10.sp) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            )
            phases.forEach { phase ->
                FilterChip(
                    selected = selectedPhase == phase,
                    onClick = { onPhaseSelect(if (selectedPhase == phase) null else phase) },
                    label = { Text(phase, fontSize = 10.sp) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }
    }
}

@Composable
fun CinemaEngineRegistryItemCard(
    entry: CinemaEngineRegistryEntry,
    onExecutePing: ((Int) -> Unit)?,
    onOpenEngineWorkspace: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable(entry.engineNumber) { mutableStateOf(false) }
    val statusColor = implementationStatusColor(entry.status)
    val descriptor = entry.descriptor

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (entry.status == EngineImplementationStatus.FAILED_TEST) {
                AdyaElectricRed.copy(alpha = 0.75f)
            } else {
                StudioCardBorder
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cinema_registry_card_${entry.engineNumber}")
    ) {
        Column(
            modifier = Modifier
                .clickable { expanded = !expanded }
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = statusColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, statusColor.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d", entry.engineNumber),
                        color = statusColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.name,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${entry.pipelinePhase} • ${entry.category}",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }

                Surface(
                    color = statusColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(0.5.dp, statusColor.copy(alpha = 0.75f))
                ) {
                    Text(
                        text = entry.status.displayLabel,
                        color = statusColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("cinema_registry_status_${entry.engineNumber}")
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse details" else "Expand details",
                    tint = TextSecondary
                )
            }

            Text(
                text = entry.configurationDetail,
                color = CyberCyan,
                fontSize = 10.sp
            )

            entry.errorDetails?.let { err ->
                Surface(
                    color = AdyaElectricRed.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Runtime / Readiness Note: $err",
                        color = AdyaElectricRed,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("cinema_registry_details_${entry.engineNumber}"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = CharcoalMutedBorder)

                    Text(
                        text = descriptor.readinessSummary,
                        color = TextPrimary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Provider: ${entry.providerDependency}",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "UI: ${descriptor.uiModule} | Backend: ${descriptor.backendModule}",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "Storage: ${descriptor.persistenceLayer} | Exec: ${entry.lastExecutionStatus} (${entry.lastTaskExecuted ?: "Idle"})",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )

                    if (descriptor.implementedCapabilities.isNotEmpty()) {
                        Text(
                            text = "Ready Capabilities:",
                            color = NeonEmerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        descriptor.implementedCapabilities.forEach { cap ->
                            Text(
                                text = "• $cap",
                                color = TextPrimary,
                                fontSize = 10.sp
                            )
                        }
                    }

                    if (entry.missingOrBlockedCapabilities.isNotEmpty()) {
                        Text(
                            text = "Unconfigured / Planned Gaps:",
                            color = AdyaNeonOrange,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        entry.missingOrBlockedCapabilities.forEach { gap ->
                            Text(
                                text = "• $gap",
                                color = AdyaNeonOrange,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onExecutePing != null) {
                            OutlinedButton(
                                onClick = { onExecutePing(entry.engineNumber) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("cinema_registry_ping_${entry.engineNumber}")
                            ) {
                                Text("Test Ping", color = NeonGold, fontSize = 11.sp)
                            }
                        }
                        Button(
                            onClick = { onOpenEngineWorkspace(entry.targetScreen) },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("cinema_registry_open_${entry.engineNumber}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Open Studio Workspace",
                                tint = CyberCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Studio", color = CyberCyan, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaEngineEmptyFilterCard(
    onResetFilters: () -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth().testTag("cinema_registry_empty_state")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SearchOff,
                contentDescription = "No Matching Engines",
                tint = TextSecondary,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = "No Cinema Engines match your current filter.",
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Clear the status chip or search term to inspect all 20 Phase 12 engines.",
                color = TextSecondary,
                fontSize = 10.sp
            )
            OutlinedButton(
                onClick = onResetFilters,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Reset Filters", color = CyberCyan, fontSize = 11.sp)
            }
        }
    }
}

private fun filterRegistryEntries(
    entries: List<CinemaEngineRegistryEntry>,
    query: String,
    status: EngineImplementationStatus?,
    phase: String?
): List<CinemaEngineRegistryEntry> {
    val cleanQuery = query.trim()
    return entries.filter { item ->
        val matchesStatus = status == null || item.status == status
        val matchesPhase = phase == null || item.pipelinePhase.equals(phase, ignoreCase = true)
        val matchesQuery = cleanQuery.isBlank() ||
            item.name.contains(cleanQuery, ignoreCase = true) ||
            item.category.contains(cleanQuery, ignoreCase = true) ||
            item.pipelinePhase.contains(cleanQuery, ignoreCase = true) ||
            item.engineNumber.toString() == cleanQuery
        matchesStatus && matchesPhase && matchesQuery
    }
}
