package com.example.empire41

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase41EmpireDailyCycleEntity
import com.example.data.local.Phase41EmpireDailyStepEntity
import com.example.data.local.Phase41EmpireGovernanceEntity
import com.example.data.local.Phase41EmpireInfraReadinessEntity
import com.example.data.local.Phase41EmpireOwnerGateEntity
import com.example.data.local.Phase41EmpireSubCeoEntity
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.example.marketing29.MarketingRevenueEngine
import com.example.ott40.OttContentFormat
import com.example.ott40.PaAbXstreemOttEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Phase41EmpireUiState(
    val isLoading: Boolean = true,
    val subCeos: List<Phase41EmpireSubCeoEntity> = emptyList(),
    val dailyCycles: List<Phase41EmpireDailyCycleEntity> = emptyList(),
    val dailySteps: List<Phase41EmpireDailyStepEntity> = emptyList(),
    val infraPillars: List<Phase41EmpireInfraReadinessEntity> = emptyList(),
    val governance: Phase41EmpireGovernanceEntity? = null,
    val ownerGates: List<Phase41EmpireOwnerGateEntity> = emptyList(),
    val snapshot: EmpireCrossEngineSnapshot = EmpireCrossEngineSnapshot(),
    val statusBanner: String = Phase41EmpireCatalog.TECHNICAL_HONESTY_PRINCIPLE
)

class Phase41EmpireOsViewModel(
    private val context: Context,
    private val database: CinemaAppDatabase = CinemaAppDatabase.getDatabase(context),
    private val marketingEngine: MarketingRevenueEngine = MarketingRevenueEngine(database),
    private val ceoEngine: CeoOrchestrationEngine = CeoOrchestrationEngine(
        database = database,
        marketingEngine = marketingEngine
    ),
    private val ottEngine: PaAbXstreemOttEngine = PaAbXstreemOttEngine(
        database = database,
        ceoEngine = ceoEngine,
        marketingEngine = marketingEngine,
        context = context
    ),
    private val evolveEngine: SelfEvolvingIntelligenceEngine = SelfEvolvingIntelligenceEngine(
        database = database,
        ceoEngine = ceoEngine,
        context = context
    ),
    private val engine: Phase41EmpireOsEngine = Phase41EmpireOsEngine(
        database = database,
        ceoEngine = ceoEngine,
        ottEngine = ottEngine,
        marketingEngine = marketingEngine,
        evolveEngine = evolveEngine,
        context = context
    )
) : ViewModel() {

    private val _uiState = MutableStateFlow(Phase41EmpireUiState())
    val uiState: StateFlow<Phase41EmpireUiState> = _uiState.asStateFlow()

    private data class FirstTriple(
        val subCeos: List<Phase41EmpireSubCeoEntity>,
        val cycles: List<Phase41EmpireDailyCycleEntity>,
        val steps: List<Phase41EmpireDailyStepEntity>
    )

    private data class SecondTriple(
        val infra: List<Phase41EmpireInfraReadinessEntity>,
        val governance: Phase41EmpireGovernanceEntity?,
        val gates: List<Phase41EmpireOwnerGateEntity>
    )

    init {
        viewModelScope.launch {
            engine.ensureInitialized()
            refreshSnapshot()
        }
        viewModelScope.launch {
            val first = combine(
                engine.observeSubCeos(),
                engine.observeDailyCycles(),
                engine.observeDailySteps()
            ) { ceos, cycles, steps -> FirstTriple(ceos, cycles, steps) }

            val second = combine(
                engine.observeInfraReadiness(),
                engine.observeGovernance(),
                engine.observeOwnerGates()
            ) { infra, gov, gates -> SecondTriple(infra, gov, gates) }

            combine(first, second) { a, b -> a to b }.collect { (a, b) ->
                val snap = engine.collectCrossEngineSnapshot()
                _uiState.update { cur ->
                    cur.copy(
                        isLoading = false,
                        subCeos = a.subCeos,
                        dailyCycles = a.cycles,
                        dailySteps = a.steps,
                        infraPillars = b.infra,
                        governance = b.governance,
                        ownerGates = b.gates,
                        snapshot = snap
                    )
                }
            }
        }
    }

    private fun refreshSnapshot() {
        viewModelScope.launch {
            val snap = engine.collectCrossEngineSnapshot()
            _uiState.update { it.copy(snapshot = snap) }
        }
    }

    fun dispatchDirective(
        role: EmpireSubCeoRole,
        title: String,
        details: String,
        proposedSpendUsd: Double,
        touchesExternalApi: Boolean
    ) {
        viewModelScope.launch {
            val res = engine.dispatchExecutiveDirective(
                role = role,
                directiveTitle = title,
                directiveDetails = details,
                proposedSpendUsd = proposedSpendUsd,
                touchesExternalApi = touchesExternalApi
            )
            _uiState.update { it.copy(statusBanner = res.message) }
            refreshSnapshot()
        }
    }

    fun runAutonomousDailyCycle(
        storyTheme: String,
        format: OttContentFormat,
        languageCode: String,
        genre: String
    ) {
        viewModelScope.launch {
            val res = engine.executeAutonomousDailyOperationsCycle(
                storyTheme = storyTheme,
                contentFormat = format,
                primaryLanguageCode = languageCode,
                genre = genre
            )
            _uiState.update { it.copy(statusBanner = res.message) }
            refreshSnapshot()
        }
    }

    fun requestOwnerGate(
        domain: OwnerAuthorityDomain,
        subCeo: EmpireSubCeoRole,
        title: String,
        financialImpactUsd: Double
    ) {
        viewModelScope.launch {
            val res = engine.requestOwnerFinalAuthorityGate(
                domain = domain,
                requestedBySubCeo = subCeo,
                title = title,
                justification = domain.enforcementRule,
                estimatedFinancialImpactUsd = financialImpactUsd
            )
            _uiState.update { it.copy(statusBanner = res.message) }
            refreshSnapshot()
        }
    }

    fun resolveOwnerGate(gateId: String, approved: Boolean) {
        viewModelScope.launch {
            val res = engine.resolveOwnerFinalAuthorityGate(gateId, approved)
            _uiState.update { it.copy(statusBanner = res.message) }
            refreshSnapshot()
        }
    }

    fun updateGovernance(
        mode: EmpireOperatingMode? = null,
        emergencyStop: Boolean? = null,
        loopPaused: Boolean? = null,
        externalLocked: Boolean? = null,
        spendingLocked: Boolean? = null
    ) {
        viewModelScope.launch {
            val res = engine.updateEmpireGovernance(
                empireMode = mode,
                empireEmergencyStop = emergencyStop,
                autonomousLoopPaused = loopPaused,
                externalActionsLocked = externalLocked,
                financialSpendingLocked = spendingLocked
            )
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun generateUnifiedReport() {
        viewModelScope.launch {
            val res = engine.generateUnifiedEmpireReport()
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return Phase41EmpireOsViewModel(context.applicationContext) as T
        }
    }
}
