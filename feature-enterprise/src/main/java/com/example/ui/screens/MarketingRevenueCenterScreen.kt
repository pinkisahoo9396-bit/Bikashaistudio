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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.marketing29.AdCreativeFormat
import com.example.marketing29.CustomerSegment
import com.example.marketing29.MarketingCenterUiState
import com.example.marketing29.MarketingPlatformId
import com.example.marketing29.MarketingViewModel
import com.example.marketing29.Phase29Catalog
import com.example.marketing29.PlatformAuthStatus
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketingRevenueCenterScreen(
    onBack: () -> Unit,
    onOpenAiCeoCenter: () -> Unit = {},
    injectedViewModel: MarketingViewModel? = null
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val viewModel = remember(injectedViewModel) { injectedViewModel ?: MarketingViewModel(context) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabTitles = listOf("Revenue & BI", "Campaigns & Ads", "CRM Leads", "Billing & Plans", "Owner Controls")
    val tabIcons = listOf(
        Icons.Default.AccountBalance,
        Icons.Default.Campaign,
        Icons.Default.Contacts,
        Icons.Default.Payments,
        Icons.Default.Security
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Global Marketing & Revenue Engine",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Phase 29 • Owner: ${uiState.policy.ownerName} • Verified Actual Ledger",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("marketing_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                    NavigationRail(modifier = Modifier.fillMaxHeight().testTag("marketing_tablet_nav_rail")) {
                        tabTitles.forEachIndexed { idx, title ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tabIcons[idx], contentDescription = title) },
                                label = { Text(title, maxLines = 1) },
                                modifier = Modifier.testTag("marketing_tab_$idx")
                            )
                        }
                    }
                    MarketingTabBody(
                        selectedTab = selectedTab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenAiCeoCenter = onOpenAiCeoCenter,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 12.dp,
                        modifier = Modifier.testTag("marketing_phone_tab_row")
                    ) {
                        tabTitles.forEachIndexed { idx, title ->
                            Tab(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                text = { Text(title) },
                                modifier = Modifier.testTag("marketing_tab_$idx")
                            )
                        }
                    }
                    MarketingTabBody(
                        selectedTab = selectedTab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenAiCeoCenter = onOpenAiCeoCenter,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun MarketingTabBody(
    selectedTab: Int,
    uiState: MarketingCenterUiState,
    viewModel: MarketingViewModel,
    onOpenAiCeoCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(horizontal = 12.dp)) {
        // Global Campaign Pause / Stop Bar
        Surface(
            color = if (uiState.policy.campaignsStopped) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { viewModel.togglePauseCampaigns(!uiState.policy.campaignsPaused) },
                    modifier = Modifier.weight(1f).testTag("marketing_pause_campaigns_button")
                ) {
                    Text(if (uiState.policy.campaignsPaused) "Resume Ads" else "Pause Ads")
                }
                Button(
                    onClick = { viewModel.toggleStopCampaigns(!uiState.policy.campaignsStopped) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).testTag("marketing_stop_campaigns_button")
                ) {
                    Text(if (uiState.policy.campaignsStopped) "Clear Stop" else "Stop All Ads")
                }
            }
        }

        uiState.statusBanner?.let { banner ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("marketing_status_banner")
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
            0 -> MarketingRevenueDashboardTab(uiState, onOpenAiCeoCenter)
            1 -> MarketingCampaignsAndAdsTab(uiState, viewModel)
            2 -> MarketingCustomerCrmTab(uiState, viewModel)
            3 -> MarketingBillingAndPlansTab(uiState, viewModel)
            else -> MarketingOwnerControlsTab(uiState, viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarketingRevenueDashboardTab(
    uiState: MarketingCenterUiState,
    onOpenAiCeoCenter: () -> Unit
) {
    val m = uiState.metrics
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("marketing_dashboard_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("VERIFIED REVENUE & PROFITABILITY DASHBOARD", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Honesty Policy: Only cryptographically verified payment webhooks count toward revenue. Zero simulated revenue is reported as actual.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiChip("Verified Revenue", "$${String.format(Locale.US, "%.2f", m.verifiedTotalRevenueUsd)}")
                        KpiChip("MRR", "$${String.format(Locale.US, "%.2f", m.verifiedMrrUsd)}")
                        KpiChip("Net Revenue", "$${String.format(Locale.US, "%.2f", m.verifiedNetRevenueUsd)}")
                        KpiChip("New Customers", "${m.verifiedNewCustomers}")
                        KpiChip("Sub Conversions", "${m.verifiedSubscriptionConversions}")
                        KpiChip("Refunds", "$${String.format(Locale.US, "%.2f", m.verifiedRefundsUsd)}")
                        KpiChip("Ad Spend", "$${String.format(Locale.US, "%.2f", m.verifiedAdExpensesUsd)}")
                        KpiChip("API + Op Costs", "$${String.format(Locale.US, "%.2f", m.verifiedApiCostsUsd + m.verifiedOperatingCostsUsd)}")
                        KpiChip("ROAS", m.verifiedRoas?.let { String.format(Locale.US, "%.2fx", it) } ?: "N/A")
                        KpiChip("CAC", m.verifiedCustomerAcquisitionCostUsd?.let { "$${String.format(Locale.US, "%.2f", it)}" } ?: "N/A")
                        KpiChip("Conv Rate", "${String.format(Locale.US, "%.1f", m.verifiedConversionRatePercent)}%")
                    }
                    OutlinedButton(
                        onClick = onOpenAiCeoCenter,
                        modifier = Modifier.fillMaxWidth().testTag("marketing_open_ai_ceo_button")
                    ) {
                        Text("Open BIKASH AI CEO Supreme Command Center")
                    }
                }
            }
        }

        item {
            Text("AI Campaign Optimization Insights", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(uiState.recommendations, key = { it.title }) { rec ->
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(rec.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(rec.rationale, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (rec.requiresOwnerApproval) "Owner approval required before spend/policy changes" else "Organic / Routine Recommendation",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            Text("Global Marketing Intelligence (Multi-Country & Currency)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(Phase29Catalog.internationalMarkets, key = { it.countryCode }) { market ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${market.countryName} (${market.countryCode})", fontWeight = FontWeight.Bold)
                        Text("Languages: ${market.primaryLanguages.joinToString()}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("${market.currency} • ${(market.priceMultiplier * 100).toInt()}% PPP", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarketingCampaignsAndAdsTab(
    uiState: MarketingCenterUiState,
    viewModel: MarketingViewModel
) {
    var title by remember { mutableStateOf("ADYA Supreme Cinema Global Launch") }
    var selectedPlatform by remember { mutableStateOf(MarketingPlatformId.YOUTUBE) }
    var selectedFormat by remember { mutableStateOf(AdCreativeFormat.CINEMATIC_PROMO_VIDEO) }
    var selectedLanguage by remember { mutableStateOf("Hindi") }
    var budgetText by remember { mutableStateOf("0") }
    var discountText by remember { mutableStateOf("0") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("marketing_campaigns_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AI Advertisement Creation & Scheduler", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Campaign Title") },
                        modifier = Modifier.fillMaxWidth().testTag("campaign_title_input")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Hindi", "English", "Odia", "Spanish").forEach { lang ->
                            FilterChip(
                                selected = selectedLanguage == lang,
                                onClick = { selectedLanguage = lang },
                                label = { Text(lang) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MarketingPlatformId.entries.forEach { platform ->
                            FilterChip(
                                selected = selectedPlatform == platform,
                                onClick = { selectedPlatform = platform },
                                label = { Text(platform.displayName) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdCreativeFormat.entries.forEach { format ->
                            FilterChip(
                                selected = selectedFormat == format,
                                onClick = { selectedFormat = format },
                                label = { Text(format.displayName) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = budgetText,
                            onValueChange = { budgetText = it },
                            label = { Text("Ad Budget (USD)") },
                            modifier = Modifier.weight(1f).testTag("campaign_budget_input")
                        )
                        OutlinedTextField(
                            value = discountText,
                            onValueChange = { discountText = it },
                            label = { Text("Discount %") },
                            modifier = Modifier.weight(1f).testTag("campaign_discount_input")
                        )
                    }
                    Button(
                        onClick = {
                            viewModel.createCampaign(
                                title = title,
                                platformId = selectedPlatform.id,
                                adFormat = selectedFormat,
                                language = selectedLanguage,
                                targetCountry = if (selectedLanguage == "Hindi" || selectedLanguage == "Odia") "India" else "Global",
                                targetCurrency = if (selectedLanguage == "Hindi" || selectedLanguage == "Odia") "INR" else "USD",
                                segment = CustomerSegment.CREATOR_PRO,
                                budgetUsd = budgetText.toDoubleOrNull() ?: 0.0,
                                discountPercent = discountText.toDoubleOrNull() ?: 0.0
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("create_ai_ad_campaign_button")
                    ) {
                        Text("Generate AI Ad Creative & Schedule")
                    }
                }
            }
        }

        item {
            Text("8 Supported Marketing & Ad Platforms (Honest OAuth Status)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(uiState.platforms, key = { it.platformId }) { platform ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(platform.displayName, fontWeight = FontWeight.Bold)
                        Text(PlatformAuthStatus.fromStored(platform.authorizationStatus).displayLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text("Daily Cap: ${platform.publishedTodayCount}/${platform.dailyPublishLimit} • ${platform.policySummary}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            Text("Campaign Queue (${uiState.campaigns.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(uiState.campaigns, key = { it.campaignId }) { camp ->
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${camp.title} (${camp.language})", fontWeight = FontWeight.Bold)
                    Text("${camp.creativeHeadline}", style = MaterialTheme.typography.bodySmall)
                    Text("Status: ${camp.status} • Budget: $${camp.plannedBudgetUsd} • Provenance: ${camp.dataProvenance}", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (camp.requiresOwnerApproval && !camp.ownerApproved) {
                            Button(
                                onClick = { viewModel.approveCampaign(camp.campaignId) },
                                modifier = Modifier.testTag("approve_campaign_${camp.campaignId}")
                            ) {
                                Text("Owner Approve")
                            }
                        }
                        OutlinedButton(
                            onClick = { viewModel.publishCampaign(camp.campaignId) },
                            modifier = Modifier.testTag("publish_campaign_${camp.campaignId}")
                        ) {
                            Text("Publish via OAuth")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketingCustomerCrmTab(
    uiState: MarketingCenterUiState,
    viewModel: MarketingViewModel
) {
    var name by remember { mutableStateOf("Aarav Productions") }
    var contact by remember { mutableStateOf("inquiries@aaravfilms.example") }
    var country by remember { mutableStateOf("India") }
    var consentGranted by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("marketing_crm_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Consent-Based Customer Acquisition CRM", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Lead / Studio Name") }, modifier = Modifier.fillMaxWidth().testTag("lead_name_input"))
                    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Inquiry Contact") }, modifier = Modifier.fillMaxWidth().testTag("lead_contact_input"))
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Explicit Marketing Consent Granted", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = consentGranted, onCheckedChange = { consentGranted = it }, modifier = Modifier.testTag("lead_consent_switch"))
                    }
                    Button(
                        onClick = {
                            viewModel.captureLead(name, contact, "Filmmaker", CustomerSegment.STUDIO_AGENCY, country, "Hindi", MarketingPlatformId.YOUTUBE.id, consentGranted)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("capture_lead_button")
                    ) {
                        Text("Capture Customer Inquiry")
                    }
                }
            }
        }

        items(uiState.leads, key = { it.leadId }) { lead ->
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${lead.fullName} (${lead.country})", fontWeight = FontWeight.Bold)
                    Text("Stage: ${lead.stage} • Consent: ${lead.consentGranted} • Follow-ups: ${lead.followUpCount}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.sendLeadFollowUp(lead.leadId) }) { Text("Permitted Follow-Up") }
                        OutlinedButton(onClick = { viewModel.optOutLead(lead.leadId) }) { Text("Opt Out") }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketingBillingAndPlansTab(
    uiState: MarketingCenterUiState,
    viewModel: MarketingViewModel
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("marketing_billing_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Secure Billing & Webhook Architecture", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Zero raw card numbers or CVV are ever stored in this app. Checkout sessions and revenue confirmations require verified HMAC-SHA256 webhooks from your HTTPS payment server.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Text("9 Monetization Models (A–I)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(uiState.plans, key = { it.planId }) { plan ->
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${plan.modelCode}. ${plan.modelName} (${plan.billingCycle})", fontWeight = FontWeight.Bold)
                    Text(plan.description, style = MaterialTheme.typography.bodySmall)
                    Text("USD $${plan.priceUsd} • INR ₹${plan.priceInr} • EUR €${plan.priceEur} • Max Auto Discount: ${plan.maxApprovedDiscountPercent}%", style = MaterialTheme.typography.labelSmall)
                    OutlinedButton(
                        onClick = { viewModel.requestCheckout(plan.planId, "USD", "Studio Buyer") },
                        modifier = Modifier.testTag("checkout_plan_${plan.modelCode}")
                    ) {
                        Text("Request Secure Checkout")
                    }
                }
            }
        }

        item {
            HorizontalDivider()
            Text("Verified Ledger & Invoices (${uiState.revenueRecords.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(uiState.revenueRecords, key = { it.recordId }) { rec ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("${rec.invoiceNumber} • ${rec.recordType} • $${String.format(Locale.US, "%.2f", rec.grossAmountUsd)}", fontWeight = FontWeight.Bold)
                    Text("${rec.customerLabel} • ${rec.verificationStatus}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun MarketingOwnerControlsTab(
    uiState: MarketingCenterUiState,
    viewModel: MarketingViewModel
) {
    var budgetCapText by remember(uiState.policy.monthlyAdBudgetLimitUsd) { mutableStateOf(uiState.policy.monthlyAdBudgetLimitUsd.toString()) }
    var alertPctText by remember(uiState.policy.spendingAlertThresholdPercent) { mutableStateOf(uiState.policy.spendingAlertThresholdPercent.toString()) }
    var maxDiscText by remember(uiState.policy.maxAutoDiscountPercent) { mutableStateOf(uiState.policy.maxAutoDiscountPercent.toString()) }
    var marketingUrl by remember(uiState.policy.trustedMarketingBackendUrl) { mutableStateOf(uiState.policy.trustedMarketingBackendUrl) }
    var billingUrl by remember(uiState.policy.trustedBillingBackendUrl) { mutableStateOf(uiState.policy.trustedBillingBackendUrl) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("marketing_owner_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Owner Financial Limits — ${uiState.policy.ownerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = budgetCapText, onValueChange = { budgetCapText = it }, label = { Text("Monthly Ad Budget Limit (USD)") }, modifier = Modifier.fillMaxWidth().testTag("owner_budget_limit_input"))
                    OutlinedTextField(value = alertPctText, onValueChange = { alertPctText = it }, label = { Text("Spending Alert Threshold (%)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = maxDiscText, onValueChange = { maxDiscText = it }, label = { Text("Max Approved Auto Discount (%)") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            viewModel.updateBudgetPolicy(
                                limitUsd = budgetCapText.toDoubleOrNull() ?: 500.0,
                                alertPercent = alertPctText.toIntOrNull() ?: 80,
                                maxDiscount = maxDiscText.toDoubleOrNull() ?: 10.0
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_owner_budget_policy_button")
                    ) {
                        Text("Save Financial Limits")
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("HTTPS OAuth & Payment Backend URLs (Zero Keys in App)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = marketingUrl, onValueChange = { marketingUrl = it }, label = { Text("HTTPS Marketing OAuth Backend URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = billingUrl, onValueChange = { billingUrl = it }, label = { Text("HTTPS Billing & Webhook Backend URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = { viewModel.saveBackendUrls(marketingUrl, billingUrl) },
                        modifier = Modifier.fillMaxWidth().testTag("save_marketing_backends_button")
                    ) {
                        Text("Validate & Save HTTPS Backends")
                    }
                }
            }
        }

        item {
            Text("Marketing & Financial Activity Log (${uiState.auditLogs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(uiState.auditLogs, key = { it.logId }) { log ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("[${log.severity}] ${log.action} • ${log.actor}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(log.summary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun KpiChip(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.widthIn(min = 104.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}
