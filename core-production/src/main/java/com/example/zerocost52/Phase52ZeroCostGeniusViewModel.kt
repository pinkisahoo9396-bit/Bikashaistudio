package com.example.zerocost52

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class Phase52ZeroCostUiState(
    val control: Phase52ZeroCostGeniusControlEntity? = null,
    val problems: List<Phase52ProblemCaseEntity> = emptyList(),
    val freeTechResources: List<Phase52FreeTechResourceEntity> = emptyList(),
    val bikashFreeEngines: List<Phase52BikashFreeEngineEntity> = emptyList(),
    val partnerships: List<Phase52GlobalPartnershipEntity> = emptyList(),
    val grantApplications: List<Phase52GrantApplicationEntity> = emptyList(),
    val infraLevels: List<Phase52InfraLevelPlanEntity> = emptyList(),
    val selfDevImprovements: List<Phase52SelfDevImprovementEntity> = emptyList(),
    val departments: List<Phase52DepartmentCoordEntity> = emptyList(),
    val taskHistory: List<Phase52TaskHistoryEntity> = emptyList(),
    val approvalGates: List<Phase52ApprovalGateEntity> = emptyList(),
    val auditLogs: List<Phase52AuditLogEntity> = emptyList(),
    val latestAlternativeIntelReport: String = "",
    val statusBanner: String = "",
    val isBusy: Boolean = false
)

class Phase52ZeroCostGeniusViewModel @JvmOverloads constructor(
    application: Application,
    private val engineOverride: Phase52ZeroCostGeniusEngine? = null
) : AndroidViewModel(application) {

    private val db = CinemaAppDatabase.getDatabase(application)
    private val engine = engineOverride ?: Phase52ZeroCostGeniusEngine(db, application)

    private val _latestAltReport = MutableStateFlow("")
    private val _statusBanner = MutableStateFlow("")
    private val _isBusy = MutableStateFlow(false)

    private val coreFlow = combine(
        db.phase52ZeroCostGeniusControlDao().observePrimary(),
        db.phase52ProblemCaseDao().observeAll(),
        db.phase52FreeTechResourceDao().observeAll(),
        db.phase52BikashFreeEngineDao().observeAll(),
        db.phase52GlobalPartnershipDao().observeAll()
    ) { ctrl, probs, tech, engs, parts ->
        CoreBundle(ctrl, probs, tech, engs, parts)
    }

    private val opsFlow = combine(
        db.phase52GrantApplicationDao().observeAll(),
        db.phase52InfraLevelPlanDao().observeAll(),
        db.phase52SelfDevImprovementDao().observeAll(),
        db.phase52DepartmentCoordDao().observeAll(),
        db.phase52TaskHistoryDao().observeRecent()
    ) { grants, infra, sdev, depts, tasks ->
        OpsBundle(grants, infra, sdev, depts, tasks)
    }

    private val metaFlow = combine(
        db.phase52ApprovalGateDao().observeAll(),
        db.phase52AuditLogDao().observeRecent(),
        _latestAltReport,
        _statusBanner,
        _isBusy
    ) { gates, audits, altReport, banner, busy ->
        MetaBundle(gates, audits, altReport, banner, busy)
    }

    val uiState: StateFlow<Phase52ZeroCostUiState> = combine(coreFlow, opsFlow, metaFlow) { c, o, m ->
        Phase52ZeroCostUiState(
            control = c.control,
            problems = c.problems,
            freeTechResources = c.freeTechResources,
            bikashFreeEngines = c.bikashFreeEngines,
            partnerships = c.partnerships,
            grantApplications = o.grantApplications,
            infraLevels = o.infraLevels,
            selfDevImprovements = o.selfDevImprovements,
            departments = o.departments,
            taskHistory = o.taskHistory,
            approvalGates = m.approvalGates,
            auditLogs = m.auditLogs,
            latestAlternativeIntelReport = m.latestAltReport,
            statusBanner = m.statusBanner,
            isBusy = m.isBusy
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Phase52ZeroCostUiState())

    init {
        viewModelScope.launch {
            engine.ensureInitialized()
        }
    }

    fun runOneClickZeroCostCompanyMode() = runAction {
        val result = engine.executeOneClickZeroCostCompanyMode()
        _statusBanner.value = result.fold(
            onSuccess = { "13/13 Steps Completed — Zero-Cost Autonomous Company Mode Active (Actual Cost: INR 0.00)" },
            onFailure = { "Blocked: ${it.message}" }
        )
    }

    fun solveProblemCase(problemCode: String, approachTag: String = "OPEN_SOURCE_ZERO_COST_V2") = runAction {
        val result = engine.solveProblem12Steps(problemCode, approachTag, investigateFailureFirst = true)
        _statusBanner.value = result.fold(
            onSuccess = { "12-Step Problem Solver completed for ${it.title} -> ${it.honestStatus}" },
            onFailure = { "Guardrail: ${it.message}" }
        )
    }

    fun queryPaidAlternatives(query: String) = runAction {
        val result = engine.analyzePaidServiceAlternatives(query)
        result.fold(
            onSuccess = {
                _latestAltReport.value = it
                _statusBanner.value = "Zero-Cost Alternative Intelligence ready for '$query'"
            },
            onFailure = {
                _latestAltReport.value = "BLOCKED: ${it.message}"
                _statusBanner.value = "Blocked: ${it.message}"
            }
        )
    }

    fun preparePartnerOutreach(partnerCode: String) = runAction {
        val result = engine.prepareGlobalPartnershipOutreach(partnerCode)
        _statusBanner.value = result.fold(
            onSuccess = { "Truthful 10-step proposal prepared for ${it.organizationName} (Owner approval queued)" },
            onFailure = { "Blocked: ${it.message}" }
        )
    }

    fun prepareGrantPackage(applicationCode: String) = runAction {
        val result = engine.prepareGrantApplication(applicationCode)
        _statusBanner.value = result.fold(
            onSuccess = { "Verified grant package prepared for ${it.programName} (0 fabricated claims)" },
            onFailure = { "Blocked: ${it.message}" }
        )
    }

    fun triggerAutoPauseCheck(levelNumber: Int, usagePercent: Int) = runAction {
        val result = engine.updateInfraLevelUsageAndAutoPause(levelNumber, usagePercent)
        _statusBanner.value = result.fold(
            onSuccess = {
                if (it.workloadsAutoPaused) "Auto-Pause ENGAGED on Level ${it.levelNumber} at ${it.currentUsagePercent}% quota!"
                else "Level ${it.levelNumber} healthy at ${it.currentUsagePercent}% usage"
            },
            onFailure = { "Guardrail: ${it.message}" }
        )
    }

    fun verifySelfDevFix(improvementCode: String) = runAction {
        val result = engine.verifyIsolatedSelfDevImprovement(improvementCode)
        _statusBanner.value = result.fold(
            onSuccess = { "Isolated test & Zero-DCL verified: ${it.title} (Rollback: ${it.rollbackSnapshotTag})" },
            onFailure = { "Blocked: ${it.message}" }
        )
    }

    fun rollbackSelfDevFix(improvementCode: String) = runAction {
        val result = engine.rollbackSelfDevImprovement(improvementCode)
        _statusBanner.value = result.fold(
            onSuccess = { "Rolled back ${it.title} to snapshot ${it.rollbackSnapshotTag}" },
            onFailure = { "Error: ${it.message}" }
        )
    }

    fun testFinancialProtectionGuard() = runAction {
        val result = engine.validateFinancialProtectionRequest(
            actionDescription = "Rent unauthorized H100 GPU cluster without owner approval",
            involvesPaidPurchaseOrGpuRental = true,
            ownerExplicitApprovalProvided = false
        )
        _statusBanner.value = result.fold(
            onSuccess = { it },
            onFailure = { "Financial Protection Active: ${it.message}" }
        )
    }

    fun resolveApprovalGate(gateId: String, approve: Boolean) = runAction {
        val result = engine.resolveApprovalGate(gateId, approve)
        _statusBanner.value = result.fold(
            onSuccess = { "Owner ${if (approve) "APPROVED" else "REJECTED"}: ${it.title}" },
            onFailure = { "Error: ${it.message}" }
        )
    }

    fun setEmergencyShutdown(active: Boolean) = runAction {
        engine.setEmergencyShutdown(active)
        _statusBanner.value = if (active) "EMERGENCY SHUTDOWN ACTIVE — All Zero-Cost autonomous tasks paused." else "Emergency Shutdown cleared by Owner."
    }

    private fun runAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                block()
            } finally {
                _isBusy.value = false
            }
        }
    }

    private data class CoreBundle(
        val control: Phase52ZeroCostGeniusControlEntity?,
        val problems: List<Phase52ProblemCaseEntity>,
        val freeTechResources: List<Phase52FreeTechResourceEntity>,
        val bikashFreeEngines: List<Phase52BikashFreeEngineEntity>,
        val partnerships: List<Phase52GlobalPartnershipEntity>
    )

    private data class OpsBundle(
        val grantApplications: List<Phase52GrantApplicationEntity>,
        val infraLevels: List<Phase52InfraLevelPlanEntity>,
        val selfDevImprovements: List<Phase52SelfDevImprovementEntity>,
        val departments: List<Phase52DepartmentCoordEntity>,
        val taskHistory: List<Phase52TaskHistoryEntity>
    )

    private data class MetaBundle(
        val approvalGates: List<Phase52ApprovalGateEntity>,
        val auditLogs: List<Phase52AuditLogEntity>,
        val latestAltReport: String,
        val statusBanner: String,
        val isBusy: Boolean
    )
}
