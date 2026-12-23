package com.example.missutoox75

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

enum class MissUTooX75SubMode {
    XXX_INTERNATIONAL,
    ADULT_SERIES_M75
}

data class MissUTooX75UiState(
    val subMode: MissUTooX75SubMode = MissUTooX75SubMode.XXX_INTERNATIONAL,
    val ageGateSession: AgeGateSession = AgeGateSession(),
    val selectedCategory: XxxOttCategory = XxxOttCategory.XXX_INTERNATIONAL,
    val selectedCountryFilter: String = "ALL",
    val selectedLanguageFilter: String = "ALL",
    val selectedCreatorFilter: String = "ALL",
    val catalog: List<OttCatalogItem> = emptyList(),
    val activeItemId: String? = null,
    val streamingHealth: StreamingHealthCheck? = null,
    val watchHistory: List<WatchHistoryEntry> = emptyList(),
    val favoriteItemIds: Set<String> = emptySet(),
    val playlists: List<OttPlaylist> = emptyList(),
    val moderationReports: List<ModerationReport> = emptyList(),
    val seriesProjects: List<AdultSeriesProject> = emptyList(),
    val selectedSeriesId: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val activeItem: OttCatalogItem?
        get() = catalog.firstOrNull { it.itemId == activeItemId }

    val selectedSeries: AdultSeriesProject?
        get() = seriesProjects.firstOrNull { it.seriesId == selectedSeriesId } ?: seriesProjects.firstOrNull()

    val availableCountries: List<String>
        get() = (listOf("ALL") + catalog.map { it.countryCode.uppercase(Locale.US) }.distinct().sorted())

    val availableLanguages: List<String>
        get() = (listOf("ALL") + catalog.map { it.languageCode.lowercase(Locale.US) }.distinct().sorted())

    val availableCreators: List<String>
        get() = (listOf("ALL") + catalog.map { it.creatorChannel }.distinct().sorted())

    val filteredCatalog: List<OttCatalogItem>
        get() = catalog
            .filter { it.moderationStatus != ModerationStatus.TAKEN_DOWN && it.moderationStatus != ModerationStatus.REJECTED_POLICY }
            .filter { item ->
                when (selectedCategory) {
                    XxxOttCategory.XXX_INTERNATIONAL -> item.categories.contains(XxxOttCategory.XXX_INTERNATIONAL) || item.categories.isNotEmpty()
                    XxxOttCategory.XXX_DESI -> item.categories.contains(XxxOttCategory.XXX_DESI) || item.countryCode.equals("IN", ignoreCase = true)
                    XxxOttCategory.VERIFIED_ADULT -> item.isVerifiedAdultEntertainment
                    else -> item.categories.contains(selectedCategory)
                }
            }
            .filter { selectedCountryFilter == "ALL" || it.countryCode.equals(selectedCountryFilter, ignoreCase = true) }
            .filter { selectedLanguageFilter == "ALL" || it.languageCode.equals(selectedLanguageFilter, ignoreCase = true) }
            .filter { selectedCreatorFilter == "ALL" || it.creatorChannel.equals(selectedCreatorFilter, ignoreCase = true) }
            .let { list ->
                when (selectedCategory) {
                    XxxOttCategory.XXX_POPULAR,
                    XxxOttCategory.XXX_TRENDING -> list.sortedByDescending { it.viewCount }
                    XxxOttCategory.XXX_NEW_RELEASES -> list.sortedByDescending { it.createdAtMs }
                    else -> list
                }
            }
}

class MissUTooX75ViewModel(
    private val repository: AdultSeriesAndXxxRepository,
    private val streamingManager: XxxInternationalStreamingManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(MissUTooX75UiState())
    val uiState: StateFlow<MissUTooX75UiState> = _uiState.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshAll() {
        val age = repository.loadAgeGateSession()
        val catalog = repository.loadCatalog()
        val watch = repository.loadWatchState()
        val reports = repository.loadReports()
        val series = repository.loadSeriesProjects()
        val currentActive = _uiState.value.activeItemId?.takeIf { id -> catalog.any { it.itemId == id } }
        val health = streamingManager.evaluateStreamingHealth(
            item = catalog.firstOrNull { it.itemId == currentActive },
            ageGateSession = age
        )
        _uiState.update {
            it.copy(
                ageGateSession = age,
                catalog = catalog,
                activeItemId = currentActive,
                streamingHealth = health,
                watchHistory = watch.history,
                favoriteItemIds = watch.favoriteItemIds,
                playlists = watch.playlists,
                moderationReports = reports,
                seriesProjects = series,
                selectedSeriesId = it.selectedSeriesId?.takeIf { id -> series.any { s -> s.seriesId == id } }
                    ?: series.firstOrNull()?.seriesId
            )
        }
    }

    fun setSubMode(mode: MissUTooX75SubMode) {
        _uiState.update { it.copy(subMode = mode, errorMessage = null) }
    }

    fun verifyAgeGate(birthYear: Int, birthMonth: Int, birthDay: Int, policyAccepted: Boolean) {
        val session = repository.verifyAndSaveAgeGate(birthYear, birthMonth, birthDay, policyAccepted)
        if (session.isVerified18Plus) {
            _uiState.update {
                it.copy(
                    ageGateSession = session,
                    statusMessage = "18+ verified (${session.verifiedAgeYears} yrs). Isolated MISS U TOO X unlocked.",
                    errorMessage = null
                )
            }
            refreshAll()
        } else {
            val reason = when {
                !policyAccepted -> "Please confirm the lawful non-explicit 18+ compliance declaration."
                session.verifiedAgeYears in 1 until 18 -> "Access denied: strictly 18+ only (calculated age ${session.verifiedAgeYears})."
                else -> "Enter a valid birth date (YYYY-MM-DD)."
            }
            _uiState.update { it.copy(ageGateSession = session, errorMessage = reason, statusMessage = null) }
        }
    }

    fun lockAgeGate() {
        val session = repository.lockAgeGateSession()
        _uiState.update {
            it.copy(
                ageGateSession = session,
                activeItemId = null,
                statusMessage = "18+ session locked.",
                errorMessage = null
            )
        }
        refreshAll()
    }

    fun selectCategory(category: XxxOttCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectCountry(countryCode: String) {
        _uiState.update { it.copy(selectedCountryFilter = countryCode) }
    }

    fun selectLanguage(langCode: String) {
        _uiState.update { it.copy(selectedLanguageFilter = langCode) }
    }

    fun selectCreator(creator: String) {
        _uiState.update { it.copy(selectedCreatorFilter = creator) }
    }

    fun selectItemForPlayback(itemId: String) {
        val state = _uiState.value
        val item = state.catalog.firstOrNull { it.itemId == itemId }
        val health = streamingManager.evaluateStreamingHealth(item, state.ageGateSession)
        if (item != null && health.canAttemptExoPlayer) {
            repository.incrementViewCount(item.itemId)
        }
        _uiState.update {
            it.copy(
                activeItemId = item?.itemId,
                streamingHealth = health,
                statusMessage = if (health.canAttemptExoPlayer) "Loaded ${item?.title} (${health.protocol.name})" else null,
                errorMessage = if (!health.canAttemptExoPlayer) health.message else null
            )
        }
        refreshAll()
    }

    fun addAuthorizedCatalogItem(
        title: String,
        synopsis: String,
        categories: List<XxxOttCategory>,
        countryCode: String,
        languageCode: String,
        creatorChannel: String,
        performerAge: Int,
        kycRef: String,
        consentId: String,
        copyrightRef: String,
        streamUrl: String
    ) {
        val raw = OttCatalogItem(
            itemId = "",
            title = title.trim(),
            synopsis = synopsis.trim(),
            categories = categories.ifEmpty { listOf(XxxOttCategory.XXX_INTERNATIONAL) },
            countryCode = countryCode.trim().uppercase(Locale.US).ifBlank { "IN" },
            languageCode = languageCode.trim().lowercase(Locale.US).ifBlank { "hi" },
            creatorChannel = creatorChannel.trim(),
            performerDeclaredAgeYears = performerAge,
            performerKycRef = kycRef.trim(),
            consentDocumentId = consentId.trim(),
            copyrightOwnershipRef = copyrightRef.trim(),
            streamUrl = streamUrl.trim(),
            protocol = OttStreamProtocol.UNSUPPORTED,
            contentSha256 = ""
        )
        repository.addCatalogItem(raw)
            .onSuccess { added ->
                _uiState.update {
                    it.copy(
                        statusMessage = "Verified item added: ${added.title} (${added.protocol.name}).",
                        errorMessage = null
                    )
                }
                refreshAll()
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message, statusMessage = null) }
            }
    }

    fun toggleFavorite(itemId: String) {
        repository.toggleFavorite(itemId)
        refreshAll()
    }

    fun recordPlaybackProgress(itemId: String, title: String, positionMs: Long, durationMs: Long) {
        repository.recordWatchProgress(itemId, title, positionMs, durationMs)
        refreshAll()
    }

    fun createPlaylist(name: String, initialItemId: String? = null) {
        repository.createPlaylist(name, initialItemId)
            .onSuccess {
                _uiState.update { it.copy(statusMessage = "Playlist '$name' created.", errorMessage = null) }
                refreshAll()
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message) }
            }
    }

    fun addItemToPlaylist(playlistId: String, itemId: String) {
        repository.addItemToPlaylist(playlistId, itemId)
        _uiState.update { it.copy(statusMessage = "Item added to playlist.", errorMessage = null) }
        refreshAll()
    }

    fun deleteCatalogItem(itemId: String) {
        if (repository.deleteCatalogItem(itemId)) {
            _uiState.update {
                it.copy(
                    activeItemId = if (it.activeItemId == itemId) null else it.activeItemId,
                    statusMessage = "Catalog item removed.",
                    errorMessage = null
                )
            }
            refreshAll()
        }
    }

    fun submitReport(itemId: String, reasonCode: String, details: String) {
        repository.submitModerationReport(itemId, "Owner / Viewer", reasonCode, details)
            .onSuccess { rep ->
                _uiState.update { it.copy(statusMessage = "Report submitted (${rep.reportId}).", errorMessage = null) }
                refreshAll()
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message) }
            }
    }

    fun resolveReport(reportId: String, executeTakedown: Boolean) {
        repository.resolveModerationReport(reportId, executeTakedown)
            .onSuccess { rep ->
                _uiState.update {
                    it.copy(
                        statusMessage = if (executeTakedown) "Takedown executed for ${rep.itemId}." else "Report dismissed.",
                        errorMessage = null
                    )
                }
                refreshAll()
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message) }
            }
    }

    // ---- Mission 75 Adult Series Actions ----

    fun selectSeries(seriesId: String) {
        _uiState.update { it.copy(selectedSeriesId = seriesId) }
    }

    fun createSeries(title: String, genre: String, logline: String, languageCode: String, consentPolicyRef: String) {
        repository.createSeriesProject(title, genre, logline, languageCode, consentPolicyRef)
            .onSuccess { project ->
                _uiState.update {
                    it.copy(
                        selectedSeriesId = project.seriesId,
                        statusMessage = "Series created: ${project.title} (18+ fictional adult only).",
                        errorMessage = null
                    )
                }
                refreshAll()
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message) }
            }
    }

    fun addSeason(seriesId: String, title: String) {
        repository.addSeasonToSeries(seriesId, title)
            .onSuccess {
                _uiState.update { it.copy(statusMessage = "New season added.", errorMessage = null) }
                refreshAll()
            }
            .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message) } }
    }

    fun addEpisode(seriesId: String, seasonNumber: Int, title: String, screenplaySummary: String, consentId: String) {
        repository.addEpisodeToSeason(seriesId, seasonNumber, title, screenplaySummary, consentId)
            .onSuccess {
                _uiState.update { it.copy(statusMessage = "Episode added to Season $seasonNumber.", errorMessage = null) }
                refreshAll()
            }
            .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message) } }
    }

    fun addCharacter(
        seriesId: String,
        name: String,
        declaredAdultAge: Int,
        role: String,
        visualDnaSummary: String,
        consentId: String,
        realPersonRefUsed: Boolean,
        nonExplicitRefUri: String
    ) {
        val profile = FictionalAdultCharacterProfile(
            characterId = "",
            name = name,
            declaredAdultAgeYears = declaredAdultAge,
            role = role,
            visualDnaSummary = visualDnaSummary,
            isFictionalOnly = !realPersonRefUsed,
            referencePhotoUris = if (nonExplicitRefUri.isNotBlank()) listOf(nonExplicitRefUri.trim()) else emptyList(),
            consentAttestationId = consentId.trim(),
            realPersonReferenceUsed = realPersonRefUsed
        )
        repository.addCharacterToSeries(seriesId, profile)
            .onSuccess {
                _uiState.update { it.copy(statusMessage = "Adult character added: ${profile.name} (${profile.declaredAdultAgeYears} yrs).", errorMessage = null) }
                refreshAll()
            }
            .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message) } }
    }

    fun deleteCharacterRefs(seriesId: String, characterId: String) {
        repository.deleteCharacterMediaReferences(seriesId, characterId)
            .onSuccess {
                _uiState.update { it.copy(statusMessage = "Character photo/voice references cleared.", errorMessage = null) }
                refreshAll()
            }
            .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message) } }
    }

    fun wipeAllPersonalRefsAndHistory() {
        repository.deleteAllPersonalDataAndMediaRefs()
        _uiState.update {
            it.copy(
                activeItemId = null,
                statusMessage = "All uploaded photo/voice references, watch history, and 18+ session cleared.",
                errorMessage = null
            )
        }
        refreshAll()
    }

    fun clearBanners() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun exportStatusReport() {
        runCatching { repository.exportStatusReport() }
            .onSuccess { file ->
                _uiState.update {
                    it.copy(
                        statusMessage = "Status report exported: ${file.name} (app-private reports, ₹0.00).",
                        errorMessage = null
                    )
                }
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "Failed to export status report.") }
            }
    }

    fun buildMediaItemForActive(): androidx.media3.common.MediaItem? {
        val item = _uiState.value.activeItem ?: return null
        return streamingManager.buildMediaItem(item)
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MissUTooX75ViewModel(
                repository = AdultSeriesAndXxxRepository(context.applicationContext),
                streamingManager = XxxInternationalStreamingManager(context.applicationContext)
            ) as T
        }
    }
}
