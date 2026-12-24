package com.example.samyambrain

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SamyamBrainUiState(
    val selectedTabIndex: Int = 0,
    val isAiBusy: Boolean = false,
    val control: SamyamControlState = SamyamControlState(),
    val projects: List<ManagedProjectScope> = emptyList(),
    val tasks: List<ProjectTaskItem> = emptyList(),
    val nationalResearch: List<NationalDevResearchItem> = emptyList(),
    val futureTechItems: List<FutureTechResearchItem> = emptyList(),
    val revenueLedger: List<BusinessRevenueEntry> = emptyList(),
    val verifiedRevenueInr: Double = 0.0,
    val knowledgeEntries: List<KnowledgeEntry> = emptyList(),
    val auditLogs: List<SamyamAuditLogEntry> = emptyList(),
    val lastDecisionResult: SamyamDecisionResult? = null,
    val lastRecoveryReport: AutoRecoveryReport? = null,
    val lastAiResponse: String? = null,
    val statusBanner: String? = null,
    val errorBanner: String? = null
)

class SamyamBrainViewModel(
    private val repository: SamyamAndGeniusRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SamyamBrainUiState())
    val uiState: StateFlow<SamyamBrainUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTabIndex = index.coerceIn(0, 6)) }
    }

    fun notifyBanner(message: String, isError: Boolean) {
        _uiState.update {
            if (isError) it.copy(errorBanner = message, statusBanner = null)
            else it.copy(statusBanner = message, errorBanner = null)
        }
    }

    fun refresh() {
        val control = repository.loadControlState()
        val projects = repository.loadProjects()
        val tasks = repository.loadTasks()
        val research = repository.loadNationalResearch()
        val futureTech = repository.loadFutureTechItems()
        val ledger = repository.loadRevenueLedger()
        val verifiedRev = repository.verifiedRevenueTotalInr()
        val knowledge = repository.loadKnowledgeEntries()
        val audits = repository.loadAuditLogs()
        _uiState.update {
            it.copy(
                control = control,
                projects = projects,
                tasks = tasks,
                nationalResearch = research,
                futureTechItems = futureTech,
                revenueLedger = ledger,
                verifiedRevenueInr = verifiedRev,
                knowledgeEntries = knowledge,
                auditLogs = audits
            )
        }
    }

    fun advanceCycle() {
        repository.advanceExecutionCycle()
            .onSuccess { c ->
                _uiState.update {
                    it.copy(
                        statusBanner = "Samyam cycle #${c.totalCyclesRun}: ${c.lastStageCompleted.name} (${c.lastStageCompleted.order}/12, ₹0.00).",
                        errorBanner = null
                    )
                }
                refresh()
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorBanner = err.message, statusBanner = null) }
                refresh()
            }
    }

    fun toggleEmergencyStop() {
        val next = !_uiState.value.control.emergencyStopActive
        repository.setEmergencyStop(next)
        _uiState.update {
            it.copy(
                statusBanner = if (next) "Emergency Stop ENGAGED — all autonomous tasks halted." else "Emergency Stop released.",
                errorBanner = null
            )
        }
        refresh()
    }

    fun togglePause() {
        val next = !_uiState.value.control.paused
        repository.setPaused(next)
        _uiState.update {
            it.copy(statusBanner = if (next) "Samyam execution PAUSED." else "Samyam execution RESUMED.", errorBanner = null)
        }
        refresh()
    }

    fun evaluateAction(summary: String, estimatedCostInr: Double, approvalCategory: OwnerApprovalCategory) {
        val result = SamyamDecisionEngine.evaluate(
            SamyamDecisionInput(
                actionSummary = summary.trim(),
                estimatedCostInr = estimatedCostInr,
                approvalCategory = approvalCategory
            )
        )
        repository.appendAudit("SUPREME_SAMYAM_BRAIN", "DECISION_CHECK", result.verdict.name, "${summary.take(80)} → ${result.reason}")
        _uiState.update {
            it.copy(
                lastDecisionResult = result,
                statusBanner = if (result.verdict == SamyamDecisionVerdict.ALLOW) result.reason else null,
                errorBanner = if (result.verdict != SamyamDecisionVerdict.ALLOW) result.reason else null
            )
        }
        refresh()
    }

    fun askSamyamAi(prompt: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAiBusy = true, errorBanner = null) }
            SamyamReasoningClient.analyzeWithSamyamGuard(prompt)
                .onSuccess { answer ->
                    repository.appendAudit("SUPREME_SAMYAM_BRAIN", "FIREBASE_AI_ANALYSIS", "ALLOW", prompt.take(80))
                    _uiState.update {
                        it.copy(isAiBusy = false, lastAiResponse = answer, statusBanner = "Live Firebase AI analysis complete.")
                    }
                    refresh()
                }
                .onFailure { err ->
                    repository.appendAudit("SUPREME_SAMYAM_BRAIN", "FIREBASE_AI_UNAVAILABLE", "OWNER_SETUP_REQUIRED", err.message ?: "Unavailable")
                    _uiState.update {
                        it.copy(isAiBusy = false, errorBanner = "AI unavailable: ${err.message ?: "Check network / Firebase AI Logic setup"}")
                    }
                    refresh()
                }
        }
    }

    fun enqueueTask(projectId: String, title: String, agentCode: String, estimatedCostInr: Double = 0.0) {
        repository.enqueueTask(
            projectId = projectId,
            title = title,
            assignedAgentCode = agentCode,
            estimatedCostInr = estimatedCostInr,
            approvalCategory = if (estimatedCostInr > 0.0) OwnerApprovalCategory.PAYMENT_OR_PURCHASE else OwnerApprovalCategory.NONE
        ).onSuccess { t ->
            _uiState.update { it.copy(statusBanner = "Task queued: ${t.title} (${t.status.name}).", errorBanner = null) }
            refresh()
        }.onFailure { err ->
            _uiState.update { it.copy(errorBanner = err.message, statusBanner = null) }
            refresh()
        }
    }

    fun retryTask(taskId: String) {
        repository.retryFailedTask(taskId)
            .onSuccess { t ->
                _uiState.update { it.copy(statusBanner = "Retried ${t.title} (${t.retryCount}/${t.maxRetries}).", errorBanner = null) }
                refresh()
            }
            .onFailure { err -> _uiState.update { it.copy(errorBanner = err.message) } }
    }

    fun markTaskFailed(taskId: String) {
        repository.updateTaskStatus(taskId, BrainExecutionStatus.FAILED, "Marked failed for recovery test")
            .onSuccess { refresh() }
            .onFailure { err -> _uiState.update { it.copy(errorBanner = err.message) } }
    }

    fun autoRecoverStalledWork() {
        val report = SamyamAutoRecoveryEngine.runAutoRecoverySweep(repository)
        _uiState.update {
            it.copy(
                lastRecoveryReport = report,
                statusBanner = if (!report.blockedByOwnerControl) report.summaryHindi else null,
                errorBanner = if (report.blockedByOwnerControl) report.summaryHindi else null
            )
        }
        refresh()
    }

    fun addResearchBrief(domain: String, title: String, summary: String, confidence: ResearchConfidence, sourceDate: String, sourceNote: String) {
        repository.addNationalResearch(
            NationalDevResearchItem(
                id = "",
                domain = domain.trim().ifBlank { "Education" },
                title = title.trim(),
                summary = summary.trim(),
                classification = confidence,
                sourceDate = sourceDate.trim().ifBlank { "2026-12-23" },
                sourceNote = sourceNote.trim().ifBlank { "Owner-provided public reference" }
            )
        ).onSuccess {
            _uiState.update { it.copy(statusBanner = "Research logged (${it.nationalResearch.size + 1}).", errorBanner = null) }
            refresh()
        }.onFailure { err ->
            _uiState.update { it.copy(errorBanner = err.message) }
        }
    }

    fun addFutureTech(field: String, topic: String, feasibility: String, costNote: String, roadmap: String, level: ResearchConfidence) {
        repository.addFutureTechItem(
            FutureTechResearchItem(
                id = "",
                field = field.trim().ifBlank { "Artificial Intelligence" },
                topic = topic.trim(),
                feasibility = feasibility.trim().ifBlank { "Preliminary" },
                estimatedCostNote = costNote.trim().ifBlank { "₹0.00 open-source prototype" },
                roadmapSummary = roadmap.trim(),
                evidenceLevel = level
            )
        ).onSuccess {
            _uiState.update { it.copy(statusBanner = "Future tech brief logged: ${it.futureTechItems.size + 1}.", errorBanner = null) }
            refresh()
        }.onFailure { err -> _uiState.update { it.copy(errorBanner = err.message) } }
    }

    fun addKnowledge(topic: String, takeaway: String, sourceDate: String, confidence: ResearchConfidence, outcome: String) {
        if (topic.isBlank() || takeaway.isBlank()) {
            _uiState.update { it.copy(errorBanner = "Topic and takeaway are required.") }
            return
        }
        repository.addKnowledgeEntry(topic, takeaway, sourceDate.ifBlank { "2026-12-23" }, confidence, outcome)
        _uiState.update { it.copy(statusBanner = "Knowledge entry saved (model weights NOT retrained).", errorBanner = null) }
        refresh()
    }

    fun recordRevenue(projectId: String, description: String, amountInr: Double, verified: Boolean, verificationRef: String) {
        repository.recordRevenueEntry(
            BusinessRevenueEntry("", projectId, description, amountInr, verified, verificationRef, 0L)
        ).onSuccess { e ->
            _uiState.update {
                it.copy(
                    statusBanner = if (e.paymentVerified) "Verified revenue recorded: ₹${e.amountInr}." else "Unverified entry logged (excluded from ₹ totals).",
                    errorBanner = null
                )
            }
            refresh()
        }.onFailure { err -> _uiState.update { it.copy(errorBanner = err.message) } }
    }

    fun clearBanners() {
        _uiState.update { it.copy(statusBanner = null, errorBanner = null) }
    }

    fun exportStatusReports() {
        runCatching { repository.exportStatusReports() }
            .onSuccess { (geniusFile, samyamFile) ->
                _uiState.update {
                    it.copy(
                        statusBanner = "Exported ${geniusFile.name} & ${samyamFile.name} (app-private reports, ₹0.00).",
                        errorBanner = null
                    )
                }
                refresh()
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorBanner = err.message ?: "Export failed.") }
            }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SamyamBrainViewModel(
                repository = SamyamAndGeniusRepository(context.applicationContext)
            ) as T
        }
    }
}
