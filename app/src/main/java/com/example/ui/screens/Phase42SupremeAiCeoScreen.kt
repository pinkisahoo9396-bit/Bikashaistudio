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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.supremeceo42.Phase42SupremeAiCeoViewModel
import com.example.supremeceo42.Phase42SupremeCeoCatalog
import com.example.supremeceo42.Phase42SupremeCeoUiState
import java.util.Locale

private data class Ceo42TabSpec(
    val titleHindi: String,
    val titleShort: String,
    val icon: ImageVector,
    val tag: String
)

private val CEO42_TABS = listOf(
    Ceo42TabSpec("मालिक होम", "होम", Icons.Default.AutoAwesome, "ceo42_tab_home"),
    Ceo42TabSpec("16 विभाग & OTT", "16 विभाग", Icons.Default.BusinessCenter, "ceo42_tab_depts"),
    Ceo42TabSpec("ऑटो-मॉनिटरिंग", "मॉनिटर", Icons.Default.HealthAndSafety, "ceo42_tab_monitor"),
    Ceo42TabSpec("3-लेवल स्वतंत्रता", "3-लेवल", Icons.Default.Tune, "ceo42_tab_autonomy"),
    Ceo42TabSpec("मालिक सुरक्षा", "सुरक्षा", Icons.Default.Security, "ceo42_tab_protection"),
    Ceo42TabSpec("Tier 2 GPU", "Tier 2", Icons.Default.Memory, "ceo42_tab_tier2"),
    Ceo42TabSpec("Movie House 2.3", "मूवी 2.3", Icons.Default.MovieCreation, "ceo42_tab_moviehouse23"),
    Ceo42TabSpec("ब्लॉकर कंट्रोल", "ब्लॉकर्स", Icons.Default.ReportProblem, "ceo42_tab_blockers"),
    Ceo42TabSpec("Tier 3 Cinema OS", "Tier 3 OS", Icons.Default.MovieFilter, "ceo42_tab_tier3"),
    Ceo42TabSpec("रियलिटी OS 31-42", "Reality OS", Icons.Default.Summarize, "ceo42_tab_reality_os"),
    Ceo42TabSpec("कमांड 51-67", "Cmd 51-67", Icons.Default.PlayArrow, "ceo42_tab_command_center_51_67"),
    Ceo42TabSpec("Mission 69 & ग्लोबल", "M69/Global", Icons.Default.Public, "ceo42_tab_mission69_global")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Phase42SupremeAiCeoScreen(
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit = {},
    injectedViewModel: Phase42SupremeAiCeoViewModel? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val viewModel: Phase42SupremeAiCeoViewModel = injectedViewModel ?: androidx.lifecycle.viewmodel.compose.viewModel(
        factory = Phase42SupremeAiCeoViewModel.Factory(context = context)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "BIKASH AI STUDIO • Supreme AI CEO",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "मालिक विज़न तय करेंगे • AI CEO कंपनी चलाएगा",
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
                        modifier = Modifier.testTag("ceo42_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { onOpenRoute("MAYAVI_QA_CEO") },
                        modifier = Modifier.testTag("ceo42_open_mayavi_qa_button")
                    ) {
                        Icon(
                            Icons.Default.VerifiedUser,
                            contentDescription = "Mayavi QA CEO & Master Completion Audit",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("QA Audit", maxLines = 1)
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
            val isExpanded = maxWidth >= 720.dp
            if (isExpanded) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .testTag("ceo42_tablet_nav_rail"),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState())
                        ) {
                            CEO42_TABS.forEachIndexed { index, spec ->
                                NavigationRailItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    icon = { Icon(spec.icon, contentDescription = spec.titleHindi) },
                                    label = { Text(spec.titleShort, maxLines = 1) },
                                    modifier = Modifier.testTag(spec.tag)
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Ceo42TabHostContent(
                            selectedTab = selectedTab,
                            uiState = uiState,
                            viewModel = viewModel,
                            onSelectTab = { selectedTab = it },
                            onOpenRoute = onOpenRoute,
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 960.dp)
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
                            .testTag("ceo42_phone_tab_row")
                    ) {
                        CEO42_TABS.forEachIndexed { index, spec ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(spec.titleHindi, maxLines = 1) },
                                icon = { Icon(spec.icon, contentDescription = spec.titleHindi) },
                                modifier = Modifier.testTag(spec.tag)
                            )
                        }
                    }
                    Ceo42TabHostContent(
                        selectedTab = selectedTab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onSelectTab = { selectedTab = it },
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
private fun Ceo42TabHostContent(
    selectedTab: Int,
    uiState: Phase42SupremeCeoUiState,
    viewModel: Phase42SupremeAiCeoViewModel,
    onSelectTab: (Int) -> Unit,
    onOpenRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        if (uiState.isBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        uiState.bannerMessageHindi?.let { hindiMsg ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = hindiMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        uiState.bannerMessageEnglish?.let { eng ->
                            Text(
                                text = eng,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { viewModel.clearBanner() },
                        modifier = Modifier.testTag("ceo42_dismiss_banner")
                    ) {
                        Text("ठीक है")
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> Ceo42OwnerHomeTab(
                uiState = uiState,
                onRunAutonomousCycle = { viewModel.runAutonomousCycle() },
                onExecuteOneClickMovieCommand = { cmd, cat, lang ->
                    viewModel.executeOneClickMovieCommand(cmd, cat, lang)
                },
                onGenerateReports = { viewModel.generateReports() },
                onRefreshTreasury68 = { viewModel.runTreasury68Briefing() },
                onJumpToProtection = { onSelectTab(4) },
                onOpenRoute = onOpenRoute
            )
            1 -> Ceo42DepartmentsAndOttTab(onOpenRoute = onOpenRoute)
            2 -> Ceo42SelfMonitorAndSnapshotsTab(
                uiState = uiState,
                onRunMonitor = { viewModel.runSelfMonitoringAndRecovery() },
                onCreateSnapshot = { tag, desc -> viewModel.createStableSnapshot(tag, desc) },
                onRestoreSnapshot = { id -> viewModel.restoreStableSnapshot(id) }
            )
            3 -> Ceo42AutonomyLevelsTab(
                uiState = uiState,
                viewModel = viewModel
            )
            4 -> Ceo42OwnerProtectionTab(
                uiState = uiState,
                viewModel = viewModel
            )
            5 -> Ceo42Tier2ControlCenterTab(
                snapshot = uiState.tier2ControlCenter,
                qaReport = uiState.tier2QaReport,
                shortFilmReport = uiState.tier2ShortFilmReport,
                isBusy = uiState.isBusy,
                onProbeHealth = { viewModel.probeTier2WorkerHealth() },
                onSaveConfig = { url, token, provider ->
                    viewModel.saveTier2WorkerConfig(url, token, provider)
                },
                onGenerateSecureToken = { viewModel.generateEncryptedTier2Token() },
                onSyncFirestore = { viewModel.syncTier2JobsToFirestore() },
                onRunAutonomousQa = { viewModel.runTier2AutonomousQa() },
                onRunShortFilmTest = { viewModel.runTier2OneClickShortFilmTest() },
                onEnqueueSafeJob = { taskType, modelId, prompt ->
                    viewModel.enqueueTier2SafeJob(taskType, modelId, prompt)
                },
                onPauseJob = { jobId -> viewModel.pauseTier2Job(jobId) },
                onRetryJob = { jobId -> viewModel.retryTier2Job(jobId) }
            )
            6 -> Ceo42MovieHouse23Tab(
                operatingMode = uiState.movieHouse23Mode,
                activeProject = uiState.movieHouse23Project,
                qaReport = uiState.movieHouse23QaReport,
                history = uiState.movieHouse23History,
                isBusy = uiState.isBusy,
                onSelectOperatingMode = { viewModel.setMovieHouse23OperatingMode(it) },
                onCreateCompleteMovie = { concept -> viewModel.executeCreateCompleteCinematicMovie(concept) },
                onRun15TrackQa = { viewModel.runMovieHouse23TestingDepartment() },
                onResolveApprovalGate = { projectId, gateId, approved ->
                    viewModel.resolveMovieHouse23ApprovalGate(projectId, gateId, approved)
                },
                onCleanupTempStorage = { viewModel.cleanupMovieHouse23TempStorage() }
            )
            7 -> Ceo42BlockerControlCenterTab(
                snapshot = uiState.blockerControlCenter,
                isBusy = uiState.isBusy,
                onRefreshBlockers = { viewModel.refreshBlockerControlCenter() },
                ownerSetup311 = uiState.ownerSetup311,
                ownerSetup311LastInference = uiState.ownerSetup311LastInference,
                onAutoPrepareSetup311 = { viewModel.runOwnerSetup311AutoPrepare() },
                onProbeFreeGpu311 = { viewModel.probeOwnerSetup311FreeGpu() },
                onVerifyRealInference311 = { viewModel.verifyOwnerSetup311RealGpuInference() },
                onOpenTier2GpuConfig = { onSelectTab(5) }
            )
            8 -> Ceo42Tier3ControlCenterTab(
                snapshot = uiState.tier3Operations,
                lastFactoryRun = uiState.tier3LastFactoryRun,
                isBusy = uiState.isBusy,
                onRefreshTier3 = { viewModel.refreshTier3Operations() },
                onRunMovieFactory = { concept, format, lang ->
                    viewModel.executeTier3MovieFactory(concept, format, lang)
                },
                onSelectCeoTab = onSelectTab,
                onOpenRoute = onOpenRoute,
                companyBrain31 = uiState.companyBrain31,
                companyBrain31LastReport = uiState.companyBrain31LastReport,
                onRefreshCompanyBrain31 = { viewModel.refreshCompanyBrain31() },
                onOrchestrateCompanyBrain31 = { title, objective ->
                    viewModel.orchestrateCompanyBrain31Project(title, objective)
                },
                onResolveBrain31TaskApproval = { taskId, approved ->
                    viewModel.resolveCompanyBrain31TaskApproval(taskId, approved)
                },
                tier32Snapshot = uiState.tier32Snapshot,
                tier32LastReport = uiState.tier32LastReport,
                onDetectTier32Capabilities = { viewModel.detectTier32LiveCapabilities() },
                onLaunchTier32Production = { concept, format, lang ->
                    viewModel.launchTier32OneClickMovie(concept, format, lang)
                },
                onLaunchTier32FullFactory = { brief ->
                    viewModel.launchTier32FullMovieFactory(brief)
                },
                tier321AcceptanceReport = uiState.tier321AcceptanceReport,
                onRunTier321Acceptance = { viewModel.runTier321FirstFilmAcceptance() },
                onResolveTier32OwnerReview = { approved, rightsVerified ->
                    viewModel.resolveTier32OwnerReview(approved, rightsVerified)
                },
                entertainmentIndustrySnapshot = uiState.entertainmentIndustry,
                onRefreshEntertainmentIndustry = { viewModel.refreshEntertainmentIndustrySnapshot() },
                onLaunchCharacterToMovie = { request -> viewModel.launchCharacterToMovieProduction(request) },
                onRunDaily0600AmSchedule = { viewModel.runDaily0600AmFactorySchedule() },
                onPackageOttStreaming = { contentId -> viewModel.packageContentForOttStreaming(contentId) }
            )
            9 -> Module31To42RealityDashboardPanel(
                snapshot = uiState.supremeRealityDashboard,
                isBusy = uiState.isBusy,
                onRunCycleNow = { viewModel.runM41SelfDevelopmentCycleNow() },
                onScheduleWorkManager = { viewModel.scheduleM41PeriodicSelfDevelopment() },
                onRefreshReality = { viewModel.refreshSupremeRealityDashboard() },
                onOpenTier2GpuConfig = { onSelectTab(5) }
            )
            10 -> Module51To67CommandCenterPanel(
                snapshot = uiState.entertainmentCommandCenter51To67,
                isBusy = uiState.isBusy,
                onRun25StepMoviePipeline = { viewModel.runM52OneClickMoviePipelineNow() },
                onRun7StepSongProduction = { viewModel.runM54SongProductionNow() },
                onRunZeroBugAndReleaseAudit = { viewModel.runPart66ZeroBugAuditNow() },
                onRefreshCommandCenter = { viewModel.refreshCommandCenter51To67() }
            )
            else -> Mission69GlobalGrowthTab(
                mission69 = uiState.mission69Snapshot,
                globalProfile = uiState.globalGrowthProfile,
                isBusy = uiState.isBusy,
                onRunMission69Acceptance = { viewModel.runMission69AcceptanceNow() },
                onRunGlobalGrowthCycle = { viewModel.runGlobalMarketGrowthCycleNow() },
                onRefreshAll = { viewModel.refreshMission69AndGlobalProfile() },
                onOpenRoute = onOpenRoute,
                genuineFilmState = uiState.mission69GenuineFilm,
                onImportBundledFilm = { viewModel.importMission69GenuineFilmNow() },
                onImportFromSafUri = { uri -> viewModel.importMission69GenuineFilmFromUriNow(uri) },
                onDownloadRemoteFilm = { url -> viewModel.importMission69GenuineFilmNow(remoteUrl = url) },
                onExportFilmToGallery = { viewModel.exportMission69GenuineFilmNow() },
                onFilmPlaybackEvent = { event -> viewModel.onMission69PlaybackEvent(event) },
                companyOsHealth = uiState.companyOsHealth,
                allInOneStatus = uiState.allInOneOrchestrator,
                onRunAllInOne = { viewModel.runAllInOneAutonomousCycleNow() },
                gmailOAuthStatus = uiState.gmailOAuthStatus,
                onGmailResolved = { snap, hi, en -> viewModel.onGmailAuthorizationResolved(snap, hi, en) },
                onSendOwnerReportEmail = { viewModel.sendOwnerProgressReportEmailNow() },
                onDisconnectGmail = { viewModel.disconnectGmailOAuthSession(null) },
                onDisconnectGmailRole = { role -> viewModel.disconnectGmailOAuthSession(role) }
            )
        }
    }
}

@Composable
private fun Ceo42OwnerHomeTab(
    uiState: Phase42SupremeCeoUiState,
    onRunAutonomousCycle: () -> Unit,
    onExecuteOneClickMovieCommand: (String, com.example.supremeceo42.SupremeProductionCategory, String) -> Unit,
    onGenerateReports: () -> Unit,
    onRefreshTreasury68: () -> Unit,
    onJumpToProtection: () -> Unit,
    onOpenRoute: (String) -> Unit
) {
    val state = uiState.ceoState
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("ceo42_home_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = "Owner Vision",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "मालिक: ${state.ownerName} • वर्ज़न: ${state.currentStableVersionTag}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = state.ownerVisionHindi,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = Phase42SupremeCeoCatalog.CORE_PRINCIPLE_BANNER,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRunAutonomousCycle,
                            enabled = !uiState.isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ceo42_run_autonomous_cycle_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI CEO ऑटोनॉमस साइकिल चलाएँ")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onGenerateReports,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ceo42_generate_reports_button")
                        ) {
                            Icon(Icons.Default.Summarize, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("दैनिक/मासिक रिपोर्ट")
                        }
                        OutlinedButton(
                            onClick = onJumpToProtection,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ceo42_open_owner_protection_button")
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("सुरक्षा (${uiState.pendingLevel3Count})")
                        }
                    }
                }
            }
        }

        item {
            SupremeOneClickMovieCommandCard(
                isBusy = uiState.isBusy,
                lastReport = uiState.lastCommandReport,
                onExecuteCommand = onExecuteOneClickMovieCommand,
                onOpenPaAbXstreem = { onOpenRoute("paabxstreem_ott_network") },
                onOpenPhase25Orchestrator = { onOpenRoute("phase25_movie_orchestrator") }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Ceo42MetricTile(
                    label = "पूरा काम",
                    value = "${uiState.workCompletedCount}",
                    sublabel = "COMPLETED",
                    modifier = Modifier.weight(1f)
                )
                Ceo42MetricTile(
                    label = "बाकी / चालू",
                    value = "${uiState.workPendingCount + uiState.workInProgressCount}",
                    sublabel = "PENDING/LIVE",
                    modifier = Modifier.weight(1f)
                )
                Ceo42MetricTile(
                    label = "सत्यापित खर्च",
                    value = "INR ${String.format(Locale.US, "%.2f", state.verifiedActualExpensesInr)}",
                    sublabel = "सीमा: INR ${String.format(Locale.US, "%.0f", state.monthlySpendingLimitInr)}",
                    modifier = Modifier.weight(1f)
                )
                Ceo42MetricTile(
                    label = "सत्यापित आय",
                    value = "INR ${String.format(Locale.US, "%.2f", state.verifiedActualRevenueInr)}",
                    sublabel = "चक्र: ${state.totalAutonomousCyclesRun}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            val tSnap = uiState.treasury68
            val budgetMode = tSnap?.budgetMode ?: "ZERO_COST_CAP"
            val spendableText = "INR ${String.format(Locale.US, "%.2f", tSnap?.availableSpendableBalanceInr ?: 0.0)}"
            val reservesText = "INR ${String.format(Locale.US, "%.2f", tSnap?.totalReservedFundsInr ?: 0.0)}"
            val profitText = "INR ${String.format(Locale.US, "%.2f", tSnap?.netProfitInr ?: 0.0)}"
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("ceo42_treasury68_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = "Module 68 Autonomous Treasury",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Module 68 • AI ट्रेज़री व वित्त प्रबंधन",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Ceo42HonestStatusChip(budgetMode)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Ceo42MetricTile(
                            label = "खर्च योग्य शेष",
                            value = spendableText,
                            sublabel = "SPENDABLE",
                            modifier = Modifier.weight(1f)
                        )
                        Ceo42MetricTile(
                            label = "आरक्षित निधि",
                            value = reservesText,
                            sublabel = "TAX/REFUND/EMG",
                            modifier = Modifier.weight(1f)
                        )
                        Ceo42MetricTile(
                            label = "शुद्ध लाभ",
                            value = profitText,
                            sublabel = "NET PROFIT",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRefreshTreasury68,
                            enabled = !uiState.isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ceo42_refresh_treasury68_btn")
                        ) {
                            Text("रिफ्रेश Treasury", maxLines = 1)
                        }
                        Button(
                            onClick = { onOpenRoute("TREASURY_M68") },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ceo42_open_treasury68_btn")
                        ) {
                            Text("Treasury M68 खोलें", maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "ईमानदारी और वास्तविक स्थिति नियम (NO FALSE CLAIMS)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = Phase42SupremeCeoCatalog.HONEST_EXTERNAL_PERMISSION_NOTICE_HINDI,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "दैनिक रिपोर्ट (Daily Report - सरल हिंदी)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = state.lastDailyReportHindi,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag("ceo42_daily_report_text")
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "मासिक रणनीतिक रिपोर्ट (Monthly Report)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = state.lastMonthlyReportHindi,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag("ceo42_monthly_report_text")
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "जुड़े हुए मुख्य प्लेटफ़ॉर्म (Connected Ecosystem)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenRoute("SUPREME_STUDIO") },
                            modifier = Modifier.weight(1f).testTag("ceo42_open_studio_btn")
                        ) { Text("फिल्म स्टूडियो") }
                        OutlinedButton(
                            onClick = { onOpenRoute("PAABXSTREEM_OTT") },
                            modifier = Modifier.weight(1f).testTag("ceo42_open_ott_btn")
                        ) { Text("PaAbXstreem") }
                        OutlinedButton(
                            onClick = { onOpenRoute("EMPIRE_OS") },
                            modifier = Modifier.weight(1f).testTag("ceo42_open_empire_btn")
                        ) { Text("Empire OS") }
                    }
                    OutlinedButton(
                        onClick = { onOpenRoute("MISS_U_TOO_X_OTT") },
                        modifier = Modifier.fillMaxWidth().testTag("ceo42_open_missutoox_btn")
                    ) { Text("MISS U TOO X — Independent 18+ OTT Division (Isolated from PaAbXstreem)") }
                }
            }
        }
    }
}

@Composable
internal fun Ceo42MetricTile(
    label: String,
    value: String,
    sublabel: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(text = value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(text = sublabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
        }
    }
}

@Composable
internal fun Ceo42HonestStatusChip(tag: String) {
    val (bg, fg) = when {
        tag.contains("LIVE") || tag.contains("TESTED") || tag.contains("RECOVERED") ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        tag.contains("IMPLEMENTED") || tag.contains("COMPLETED") ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        tag.contains("OWNER APPROVAL") || tag.contains("BLOCKED") || tag.contains("CRITICAL") ->
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        else ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
    Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
