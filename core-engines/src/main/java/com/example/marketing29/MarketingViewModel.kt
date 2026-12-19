package com.example.marketing29

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.CustomerLeadEntity
import com.example.data.local.MarketingAuditLogEntity
import com.example.data.local.MarketingCampaignEntity
import com.example.data.local.MarketingOwnerPolicyEntity
import com.example.data.local.MarketingPlatformAccountEntity
import com.example.data.local.MonetizationPlanEntity
import com.example.data.local.VerifiedRevenueRecordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MarketingCenterUiState(
    val platforms: List<MarketingPlatformAccountEntity> = emptyList(),
    val campaigns: List<MarketingCampaignEntity> = emptyList(),
    val leads: List<CustomerLeadEntity> = emptyList(),
    val plans: List<MonetizationPlanEntity> = emptyList(),
    val revenueRecords: List<VerifiedRevenueRecordEntity> = emptyList(),
    val policy: MarketingOwnerPolicyEntity = MarketingOwnerPolicyEntity(),
    val auditLogs: List<MarketingAuditLogEntity> = emptyList(),
    val metrics: VerifiedRevenueDashboardMetrics = VerifiedRevenueDashboardMetrics(),
    val recommendations: List<CampaignOptimizationRecommendation> = emptyList(),
    val statusBanner: String? = null,
    val isBusy: Boolean = false
)

class MarketingViewModel(
    context: Context,
    database: CinemaAppDatabase = CinemaAppDatabase.getDatabase(context),
    private val engine: MarketingRevenueEngine = MarketingRevenueEngine(database)
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _isBusy = MutableStateFlow(false)

    private val coreFlow = combine(
        engine.observePlatforms(),
        engine.observeCampaigns(),
        engine.observeLeads(),
        engine.observePlans(),
        engine.observeRevenueRecords()
    ) { platforms, campaigns, leads, plans, records ->
        CoreMarketingData(platforms, campaigns, leads, plans, records)
    }

    val uiState: StateFlow<MarketingCenterUiState> = combine(
        coreFlow,
        engine.observeOwnerPolicy(),
        engine.observeAuditLogs(),
        _statusBanner,
        _isBusy
    ) { core, policyOrNull, logs, banner, busy ->
        val policy = policyOrNull ?: MarketingOwnerPolicyEntity()
        val metrics = engine.computeVerifiedMetricsFrom(core.records, core.leads, core.campaigns, policy)
        val recs = engine.generateOptimizationRecommendations(metrics, core.platforms, core.campaigns)
        MarketingCenterUiState(
            platforms = core.platforms,
            campaigns = core.campaigns,
            leads = core.leads,
            plans = core.plans,
            revenueRecords = core.records,
            policy = policy,
            auditLogs = logs,
            metrics = metrics,
            recommendations = recs,
            statusBanner = banner,
            isBusy = busy
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MarketingCenterUiState())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            engine.ensureInitialized()
        }
    }

    fun createCampaign(
        title: String,
        platformId: String,
        adFormat: AdCreativeFormat,
        language: String,
        targetCountry: String,
        targetCurrency: String,
        segment: CustomerSegment,
        budgetUsd: Double,
        discountPercent: Double
    ) = runAction {
        engine.createAiAdCampaign(
            title = title,
            platformId = platformId,
            adFormat = adFormat,
            language = language,
            targetCountry = targetCountry,
            targetCurrency = targetCurrency,
            audienceSegment = segment,
            plannedBudgetUsd = budgetUsd,
            discountPercentOffered = discountPercent
        ).message
    }

    fun approveCampaign(campaignId: String) = runAction {
        engine.approveCampaignByOwner(campaignId).message
    }

    fun publishCampaign(campaignId: String) = runAction {
        engine.publishScheduledCampaign(campaignId).message
    }

    fun captureLead(
        fullName: String,
        contactChannel: String,
        companyOrRole: String,
        segment: CustomerSegment,
        country: String,
        language: String,
        platformId: String,
        consentGranted: Boolean
    ) = runAction {
        engine.captureCustomerLead(
            fullName = fullName,
            contactChannel = contactChannel,
            companyOrRole = companyOrRole,
            segment = segment,
            country = country,
            preferredLanguage = language,
            sourcePlatformId = platformId,
            consentGranted = consentGranted
        ).message
    }

    fun sendLeadFollowUp(leadId: String) = runAction {
        engine.sendPermittedLeadFollowUp(leadId).message
    }

    fun optOutLead(leadId: String) = runAction {
        engine.optOutLead(leadId).message
    }

    fun togglePauseCampaigns(paused: Boolean) = runAction {
        engine.updateOwnerPolicy(campaignsPaused = paused).message
    }

    fun toggleStopCampaigns(stopped: Boolean) = runAction {
        engine.updateOwnerPolicy(campaignsStopped = stopped).message
    }

    fun updateBudgetPolicy(limitUsd: Double, alertPercent: Int, maxDiscount: Double) = runAction {
        engine.updateOwnerPolicy(
            monthlyAdBudgetLimitUsd = limitUsd,
            spendingAlertThresholdPercent = alertPercent,
            maxAutoDiscountPercent = maxDiscount
        ).message
    }

    fun saveBackendUrls(marketingUrl: String, billingUrl: String) = runAction {
        engine.updateOwnerPolicy(
            trustedMarketingBackendUrl = marketingUrl,
            trustedBillingBackendUrl = billingUrl
        ).message
    }

    fun requestCheckout(planId: String, currency: String, customerLabel: String) = runAction {
        engine.requestSecureCheckoutSession(planId, currency, customerLabel).message
    }

    fun recordExpense(recordType: String, platformId: String, amountUsd: Double, description: String) = runAction {
        engine.recordVerifiedRefundOrExpense(
            recordType = recordType,
            platformId = platformId,
            amountUsd = amountUsd,
            description = description,
            externalRef = "owner_${System.currentTimeMillis()}"
        ).message
    }

    private fun runAction(block: suspend () -> String) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            try {
                _statusBanner.value = block()
            } finally {
                _isBusy.value = false
            }
        }
    }

    private data class CoreMarketingData(
        val platforms: List<MarketingPlatformAccountEntity>,
        val campaigns: List<MarketingCampaignEntity>,
        val leads: List<CustomerLeadEntity>,
        val plans: List<MonetizationPlanEntity>,
        val records: List<VerifiedRevenueRecordEntity>
    )
}
