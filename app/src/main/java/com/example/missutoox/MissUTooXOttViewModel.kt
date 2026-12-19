package com.example.missutoox

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.ott40.OttContentFormat
import com.example.ott40.PaAbXstreemOttEngine
import com.example.supremeceo42.MissUTooXTakedownReason
import com.example.tier3.brain.Tier31CompanyBrainEngine
import com.example.tier3.production.Tier32OneClickMovieOrchestrator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MissUTooXUiState(
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val selectedTabIndex: Int = 0,
    val snapshot: MissUTooXDivisionSnapshot? = null,
    val statusBanner: String? = null,
    val errorMessage: String? = null
)

class MissUTooXOttViewModel(
    private val engine: MissUTooXOttEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(MissUTooXUiState())
    val uiState: StateFlow<MissUTooXUiState> = _uiState.asStateFlow()

    init {
        refreshSnapshot()
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTabIndex = index.coerceIn(0, 4)) }
    }

    fun refreshSnapshot() {
        viewModelScope.launch {
            runCatching {
                engine.ensureInitialized()
                engine.buildSnapshot()
            }.onSuccess { snap ->
                _uiState.update {
                    it.copy(isLoading = false, isBusy = false, snapshot = snap, errorMessage = null)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isLoading = false, isBusy = false, errorMessage = err.message ?: "Failed to load MISS U TOO X")
                }
            }
        }
    }

    fun runAiCeoCycle() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            runCatching { engine.runMissUTooXAiCeoCycle() }
                .onSuccess { snap ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            snapshot = snap,
                            statusBanner = "MISS U TOO X AI CEO चक्र #${snap.control.totalCyclesRun} पूर्ण (13 विभाग, ₹0.00)।"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
        }
    }

    fun produceAndTransferTitle(
        title: String,
        concept: String,
        genre: String,
        format: OttContentFormat,
        performerName: String,
        performerAgeYears: Int,
        idRef: String,
        consentSigned: Boolean,
        copyrightRef: String,
        copyrightVerified: Boolean,
        scheduledUtcIso: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val req = MissUTooXTransferRequest(
                title = title.trim(),
                storyConcept = concept.trim(),
                genre = genre.trim().ifBlank { "18+ Mature Noir Thriller" },
                format = format,
                performerName = performerName.trim(),
                performerAgeYears = performerAgeYears,
                idVerificationRef = idRef.trim(),
                informedConsentSigned = consentSigned,
                copyrightClearanceRef = copyrightRef.trim(),
                copyrightVerified = copyrightVerified,
                scheduledPremiereUtcIso = scheduledUtcIso.trim().ifBlank { "2026-12-25T18:30:00Z" },
                estimatedCostInr = 0.0,
                ownerApprovedFinance = false
            )
            val result = engine.produceAndTransferFromStudio(req)
            val snap = runCatching { engine.buildSnapshot() }.getOrNull()
            result.onSuccess { item ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        snapshot = snap ?: it.snapshot,
                        statusBanner = "BIKASH AI STUDIO → MISS U TOO X ट्रांसफर पूर्ण: '${item.title}' (${item.releaseStatus})",
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        snapshot = snap ?: it.snapshot,
                        errorMessage = err.message ?: "Transfer blocked by compliance or guard."
                    )
                }
            }
        }
    }

    fun resolveOwnerPublishApproval(contentId: String, approved: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = engine.resolveOwnerPublishApproval(contentId, approved)
            val snap = runCatching { engine.buildSnapshot() }.getOrNull()
            result.onSuccess { item ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        snapshot = snap ?: it.snapshot,
                        statusBanner = "Owner निर्णय रिकॉर्ड हुआ: '${item.title}' → ${item.releaseStatus}"
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, snapshot = snap ?: it.snapshot, errorMessage = err.message) }
            }
        }
    }

    fun registerSubscriber(name: String, ageYears: Int, planCode: String, regionCode: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = engine.registerVerifiedAdultSubscriber(
                displayName = name,
                verifiedAgeYears = ageYears,
                planCode = planCode,
                regionCode = regionCode
            )
            val snap = runCatching { engine.buildSnapshot() }.getOrNull()
            result.onSuccess { acc ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        snapshot = snap ?: it.snapshot,
                        statusBanner = "18+ सब्सक्राइबर पंजीकृत: ${acc.displayName} (${acc.subscriptionStatus})"
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, snapshot = snap ?: it.snapshot, errorMessage = err.message) }
            }
        }
    }

    fun toggleEmergencyStop(active: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            engine.setEmergencyStop(active)
            val snap = engine.buildSnapshot()
            _uiState.update {
                it.copy(
                    isBusy = false,
                    snapshot = snap,
                    statusBanner = if (active) "MISS U TOO X Emergency Stop सक्रिय किया गया।" else "MISS U TOO X सामान्य संचालन बहाल।"
                )
            }
        }
    }

    fun submitTakedownReport(
        contentId: String,
        reporterIdentifier: String,
        reason: MissUTooXTakedownReason,
        details: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = engine.submitTakedownOrAbuseReport(contentId, reporterIdentifier, reason, details)
            val snap = runCatching { engine.buildSnapshot() }.getOrNull()
            result.onSuccess { report ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        snapshot = snap ?: it.snapshot,
                        statusBanner = "रिपोर्ट दर्ज (${report.reportId}) — सुरक्षा हेतु कंटेंट क्वारंटीन किया गया।"
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, snapshot = snap ?: it.snapshot, errorMessage = err.message) }
            }
        }
    }

    fun resolveTakedownReport(reportId: String, executeTakedown: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = engine.resolveTakedownReport(reportId, executeTakedown)
            val snap = runCatching { engine.buildSnapshot() }.getOrNull()
            result.onSuccess { resolved ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        snapshot = snap ?: it.snapshot,
                        statusBanner = "टेकडाउन समीक्षा पूर्ण (${resolved.status})।"
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, snapshot = snap ?: it.snapshot, errorMessage = err.message) }
            }
        }
    }

    fun checkGeoRegionAccess(contentId: String, regionCode: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = engine.validateViewerRegionAccess(contentId, regionCode)
            val snap = runCatching { engine.buildSnapshot() }.getOrNull()
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        snapshot = snap ?: it.snapshot,
                        statusBanner = "क्षेत्र जांच सफल: '$regionCode' में स्ट्रीमिंग अनुमत।"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        snapshot = snap ?: it.snapshot,
                        errorMessage = err.message
                    )
                }
            }
        }
    }

    class Factory(
        private val context: Context? = null,
        private val injectedEngine: MissUTooXOttEngine? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val engine = injectedEngine ?: run {
                val appCtx = requireNotNull(context?.applicationContext) {
                    "Context or injectedEngine is required for MissUTooXOttViewModel.Factory"
                }
                val db = CinemaAppDatabase.getDatabase(appCtx)
                val ceo = CeoOrchestrationEngine(database = db)
                val ott = PaAbXstreemOttEngine(database = db, ceoEngine = ceo, context = appCtx)
                val brain = Tier31CompanyBrainEngine(database = db, context = appCtx)
                val orch = Tier32OneClickMovieOrchestrator(
                    database = db,
                    companyBrain = brain,
                    ottEngine = ott,
                    context = appCtx
                )
                MissUTooXOttEngine(
                    database = db,
                    companyBrain = brain,
                    movieOrchestrator = orch,
                    context = appCtx
                )
            }
            return MissUTooXOttViewModel(engine) as T
        }
    }
}
