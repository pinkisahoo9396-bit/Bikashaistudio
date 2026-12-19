package com.example.studio39

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase38ProprietaryLabEntity
import com.example.data.local.Phase39CharacterContinuityEntity
import com.example.data.local.Phase39MovieProductionEntity
import com.example.data.local.Phase39OwnerAuthorityActionEntity
import com.example.data.local.Phase39SceneQcReviewEntity
import com.example.data.local.Phase39StudioDepartmentEntity
import com.example.data.local.Phase39VideoPipelineStageEntity
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.example.marketing29.MarketingRevenueEngine
import com.example.mayavi38.Mayavi38DigitalIntelEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Phase39UiState(
    val isLoading: Boolean = true,
    val studioModules: List<UnifiedStudioModuleCard> = Phase39Catalog.buildUnified15StudioModules(),
    val departments: List<Phase39StudioDepartmentEntity> = emptyList(),
    val selectedDivisionFilter: String = "ALL",
    val productions: List<Phase39MovieProductionEntity> = emptyList(),
    val characters: List<Phase39CharacterContinuityEntity> = emptyList(),
    val sceneQcReviews: List<Phase39SceneQcReviewEntity> = emptyList(),
    val videoPipelineStages: List<Phase39VideoPipelineStageEntity> = emptyList(),
    val authorityActions: List<Phase39OwnerAuthorityActionEntity> = emptyList(),
    val technologyRoadmapLabs: List<Phase38ProprietaryLabEntity> = emptyList(),
    val statusBanner: String = Phase39Catalog.HONESTY_CHARTER_BANNER
)

class Phase39ViewModel(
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
    private val intelEngine: Mayavi38DigitalIntelEngine = Mayavi38DigitalIntelEngine(
        database = database,
        ceoEngine = ceoEngine,
        evolveEngine = evolveEngine,
        context = context
    ),
    private val engine: Phase39SupremeMovieEngine = Phase39SupremeMovieEngine(
        database = database,
        ceoEngine = ceoEngine,
        evolveEngine = evolveEngine,
        intelEngine = intelEngine,
        context = context
    )
) : ViewModel() {

    private val _uiState = MutableStateFlow(Phase39UiState())
    val uiState: StateFlow<Phase39UiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { engine.ensureInitialized() }
        viewModelScope.launch {
            val partA = combine(
                engine.observeDepartments(),
                engine.observeProductions(),
                engine.observeCharacters(),
                engine.observeSceneQcReviews()
            ) { depts, prods, chars, qcs -> Quad4(depts, prods, chars, qcs) }
            val partB = combine(
                engine.observeVideoPipelineStages(),
                engine.observeAuthorityActions(),
                intelEngine.observeProprietaryLabs()
            ) { stages, auths, labs -> Triple(stages, auths, labs) }
            combine(partA, partB) { a, b -> Pair(a, b) }.collect { (a, b) ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        departments = a.first,
                        productions = a.second,
                        characters = a.third,
                        sceneQcReviews = a.fourth,
                        videoPipelineStages = b.first,
                        authorityActions = b.second,
                        technologyRoadmapLabs = b.third
                    )
                }
            }
        }
    }

    fun selectDivisionFilter(divisionCode: String) {
        _uiState.update { it.copy(selectedDivisionFilter = divisionCode) }
    }

    fun launchOneClickMovie(request: Phase39MovieRequest) {
        viewModelScope.launch {
            val res = engine.launchOneClickMovieProduction(request)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun setOperatingMode(productionId: String, mode: StudioOperatingMode) {
        viewModelScope.launch {
            val res = engine.setOperatingMode(productionId, mode)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun advanceProductionStage(productionId: String) {
        viewModelScope.launch {
            val res = engine.advanceProductionStage(productionId, hasVerifiedExternalGpuOrApi = false)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun auditCharacter(characterRecordId: String, updatedFaceRef: String? = null) {
        viewModelScope.launch {
            val res = engine.auditCharacterContinuity(characterRecordId, updatedFaceRef = updatedFaceRef)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun runSceneQc(qcReviewId: String, checklist: SceneQcChecklistInput = SceneQcChecklistInput()) {
        viewModelScope.launch {
            val res = engine.runSceneQualityControl(qcReviewId, checklist)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun approveScene(qcReviewId: String) {
        viewModelScope.launch {
            val res = engine.approveSceneAfterQc(qcReviewId)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun requestOwnerGate(gate: OwnerAuthorityGate39, title: String, impact: String, cost: String) {
        viewModelScope.launch {
            val res = engine.requestOwnerAuthorityAction(gate, title, impact, cost)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun decideOwnerGate(actionId: String, approved: Boolean) {
        viewModelScope.launch {
            val res = engine.decideOwnerAuthorityAction(actionId, approved)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun triggerSelfEvolvingUpgrade(focusDomain: String = "VIDEO_GENERATION") {
        viewModelScope.launch {
            val res = engine.triggerSelfEvolvingStudioUpgrade(focusDomain)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    private data class Quad4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return Phase39ViewModel(context.applicationContext) as T
        }
    }
}
