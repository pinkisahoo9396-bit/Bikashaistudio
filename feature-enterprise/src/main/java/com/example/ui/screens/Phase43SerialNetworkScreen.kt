package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Translate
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.serialtv43.Phase43SerialNetworkCatalog
import com.example.serialtv43.Phase43SerialNetworkUiState
import com.example.serialtv43.Phase43SerialNetworkViewModel
import java.util.Locale

private data class Serial43TabSpec(
    val titleHindi: String,
    val titleShort: String,
    val icon: ImageVector,
    val tag: String
)

private val SERIAL43_TABS = listOf(
    Serial43TabSpec("EPG & लाइव टीवी", "EPG टीवी", Icons.Default.LiveTv, "ser43_tab_epg"),
    Serial43TabSpec("1,000-एपिसोड सीरियल", "सीरियल", Icons.Default.MovieFilter, "ser43_tab_serials"),
    Serial43TabSpec("प्रोडक्शन कतार", "कतार", Icons.Default.Build, "ser43_tab_queue"),
    Serial43TabSpec("14+ भाषाएँ", "भाषाएँ", Icons.Default.Translate, "ser43_tab_langs"),
    Serial43TabSpec("स्ट्रीमिंग व आय", "स्ट्रीमिंग", Icons.Default.CloudQueue, "ser43_tab_streaming"),
    Serial43TabSpec("मालिक नियंत्रण", "नियंत्रण", Icons.Default.Security, "ser43_tab_owner")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Phase43SerialNetworkScreen(
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit = {},
    injectedViewModel: Phase43SerialNetworkViewModel? = null
) {
    val context = LocalContext.current
    val vm: Phase43SerialNetworkViewModel = injectedViewModel ?: viewModel(
        factory = Phase43SerialNetworkViewModel.Factory(context = context)
    )
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "PAABXSTREEM • 24×7 AI Serial TV",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "IST (Asia/Kolkata) • 1,000-Episode Serial Network",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ser43_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            val isTablet = maxWidth >= 720.dp
            if (isTablet) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .testTag("ser43_tablet_nav_rail"),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        SERIAL43_TABS.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.titleHindi) },
                                label = { Text(tab.titleShort, maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Serial43TabHost(
                            selectedTab = selectedTab,
                            uiState = uiState,
                            viewModel = vm,
                            onOpenRoute = onOpenRoute,
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 980.dp)
                                .fillMaxWidth()
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ser43_phone_tab_row")
                    ) {
                        SERIAL43_TABS.forEachIndexed { idx, tab ->
                            Tab(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                text = { Text(tab.titleHindi, maxLines = 1) },
                                icon = { Icon(tab.icon, contentDescription = tab.titleHindi) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                    Serial43TabHost(
                        selectedTab = selectedTab,
                        uiState = uiState,
                        viewModel = vm,
                        onOpenRoute = onOpenRoute,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun Serial43TabHost(
    selectedTab: Int,
    uiState: Phase43SerialNetworkUiState,
    viewModel: Phase43SerialNetworkViewModel,
    onOpenRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        if (uiState.isBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        uiState.bannerHindi?.let { hi ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(hi, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        uiState.bannerEnglish?.let { en ->
                            Text(en, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                    OutlinedButton(onClick = { viewModel.clearBanner() }, modifier = Modifier.testTag("ser43_dismiss_banner")) {
                        Text("ठीक है")
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> Serial43EpgBroadcastTab(uiState = uiState, viewModel = viewModel, onOpenRoute = onOpenRoute)
            1 -> Serial43ShowsAndContinuityTab(uiState = uiState, viewModel = viewModel)
            2 -> Serial43ProductionQueueTab(uiState = uiState, viewModel = viewModel)
            3 -> Serial43GlobalLanguagesTab(uiState = uiState, viewModel = viewModel)
            4 -> Serial43StreamingAndRevenueTab(uiState = uiState)
            5 -> Serial43OwnerControlTab(uiState = uiState, viewModel = viewModel)
        }
    }
}

@Composable
private fun Serial43EpgBroadcastTab(
    uiState: Phase43SerialNetworkUiState,
    viewModel: Phase43SerialNetworkViewModel,
    onOpenRoute: (String) -> Unit
) {
    var selectedLangFilter by rememberSaveable { mutableStateOf("ALL") }
    val filteredSlots = uiState.dailyEpgSlots.filter {
        selectedLangFilter == "ALL" || it.languageCode.equals(selectedLangFilter, ignoreCase = true)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("ser43_epg_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE NOW • PaAbXstreem TV (IST)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Serial43StatusChip(uiState.liveSlot?.honestyStatusTag ?: "SIMULATED")
                    }
                    val live = uiState.liveSlot
                    Text(
                        text = if (live != null) {
                            "${live.startTimeIst}–${live.endTimeIst} IST • ${live.serialTitle} (Episode #${live.episodeNumber})"
                        } else {
                            "06:00–06:10 IST दैनिक शेड्यूल तैयार करने के लिए नीचे बटन दबाएँ।"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.testTag("ser43_live_now_title")
                    )
                    Text(
                        text = uiState.control.continueWatchingSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.generateDailyIstSchedule(totalSlots = 144) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ser43_generate_24h_epg_button")
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("24-घंटे IST शेड्यूल (144)")
                        }
                        OutlinedButton(
                            onClick = { viewModel.advanceToNextProgram() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ser43_next_program_button")
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("अगला एपिसोड")
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Serial43MetricBox("सक्रिय सीरियल", "${uiState.activeShowsCount}", "1,000 Ep/Show", Modifier.weight(1f))
                Serial43MetricBox("दैनिक स्लॉट", "${uiState.dailyEpgSlots.size}", "10m IST EPG", Modifier.weight(1f))
                Serial43MetricBox("बैकअप स्लॉट", "${uiState.backupFallbackCount}", "Safe Fallback", Modifier.weight(1f))
                Serial43MetricBox("सत्यापित आय", "INR ${String.format(Locale.US, "%.0f", uiState.control.verifiedRevenueInr)}", "Honest Ledger", Modifier.weight(1f))
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = Phase43SerialNetworkCatalog.HONEST_24X7_TECHNICAL_NOTICE_HINDI,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedLangFilter == "ALL",
                        onClick = { selectedLangFilter = "ALL" },
                        label = { Text("सभी भाषाएँ") },
                        modifier = Modifier.testTag("ser43_filter_ALL")
                    )
                }
                items(listOf("hi" to "हिन्दी", "en" to "English", "or" to "ଓଡ଼ିଆ", "ta" to "தமிழ்"), key = { it.first }) { (code, label) ->
                    FilterChip(
                        selected = selectedLangFilter == code,
                        onClick = { selectedLangFilter = code },
                        label = { Text(label) },
                        modifier = Modifier.testTag("ser43_filter_$code")
                    )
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
                    text = "दैनिक इलेक्ट्रॉनिक प्रोग्राम गाइड (EPG • 06:00 AM IST से)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = { onOpenRoute("SUPREME_AI_CEO") },
                    modifier = Modifier.testTag("ser43_open_supreme_ceo_btn")
                ) {
                    Text("AI CEO")
                }
            }
        }

        items(filteredSlots.take(36), key = { it.slotId }) { slot ->
            val isLive = slot.slotIndex == uiState.control.currentLiveSlotIndex
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        isLive -> MaterialTheme.colorScheme.secondaryContainer
                        slot.isBackupSubstituted -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${slot.startTimeIst}–${slot.endTimeIst} IST • ${slot.serialTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Serial43StatusChip(if (isLive) "LIVE NOW" else slot.slotStatus)
                    }
                    Text(
                        text = "एपिसोड #${slot.episodeNumber} • भाषा: ${slot.languageCode.uppercase(Locale.ROOT)} • टैग: ${slot.honestyStatusTag}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(text = slot.statusNoteHindi, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun Serial43MetricBox(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
        }
    }
}

@Composable
fun Serial43StatusChip(label: String) {
    val (bg, fg) = when {
        label.contains("LIVE") || label.contains("TESTED") || label.contains("READY") || label.contains("VERIFIED") ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        label.contains("IMPLEMENTED") || label.contains("AIRED") ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        label.contains("FAILED") || label.contains("BLOCKED") || label.contains("NOT CONNECTED") || label.contains("CRITICAL") ->
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        else ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
    Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
