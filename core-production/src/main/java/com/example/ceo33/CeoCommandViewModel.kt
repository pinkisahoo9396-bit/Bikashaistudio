package com.example.ceo33

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AiAgentMessageEntity
import com.example.data.local.AiCeoAuditLogEntity
import com.example.data.local.AiCeoCompanyConfigEntity
import com.example.data.local.AiCeoTaskEntity
import com.example.data.local.AiCompanyDepartmentEntity
import com.example.data.local.AiOwnerApprovalEntity
import com.example.data.local.AiSoftwareImprovementEntity
import com.example.data.local.CinemaAppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AiCeoUiState(
    val config: AiCeoCompanyConfigEntity = AiCeoCompanyConfigEntity(),
    val departments: List<AiCompanyDepartmentEntity> = emptyList(),
    val tasks: List<AiCeoTaskEntity> = emptyList(),
    val approvals: List<AiOwnerApprovalEntity> = emptyList(),
    val agentMessages: List<AiAgentMessageEntity> = emptyList(),
    val softwareImprovements: List<AiSoftwareImprovementEntity> = emptyList(),
    val auditLogs: List<AiCeoAuditLogEntity> = emptyList(),
    val latestReport: ExecutiveBiReport? = null,
    val firestoreSyncSummary: FirestoreCeoSyncSummary = FirestoreCeoSyncSummary(),
    val statusBanner: String? = null,
    val isBusy: Boolean = false
)

class CeoCommandViewModel(
    context: Context,
    database: CinemaAppDatabase = CinemaAppDatabase.getDatabase(context),
    private val engine: CeoOrchestrationEngine = CeoOrchestrationEngine(
        database = database,
        firestoreSync = CeoFirestoreSyncRepository(context)
    ),
    private val firestoreSyncRepo: CeoFirestoreSyncRepository = CeoFirestoreSyncRepository(context),
    useWorkManager: Boolean = true
) : ViewModel() {

    private val _latestReport = MutableStateFlow<ExecutiveBiReport?>(null)
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _isBusy = MutableStateFlow(false)

    private val primaryFlow = combine(
        engine.observeConfig(),
        engine.observeDepartments(),
        engine.observeTasks(),
        engine.observeApprovals(),
        engine.observeAgentMessages()
    ) { config, depts, tasks, approvals, messages ->
        PrimaryCeoData(config ?: AiCeoCompanyConfigEntity(), depts, tasks, approvals, messages)
    }

    val uiState: StateFlow<AiCeoUiState> = combine(
        primaryFlow,
        engine.observeSoftwareImprovements(),
        engine.observeAuditLogs(),
        _latestReport,
        combine(_statusBanner, _isBusy) { b, busy -> b to busy }
    ) { primary, improvements, logs, report, (banner, busy) ->
        AiCeoUiState(
            config = primary.config,
            departments = primary.departments,
            tasks = primary.tasks,
            approvals = primary.approvals,
            agentMessages = primary.messages,
            softwareImprovements = improvements,
            auditLogs = logs,
            latestReport = report,
            firestoreSyncSummary = firestoreSyncRepo.getCurrentSyncStatus(),
            statusBanner = banner,
            isBusy = busy
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AiCeoUiState())

    init {
        if (useWorkManager) {
            CeoTaskOrchestratorWorker.schedulePeriodicOrchestration(context)
        }
        viewModelScope.launch(Dispatchers.IO) {
            engine.ensureInitialized()
            _latestReport.value = engine.generateExecutiveBiReport("DAILY")
        }
    }

    fun submitNaturalLanguageCommand(command: String) = runAction {
        val result = engine.executeOwnerNaturalLanguageCommand(command)
        _latestReport.value = engine.generateExecutiveBiReport("DAILY")
        result.summary
    }

    fun setOperatingMode(mode: CeoOperatingMode) = runAction {
        engine.setOperatingMode(mode).message
    }

    fun toggleGlobalPause(paused: Boolean) = runAction {
        engine.setGlobalAiPaused(paused).message
    }

    fun toggleEmergencyStop(stopped: Boolean) = runAction {
        engine.triggerEmergencyStop(stopped).message
    }

    fun toggleDepartmentPause(departmentId: String) = runAction {
        engine.toggleDepartmentPause(departmentId).message
    }

    fun dispatchDepartmentTask(departmentId: String, title: String, instruction: String) = runAction {
        val res = engine.assignTask(departmentId = departmentId, title = title, instruction = instruction)
        engine.processReadyTaskQueue()
        res.message
    }

    fun runQueueNow() = runAction {
        val count = engine.processReadyTaskQueue()
        _latestReport.value = engine.generateExecutiveBiReport("DAILY")
        "Processed $count ready task(s) across active AI departments."
    }

    fun decideApproval(approvalId: String, approved: Boolean, note: String = "") = runAction {
        val res = engine.decideOwnerApproval(approvalId, approved, note)
        if (approved) engine.processReadyTaskQueue()
        res.message
    }

    fun createSelfImprovementProposal(moduleName: String, issue: String, fix: String) = runAction {
        engine.createSoftwareImprovementProposal(moduleName, issue, fix).message
    }

    fun generateReport(periodType: String) = runAction {
        _latestReport.value = engine.generateExecutiveBiReport(periodType)
        "$periodType Executive BI Report refreshed from verified Room data."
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

    private data class PrimaryCeoData(
        val config: AiCeoCompanyConfigEntity,
        val departments: List<AiCompanyDepartmentEntity>,
        val tasks: List<AiCeoTaskEntity>,
        val approvals: List<AiOwnerApprovalEntity>,
        val messages: List<AiAgentMessageEntity>
    )
}
