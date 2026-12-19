package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ceo33.OwnerApprovalCategory
import com.example.operations34.ExecutionType
import com.example.operations34.Operations34UiState
import com.example.operations34.Operations34ViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RealWorldOperationsCenterScreen(
    onBack: () -> Unit,
    onOpenAiCeoCenter: () -> Unit = {},
    injectedViewModel: Operations34ViewModel? = null
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val viewModel = remember(injectedViewModel) { injectedViewModel ?: Operations34ViewModel(context) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabTitles = listOf(
        "AI Ops & Depts",
        "Social OAuth",
        "Payments",
        "Bikash Vision",
        "Real-Time BI"
    )
    val tabIcons = listOf(
        Icons.Default.Hub,
        Icons.Default.Public,
        Icons.Default.AccountBalance,
        Icons.Default.Science,
        Icons.Default.Analytics
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.phase34_screen_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Phase 34 • Owner: ${uiState.config.founderOwnerName} • Mode: ${uiState.config.operatingMode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ops34_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.phase34_cd_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isTablet = maxWidth >= 840.dp
            if (isTablet) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .testTag("ops34_tablet_nav_rail")
                    ) {
                        tabTitles.forEachIndexed { idx, title ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tabIcons[idx], contentDescription = title) },
                                label = { Text(title, maxLines = 1) },
                                modifier = Modifier.testTag("ops34_tab_$idx")
                            )
                        }
                    }
                    Operations34Body(
                        selectedTab = selectedTab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenAiCeoCenter = onOpenAiCeoCenter,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 12.dp,
                        modifier = Modifier.testTag("ops34_phone_tab_row")
                    ) {
                        tabTitles.forEachIndexed { idx, title ->
                            Tab(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                text = { Text(title) },
                                modifier = Modifier.testTag("ops34_tab_$idx")
                            )
                        }
                    }
                    Operations34Body(
                        selectedTab = selectedTab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenAiCeoCenter = onOpenAiCeoCenter,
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
private fun Operations34Body(
    selectedTab: Int,
    uiState: Operations34UiState,
    viewModel: Operations34ViewModel,
    onOpenAiCeoCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(horizontal = 12.dp)) {
        // Emergency Stop, Global Pause & AI CEO Quick Control Strip
        Surface(
            color = if (uiState.config.isEmergencyStopped) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { viewModel.toggleGlobalPause(!uiState.config.isGlobalAiPaused) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ops34_global_pause_button")
                ) {
                    Text(if (uiState.config.isGlobalAiPaused) "Resume AI" else "Pause AI", maxLines = 1)
                }
                Button(
                    onClick = { viewModel.toggleEmergencyStop(!uiState.config.isEmergencyStopped) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ops34_emergency_stop_button")
                ) {
                    Text(if (uiState.config.isEmergencyStopped) "Reset E-Stop" else "E-Stop", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenAiCeoCenter,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ops34_open_ceo_button")
                ) {
                    Text("AI CEO", maxLines = 1)
                }
            }
        }

        if (uiState.isBusy) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            )
        }

        uiState.statusBanner?.let { banner ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("ops34_status_banner")
            ) {
                Text(
                    text = banner,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        when (selectedTab) {
            0 -> AiDepartmentRealOperationsTab(uiState, viewModel)
            1 -> SocialOAuthIntegrationTab(uiState, viewModel)
            2 -> PaymentGatewayIntegrationTab(uiState, viewModel)
            3 -> BikashVisionModelRoadmapTab(uiState, viewModel)
            else -> RealTimeBiAndGovernanceTab(uiState, viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiDepartmentRealOperationsTab(
    uiState: Operations34UiState,
    viewModel: Operations34ViewModel
) {
    var selectedDeptId by remember { mutableStateOf("dept_ai_cto") }
    var actionTitle by remember { mutableStateOf("System Integration Health Audit") }
    var instruction by remember { mutableStateOf("Verify database integrity, gateway readiness, and active department queues.") }
    var simulatedDryRun by remember { mutableStateOf(false) }
    var selectedGovernanceGate by remember { mutableStateOf<OwnerApprovalCategory?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ops34_ai_ops_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "AI CEO Real-World Operations Dispatcher",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Executes real Room-backed department pipelines across all 12 AI Departments + AI CEO. Every execution is explicitly tagged REAL_LOCAL_ENGINE, REAL_BACKEND_VERIFIED, or SIMULATED_DRY_RUN.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Target AI Department", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = selectedDeptId == "dept_ai_ceo",
                            onClick = { selectedDeptId = "dept_ai_ceo" },
                            label = { Text("AI CEO") },
                            modifier = Modifier.testTag("ops34_dept_chip_ceo")
                        )
                        uiState.departments.forEach { dept ->
                            FilterChip(
                                selected = selectedDeptId == dept.departmentId,
                                onClick = { selectedDeptId = dept.departmentId },
                                label = { Text("${dept.departmentName} (${dept.status})") },
                                modifier = Modifier.testTag("ops34_dept_chip_${dept.departmentId}")
                            )
                        }
                    }

                    Text("2. Execution Mode (Transparent Real vs Simulated)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !simulatedDryRun,
                            onClick = { simulatedDryRun = false },
                            label = { Text("Real Local Engine") },
                            modifier = Modifier.testTag("ops34_mode_real")
                        )
                        FilterChip(
                            selected = simulatedDryRun,
                            onClick = { simulatedDryRun = true },
                            label = { Text("Simulated Dry Run") },
                            modifier = Modifier.testTag("ops34_mode_simulated")
                        )
                    }

                    Text("3. Sensitive Action Governance Check", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedGovernanceGate == null,
                            onClick = { selectedGovernanceGate = null },
                            label = { Text("Standard Op") },
                            modifier = Modifier.testTag("ops34_gate_standard")
                        )
                        FilterChip(
                            selected = selectedGovernanceGate == OwnerApprovalCategory.PUBLIC_COMMITMENT_COMMUNICATION,
                            onClick = { selectedGovernanceGate = OwnerApprovalCategory.PUBLIC_COMMITMENT_COMMUNICATION },
                            label = { Text("Public Commitment") },
                            modifier = Modifier.testTag("ops34_gate_public_commitment")
                        )
                        FilterChip(
                            selected = selectedGovernanceGate == OwnerApprovalCategory.DESTRUCTIVE_DATABASE_OPERATION,
                            onClick = { selectedGovernanceGate = OwnerApprovalCategory.DESTRUCTIVE_DATABASE_OPERATION },
                            label = { Text("Destructive DB Op") },
                            modifier = Modifier.testTag("ops34_gate_destructive_db")
                        )
                    }

                    OutlinedTextField(
                        value = actionTitle,
                        onValueChange = { actionTitle = it },
                        label = { Text("Operation Title") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ops34_action_title_input")
                    )
                    OutlinedTextField(
                        value = instruction,
                        onValueChange = { instruction = it },
                        label = { Text("Execution Instruction") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ops34_action_instruction_input")
                    )

                    Button(
                        onClick = {
                            viewModel.executeDepartmentOp(
                                departmentId = selectedDeptId,
                                title = actionTitle,
                                instruction = instruction,
                                simulatedDryRun = simulatedDryRun,
                                approvalCategory = selectedGovernanceGate
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ops34_launch_exec_button")
                    ) {
                        Text(if (simulatedDryRun) "Run Simulated Dry-Run" else "Execute Real Department Operation")
                    }
                }
            }
        }

        item {
            Text(
                text = "Execution Audit Ledger (${uiState.executionRuns.size} runs)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (uiState.executionRuns.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Text(
                        text = "No department execution runs yet. Launch an operation above to record real or simulated execution results with retry tracking.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        items(uiState.executionRuns, key = { it.runId }) { run ->
            val badgeLabel = runCatching { ExecutionType.valueOf(run.executionType).badgeLabel }
                .getOrDefault(run.executionType)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.testTag("ops34_run_card_${run.runId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "${run.departmentName}: ${run.actionTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = run.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "$badgeLabel • Retries: ${run.retryCount}/${run.maxRetries} • ${run.durationMs}ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(text = run.resultSummary, style = MaterialTheme.typography.bodySmall)
                    run.errorSummary?.let { err ->
                        Text(
                            text = "Error: $err",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialOAuthIntegrationTab(
    uiState: Operations34UiState,
    viewModel: Operations34ViewModel
) {
    val backendUrls = remember { mutableStateMapOf<String, String>() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ops34_social_oauth_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Official Social Media OAuth 2.0 + PKCE Center",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Supports YouTube, Facebook, Instagram, TikTok, X, and LinkedIn. Zero raw OAuth access/refresh tokens are stored on device. Owner approval is mandatory before publishing or spending ad budget.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        items(uiState.socialIntegrations, key = { it.platformId }) { item ->
            val currentUrl = backendUrls[item.platformId] ?: item.backendOAuthBaseUrl
            Card(modifier = Modifier.testTag("ops34_social_card_${item.platformId}")) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = item.connectionStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.connectionStatus == "VERIFIED_CONNECTED") {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text("Account: ${item.accountHandle}", style = MaterialTheme.typography.bodySmall)
                    Text("Scopes: ${item.requiredScopesCsv}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Official Auth: ${item.officialOAuthAuthorizeUrl}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "Verified Metrics -> Followers: ${item.verifiedFollowersCount} • Views: ${item.verifiedViewsCount} • Posts: ${item.verifiedPostsCount}",
                        style = MaterialTheme.typography.labelSmall
                    )

                    OutlinedTextField(
                        value = currentUrl,
                        onValueChange = { backendUrls[item.platformId] = it },
                        label = { Text("HTTPS Backend OAuth Base URL") },
                        placeholder = { Text("https://api.yourdomain.com/oauth/${item.platformId}") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ops34_social_url_${item.platformId}")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.startSocialOAuth(item.platformId, currentUrl) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ops34_social_init_${item.platformId}")
                        ) {
                            Text("Init OAuth", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.verifySocialOAuth(item.platformId) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ops34_social_verify_${item.platformId}")
                        ) {
                            Text("Verify", maxLines = 1)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.syncSocialAnalytics(item.platformId) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ops34_social_sync_${item.platformId}")
                        ) {
                            Text("Sync Analytics", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.revokeSocialOAuth(item.platformId) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ops34_social_revoke_${item.platformId}")
                        ) {
                            Text("Revoke", maxLines = 1)
                        }
                    }

                    item.lastErrorSummary?.let { err ->
                        Text(
                            text = "Note: $err",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
