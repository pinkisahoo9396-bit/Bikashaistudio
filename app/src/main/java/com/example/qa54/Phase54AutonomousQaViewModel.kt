package com.example.qa54

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Phase54AutonomousQaUiState(
    val selectedTabIndex: Int = 0,
    val isRunningSweep: Boolean = false,
    val report: AutonomousQaDashboardReport? = null,
    val lastActionMessage: String? = null
)

/**
 * ViewModel for Phase 54.3 Master Autonomous Multi-Device Testing & QA Dashboard.
 * Runs all diagnostic sweeps off the Main thread on Dispatchers.IO.
 */
class Phase54AutonomousQaViewModel @JvmOverloads constructor(
    application: Application,
    private val engineOverride: Phase54AutonomousQaEngine? = null
) : AndroidViewModel(application) {

    private val engine: Phase54AutonomousQaEngine =
        engineOverride ?: Phase54AutonomousQaEngine(application.applicationContext)

    private val _uiState = MutableStateFlow(Phase54AutonomousQaUiState())
    val uiState: StateFlow<Phase54AutonomousQaUiState> = _uiState.asStateFlow()

    init {
        runAutonomousDiagnosticSweep()
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTabIndex = index.coerceIn(0, 2)) }
    }

    fun runAutonomousDiagnosticSweep(
        approvedGalleryImagesCount: Int = 0,
        verifiedMp4FilePath: String? = null
    ) {
        if (_uiState.value.isRunningSweep) return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isRunningSweep = true,
                    lastActionMessage = "Running autonomous multi-device diagnostics & failure classification..."
                )
            }
            val result = engine.runLiveAutonomousDiagnosticSweep(
                approvedGalleryImagesCount = approvedGalleryImagesCount,
                verifiedMp4FilePath = verifiedMp4FilePath
            )
            _uiState.update {
                it.copy(
                    isRunningSweep = false,
                    report = result,
                    lastActionMessage = "Sweep complete: ${result.passCount} PASS • ${result.blockedCount} BLOCKED • ${result.pendingCount} PENDING • ${result.notSupportedCount} NOT SUPPORTED (₹0.00 spent)."
                )
            }
        }
    }
}
