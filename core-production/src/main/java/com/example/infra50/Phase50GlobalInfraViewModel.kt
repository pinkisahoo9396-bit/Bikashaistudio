package com.example.infra50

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

data class Phase50GlobalInfraUiState(
    val control: Phase50InfraControlEntity = Phase50InfraControlEntity(),
    val resources: List<Phase50ResourceIntelEntity> = emptyList(),
    val storageAdapters: List<Phase50StorageAdapterEntity> = emptyList(),
    val cdnAdapters: List<Phase50CdnAdapterEntity> = emptyList(),
    val transcodingJobs: List<Phase50TranscodingJobEntity> = emptyList(),
    val smartTvBuilds: List<Phase50SmartTvBuildEntity> = emptyList(),
    val rightsPartners: List<Phase50RightsPartnerEntity> = emptyList(),
    val techModules: List<Phase50TechModuleEntity> = emptyList(),
    val costControls: List<Phase50CostControlEntity> = emptyList(),
    val approvalGates: List<Phase50InfraApprovalGateEntity> = emptyList(),
    val auditLogs: List<Phase50InfraAuditLogEntity> = emptyList(),
    val statusBanner: String = "Phase 50 Autonomous Global Infrastructure Engine Ready • Zero-Cost-First Active",
    val isBusy: Boolean = false
)

class Phase50GlobalInfraViewModel(
    application: Application,
    engineOverride: Phase50GlobalInfraEngine? = null
) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, null)

    private val engine = engineOverride ?: Phase50GlobalInfraEngine(
        CinemaAppDatabase.getDatabase(application),
        application
    )

    private val statusBanner = MutableStateFlow("Phase 50 Global Infrastructure & Resource Acquisition Ready • Verified Spend: INR 0.00")
    private val isBusy = MutableStateFlow(false)

    private val coreInfraFlow = combine(
        engine.observeControl(),
        engine.observeResources(),
        engine.observeStorageAdapters(),
        engine.observeCdnAdapters(),
        engine.observeTranscodingJobs()
    ) { ctrl, resources, storage, cdn, transcode ->
        CoreInfraBundle(ctrl ?: Phase50InfraControlEntity(), resources, storage, cdn, transcode)
    }

    private val techAndBizFlow = combine(
        engine.observeSmartTvBuilds(),
        engine.observeRightsPartners(),
        engine.observeTechModules(),
        engine.observeCostControls(),
        engine.observeApprovalGates()
    ) { tv, partners, modules, costs, gates ->
        TechAndBizBundle(tv, partners, modules, costs, gates)
    }

    val uiState: StateFlow<Phase50GlobalInfraUiState> = combine(
        coreInfraFlow,
        techAndBizFlow,
        engine.observeAuditLogs(),
        statusBanner,
        isBusy
    ) { core, biz, logs, banner, busy ->
        Phase50GlobalInfraUiState(
            control = core.control,
            resources = core.resources,
            storageAdapters = core.storage,
            cdnAdapters = core.cdn,
            transcodingJobs = core.transcode,
            smartTvBuilds = biz.tv,
            rightsPartners = biz.partners,
            techModules = biz.modules,
            costControls = biz.costs,
            approvalGates = biz.gates,
            auditLogs = logs,
            statusBanner = banner,
            isBusy = busy
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Phase50GlobalInfraUiState())

    init {
        viewModelScope.launch {
            engine.ensureInitialized()
        }
    }

    fun runOneClickGlobalInfra() {
        viewModelScope.launch {
            isBusy.value = true
            val res = engine.executeOneClickBuildAndManageGlobalInfra()
            statusBanner.value = res.fold(
                onSuccess = { "14-Step Global OTT Infrastructure Command Complete! Report dispatched to BIKASH AI CEO." },
                onFailure = { "Command halted: ${it.message}" }
            )
            isBusy.value = false
        }
    }

    fun prepareGrantApplication(providerCode: String) {
        viewModelScope.launch {
            val res = engine.prepareAndValidateGrantApplication(providerCode)
            statusBanner.value = res.fold(
                onSuccess = { "Grant application prepared for ${it.programTitle} (Owner portal submission required)." },
                onFailure = { "Blocked: ${it.message}" }
            )
        }
    }

    fun testStorageUploadGuard(adapterCode: String) {
        viewModelScope.launch {
            val res = engine.attemptCloudAssetUpload(adapterCode, "Surya_Putra_Master.mp4", isCopyrighted = true)
            statusBanner.value = res.fold(
                onSuccess = { it },
                onFailure = { "GUARD ENFORCED: ${it.message}" }
            )
        }
    }

    fun test4kHdrGate(jobId: String) {
        viewModelScope.launch {
            val res = engine.attemptClaim4kHdrOutput(jobId)
            statusBanner.value = res.fold(
                onSuccess = { "4K/HDR verified for ${it.assetTitle}." },
                onFailure = { "${it.message}" }
            )
        }
    }

    fun testSmartTvPublishGate(platformCode: String) {
        viewModelScope.launch {
            val res = engine.attemptPublishSmartTvBuild(platformCode)
            statusBanner.value = res.fold(
                onSuccess = { "${it.platformName} verified & published." },
                onFailure = { "${it.message}" }
            )
        }
    }

    fun preparePartnerProposal(partnerCode: String) {
        viewModelScope.launch {
            val res = engine.prepareTruthfulPartnerProposal(partnerCode)
            statusBanner.value = res.fold(
                onSuccess = { "Proposal prepared for ${it.partnerName} (${it.officialContactChannel}). Binding contract locked for Owner." },
                onFailure = { "Error: ${it.message}" }
            )
        }
    }

    fun testPaidPurchaseGuard(costLayerCode: String) {
        viewModelScope.launch {
            val res = engine.attemptPaidInfraPurchase(costLayerCode, 4500.0)
            statusBanner.value = res.fold(
                onSuccess = { "Approved Level-4 spend for ${it.displayName}." },
                onFailure = { "${it.message}" }
            )
        }
    }

    fun runSafeHealthCheck() {
        viewModelScope.launch {
            val res = engine.runSafeReversibleHealthCheck()
            statusBanner.value = res.fold(
                onSuccess = { it },
                onFailure = { "Health check paused: ${it.message}" }
            )
        }
    }

    fun createRollbackSnapshot() {
        viewModelScope.launch {
            val ctrl = engine.createBackupRollbackSnapshot()
            statusBanner.value = "Reversible backup snapshot saved: ${ctrl.lastRollbackSnapshotTag}"
        }
    }

    fun toggleEmergencyShutdown(active: Boolean) {
        viewModelScope.launch {
            engine.setEmergencyShutdown(active)
            statusBanner.value = if (active) "EMERGENCY INFRASTRUCTURE SHUTDOWN ACTIVE — All autonomous ops halted."
            else "Emergency Infrastructure Shutdown cleared by Owner Bikash Kumar Naik."
        }
    }

    fun resolveGate(gateId: String, approve: Boolean) {
        viewModelScope.launch {
            val res = engine.resolveOwnerGate(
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

    private data class CoreInfraBundle(
        val control: Phase50InfraControlEntity,
        val resources: List<Phase50ResourceIntelEntity>,
        val storage: List<Phase50StorageAdapterEntity>,
        val cdn: List<Phase50CdnAdapterEntity>,
        val transcode: List<Phase50TranscodingJobEntity>
    )

    private data class TechAndBizBundle(
        val tv: List<Phase50SmartTvBuildEntity>,
        val partners: List<Phase50RightsPartnerEntity>,
        val modules: List<Phase50TechModuleEntity>,
        val costs: List<Phase50CostControlEntity>,
        val gates: List<Phase50InfraApprovalGateEntity>
    )
}
