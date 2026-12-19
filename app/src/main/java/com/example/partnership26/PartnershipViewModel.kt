package com.example.partnership26

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.PartnerCompanyEntity
import com.example.data.local.PartnershipAgentConfigEntity
import com.example.data.local.PartnershipAgreementEntity
import com.example.data.local.PartnershipAuditLogEntity
import com.example.data.local.PartnershipEmailMessageEntity
import com.example.data.local.PartnershipFollowUpEntity
import com.example.data.local.PartnershipProposalEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PartnershipUiState(
    val partners: List<PartnerCompanyEntity> = emptyList(),
    val proposals: List<PartnershipProposalEntity> = emptyList(),
    val agreements: List<PartnershipAgreementEntity> = emptyList(),
    val messages: List<PartnershipEmailMessageEntity> = emptyList(),
    val followUps: List<PartnershipFollowUpEntity> = emptyList(),
    val auditLogs: List<PartnershipAuditLogEntity> = emptyList(),
    val agentConfig: PartnershipAgentConfigEntity? = null,
    val metrics: PartnershipDashboardMetrics = PartnershipDashboardMetrics(),
    val architectureReport: Phase28GlobalArchitectureReport? = null,
    val selectedPartnerId: String? = null,
    val selectedCategoryFilter: PartnerCategory? = null,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val lastGeneratedPdfPath: String? = null
) {
    val selectedPartner: PartnerCompanyEntity?
        get() = partners.firstOrNull { it.partnerId == selectedPartnerId } ?: partners.firstOrNull()

    val filteredPartners: List<PartnerCompanyEntity>
        get() = if (selectedCategoryFilter == null) partners else partners.filter { it.category == selectedCategoryFilter.name }
}

class PartnershipViewModel(
    private val appContext: Context,
    private val database: CinemaAppDatabase,
    val engine: PartnershipRepositoryAndEngine,
    private val useWorkManager: Boolean = true
) : ViewModel() {

    private val _uiState = MutableStateFlow(PartnershipUiState())
    val uiState: StateFlow<PartnershipUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) { engine.ensureInitialized() }
        observeAllStreams()
    }

    private fun observeAllStreams() {
        viewModelScope.launch(Dispatchers.IO) {
            combine(
                database.partnerCompanyDao().observeAllPartners(),
                database.partnershipProposalDao().observeAllProposals(),
                database.partnershipAgreementDao().observeAllAgreements(),
                database.partnershipEmailMessageDao().observeAllMessages(),
                database.partnershipAgentConfigDao().observeConfig()
            ) { partners, proposals, agreements, messages, config ->
                val metrics = engine.computeDashboardMetrics(partners, proposals, agreements, messages)
                val arch = engine.buildPhase28ArchitectureReport(partners, config)
                Triple(Triple(partners, proposals, agreements), Pair(messages, config), Pair(metrics, arch))
            }.collect { (core, comm, reports) ->
                val (partners, proposals, agreements) = core
                val (messages, config) = comm
                val (metrics, arch) = reports
                _uiState.update { prev ->
                    val resolvedPartnerId = prev.selectedPartnerId?.takeIf { id -> partners.any { it.partnerId == id } }
                        ?: partners.firstOrNull()?.partnerId
                    prev.copy(
                        partners = partners,
                        proposals = proposals,
                        agreements = agreements,
                        messages = messages,
                        agentConfig = config,
                        metrics = metrics,
                        architectureReport = arch,
                        selectedPartnerId = resolvedPartnerId
                    )
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            database.partnershipFollowUpDao().observeAllFollowUps().collect { followUps ->
                _uiState.update { it.copy(followUps = followUps) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            database.partnershipAuditLogDao().observeRecentLogs().collect { logs ->
                _uiState.update { it.copy(auditLogs = logs) }
            }
        }
    }

    fun selectPartner(partnerId: String) = _uiState.update { it.copy(selectedPartnerId = partnerId) }
    fun setCategoryFilter(category: PartnerCategory?) = _uiState.update { it.copy(selectedCategoryFilter = category) }
    fun dismissBanner() = _uiState.update { it.copy(statusMessage = null, errorMessage = null) }

    private fun runEngineAction(block: suspend () -> PartnershipActionResult) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = runCatching { block() }.getOrElse {
                PartnershipActionResult(false, it.message ?: "Unexpected partnership error.")
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (result.success) result.message else null,
                    errorMessage = if (!result.success) result.message else null,
                    lastGeneratedPdfPath = result.filePath ?: it.lastGeneratedPdfPath
                )
            }
        }
    }

    fun addPartner(companyName: String, category: PartnerCategory, officialWebsiteUrl: String, officialPartnershipPageUrl: String, submissionUrl: String, devRelEmail: String, businessDevContact: String, notes: String) =
        runEngineAction { engine.addVerifiedPartner(companyName, category, officialWebsiteUrl, officialPartnershipPageUrl, submissionUrl, devRelEmail, businessDevContact, notes) }

    fun updatePartnerContacts(partnerId: String, officialWebsiteUrl: String, officialPartnershipPageUrl: String, officialSubmissionUrl: String, devRelEmail: String, businessDevContact: String, isOptedOut: Boolean, notes: String) =
        runEngineAction { engine.updatePartnerContacts(partnerId, officialWebsiteUrl, officialPartnershipPageUrl, officialSubmissionUrl, devRelEmail, businessDevContact, isOptedOut, notes) }

    fun generateProposal(partnerId: String, revenueSharePercent: Double, ownerName: String, ownerEmail: String) =
        runEngineAction { engine.generateProposalForPartner(partnerId, revenueSharePercent, ownerName, ownerEmail) }

    fun exportProposalPdf(proposalId: String) = runEngineAction { engine.exportProposalPdf(proposalId) }

    fun createAgreementDraft(partnerId: String, proposalId: String?, revenueSharePercent: Double, studioSignatory: String, partnerRep: String) =
        runEngineAction { engine.createOrBumpAgreementForPartner(partnerId, proposalId, revenueSharePercent, studioSignatoryName = studioSignatory, partnerRepName = partnerRep) }

    fun updateEditableAgreement(agreementId: String, revenueSharePercent: Double, clauseC: String, clauseD: String, clauseI: String, clauseJ: String, studioSignatory: String, partnerRep: String, summary: String) =
        runEngineAction { engine.updateEditableAgreement(agreementId, revenueSharePercent, clauseC, clauseD, clauseI, clauseJ, studioSignatory, partnerRep, summary) }

    fun exportAgreementPdf(agreementId: String) = runEngineAction { engine.exportAgreementPdf(agreementId) }
    fun exportNegotiationSummaryPdf(partnerId: String) = runEngineAction { engine.exportNegotiationSummaryPdf(partnerId) }

    fun submitForVerifiedESignature(agreementId: String, ownerAuthorized: Boolean, partnerEmail: String) =
        runEngineAction { engine.submitAgreementForVerifiedESignature(agreementId, ownerAuthorized, partnerEmail) }

    fun setOperatingMode(mode: PartnershipOperatingMode) = runEngineAction { engine.updateOperatingMode(mode) }

    fun togglePauseAgent() {
        val currentlyPaused = _uiState.value.agentConfig?.isAgentPaused ?: false
        runEngineAction { engine.setAgentPaused(!currentlyPaused) }
    }

    fun toggleStopAllEmails() {
        val currentlyStopped = _uiState.value.agentConfig?.isAllEmailsStopped ?: false
        runEngineAction { engine.emergencyStopAllEmails(!currentlyStopped) }
    }

    fun revokeEmailAccess() = runEngineAction { engine.revokeEmailAccess() }

    fun saveBackendAndCampaignAuth(authorizedBusinessEmail: String, trustedEmailBackendUrl: String, trustedESignatureBackendUrl: String, maxPerDay: Int, maxPerCampaign: Int, authEmail: Boolean, authRecipients: Boolean, authProposal: Boolean, authRevenue: Boolean, authLimits: Boolean) =
        runEngineAction { engine.saveBackendAndCampaignAuthorization(authorizedBusinessEmail, trustedEmailBackendUrl, trustedESignatureBackendUrl, maxPerDay, maxPerCampaign, authEmail, authRecipients, authProposal, authRevenue, authLimits) }

    fun sendPartnerEmail(partnerId: String, proposalId: String?, recipientEmail: String, subject: String, body: String, attachmentPdfPath: String?, explicitOwnerConfirmation: Boolean) =
        runEngineAction {
            val res = engine.draftOrSendProposalEmail(partnerId, proposalId, recipientEmail, subject, body, attachmentPdfPath, explicitOwnerConfirmation)
            if (res.success && useWorkManager) runCatching { PartnershipFollowUpWorker.enqueueOneTimeCycle(appContext) }
            res
        }

    fun logAndClassifyIncomingReply(partnerId: String, senderEmail: String, subject: String, body: String) =
        runEngineAction { engine.processIncomingPartnerReply(partnerId, senderEmail, subject, body) }

    fun approveAndSendPendingReply(inboundMessageId: String, editedReply: String) =
        runEngineAction { engine.approveAndSendPendingReply(inboundMessageId, editedReply) }

    fun syncInboxNow() = runEngineAction { engine.syncLiveInboxFromBackend() }

    fun adminDecideProposal(proposalId: String, approve: Boolean, updatedRevenueShare: Double? = null) =
        runEngineAction { engine.adminDecideProposal(proposalId, approve, updatedRevenueShare) }

    fun updatePartnerApiIntegration(partnerId: String, status: PartnerIntegrationStatus, backendConfigRef: String, sponsoredCreditsUsd: Double, usedCreditsUsd: Double, quotaSummary: String, rateLimitSummary: String, apiHealthStatus: String) =
        runEngineAction { engine.updatePartnerApiIntegration(partnerId, status, backendConfigRef, sponsoredCreditsUsd, usedCreditsUsd, quotaSummary, rateLimitSummary, apiHealthStatus) }

    companion object {
        fun createForContext(context: Context, useWorkManager: Boolean = true): PartnershipViewModel {
            val appCtx = context.applicationContext
            val db = CinemaAppDatabase.getDatabase(appCtx)
            return PartnershipViewModel(appCtx, db, PartnershipRepositoryAndEngine(appCtx, db), useWorkManager)
        }
    }
}
