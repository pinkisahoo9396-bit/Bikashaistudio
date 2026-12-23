package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import com.example.ui.screens.missutoox75.XxxInternationalAndSeriesTab
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.missutoox.MissUTooXOttViewModel

private data class MissUTooXNavTab(
    val title: String,
    val tag: String,
    val icon: ImageVector
)

private val MISS_U_TOO_X_TABS = listOf(
    MissUTooXNavTab("13 Depts & CEO", "mutx_tab_overview", Icons.Default.AutoAwesome),
    MissUTooXNavTab("Studio & Library", "mutx_tab_library", Icons.Default.MovieFilter),
    MissUTooXNavTab("18+ Legal & KYC", "mutx_tab_compliance", Icons.Default.Gavel),
    MissUTooXNavTab("Scheduler & OTT", "mutx_tab_scheduler", Icons.Default.Schedule),
    MissUTooXNavTab("Users & Revenue", "mutx_tab_revenue", Icons.Default.AccountBalanceWallet),
    MissUTooXNavTab("XXX Intl & M75", "mutx_tab_xxx_intl", Icons.Default.Public)
)

/**
 * Dedicated MISS U TOO X OTT Business Division Dashboard inside BIKASH AI STUDIO.
 * Strictly isolated from PaAbXstreem (Main OTT) while reusing existing studio production engines.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissUTooXOttScreen(
    onBack: () -> Unit,
    onOpenStudioRoute: (String) -> Unit,
    injectedViewModel: MissUTooXOttViewModel? = null
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val viewModel: MissUTooXOttViewModel = injectedViewModel ?: viewModel(
        factory = MissUTooXOttViewModel.Factory(context = context)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "MISS U TOO X — 18+ OTT Division",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "BIKASH AI STUDIO • Isolated from PaAbXstreem • ₹0.00 Guard",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("mutx_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Studio"
                        )
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = "Isolated 18+ Security Boundary",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "18+ ISOLATED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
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
                .navigationBarsPadding()
        ) {
            val isExpanded = maxWidth >= 840.dp

            if (uiState.isLoading && uiState.snapshot == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                return@BoxWithConstraints
            }

            val snapshot = uiState.snapshot
            if (snapshot == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = uiState.errorMessage ?: "MISS U TOO X डिवीज़न लोड नहीं हो सका।",
                        color = MaterialTheme.colorScheme.error
                    )
                }
                return@BoxWithConstraints
            }

            val contentSlot: @Composable (Modifier) -> Unit = { mod ->
                Column(modifier = mod) {
                    uiState.statusBanner?.let { banner ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("mutx_status_banner")
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    uiState.errorMessage?.let { err ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("mutx_error_banner")
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    when (uiState.selectedTabIndex) {
                        0 -> MissUTooXOverviewAndDepartmentsTab(
                            snapshot = snapshot,
                            isBusy = uiState.isBusy,
                            onRunAiCeoCycle = { viewModel.runAiCeoCycle() },
                            onToggleEmergencyStop = { viewModel.toggleEmergencyStop(it) },
                            onOpenStudioRoute = onOpenStudioRoute
                        )
                        1 -> MissUTooXStudioTransferAndLibraryTab(
                            snapshot = snapshot,
                            isBusy = uiState.isBusy,
                            onTransfer = { title, concept, genre, fmt, performer, age, idRef, consent, copyRef, copyOk, sched ->
                                viewModel.produceAndTransferTitle(
                                    title, concept, genre, fmt, performer, age, idRef, consent, copyRef, copyOk, sched
                                )
                            },
                            onOwnerDecision = { id, approved ->
                                viewModel.resolveOwnerPublishApproval(id, approved)
                            }
                        )
                        2 -> MissUTooXComplianceTab(
                            snapshot = snapshot,
                            isBusy = uiState.isBusy,
                            onSubmitTakedownReport = { contentId, reporter, reason, details ->
                                viewModel.submitTakedownReport(contentId, reporter, reason, details)
                            },
                            onResolveTakedownReport = { reportId, executeTakedown ->
                                viewModel.resolveTakedownReport(reportId, executeTakedown)
                            },
                            onCheckGeoRegionAccess = { contentId, regionCode ->
                                viewModel.checkGeoRegionAccess(contentId, regionCode)
                            }
                        )
                        3 -> MissUTooXSchedulerAndStreamingTab(
                            snapshot = snapshot,
                            onOwnerDecision = { id, approved ->
                                viewModel.resolveOwnerPublishApproval(id, approved)
                            }
                        )
                        4 -> MissUTooXSubscribersAndRevenueTab(
                            snapshot = snapshot,
                            isBusy = uiState.isBusy,
                            onRegisterSubscriber = { name, age, plan, region ->
                                viewModel.registerSubscriber(name, age, plan, region)
                            }
                        )
                        else -> XxxInternationalAndSeriesTab(
                            onOpenStudioRoute = onOpenStudioRoute
                        )
                    }
                }
            }

            if (isExpanded) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .testTag("mutx_nav_rail")
                    ) {
                        Spacer(Modifier.height(8.dp))
                        MISS_U_TOO_X_TABS.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = uiState.selectedTabIndex == idx,
                                onClick = { viewModel.selectTab(idx) },
                                icon = { Icon(tab.icon, contentDescription = tab.title) },
                                label = { Text(tab.title, maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    contentSlot(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScrollableTabRow(
                        selectedTabIndex = uiState.selectedTabIndex,
                        edgePadding = 8.dp
                    ) {
                        MISS_U_TOO_X_TABS.forEachIndexed { idx, tab ->
                            Tab(
                                selected = uiState.selectedTabIndex == idx,
                                onClick = { viewModel.selectTab(idx) },
                                text = { Text(tab.title) },
                                icon = { Icon(tab.icon, contentDescription = tab.title) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                    contentSlot(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}
