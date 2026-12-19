package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ott40.OttCatalogSummaryItem
import com.example.ott40.PaAbXstreemCatalog
import com.example.ott40.PaAbXstreemOttViewModel
import com.example.ott40.Phase40OttUiState

private data class Phase40TabSpec(val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Phase40PaAbXstreemScreen(
    onBack: () -> Unit,
    onOpenStudioRoute: (String) -> Unit = {},
    injectedViewModel: PaAbXstreemOttViewModel? = null
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val vm: PaAbXstreemOttViewModel = injectedViewModel ?: viewModel(factory = PaAbXstreemOttViewModel.Factory(context))
    val state by vm.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val tabs = listOf(
        Phase40TabSpec("OTT Home", Icons.Default.LiveTv),
        Phase40TabSpec("AI Studios", Icons.Default.MovieCreation),
        Phase40TabSpec("Languages", Icons.Default.Public),
        Phase40TabSpec("Big Screen", Icons.Default.Tv),
        Phase40TabSpec("Revenue & Ads", Icons.Default.Campaign),
        Phase40TabSpec("Streaming Infra", Icons.Default.CloudQueue),
        Phase40TabSpec("OTT AI CEO", Icons.Default.Shield)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.phase40_paabxstreem_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.phase40_paabxstreem_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ott40_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back to studio dashboard"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isExpanded = maxWidth >= 840.dp
            if (isExpanded) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .testTag("ott40_tablet_nav_rail"),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        tabs.forEachIndexed { index, spec ->
                            NavigationRailItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = { Icon(spec.icon, contentDescription = spec.label) },
                                label = { Text(spec.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("ott40_rail_tab_$index")
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        OttTabRouter(
                            selectedTab = selectedTab,
                            state = state,
                            vm = vm,
                            onSwitchTab = { selectedTab = it },
                            onOpenStudioRoute = onOpenStudioRoute,
                            modifier = Modifier.widthIn(max = 980.dp).fillMaxSize()
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 12.dp,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.testTag("ott40_phone_tab_row")
                    ) {
                        tabs.forEachIndexed { index, spec ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(spec.label, maxLines = 1) },
                                icon = { Icon(spec.icon, contentDescription = spec.label) },
                                modifier = Modifier.testTag("ott40_tab_$index")
                            )
                        }
                    }
                    OttTabRouter(
                        selectedTab = selectedTab,
                        state = state,
                        vm = vm,
                        onSwitchTab = { selectedTab = it },
                        onOpenStudioRoute = onOpenStudioRoute,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun OttTabRouter(
    selectedTab: Int,
    state: Phase40OttUiState,
    vm: PaAbXstreemOttViewModel,
    onSwitchTab: (Int) -> Unit,
    onOpenStudioRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (selectedTab) {
        0 -> PaAbXstreemHomeTab(state, vm, onOpenBigScreen = { onSwitchTab(3) }, modifier = modifier)
        1 -> Phase40OttStudiosAndCalendarTab(state, vm, onOpenStudioRoute = onOpenStudioRoute, modifier = modifier)
        2 -> Phase40LanguagesAndRightsTab(state, vm, modifier = modifier)
        3 -> Phase40ReleaseAndBigScreenTab(state, vm, modifier = modifier)
        4 -> Phase40MonetizationAndMarketingTab(state, vm, modifier = modifier)
        5 -> Phase40StreamingInfraTab(
            state = state,
            modifier = modifier,
            onVerifyBackendStreaming = { vm.verifyBackendOttStreaming() }
        )
        else -> Phase40OttAiCeoOwnerTab(state, vm, onOpenStudioRoute = onOpenStudioRoute, modifier = modifier)
    }
}

@Composable
private fun PaAbXstreemHomeTab(
    state: Phase40OttUiState,
    vm: PaAbXstreemOttViewModel,
    onOpenBigScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryChips = listOf(
        "ALL", "HOLLYWOOD", "BOLLYWOOD", "REGIONAL", "ORIGINAL",
        "MICRO_DRAMA", "DAILY_SERIAL", "WEB_SERIES", "FEATURE_FILM"
    )
    val watchlistIds = state.watchlist.map { it.contentId }.toSet()
    val query = state.searchQuery.trim()
    val featured = state.movies.firstOrNull { it.isFeaturedBanner } ?: state.movies.firstOrNull()

    LazyColumn(
        modifier = modifier.testTag("ott40_home_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. PaAbXstreem Brand Hero Banner
        item {
            val heroGradient = Brush.linearGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    MaterialTheme.colorScheme.tertiaryContainer
                )
            )
            Surface(
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(heroGradient)
                    .testTag("ott40_featured_banner")
            ) {
                Column(
                    modifier = Modifier
                        .background(heroGradient)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PAABXSTREEM ORIGINAL",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "CATALOG PREVIEW • CDN PENDING",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = featured?.title ?: "PAABXSTREEM Global AI Entertainment Network",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = featured?.logline ?: PaAbXstreemCatalog.HONESTY_CHARTER,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (featured != null) {
                        Text(
                            text = "${featured.styleCategory} • ${featured.genre} • ${featured.durationMinutes}m • ${featured.ageRating} • ${featured.premiereStageLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Button(
                            onClick = {
                                if (featured != null) {
                                    vm.updateBigScreenPlaybackOptions(
                                        title = featured.title,
                                        audioLang = featured.primaryLanguageCode,
                                        subtitleLang = "en",
                                        quality = state.activeBigScreenQuality
                                    )
                                }
                                onOpenBigScreen()
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("ott40_hero_big_screen_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Open cinema preview")
                            Spacer(Modifier.width(6.dp))
                            Text("Preview Cinema Mode")
                        }
                        if (featured != null) {
                            val inList = watchlistIds.contains(featured.movieId)
                            OutlinedButton(
                                onClick = {
                                    vm.toggleWatchlist(
                                        featured.movieId,
                                        "MOVIE",
                                        featured.title,
                                        featured.primaryLanguageCode
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ott40_hero_watchlist_button")
                            ) {
                                Icon(
                                    if (inList) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "Toggle watchlist"
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (inList) "In Watchlist" else "Watchlist")
                            }
                        }
                    }
                }
            }
        }

        // 2. Honest Status Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth().testTag("ott40_status_banner")
            ) {
                Text(
                    text = state.statusBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // 3. Search & Discovery + Category/Language Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = vm::updateSearchQuery,
                    label = { Text("Search movies, micro dramas, daily serials, genres...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search catalog") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ott40_search_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categoryChips) { cat ->
                        FilterChip(
                            selected = state.selectedCategoryFilter == cat,
                            onClick = { vm.updateCategoryFilter(cat) },
                            label = { Text(cat.replace("_", " ")) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = state.selectedLanguageFilter == "ALL",
                            onClick = { vm.updateLanguageFilter("ALL") },
                            label = { Text("All 14+ Languages") }
                        )
                    }
                    items(PaAbXstreemCatalog.INITIAL_14_LANGUAGES) { lang ->
                        FilterChip(
                            selected = state.selectedLanguageFilter == lang.code,
                            onClick = { vm.updateLanguageFilter(lang.code) },
                            label = { Text("${lang.name} (${lang.nativeLabel})") }
                        )
                    }
                }
            }
        }

        // 4. Continue Watching
        if (state.viewingHistory.isNotEmpty()) {
            item {
                Text("Continue Watching", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.viewingHistory, key = { it.historyId }) { hist ->
                        Card(
                            modifier = Modifier.width(230.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(hist.contentTitle, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${hist.completionPercent}% • Audio: ${hist.selectedAudioLang} • Subs: ${hist.selectedSubtitleLang}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LinearProgressIndicator(
                                    progress = { hist.completionPercent / 100f },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Watchlist & New Episode Notifications
        if (state.watchlist.isNotEmpty()) {
            item {
                Text("My Watchlist & New Episode Alerts (${state.watchlist.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.watchlist, key = { it.watchlistId }) { wl ->
                        Card(
                            modifier = Modifier.width(220.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(wl.contentTitle, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${wl.contentType} • ${wl.languageCode.uppercase()} • Alerts: ${if (wl.notifyNewEpisodes) "ON" else "OFF"}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Personalized Recommendation Shelves
        items(state.recommendationShelves, key = { it.shelfId }) { shelf ->
            val filteredItems = shelf.items.filter { item ->
                val matchesQuery = query.isBlank() ||
                    item.title.contains(query, ignoreCase = true) ||
                    item.genre.contains(query, ignoreCase = true)
                val matchesCat = state.selectedCategoryFilter == "ALL" ||
                    item.styleCategory.equals(state.selectedCategoryFilter, ignoreCase = true) ||
                    item.formatLabel.equals(state.selectedCategoryFilter, ignoreCase = true)
                val matchesLang = state.selectedLanguageFilter == "ALL" ||
                    item.languageCode.equals(state.selectedLanguageFilter, ignoreCase = true)
                matchesQuery && matchesCat && matchesLang
            }
            if (filteredItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(shelf.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(shelf.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filteredItems, key = { "${shelf.shelfId}_${it.contentId}" }) { card ->
                            val hasVerifiedLocalMp4 = state.verifiedLocalMp4ByMovieId.containsKey(card.contentId)
                            OttPosterCard(
                                item = if (hasVerifiedLocalMp4) {
                                    card.copy(statusBadge = "EXOPLAYER MP4 READY")
                                } else {
                                    card
                                },
                                inWatchlist = watchlistIds.contains(card.contentId),
                                onToggleWatchlist = {
                                    vm.toggleWatchlist(card.contentId, card.contentType, card.title, card.languageCode)
                                },
                                onPreview = {
                                    vm.updateBigScreenPlaybackOptions(
                                        title = card.title,
                                        audioLang = card.languageCode,
                                        subtitleLang = "en",
                                        quality = state.activeBigScreenQuality,
                                        contentId = card.contentId
                                    )
                                    onOpenBigScreen()
                                }
                            )
                        }
                    }
                }
            }
        }

        // 7. Privacy-Conscious Recommendation Controls & User Data Deletion
        item {
            val gov = state.governance
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth().testTag("ott40_privacy_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Privacy-Conscious Recommendations & User Data Control", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Opt-in Local Viewing Analytics Consent", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = gov?.privacyAnalyticsConsentGranted == true,
                            onCheckedChange = { vm.setPrivacyConsent(it, gov?.personalizedRecsEnabled ?: true) },
                            modifier = Modifier.testTag("ott40_analytics_consent_switch")
                        )
                    }
                    OutlinedButton(
                        onClick = { vm.deletePersonalData() },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ott40_delete_personal_data_button")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete personal OTT data")
                        Spacer(Modifier.width(6.dp))
                        Text("Delete Viewing History, Watchlist & Local Analytics")
                    }
                }
            }
        }
    }
}

@Composable
private fun OttPosterCard(
    item: OttCatalogSummaryItem,
    inWatchlist: Boolean,
    onToggleWatchlist: () -> Unit,
    onPreview: () -> Unit
) {
    Card(
        modifier = Modifier.width(240.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    item.statusBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${item.matchScore}% Match • ${item.ageRating}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onPreview,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Preview")
                }
                IconButton(
                    onClick = onToggleWatchlist,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        if (inWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Save to watchlist"
                    )
                }
            }
        }
    }
}
