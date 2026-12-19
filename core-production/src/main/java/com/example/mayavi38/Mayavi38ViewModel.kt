package com.example.mayavi38

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.AiOwnerApprovalEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase38AiTechProfileEntity
import com.example.data.local.Phase38CapabilityBenchmarkEntity
import com.example.data.local.Phase38CleanRoomProjectEntity
import com.example.data.local.Phase38EthicalSecurityFindingEntity
import com.example.data.local.Phase38EvolutionCycleEntity
import com.example.data.local.Phase38OpenModelEntity
import com.example.data.local.Phase38ProprietaryLabEntity
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.example.marketing29.MarketingRevenueEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Mayavi38UiState(
    val isLoading: Boolean = true,
    val techProfiles: List<Phase38AiTechProfileEntity> = emptyList(),
    val benchmarks: List<Phase38CapabilityBenchmarkEntity> = emptyList(),
    val cleanRoomProjects: List<Phase38CleanRoomProjectEntity> = emptyList(),
    val securityFindings: List<Phase38EthicalSecurityFindingEntity> = emptyList(),
    val openModels: List<Phase38OpenModelEntity> = emptyList(),
    val proprietaryLabs: List<Phase38ProprietaryLabEntity> = emptyList(),
    val evolutionCycles: List<Phase38EvolutionCycleEntity> = emptyList(),
    val ownerApprovals: List<AiOwnerApprovalEntity> = emptyList(),
    val selectedOpenModelCategory: String = "ALL",
    val statusBanner: String = Mayavi38Catalog.ETHICAL_CHARTER_NOTE,
    val lastSecurityInspectionNote: String? = null
)

class Mayavi38ViewModel(
    private val context: Context,
    private val database: CinemaAppDatabase = CinemaAppDatabase.getDatabase(context),
    private val ceoEngine: CeoOrchestrationEngine = CeoOrchestrationEngine(
        database = database,
        marketingEngine = MarketingRevenueEngine(database)
    ),
    private val evolveEngine: SelfEvolvingIntelligenceEngine = SelfEvolvingIntelligenceEngine(
        database = database,
        ceoEngine = ceoEngine,
        context = context
    ),
    private val engine: Mayavi38DigitalIntelEngine = Mayavi38DigitalIntelEngine(
        database = database,
        ceoEngine = ceoEngine,
        evolveEngine = evolveEngine,
        context = context
    )
) : ViewModel() {

    private val _uiState = MutableStateFlow(Mayavi38UiState())
    val uiState: StateFlow<Mayavi38UiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { engine.ensureInitialized() }
        viewModelScope.launch {
            val coreFlow = combine(
                engine.observeTechProfiles(),
                engine.observeBenchmarks(),
                engine.observeCleanRoomProjects(),
                engine.observeSecurityFindings()
            ) { tech, bench, cr, sec -> Quad4(tech, bench, cr, sec) }
            val labFlow = combine(
                engine.observeOpenModels(),
                engine.observeProprietaryLabs(),
                engine.observeEvolutionCycles(),
                ceoEngine.observeApprovals()
            ) { models, labs, cycles, approvals -> Quad4(models, labs, cycles, approvals) }
            combine(coreFlow, labFlow) { c, l -> Pair(c, l) }.collect { (c, l) ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        techProfiles = c.first,
                        benchmarks = c.second,
                        cleanRoomProjects = c.third,
                        securityFindings = c.fourth,
                        openModels = l.first,
                        proprietaryLabs = l.second,
                        evolutionCycles = l.third,
                        ownerApprovals = l.fourth
                    )
                }
            }
        }
    }

    fun selectOpenModelCategory(categoryCode: String) {
        _uiState.update { it.copy(selectedOpenModelCategory = categoryCode) }
    }

    fun launchCleanRoomProject(domainCode: String, title: String, docUrl: String, requirements: String) {
        viewModelScope.launch {
            val res = engine.launchCleanRoomInnovationProject(domainCode, title, docUrl, requirements)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun advanceCleanRoomStep(projectId: String) {
        viewModelScope.launch {
            val res = engine.advanceCleanRoomProjectStep(projectId)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun runFullSecurityAudit() {
        viewModelScope.launch {
            val res = engine.runFullEthicalSecurityAudit()
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun inspectSecurityPayload(payload: String) {
        viewModelScope.launch {
            val res = engine.inspectUserSecurityPayload(payload)
            _uiState.update {
                it.copy(
                    statusBanner = res.message,
                    lastSecurityInspectionNote = "${if (res.success) "PASS" else "BLOCKED"}: ${res.message}"
                )
            }
        }
    }

    fun logLabExperiment(labId: String, note: String) {
        viewModelScope.launch {
            val res = engine.logProprietaryLabExperiment(labId, note, attemptClaimTrained = false)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun runEvolutionCycle(domainCode: String = "VIDEO_GENERATION") {
        viewModelScope.launch {
            val res = engine.runSelfEvolutionResearchCycle(domainCode)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun decideOwnerApproval(approvalId: String, approved: Boolean) {
        viewModelScope.launch {
            val res = ceoEngine.decideOwnerApproval(approvalId, approved)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    private data class Quad4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return Mayavi38ViewModel(context.applicationContext) as T
        }
    }
}
