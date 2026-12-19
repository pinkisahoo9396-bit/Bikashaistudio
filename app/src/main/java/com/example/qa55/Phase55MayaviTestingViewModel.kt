package com.example.qa55

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.qa57.Phase57AutonomousTestLabEngine
import com.example.qa57.Phase57SupremeQaSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Phase55TestingUiState(
    val isRunning: Boolean = false,
    val activeCommandLabel: String = Phase55SupremeTestingCeoEngine.MASTER_COMMAND_PHRASE,
    val selectedTabIndex: Int = 0,
    val report: MayaviMasterTestReport? = null,
    val persistedState: Phase55PersistedState = Phase55PersistedState(),
    val masterCompletion: MasterCompletionAuditSummary? = null,
    val phase57Snapshot: Phase57SupremeQaSnapshot? = null,
    val statusBanner: String? = null
)

class Phase55MayaviTestingViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val ceoEngine = Phase55SupremeTestingCeoEngine(application.applicationContext)
    private val phase57LabEngine = Phase57AutonomousTestLabEngine(application.applicationContext)

    private val initialPersisted = ceoEngine.loadPersistedState()

    private val _uiState = MutableStateFlow(
        Phase55TestingUiState(
            persistedState = initialPersisted,
            masterCompletion = Phase56MasterCompletionRegister.buildLiveMasterAudit(
                context = application.applicationContext,
                persistedState = initialPersisted
            )
        )
    )
    val uiState: StateFlow<Phase55TestingUiState> = _uiState.asStateFlow()

    init {
        executeMasterCommand(MasterQaCommand.TEST_EVERYTHING)
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTabIndex = index.coerceIn(0, 5)) }
    }

    fun executeMasterPhrase() {
        executeMasterCommand(MasterQaCommand.TEST_EVERYTHING)
    }

    fun runPhase57CloudLab() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isRunning = true,
                    activeCommandLabel = "PHASE 57 CLOUD ANDROID LAB",
                    statusBanner = "Phase 57 Supreme Cloud Lab running 10-device matrix, 30s QA MP4/ExoPlayer/Gallery & Tier 2 GPU checks..."
                )
            }
            val snap = phase57LabEngine.runFullAutonomousQaLab()
            _uiState.update {
                it.copy(
                    isRunning = false,
                    phase57Snapshot = snap,
                    selectedTabIndex = 5,
                    statusBanner = "Phase 57 Lab (${snap.runId}): PASS=${snap.passCount}, LIVE=${snap.liveVerifiedCount}, FAIL=${snap.failCount}, BLOCKED=${snap.blockedCount}, SETUP=${snap.ownerSetupCount}, Cost=₹0.00"
                )
            }
        }
    }

    fun executeMasterCommand(
        command: MasterQaCommand,
        approvedGalleryImagesCount: Int = 0,
        verifiedMp4FilePath: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isRunning = true,
                    activeCommandLabel = command.buttonLabel,
                    statusBanner = "Supreme AI Testing CEO running: ${command.buttonLabel}..."
                )
            }
            val (report, persisted) = ceoEngine.executeCommand(
                command = command,
                approvedGalleryImagesCount = approvedGalleryImagesCount,
                verifiedMp4FilePath = verifiedMp4FilePath
            )
            val completion = Phase56MasterCompletionRegister.buildLiveMasterAudit(
                context = getApplication<Application>().applicationContext,
                persistedState = persisted,
                approvedGalleryImagesCount = approvedGalleryImagesCount
            )
            val p57Snap = phase57LabEngine.runFullAutonomousQaLab()
            val targetTab = when (command) {
                MasterQaCommand.TEST_COMPLETE_MOVIE_PIPELINE -> 2
                MasterQaCommand.FIND_AND_REPAIR_BUGS -> 3
                MasterQaCommand.GENERATE_MASTER_TEST_REPORT -> 4
                MasterQaCommand.TEST_ALL_20_PRODUCTION_ENGINES,
                MasterQaCommand.TEST_ALL_ANDROID_DEVICES,
                MasterQaCommand.TEST_TABLETS_AND_COMPUTERS,
                MasterQaCommand.SECURITY_AUDIT,
                MasterQaCommand.PERFORMANCE_AUDIT -> 1
                else -> _uiState.value.selectedTabIndex
            }
            _uiState.update {
                it.copy(
                    isRunning = false,
                    report = report,
                    persistedState = persisted,
                    masterCompletion = completion,
                    phase57Snapshot = p57Snap,
                    selectedTabIndex = targetTab,
                    statusBanner = "${command.buttonLabel} complete (${report.runId}): PASS=${report.passedCount}, LIVE=${report.liveVerifiedCount}, FAIL=${report.failedCount}, BLOCKED=${report.blockedCount}, Cost=₹0.00"
                )
            }
        }
    }

    fun toggleSchedulerTrigger(triggerId: String, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = ceoEngine.toggleSchedulerTrigger(triggerId, enabled)
            _uiState.update {
                it.copy(
                    persistedState = updated,
                    statusBanner = "Autonomous scheduler updated ($triggerId -> ${if (enabled) "ENABLED" else "PAUSED"})."
                )
            }
        }
    }

    fun updateOwnerApprovalGate(category: OwnerApprovalCategory, approved: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val note = if (approved) {
                "Explicitly approved by Owner (Bikash Kumar Naik) via Phase 55 Safety Gate."
            } else {
                "Locked by Owner (Bikash Kumar Naik) — execution strictly prohibited until approved."
            }
            val updated = ceoEngine.decideOwnerGate(category, approved, note)
            _uiState.update {
                it.copy(
                    persistedState = updated,
                    statusBanner = "Owner Gate '${category.title}' -> ${if (approved) "OWNER_APPROVED" else "LOCKED_AWAITING_OWNER"} (audit logged)."
                )
            }
        }
    }
}
