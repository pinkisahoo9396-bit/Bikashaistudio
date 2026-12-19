package com.example.brain48

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.mayavisupreme.MayaviAutonomyMode
import com.example.mayavisupreme.MayaviDigitalAgreementType
import com.example.mayavisupreme.MayaviUnifiedCommand
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Phase48CompanyBrainUiState(
    val control: Phase48BrainControlEntity = Phase48BrainControlEntity(),
    val departments: List<Phase48BrainDepartmentEntity> = emptyList(),
    val techEngines: List<Phase48BikashTechEngineEntity> = emptyList(),
    val researchIntel: List<Phase48TechResearchIntelEntity> = emptyList(),
    val upgrades: List<Phase48SoftwareUpgradeEntity> = emptyList(),
    val dailySteps: List<Phase48DailyOperationStepEntity> = emptyList(),
    val actionRuns: List<Phase48BrainActionRunEntity> = emptyList(),
    val auditLogs: List<Phase48BrainAuditLogEntity> = emptyList(),
    // MAYAVI Supreme Intelligence Unified Upgrade State (No duplicate AI CEO!)
    val mayaviControl: MayaviSupremeControlEntity = MayaviSupremeControlEntity(),
    val superCrewDepartments: List<MayaviSuperCrewDepartmentEntity> = emptyList(),
    val superCrewTasks: List<MayaviSuperCrewTaskEntity> = emptyList(),
    val sharedMemory: List<MayaviSharedMemoryEntity> = emptyList(),
    val legacyCinemaProjects: List<MayaviLegacyCinemaProjectEntity> = emptyList(),
    val gpuJobs: List<MayaviGpuOrchestrationJobEntity> = emptyList(),
    val digitalAgreements: List<MayaviDigitalAgreementEntity> = emptyList(),
    val statusBanner: String = "MAYAVI SUPREME INTELLIGENCE • Unified BIKASH AI Company Brain Ready • Owner: Bikash Kumar Naik",
    val isBusy: Boolean = false
)

class Phase48CompanyBrainViewModel(
    application: Application,
    engineOverride: Phase48CompanyBrainEngine? = null
) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, null)

    private val engine = engineOverride ?: Phase48CompanyBrainEngine(CinemaAppDatabase.getDatabase(application), application)
    private val mayavi = engine.mayaviSupremeEngine

    private val statusBanner = MutableStateFlow("MAYAVI Supreme Intelligence Ready • 20 Super Crew Depts • ₹0 Budget Cap • Zero-Duplication Unified Brain")
    private val isBusy = MutableStateFlow(false)

    private val coreFlow = combine(
        engine.observeControl(),
        engine.observeDepartments(),
        engine.observeTechEngines(),
        engine.observeResearchIntel(),
        engine.observeUpgrades()
    ) { ctrl, depts, engines, intel, upgrades ->
        CoreBrainData(ctrl ?: Phase48BrainControlEntity(), depts, engines, intel, upgrades)
    }

    private val opsFlow = combine(
        engine.observeDailySteps(),
        engine.observeActionRuns(),
        engine.observeAuditLogs(),
        statusBanner,
        isBusy
    ) { steps, runs, logs, banner, busy ->
        OpsBrainData(steps, runs, logs, banner, busy)
    }

    private val mayaviCoreFlow = combine(
        mayavi.observeControl(),
        mayavi.observeSuperCrewDepartments(),
        mayavi.observeSuperCrewTasks(),
        mayavi.observeSharedMemory()
    ) { ctrl, crew, tasks, mem ->
        MayaviCoreData(ctrl ?: MayaviSupremeControlEntity(), crew, tasks, mem)
    }

    private val mayaviExtFlow = combine(
        mayavi.observeLegacyCinemaProjects(),
        mayavi.observeGpuOrchestrationJobs(),
        mayavi.observeDigitalAgreements()
    ) { legacy, gpu, agreements ->
        MayaviExtData(legacy, gpu, agreements)
    }

    val uiState: StateFlow<Phase48CompanyBrainUiState> = combine(
        coreFlow,
        opsFlow,
        mayaviCoreFlow,
        mayaviExtFlow
    ) { core, ops, mCore, mExt ->
        Phase48CompanyBrainUiState(
            control = core.control,
            departments = core.departments,
            techEngines = core.techEngines,
            researchIntel = core.researchIntel,
            upgrades = core.upgrades,
            dailySteps = ops.dailySteps,
            actionRuns = ops.actionRuns,
            auditLogs = ops.auditLogs,
            mayaviControl = mCore.control,
            superCrewDepartments = mCore.superCrewDepartments,
            superCrewTasks = mCore.superCrewTasks,
            sharedMemory = mCore.sharedMemory,
            legacyCinemaProjects = mExt.legacyCinemaProjects,
            gpuJobs = mExt.gpuJobs,
            digitalAgreements = mExt.digitalAgreements,
            statusBanner = ops.statusBanner,
            isBusy = ops.isBusy
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Phase48CompanyBrainUiState())

    init {
        viewModelScope.launch {
            engine.ensureInitialized()
        }
    }

    fun triggerOneClick(action: OneClickBrainAction) {
        viewModelScope.launch {
            isBusy.value = true
            val res = engine.executeOneClickAction(action)
            statusBanner.value = res.fold(
                onSuccess = { "${it.actionTitle} [${it.status}]: ${it.resultSummary}" },
                onFailure = { "${action.title} blocked/failed: ${it.message}" }
            )
            isBusy.value = false
        }
    }

    fun clearEmergencyStop() {
        viewModelScope.launch {
            engine.clearEmergencyStop()
            statusBanner.value = "Owner cleared Global Emergency Stop across all company engines."
        }
    }

    fun resolveUpgrade(upgradeId: String, approve: Boolean) {
        viewModelScope.launch {
            val res = engine.approveOrRejectUpgrade(upgradeId, approve)
            statusBanner.value = res.fold(
                onSuccess = { "Upgrade ${it.upgradeId} -> ${it.stageCode}" },
                onFailure = { "Error: ${it.message}" }
            )
        }
    }

    fun rollbackUpgrade(upgradeId: String) {
        viewModelScope.launch {
            val res = engine.rollbackUpgrade(upgradeId)
            statusBanner.value = res.fold(
                onSuccess = { "Rolled back ${it.upgradeId} to ${it.rollbackPointTag}." },
                onFailure = { "Rollback failed: ${it.message}" }
            )
        }
    }

    // ---- MAYAVI SUPREME INTELLIGENCE ACTIONS ----

    fun setMayaviAutonomyMode(mode: MayaviAutonomyMode) {
        viewModelScope.launch {
            mayavi.setAutonomyMode(mode)
            statusBanner.value = "Autonomy Mode switched to ${mode.displayName}: ${mode.summary}"
        }
    }

    fun runMayaviUnifiedCommand(command: MayaviUnifiedCommand) {
        viewModelScope.launch {
            isBusy.value = true
            val res = mayavi.executeUnifiedCommand(command)
            statusBanner.value = res.fold(
                onSuccess = { it.summary },
                onFailure = { "${command.displayTitle} blocked: ${it.message}" }
            )
            isBusy.value = false
        }
    }

    fun requestSuperCrewRevision(taskId: String, requestingDeptCode: String, note: String) {
        viewModelScope.launch {
            val res = mayavi.requestDepartmentRevision(taskId, requestingDeptCode, note)
            statusBanner.value = res.fold(
                onSuccess = { "Revision #${it.revisionCount} logged on ${it.title} by $requestingDeptCode." },
                onFailure = { "Revision failed: ${it.message}" }
            )
        }
    }

    fun createLegacyCinemaProject(
        title: String,
        cinemaMode: String,
        captureSourceMode: String,
        participantsCsv: String,
        allParticipantsConsented: Boolean,
        copyrightRightsVerified: Boolean,
        originalCreatorCredits: String,
        originalActorCredits: String,
        originalMusicCredits: String,
        creditsOnlyDisclaimerAccepted: Boolean
    ) {
        viewModelScope.launch {
            val res = mayavi.createLegacyCinemaProject(
                title = title,
                cinemaMode = cinemaMode,
                captureSourceMode = captureSourceMode,
                participantsCsv = participantsCsv,
                allParticipantsConsented = allParticipantsConsented,
                copyrightRightsVerified = copyrightRightsVerified,
                originalCreatorCredits = originalCreatorCredits,
                originalActorCredits = originalActorCredits,
                originalMusicCredits = originalMusicCredits,
                creditsOnlyRightsDisclaimerAccepted = creditsOnlyDisclaimerAccepted
            )
            statusBanner.value = res.fold(
                onSuccess = { "Legacy Cinema created: ${it.title} [${it.honestRenderStatus}]" },
                onFailure = { "Legacy Cinema blocked: ${it.message}" }
            )
        }
    }

    fun enqueueZeroCostGpuJob(workloadType: String, providerAdapterCode: String, isPaid: Boolean = false, estInr: Double = 0.0) {
        viewModelScope.launch {
            val res = mayavi.enqueueGpuJob(
                projectId = "active_studio_project",
                workloadType = workloadType,
                providerAdapterCode = providerAdapterCode,
                isPaidProvider = isPaid,
                estimatedCostInr = estInr
            )
            statusBanner.value = res.fold(
                onSuccess = { "Queued ${it.jobCode} on ${it.providerAdapterCode} (${it.honestStatus})" },
                onFailure = { "GPU Guard blocked: ${it.message}" }
            )
        }
    }

    fun recoverGpuJob(jobId: String) {
        viewModelScope.launch {
            val res = mayavi.recordGpuJobFailureAndRecover(jobId, "External free GPU quota timeout — safe retry queued")
            statusBanner.value = res.fold(
                onSuccess = { "GPU Job ${it.jobCode} -> ${it.queueStatus} (Retry ${it.retryCount}/${it.maxRetries})" },
                onFailure = { "Recovery failed: ${it.message}" }
            )
        }
    }

    fun prepareDigitalAgreementDraft(partnerName: String, partnerEmail: String, type: MayaviDigitalAgreementType, equityPct: Double = 0.0) {
        viewModelScope.launch {
            val res = mayavi.prepareDigitalAgreementDraft(
                partnerName = partnerName,
                partnerEmail = partnerEmail,
                agreementType = type,
                includesEquityProposal = equityPct > 0.0,
                proposedEquityPercent = equityPct
            )
            statusBanner.value = res.fold(
                onSuccess = { "Prepared ${it.agreementType} draft for ${it.partnerName} (${it.honestStatus})" },
                onFailure = { "Agreement Guard blocked: ${it.message}" }
            )
        }
    }

    fun generateAgreementPdfDraft(agreementId: String) {
        viewModelScope.launch {
            val res = mayavi.generateAgreementPdfDraft(agreementId)
            statusBanner.value = res.fold(
                onSuccess = { "Local PDF draft generated: ${it.pdfDraftPath}" },
                onFailure = { "PDF draft failed: ${it.message}" }
            )
        }
    }

    fun attemptOfficialGmailSend(agreementId: String) {
        viewModelScope.launch {
            val res = mayavi.attemptSendAgreementViaOfficialGmail(agreementId)
            statusBanner.value = res.fold(
                onSuccess = { it },
                onFailure = { it.message ?: "Gmail OAuth pending." }
            )
        }
    }

    fun attemptFinalizeESignature(agreementId: String) {
        viewModelScope.launch {
            val res = mayavi.attemptFinalizeDigitalSignature(agreementId)
            statusBanner.value = res.fold(
                onSuccess = { it },
                onFailure = { it.message ?: "E-Signature pending." }
            )
        }
    }

    private data class CoreBrainData(
        val control: Phase48BrainControlEntity,
        val departments: List<Phase48BrainDepartmentEntity>,
        val techEngines: List<Phase48BikashTechEngineEntity>,
        val researchIntel: List<Phase48TechResearchIntelEntity>,
        val upgrades: List<Phase48SoftwareUpgradeEntity>
    )

    private data class OpsBrainData(
        val dailySteps: List<Phase48DailyOperationStepEntity>,
        val actionRuns: List<Phase48BrainActionRunEntity>,
        val auditLogs: List<Phase48BrainAuditLogEntity>,
        val statusBanner: String,
        val isBusy: Boolean
    )

    private data class MayaviCoreData(
        val control: MayaviSupremeControlEntity,
        val superCrewDepartments: List<MayaviSuperCrewDepartmentEntity>,
        val superCrewTasks: List<MayaviSuperCrewTaskEntity>,
        val sharedMemory: List<MayaviSharedMemoryEntity>
    )

    private data class MayaviExtData(
        val legacyCinemaProjects: List<MayaviLegacyCinemaProjectEntity>,
        val gpuJobs: List<MayaviGpuOrchestrationJobEntity>,
        val digitalAgreements: List<MayaviDigitalAgreementEntity>
    )
}
