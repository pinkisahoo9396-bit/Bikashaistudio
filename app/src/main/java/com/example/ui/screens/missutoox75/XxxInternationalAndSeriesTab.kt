package com.example.ui.screens.missutoox75

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.missutoox75.MissUTooX75SubMode
import com.example.missutoox75.MissUTooX75UiState
import com.example.missutoox75.MissUTooX75ViewModel
import com.example.missutoox75.XxxOttCategory

/**
 * Isolated 6th tab inside MISS U TOO X OTT Division:
 * - Strict 18+ DOB & Policy Verification Gate (blocks catalog/player until verified).
 * - XXX International OTT (all 10 required categories, HTTPS HLS/DASH/MP4 player,
 *   watch history, favorites, playlists, reporting & takedown).
 * - Mission 75 Adya Supreme Adult Series Production Studio (fictional adult 18+ series,
 *   seasons, episodes, character DNA, privacy deletion, handoff to M73-M74 CameraX/Voice/Render).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XxxInternationalAndSeriesTab(
    onOpenStudioRoute: (String) -> Unit,
    injectedViewModel: MissUTooX75ViewModel? = null
) {
    val context = LocalContext.current
    val viewModel: MissUTooX75ViewModel = injectedViewModel ?: viewModel(
        factory = MissUTooX75ViewModel.Factory(context)
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showAddCatalogDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf<String?>(null) }
    var showCreateSeriesDialog by remember { mutableStateOf(false) }
    var showAddCharDialog by remember { mutableStateOf(false) }
    var showAddEpisodeDialog by remember { mutableStateOf(false) }
    var showWipeDialog by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column(modifier = Modifier.fillMaxSize().testTag("xxx_intl_root")) {
        state.statusMessage?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).testTag("xxx_status_banner")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp)) {
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
                    IconButton(onClick = { viewModel.clearBanners() }) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss status", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        state.errorMessage?.let { err ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).testTag("xxx_error_banner")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp)) {
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
                    IconButton(onClick = { viewModel.clearBanners() }) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss error", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (!state.ageGateSession.isVerified18Plus) {
            AgeVerificationGateCard(
                onVerify = { y, m, d, accepted -> viewModel.verifyAgeGate(y, m, d, accepted) }
            )
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                SegmentedButton(
                    selected = state.subMode == MissUTooX75SubMode.XXX_INTERNATIONAL,
                    onClick = { viewModel.setSubMode(MissUTooX75SubMode.XXX_INTERNATIONAL) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("xxx_submode_ott")
                ) { Text("XXX Intl", maxLines = 1) }
                SegmentedButton(
                    selected = state.subMode == MissUTooX75SubMode.ADULT_SERIES_M75,
                    onClick = { viewModel.setSubMode(MissUTooX75SubMode.ADULT_SERIES_M75) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("xxx_submode_m75")
                ) { Text("M75 Series", maxLines = 1) }
            }
            IconButton(
                onClick = { viewModel.lockAgeGate() },
                modifier = Modifier.testTag("xxx_lock_session_button")
            ) {
                Icon(Icons.Default.Lock, contentDescription = "Lock 18+ session")
            }
        }

        if (state.subMode == MissUTooX75SubMode.XXX_INTERNATIONAL) {
            XxxInternationalContent(
                state = state,
                viewModel = viewModel,
                onAddCatalog = { showAddCatalogDialog = true },
                onReportItem = { id -> showReportDialog = id },
                onRequestDeleteItem = { id, title -> deleteCandidate = id to title },
                onCreatePlaylist = { showPlaylistDialog = true }
            )
        } else {
            Mission75SeriesContent(
                state = state,
                viewModel = viewModel,
                onCreateSeries = { showCreateSeriesDialog = true },
                onAddCharacter = { showAddCharDialog = true },
                onAddEpisode = { showAddEpisodeDialog = true },
                onWipeData = { showWipeDialog = true },
                onOpenStudioRoute = onOpenStudioRoute
            )
        }
    }

    if (showAddCatalogDialog) {
        AddAuthorizedCatalogDialog(
            onDismiss = { showAddCatalogDialog = false },
            onSubmit = { t, s, cats, c, l, cr, age, kyc, con, copy, url ->
                viewModel.addAuthorizedCatalogItem(t, s, cats, c, l, cr, age, kyc, con, copy, url)
            }
        )
    }
    showReportDialog?.let { targetId ->
        ReportContentDialog(
            defaultItemId = targetId,
            onDismiss = { showReportDialog = null },
            onSubmit = { id, reason, details -> viewModel.submitReport(id, reason, details) }
        )
    }
    if (showCreateSeriesDialog) {
        CreateSeriesDialog(
            onDismiss = { showCreateSeriesDialog = false },
            onCreate = { t, g, l, lang, ref -> viewModel.createSeries(t, g, l, lang, ref) }
        )
    }
    if (showAddCharDialog) {
        val sid = state.selectedSeries?.seriesId
        if (sid != null) {
            AddCharacterDialog(
                onDismiss = { showAddCharDialog = false },
                onAdd = { n, a, r, d, c, real, uri -> viewModel.addCharacter(sid, n, a, r, d, c, real, uri) }
            )
        } else {
            showAddCharDialog = false
        }
    }
    deleteCandidate?.let { (id, title) ->
        ConfirmDeleteCatalogDialog(
            itemTitle = title,
            onDismiss = { deleteCandidate = null },
            onConfirm = { viewModel.deleteCatalogItem(id) }
        )
    }
    if (showAddEpisodeDialog) {
        val series = state.selectedSeries
        if (series != null) {
            AddEpisodeDialog(
                series = series,
                onDismiss = { showAddEpisodeDialog = false },
                onSave = { seasonNum, epTitle, epSummary ->
                    viewModel.addEpisode(series.seriesId, seasonNum, epTitle, epSummary, series.consentPolicyRef)
                }
            )
        } else {
            showAddEpisodeDialog = false
        }
    }
    if (showPlaylistDialog) {
        var plName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPlaylistDialog = false },
            title = { Text("Create 18+ Playlist") },
            text = {
                OutlinedTextField(plName, { plName = it }, label = { Text("Playlist Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createPlaylist(plName, state.activeItemId)
                    showPlaylistDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showPlaylistDialog = false }) { Text("Cancel") } }
        )
    }
    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("Delete Personal References & Session?") },
            text = { Text("Clears all uploaded reference photo URIs, voice refs, watch history, and locks the 18+ session.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.wipeAllPersonalRefsAndHistory()
                    showWipeDialog = false
                }) { Text("Confirm Delete") }
            },
            dismissButton = { TextButton(onClick = { showWipeDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AgeVerificationGateCard(
    onVerify: (year: Int, month: Int, day: Int, accepted: Boolean) -> Unit
) {
    var year by remember { mutableStateOf("") }
    var month by remember { mutableStateOf("") }
    var day by remember { mutableStateOf("") }
    var accepted by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("xxx_age_gate_screen")
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Security, contentDescription = "18+ Gate", tint = MaterialTheme.colorScheme.primary)
                        Text("Strict 18+ Access Verification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "MISS U TOO X – XXX INTERNATIONAL & Mission 75 are strictly isolated from PaAbXstreem. Only lawful, consensual, non-explicit 18+ entertainment metadata and verified HTTPS streams are permitted. ₹0.00 cost guard active.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(year, { year = it.filter(Char::isDigit).take(4) }, label = { Text("YYYY") }, singleLine = true, modifier = Modifier.weight(1.3f).testTag("xxx_dob_year"))
                        OutlinedTextField(month, { month = it.filter(Char::isDigit).take(2) }, label = { Text("MM") }, singleLine = true, modifier = Modifier.weight(1f).testTag("xxx_dob_month"))
                        OutlinedTextField(day, { day = it.filter(Char::isDigit).take(2) }, label = { Text("DD") }, singleLine = true, modifier = Modifier.weight(1f).testTag("xxx_dob_day"))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = accepted,
                            onCheckedChange = { accepted = it },
                            modifier = Modifier.testTag("xxx_age_policy_checkbox")
                        )
                        Text(
                            "I confirm I am 18+ and will only manage consented, lawful, non-explicit content.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(
                        onClick = {
                            onVerify(year.toIntOrNull() ?: 0, month.toIntOrNull() ?: 0, day.toIntOrNull() ?: 0, accepted)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("xxx_verify_age_button")
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = "Verify age", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Verify 18+ & Unlock Isolated Division")
                    }
                }
            }
        }
    }
}

@Composable
private fun XxxInternationalContent(
    state: MissUTooX75UiState,
    viewModel: MissUTooX75ViewModel,
    onAddCatalog: () -> Unit,
    onReportItem: (String) -> Unit,
    onRequestDeleteItem: (String, String) -> Unit,
    onCreatePlaylist: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("xxx_ott_list")
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(XxxOttCategory.entries) { cat ->
                    FilterChip(
                        selected = state.selectedCategory == cat,
                        onClick = { viewModel.selectCategory(cat) },
                        label = { Text(cat.label, maxLines = 1) },
                        modifier = Modifier.testTag("xxx_cat_${cat.testTagSuffix}")
                    )
                }
            }
        }

        if (state.selectedCategory == XxxOttCategory.BY_COUNTRY && state.availableCountries.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.availableCountries) { code ->
                        FilterChip(
                            selected = state.selectedCountryFilter == code,
                            onClick = { viewModel.selectCountry(code) },
                            label = { Text(code) }
                        )
                    }
                }
            }
        }
        if (state.selectedCategory == XxxOttCategory.BY_LANGUAGE && state.availableLanguages.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.availableLanguages) { lang ->
                        FilterChip(
                            selected = state.selectedLanguageFilter == lang,
                            onClick = { viewModel.selectLanguage(lang) },
                            label = { Text(lang.uppercase()) }
                        )
                    }
                }
            }
        }
        if (state.selectedCategory == XxxOttCategory.CREATOR_CHANNELS && state.availableCreators.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.availableCreators) { creator ->
                        FilterChip(
                            selected = state.selectedCreatorFilter == creator,
                            onClick = { viewModel.selectCreator(creator) },
                            label = { Text(creator, maxLines = 1) }
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "History: ${state.watchHistory.size} • Favorites: ${state.favoriteItemIds.size} • Playlists: ${state.playlists.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(onClick = onCreatePlaylist, modifier = Modifier.testTag("xxx_new_playlist_button")) {
                        Text("Playlist")
                    }
                    Button(onClick = onAddCatalog, modifier = Modifier.testTag("xxx_add_media_button")) {
                        Icon(Icons.Default.Add, contentDescription = "Add verified media", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Add")
                    }
                }
            }
        }

        state.activeItem?.let { active ->
            item {
                XxxAdaptiveStreamPlayer(
                    item = active,
                    mediaItem = viewModel.buildMediaItemForActive(),
                    health = state.streamingHealth,
                    isFavorite = state.favoriteItemIds.contains(active.itemId),
                    onToggleFavorite = { viewModel.toggleFavorite(active.itemId) },
                    onProgressSampled = { pos, dur -> viewModel.recordPlaybackProgress(active.itemId, active.title, pos, dur) }
                )
            }
        }

        if (state.filteredCatalog.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth().testTag("xxx_empty_catalog_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Public, contentDescription = "Empty catalog", tint = MaterialTheme.colorScheme.primary)
                            Text("No Authorized 18+ Media Loaded", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Zero fake videos or mock streams are included. Tap 'Add' to register authorized HTTPS HLS (.m3u8), DASH (.mpd), or MP4 media with verified KYC, consent, and copyright documents.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.filteredCatalog, key = { it.itemId }) { item ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${item.creatorChannel} • ${item.countryCode}/${item.languageCode} • ${item.protocol.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            if (state.playlists.isNotEmpty()) {
                                TextButton(onClick = { viewModel.addItemToPlaylist(state.playlists.first().playlistId, item.itemId) }) {
                                    Text("+List")
                                }
                            }
                            IconButton(onClick = { viewModel.toggleFavorite(item.itemId) }) {
                                Icon(
                                    imageVector = if (state.favoriteItemIds.contains(item.itemId)) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Favorite ${item.title}"
                                )
                            }
                            IconButton(onClick = { onReportItem(item.itemId) }) {
                                Icon(Icons.Default.Flag, contentDescription = "Report ${item.title}")
                            }
                            IconButton(
                                onClick = { onRequestDeleteItem(item.itemId, item.title) },
                                modifier = Modifier.testTag("xxx_delete_${item.itemId}")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove ${item.title}")
                            }
                            IconButton(onClick = { viewModel.selectItemForPlayback(item.itemId) }) {
                                Icon(Icons.Default.PlayCircle, contentDescription = "Play ${item.title}", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        if (state.moderationReports.isNotEmpty()) {
            item {
                Text("Moderation & Takedown Queue (${state.moderationReports.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(state.moderationReports, key = { it.reportId }) { rep ->
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rep.itemId} • ${rep.reasonCode}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text("Status: ${rep.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (rep.status == "OPEN") {
                            Row {
                                TextButton(onClick = { viewModel.resolveReport(rep.reportId, executeTakedown = false) }) {
                                    Text("Dismiss")
                                }
                                TextButton(onClick = { viewModel.resolveReport(rep.reportId, executeTakedown = true) }) {
                                    Text("Takedown")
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
private fun Mission75SeriesContent(
    state: MissUTooX75UiState,
    viewModel: MissUTooX75ViewModel,
    onCreateSeries: () -> Unit,
    onAddCharacter: () -> Unit,
    onAddEpisode: () -> Unit,
    onWipeData: () -> Unit,
    onOpenStudioRoute: (String) -> Unit
) {
    val activeSeries = state.selectedSeries
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("m75_series_list")
    ) {
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.MovieCreation, contentDescription = "Mission 75 Studio", tint = MaterialTheme.colorScheme.primary)
                        Text("Mission 75 — Adult Series Studio (18+ Fictional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Lawful, consensual, non-explicit fictional adult drama management. Reuses Mission 73–74 for CameraX motion capture, voice recording, Media3 MP4 render & Gallery export.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onCreateSeries, modifier = Modifier.testTag("m75_create_series_button")) {
                            Icon(Icons.Default.Add, contentDescription = "Create Series", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("New Series")
                        }
                        OutlinedButton(
                            onClick = { onOpenStudioRoute("MOVIE_TRANSFORMATION_STUDIO") },
                            modifier = Modifier.testTag("m75_open_m73_studio_button")
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = "Open M73-74 Studio", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("M73–74 Studio")
                        }
                    }
                    OutlinedButton(
                        onClick = { viewModel.exportStatusReport() },
                        modifier = Modifier.fillMaxWidth().testTag("m75_export_status_button")
                    ) {
                        Icon(Icons.Default.Description, contentDescription = "Export status JSON", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Export XXX_MODULE_STATUS.json")
                    }
                }
            }
        }

        if (state.seriesProjects.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.seriesProjects, key = { it.seriesId }) { proj ->
                        FilterChip(
                            selected = proj.seriesId == activeSeries?.seriesId,
                            onClick = { viewModel.selectSeries(proj.seriesId) },
                            label = { Text(proj.title, maxLines = 1) },
                            modifier = Modifier.testTag("m75_select_series_${proj.seriesId}")
                        )
                    }
                }
            }
        }

        if (activeSeries == null) {
            item {
                Text(
                    "No series projects yet. Create a fictional 18+ adult drama series to manage seasons, episodes, character DNA, and consent gates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp)
                )
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(activeSeries.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${activeSeries.genre} • ${activeSeries.languageCode.uppercase()} • Policy: ${activeSeries.consentPolicyRef}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(activeSeries.logline, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onAddCharacter, modifier = Modifier.testTag("m75_add_char_button")) {
                                Icon(Icons.Default.PersonAdd, contentDescription = "Add adult character", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Character (${activeSeries.characters.size})")
                            }
                            OutlinedButton(onClick = onAddEpisode, modifier = Modifier.testTag("m75_add_ep_button")) {
                                Text("Ep (${activeSeries.seasons.sumOf { it.episodes.size }})")
                            }
                            OutlinedButton(
                                onClick = { viewModel.addSeason(activeSeries.seriesId, "Season ${activeSeries.seasons.size + 1}") },
                                modifier = Modifier.testTag("m75_add_season_button")
                            ) {
                                Text("S+ (${activeSeries.seasons.size})")
                            }
                        }
                    }
                }
            }

            items(activeSeries.characters, key = { it.characterId }) { chr ->
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${chr.name} (${chr.declaredAdultAgeYears} yrs) • ${chr.role}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("DNA: ${chr.visualDnaSummary.ifBlank { "Pending" }} • Refs: ${chr.referencePhotoUris.size} • Consent: ${chr.consentAttestationId.ifBlank { "Fictional" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (chr.referencePhotoUris.isNotEmpty() || chr.voiceProfileRef != null) {
                            TextButton(onClick = { viewModel.deleteCharacterRefs(activeSeries.seriesId, chr.characterId) }) {
                                Text("Clear Refs")
                            }
                        }
                    }
                }
            }

            val episodes = activeSeries.seasons.flatMap { it.episodes }
            items(episodes, key = { it.episodeId }) { ep ->
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("S${ep.seasonNumber}E${ep.episodeNumber}: ${ep.title}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("${ep.status.name} • Safety Verified: ${ep.safetyVerified}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onWipeData,
                modifier = Modifier.fillMaxWidth().testTag("m75_privacy_wipe_button")
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Privacy delete", modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Privacy Control: Delete Personal Photo/Voice Refs & History")
            }
        }
    }
}
