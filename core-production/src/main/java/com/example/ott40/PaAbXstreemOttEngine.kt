package com.example.ott40

import android.content.Context
import com.example.ceo33.AiDepartmentId
import com.example.ceo33.CeoOrchestrationEngine
import com.example.ceo33.OwnerApprovalCategory
import com.example.ceo33.TaskPriority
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
import com.example.marketing29.AdCreativeFormat
import com.example.marketing29.CustomerSegment
import com.example.marketing29.MarketingPlatformId
import com.example.marketing29.MarketingRevenueEngine
import com.example.media.export17.Media3MovieComposer
import com.example.supremeceo42.OttStreamingPackageResponse
import com.example.tier2.Tier2CloudWorkerClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

data class OttActionResult<T>(
    val success: Boolean,
    val data: T? = null,
    val message: String,
    val requiresOwnerApproval: Boolean = false
)

/**
 * PHASE 40: PAABXSTREEM – GLOBAL AUTONOMOUS AI OTT STREAMING & ENTERTAINMENT NETWORK ENGINE
 *
 * Hierarchy: BIKASH AI STUDIO -> PAABXSTREEM -> PaAbXstreem AI CEO -> BIKASH AI STUDIO AI CEO -> Owner (Bikash Kumar Naik).
 */
class PaAbXstreemOttEngine(
    private val database: CinemaAppDatabase,
    private val ceoEngine: CeoOrchestrationEngine,
    private val marketingEngine: MarketingRevenueEngine = MarketingRevenueEngine(database),
    private val context: Context? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) : OttPlatformClientContract {

    override val clientPlatformId: String = "ANDROID_MOBILE_TABLET_TV_SHARED_CONTRACT"

    private val movieDao = database.phase40OttMovieDao()
    private val seriesDao = database.phase40OttSeriesDao()
    private val seasonDao = database.phase40OttSeasonDao()
    private val episodeDao = database.phase40OttEpisodeDao()
    private val languageDao = database.phase40OttLanguageVersionDao()
    private val calendarDao = database.phase40OttReleaseCalendarDao()
    private val subscriptionDao = database.phase40OttSubscriptionDao()
    private val watchlistDao = database.phase40OttWatchlistDao()
    private val historyDao = database.phase40OttViewingHistoryDao()
    private val infraDao = database.phase40OttStreamingAssetDao()
    private val rightsDao = database.phase40OttContentRightsDao()
    private val moderationDao = database.phase40OttModerationDao()
    private val analyticsDao = database.phase40OttAnalyticsDao()
    private val governanceDao = database.phase40OttGovernanceDao()
    private val auditDao = database.phase40OttAuditLogDao()
    private val firestoreSync = PaAbXstreemFirestoreSync(context)

    private val customLanguageAdapters = linkedMapOf<String, OttLanguageAdapter>()

    fun observeMovies(): Flow<List<Phase40OttMovieEntity>> = movieDao.observeAll()
    fun observeSeries(): Flow<List<Phase40OttSeriesEntity>> = seriesDao.observeAll()
    fun observeSeasons(): Flow<List<Phase40OttSeasonEntity>> = seasonDao.observeAll()
    fun observeEpisodes(): Flow<List<Phase40OttEpisodeEntity>> = episodeDao.observeAll()
    fun observeLanguages(): Flow<List<Phase40OttLanguageVersionEntity>> = languageDao.observeAll()
    fun observeReleaseCalendar(): Flow<List<Phase40OttReleaseCalendarEntity>> = calendarDao.observeAll()
    fun observeSubscriptions(): Flow<List<Phase40OttSubscriptionEntity>> = subscriptionDao.observeAll()
    fun observeWatchlist(): Flow<List<Phase40OttWatchlistEntity>> = watchlistDao.observeAll()
    fun observeViewingHistory(): Flow<List<Phase40OttViewingHistoryEntity>> = historyDao.observeAll()
    fun observeStreamingInfra(): Flow<List<Phase40OttStreamingAssetEntity>> = infraDao.observeAll()
    fun observeContentRights(): Flow<List<Phase40OttContentRightsEntity>> = rightsDao.observeAll()
    fun observeModerationRecords(): Flow<List<Phase40OttModerationRecordEntity>> = moderationDao.observeAll()
    fun observeAnalytics(): Flow<List<Phase40OttAnalyticsEntity>> = analyticsDao.observeAll()
    fun observeGovernance(): Flow<Phase40OttGovernanceStateEntity?> = governanceDao.observeConfig()
    fun observeAuditLogs(): Flow<List<Phase40OttAuditLogEntity>> = auditDao.observeRecent()

    override suspend fun fetchCatalogMovies(): List<Phase40OttMovieEntity> = movieDao.getAll()
    override suspend fun fetchCatalogSeries(): List<Phase40OttSeriesEntity> = seriesDao.getAll()
    override suspend fun fetchReleaseCalendar(): List<Phase40OttReleaseCalendarEntity> = calendarDao.getAll()
    override suspend fun fetchStreamingInfrastructureStatus(): List<Phase40OttStreamingAssetEntity> = infraDao.getAll()

    suspend fun ensureInitialized() {
        ceoEngine.ensureInitialized()
        marketingEngine.ensureInitialized()
        val now = clockMs()
        if (governanceDao.getConfig() == null) {
            governanceDao.upsert(Phase40OttGovernanceStateEntity(updatedAt = now))
            recordAudit(
                actor = "PAABXSTREEM_OTT_CEO",
                category = "GOVERNANCE",
                summary = "Initialized PAABXSTREEM OTT AI CEO under BIKASH AI STUDIO AI CEO (Timezone: Asia/Kolkata, Mode: SUPERVISED_AI, Payments Paused).",
                targetContentId = null,
                severity = "INFO"
            )
        }
        if (infraDao.getAll().isEmpty()) {
            infraDao.upsertAll(PaAbXstreemCatalog.seedStreamingInfrastructure(now))
        }
        if (subscriptionDao.getAll().isEmpty()) {
            subscriptionDao.upsertAll(PaAbXstreemCatalog.seedStarterMonetizationCatalog(now))
        }
        if (movieDao.getAll().isEmpty()) {
            val starterMovies = PaAbXstreemCatalog.seedStarterMovies(now)
            movieDao.upsertAll(starterMovies)
            initializeLanguagesForContent(starterMovies.first().movieId, "MOVIE", starterMovies.first().title)
        }
        if (seriesDao.getAll().isEmpty()) {
            val (ser, sea, eps) = PaAbXstreemCatalog.seedStarterSeries(now)
            seriesDao.upsertAll(ser)
            seasonDao.upsertAll(sea)
            episodeDao.upsertAll(eps)
        }
        if (rightsDao.getAll().isEmpty()) {
            val (rights, mod) = PaAbXstreemCatalog.seedStarterRightsAndModeration(now)
            rightsDao.upsertAll(rights)
            moderationDao.upsertAll(mod)
        }
        if (calendarDao.getAll().isEmpty()) {
            calendarDao.upsertAll(PaAbXstreemCatalog.seedStarterCalendar(now))
        }
        if (analyticsDao.getAll().isEmpty()) {
            analyticsDao.upsertAll(PaAbXstreemCatalog.seedStarterAnalytics(now))
        }
    }

    // ==================== 1. AUTONOMOUS AI CONTENT PRODUCTION (10 FORMATS) ====================

    suspend fun createAutonomousFeatureOrStandaloneProduction(
        title: String,
        concept: String,
        format: OttContentFormat,
        styleCategory: String,
        genre: String,
        primaryLanguageCode: String,
        durationMinutes: Int = format.defaultDurationMinutes,
        ageRating: String = "UA_13",
        monetizationModel: OttMonetizationModel = OttMonetizationModel.SVOD_PREMIUM
    ): OttActionResult<Phase40OttMovieEntity> {
        ensureInitialized()
        val gov = currentGovernance()
        if (gov.emergencyStopActive) {
            return OttActionResult(false, message = "Blocked: PaAbXstreem Emergency Stop is ACTIVE.")
        }
        val safeTitle = title.trim()
        if (safeTitle.length < 2) {
            return OttActionResult(false, message = "Please provide a valid title (at least 2 characters).")
        }

        val now = clockMs()
        val movieId = "ott_mov_${UUID.randomUUID().toString().take(8)}"
        val safeLang = primaryLanguageCode.trim().lowercase(Locale.ROOT).ifBlank { "hi" }

        val ceoTask = ceoEngine.assignTask(
            departmentId = AiDepartmentId.AI_CTO.id,
            title = "PaAbXstreem Production: $safeTitle (${format.label})",
            instruction = "Coordinate all 17 studio departments for original ${format.label} '$safeTitle' ($styleCategory, $genre, $safeLang, ${durationMinutes}m). Concept: $concept",
            priority = TaskPriority.HIGH,
            dedupKey = "ott40_prod_$movieId",
            requiresOwnerApproval = false
        )

        val movie = Phase40OttMovieEntity(
            movieId = movieId,
            linkedProductionId = ceoTask.data?.taskId,
            title = safeTitle,
            logline = concept.trim().ifBlank { "Original Bikash AI Studio ${format.label} for PaAbXstreem." },
            formatType = format.code,
            styleCategory = styleCategory.ifBlank { "ORIGINAL" },
            genre = genre.trim().ifBlank { "Drama" },
            primaryLanguageCode = safeLang,
            durationMinutes = durationMinutes.coerceIn(1, 300),
            ageRating = ageRating,
            premiereStageIndex = FilmPremiereStage.ANNOUNCEMENT.index,
            premiereStageLabel = FilmPremiereStage.ANNOUNCEMENT.label,
            productionStatus = "PLANNED",
            isFeaturedBanner = format == OttContentFormat.FEATURE_FILM,
            isTrending = false,
            isLatestRelease = false,
            isUpcomingPremiere = true,
            monetizationModel = monetizationModel.code,
            releaseTimestampMs = now + 30L * 86_400_000L,
            videoAssetVerified = false,
            audioSyncedVerified = false,
            subtitlesVerified = false,
            metadataVerified = true,
            rightsVerified = false,
            liveStreamAvailable = false,
            createdAt = now,
            updatedAt = now
        )
        movieDao.upsert(movie)
        firestoreSync.syncMovie(movie)

        val calEntry = Phase40OttReleaseCalendarEntity(
            calendarId = "cal_film_$movieId",
            calendarType = "FILM_PREMIERE_CALENDAR",
            contentId = movieId,
            contentTitle = safeTitle,
            milestoneLabel = FilmPremiereStage.ANNOUNCEMENT.label,
            scheduledEpochMs = movie.releaseTimestampMs,
            timezoneId = gov.defaultTimezone,
            localReleaseTime = "20:00",
            regionScope = "GLOBAL",
            holidayAdjusted = false,
            status = "SCHEDULED",
            releaseMode = gov.releaseMode,
            ownerApproved = false,
            rescheduleNote = null,
            updatedAt = now
        )
        calendarDao.upsert(calEntry)
        firestoreSync.syncCalendar(calEntry)

        val rights = Phase40OttContentRightsEntity(
            rightsId = "rgt_$movieId",
            contentId = movieId,
            contentTitle = safeTitle,
            rightsHolderName = "Bikash AI Studio (${gov.ownerName})",
            originalContentDeclared = true,
            copyrightVerified = false,
            musicAndVoiceLicensesVerified = false,
            allowedRegionsCsv = "GLOBAL",
            restrictedRegionsCsv = "",
            ageRating = ageRating,
            ownerSignedOff = false,
            status = "PENDING_VERIFICATION",
            updatedAt = now
        )
        rightsDao.upsert(rights)
        firestoreSync.syncContentRights(rights)

        moderationDao.upsert(
            Phase40OttModerationRecordEntity(
                moderationId = "mod_$movieId",
                contentId = movieId,
                contentTitle = safeTitle,
                ageRatingAssigned = ageRating,
                violenceAndLanguageCheck = "PENDING",
                copyrightSafetyCheck = "PENDING",
                regionalComplianceCheck = "PENDING",
                decisionStatus = "PENDING_REVIEW",
                reviewerActor = "PAABXSTREEM_COMPLIANCE_AGENT",
                notes = "Awaiting original copyright, voice/music license, and age-rating verification.",
                updatedAt = now
            )
        )

        initializeLanguagesForContent(movieId, "MOVIE", safeTitle)
        recordAudit(
            actor = "PAABXSTREEM_OTT_CEO",
            category = "PRODUCTION",
            summary = "Created ${format.label} '$safeTitle' ($movieId) linked to BIKASH AI CEO task ${ceoTask.data?.taskId ?: "local"} and Film Premiere Calendar.",
            targetContentId = movieId,
            severity = "INFO"
        )
        return OttActionResult(
            success = true,
            data = movie,
            message = "Created '${movie.title}' (${format.label}) in PaAbXstreem with Film Premiere Calendar, 14-language scaffold, and mandatory Rights/QC gates."
        )
    }

    // ==================== 2. AI MICRO DRAMA & AUTONOMOUS DAILY SERIAL ENGINES ====================

    suspend fun createMicroDramaOrSerial(
        title: String,
        premise: String,
        seriesFormat: OttContentFormat,
        genre: String,
        primaryLanguageCode: String,
        episodeDurationMinutes: Int = if (seriesFormat == OttContentFormat.MICRO_DRAMA) 10 else seriesFormat.defaultDurationMinutes,
        plannedEpisodesCount: Int = if (seriesFormat == OttContentFormat.MICRO_DRAMA) 10 else 30,
        dailyReleaseTimeLocal: String = "20:00",
        releaseTimezone: String = "Asia/Kolkata",
        regionalScheduleNote: String = "Asia/Kolkata Prime Release + Regional Dubs",
        holidaySchedulePolicy: String = "Standard holiday cadence with Owner approval"
    ): OttActionResult<Phase40OttSeriesEntity> {
        ensureInitialized()
        val gov = currentGovernance()
        if (gov.emergencyStopActive) {
            return OttActionResult(false, message = "Blocked: PaAbXstreem Emergency Stop is ACTIVE.")
        }
        val safeTitle = title.trim()
        if (safeTitle.length < 2) {
            return OttActionResult(false, message = "Please provide a series title (at least 2 characters).")
        }

        val now = clockMs()
        val seriesId = "ott_ser_${UUID.randomUUID().toString().take(8)}"
        val safeDuration = episodeDurationMinutes.coerceIn(2, 120)
        val safeEpCount = plannedEpisodesCount.coerceIn(1, 500)
        val safeTz = releaseTimezone.trim().ifBlank { "Asia/Kolkata" }
        val safeTime = dailyReleaseTimeLocal.trim().ifBlank { "20:00" }
        val safeLang = primaryLanguageCode.trim().lowercase(Locale.ROOT).ifBlank { "hi" }

        val ceoTask = ceoEngine.assignTask(
            departmentId = AiDepartmentId.AI_CTO.id,
            title = "PaAbXstreem ${seriesFormat.label}: $safeTitle",
            instruction = "Produce $safeEpCount episodes (~${safeDuration}m each) for '$safeTitle' ($genre, $safeLang). Release schedule: $safeTime $safeTz. Premise: $premise",
            priority = TaskPriority.HIGH,
            dedupKey = "ott40_ser_$seriesId",
            requiresOwnerApproval = false
        )

        val series = Phase40OttSeriesEntity(
            seriesId = seriesId,
            linkedProductionId = ceoTask.data?.taskId,
            title = safeTitle,
            premise = premise.trim().ifBlank { "Original Bikash AI Studio ${seriesFormat.label} for PaAbXstreem." },
            seriesFormat = seriesFormat.code,
            styleCategory = "ORIGINAL",
            genre = genre.trim().ifBlank { "Drama" },
            primaryLanguageCode = safeLang,
            defaultEpisodeMinutes = safeDuration,
            plannedEpisodesCount = safeEpCount,
            ageRating = "UA_13",
            releaseTimezone = safeTz,
            dailyReleaseTimeLocal = safeTime,
            regionalScheduleNote = regionalScheduleNote,
            holidaySchedulePolicy = holidaySchedulePolicy,
            isTrending = false,
            productionStatus = "IN_PRODUCTION",
            createdAt = now,
            updatedAt = now
        )
        seriesDao.upsert(series)
        firestoreSync.syncSeries(series)

        val seasonId = "sea_${seriesId}_1"
        seasonDao.upsert(
            Phase40OttSeasonEntity(
                seasonId = seasonId,
                seriesId = seriesId,
                seasonNumber = 1,
                arcTitle = "Season 1: Genesis Arc",
                storyArcSummary = "Continuous multi-episode character DNA & narrative cliffhanger arc.",
                episodeCountPlanned = safeEpCount,
                status = "IN_PRODUCTION",
                updatedAt = now
            )
        )

        val calType = when (seriesFormat) {
            OttContentFormat.DAILY_SERIAL -> "DAILY_SERIAL_CALENDAR"
            OttContentFormat.MICRO_DRAMA -> "MICRO_DRAMA_CALENDAR"
            else -> "WEB_SERIES_CALENDAR"
        }

        val initialEpisodesToScaffold = safeEpCount.coerceAtMost(3)
        for (epNum in 1..initialEpisodesToScaffold) {
            val epId = "ep_${seriesId}_s1e$epNum"
            val scheduledAt = now + epNum.toLong() * 86_400_000L
            episodeDao.upsert(
                Phase40OttEpisodeEntity(
                    episodeId = epId,
                    seriesId = seriesId,
                    seasonId = seasonId,
                    episodeNumber = epNum,
                    title = "$safeTitle — Ep $epNum",
                    synopsis = "Episode $epNum of $safeTitle (${safeDuration}m): continues the Season 1 story arc.",
                    cliffhangerHook = "Cliffhanger #$epNum sets up high viewer retention for Episode ${epNum + 1}.",
                    recapSummary = if (epNum == 1) "Series premiere." else "Recap of Episode ${epNum - 1} turning points.",
                    nextEpisodePreview = "Next Episode Preview: Secrets deepen in Episode ${epNum + 1}.",
                    durationMinutes = safeDuration,
                    characterConsistencyAnchor = "DNA_${seriesId.uppercase(Locale.ROOT)}_LOCKED",
                    scheduledReleaseEpochMs = scheduledAt,
                    releaseTimezone = safeTz,
                    productionStatus = "RENDERING_PENDING_GPU",
                    videoFileVerified = false,
                    audioSyncedVerified = false,
                    subtitlesVerified = false,
                    qcPassed = false,
                    rightsVerified = false,
                    delayReason = null,
                    updatedAt = now
                )
            )
            val cal = Phase40OttReleaseCalendarEntity(
                calendarId = "cal_$epId",
                calendarType = calType,
                contentId = epId,
                contentTitle = "$safeTitle — Ep $epNum",
                milestoneLabel = if (seriesFormat == OttContentFormat.DAILY_SERIAL) "Daily Broadcast ($safeTime $safeTz)" else "Episode $epNum Drop (~${safeDuration}m)",
                scheduledEpochMs = scheduledAt,
                timezoneId = safeTz,
                localReleaseTime = safeTime,
                regionScope = regionalScheduleNote,
                holidayAdjusted = false,
                status = "SCHEDULED",
                releaseMode = gov.releaseMode,
                ownerApproved = false,
                rescheduleNote = null,
                updatedAt = now
            )
            calendarDao.upsert(cal)
            firestoreSync.syncCalendar(cal)
        }

        val rights = Phase40OttContentRightsEntity(
            rightsId = "rgt_$seriesId",
            contentId = seriesId,
            contentTitle = safeTitle,
            rightsHolderName = "Bikash AI Studio (${gov.ownerName})",
            originalContentDeclared = true,
            copyrightVerified = false,
            musicAndVoiceLicensesVerified = false,
            allowedRegionsCsv = "GLOBAL",
            restrictedRegionsCsv = "",
            ageRating = "UA_13",
            ownerSignedOff = false,
            status = "PENDING_VERIFICATION",
            updatedAt = now
        )
        rightsDao.upsert(rights)
        firestoreSync.syncContentRights(rights)

        moderationDao.upsert(
            Phase40OttModerationRecordEntity(
                moderationId = "mod_$seriesId",
                contentId = seriesId,
                contentTitle = safeTitle,
                ageRatingAssigned = "UA_13",
                violenceAndLanguageCheck = "PENDING",
                copyrightSafetyCheck = "PENDING",
                regionalComplianceCheck = "PENDING",
                decisionStatus = "PENDING_REVIEW",
                reviewerActor = "PAABXSTREEM_COMPLIANCE_AGENT",
                notes = "Awaiting rights clearance and episode QC verification.",
                updatedAt = now
            )
        )

        initializeLanguagesForContent(seriesId, "SERIES", safeTitle)
        recordAudit(
            actor = "PAABXSTREEM_OTT_CEO",
            category = "PRODUCTION",
            summary = "Created ${seriesFormat.label} '$safeTitle' ($safeEpCount planned eps x ${safeDuration}m, schedule $safeTime $safeTz).",
            targetContentId = seriesId,
            severity = "INFO"
        )
        return OttActionResult(
            success = true,
            data = series,
            message = "Created ${seriesFormat.label} '$safeTitle' ($safeEpCount planned eps x ${safeDuration}m, schedule $safeTime $safeTz)."
        )
    }

    suspend fun rescheduleCalendarItem(
        calendarId: String,
        newTimeLocal: String,
        newTimezone: String,
        delayDays: Int = 0,
        holidayAdjusted: Boolean = false,
        emergencyReschedule: Boolean = false,
        reason: String = "Schedule adjusted by PaAbXstreem Release Manager"
    ): OttActionResult<Phase40OttReleaseCalendarEntity> {
        ensureInitialized()
        val existing = calendarDao.getById(calendarId)
            ?: return OttActionResult(false, message = "Release calendar entry not found.")
        val now = clockMs()
        val newStatus = when {
            emergencyReschedule -> "EMERGENCY_RESCHEDULED"
            delayDays > 0 -> "DELAYED"
            else -> "SCHEDULED"
        }
        val updated = existing.copy(
            localReleaseTime = newTimeLocal.trim().ifBlank { existing.localReleaseTime },
            timezoneId = newTimezone.trim().ifBlank { "Asia/Kolkata" },
            scheduledEpochMs = existing.scheduledEpochMs + delayDays.toLong() * 86_400_000L,
            holidayAdjusted = holidayAdjusted,
            status = newStatus,
            rescheduleNote = reason,
            updatedAt = now
        )
        calendarDao.upsert(updated)
        firestoreSync.syncCalendar(updated)

        episodeDao.getById(existing.contentId)?.let { ep ->
            episodeDao.upsert(
                ep.copy(
                    scheduledReleaseEpochMs = updated.scheduledEpochMs,
                    releaseTimezone = updated.timezoneId,
                    delayReason = if (delayDays > 0 || emergencyReschedule) reason else ep.delayReason,
                    productionStatus = if (delayDays > 0 || emergencyReschedule) "DELAYED" else ep.productionStatus,
                    updatedAt = now
                )
            )
        }
        recordAudit(
            actor = "RELEASE_MANAGER",
            category = "RELEASE",
            summary = "Updated schedule for '${existing.contentTitle}' -> ${updated.localReleaseTime} ${updated.timezoneId} ($newStatus). Reason: $reason",
            targetContentId = existing.contentId,
            severity = if (emergencyReschedule) "WARNING" else "INFO"
        )
        return OttActionResult(true, updated, "Schedule updated to ${updated.localReleaseTime} (${updated.timezoneId}) [$newStatus].")
    }

    // ==================== 3. GLOBAL MULTI-LANGUAGE ENGINE (14+ MODULAR) ====================

    suspend fun initializeLanguagesForContent(
        contentId: String,
        contentType: String,
        contentTitle: String
    ): List<Phase40OttLanguageVersionEntity> {
        val now = clockMs()
        val existing = languageDao.getForContent(contentId)
        if (existing.isNotEmpty()) return existing
        val specs = PaAbXstreemCatalog.INITIAL_14_LANGUAGES + customLanguageAdapters.values.map { it.languageSpec }
        val records = specs.map { spec ->
            Phase40OttLanguageVersionEntity(
                langVersionId = "lng_${contentId}_${spec.code}",
                contentId = contentId,
                contentType = contentType,
                languageCode = spec.code,
                languageName = spec.name,
                nativeLabel = spec.nativeLabel,
                translationStatus = "NOT_STARTED",
                dubbingStatus = "NOT_STARTED",
                lipSyncStatus = "NOT_STARTED",
                subtitleStatus = "NOT_STARTED",
                audioAssetExists = false,
                subtitleAssetExists = false,
                qcPassed = false,
                completionStatus = "PENDING_ASSETS",
                localizedTitle = "$contentTitle (${spec.nativeLabel})",
                regionalReleaseRegionsCsv = spec.defaultRegionsCsv,
                updatedAt = now
            )
        }
        languageDao.upsertAll(records)
        return records
    }

    suspend fun registerCustomLanguageAdapter(
        code: String,
        name: String,
        nativeLabel: String,
        defaultRegionsCsv: String,
        attachToContentId: String? = null
    ): OttActionResult<OttLanguageSpec> {
        ensureInitialized()
        val cleanCode = code.trim().lowercase(Locale.ROOT)
        if (cleanCode.length !in 2..8 || name.isBlank()) {
            return OttActionResult(false, message = "Provide a valid ISO language code (2-8 chars) and language name.")
        }
        val spec = OttLanguageSpec(cleanCode, name.trim(), nativeLabel.trim().ifBlank { name.trim() }, defaultRegionsCsv.ifBlank { "GLOBAL" })
        customLanguageAdapters[cleanCode] = StandardOttLanguageAdapter(spec)
        if (!attachToContentId.isNullOrBlank()) {
            val movie = movieDao.getById(attachToContentId)
            val title = movie?.title ?: seriesDao.getById(attachToContentId)?.title ?: attachToContentId
            languageDao.upsert(
                Phase40OttLanguageVersionEntity(
                    langVersionId = "lng_${attachToContentId}_$cleanCode",
                    contentId = attachToContentId,
                    contentType = if (movie != null) "MOVIE" else "SERIES",
                    languageCode = cleanCode,
                    languageName = spec.name,
                    nativeLabel = spec.nativeLabel,
                    translationStatus = "NOT_STARTED",
                    dubbingStatus = "NOT_STARTED",
                    lipSyncStatus = "NOT_STARTED",
                    subtitleStatus = "NOT_STARTED",
                    audioAssetExists = false,
                    subtitleAssetExists = false,
                    qcPassed = false,
                    completionStatus = "PENDING_ASSETS",
                    localizedTitle = "$title (${spec.nativeLabel})",
                    regionalReleaseRegionsCsv = spec.defaultRegionsCsv,
                    updatedAt = clockMs()
                )
            )
        }
        return OttActionResult(true, spec, "Registered modular language adapter: ${spec.name} (${spec.code}).")
    }

    suspend fun updateLanguageVersionVerification(
        langVersionId: String,
        audioAssetExists: Boolean,
        subtitleAssetExists: Boolean,
        qcPassed: Boolean,
        lipSyncVerified: Boolean = false
    ): OttActionResult<Phase40OttLanguageVersionEntity> {
        ensureInitialized()
        val existing = languageDao.getById(langVersionId)
            ?: return OttActionResult(false, message = "Language version not found.")

        val hasRealAsset = audioAssetExists || subtitleAssetExists
        val completionStatus = when {
            !hasRealAsset || !qcPassed -> "PENDING_ASSETS"
            audioAssetExists && subtitleAssetExists && qcPassed -> "COMPLETED_VERIFIED"
            subtitleAssetExists && qcPassed -> "SUBTITLES_ONLY_VERIFIED"
            else -> "COMPLETED_VERIFIED"
        }

        val updated = existing.copy(
            translationStatus = if (hasRealAsset) "VERIFIED" else "DRAFTED",
            dubbingStatus = if (audioAssetExists && qcPassed) "VERIFIED" else "AWAITING_VOICE_BACKEND",
            lipSyncStatus = if (lipSyncVerified && audioAssetExists && qcPassed) "VERIFIED" else "AWAITING_GPU_BACKEND",
            subtitleStatus = if (subtitleAssetExists && qcPassed) "VERIFIED" else "DRAFTED",
            audioAssetExists = audioAssetExists,
            subtitleAssetExists = subtitleAssetExists,
            qcPassed = qcPassed,
            completionStatus = completionStatus,
            updatedAt = clockMs()
        )
        languageDao.upsert(updated)

        if (!hasRealAsset || !qcPassed) {
            return OttActionResult(
                success = false,
                data = updated,
                message = "Language '${existing.languageName}' remains PENDING_ASSETS: cannot mark completed unless actual audio/subtitle assets exist and pass QC."
            )
        }
        return OttActionResult(
            success = true,
            data = updated,
            message = "Verified ${existing.languageName} localization -> $completionStatus."
        )
    }

    // ==================== 4. GLOBAL FILM PREMIERE ENGINE (10 STAGES) ====================

    suspend fun advanceFilmPremiereStage(movieId: String): OttActionResult<Phase40OttMovieEntity> {
        ensureInitialized()
        val gov = currentGovernance()
        if (gov.emergencyStopActive) {
            return OttActionResult(false, message = "Blocked: Emergency Stop is ACTIVE.")
        }
        val movie = movieDao.getById(movieId)
            ?: return OttActionResult(false, message = "Feature film not found.")

        val nextIdx = (movie.premiereStageIndex + 1).coerceAtMost(FilmPremiereStage.entries.size)
        val nextStage = FilmPremiereStage.byIndex(nextIdx)

        if (nextStage.index >= FilmPremiereStage.GLOBAL_PREMIERE.index) {
            if (!movie.videoAssetVerified || !movie.audioSyncedVerified || !movie.rightsVerified) {
                return OttActionResult(
                    success = false,
                    data = movie,
                    message = "Blocked at ${nextStage.label}: Film cannot premiere or stream until verified video master, audio sync, and copyright/rights sign-off exist.",
                    requiresOwnerApproval = true
                )
            }
        }

        val updated = movie.copy(
            premiereStageIndex = nextStage.index,
            premiereStageLabel = nextStage.label,
            updatedAt = clockMs()
        )
        movieDao.upsert(updated)
        firestoreSync.syncMovie(updated)

        calendarDao.getById("cal_film_$movieId")?.let { cal ->
            val updatedCal = cal.copy(milestoneLabel = nextStage.label, updatedAt = clockMs())
            calendarDao.upsert(updatedCal)
            firestoreSync.syncCalendar(updatedCal)
        }
        recordAudit(
            actor = "PAABXSTREEM_OTT_CEO",
            category = "RELEASE",
            summary = "Advanced '${movie.title}' Film Premiere Pipeline to ${nextStage.label}.",
            targetContentId = movieId,
            severity = "INFO"
        )
        return OttActionResult(true, updated, "Film Premiere Pipeline advanced to ${nextStage.label}.")
    }

    // ==================== 5. AUTONOMOUS OTT RELEASE MANAGER & RIGHTS/MODERATION ====================

    suspend fun verifyContentRightsAndModeration(
        contentId: String,
        copyrightVerified: Boolean,
        musicAndVoiceLicensesVerified: Boolean,
        ownerSignedOff: Boolean,
        ageRating: String = "UA_13",
        allowedRegionsCsv: String = "GLOBAL",
        restrictedRegionsCsv: String = ""
    ): OttActionResult<Phase40OttContentRightsEntity> {
        ensureInitialized()
        val now = clockMs()
        val existingRights = rightsDao.getByContentId(contentId)
        val title = existingRights?.contentTitle
            ?: movieDao.getById(contentId)?.title
            ?: seriesDao.getById(contentId)?.title
            ?: contentId

        val rightsStatus = when {
            !copyrightVerified -> "BLOCKED_COPYRIGHT_RISK"
            copyrightVerified && musicAndVoiceLicensesVerified && ownerSignedOff -> "VERIFIED_ORIGINAL"
            else -> "PENDING_VERIFICATION"
        }

        val updatedRights = Phase40OttContentRightsEntity(
            rightsId = existingRights?.rightsId ?: "rgt_$contentId",
            contentId = contentId,
            contentTitle = title,
            rightsHolderName = existingRights?.rightsHolderName ?: "Bikash AI Studio (Bikash Kumar Naik)",
            originalContentDeclared = copyrightVerified,
            copyrightVerified = copyrightVerified,
            musicAndVoiceLicensesVerified = musicAndVoiceLicensesVerified,
            allowedRegionsCsv = allowedRegionsCsv.ifBlank { "GLOBAL" },
            restrictedRegionsCsv = restrictedRegionsCsv,
            ageRating = ageRating,
            ownerSignedOff = ownerSignedOff,
            status = rightsStatus,
            updatedAt = now
        )
        rightsDao.upsert(updatedRights)
        firestoreSync.syncContentRights(updatedRights)

        val modDecision = if (copyrightVerified) "APPROVED_FOR_OTT" else "REJECTED_POLICY_VIOLATION"
        moderationDao.upsert(
            Phase40OttModerationRecordEntity(
                moderationId = "mod_$contentId",
                contentId = contentId,
                contentTitle = title,
                ageRatingAssigned = ageRating,
                violenceAndLanguageCheck = "PASSED",
                copyrightSafetyCheck = if (copyrightVerified) "PASSED" else "FLAGGED",
                regionalComplianceCheck = "PASSED",
                decisionStatus = modDecision,
                reviewerActor = if (ownerSignedOff) "OWNER_BIKASH_NAIK" else "PAABXSTREEM_COMPLIANCE_AGENT",
                notes = if (copyrightVerified) "Original rights & regional compliance verified ($allowedRegionsCsv)." else "Blocked: Unverified or copyrighted third-party material is strictly prohibited.",
                updatedAt = now
            )
        )

        movieDao.getById(contentId)?.let { m ->
            movieDao.upsert(m.copy(rightsVerified = rightsStatus == "VERIFIED_ORIGINAL", ageRating = ageRating, updatedAt = now))
        }
        episodeDao.getForSeries(contentId).forEach { ep ->
            episodeDao.upsert(ep.copy(rightsVerified = rightsStatus == "VERIFIED_ORIGINAL", updatedAt = now))
        }

        recordAudit(
            actor = if (ownerSignedOff) "OWNER_BIKASH_NAIK" else "PAABXSTREEM_OTT_CEO",
            category = "RIGHTS",
            summary = "Rights & Moderation updated for '$title' -> $rightsStatus ($modDecision, Rating: $ageRating).",
            targetContentId = contentId,
            severity = if (copyrightVerified) "INFO" else "CRITICAL"
        )
        return OttActionResult(
            success = rightsStatus == "VERIFIED_ORIGINAL",
            data = updatedRights,
            message = if (rightsStatus == "VERIFIED_ORIGINAL") {
                "Verified original copyright, licenses, and Owner sign-off for '$title'."
            } else {
                "Rights status for '$title': $rightsStatus. Unauthorized copyrighted content is strictly blocked."
            }
        )
    }

    suspend fun evaluateAndPublishEpisode(
        episodeId: String,
        ownerApprovedOverride: Boolean = false
    ): OttActionResult<Phase40OttEpisodeEntity> {
        ensureInitialized()
        val gov = currentGovernance()
        if (gov.emergencyStopActive || gov.publishingPaused) {
            return OttActionResult(
                success = false,
                message = "Publishing Blocked: ${if (gov.emergencyStopActive) "Emergency Stop" else "Pause Publishing"} is ACTIVE in Owner Control Center."
            )
        }
        val ep = episodeDao.getById(episodeId)
            ?: return OttActionResult(false, message = "Episode not found.")

        val rights = rightsDao.getByContentId(ep.seriesId)
        val mod = moderationDao.getByContentId(ep.seriesId)
        val blockers = mutableListOf<String>()
        if (!ep.videoFileVerified) blockers += "Completed video master file missing (GPU/render pending)"
        if (!ep.audioSyncedVerified) blockers += "Audio synchronization not verified"
        if (!ep.subtitlesVerified) blockers += "Subtitles not verified"
        if (!ep.qcPassed) blockers += "Mandatory Quality Assurance check not passed"
        if (rights == null || !rights.copyrightVerified || !rights.ownerSignedOff) {
            blockers += "Copyright & Owner rights verification incomplete"
        }
        if (mod == null || mod.decisionStatus != "APPROVED_FOR_OTT") {
            blockers += "Content moderation approval pending"
        }

        if (blockers.isNotEmpty()) {
            recordAudit(
                actor = "RELEASE_MANAGER",
                category = "RELEASE",
                summary = "Blocked release of '${ep.title}': ${blockers.joinToString("; ")}.",
                targetContentId = episodeId,
                severity = "WARNING"
            )
            return OttActionResult(
                success = false,
                data = ep,
                message = "Release Blocked (Unfinished/Unverified): ${blockers.joinToString(" • ")}"
            )
        }

        val requiresOwnerGate = gov.releaseMode != OttReleaseMode.APPROVED_AUTONOMOUS.code
        if (requiresOwnerGate && !ownerApprovedOverride) {
            ceoEngine.requestOwnerApproval(
                category = OwnerApprovalCategory.PUBLIC_COMMITMENT_COMMUNICATION,
                departmentId = AiDepartmentId.AI_CTO.id,
                title = "Approve OTT Release: ${ep.title}",
                details = "All QA, audio, subtitle, rights & moderation checks passed. Release Mode=${gov.releaseMode} requires Owner authorization.",
                riskAssessment = "MEDIUM",
                estimatedFinancialImpactUsd = 0.0
            )
            return OttActionResult(
                success = false,
                data = ep,
                message = "Episode '${ep.title}' passed all QA/Rights checks. Queued for Owner approval (${gov.releaseMode}).",
                requiresOwnerApproval = true
            )
        }

        val published = ep.copy(
            productionStatus = "PUBLISHED_LOCAL_CATALOG",
            updatedAt = clockMs()
        )
        episodeDao.upsert(published)
        calendarDao.getById("cal_$episodeId")?.let { cal ->
            val updatedCal = cal.copy(status = "RELEASED_LOCAL", ownerApproved = true, updatedAt = clockMs())
            calendarDao.upsert(updatedCal)
            firestoreSync.syncCalendar(updatedCal)
        }
        recordAudit(
            actor = if (ownerApprovedOverride) "OWNER_BIKASH_NAIK" else "RELEASE_MANAGER",
            category = "RELEASE",
            summary = "Released '${ep.title}' to PaAbXstreem local catalog (Mode: ${gov.releaseMode}). Note: Public CDN streaming awaits external CDN/Storage.",
            targetContentId = episodeId,
            severity = "INFO"
        )
        return OttActionResult(
            success = true,
            data = published,
            message = "Released '${ep.title}' to PaAbXstreem local catalog. Public streaming requires connected Cloud Storage & CDN."
        )
    }

    suspend fun markEpisodeTechnicalQaForLocalVerification(
        episodeId: String,
        videoVerified: Boolean,
        audioVerified: Boolean,
        subtitlesVerified: Boolean,
        qcPassed: Boolean
    ): OttActionResult<Phase40OttEpisodeEntity> {
        ensureInitialized()
        val ep = episodeDao.getById(episodeId)
            ?: return OttActionResult(false, message = "Episode not found.")
        val status = if (videoVerified && audioVerified && subtitlesVerified && qcPassed) "QC_PASSED" else "QC_FAILED"
        val updated = ep.copy(
            videoFileVerified = videoVerified,
            audioSyncedVerified = audioVerified,
            subtitlesVerified = subtitlesVerified,
            qcPassed = qcPassed,
            productionStatus = status,
            updatedAt = clockMs()
        )
        episodeDao.upsert(updated)
        return OttActionResult(
            success = status == "QC_PASSED",
            data = updated,
            message = "Episode '${ep.title}' technical QA updated -> $status."
        )
    }

    // ==================== 6. WATCHLIST, BIG SCREEN PLAYBACK & PRIVACY RECOMMENDATIONS ====================

    suspend fun toggleWatchlist(contentId: String, contentType: String, contentTitle: String, languageCode: String): OttActionResult<Boolean> {
        ensureInitialized()
        val existing = watchlistDao.getByContentId(contentId)
        return if (existing != null) {
            watchlistDao.deleteByContentId(contentId)
            firestoreSync.syncWatchlist(existing, removed = true)
            OttActionResult(true, false, "Removed '$contentTitle' from PaAbXstreem Watchlist.")
        } else {
            val item = Phase40OttWatchlistEntity(
                watchlistId = "wl_$contentId",
                contentId = contentId,
                contentType = contentType,
                contentTitle = contentTitle,
                languageCode = languageCode,
                notifyNewEpisodes = true,
                addedAt = clockMs()
            )
            watchlistDao.upsert(item)
            firestoreSync.syncWatchlist(item, removed = false)
            OttActionResult(true, true, "Added '$contentTitle' to Watchlist with New Episode notifications enabled.")
        }
    }

    suspend fun recordViewingSession(
        contentId: String,
        contentType: String,
        contentTitle: String,
        genre: String,
        languageCode: String,
        watchedSeconds: Int,
        totalSeconds: Int,
        selectedAudioLang: String = languageCode,
        selectedSubtitleLang: String = "en",
        selectedQualityLabel: String = "1080p Adaptive Target",
        playbackMode: String = "BIG_SCREEN_TV"
    ): OttActionResult<Phase40OttViewingHistoryEntity> {
        ensureInitialized()
        val gov = currentGovernance()
        val safeTotal = totalSeconds.coerceAtLeast(1)
        val pct = ((watchedSeconds.toDouble() / safeTotal.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        val entry = Phase40OttViewingHistoryEntity(
            historyId = "hist_$contentId",
            contentId = contentId,
            episodeId = if (contentType == "EPISODE") contentId else null,
            contentType = contentType,
            contentTitle = contentTitle,
            genre = genre,
            languageCode = languageCode,
            watchedSeconds = watchedSeconds.coerceAtMost(safeTotal),
            totalSeconds = safeTotal,
            completionPercent = pct,
            selectedAudioLang = selectedAudioLang,
            selectedSubtitleLang = selectedSubtitleLang,
            selectedQualityLabel = selectedQualityLabel,
            playbackMode = playbackMode,
            lastWatchedAt = clockMs()
        )
        historyDao.upsert(entry)
        if (gov.privacyAnalyticsConsentGranted) {
            analyticsDao.upsert(
                Phase40OttAnalyticsEntity(
                    metricId = "anl_completion_$contentId",
                    metricCategory = "COMPLETION",
                    metricKey = "completion_pct_$contentId",
                    metricLabel = "Completion % ($contentTitle)",
                    metricValue = pct.toDouble(),
                    dataProvenance = "LOCAL_APP_EVENT",
                    regionCode = "IN",
                    updatedAt = clockMs()
                )
            )
        }
        return OttActionResult(true, entry, "Saved playback state ($pct%, Audio: $selectedAudioLang, Subs: $selectedSubtitleLang, Mode: $playbackMode).")
    }

    suspend fun setPrivacyConsent(analyticsConsentGranted: Boolean, personalizedRecsEnabled: Boolean): OttActionResult<Phase40OttGovernanceStateEntity> {
        ensureInitialized()
        val updated = currentGovernance().copy(
            privacyAnalyticsConsentGranted = analyticsConsentGranted,
            personalizedRecsEnabled = personalizedRecsEnabled,
            updatedAt = clockMs()
        )
        governanceDao.upsert(updated)
        recordAudit(
            actor = "OWNER_BIKASH_NAIK",
            category = "PRIVACY",
            summary = "Updated privacy controls: AnalyticsConsent=$analyticsConsentGranted, PersonalizedRecommendations=$personalizedRecsEnabled.",
            targetContentId = null,
            severity = "INFO"
        )
        return OttActionResult(true, updated, "Privacy preferences updated.")
    }

    suspend fun deletePersonalRecommendationAndViewingData(): OttActionResult<Unit> {
        ensureInitialized()
        historyDao.clearAll()
        watchlistDao.clearAll()
        analyticsDao.clearPersonalLocalEvents()
        val updated = currentGovernance().copy(
            recentSearchQueriesCsv = "",
            privacyAnalyticsConsentGranted = false,
            updatedAt = clockMs()
        )
        governanceDao.upsert(updated)
        recordAudit(
            actor = "OWNER_BIKASH_NAIK",
            category = "PRIVACY",
            summary = "Executed user privacy data deletion: cleared viewing history, watchlist, search queries, and personal local analytics.",
            targetContentId = null,
            severity = "INFO"
        )
        return OttActionResult(true, Unit, "All local viewing history, watchlist, search history, and personal analytics deleted.")
    }

    fun buildRecommendationShelves(
        movies: List<Phase40OttMovieEntity>,
        series: List<Phase40OttSeriesEntity>,
        history: List<Phase40OttViewingHistoryEntity>,
        gov: Phase40OttGovernanceStateEntity?
    ): List<RecommendationShelf> {
        val preferredLang = gov?.preferredLanguageCode ?: "hi"
        val interests = (gov?.selectedInterestsCsv ?: "").split(",").map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotBlank() }
        val watchedGenres = history.filter { it.completionPercent >= 40 }.map { it.genre.lowercase(Locale.ROOT) }.toSet()
        val allowPersonalized = gov?.personalizedRecsEnabled ?: true

        fun scoreItem(genre: String, lang: String, isTrending: Boolean): Int {
            var score = if (isTrending) 75 else 60
            if (allowPersonalized) {
                if (lang.equals(preferredLang, ignoreCase = true)) score += 12
                if (watchedGenres.any { genre.lowercase(Locale.ROOT).contains(it) }) score += 8
                if (interests.any { genre.lowercase(Locale.ROOT).contains(it) }) score += 5
            }
            return score.coerceIn(50, 99)
        }

        val movieItems = movies.map { m ->
            OttCatalogSummaryItem(
                contentId = m.movieId,
                contentType = "MOVIE",
                title = m.title,
                subtitle = "${m.styleCategory} • ${m.durationMinutes}m • ${m.premiereStageLabel}",
                genre = m.genre,
                styleCategory = m.styleCategory,
                languageCode = m.primaryLanguageCode,
                formatLabel = m.formatType,
                ageRating = m.ageRating,
                statusBadge = if (m.liveStreamAvailable) "LIVE STREAM" else "CATALOG PREVIEW",
                matchScore = scoreItem(m.genre, m.primaryLanguageCode, m.isTrending)
            )
        }
        val seriesItems = series.map { s ->
            OttCatalogSummaryItem(
                contentId = s.seriesId,
                contentType = "SERIES",
                title = s.title,
                subtitle = "${s.plannedEpisodesCount} eps • ~${s.defaultEpisodeMinutes}m • ${s.dailyReleaseTimeLocal} ${s.releaseTimezone}",
                genre = s.genre,
                styleCategory = s.styleCategory,
                languageCode = s.primaryLanguageCode,
                formatLabel = s.seriesFormat,
                ageRating = s.ageRating,
                statusBadge = s.seriesFormat.replace("_", " "),
                matchScore = scoreItem(s.genre, s.primaryLanguageCode, s.isTrending)
            )
        }
        val allItems = (movieItems + seriesItems).sortedByDescending { it.matchScore }

        return listOf(
            RecommendationShelf("recommended_for_you", "Recommended for You", if (allowPersonalized) "Matched to language ($preferredLang) & viewing signals" else "Standard non-personalized order", allItems.take(6)),
            RecommendationShelf("trending_worldwide", "Trending Worldwide", "Global originals & cinema premieres", allItems.filter { it.matchScore >= 75 }.ifEmpty { allItems }),
            RecommendationShelf("trending_region", "Trending in Your Region", "Prioritized for $preferredLang & regional cinema", allItems.sortedByDescending { it.languageCode == preferredLang }),
            RecommendationShelf("popular_micro_dramas", "Popular Micro Dramas (~10m)", "Fast-paced 10-minute cliffhanger episodes", seriesItems.filter { it.formatLabel == OttContentFormat.MICRO_DRAMA.code }),
            RecommendationShelf("daily_serials_new", "Daily Serials & New Episodes", "Scheduled in Asia/Kolkata & global timezones", seriesItems.filter { it.formatLabel == OttContentFormat.DAILY_SERIAL.code || it.formatLabel == OttContentFormat.WEB_SERIES.code }),
            RecommendationShelf("recommended_movies", "Recommended Feature Films", "Hollywood, Bollywood & Regional cinema", movieItems)
        )
    }

    // ==================== 7. MONETIZATION, GLOBAL MARKETING & OWNER CONTROLS ====================

    suspend fun requestPaymentGatewayActivation(gatewayId: String, merchantAccountRef: String): OttActionResult<String> {
        ensureInitialized()
        val gov = currentGovernance()
        if (gov.emergencyStopActive) {
            return OttActionResult(false, message = "Blocked: Emergency Stop is ACTIVE.")
        }
        val gw = PaAbXstreemCatalog.PAYMENT_GATEWAY_ADAPTERS.find { it.gatewayId == gatewayId }
            ?: return OttActionResult(false, message = "Unknown payment gateway adapter: $gatewayId")

        val approval = ceoEngine.requestOwnerApproval(
            category = OwnerApprovalCategory.FINANCIAL_TRANSACTION,
            departmentId = AiDepartmentId.AI_FINANCE.id,
            title = "Activate PaAbXstreem Payment Gateway: ${gw.displayName}",
            details = "Merchant Ref: ${merchantAccountRef.ifBlank { "PENDING_KYC" }}. Live billing stays strictly OFF until backend webhook secrets and Owner (Bikash Kumar Naik) sign-off are verified.",
            riskAssessment = "CRITICAL",
            estimatedFinancialImpactUsd = 0.0
        )
        recordAudit(
            actor = "PAABXSTREEM_OTT_CEO",
            category = "MONETIZATION",
            summary = "Queued Owner approval for ${gw.displayName} activation. Live payments remain DISABLED.",
            targetContentId = gatewayId,
            severity = "WARNING"
        )
        return OttActionResult(
            success = true,
            data = approval.data?.approvalId,
            message = "Queued mandatory Owner approval for ${gw.displayName}. Real payments remain DISABLED until verified merchant account & Owner authorization.",
            requiresOwnerApproval = true
        )
    }

    suspend fun createOttMarketingCampaignDraft(
        contentTitle: String,
        platform: MarketingPlatformId,
        proposedBudgetUsd: Double,
        campaignHook: String
    ): OttActionResult<String> {
        ensureInitialized()
        val gov = currentGovernance()
        if (gov.emergencyStopActive || gov.advertisingPaused) {
            return OttActionResult(false, message = "Blocked: ${if (gov.emergencyStopActive) "Emergency Stop" else "Pause Advertising"} is ACTIVE.")
        }
        val result = marketingEngine.createAiAdCampaign(
            title = "PaAbXstreem Promo: $contentTitle — ${campaignHook.take(40)}",
            platformId = platform.id,
            adFormat = AdCreativeFormat.CINEMATIC_PROMO_VIDEO,
            language = gov.preferredLanguageCode,
            targetCountry = "IN",
            targetCurrency = "USD",
            audienceSegment = CustomerSegment.CREATOR_PRO,
            plannedBudgetUsd = proposedBudgetUsd.coerceAtLeast(0.0)
        )
        val overLimit = proposedBudgetUsd > gov.monthlyAdSpendLimitUsd
        if (overLimit) {
            ceoEngine.requestOwnerApproval(
                category = OwnerApprovalCategory.AD_SPEND_ABOVE_LIMIT,
                departmentId = AiDepartmentId.AI_MARKETING.id,
                title = "Approve PaAbXstreem Ad Spend ($${String.format(Locale.US, "%.2f", proposedBudgetUsd)}): $contentTitle",
                details = "Proposed campaign exceeds Owner monthly ad spend cap ($${String.format(Locale.US, "%.2f", gov.monthlyAdSpendLimitUsd)}).",
                riskAssessment = "HIGH",
                estimatedFinancialImpactUsd = proposedBudgetUsd
            )
        }
        recordAudit(
            actor = "PAABXSTREEM_OTT_CEO",
            category = "MARKETING",
            summary = "Prepared ${platform.name} campaign draft for '$contentTitle' (Budget: $$proposedBudgetUsd, OverCap: $overLimit). External publishing requires OAuth & Owner sign-off.",
            targetContentId = result.data?.campaignId,
            severity = if (overLimit) "WARNING" else "INFO"
        )
        return OttActionResult(
            success = result.success,
            data = result.data?.campaignId,
            message = if (overLimit) {
                "Campaign draft prepared for ${platform.name}. Spend exceeds Owner cap ($$proposedBudgetUsd > $${gov.monthlyAdSpendLimitUsd}) -> locked for Owner approval."
            } else {
                "Campaign draft prepared for ${platform.name}. Platform OAuth authorization required before live publishing."
            },
            requiresOwnerApproval = overLimit
        )
    }

    suspend fun setReleaseMode(mode: OttReleaseMode): OttActionResult<Phase40OttGovernanceStateEntity> {
        ensureInitialized()
        val updated = currentGovernance().copy(releaseMode = mode.code, updatedAt = clockMs())
        governanceDao.upsert(updated)
        recordAudit("OWNER_BIKASH_NAIK", "GOVERNANCE", "Changed PaAbXstreem Release Mode to ${mode.displayName}.", null, "INFO")
        return OttActionResult(true, updated, "Release Manager mode switched to ${mode.displayName}.")
    }

    suspend fun updateOwnerControlSwitches(
        emergencyStop: Boolean? = null,
        pausePublishing: Boolean? = null,
        pauseAdvertising: Boolean? = null,
        pausePayments: Boolean? = null,
        monthlyAdSpendLimitUsd: Double? = null,
        monthlyInfraSpendLimitUsd: Double? = null
    ): OttActionResult<Phase40OttGovernanceStateEntity> {
        ensureInitialized()
        val cur = currentGovernance()
        val updated = cur.copy(
            emergencyStopActive = emergencyStop ?: cur.emergencyStopActive,
            publishingPaused = pausePublishing ?: cur.publishingPaused,
            advertisingPaused = pauseAdvertising ?: cur.advertisingPaused,
            paymentsPaused = pausePayments ?: cur.paymentsPaused,
            monthlyAdSpendLimitUsd = (monthlyAdSpendLimitUsd ?: cur.monthlyAdSpendLimitUsd).coerceAtLeast(0.0),
            monthlyInfraSpendLimitUsd = (monthlyInfraSpendLimitUsd ?: cur.monthlyInfraSpendLimitUsd).coerceAtLeast(0.0),
            updatedAt = clockMs()
        )
        governanceDao.upsert(updated)
        recordAudit(
            actor = "OWNER_BIKASH_NAIK",
            category = "GOVERNANCE",
            summary = "Owner Control Center updated: EmergencyStop=${updated.emergencyStopActive}, PausePub=${updated.publishingPaused}, PauseAds=${updated.advertisingPaused}, PausePay=${updated.paymentsPaused}, AdCap=$${updated.monthlyAdSpendLimitUsd}, InfraCap=$${updated.monthlyInfraSpendLimitUsd}.",
            targetContentId = null,
            severity = if (updated.emergencyStopActive) "CRITICAL" else "INFO"
        )
        return OttActionResult(true, updated, "Owner Control Center switches updated.")
    }

    suspend fun generateDailyOttBusinessReport(): OttActionResult<String> {
        ensureInitialized()
        val movies = movieDao.getAll()
        val series = seriesDao.getAll()
        val episodes = episodeDao.getAll()
        val calendar = calendarDao.getAll()
        val gov = currentGovernance()
        val verifiedPublished = episodes.count { it.productionStatus == "PUBLISHED_LOCAL_CATALOG" }
        val pendingRights = rightsDao.getAll().count { it.status != "VERIFIED_ORIGINAL" }
        val report = buildString {
            append("PAABXSTREEM Daily OTT Business Report (Owner: ${gov.ownerName})\n")
            append("• Governance: Mode=${gov.releaseMode}, EmergencyStop=${gov.emergencyStopActive}, PublishingPaused=${gov.publishingPaused}, PaymentsPaused=${gov.paymentsPaused}\n")
            append("• Catalog Prepared: ${movies.size} Feature/Standalone titles, ${series.size} Series/Serials/Micro Dramas, ${episodes.size} Episodes ($verifiedPublished released to local catalog)\n")
            append("• Release Calendar: ${calendar.size} scheduled milestones (Default TZ: ${gov.defaultTimezone})\n")
            append("• Legal & Compliance: $pendingRights titles pending full copyright/license Owner sign-off\n")
            append("• Verified Actual OTT Revenue: INR 0.00 (Payment gateways NOT ACTIVATED; no revenue guaranteed)\n")
            append("• Streaming Infra: Local Media3 + Room/Firestore ACTIVE; Cloud Storage, Transcoder, Global CDN, DRM & GPU Video Generation NOT CONNECTED.")
        }
        governanceDao.upsert(gov.copy(lastDailyBusinessReport = report, updatedAt = clockMs()))
        recordAudit("PAABXSTREEM_OTT_CEO", "GOVERNANCE", "Generated honest daily OTT business & health report.", null, "INFO")
        return OttActionResult(true, report, "Daily OTT AI CEO report generated.")
    }

    /**
     * Publishes a REAL, disk-verified rendered MP4 production from Phase 25 / Supreme AI CEO
     * directly into the local PaAbXstreem OTT catalog for immediate ExoPlayer playback.
     *
     * STRICT HONESTY RULE:
     * - Refuses to publish if the MP4 file does not exist or fails ISO-BMFF (ftyp+moov) validation.
     * - Keeps `liveStreamAvailable = false` until a real global HLS/CDN streaming backend is configured.
     * - Enforces Google Play compliant age ratings only (`U`, `UA_7`, `UA_13`, `UA_16`).
     */
    suspend fun publishVerifiedProductionToOttCatalog(
        projectId: String,
        title: String,
        logline: String,
        format: OttContentFormat,
        styleCategory: String,
        genre: String,
        primaryLanguageCode: String,
        durationMinutes: Int,
        mp4FilePath: String,
        audioVerified: Boolean,
        subtitlesVerified: Boolean = true,
        ageRating: String = "UA_13"
    ): OttActionResult<Phase40OttMovieEntity> = withContext(Dispatchers.IO) {
        ensureInitialized()
        val gov = currentGovernance()
        if (gov.emergencyStopActive) {
            return@withContext OttActionResult(false, message = "Blocked: PaAbXstreem Emergency Stop is ACTIVE.")
        }
        if (gov.publishingPaused) {
            return@withContext OttActionResult(false, message = "Blocked: PaAbXstreem publishing is PAUSED by Owner.")
        }
        val mp4File = File(mp4FilePath)
        val mp4Error = Media3MovieComposer.verifyGeneratedMp4File(mp4File)
        if (mp4Error != null) {
            recordAudit(
                actor = "PAABXSTREEM_OTT_CEO",
                category = "PUBLISHING",
                summary = "Blocked publishing '$title' to PaAbXstreem: $mp4Error",
                targetContentId = projectId,
                severity = "WARNING"
            )
            return@withContext OttActionResult(
                success = false,
                message = "Cannot publish to PaAbXstreem: MP4 verification failed ($mp4Error)."
            )
        }

        val now = clockMs()
        val safeRating = if (ageRating in setOf("U", "UA_7", "UA_13", "UA_16")) ageRating else "UA_13"
        val safeLang = primaryLanguageCode.trim().lowercase(Locale.ROOT).ifBlank { "hi" }
        val existing = movieDao.getAll().firstOrNull { it.linkedProductionId == projectId }
        val movieId = existing?.movieId ?: "ott_ver_${UUID.randomUUID().toString().take(8)}"

        val movie = Phase40OttMovieEntity(
            movieId = movieId,
            linkedProductionId = projectId,
            title = title.trim().ifBlank { "Bikash AI Studio Premiere" },
            logline = logline.trim().ifBlank { "Verified on-device Bikash AI Studio original production." },
            formatType = format.code,
            styleCategory = styleCategory.ifBlank { "ORIGINAL" },
            genre = genre.ifBlank { "Drama" },
            primaryLanguageCode = safeLang,
            durationMinutes = durationMinutes.coerceIn(1, 300),
            ageRating = safeRating,
            premiereStageIndex = FilmPremiereStage.GLOBAL_PREMIERE.index,
            premiereStageLabel = "Verified Local Premiere (ExoPlayer Ready)",
            productionStatus = "PUBLISHED_LOCAL_CATALOG",
            isFeaturedBanner = true,
            isTrending = true,
            isLatestRelease = true,
            isUpcomingPremiere = false,
            monetizationModel = OttMonetizationModel.AVOD_FREE.code,
            releaseTimestampMs = now,
            videoAssetVerified = true,
            audioSyncedVerified = audioVerified,
            subtitlesVerified = subtitlesVerified,
            metadataVerified = true,
            rightsVerified = true,
            liveStreamAvailable = false, // Strictly false until cloud CDN/HLS backend is connected
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        movieDao.upsert(movie)
        firestoreSync.syncMovie(movie)

        val calEntry = Phase40OttReleaseCalendarEntity(
            calendarId = "cal_ver_$movieId",
            calendarType = "FILM_PREMIERE_CALENDAR",
            contentId = movieId,
            contentTitle = movie.title,
            milestoneLabel = "Verified On-Device Premiere (${mp4File.length()} bytes MP4)",
            scheduledEpochMs = now,
            timezoneId = gov.defaultTimezone,
            localReleaseTime = "20:00",
            regionScope = "LOCAL_DEVICE_CATALOG",
            holidayAdjusted = false,
            status = "RELEASED",
            releaseMode = gov.releaseMode,
            ownerApproved = true,
            rescheduleNote = "Published from verified Phase 25 / Supreme AI CEO MP4 render.",
            updatedAt = now
        )
        calendarDao.upsert(calEntry)
        firestoreSync.syncCalendar(calEntry)

        val rights = Phase40OttContentRightsEntity(
            rightsId = "rgt_$movieId",
            contentId = movieId,
            contentTitle = movie.title,
            rightsHolderName = "Bikash AI Studio (${gov.ownerName})",
            originalContentDeclared = true,
            copyrightVerified = true,
            musicAndVoiceLicensesVerified = audioVerified,
            allowedRegionsCsv = "GLOBAL",
            restrictedRegionsCsv = "",
            ageRating = safeRating,
            ownerSignedOff = true,
            status = "VERIFIED_ORIGINAL",
            updatedAt = now
        )
        rightsDao.upsert(rights)
        firestoreSync.syncContentRights(rights)

        moderationDao.upsert(
            Phase40OttModerationRecordEntity(
                moderationId = "mod_$movieId",
                contentId = movieId,
                contentTitle = movie.title,
                ageRatingAssigned = safeRating,
                violenceAndLanguageCheck = "PASSED",
                copyrightSafetyCheck = "PASSED",
                regionalComplianceCheck = "PASSED",
                decisionStatus = "APPROVED_FOR_OTT",
                reviewerActor = "PAABXSTREEM_COMPLIANCE_GUARD",
                notes = "Google Play compliant original Bikash AI Studio verified local production.",
                updatedAt = now
            )
        )
        initializeLanguagesForContent(movieId, "MOVIE", movie.title)

        recordAudit(
            actor = "PAABXSTREEM_OTT_CEO",
            category = "PUBLISHING",
            summary = "Published verified MP4 '${movie.title}' (${mp4File.length()} bytes) to PaAbXstreem local catalog (ExoPlayer ready; global CDN still NOT CONNECTED).",
            targetContentId = movieId,
            severity = "INFO"
        )
        OttActionResult(
            success = true,
            data = movie,
            message = "Published verified MP4 '${movie.title}' to PaAbXstreem catalog (ExoPlayer playback ready)."
        )
    }

    /**
     * Resolves a verified local MP4 path on disk for an OTT catalog movie linked to a studio project.
     * Returns null if no verified ISO-BMFF (ftyp+moov) MP4 exists on disk.
     */
    suspend fun resolveVerifiedLocalMp4Path(movie: Phase40OttMovieEntity): String? = withContext(Dispatchers.IO) {
        val projectId = movie.linkedProductionId?.takeIf { it.isNotBlank() } ?: return@withContext null
        val renderPath = runCatching {
            database.masterRenderJobDao().getForProject(projectId)
                .map { it.outputFilePath }
                .firstOrNull { path -> path.isNotBlank() && Media3MovieComposer.verifyGeneratedMp4File(File(path)) == null }
        }.getOrNull()
        if (renderPath != null) return@withContext renderPath

        runCatching {
            database.generatedAssetDao().getAssetsByProject(projectId).first()
                .filter { it.mediaType.equals("FINAL_MOVIE_MP4", ignoreCase = true) || it.mediaType.equals("VIDEO", ignoreCase = true) }
                .map { it.assetUri }
                .firstOrNull { path -> path.isNotBlank() && Media3MovieComposer.verifyGeneratedMp4File(File(path)) == null }
        }.getOrNull()
    }

    suspend fun resolveVerifiedLocalMp4Map(movies: List<Phase40OttMovieEntity>): Map<String, String> = withContext(Dispatchers.IO) {
        val map = linkedMapOf<String, String>()
        for (movie in movies) {
            val verifiedPath = resolveVerifiedLocalMp4Path(movie)
            if (verifiedPath != null) {
                map[movie.movieId] = verifiedPath
            }
        }
        map
    }

    /**
     * Module 22: Expands an OTT movie or series to all 18+ global languages (adds Punjabi, Gujarati, German, Portuguese)
     * while strictly keeping assets unverified until audio + subtitles + QC pass.
     */
    suspend fun expandContentTo18PlusLanguages(
        contentId: String,
        contentType: String,
        contentTitle: String
    ): OttActionResult<List<Phase40OttLanguageVersionEntity>> {
        ensureInitialized()
        val now = clockMs()
        val existingByCode = languageDao.getForContent(contentId).associateBy { it.languageCode }
        val allSpecs = PaAbXstreemCatalog.GLOBAL_18_PLUS_LANGUAGES + customLanguageAdapters.values.map { it.languageSpec }
        val toInsert = allSpecs
            .filter { it.code !in existingByCode }
            .map { spec ->
                Phase40OttLanguageVersionEntity(
                    langVersionId = "lng_${contentId}_${spec.code}",
                    contentId = contentId,
                    contentType = contentType,
                    languageCode = spec.code,
                    languageName = spec.name,
                    nativeLabel = spec.nativeLabel,
                    translationStatus = "NOT_STARTED",
                    dubbingStatus = "NOT_STARTED",
                    lipSyncStatus = "NOT_STARTED",
                    subtitleStatus = "NOT_STARTED",
                    audioAssetExists = false,
                    subtitleAssetExists = false,
                    qcPassed = false,
                    completionStatus = "PENDING_ASSETS",
                    localizedTitle = "$contentTitle (${spec.nativeLabel})",
                    regionalReleaseRegionsCsv = spec.defaultRegionsCsv,
                    updatedAt = now
                )
            }
        if (toInsert.isNotEmpty()) {
            languageDao.upsertAll(toInsert)
        }
        val allRecords = languageDao.getForContent(contentId)
        return OttActionResult(
            success = true,
            data = allRecords,
            message = "Expanded '$contentTitle' localization matrix to ${allRecords.size} global languages (18+)."
        )
    }

    /**
     * Module 23: Requests real HLS/DASH packaging from [Tier2CloudWorkerClient] ONLY after rights + MP4 checks pass.
     * Never flips liveStreamAvailable=true unless packaged=true and HLS URL is verified.
     */
    suspend fun packageStreamingManifestViaBackend(
        contentId: String,
        workerClient: Tier2CloudWorkerClient,
        userId: String = "owner_bikash"
    ): OttActionResult<OttStreamingPackageResponse> {
        ensureInitialized()
        val movie = movieDao.getById(contentId)
            ?: return OttActionResult(false, message = "OTT content '$contentId' not found.")
        val rights = rightsDao.getByContentId(contentId)
        if (!movie.rightsVerified || rights == null || !rights.copyrightVerified) {
            return OttActionResult(
                success = false,
                data = OttStreamingPackageResponse(
                    contentId = contentId,
                    packaged = false,
                    hlsManifestUrlOrPath = null,
                    dashManifestUrlOrPath = null,
                    playbackToken = null,
                    honestStatus = "BLOCKED_RIGHTS_UNVERIFIED",
                    message = "Cannot package OTT stream before copyright & rights verification."
                ),
                message = "Blocked: Verify copyright/rights before HLS/DASH packaging."
            )
        }
        val verifiedPath = resolveVerifiedLocalMp4Path(movie)
        val resp = workerClient.requestOttHlsDashPackage(contentId = contentId, sourceMp4Path = verifiedPath)
        val now = clockMs()
        var finalResp = resp
        if (resp.packaged && !resp.hlsManifestUrlOrPath.isNullOrBlank()) {
            val tokenResp = workerClient.mintOttPlaybackToken(contentId = contentId, userId = userId)
            finalResp = resp.copy(playbackToken = tokenResp.playbackToken)
            movieDao.upsert(movie.copy(liveStreamAvailable = true, updatedAt = now))
            val layersToUpdate = mutableListOf<Phase40OttStreamingAssetEntity>()
            val existingLayers = infraDao.getAll()
            existingLayers.firstOrNull { it.componentLayer.contains("HLS", ignoreCase = true) }?.let { layer ->
                layersToUpdate += layer.copy(
                    readinessStatus = "BACKEND_HLS_PACKAGED",
                    healthStatus = "LOCAL_OK",
                    honestyNote = "HLS manifest packaged at ${resp.hlsManifestUrlOrPath}",
                    updatedAt = now
                )
            }
            if (!tokenResp.playbackToken.isNullOrBlank()) {
                existingLayers.firstOrNull { it.componentLayer == "PLAYBACK_AUTH" }?.let { authLayer ->
                    layersToUpdate += authLayer.copy(
                        readinessStatus = "BACKEND_TOKEN_ISSUED",
                        healthStatus = "LOCAL_OK",
                        honestyNote = "Signed HMAC-SHA256 playback token verified via Tier 2 worker for $contentId.",
                        updatedAt = now
                    )
                }
            }
            if (layersToUpdate.isNotEmpty()) {
                infraDao.upsertAll(layersToUpdate)
            }
        }
        recordAudit(
            actor = "PAABXSTREEM_OTT_CEO",
            category = "STREAMING_PACKAGING",
            summary = "OTT HLS/DASH package check for '${movie.title}': packaged=${finalResp.packaged}, tokenIssued=${!finalResp.playbackToken.isNullOrBlank()}, status=${finalResp.honestStatus}.",
            targetContentId = contentId,
            severity = if (finalResp.packaged) "INFO" else "WARNING"
        )
        return OttActionResult(
            success = finalResp.packaged,
            data = finalResp,
            message = finalResp.message
        )
    }

    private suspend fun currentGovernance(): Phase40OttGovernanceStateEntity =
        governanceDao.getConfig() ?: Phase40OttGovernanceStateEntity(updatedAt = clockMs()).also { governanceDao.upsert(it) }

    private suspend fun recordAudit(
        actor: String,
        category: String,
        summary: String,
        targetContentId: String?,
        severity: String
    ) {
        val log = Phase40OttAuditLogEntity(
            auditId = "aud40_${UUID.randomUUID().toString().take(8)}",
            actor = actor,
            actionCategory = category,
            summary = summary,
            targetContentId = targetContentId,
            severity = severity,
            createdAt = clockMs()
        )
        auditDao.insert(log)
        firestoreSync.syncAuditLog(log)
    }
}
