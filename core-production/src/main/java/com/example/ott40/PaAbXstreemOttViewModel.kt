package com.example.ott40

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase40OttAnalyticsEntity
import com.example.data.local.Phase40OttAuditLogEntity
import com.example.data.local.Phase40OttContentRightsEntity
import com.example.data.local.Phase40OttEpisodeEntity
import com.example.data.local.Phase40OttGovernanceStateEntity
import com.example.data.local.Phase40OttLanguageVersionEntity
import com.example.data.local.Phase40OttModerationRecordEntity
import com.example.data.local.Phase40OttMovieEntity
import com.example.data.local.Phase40OttReleaseCalendarEntity
import com.example.data.local.Phase40OttSeasonEntity
import com.example.data.local.Phase40OttSeriesEntity
import com.example.data.local.Phase40OttStreamingAssetEntity
import com.example.data.local.Phase40OttSubscriptionEntity
import com.example.data.local.Phase40OttViewingHistoryEntity
import com.example.data.local.Phase40OttWatchlistEntity
import com.example.marketing29.MarketingPlatformId
import com.example.marketing29.MarketingRevenueEngine
import com.example.tier2.Tier2CloudWorkerClient
import com.example.tier2.Tier2FirestoreJobQueueRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Phase40OttUiState(
    val isLoading: Boolean = true,
    val movies: List<Phase40OttMovieEntity> = emptyList(),
    val series: List<Phase40OttSeriesEntity> = emptyList(),
    val seasons: List<Phase40OttSeasonEntity> = emptyList(),
    val episodes: List<Phase40OttEpisodeEntity> = emptyList(),
    val languages: List<Phase40OttLanguageVersionEntity> = emptyList(),
    val releaseCalendar: List<Phase40OttReleaseCalendarEntity> = emptyList(),
    val subscriptions: List<Phase40OttSubscriptionEntity> = emptyList(),
    val watchlist: List<Phase40OttWatchlistEntity> = emptyList(),
    val viewingHistory: List<Phase40OttViewingHistoryEntity> = emptyList(),
    val streamingInfra: List<Phase40OttStreamingAssetEntity> = emptyList(),
    val contentRights: List<Phase40OttContentRightsEntity> = emptyList(),
    val moderationRecords: List<Phase40OttModerationRecordEntity> = emptyList(),
    val analytics: List<Phase40OttAnalyticsEntity> = emptyList(),
    val governance: Phase40OttGovernanceStateEntity? = null,
    val auditLogs: List<Phase40OttAuditLogEntity> = emptyList(),
    val recommendationShelves: List<RecommendationShelf> = emptyList(),
    val searchQuery: String = "",
    val selectedCategoryFilter: String = "ALL",
    val selectedLanguageFilter: String = "ALL",
    val selectedBigScreenTarget: BigScreenTarget = BigScreenTarget.PROJECTOR_CINEMA,
    val activeBigScreenTitle: String = "Konark Horizon: Rise of the Sun Forge",
    val activeBigScreenMovieId: String? = null,
    val activeBigScreenMp4Path: String? = null,
    val verifiedLocalMp4ByMovieId: Map<String, String> = emptyMap(),
    val activeBigScreenAudioLang: String = "hi",
    val activeBigScreenSubtitleLang: String = "en",
    val activeBigScreenQuality: String = "4K HDR Adaptive Target",
    val statusBanner: String = PaAbXstreemCatalog.HONESTY_CHARTER
)

class PaAbXstreemOttViewModel(
    private val context: Context,
    private val database: CinemaAppDatabase = CinemaAppDatabase.getDatabase(context),
    private val marketingEngine: MarketingRevenueEngine = MarketingRevenueEngine(database),
    private val ceoEngine: CeoOrchestrationEngine = CeoOrchestrationEngine(
        database = database,
        marketingEngine = marketingEngine
    ),
    private val engine: PaAbXstreemOttEngine = PaAbXstreemOttEngine(
        database = database,
        ceoEngine = ceoEngine,
        marketingEngine = marketingEngine,
        context = context
    ),
    private val workerClient: Tier2CloudWorkerClient = Tier2CloudWorkerClient(
        context = context,
        repository = Tier2FirestoreJobQueueRepository(context)
    )
) : ViewModel() {

    private val _uiState = MutableStateFlow(Phase40OttUiState())
    val uiState: StateFlow<Phase40OttUiState> = _uiState.asStateFlow()

    private data class CatalogBundle(
        val movies: List<Phase40OttMovieEntity>,
        val series: List<Phase40OttSeriesEntity>,
        val seasons: List<Phase40OttSeasonEntity>,
        val episodes: List<Phase40OttEpisodeEntity>,
        val languages: List<Phase40OttLanguageVersionEntity>
    )

    private data class OpsBundle(
        val calendar: List<Phase40OttReleaseCalendarEntity>,
        val subscriptions: List<Phase40OttSubscriptionEntity>,
        val watchlist: List<Phase40OttWatchlistEntity>,
        val history: List<Phase40OttViewingHistoryEntity>,
        val infra: List<Phase40OttStreamingAssetEntity>
    )

    private data class GovBundle(
        val rights: List<Phase40OttContentRightsEntity>,
        val moderation: List<Phase40OttModerationRecordEntity>,
        val analytics: List<Phase40OttAnalyticsEntity>,
        val governance: Phase40OttGovernanceStateEntity?,
        val auditLogs: List<Phase40OttAuditLogEntity>
    )

    init {
        viewModelScope.launch { engine.ensureInitialized() }
        viewModelScope.launch {
            val catalogFlow = combine(
                engine.observeMovies(),
                engine.observeSeries(),
                engine.observeSeasons(),
                engine.observeEpisodes(),
                engine.observeLanguages()
            ) { movies, series, seasons, episodes, langs ->
                CatalogBundle(movies, series, seasons, episodes, langs)
            }
            val opsFlow = combine(
                engine.observeReleaseCalendar(),
                engine.observeSubscriptions(),
                engine.observeWatchlist(),
                engine.observeViewingHistory(),
                engine.observeStreamingInfra()
            ) { cal, subs, wl, hist, infra ->
                OpsBundle(cal, subs, wl, hist, infra)
            }
            val govFlow = combine(
                engine.observeContentRights(),
                engine.observeModerationRecords(),
                engine.observeAnalytics(),
                engine.observeGovernance(),
                engine.observeAuditLogs()
            ) { rights, mod, analytics, gov, audits ->
                GovBundle(rights, mod, analytics, gov, audits)
            }
            combine(catalogFlow, opsFlow, govFlow) { cat, ops, gov ->
                Triple(cat, ops, gov)
            }.collect { (cat, ops, gov) ->
                val shelves = engine.buildRecommendationShelves(cat.movies, cat.series, ops.history, gov.governance)
                val verifiedMp4Map = engine.resolveVerifiedLocalMp4Map(cat.movies)
                _uiState.update { cur ->
                    val resolvedActiveMovieId = cur.activeBigScreenMovieId
                        ?: verifiedMp4Map.keys.firstOrNull()
                    val resolvedActiveTitle = if (cur.activeBigScreenMovieId == null && resolvedActiveMovieId != null) {
                        cat.movies.firstOrNull { it.movieId == resolvedActiveMovieId }?.title ?: cur.activeBigScreenTitle
                    } else {
                        cur.activeBigScreenTitle
                    }
                    val resolvedActiveMp4 = resolvedActiveMovieId?.let { verifiedMp4Map[it] }
                        ?: cat.movies.firstOrNull { it.title == resolvedActiveTitle }?.let { verifiedMp4Map[it.movieId] }
                    cur.copy(
                        isLoading = false,
                        movies = cat.movies,
                        series = cat.series,
                        seasons = cat.seasons,
                        episodes = cat.episodes,
                        languages = cat.languages,
                        releaseCalendar = ops.calendar,
                        subscriptions = ops.subscriptions,
                        watchlist = ops.watchlist,
                        viewingHistory = ops.history,
                        streamingInfra = ops.infra,
                        contentRights = gov.rights,
                        moderationRecords = gov.moderation,
                        analytics = gov.analytics,
                        governance = gov.governance,
                        auditLogs = gov.auditLogs,
                        recommendationShelves = shelves,
                        verifiedLocalMp4ByMovieId = verifiedMp4Map,
                        activeBigScreenMovieId = resolvedActiveMovieId,
                        activeBigScreenTitle = resolvedActiveTitle,
                        activeBigScreenMp4Path = resolvedActiveMp4
                    )
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateCategoryFilter(category: String) {
        _uiState.update { it.copy(selectedCategoryFilter = category) }
    }

    fun updateLanguageFilter(langCode: String) {
        _uiState.update { it.copy(selectedLanguageFilter = langCode) }
    }

    fun selectBigScreenTarget(target: BigScreenTarget) {
        _uiState.update {
            it.copy(
                selectedBigScreenTarget = target,
                statusBanner = "${target.displayName} [${target.readinessStatus}]: ${target.capabilitiesNote}"
            )
        }
    }

    fun updateBigScreenPlaybackOptions(
        title: String,
        audioLang: String,
        subtitleLang: String,
        quality: String,
        contentId: String? = null
    ) {
        _uiState.update { cur ->
            val matchedMovieId = contentId
                ?: cur.movies.firstOrNull { it.title == title }?.movieId
            val matchedMp4 = matchedMovieId?.let { cur.verifiedLocalMp4ByMovieId[it] }
            cur.copy(
                activeBigScreenMovieId = matchedMovieId,
                activeBigScreenTitle = title,
                activeBigScreenMp4Path = matchedMp4,
                activeBigScreenAudioLang = audioLang,
                activeBigScreenSubtitleLang = subtitleLang,
                activeBigScreenQuality = quality
            )
        }
        viewModelScope.launch {
            val res = engine.recordViewingSession(
                contentId = contentId ?: "bigscreen_${title.hashCode()}",
                contentType = "MOVIE",
                contentTitle = title,
                genre = "Cinema Preview",
                languageCode = audioLang,
                watchedSeconds = 300,
                totalSeconds = 7200,
                selectedAudioLang = audioLang,
                selectedSubtitleLang = subtitleLang,
                selectedQualityLabel = quality,
                playbackMode = _uiState.value.selectedBigScreenTarget.code
            )
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun launchProduction(
        title: String,
        concept: String,
        format: OttContentFormat,
        styleCategory: String,
        genre: String,
        primaryLanguageCode: String,
        episodeDurationMinutes: Int = format.defaultDurationMinutes,
        plannedEpisodesCount: Int = 10,
        dailyReleaseTime: String = "20:00",
        timezoneId: String = "Asia/Kolkata"
    ) {
        viewModelScope.launch {
            val resMsg = if (format in listOf(
                    OttContentFormat.MICRO_DRAMA,
                    OttContentFormat.DAILY_SERIAL,
                    OttContentFormat.WEB_SERIES,
                    OttContentFormat.MINI_SERIES
                )
            ) {
                engine.createMicroDramaOrSerial(
                    title = title,
                    premise = concept,
                    seriesFormat = format,
                    genre = genre,
                    primaryLanguageCode = primaryLanguageCode,
                    episodeDurationMinutes = episodeDurationMinutes,
                    plannedEpisodesCount = plannedEpisodesCount,
                    dailyReleaseTimeLocal = dailyReleaseTime,
                    releaseTimezone = timezoneId
                ).message
            } else {
                engine.createAutonomousFeatureOrStandaloneProduction(
                    title = title,
                    concept = concept,
                    format = format,
                    styleCategory = styleCategory,
                    genre = genre,
                    primaryLanguageCode = primaryLanguageCode,
                    durationMinutes = episodeDurationMinutes
                ).message
            }
            _uiState.update { it.copy(statusBanner = resMsg) }
        }
    }

    fun advanceFilmPremiere(movieId: String) {
        viewModelScope.launch {
            val res = engine.advanceFilmPremiereStage(movieId)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun rescheduleCalendar(calendarId: String, timeLocal: String, timezoneId: String, delayDays: Int, holidayAdjusted: Boolean, emergency: Boolean) {
        viewModelScope.launch {
            val res = engine.rescheduleCalendarItem(
                calendarId = calendarId,
                newTimeLocal = timeLocal,
                newTimezone = timezoneId,
                delayDays = delayDays,
                holidayAdjusted = holidayAdjusted,
                emergencyReschedule = emergency
            )
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun addCustomLanguageAdapter(code: String, name: String, nativeLabel: String, regionsCsv: String, contentId: String?) {
        viewModelScope.launch {
            val res = engine.registerCustomLanguageAdapter(code, name, nativeLabel, regionsCsv, contentId)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun verifyLanguageVersion(langVersionId: String, audioExists: Boolean, subsExist: Boolean, qcPassed: Boolean) {
        viewModelScope.launch {
            val res = engine.updateLanguageVersionVerification(langVersionId, audioExists, subsExist, qcPassed)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun verifyRights(contentId: String, copyrightOk: Boolean, licensesOk: Boolean, ownerSigned: Boolean, ageRating: String) {
        viewModelScope.launch {
            val res = engine.verifyContentRightsAndModeration(contentId, copyrightOk, licensesOk, ownerSigned, ageRating)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun markEpisodeQa(episodeId: String, passed: Boolean) {
        viewModelScope.launch {
            val res = engine.markEpisodeTechnicalQaForLocalVerification(episodeId, passed, passed, passed, passed)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun publishEpisode(episodeId: String, ownerOverride: Boolean = false) {
        viewModelScope.launch {
            val res = engine.evaluateAndPublishEpisode(episodeId, ownerOverride)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun toggleWatchlist(contentId: String, contentType: String, contentTitle: String, languageCode: String) {
        viewModelScope.launch {
            val res = engine.toggleWatchlist(contentId, contentType, contentTitle, languageCode)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun setPrivacyConsent(analyticsGranted: Boolean, personalizedRecs: Boolean) {
        viewModelScope.launch {
            val res = engine.setPrivacyConsent(analyticsGranted, personalizedRecs)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun deletePersonalData() {
        viewModelScope.launch {
            val res = engine.deletePersonalRecommendationAndViewingData()
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun requestPaymentActivation(gatewayId: String) {
        viewModelScope.launch {
            val res = engine.requestPaymentGatewayActivation(gatewayId, "PENDING_OWNER_MERCHANT_KYC")
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun createMarketingDraft(contentTitle: String, platform: MarketingPlatformId, budgetUsd: Double) {
        viewModelScope.launch {
            val res = engine.createOttMarketingCampaignDraft(
                contentTitle = contentTitle,
                platform = platform,
                proposedBudgetUsd = budgetUsd,
                campaignHook = "Official PaAbXstreem Premiere Trailer & Teaser Promotion"
            )
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun setReleaseMode(mode: OttReleaseMode) {
        viewModelScope.launch {
            val res = engine.setReleaseMode(mode)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun updateOwnerControls(
        emergencyStop: Boolean? = null,
        pausePublishing: Boolean? = null,
        pauseAdvertising: Boolean? = null,
        pausePayments: Boolean? = null,
        adLimitUsd: Double? = null,
        infraLimitUsd: Double? = null
    ) {
        viewModelScope.launch {
            val res = engine.updateOwnerControlSwitches(
                emergencyStop = emergencyStop,
                pausePublishing = pausePublishing,
                pauseAdvertising = pauseAdvertising,
                pausePayments = pausePayments,
                monthlyAdSpendLimitUsd = adLimitUsd,
                monthlyInfraSpendLimitUsd = infraLimitUsd
            )
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun generateDailyReport() {
        viewModelScope.launch {
            val res = engine.generateDailyOttBusinessReport()
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    fun verifyBackendOttStreaming(contentId: String? = null) {
        viewModelScope.launch {
            val snapshot = _uiState.value
            val targetId = contentId
                ?: snapshot.activeBigScreenMovieId
                ?: snapshot.movies.firstOrNull { it.rightsVerified }?.movieId
                ?: snapshot.movies.firstOrNull()?.movieId
            if (targetId == null) {
                _uiState.update { it.copy(statusBanner = "No OTT content found to package for HLS/DASH.") }
                return@launch
            }
            val res = engine.packageStreamingManifestViaBackend(targetId, workerClient)
            _uiState.update { it.copy(statusBanner = res.message) }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PaAbXstreemOttViewModel(context.applicationContext) as T
        }
    }
}
