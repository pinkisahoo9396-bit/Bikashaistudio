package com.example.gpucost45

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase45ApplicationDraftEntity
import com.example.data.local.Phase45AuditLogEntity
import com.example.data.local.Phase45GpuComputeJobEntity
import com.example.data.local.Phase45GpuOpportunityEntity
import com.example.data.local.Phase45ZeroCostControlEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Phase45GpuGrantsUiState(
    val control: Phase45ZeroCostControlEntity = Phase45ZeroCostControlEntity(),
    val opportunities: List<Phase45GpuOpportunityEntity> = emptyList(),
    val drafts: List<Phase45ApplicationDraftEntity> = emptyList(),
    val jobs: List<Phase45GpuComputeJobEntity> = emptyList(),
    val auditLogs: List<Phase45AuditLogEntity> = emptyList(),
    val statusBanner: String = "Zero-Cost First Policy Active • Official Contact: partnership.bikashaistudio@gmail.com",
    val isBusy: Boolean = false
)

class Phase45GpuGrantsViewModel(
    application: Application,
    engineOverride: Phase45GpuGrantsEngine? = null
) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, null)

    private val engine = engineOverride ?: Phase45GpuGrantsEngine(CinemaAppDatabase.getDatabase(application), application)

    private val statusBanner = MutableStateFlow("Zero-Cost First Policy Active • Verified Approved Credits: $0.00")
    private val isBusy = MutableStateFlow(false)

    val uiState: StateFlow<Phase45GpuGrantsUiState> = combine(
        engine.observeControl(),
        engine.observeOpportunities(),
        engine.observeDrafts(),
        engine.observeJobs(),
        engine.observeAuditLogs(),
        statusBanner,
        isBusy
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        Phase45GpuGrantsUiState(
            control = (arr[0] as Phase45ZeroCostControlEntity?) ?: Phase45ZeroCostControlEntity(),
            opportunities = arr[1] as List<Phase45GpuOpportunityEntity>,
            drafts = arr[2] as List<Phase45ApplicationDraftEntity>,
            jobs = arr[3] as List<Phase45GpuComputeJobEntity>,
            auditLogs = arr[4] as List<Phase45AuditLogEntity>,
            statusBanner = arr[5] as String,
            isBusy = arr[6] as Boolean
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Phase45GpuGrantsUiState())

    init {
        viewModelScope.launch {
            engine.ensureInitialized()
        }
    }

    fun runEligibilitySweep() {
        viewModelScope.launch {
            isBusy.value = true
            val res = engine.runAutomaticEligibilityCheck()
            statusBanner.value = res.fold(
                onSuccess = { "Eligibility check complete: $it programs verified ELIGIBLE (truthful profile)." },
                onFailure = { "Eligibility check blocked: ${it.message}" }
            )
            isBusy.value = false
        }
    }

    fun prepareDraft(opportunityId: String) {
        viewModelScope.launch {
            isBusy.value = true
            val res = engine.prepareApplicationPackage(opportunityId)
            statusBanner.value = res.fold(
                onSuccess = { "Application draft prepared for ${it.programTitle} (${it.officialContactEmail})." },
                onFailure = { "Draft preparation failed: ${it.message}" }
            )
            isBusy.value = false
        }
    }

    fun markSubmitted(opportunityId: String) {
        viewModelScope.launch {
            val res = engine.updateOpportunityStatus(opportunityId, GpuHonestStatus.APPLICATION_SUBMITTED)
            statusBanner.value = res.fold(
                onSuccess = { "${it.programTitle} marked APPLICATION_SUBMITTED." },
                onFailure = { "Update failed: ${it.message}" }
            )
        }
    }

    fun scheduleWorkload(title: String, workloadType: String, opportunityId: String, estimatedCostInr: Double = 0.0) {
        viewModelScope.launch {
            val res = engine.scheduleComputeWorkload(title, workloadType, opportunityId, 1.5, estimatedCostInr)
            statusBanner.value = res.fold(
                onSuccess = { "${it.title}: ${it.status} — ${it.compatibilityNote}" },
                onFailure = { "Schedule blocked: ${it.message}" }
            )
        }
    }

    fun toggleEmergencyStop(active: Boolean) {
        viewModelScope.launch {
            engine.setEmergencyStop(active)
            statusBanner.value = if (active) "EMERGENCY STOP ACTIVE — All GPU grants & compute jobs halted." else "Emergency Stop cleared."
        }
    }

    fun togglePaidGpuLock(locked: Boolean) {
        viewModelScope.launch {
            engine.setPaidGpuLock(locked)
            statusBanner.value = if (locked) "Paid GPU activation LOCKED (Zero-Cost First enforced)." else "Owner unlocked paid GPU evaluation."
        }
    }
}
