package com.example.operations34

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ceo33.CeoOrchestrationEngine
import com.example.ceo33.OwnerApprovalCategory
import com.example.data.local.AiCeoCompanyConfigEntity
import com.example.data.local.AiCompanyDepartmentEntity
import com.example.data.local.AiOwnerApprovalEntity
import com.example.data.local.BikashVisionModelRecordEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.DepartmentExecutionRunEntity
import com.example.data.local.PaymentGatewayIntegrationEntity
import com.example.data.local.SocialOAuthIntegrationEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Operations34UiState(
    val config: AiCeoCompanyConfigEntity = AiCeoCompanyConfigEntity(),
    val departments: List<AiCompanyDepartmentEntity> = emptyList(),
    val approvals: List<AiOwnerApprovalEntity> = emptyList(),
    val socialIntegrations: List<SocialOAuthIntegrationEntity> = emptyList(),
    val paymentGateways: List<PaymentGatewayIntegrationEntity> = emptyList(),
    val executionRuns: List<DepartmentExecutionRunEntity> = emptyList(),
    val visionModelRecords: List<BikashVisionModelRecordEntity> = emptyList(),
    val biSnapshot: RealTimeBiSnapshot = RealTimeBiSnapshot(),
    val statusBanner: String? = null,
    val isBusy: Boolean = false
)

class Operations34ViewModel(
    context: Context,
    database: CinemaAppDatabase = CinemaAppDatabase.getDatabase(context),
    private val ceoEngine: CeoOrchestrationEngine = CeoOrchestrationEngine(database),
    private val engine: Operations34Engine = Operations34Engine(
        database = database,
        ceoEngine = ceoEngine,
        firestoreSync = Operations34FirestoreSyncRepository(context)
    )
) : ViewModel() {

    private val _biSnapshot = MutableStateFlow(RealTimeBiSnapshot())
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _isBusy = MutableStateFlow(false)

    private val primaryFlow = combine(
        ceoEngine.observeConfig(),
        ceoEngine.observeDepartments(),
        ceoEngine.observeApprovals(),
        engine.observeSocialIntegrations(),
        engine.observePaymentGateways()
    ) { cfg, depts, approvals, socials, gateways ->
        PrimaryTuple(cfg ?: AiCeoCompanyConfigEntity(), depts, approvals, socials, gateways)
    }

    private val secondaryFlow = combine(
        engine.observeExecutionRuns(),
        engine.observeVisionModelRecords(),
        _biSnapshot,
        _statusBanner,
        _isBusy
    ) { runs, vision, bi, banner, busy ->
        SecondaryTuple(runs, vision, bi, banner, busy)
    }

    val uiState: StateFlow<Operations34UiState> = combine(primaryFlow, secondaryFlow) { p, s ->
        Operations34UiState(
            config = p.config,
            departments = p.departments,
            approvals = p.approvals,
            socialIntegrations = p.socials,
            paymentGateways = p.gateways,
            executionRuns = s.runs,
            visionModelRecords = s.vision,
            biSnapshot = s.bi,
            statusBanner = s.banner,
            isBusy = s.busy
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Operations34UiState())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            engine.ensureInitialized()
            _biSnapshot.value = engine.computeRealTimeBiSnapshot()
        }
    }

    private fun runOp(block: suspend () -> String) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            try {
                val msg = block()
                _biSnapshot.value = engine.computeRealTimeBiSnapshot()
                _statusBanner.value = msg
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun executeDepartmentOp(
        departmentId: String,
        title: String,
        instruction: String,
        simulatedDryRun: Boolean = false,
        approvalCategory: OwnerApprovalCategory? = null
    ) = runOp {
        engine.executeDepartmentOperation(departmentId, title, instruction, simulatedDryRun, approvalCategory).message
    }

    fun startSocialOAuth(platformId: String, backendUrl: String) = runOp {
        engine.initiateSocialOAuth(platformId, backendUrl).message
    }

    fun verifySocialOAuth(platformId: String) = runOp {
        engine.verifySocialOAuthCallback(platformId).message
    }

    fun revokeSocialOAuth(platformId: String) = runOp {
        engine.revokeSocialOAuth(platformId).message
    }

    fun syncSocialAnalytics(platformId: String) = runOp {
        engine.syncSocialPlatformAnalytics(platformId).message
    }

    fun configurePaymentBackend(gatewayId: String, endpointUrl: String) = runOp {
        engine.configurePaymentGatewayBackend(gatewayId, endpointUrl).message
    }

    fun requestLiveBilling(gatewayId: String) = runOp {
        engine.requestLiveBillingActivation(gatewayId).message
    }

    fun decideLiveBilling(gatewayId: String, approved: Boolean) = runOp {
        engine.finalizeOwnerLiveBillingApproval(gatewayId, approved).message
    }

    fun probeVisionGpuCluster(endpointUrl: String) = runOp {
        engine.probeGpuClusterForVisionModel(endpointUrl).message
    }

    fun logVisionExperiment(title: String, spec: String, licenseNote: String) = runOp {
        engine.logVisionResearchExperiment(title, spec, licenseNote, claimModelTrained = false).message
    }

    fun decideOwnerApproval(approvalId: String, approved: Boolean) = runOp {
        ceoEngine.decideOwnerApproval(approvalId, approved).message
    }

    fun toggleGlobalPause(paused: Boolean) = runOp {
        ceoEngine.setGlobalAiPaused(paused).message
    }

    fun toggleEmergencyStop(stopped: Boolean) = runOp {
        ceoEngine.triggerEmergencyStop(stopped).message
    }

    fun refreshBiSnapshot() = runOp {
        "Real-Time BI snapshot refreshed (ACTUAL / ESTIMATE / FORECAST separated)."
    }

    private data class PrimaryTuple(
        val config: AiCeoCompanyConfigEntity,
        val departments: List<AiCompanyDepartmentEntity>,
        val approvals: List<AiOwnerApprovalEntity>,
        val socials: List<SocialOAuthIntegrationEntity>,
        val gateways: List<PaymentGatewayIntegrationEntity>
    )

    private data class SecondaryTuple(
        val runs: List<DepartmentExecutionRunEntity>,
        val vision: List<BikashVisionModelRecordEntity>,
        val bi: RealTimeBiSnapshot,
        val banner: String?,
        val busy: Boolean
    )
}
