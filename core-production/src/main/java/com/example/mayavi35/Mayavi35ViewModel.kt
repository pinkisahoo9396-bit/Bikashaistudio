package com.example.mayavi35

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ceo33.CeoOperatingMode
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.AiCeoCompanyConfigEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.MayaviAgentStageRunEntity
import com.example.data.local.MayaviCinemaAgentEntity
import com.example.data.local.MayaviProductionSessionEntity
import com.example.data.local.MayaviVideoSoftwareModuleEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Mayavi35UiState(
    val config: AiCeoCompanyConfigEntity = AiCeoCompanyConfigEntity(),
    val agents: List<MayaviCinemaAgentEntity> = emptyList(),
    val sessions: List<MayaviProductionSessionEntity> = emptyList(),
    val stageRuns: List<MayaviAgentStageRunEntity> = emptyList(),
    val videoSoftwareModules: List<MayaviVideoSoftwareModuleEntity> = emptyList(),
    val statusBanner: String? = null,
    val isBusy: Boolean = false
)

class Mayavi35ViewModel(
    context: Context,
    database: CinemaAppDatabase = CinemaAppDatabase.getDatabase(context),
    private val ceoEngine: CeoOrchestrationEngine = CeoOrchestrationEngine(database),
    private val engine: Mayavi35OrchestratorEngine = Mayavi35OrchestratorEngine(
        database = database,
        ceoEngine = ceoEngine,
        context = context.applicationContext
    )
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _isBusy = MutableStateFlow(false)

    private val coreFlow = combine(
        ceoEngine.observeConfig(),
        engine.observeAgents(),
        engine.observeSessions(),
        engine.observeRecentStageRuns(),
        engine.observeVideoSoftwareModules()
    ) { cfg, agents, sessions, runs, modules ->
        CoreTuple(cfg ?: AiCeoCompanyConfigEntity(), agents, sessions, runs, modules)
    }

    val uiState: StateFlow<Mayavi35UiState> = combine(coreFlow, _statusBanner, _isBusy) { c, banner, busy ->
        Mayavi35UiState(
            config = c.config,
            agents = c.agents,
            sessions = c.sessions,
            stageRuns = c.runs,
            videoSoftwareModules = c.modules,
            statusBanner = banner,
            isBusy = busy
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Mayavi35UiState())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            engine.ensureInitialized()
        }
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

    fun launchOneClickMovie(
        title: String,
        ideaPrompt: String,
        productionType: MayaviProductionType,
        language: MayaviLanguageOption,
        mode: CeoOperatingMode,
        leadCharacterName: String,
        costumeTheme: String,
        requestPaidGpu: Boolean
    ) = runAction {
        engine.createOneClickMovieProduction(
            title = title,
            userIdeaPrompt = ideaPrompt,
            productionType = productionType,
            languageCode = language.code,
            languageDisplayName = language.displayName,
            operatingMode = mode,
            leadCharacterName = leadCharacterName,
            costumeTheme = costumeTheme,
            requestPaidGpuRender = requestPaidGpu
        ).message
    }

    fun advanceSession(sessionId: String, allowSimulatedMediaPlaceholders: Boolean = false) = runAction {
        engine.advanceProductionWorkflow(sessionId, allowSimulatedMediaPlaceholders).message
    }

    fun requestStageRevision(stageRunId: String, reason: String) = runAction {
        engine.requestAgentRevisionAndDetectConflict(
            stageRunId = stageRunId,
            requestingAgentName = "AI Quality Director",
            revisionReason = reason,
            conflictDetected = true
        ).message
    }

    fun updateBvmBenchmark(moduleId: String, note: String) = runAction {
        engine.updateBvmModuleBenchmark(moduleId, note, claimModelTrained = false).message
    }

    fun toggleGlobalPause(paused: Boolean) = runAction {
        ceoEngine.setGlobalAiPaused(paused).message
    }

    fun toggleEmergencyStop(stopped: Boolean) = runAction {
        ceoEngine.triggerEmergencyStop(stopped).message
    }

    private data class CoreTuple(
        val config: AiCeoCompanyConfigEntity,
        val agents: List<MayaviCinemaAgentEntity>,
        val sessions: List<MayaviProductionSessionEntity>,
        val runs: List<MayaviAgentStageRunEntity>,
        val modules: List<MayaviVideoSoftwareModuleEntity>
    )
}
