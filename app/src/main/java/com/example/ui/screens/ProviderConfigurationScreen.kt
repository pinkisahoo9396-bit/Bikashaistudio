package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.BudgetProtectionConfig
import com.example.ai.providers.LiveProviderStatus
import com.example.ai.providers.ManagedProviderEntry
import com.example.ai.providers.ProviderCategory
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.components.GeminiProbeDiagnosticCard
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProviderConfigurationScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshProviderControlCenter()
    }

    val catalog by viewModel.providerControlCatalog.collectAsState()
    val availabilityEntries by viewModel.providerAvailability.collectAsState()
    val noKeySummary by viewModel.noKeyModeSummary.collectAsState()
    val budgetConfig by viewModel.budgetProtectionConfig.collectAsState()
    val usageSummary by viewModel.apiUsageSummary.collectAsState()
    val feedback by viewModel.providerControlFeedback.collectAsState()
    val geminiDiagnosticReport by viewModel.geminiProbeDiagnostic.collectAsState()
    val isTestingGemini by viewModel.isTestingGeminiProvider.collectAsState()
    val listState = rememberLazyListState()

    LaunchedEffect(geminiDiagnosticReport?.timestampEpochMs) {
        if (geminiDiagnosticReport != null) {
            listState.animateScrollToItem(0)
        }
    }

    var selectedCategory by remember { mutableStateOf<ProviderCategory?>(null) }
    var editingProvider by remember { mutableStateOf<ManagedProviderEntry?>(null) }
    var showAddCustomDialog by remember { mutableStateOf(false) }

    val filteredCatalog = remember(catalog, selectedCategory) {
        if (selectedCategory == null) catalog else catalog.filter { it.category == selectedCategory }
    }

    val connectedCount = remember(catalog) { catalog.count { it.status == LiveProviderStatus.CONNECTED } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (connectedCount > 0) NeonEmerald else CinemaGold)
                            )
                            Text(
                                text = "AI PROVIDER CONTROL CENTER",
                                color = CinemaGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                        Text(
                            text = "$connectedCount/${catalog.size} Connected • Keystore AES-256-GCM + App Check",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("provider_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Dashboard", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshProviderControlCenter() },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("refresh_providers_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh providers", tint = NeonCyan)
                    }
                    IconButton(
                        onClick = { showAddCustomDialog = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("add_custom_provider_button")
                    ) {
                        Icon(Icons.Default.AddCircle, contentDescription = "Add Custom Provider", tint = CinemaGold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = StudioBackground)
            )
        },
        containerColor = StudioBackground,
        modifier = modifier
            .fillMaxSize()
            .testTag("provider_configuration_screen")
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!feedback.isNullOrBlank()) {
                item {
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("provider_feedback_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = feedback.orEmpty(),
                                color = TextPrimary,
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.clearProviderControlFeedback() },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = TextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // No-Key Development Mode & Verified Provider Availability Card
            item {
                NoKeyStarterAvailabilityCard(
                    summary = noKeySummary,
                    entries = availabilityEntries,
                    isTestingGemini = isTestingGemini,
                    onTestGemini = {
                        viewModel.testProviderAvailability(
                            com.example.ai.providers.ManagedStudioProvider.GEMINI
                        )
                    },
                    onCancelTest = { viewModel.cancelGeminiProbe() }
                )
            }

            // Live Gemini Stack Trace & Root-Cause Diagnostic Component
            geminiDiagnosticReport?.let { report ->
                item(key = "gemini_probe_diagnostic_card") {
                    GeminiProbeDiagnosticCard(
                        report = report,
                        isTesting = isTestingGemini,
                        onRetry = {
                            viewModel.testProviderAvailability(
                                com.example.ai.providers.ManagedStudioProvider.GEMINI
                            )
                        },
                        onClear = { viewModel.clearGeminiProbeDiagnostic() }
                    )
                }
            }

            // Budget & Cost Protection Card
            item {
                BudgetProtectionCard(
                    config = budgetConfig,
                    spentUsd = usageSummary.totalCostUsd,
                    totalRequests = usageSummary.totalRequests,
                    totalTokens = usageSummary.totalPromptTokens + usageSummary.totalCompletionTokens,
                    onUpdate = { viewModel.updateBudgetProtection(it) }
                )
            }

            // Category Filters (A - F)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "PROVIDER CATEGORIES (A–F)",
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
                        CategoryFilterChip(
                            label = "All (${catalog.size})",
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            tag = "filter_cat_all"
                        )
                        ProviderCategory.entries.forEach { cat ->
                            val count = catalog.count { it.category == cat }
                            CategoryFilterChip(
                                label = "${cat.code}: ${cat.displayName} ($count)",
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                tag = "filter_cat_${cat.code.lowercase()}"
                            )
                        }
                    }
                }
            }

            // Provider Cards
            items(filteredCatalog, key = { it.providerId }) { entry ->
                val isEntryTesting = entry.status == LiveProviderStatus.TESTING ||
                    (entry.isFirebaseManaged && isTestingGemini && entry.providerId.contains("gemini", ignoreCase = true))
                ProviderControlCard(
                    entry = entry,
                    isTesting = isEntryTesting,
                    onTest = { viewModel.testLiveProviderConnection(entry.providerId) },
                    onConfigure = { editingProvider = entry },
                    onSetDefault = { viewModel.setDefaultProviderForCategory(entry.category, entry.providerId) },
                    onToggleEnabled = { enabled -> viewModel.toggleProviderEnabled(entry.providerId, enabled) },
                    onRemove = { viewModel.removeProviderConfiguration(entry.providerId) }
                )
            }
        }
    }

    editingProvider?.let { target ->
        ConfigureCredentialsDialog(
            entry = target,
            onDismiss = { editingProvider = null },
            onSave = { rawKey, endpoint ->
                viewModel.saveProviderConfig(
                    providerId = target.providerId,
                    apiKey = rawKey,
                    endpointUrl = endpoint,
                    isEnabled = true
                )
                editingProvider = null
            }
        )
    }

    if (showAddCustomDialog) {
        AddCustomProviderDialog(
            onDismiss = { showAddCustomDialog = false },
            onAdd = { name, category, model, endpoint, rawKey, pricing ->
                viewModel.addCustomProvider(
                    name = name,
                    category = category,
                    engineModel = model,
                    endpointUrl = endpoint,
                    rawApiKey = rawKey,
                    pricingLabel = pricing
                )
                showAddCustomDialog = false
            }
        )
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        color = if (selected) CinemaGold else StudioCardBackground,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) CinemaGold else StudioCardBorder),
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                color = if (selected) StudioBackground else TextPrimary,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun BudgetProtectionCard(
    config: BudgetProtectionConfig,
    spentUsd: Double,
    totalRequests: Int,
    totalTokens: Long,
    onUpdate: (BudgetProtectionConfig) -> Unit
) {
    Surface(
        color = StudioCardBackground,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth().testTag("budget_protection_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(18.dp))
                    Text(
                        text = "COST & BUDGET PROTECTION",
                        color = NeonEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
                Text(
                    text = "Est. $${"%.3f".format(spentUsd)} / $${"%.2f".format(config.monthlyBudgetUsd)}",
                    color = CinemaGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "Requests: $totalRequests/${config.dailyRequestLimit} daily cap • Tokens logged: $totalTokens • Duplicate guard: ${config.duplicateWindowMs / 1000}s window",
                color = TextSecondary,
                fontSize = 11.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Require approval before paid cloud API calls", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                Switch(
                    checked = config.requireUserApprovalForPaidCloud,
                    onCheckedChange = { onUpdate(config.copy(requireUserApprovalForPaidCloud = it)) },
                    modifier = Modifier.testTag("paid_approval_switch")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10.0 to "$10 Cap", 25.0 to "$25 Cap", 100.0 to "$100 Cap").forEach { (cap, label) ->
                    val isSelected = kotlin.math.abs(config.monthlyBudgetUsd - cap) < 0.1
                    OutlinedButton(
                        onClick = { onUpdate(config.copy(monthlyBudgetUsd = cap)) },
                        border = BorderStroke(1.dp, if (isSelected) CinemaGold else StudioCardBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                    ) {
                        Text(label, color = if (isSelected) CinemaGold else TextSecondary, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderControlCard(
    entry: ManagedProviderEntry,
    isTesting: Boolean = false,
    onTest: () -> Unit,
    onConfigure: () -> Unit,
    onSetDefault: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onRemove: () -> Unit
) {
    val statusColor = when (entry.status) {
        LiveProviderStatus.CONNECTED -> NeonEmerald
        LiveProviderStatus.NOT_TESTED -> CyberCyan
        LiveProviderStatus.NOT_CONFIGURED -> NeonAmber
        LiveProviderStatus.TESTING -> NeonCyan
        LiveProviderStatus.FAILED -> KineRed
        LiveProviderStatus.UNAVAILABLE -> TextMuted
    }

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (entry.isDefaultForCategory) 1.5.dp else 1.dp,
            color = if (entry.isDefaultForCategory) CinemaGold else StudioCardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("provider_control_card_${entry.providerId}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = entry.name,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.isDefaultForCategory) {
                            Surface(color = CinemaGold.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                Text(
                                    text = "DEFAULT",
                                    color = CinemaGold,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${entry.category.code}: ${entry.category.displayName} • ${entry.engineModel}",
                        color = NeonCyan,
                        fontSize = 10.sp
                    )
                }

                Switch(
                    checked = entry.isEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("toggle_provider_${entry.providerId}")
                )
            }

            // Status Badge + Credential Badge Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = statusColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (entry.status == LiveProviderStatus.TESTING) {
                            CircularProgressIndicator(
                                color = statusColor,
                                strokeWidth = 1.5.dp,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        Text(
                            text = entry.status.label,
                            color = statusColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = entry.maskedCredential,
                        color = TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (entry.pricingLabel.isNotBlank()) {
                    Text(
                        text = entry.pricingLabel,
                        color = CinemaGold,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(
                text = entry.statusMessage,
                color = if (entry.status == LiveProviderStatus.FAILED) KineRed else TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            if (entry.endpointUrl.isNotBlank()) {
                Text(
                    text = "Endpoint: ${entry.endpointUrl}",
                    color = TextMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val lastTestedAt = entry.lastTestedAt
            if (lastTestedAt != null) {
                val formattedTime = remember(lastTestedAt) {
                    SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(lastTestedAt))
                }
                Text(
                    text = "Last checked at $formattedTime",
                    color = TextMuted,
                    fontSize = 9.sp
                )
            }

            if (entry.capabilities.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    entry.capabilities.take(4).forEach { cap ->
                        Surface(
                            color = StudioBackground,
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(0.5.dp, StudioCardBorder)
                        ) {
                            Text(
                                text = cap,
                                color = TextMuted,
                                fontSize = 9.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Action Buttons (48dp height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onTest,
                    enabled = !isTesting,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold.copy(alpha = 0.2f)),
                    border = BorderStroke(1.dp, CinemaGold),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("test_provider_${entry.providerId}")
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            color = CinemaGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Testing...", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.NetworkCheck, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Test", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (!entry.isFirebaseManaged && !entry.isLocalOnDevice) {
                    Button(
                        onClick = onConfigure,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.16f)),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("configure_provider_${entry.providerId}")
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Configure", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (!entry.isDefaultForCategory) {
                    OutlinedButton(
                        onClick = onSetDefault,
                        border = BorderStroke(1.dp, StudioCardBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("set_default_${entry.providerId}")
                    ) {
                        Text("Default", color = TextPrimary, fontSize = 11.sp)
                    }
                }

                if (!entry.isFirebaseManaged && !entry.isLocalOnDevice && (entry.hasEncryptedCredential || entry.isCustomProvider)) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("remove_provider_${entry.providerId}")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove credentials", tint = KineRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfigureCredentialsDialog(
    entry: ManagedProviderEntry,
    onDismiss: () -> Unit,
    onSave: (rawKey: String, endpointUrl: String) -> Unit
) {
    var apiKey by remember(entry.providerId) { mutableStateOf("") }
    var endpoint by remember(entry.providerId) { mutableStateOf(entry.endpointUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = {
            Text("Configure ${entry.name}", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = entry.configInstructions,
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = { Text("Authorized HTTPS Backend Proxy URL") },
                    placeholder = { Text("https://your-backend.example/v1/generate") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_endpoint_input")
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Bearer API Key / Service Token") },
                    placeholder = {
                        Text(if (entry.hasEncryptedCredential) "Leave blank to keep ${entry.maskedCredential}" else "Stored in Android Keystore AES-256-GCM")
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_apikey_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(apiKey, endpoint) },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("dialog_save_credentials")
            ) {
                Text("Save Encrypted", color = StudioBackground, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun AddCustomProviderDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, category: ProviderCategory, model: String, endpoint: String, rawKey: String, pricing: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ProviderCategory.VIDEO) }
    var model by remember { mutableStateOf("") }
    var endpoint by remember { mutableStateOf("") }
    var rawKey by remember { mutableStateOf("") }
    var pricing by remember { mutableStateOf("Custom HTTPS API") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = {
            Text("Add Authorized AI Provider", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Category", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProviderCategory.entries.forEach { cat ->
                        val sel = cat == selectedCategory
                        Surface(
                            color = if (sel) CinemaGold else StudioSurfaceVariant,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.clickable { selectedCategory = cat }
                        ) {
                            Text(
                                text = "${cat.code}: ${cat.displayName}",
                                color = if (sel) StudioBackground else TextPrimary,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Provider Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model ID") },
                    placeholder = { Text("e.g. veo-2 / eleven_multilingual_v2") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = { Text("HTTPS Backend Endpoint URL") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rawKey,
                    onValueChange = { rawKey = it },
                    label = { Text("Bearer Token / Secret") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pricing,
                    onValueChange = { pricing = it },
                    label = { Text("Pricing Info (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, selectedCategory, model, endpoint, rawKey, pricing) },
                enabled = name.isNotBlank() && endpoint.startsWith("https://", ignoreCase = true),
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Add Provider", color = StudioBackground, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun NoKeyStarterAvailabilityCard(
    summary: com.example.ai.providers.NoKeyModeSummary,
    entries: List<com.example.ai.providers.ProviderAvailabilityEntry>,
    isTestingGemini: Boolean,
    onTestGemini: () -> Unit,
    onCancelTest: () -> Unit = {}
) {
    var elapsedSeconds by remember { mutableStateOf(0) }
    LaunchedEffect(isTestingGemini) {
        if (isTestingGemini) {
            elapsedSeconds = 0
            while (true) {
                delay(1_000L)
                elapsedSeconds += 1
            }
        } else {
            elapsedSeconds = 0
        }
    }

    val geminiEntry = entries.firstOrNull {
        it.provider == com.example.ai.providers.ManagedStudioProvider.GEMINI
    }
    val geminiColor = when (geminiEntry?.status) {
        com.example.ai.providers.ProviderAvailabilityStatus.READY -> NeonEmerald
        com.example.ai.providers.ProviderAvailabilityStatus.NOT_TESTED -> CyberCyan
        com.example.ai.providers.ProviderAvailabilityStatus.OFFLINE -> NeonAmber
        com.example.ai.providers.ProviderAvailabilityStatus.CONNECTION_FAILED -> KineRed
        else -> TextMuted
    }

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("no_key_starter_availability_card")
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
                Text(
                    text = "NO-KEY DEVELOPMENT MODE",
                    color = NeonCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
                Surface(
                    color = NeonEmerald.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "${summary.localFeaturesCount} LOCAL TOOLS READY",
                        color = NeonEmerald,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = "Local On-Device (No Keys Required): Story Architecture, Screenplay Editor, Character Profiles, Consistency Structures, World Building UI, Storyboard Editor, Scene Management, Room Persistence & Timeline UI work offline without purchasing any API keys.",
                color = TextSecondary,
                fontSize = 10.sp
            )

            HorizontalDivider(color = StudioCardBorder, thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gemini (Firebase AI Logic — No API Key Needed)",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isTestingGemini) {
                            "TESTING STREAMING CONNECTION (${elapsedSeconds}s / 30s)..."
                        } else {
                            geminiEntry?.status?.label ?: "CONFIGURED — NOT TESTED"
                        },
                        color = if (isTestingGemini) NeonCyan else geminiColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    val detail = geminiEntry?.detailMessage
                    if (!detail.isNullOrBlank()) {
                        Text(
                            text = detail,
                            color = if (geminiEntry.status == com.example.ai.providers.ProviderAvailabilityStatus.CONNECTION_FAILED) {
                                KineRed
                            } else {
                                TextSecondary
                            },
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                if (isTestingGemini) {
                    OutlinedButton(
                        onClick = onCancelTest,
                        border = BorderStroke(1.dp, KineRed.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("cancel_gemini_availability_button")
                    ) {
                        CircularProgressIndicator(
                            color = CinemaGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Cancel (${elapsedSeconds}s)", color = KineRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = onTestGemini,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("test_gemini_availability_button")
                    ) {
                        Text("Test Gemini", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            val unconfigured3p = entries.filter {
                it.requiresThirdPartyKey &&
                    it.status == com.example.ai.providers.ProviderAvailabilityStatus.API_NOT_CONFIGURED
            }
            if (unconfigured3p.isNotEmpty()) {
                Text(
                    text = "Optional 3P Providers (API NOT CONFIGURED): ${unconfigured3p.joinToString(", ") { it.provider.displayName }}. Credentials are only requested if you explicitly configure one below.",
                    color = NeonAmber,
                    fontSize = 9.sp
                )
            }
        }
    }
}
