package com.example.premiere49

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Phase49GlobalPremiereUiState(
    val control: Phase49PremiereControlEntity = Phase49PremiereControlEntity(),
    val plans: List<Phase49MoviePremierePlanEntity> = emptyList(),
    val territories: List<Phase49TerritoryReleaseEntity> = emptyList(),
    val bigScreenInfra: List<Phase49BigScreenInfraEntity> = emptyList(),
    val events: List<Phase49PremiereEventEntity> = emptyList(),
    val campaigns: List<Phase49MarketingCampaignEntity> = emptyList(),
    val audienceIntel: List<Phase49AudienceIntelEntity> = emptyList(),
    val partners: List<Phase49DistributionPartnerEntity> = emptyList(),
    val approvalGates: List<Phase49PremiereApprovalGateEntity> = emptyList(),
    val auditLogs: List<Phase49PremiereAuditLogEntity> = emptyList(),
    val statusBanner: String = "PaAbXstreem Global Premiere Engine Ready • Verified Revenue: INR 0.00",
    val isBusy: Boolean = false
)

class Phase49GlobalPremiereViewModel(
    application: Application,
    engineOverride: Phase49GlobalPremiereEngine? = null
) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, null)

    private val engine = engineOverride ?: Phase49GlobalPremiereEngine(
        CinemaAppDatabase.getDatabase(application),
        application
    )

    private val statusBanner = MutableStateFlow("PaAbXstreem Global Premiere & Big-Screen Engine Ready • Default TZ: Asia/Kolkata")
    private val isBusy = MutableStateFlow(false)

    private val premiereCoreFlow = combine(
        engine.observeControl(),
        engine.observePremierePlans(),
        engine.observeTerritories(),
        engine.observeBigScreenInfra(),
        engine.observeEvents()
    ) { ctrl, plans, territories, infra, events ->
        PremiereCoreBundle(ctrl ?: Phase49PremiereControlEntity(), plans, territories, infra, events)
    }

    private val promoAndGovFlow = combine(
        engine.observeCampaigns(),
        engine.observeAudienceIntel(),
        engine.observePartners(),
        engine.observeApprovalGates(),
        engine.observeAuditLogs()
    ) { campaigns, intel, partners, gates, logs ->
        PromoAndGovBundle(campaigns, intel, partners, gates, logs)
    }

    val uiState: StateFlow<Phase49GlobalPremiereUiState> = combine(
        premiereCoreFlow,
        promoAndGovFlow,
        statusBanner,
        isBusy
    ) { core, gov, banner, busy ->
        Phase49GlobalPremiereUiState(
            control = core.control,
            plans = core.plans,
            territories = core.territories,
            bigScreenInfra = core.bigScreenInfra,
            events = core.events,
            campaigns = gov.campaigns,
            audienceIntel = gov.audienceIntel,
            partners = gov.partners,
            approvalGates = gov.approvalGates,
            auditLogs = gov.auditLogs,
            statusBanner = banner,
            isBusy = busy
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Phase49GlobalPremiereUiState())

    init {
        viewModelScope.launch {
            engine.ensureInitialized()
        }
    }

    fun runOneClickGlobalPremiere(premiereId: String = "prem49_surya_putra") {
        viewModelScope.launch {
            isBusy.value = true
            val res = engine.executeOneClickWorldwidePremiereAndPromotion(premiereId)
            statusBanner.value = res.fold(
                onSuccess = { "12-Step One-Click Worldwide Premiere complete! Report dispatched to BIKASH AI CEO." },
                onFailure = { "One-Click Release blocked: ${it.message}" }
            )
            isBusy.value = false
        }
    }

    fun testLivePlaybackGate(premiereId: String) {
        viewModelScope.launch {
            val res = engine.attemptMarkMovieLive(premiereId)
            statusBanner.value = res.fold(
                onSuccess = { "${it.movieTitle} verified LIVE." },
                onFailure = { "HONEST GATE ENFORCED: ${it.message}" }
            )
        }
    }

    fun testTerritoryRightsGate(territoryCode: String) {
        viewModelScope.launch {
            val res = engine.attemptEnableTerritoryDistribution(territoryCode)
            statusBanner.value = res.fold(
                onSuccess = { "${it.territoryName} distribution enabled (Rights Verified)." },
                onFailure = { "${it.message}" }
            )
        }
    }

    fun testCampaignActivation(campaignId: String) {
        viewModelScope.launch {
            val res = engine.attemptActivateMarketingCampaign(campaignId)
            statusBanner.value = res.fold(
                onSuccess = { "${it.channelDisplayName} activated." },
                onFailure = { "${it.message}" }
            )
        }
    }

    fun preparePartnerProposal(partnerId: String) {
        viewModelScope.launch {
            val res = engine.prepareDistributionPartnerProposal(partnerId)
            statusBanner.value = res.fold(
                onSuccess = { "Proposal prepared for ${it.partnerName} (Owner Approval required before signing)." },
                onFailure = { "Error: ${it.message}" }
            )
        }
    }

    fun runPromotionSchedulerNow() {
        viewModelScope.launch {
            isBusy.value = true
            val res = engine.runScheduledPromotionSweep()
            statusBanner.value = res.fold(
                onSuccess = { it },
                onFailure = { "Scheduler paused: ${it.message}" }
            )
            isBusy.value = false
        }
    }

    fun updateBigScreenPrefs(
        profileName: String? = null,
        audioLanguage: String? = null,
        subtitleLanguage: String? = null,
        addWatchlist: Boolean = false
    ) {
        viewModelScope.launch {
            val updated = engine.updateBigScreenViewerPreferences(profileName, audioLanguage, subtitleLanguage, addWatchlist)
            statusBanner.value = "Big-Screen TV Updated: Profile=${updated.activeViewerProfileName} • Audio=${updated.selectedAudioLanguage} • Subs=${updated.selectedSubtitleLanguage} • Watchlist=${updated.watchlistCount}"
        }
    }

    fun toggleEmergencyReleaseSuspension(active: Boolean) {
        viewModelScope.launch {
            engine.setEmergencyReleaseSuspension(active)
            statusBanner.value = if (active) "EMERGENCY RELEASE SUSPENSION ACTIVE — All global premieres & promos halted."
            else "Emergency Release Suspension cleared by Owner."
        }
    }

    fun resolveGate(gateId: String, approve: Boolean) {
        viewModelScope.launch {
            val res = engine.resolveOwnerApprovalGate(
                gateId,
                approve,
                if (approve) "Approved by Bikash Kumar Naik" else "Rejected by Bikash Kumar Naik"
            )
            statusBanner.value = res.fold(
                onSuccess = { "Gate ${it.category} marked ${it.status}." },
                onFailure = { "Decision failed: ${it.message}" }
            )
        }
    }

    private data class PremiereCoreBundle(
        val control: Phase49PremiereControlEntity,
        val plans: List<Phase49MoviePremierePlanEntity>,
        val territories: List<Phase49TerritoryReleaseEntity>,
        val bigScreenInfra: List<Phase49BigScreenInfraEntity>,
        val events: List<Phase49PremiereEventEntity>
    )

    private data class PromoAndGovBundle(
        val campaigns: List<Phase49MarketingCampaignEntity>,
        val audienceIntel: List<Phase49AudienceIntelEntity>,
        val partners: List<Phase49DistributionPartnerEntity>,
        val approvalGates: List<Phase49PremiereApprovalGateEntity>,
        val auditLogs: List<Phase49PremiereAuditLogEntity>
    )
}
