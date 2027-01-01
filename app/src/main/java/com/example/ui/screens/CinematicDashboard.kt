package com.example.ui.screens

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engines.CinemaEngine
import com.example.engines.EngineProviderStatus
import com.example.engines.EngineState
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.navigation.SupremeCinemaEngineDestination
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.AdyaNeonOrange
import com.example.ui.theme.AdyaQuantumPurple
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import androidx.compose.foundation.layout.defaultMinSize

/**
 * High-level production phases grouping the 20 Supreme Cinema Engines in [CinematicDashboard].
 */
enum class EnginePhaseFilter(val label: String) {
    ALL("All 20"),
    PRE_PRODUCTION("Pre-Production"),
    PRODUCTION("Visual & Motion"),
    AUDIO_VOICE("Audio & Voice"),
    POST_MASTERING("Post & Master");

    companion object {
        fun forEngineNumber(engineNumber: Int): EnginePhaseFilter = when (engineNumber) {
            in 1..7 -> PRE_PRODUCTION
            in 8..12 -> PRODUCTION
            in 13..16 -> AUDIO_VOICE
            else -> POST_MASTERING
        }
    }
}

/**
 * Honest runtime readiness badge state displayed on each card in [CinematicDashboard].
 */
enum class EngineCardReadiness(val badgeLabel: String) {
    READY("READY"),
    LOCAL("LOCAL"),
    API_NOT_CONFIGURED("API REQ"),
    ACTIVE("ACTIVE")
}

/**
 * Real-time connectivity status displayed via a visual indicator dot on each engine card.
 */
enum class EngineConnectivityStatus(val label: String) {
    ONLINE("Online"),
    OFFLINE("Offline")
}

/**
 * Quick studio workflow actions surfaced directly in the [CinematicDashboard] hero bar.
 */
enum class CinematicDashboardQuickAction {
    ONE_CLICK_MOVIE,
    DRAMA_MAKER,
    TEMPLATE_GALLERY,
    PROJECT_GALLERY,
    ENGINE_TELEMETRY,
    API_VAULT
}

/**
 * Immutable UI model representing one of the 20 production engines on [CinematicDashboard].
 */
data class CinematicEngineCardItem(
    val engineNumber: Int,
    val title: String,
    val subtitle: String,
    val category: String,
    val phase: EnginePhaseFilter,
    val icon: ImageVector,
    val readiness: EngineCardReadiness,
    val connectivity: EngineConnectivityStatus,
    val accentColor: Color,
    val isFavorite: Boolean = false
)

/**
 * Observes live Android device network connectivity via [ConnectivityManager.NetworkCallback].
 */
@Composable
private fun rememberDeviceNetworkOnline(): Boolean {
    val context = LocalContext.current
    var isOnline by remember { mutableStateOf(queryNetworkOnline(context)) }

    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            onDispose { }
        } else {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    isOnline = true
                }

                override fun onLost(network: Network) {
                    isOnline = queryNetworkOnline(context)
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    isOnline = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                }
            }
            val registered = try {
                cm.registerDefaultNetworkCallback(callback)
                true
            } catch (_: Throwable) {
                false
            }
            onDispose {
                if (registered) {
                    try {
                        cm.unregisterNetworkCallback(callback)
                    } catch (_: Throwable) {
                        // Ignore already-unregistered callback on teardown
                    }
                }
            }
        }
    }
    return isOnline
}

private fun queryNetworkOnline(context: Context): Boolean {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Throwable) {
        false
    }
}

/**
 * CinematicDashboard
 *
 * Main hub screen for BIKASH AI STUDIO providing card-based grid access to all 20 production
 * engines with adaptive column layouts, phase filters, live search, real-time online/offline
 * connectivity indicator dots, honest backend readiness telemetry, and spring micro-animations.
 */
@Composable
fun CinematicDashboard(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val projectMetadata by viewModel.projectMetadata.collectAsState()
    val engineStatesMap by viewModel.engineController.registry.engineStatesFlow.collectAsState()
    val isOfflineMode by viewModel.isOfflineMode.collectAsState()
    val starredEngines by viewModel.starredEngines.collectAsState()
    val deviceNetworkOnline = rememberDeviceNetworkOnline()
    val effectiveNetworkOnline = deviceNetworkOnline && !isOfflineMode

    val engineItems = remember(engineStatesMap, effectiveNetworkOnline, starredEngines) {
        buildCinematicEngineCardItems(
            resolveEngine = { number -> viewModel.engineController.getEngine(number) },
            statesByNumber = engineStatesMap,
            isNetworkOnline = effectiveNetworkOnline,
            starredEngineNumbers = starredEngines
        )
    }

    val readyCount = remember(engineItems) {
        engineItems.count { it.readiness == EngineCardReadiness.READY || it.readiness == EngineCardReadiness.ACTIVE }
    }
    val localCount = remember(engineItems) {
        engineItems.count { it.readiness == EngineCardReadiness.LOCAL }
    }
    val apiRequiredCount = remember(engineItems) {
        engineItems.count { it.readiness == EngineCardReadiness.API_NOT_CONFIGURED }
    }

    CinematicDashboardContent(
        items = engineItems,
        activeProjectTitle = projectMetadata.projectTitle.ifBlank { "Untitled Cinema Feature" },
        activeProjectGenre = projectMetadata.genreTags.firstOrNull()?.ifBlank { "Sci-Fi Thriller" }
            ?: "Sci-Fi Thriller",
        readyCount = readyCount,
        localCount = localCount,
        apiRequiredCount = apiRequiredCount,
        onEngineClick = { engineNumber ->
            viewModel.navigateToEngine(engineNumber)
        },
        onToggleFavorite = { engineNumber ->
            viewModel.toggleFavoriteEngine(engineNumber)
        },
        onQuickAction = { action ->
            when (action) {
                CinematicDashboardQuickAction.ONE_CLICK_MOVIE ->
                    viewModel.navigateTo(AppScreen.ONE_CLICK_STUDIO)
                CinematicDashboardQuickAction.DRAMA_MAKER ->
                    viewModel.navigateTo(AppScreen.DRAMA_MAKER_STUDIO)
                CinematicDashboardQuickAction.TEMPLATE_GALLERY ->
                    viewModel.navigateTo(AppScreen.TEMPLATE_GALLERY)
                CinematicDashboardQuickAction.PROJECT_GALLERY ->
                    viewModel.navigateTo(AppScreen.PROJECT_GALLERY)
                CinematicDashboardQuickAction.ENGINE_TELEMETRY ->
                    viewModel.navigateTo(AppScreen.ENGINE_TELEMETRY)
                CinematicDashboardQuickAction.API_VAULT ->
                    viewModel.navigateTo(AppScreen.API_DASHBOARD)
            }
        },
        modifier = modifier
    )
}

/**
 * Stateless, testable UI implementation of [CinematicDashboard].
 */
@Composable
fun CinematicDashboardContent(
    items: List<CinematicEngineCardItem>,
    activeProjectTitle: String,
    activeProjectGenre: String,
    readyCount: Int,
    localCount: Int,
    apiRequiredCount: Int,
    onEngineClick: (Int) -> Unit,
    onQuickAction: (CinematicDashboardQuickAction) -> Unit,
    onToggleFavorite: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedPhase by rememberSaveable { mutableStateOf(EnginePhaseFilter.ALL) }
    var showStarredOnly by rememberSaveable { mutableStateOf(false) }
    var cardsRevealed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        cardsRevealed = true
    }

    val starredCount = remember(items) {
        items.count { it.isFavorite }
    }

    val filteredItems = remember(items, searchQuery, selectedPhase, showStarredOnly) {
        val query = searchQuery.trim()
        items.filter { item ->
            val matchesStarred = !showStarredOnly || item.isFavorite
            val matchesPhase = selectedPhase == EnginePhaseFilter.ALL || item.phase == selectedPhase
            val matchesQuery = query.isEmpty() ||
                item.title.contains(query, ignoreCase = true) ||
                item.subtitle.contains(query, ignoreCase = true) ||
                item.category.contains(query, ignoreCase = true) ||
                item.connectivity.label.contains(query, ignoreCase = true) ||
                item.engineNumber.toString() == query.removePrefix("#") ||
                "%02d".format(item.engineNumber) == query.removePrefix("#")
            matchesStarred && matchesPhase && matchesQuery
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .drawBehind {
                // Subtle anamorphic gold + cyan soundstage atmospheric glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonGold.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.85f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CyberCyan.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.65f),
                        radius = size.maxDimension * 0.50f
                    ),
                    radius = size.maxDimension * 0.50f,
                    center = Offset(size.width * 0.12f, size.height * 0.65f)
                )
            }
            .testTag("cinematic_dashboard_screen")
    ) {
        val gridColumns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1120.dp)
            ) {
                // Pinned Top Search Bar — immediately visible & always accessible at top of dashboard
                CinematicTopSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    matchedCount = filteredItems.size,
                    totalCount = items.size
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("cinematic_dashboard_grid"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 10.dp,
                        bottom = 28.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Editorial Hero Soundstage Card (hidden while actively searching or viewing starred-only so results surface immediately)
                    if (searchQuery.isBlank() && !showStarredOnly) {
                        item(
                            key = "hero_banner",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            val onlineCount = remember(items) {
                                items.count { it.connectivity == EngineConnectivityStatus.ONLINE }
                            }
                            val offlineCount = items.size - onlineCount
                            CinematicHeroHeader(
                                activeProjectTitle = activeProjectTitle,
                                activeProjectGenre = activeProjectGenre,
                                totalEngines = items.size,
                                onlineCount = onlineCount,
                                offlineCount = offlineCount,
                                readyCount = readyCount,
                                localCount = localCount,
                                apiRequiredCount = apiRequiredCount,
                                onQuickAction = onQuickAction
                            )
                        }
                    }

                    // 2. Starred + Phase Filter Chips + Animated Match Count
                    item(
                        key = "phase_filters",
                        span = { GridItemSpan(maxLineSpan) }
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            PhaseFilterChipRow(
                                items = items,
                                selectedPhase = selectedPhase,
                                showStarredOnly = showStarredOnly,
                                starredCount = starredCount,
                                onToggleStarredOnly = { showStarredOnly = !showStarredOnly },
                                onPhaseSelected = { selectedPhase = it }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AnimatedContent(
                                    targetState = if (showStarredOnly) {
                                        "${filteredItems.size} Starred Engines"
                                    } else {
                                        "${filteredItems.size} of ${items.size} Production Engines"
                                    },
                                    transitionSpec = {
                                        fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                                    },
                                    label = "engine_count_label"
                                ) { countLabel ->
                                    Text(
                                        text = countLabel.uppercase(),
                                        color = colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                }

                                Text(
                                    text = if (showStarredOnly) {
                                        "${stringResource(R.string.cinematic_dashboard_filter_starred)} • ${selectedPhase.label}"
                                    } else {
                                        selectedPhase.label
                                    },
                                    color = colorScheme.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // 3. Empty Filter State or 20 Production Engine Cards
                    if (filteredItems.isEmpty()) {
                        item(
                            key = "empty_engines_state",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            EmptyEngineSearchState(
                                isStarredEmpty = showStarredOnly && starredCount == 0 && searchQuery.isBlank(),
                                onResetFilters = {
                                    searchQuery = ""
                                    selectedPhase = EnginePhaseFilter.ALL
                                    showStarredOnly = false
                                }
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = filteredItems,
                            key = { _, item -> item.engineNumber }
                        ) { index, engine ->
                            val staggerDelayMs = (index % 8) * 28
                            AnimatedVisibility(
                                visible = cardsRevealed,
                                enter = fadeIn(
                                    animationSpec = tween(
                                        durationMillis = 240,
                                        delayMillis = staggerDelayMs,
                                        easing = FastOutSlowInEasing
                                    )
                                ) + scaleIn(
                                    initialScale = 0.94f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) + slideInVertically(
                                    initialOffsetY = { it / 5 },
                                    animationSpec = tween(
                                        durationMillis = 240,
                                        delayMillis = staggerDelayMs,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            ) {
                                CinematicEngineGridCard(
                                    item = engine,
                                    onClick = { onEngineClick(engine.engineNumber) },
                                    onToggleFavorite = { onToggleFavorite(engine.engineNumber) }
                                )
                            }
                        }
                    }
            }
            }
        }
    }
}

/**
 * Pinned top search bar for [CinematicDashboard], giving immediate one-tap filtering across
 * all 20 production engines by title, role, category, engine number (`#01`–`#20`), or
 * connectivity (`online` / `offline`).
 */
@Composable
private fun CinematicTopSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    matchedCount: Int,
    totalCount: Int
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.background.copy(alpha = 0.96f),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cinematic_dashboard_top_search_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {}),
                placeholder = {
                    Text(
                        text = stringResource(R.string.cinematic_dashboard_search_placeholder),
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = colorScheme.primary
                    )
                },
                trailingIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        if (query.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colorScheme.primary.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "$matchedCount/$totalCount",
                                    color = colorScheme.primary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("cinematic_dashboard_clear_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.cinematic_dashboard_clear_search_desc),
                                    tint = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colorScheme.primary,
                    unfocusedBorderColor = colorScheme.outline,
                    focusedContainerColor = colorScheme.surface,
                    unfocusedContainerColor = colorScheme.surface,
                    focusedTextColor = colorScheme.onSurface,
                    unfocusedTextColor = colorScheme.onSurface,
                    cursorColor = colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("cinematic_dashboard_search_input")
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colorScheme.outlineVariant)
            )
        }
    }
}

@Composable
private fun CinematicHeroHeader(
    activeProjectTitle: String,
    activeProjectGenre: String,
    totalEngines: Int,
    onlineCount: Int,
    offlineCount: Int,
    readyCount: Int,
    localCount: Int,
    apiRequiredCount: Int,
    onQuickAction: (CinematicDashboardQuickAction) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val pulseTransition = rememberInfiniteTransition(label = "hero_live_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    colorScheme.primary.copy(alpha = 0.55f),
                    colorScheme.outline,
                    CyberCyan.copy(alpha = 0.35f)
                )
            )
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cinematic_dashboard_hero_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 16:9 Art Backdrop with Editorial Gradient Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_cinematic_dashboard_hero),
                    contentDescription = stringResource(R.string.cinematic_dashboard_hero_desc),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    colorScheme.background.copy(alpha = 0.94f),
                                    colorScheme.background.copy(alpha = 0.72f),
                                    colorScheme.background.copy(alpha = 0.28f)
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    colorScheme.surface.copy(alpha = 0.96f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Row: Kicker + Live Active Project Chip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colorScheme.primary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.5f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(NeonEmerald.copy(alpha = pulseAlpha))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.cinematic_dashboard_kicker),
                                    color = colorScheme.primary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.2.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colorScheme.background.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, colorScheme.outline),
                            modifier = Modifier.testTag("cinematic_hero_connectivity_summary")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (onlineCount > 0) NeonEmerald else AdyaElectricRed)
                                )
                                Text(
                                    text = "$onlineCount/$totalEngines ON • $offlineCount OFF",
                                    color = colorScheme.onSurface,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Bottom Title & Active Film Slate
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.cinematic_dashboard_title),
                            color = colorScheme.onSurface,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$activeProjectTitle  •  $activeProjectGenre",
                            color = colorScheme.primary.copy(alpha = 0.92f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.cinematic_dashboard_subtitle),
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Honest Readiness Telemetry Strip + Quick Studio Launchers
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroMetricPill(
                        label = "READY",
                        value = readyCount.toString(),
                        accent = NeonEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricPill(
                        label = "LOCAL",
                        value = localCount.toString(),
                        accent = CyberCyan,
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricPill(
                        label = "API REQ",
                        value = apiRequiredCount.toString(),
                        accent = NeonAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickStudioActionChip(
                        label = stringResource(R.string.cinematic_dashboard_quick_one_click),
                        icon = Icons.Default.AutoAwesome,
                        accent = colorScheme.primary,
                        testTag = "cinematic_quick_one_click_btn",
                        onClick = { onQuickAction(CinematicDashboardQuickAction.ONE_CLICK_MOVIE) }
                    )
                    QuickStudioActionChip(
                        label = stringResource(R.string.cinematic_dashboard_quick_drama_maker),
                        icon = Icons.Default.TheaterComedy,
                        accent = AdyaElectricRed,
                        testTag = "cinematic_quick_drama_maker_btn",
                        onClick = { onQuickAction(CinematicDashboardQuickAction.DRAMA_MAKER) }
                    )
                    QuickStudioActionChip(
                        label = stringResource(R.string.cinematic_dashboard_quick_templates),
                        icon = Icons.Default.DashboardCustomize,
                        accent = NeonGold,
                        testTag = "cinematic_quick_templates_btn",
                        onClick = { onQuickAction(CinematicDashboardQuickAction.TEMPLATE_GALLERY) }
                    )
                    QuickStudioActionChip(
                        label = stringResource(R.string.cinematic_dashboard_quick_gallery),
                        icon = Icons.Default.VideoLibrary,
                        accent = CyberCyan,
                        testTag = "cinematic_quick_gallery_btn",
                        onClick = { onQuickAction(CinematicDashboardQuickAction.PROJECT_GALLERY) }
                    )
                    QuickStudioActionChip(
                        label = stringResource(R.string.cinematic_dashboard_quick_telemetry),
                        icon = Icons.Default.Speed,
                        accent = NeonEmerald,
                        testTag = "cinematic_quick_telemetry_btn",
                        onClick = { onQuickAction(CinematicDashboardQuickAction.ENGINE_TELEMETRY) }
                    )
                    QuickStudioActionChip(
                        label = stringResource(R.string.cinematic_dashboard_quick_api),
                        icon = Icons.Default.Key,
                        accent = NeonAmber,
                        testTag = "cinematic_quick_api_btn",
                        onClick = { onQuickAction(CinematicDashboardQuickAction.API_VAULT) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
            Text(
                text = value,
                color = accent,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun QuickStudioActionChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PhaseFilterChipRow(
    items: List<CinematicEngineCardItem>,
    selectedPhase: EnginePhaseFilter,
    showStarredOnly: Boolean,
    starredCount: Int,
    onToggleStarredOnly: () -> Unit,
    onPhaseSelected: (EnginePhaseFilter) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Dedicated Starred / Favorite Engines filter chip
        FilterChip(
            selected = showStarredOnly,
            onClick = onToggleStarredOnly,
            leadingIcon = {
                Icon(
                    imageVector = if (showStarredOnly) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = null,
                    tint = if (showStarredOnly) NeonGold else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = {
                Text(
                    text = "${stringResource(R.string.cinematic_dashboard_filter_starred)} ($starredCount)",
                    fontSize = 12.sp,
                    fontWeight = if (showStarredOnly) FontWeight.Bold else FontWeight.Medium
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                containerColor = colorScheme.surface,
                labelColor = colorScheme.onSurfaceVariant,
                selectedContainerColor = NeonGold.copy(alpha = 0.22f),
                selectedLabelColor = NeonGold
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = showStarredOnly,
                borderColor = if (starredCount > 0) NeonGold.copy(alpha = 0.45f) else colorScheme.outline,
                selectedBorderColor = NeonGold
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("cinematic_filter_starred_chip")
        )

        EnginePhaseFilter.entries.forEach { phase ->
            val isSelected = phase == selectedPhase
            val count = remember(items, phase) {
                if (phase == EnginePhaseFilter.ALL) items.size else items.count { it.phase == phase }
            }
            FilterChip(
                selected = isSelected,
                onClick = { onPhaseSelected(phase) },
                label = {
                    Text(
                        text = if (phase == EnginePhaseFilter.ALL) phase.label else "${phase.label} ($count)",
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colorScheme.surface,
                    labelColor = colorScheme.onSurfaceVariant,
                    selectedContainerColor = colorScheme.primary.copy(alpha = 0.2f),
                    selectedLabelColor = colorScheme.primary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = colorScheme.outline,
                    selectedBorderColor = colorScheme.primary
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("cinematic_phase_chip_${phase.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun CinematicEngineGridCard(
    item: CinematicEngineCardItem,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "card_press_scale"
    )
    val animatedBorderColor by animateColorAsState(
        targetValue = when {
            isPressed -> item.accentColor
            item.isFavorite -> NeonGold.copy(alpha = 0.55f)
            else -> colorScheme.outline
        },
        animationSpec = tween(durationMillis = 160),
        label = "card_border_color"
    )
    val starScale by animateFloatAsState(
        targetValue = if (item.isFavorite) 1.15f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "favorite_star_scale"
    )
    val starTint by animateColorAsState(
        targetValue = if (item.isFavorite) NeonGold else colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 180),
        label = "favorite_star_tint"
    )

    val readinessColor = when (item.readiness) {
        EngineCardReadiness.READY -> NeonEmerald
        EngineCardReadiness.ACTIVE -> CyberCyan
        EngineCardReadiness.LOCAL -> CyberCyan
        EngineCardReadiness.API_NOT_CONFIGURED -> NeonAmber
    }

    val engineCode = "#%02d".format(item.engineNumber)
    val connectivityLabel = stringResource(
        if (item.connectivity == EngineConnectivityStatus.ONLINE) {
            R.string.cinematic_dashboard_status_online
        } else {
            R.string.cinematic_dashboard_status_offline
        }
    )
    val favoriteToggleDesc = stringResource(
        if (item.isFavorite) {
            R.string.cinematic_dashboard_favorite_remove_desc
        } else {
            R.string.cinematic_dashboard_favorite_add_desc
        },
        item.engineNumber
    )
    val accessibilitySummary =
        "Engine $engineCode ${item.title}, ${item.subtitle}, connectivity $connectivityLabel, status ${item.readiness.badgeLabel}"

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, animatedBorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isPressed) 1.dp else 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(186.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = item.accentColor),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = accessibilitySummary }
            .testTag("cinematic_engine_card_${item.engineNumber}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    // Top-left subtle luminous accent sheen
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                item.accentColor.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.15f, size.height * 0.12f),
                            radius = size.width * 0.65f
                        ),
                        radius = size.width * 0.65f,
                        center = Offset(size.width * 0.15f, size.height * 0.12f)
                    )
                }
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: Icon Medallion + Engine Number + Real-Time Connectivity Dot + Readiness Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(item.accentColor.copy(alpha = 0.15f))
                        .border(
                            width = 1.dp,
                            color = item.accentColor.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp)
                        )
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = item.accentColor,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EngineConnectivityDot(
                            engineNumber = item.engineNumber,
                            status = item.connectivity
                        )
                        Text(
                            text = engineCode,
                            color = item.accentColor,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = readinessColor.copy(alpha = 0.14f),
                        border = BorderStroke(0.75.dp, readinessColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = item.readiness.badgeLabel,
                            color = readinessColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Middle: Title & Subtitle
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.title,
                    color = colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Footer: Category + Favorite Star Toggle + Launch Arrow
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.phase.label.uppercase(),
                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("cinematic_engine_favorite_btn_${item.engineNumber}")
                    ) {
                        Icon(
                            imageVector = if (item.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = favoriteToggleDesc,
                            tint = starTint,
                            modifier = Modifier
                                .size(19.dp)
                                .graphicsLayer {
                                    scaleX = starScale
                                    scaleY = starScale
                                }
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.cinematic_dashboard_open_engine),
                        tint = item.accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Real-time visual connectivity indicator dot showing whether a production engine is
 * currently Online (pulsing emerald halo + solid dot) or Offline (crisp red dot).
 */
@Composable
private fun EngineConnectivityDot(
    engineNumber: Int,
    status: EngineConnectivityStatus
) {
    val isOnline = status == EngineConnectivityStatus.ONLINE
    val dotColor by animateColorAsState(
        targetValue = if (isOnline) NeonEmerald else AdyaElectricRed,
        animationSpec = tween(durationMillis = 220),
        label = "connectivity_dot_color"
    )
    val pulseTransition = rememberInfiniteTransition(label = "engine_dot_pulse_$engineNumber")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )
    val haloAlpha by pulseTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_alpha"
    )

    val statusText = stringResource(
        if (isOnline) R.string.cinematic_dashboard_status_online else R.string.cinematic_dashboard_status_offline
    )
    val dotDescription = stringResource(
        R.string.cinematic_dashboard_connectivity_desc,
        engineNumber,
        statusText
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .semantics(mergeDescendants = true) {
                contentDescription = dotDescription
            }
            .testTag("cinematic_engine_connectivity_dot_$engineNumber")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(12.dp)
        ) {
            if (isOnline) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .graphicsLayer {
                            scaleX = haloScale
                            scaleY = haloScale
                            alpha = haloAlpha
                        }
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = statusText,
            color = dotColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun EmptyEngineSearchState(
    isStarredEmpty: Boolean,
    onResetFilters: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cinematic_dashboard_empty_state")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isStarredEmpty) Icons.Default.StarBorder else Icons.Default.MovieFilter,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = stringResource(
                    if (isStarredEmpty) {
                        R.string.cinematic_dashboard_empty_starred_title
                    } else {
                        R.string.cinematic_dashboard_empty_title
                    }
                ),
                color = colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(
                    if (isStarredEmpty) {
                        R.string.cinematic_dashboard_empty_starred_tip
                    } else {
                        R.string.cinematic_dashboard_empty_tip
                    }
                ),
                color = colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
            Button(
                onClick = onResetFilters,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("cinematic_dashboard_reset_filters_btn")
            ) {
                Text(
                    text = stringResource(R.string.cinematic_dashboard_reset_filters),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Builds the 20 [CinematicEngineCardItem] models using live provider/backend readiness from
 * [CinemaEngine] instances, live network connectivity, and persisted favorite engine selections.
 */
fun buildCinematicEngineCardItems(
    resolveEngine: (Int) -> Any?,
    statesByNumber: Map<Int, EngineState> = emptyMap(),
    isNetworkOnline: Boolean = true,
    starredEngineNumbers: Set<Int> = emptySet()
): List<CinematicEngineCardItem> {
    return SupremeCinemaEngineDestination.ALL_ENGINES.map { destination ->
        val phase = EnginePhaseFilter.forEngineNumber(destination.engineNumber)
        val accent = when (phase) {
            EnginePhaseFilter.PRE_PRODUCTION -> NeonGold
            EnginePhaseFilter.PRODUCTION -> CyberCyan
            EnginePhaseFilter.AUDIO_VOICE -> AdyaQuantumPurple
            EnginePhaseFilter.POST_MASTERING -> AdyaNeonOrange
            EnginePhaseFilter.ALL -> NeonGold
        }

        val engine = resolveEngine(destination.engineNumber)
        val liveState = statesByNumber[destination.engineNumber]
        val isHaltedOrErrored = liveState is EngineState.ERROR ||
            liveState is EngineState.Error ||
            liveState is EngineState.Stopped ||
            liveState is EngineState.ApiNotConfigured

        val providerStatus = (engine as? CinemaEngine)?.probeProviderReadiness()?.first

        val readiness = when {
            liveState is EngineState.RUNNING || liveState is EngineState.Running -> EngineCardReadiness.ACTIVE
            liveState is EngineState.ApiNotConfigured -> EngineCardReadiness.API_NOT_CONFIGURED
            providerStatus == EngineProviderStatus.READY -> EngineCardReadiness.READY
            providerStatus == EngineProviderStatus.LOCAL_FALLBACK -> EngineCardReadiness.LOCAL
            providerStatus == EngineProviderStatus.API_NOT_CONFIGURED -> EngineCardReadiness.API_NOT_CONFIGURED
            else -> EngineCardReadiness.LOCAL
        }

        val connectivity = when {
            isHaltedOrErrored -> EngineConnectivityStatus.OFFLINE
            engine is CinemaEngine -> {
                if (engine.binding.requiresCloudAccess) {
                    if (isNetworkOnline && providerStatus == EngineProviderStatus.READY) {
                        EngineConnectivityStatus.ONLINE
                    } else {
                        EngineConnectivityStatus.OFFLINE
                    }
                } else {
                    EngineConnectivityStatus.ONLINE
                }
            }
            else -> if (isNetworkOnline) EngineConnectivityStatus.ONLINE else EngineConnectivityStatus.OFFLINE
        }

        CinematicEngineCardItem(
            engineNumber = destination.engineNumber,
            title = destination.title,
            subtitle = destination.subtitle,
            category = destination.category,
            phase = phase,
            icon = destination.defaultIcon,
            readiness = readiness,
            connectivity = connectivity,
            accentColor = accent,
            isFavorite = starredEngineNumbers.contains(destination.engineNumber)
        )
    }
}
