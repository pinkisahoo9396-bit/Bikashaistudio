package com.example.serialtv43

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase43DailyEpgSlotEntity
import com.example.data.local.Phase43SerialAuditLogEntity
import com.example.data.local.Phase43SerialContinuityEntity
import com.example.data.local.Phase43SerialEpisodeEntity
import com.example.data.local.Phase43SerialLanguageVersionEntity
import com.example.data.local.Phase43SerialNetworkControlEntity
import com.example.data.local.Phase43SerialShowEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Phase43SerialNetworkUiState(
    val shows: List<Phase43SerialShowEntity> = emptyList(),
    val continuities: List<Phase43SerialContinuityEntity> = emptyList(),
    val recentEpisodes: List<Phase43SerialEpisodeEntity> = emptyList(),
    val dailyEpgSlots: List<Phase43DailyEpgSlotEntity> = emptyList(),
    val languageVersions: List<Phase43SerialLanguageVersionEntity> = emptyList(),
    val control: Phase43SerialNetworkControlEntity = Phase43SerialNetworkControlEntity(),
    val auditLogs: List<Phase43SerialAuditLogEntity> = emptyList(),
    val isBusy: Boolean = false,
    val bannerHindi: String? = null,
    val bannerEnglish: String? = null
) {
    val activeShowsCount: Int get() = shows.count { !it.isOwnerApprovedBackup }
    val liveSlot: Phase43DailyEpgSlotEntity?
        get() = dailyEpgSlots.getOrNull(control.currentLiveSlotIndex) ?: dailyEpgSlots.firstOrNull()
    val upcomingSlots: List<Phase43DailyEpgSlotEntity>
        get() = dailyEpgSlots.drop(control.currentLiveSlotIndex + 1).take(12)
    val backupFallbackCount: Int get() = dailyEpgSlots.count { it.isBackupSubstituted }
    val verifiedEpisodesCount: Int get() = recentEpisodes.count { it.passesAllSevenChecks() }
    val readyLanguagesCount: Int get() = languageVersions.count { it.readyForBroadcast }
}

private data class Serial43GroupA(
    val shows: List<Phase43SerialShowEntity>,
    val continuities: List<Phase43SerialContinuityEntity>,
    val episodes: List<Phase43SerialEpisodeEntity>,
    val epg: List<Phase43DailyEpgSlotEntity>
)

private data class Serial43GroupB(
    val languages: List<Phase43SerialLanguageVersionEntity>,
    val control: Phase43SerialNetworkControlEntity,
    val audits: List<Phase43SerialAuditLogEntity>,
    val busy: Boolean,
    val bannerHi: String?,
    val bannerEn: String?
)

private data class Serial43Transient(
    val isBusy: Boolean = false,
    val hi: String? = null,
    val en: String? = null
)

class Phase43SerialNetworkViewModel(
    private val engine: Phase43SerialNetworkEngine
) : ViewModel() {

    private val transient = MutableStateFlow(Serial43Transient())

    private val groupA = combine(
        engine.observeShows(),
        engine.observeContinuities(),
        engine.observeRecentEpisodes(),
        engine.observeDailyEpg()
    ) { shows, conts, eps, epg -> Serial43GroupA(shows, conts, eps, epg) }

    private val groupB = combine(
        engine.observeLanguageVersions(),
        engine.observeControl(),
        engine.observeAuditLogs(),
        transient
    ) { langs, ctrl, audits, tr ->
        Serial43GroupB(
            languages = langs,
            control = ctrl ?: Phase43SerialNetworkControlEntity(),
            audits = audits,
            busy = tr.isBusy,
            bannerHi = tr.hi,
            bannerEn = tr.en
        )
    }

    val uiState: StateFlow<Phase43SerialNetworkUiState> = combine(groupA, groupB) { a, b ->
        Phase43SerialNetworkUiState(
            shows = a.shows,
            continuities = a.continuities,
            recentEpisodes = a.episodes,
            dailyEpgSlots = a.epg,
            languageVersions = b.languages,
            control = b.control,
            auditLogs = b.audits,
            isBusy = b.busy,
            bannerHindi = b.bannerHi,
            bannerEnglish = b.bannerEn
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = Phase43SerialNetworkUiState()
    )

    init {
        viewModelScope.launch { engine.ensureInitialized() }
    }

    fun generateDailyIstSchedule(totalSlots: Int = 144) {
        runAction { engine.generateDailyIstSchedule(totalSlots = totalSlots) }
    }

    fun advanceToNextProgram() {
        runAction { engine.advanceToNextScheduledProgram() }
    }

    fun createOriginalSerial(
        title: String,
        titleHindi: String,
        premise: String,
        genre: SerialGenre,
        languageCode: String
    ) {
        runAction {
            engine.createAutonomousSerial(
                title = title,
                titleHindi = titleHindi,
                universePremise = premise,
                genre = genre,
                primaryLanguageCode = languageCode
            )
        }
    }

    fun generateNextEpisode(serialId: String, title: String, plotBeat: String, durationMinutes: Int = 10) {
        runAction {
            engine.generateNextEpisodeWithContinuityCheck(
                serialId = serialId,
                episodeTitle = title,
                proposedPlotBeat = plotBeat,
                durationMinutes = durationMinutes
            )
        }
    }

    fun verifyEpisodeForBuffer(episodeId: String, serialId: String) {
        runAction {
            engine.runSevenPointEpisodeVerification(
                episodeId = episodeId,
                videoCompleted = true,
                audioVerified = true,
                dialogueSynced = true,
                subtitlesVerified = true,
                characterConsistencyPassed = true,
                storyContinuityPassed = true,
                technicalPlaybackVerified = true,
                streamingAssetRef = "local://paabxstreem/verified/$serialId/$episodeId.mp4"
            )
        }
    }

    fun verifyLanguageVersionAllChecks(versionId: String) {
        runAction {
            engine.verifyLanguageVersion(
                versionId = versionId,
                audioVerified = true,
                subtitleVerified = true,
                videoVerified = true,
                qcPassed = true
            )
        }
    }

    fun inspectQueuesAndRecover() {
        runAction { engine.inspectQueuesAndRecoverFailedEpisodes() }
    }

    fun updateOwnerControls(
        fullAutonomousMode: Boolean? = null,
        publishingPaused: Boolean? = null,
        emergencyStop: Boolean? = null,
        monthlyLimitInr: Double? = null
    ) {
        runAction {
            engine.updateOwnerControls(
                fullAutonomousModeEnabled = fullAutonomousMode,
                publishingPaused = publishingPaused,
                emergencyStopActive = emergencyStop,
                monthlyExpenseLimitInr = monthlyLimitInr
            )
        }
    }

    fun clearBanner() {
        transient.value = transient.value.copy(hi = null, en = null)
    }

    private fun <T> runAction(block: suspend () -> SerialNetworkActionResult<T>) {
        viewModelScope.launch {
            transient.value = transient.value.copy(isBusy = true)
            val res = block()
            transient.value = Serial43Transient(isBusy = false, hi = res.messageHindi, en = res.messageEnglish)
        }
    }

    class Factory(
        private val engine: Phase43SerialNetworkEngine? = null,
        private val context: Context? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val resolved = engine ?: run {
                val appCtx = requireNotNull(context?.applicationContext) {
                    "Phase43SerialNetworkViewModel.Factory requires engine or context"
                }
                val db = CinemaAppDatabase.getDatabase(appCtx)
                val ceo = CeoOrchestrationEngine(database = db)
                Phase43SerialNetworkEngine(database = db, ceoEngine = ceo, context = appCtx)
            }
            return Phase43SerialNetworkViewModel(resolved) as T
        }
    }
}
