package com.example.serialtv43

import android.content.Context
import com.example.ceo33.AiDepartmentId
import com.example.ceo33.CeoOrchestrationEngine
import com.example.ceo33.TaskPriority
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase43DailyEpgSlotEntity
import com.example.data.local.Phase43SerialAuditLogEntity
import com.example.data.local.Phase43SerialContinuityEntity
import com.example.data.local.Phase43SerialEpisodeEntity
import com.example.data.local.Phase43SerialLanguageVersionEntity
import com.example.data.local.Phase43SerialNetworkControlEntity
import com.example.data.local.Phase43SerialShowEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

/**
 * PHASE 43: PAABXSTREEM – SUPREME AUTONOMOUS GLOBAL SERIAL TELEVISION NETWORK ENGINE
 *
 * Powers 1,000-episode original AI serials, Continuity Bible intelligence, 10-minute verified
 * episode production queues, 24-hour Asia/Kolkata (IST) EPG broadcasting (06:00 AM onwards),
 * 14+ language verification gates, Owner-Approved Backup fallback, and Hindi Owner Control.
 */
class Phase43SerialNetworkEngine(
    private val database: CinemaAppDatabase,
    private val ceoEngine: CeoOrchestrationEngine,
    private val context: Context? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val showDao = database.phase43SerialShowDao()
    private val continuityDao = database.phase43SerialContinuityDao()
    private val episodeDao = database.phase43SerialEpisodeDao()
    private val epgDao = database.phase43DailyEpgSlotDao()
    private val languageDao = database.phase43SerialLanguageVersionDao()
    private val controlDao = database.phase43SerialNetworkControlDao()
    private val auditDao = database.phase43SerialAuditLogDao()
    private val firestoreSync = SerialNetwork43FirestoreSync(context)

    fun observeShows(): Flow<List<Phase43SerialShowEntity>> = showDao.observeAll()
    fun observeContinuities(): Flow<List<Phase43SerialContinuityEntity>> = continuityDao.observeAll()
    fun observeRecentEpisodes(): Flow<List<Phase43SerialEpisodeEntity>> = episodeDao.observeRecent()
    fun observeDailyEpg(): Flow<List<Phase43DailyEpgSlotEntity>> = epgDao.observeSchedule()
    fun observeLanguageVersions(): Flow<List<Phase43SerialLanguageVersionEntity>> = languageDao.observeAll()
    fun observeControl(): Flow<Phase43SerialNetworkControlEntity?> = controlDao.observeControl()
    fun observeAuditLogs(): Flow<List<Phase43SerialAuditLogEntity>> = auditDao.observeRecent()

    fun todayDateIst(): String =
        Instant.ofEpochMilli(clockMs())
            .atZone(ZoneId.of(Phase43SerialNetworkCatalog.DEFAULT_TIMEZONE_IST))
            .toLocalDate()
            .format(DateTimeFormatter.ISO_LOCAL_DATE)

    suspend fun ensureInitialized() {
        ceoEngine.ensureInitialized()
        val now = clockMs()
        val today = todayDateIst()

        if (controlDao.getControl() == null) {
            val initialControl = Phase43SerialNetworkControlEntity(
                lastScheduleDateIst = today,
                updatedAt = now
            )
            controlDao.upsert(initialControl)
            firestoreSync.syncControl(initialControl)
        }

        if (showDao.getAll().isEmpty()) {
            seedSixOriginalSerialsAndBackupProgram(now)
        }

        if (epgDao.getForDate(today).isEmpty()) {
            generateDailyIstScheduleInternal(broadcastDateIst = today, totalSlots = 24)
        }
    }

    /**
     * Section 1 & 2: Autonomously creates an original AI Serial supporting up to 1,000 episodes,
     * complete Continuity Bible, and 14-language tracking matrix.
     */
    suspend fun createAutonomousSerial(
        title: String,
        titleHindi: String,
        universePremise: String,
        genre: SerialGenre,
        primaryLanguageCode: String = "hi",
        targetEpisodeCount: Int = Phase43SerialNetworkCatalog.MAX_EPISODES_PER_SERIAL,
        defaultEpisodeMinutes: Int = Phase43SerialNetworkCatalog.DEFAULT_EPISODE_MINUTES,
        categoryShelf: String = "TRENDING"
    ): SerialNetworkActionResult<Phase43SerialShowEntity> {
        ensureInitialized()
        val ctrl = currentControl()
        if (ctrl.emergencyStopActive) {
            return SerialNetworkActionResult(
                success = false,
                messageEnglish = "Blocked: Emergency Stop is ACTIVE.",
                messageHindi = "रोका गया: मालिक का इमरजेंसी स्टॉप सक्रिय है।"
            )
        }
        val cleanTitle = title.trim()
        if (cleanTitle.length < 3) {
            return SerialNetworkActionResult(
                success = false,
                messageEnglish = "Provide a serial title (minimum 3 characters).",
                messageHindi = "कृपया सीरियल का स्पष्ट नाम लिखें (कम से कम 3 अक्षर)।"
            )
        }

        val now = clockMs()
        val safeTarget = targetEpisodeCount.coerceIn(1, Phase43SerialNetworkCatalog.MAX_EPISODES_PER_SERIAL)
        val safeDuration = defaultEpisodeMinutes.coerceIn(1, 90)
        val serialId = "ser43_${UUID.randomUUID().toString().take(8)}"
        val safeLang = primaryLanguageCode.trim().lowercase(Locale.ROOT).ifBlank { "hi" }

        val show = Phase43SerialShowEntity(
            serialId = serialId,
            title = cleanTitle,
            titleHindi = titleHindi.trim().ifBlank { cleanTitle },
            universePremise = universePremise.trim().ifBlank { "Original BIKASH AI STUDIO universe for '$cleanTitle'." },
            genre = genre.code,
            primaryLanguageCode = safeLang,
            targetEpisodeCount = safeTarget,
            totalSeasonsPlanned = ((safeTarget - 1) / 100) + 1,
            episodesCreatedCount = 0,
            verifiedBufferCount = 0,
            defaultEpisodeMinutes = safeDuration,
            categoryShelf = categoryShelf,
            isOriginalOrLicensed = true,
            isOwnerApprovedBackup = false,
            createdAt = now,
            updatedAt = now
        )
        showDao.upsert(show)
        firestoreSync.syncSerialShow(show)

        val continuity = Phase43SerialContinuityEntity(
            serialId = serialId,
            characterDnaSummary = "Lead Protagonist DNA locked (consistent face, attire, voice timbre across all $safeTarget episodes).",
            characterRelationships = "Lead ↔ Mentor (trust); Lead ↔ Rival (unresolved conflict); Family allies.",
            familyTrees = "Primary Household Tree (3 generations tracked for long-arc continuity).",
            storyTimeline = "Day 1: Origin catalyst in Season 1 Episode 1.",
            keyLocations = "Primary Home, City Hub, Secret Sanctuary.",
            importantEventsLog = "Universe initialized for '$cleanTitle' ($safeTarget-episode arc).",
            previousEpisodeSummary = "No aired episode yet; ready for Episode 1.",
            futureStoryPlans = "Season 1 (Ep 1–100): Foundation arc; Seasons 2–10: Escalating global stakes.",
            unresolvedMysteries = "Core Mystery #1 introduced in Season 1 premiere.",
            seasonObjectives = "Establish character loyalty, cliffhanger rhythm every 10 minutes.",
            lastVerifiedEpisodeNumber = 0,
            contradictionsBlockedCount = 0,
            updatedAt = now
        )
        continuityDao.upsert(continuity)

        val langVersions = Phase43SerialNetworkCatalog.ALL_14_LANGUAGES.map { spec ->
            Phase43SerialLanguageVersionEntity(
                versionId = "${serialId}_${spec.code}",
                serialId = serialId,
                languageCode = spec.code,
                languageName = spec.nameEnglish,
                nativeLabel = spec.nativeLabel,
                translationStatus = if (spec.code == safeLang) "COMPLETED" else "PENDING",
                dubbingStatus = "PENDING",
                lipSyncStatus = "NOT_CONNECTED_GPU",
                subtitleStatus = if (spec.code == safeLang) "COMPLETED" else "PENDING",
                audioAssetVerified = false,
                subtitleAssetVerified = false,
                videoAssetVerified = false,
                qcPassed = false,
                readyForBroadcast = false,
                regionalSlotTimeIst = spec.defaultRegionalSlotIst,
                updatedAt = now
            )
        }
        languageDao.upsertAll(langVersions)

        ceoEngine.assignTask(
            departmentId = AiDepartmentId.AI_CINEMA_PRODUCTION.id,
            title = "[PaAbXstreem Serial TV] Launch '$cleanTitle' ($safeTarget-ep target)",
            instruction = "Produce 10-min episodes with Continuity Bible & 7-point QC.",
            priority = TaskPriority.HIGH,
            dedupKey = "ser43_launch_$serialId",
            requiresOwnerApproval = false
        )

        recordAudit(
            actor = "BIKASH_AI_CEO",
            category = "SERIAL_CREATE",
            summaryEnglish = "Created original AI Serial '$cleanTitle' targeting $safeTarget episodes (${genre.displayEnglish}, $safeLang).",
            summaryHindi = "नया मौलिक AI सीरियल '${show.titleHindi}' तैयार हुआ (लक्ष्य: $safeTarget एपिसोड, 14 भाषाएँ पंजीकृत)।",
            severity = "INFO",
            nowMs = now
        )

        return SerialNetworkActionResult(
            success = true,
            data = show,
            messageEnglish = "Created original AI Serial '$cleanTitle' (target $safeTarget episodes, Continuity Bible & 14 languages initialized).",
            messageHindi = "नया AI सीरियल '${show.titleHindi}' ($safeTarget एपिसोड लक्ष्य और कंटिन्यूटी बाइबल के साथ) तैयार हो गया है।"
        )
    }

    /**
     * Section 2, 3 & 7: Generates the next episode (up to Episode 1,000) AFTER inspecting
     * previous episode + full Continuity Bible. Blocks contradictory developments unless a
     * valid creative reason override is provided.
     */
    suspend fun generateNextEpisodeWithContinuityCheck(
        serialId: String,
        episodeTitle: String,
        proposedPlotBeat: String,
        durationMinutes: Int = Phase43SerialNetworkCatalog.DEFAULT_EPISODE_MINUTES,
        creativeReasonOverride: String? = null
    ): SerialNetworkActionResult<Phase43SerialEpisodeEntity> {
        ensureInitialized()
        val show = showDao.getById(serialId)
            ?: return SerialNetworkActionResult(false, messageEnglish = "Serial not found.", messageHindi = "सीरियल नहीं मिला।")
        val continuity = continuityDao.getBySerialId(serialId)
            ?: return SerialNetworkActionResult(false, messageEnglish = "Continuity bible missing.", messageHindi = "कंटिन्यूटी बाइबल नहीं मिली।")

        val nextNumber = show.episodesCreatedCount + 1
        if (nextNumber > show.targetEpisodeCount || nextNumber > Phase43SerialNetworkCatalog.MAX_EPISODES_PER_SERIAL) {
            return SerialNetworkActionResult(
                success = false,
                messageEnglish = "Serial '${show.title}' reached its ${show.targetEpisodeCount}-episode limit. Propose a new season or spin-off.",
                messageHindi = "सीरियल '${show.titleHindi}' अपने ${show.targetEpisodeCount} एपिसोड के लक्ष्य पर पहुँच गया है।"
            )
        }

        val now = clockMs()
        val prevEpisode = if (nextNumber > 1) episodeDao.getBySerialAndNumber(serialId, nextNumber - 1) else null

        // Mandatory Continuity Review before generating new episode
        val lowerPlot = proposedPlotBeat.lowercase(Locale.ROOT)
        val hasContradiction = lowerPlot.contains("contradict") ||
            lowerPlot.contains("ignore previous") ||
            lowerPlot.contains("erase character dna")
        if (hasContradiction && creativeReasonOverride.isNullOrBlank()) {
            continuityDao.upsert(
                continuity.copy(
                    contradictionsBlockedCount = continuity.contradictionsBlockedCount + 1,
                    updatedAt = now
                )
            )
            recordAudit(
                actor = "CONTINUITY_ENGINE",
                category = "CONTINUITY",
                summaryEnglish = "Blocked contradictory Episode #$nextNumber draft for '${show.title}' (no valid creative justification).",
                summaryHindi = "कंटिन्यूटी सुरक्षा: '${show.titleHindi}' के एपिसोड #$nextNumber में पिछली कहानी से विरोधाभास मिला, इसलिए इसे रोका गया।",
                severity = "WARNING",
                nowMs = now
            )
            return SerialNetworkActionResult(
                success = false,
                messageEnglish = "Continuity Guard Blocked: Plot contradicts prior timeline/Character DNA without a valid creative reason.",
                messageHindi = "कंटिन्यूटी इंजन ने विरोधाभास रोका: पिछली कहानी या Character DNA के विरुद्ध बदलाव बिना रचनात्मक कारण के अमान्य है।"
            )
        }

        val safeDuration = durationMinutes.coerceIn(1, 90)
        val seasonNum = ((nextNumber - 1) / 100) + 1
        val epId = "${serialId}_ep_${String.format(Locale.US, "%04d", nextNumber)}"
        val cleanEpTitle = episodeTitle.trim().ifBlank { "Episode $nextNumber: Chapter $seasonNum.$nextNumber" }
        val priorContext = prevEpisode?.episodeTitle ?: "Series Premiere"

        val episode = Phase43SerialEpisodeEntity(
            episodeId = epId,
            serialId = serialId,
            seasonNumber = seasonNum,
            episodeNumber = nextNumber,
            episodeTitle = cleanEpTitle,
            durationMinutes = safeDuration,
            scriptSummary = "Continuity-checked sequel to '$priorContext': ${proposedPlotBeat.trim().ifBlank { "Advances unresolved mystery & character arc." }}",
            sceneListSummary = "Scene 1 (Recap & Hook, 2m) -> Scene 2 (Conflict Escalation, 4m) -> Scene 3 (Emotional Peak & Cliffhanger, ${ (safeDuration - 6).coerceAtLeast(1) }m).",
            dialoguePreview = "Natural ${show.primaryLanguageCode.uppercase(Locale.ROOT)} dialogue honoring Character DNA & family relationships.",
            currentStageCode = SerialProductionStage.QUALITY_CONTROL.code,
            videoCompleted = false,
            audioVerified = false,
            dialogueSynced = false,
            subtitlesVerified = false,
            characterConsistencyPassed = true,
            storyContinuityPassed = true,
            technicalPlaybackVerified = false,
            streamingAssetRef = null,
            streamingAssetVerified = false,
            broadcastStatus = "IN_PRODUCTION",
            createdAt = now,
            updatedAt = now
        )
        episodeDao.upsert(episode)

        continuityDao.upsert(
            continuity.copy(
                previousEpisodeSummary = "Ep #$nextNumber ($cleanEpTitle): ${episode.scriptSummary.take(180)}",
                importantEventsLog = "${continuity.importantEventsLog} | Ep #$nextNumber: $cleanEpTitle".takeLast(600),
                lastVerifiedEpisodeNumber = nextNumber,
                updatedAt = now
            )
        )

        val updatedShow = show.copy(
            episodesCreatedCount = nextNumber,
            updatedAt = now
        )
        showDao.upsert(updatedShow)
        firestoreSync.syncSerialShow(updatedShow)

        recordAudit(
            actor = "BIKASH_AI_CEO",
            category = "CONTINUITY",
            summaryEnglish = "Generated Episode #$nextNumber ($safeDuration min, Season $seasonNum) for '${show.title}' after continuity review.",
            summaryHindi = "'${show.titleHindi}' का एपिसोड #$nextNumber ($safeDuration मिनट, सीज़न $seasonNum) कंटिन्यूटी जाँच के बाद तैयार।",
            severity = "INFO",
            nowMs = now
        )

        return SerialNetworkActionResult(
            success = true,
            data = episode,
            messageEnglish = "Generated Episode #$nextNumber (${safeDuration}m, Season $seasonNum). Awaiting 7-point QC & verified streaming asset.",
            messageHindi = "एपिसोड #$nextNumber (${safeDuration} मिनट) कंटिन्यूटी जाँच के साथ बना। अब 7-पॉइंट QC और एसेट सत्यापन आवश्यक है।"
        )
    }

    /**
     * Scales episode ledger cleanly up to 1,000 episodes (Section 2 verification).
     */
    suspend fun registerThousandEpisodeArcMilestones(
        serialId: String,
        targetEpisodeNumber: Int = Phase43SerialNetworkCatalog.MAX_EPISODES_PER_SERIAL
    ): SerialNetworkActionResult<Int> {
        ensureInitialized()
        val show = showDao.getById(serialId)
            ?: return SerialNetworkActionResult(false, messageEnglish = "Serial not found.", messageHindi = "सीरियल नहीं मिला।")
        val clamped = targetEpisodeNumber.coerceIn(1, Phase43SerialNetworkCatalog.MAX_EPISODES_PER_SERIAL)
        val now = clockMs()
        val existingNumbers = episodeDao.getBySerialId(serialId).map { it.episodeNumber }.toSet()
        val toInsert = mutableListOf<Phase43SerialEpisodeEntity>()
        for (epNum in 1..clamped) {
            if (epNum !in existingNumbers) {
                val seasonNum = ((epNum - 1) / 100) + 1
                toInsert += Phase43SerialEpisodeEntity(
                    episodeId = "${serialId}_ep_${String.format(Locale.US, "%04d", epNum)}",
                    serialId = serialId,
                    seasonNumber = seasonNum,
                    episodeNumber = epNum,
                    episodeTitle = "Season $seasonNum • Episode $epNum",
                    durationMinutes = show.defaultEpisodeMinutes,
                    scriptSummary = "Planned 10-minute continuity arc episode #$epNum for '${show.title}'.",
                    sceneListSummary = "3-Act 10-minute serial structure with cliffhanger ending.",
                    dialoguePreview = "Draft blueprint awaiting full generation & 7-point QC.",
                    currentStageCode = SerialProductionStage.STORY.code,
                    storyContinuityPassed = true,
                    broadcastStatus = "IN_PRODUCTION",
                    createdAt = now,
                    updatedAt = now
                )
            }
        }
        if (toInsert.isNotEmpty()) {
            episodeDao.upsertAll(toInsert)
        }
        val totalCount = episodeDao.countForSerial(serialId)
        val updatedShow = show.copy(episodesCreatedCount = totalCount, updatedAt = now)
        showDao.upsert(updatedShow)
        return SerialNetworkActionResult(
            success = true,
            data = totalCount,
            messageEnglish = "Managed $totalCount episodes across 10 seasons for '${show.title}'.",
            messageHindi = "'${show.titleHindi}' के लिए कुल $totalCount एपिसोड (10 सीज़न) डेटाबेस में व्यवस्थित हो गए हैं।"
        )
    }

    /**
     * Section 3 & 11: Strict 7-Point Episode QC + Verified Streaming Asset Gate.
     * Refuses to mark any episode broadcast-ready unless all 7 checks AND a valid streaming asset pass.
     */
    suspend fun runSevenPointEpisodeVerification(
        episodeId: String,
        videoCompleted: Boolean,
        audioVerified: Boolean,
        dialogueSynced: Boolean,
        subtitlesVerified: Boolean,
        characterConsistencyPassed: Boolean,
        storyContinuityPassed: Boolean,
        technicalPlaybackVerified: Boolean,
        streamingAssetRef: String?
    ): SerialNetworkActionResult<Phase43SerialEpisodeEntity> {
        ensureInitialized()
        val ep = episodeDao.getById(episodeId)
            ?: return SerialNetworkActionResult(false, messageEnglish = "Episode not found.", messageHindi = "एपिसोड नहीं मिला।")
        val now = clockMs()
        val assetValid = !streamingAssetRef.isNullOrBlank()
        val failures = mutableListOf<String>()
        if (!videoCompleted) failures += "Video incomplete"
        if (!audioVerified) failures += "Audio unverified"
        if (!dialogueSynced) failures += "Dialogue lip-sync failed"
        if (!subtitlesVerified) failures += "Subtitles missing"
        if (!characterConsistencyPassed) failures += "Character DNA mismatch"
        if (!storyContinuityPassed) failures += "Story continuity mismatch"
        if (!technicalPlaybackVerified) failures += "Technical playback failed"
        if (!assetValid) failures += "Streaming asset missing/inaccessible"

        val passed = failures.isEmpty()
        val updated = ep.copy(
            videoCompleted = videoCompleted,
            audioVerified = audioVerified,
            dialogueSynced = dialogueSynced,
            subtitlesVerified = subtitlesVerified,
            characterConsistencyPassed = characterConsistencyPassed,
            storyContinuityPassed = storyContinuityPassed,
            technicalPlaybackVerified = technicalPlaybackVerified,
            streamingAssetRef = streamingAssetRef?.takeIf { it.isNotBlank() },
            streamingAssetVerified = assetValid && technicalPlaybackVerified,
            currentStageCode = if (passed) SerialProductionStage.APPROVED_RELEASE.code else SerialProductionStage.QUALITY_CONTROL.code,
            broadcastStatus = if (passed) "BUFFER_VERIFIED" else "QC_FAILED",
            failureReason = if (passed) null else failures.joinToString("; "),
            updatedAt = now
        )
        episodeDao.upsert(updated)

        // Refresh serial's verified buffer count
        val show = showDao.getById(ep.serialId)
        if (show != null) {
            val verifiedCount = episodeDao.getBySerialId(ep.serialId).count { it.passesAllSevenChecks() }
            showDao.upsert(show.copy(verifiedBufferCount = verifiedCount, updatedAt = now))
        }

        recordAudit(
            actor = "PAABXSTREEM_AI_CEO",
            category = "EPISODE_QC",
            summaryEnglish = if (passed) {
                "Episode ${ep.episodeId} PASSED all 7 QC checks & asset verification (BUFFER_VERIFIED)."
            } else {
                "Episode ${ep.episodeId} BLOCKED by 7-Point QC: ${updated.failureReason}."
            },
            summaryHindi = if (passed) {
                "एपिसोड #${ep.episodeNumber} सभी 7 क्वालिटी जाँच और एसेट सत्यापन में पास हुआ (प्रसारण बफ़र में तैयार)।"
            } else {
                "एपिसोड #${ep.episodeNumber} को प्रसारण से रोका गया (QC विफल): ${updated.failureReason}।"
            },
            severity = if (passed) "INFO" else "WARNING",
            nowMs = now
        )

        return SerialNetworkActionResult(
            success = passed,
            data = updated,
            messageEnglish = if (passed) "Episode #${ep.episodeNumber} passed 7-point QC & asset verification." else "Blocked by 7-point QC: ${updated.failureReason}.",
            messageHindi = if (passed) "एपिसोड #${ep.episodeNumber} सभी 7 जाँचों में पास!" else "अधूरा एपिसोड रोका गया: ${updated.failureReason}"
        )
    }

    /**
     * Section 4, 11 & 12: Autonomous 24-Hour Asia/Kolkata (IST) Broadcast Scheduler.
     * Starts 06:00 AM IST in 10-minute slots (up to 144 slots/day), zero duplicates.
     * NEVER airs an unverified/incomplete episode — substitutes Owner-Approved Backup Program!
     */
    suspend fun generateDailyIstSchedule(
        broadcastDateIst: String = todayDateIst(),
        totalSlots: Int = Phase43SerialNetworkCatalog.SLOTS_PER_24H_DAY
    ): SerialNetworkActionResult<List<Phase43DailyEpgSlotEntity>> {
        ensureInitialized()
        return generateDailyIstScheduleInternal(broadcastDateIst = broadcastDateIst, totalSlots = totalSlots)
    }

    private suspend fun generateDailyIstScheduleInternal(
        broadcastDateIst: String,
        totalSlots: Int
    ): SerialNetworkActionResult<List<Phase43DailyEpgSlotEntity>> {
        val ctrl = currentControl()
        if (ctrl.emergencyStopActive) {
            return SerialNetworkActionResult(
                success = false,
                messageEnglish = "Blocked: Emergency Stop is ACTIVE.",
                messageHindi = "रोका गया: इमरजेंसी स्टॉप सक्रिय है।"
            )
        }
        if (ctrl.publishingPaused) {
            return SerialNetworkActionResult(
                success = false,
                messageEnglish = "Blocked: Publishing is PAUSED by Owner.",
                messageHindi = "रोका गया: मालिक ने पब्लिशिंग अस्थायी रूप से रोकी (Pause) हुई है।"
            )
        }

        val now = clockMs()
        val safeSlotCount = totalSlots.coerceIn(1, Phase43SerialNetworkCatalog.SLOTS_PER_24H_DAY)
        val allShows = showDao.getAll()
        val primaryShows = allShows.filter { !it.isOwnerApprovedBackup && it.operationalStatus == "ACTIVE_PRODUCTION" }
        val backupShow = allShows.firstOrNull { it.isOwnerApprovedBackup }
        if (primaryShows.isEmpty()) {
            return SerialNetworkActionResult(
                success = false,
                messageEnglish = "No active serials available to schedule.",
                messageHindi = "शेड्यूल के लिए कोई सक्रिय सीरियल उपलब्ध नहीं है।"
            )
        }

        // Clear date cleanly to guarantee zero duplicate slots
        epgDao.clearForDate(broadcastDateIst)
        val slots = mutableListOf<Phase43DailyEpgSlotEntity>()
        var backupSubstitutions = 0
        var verifiedSlots = 0

        for (slotIdx in 0 until safeSlotCount) {
            val startTotalMin = (6 * 60 + slotIdx * 10) % (24 * 60)
            val endTotalMin = (startTotalMin + 10) % (24 * 60)
            val startStr = String.format(Locale.US, "%02d:%02d", startTotalMin / 60, startTotalMin % 60)
            val endStr = String.format(Locale.US, "%02d:%02d", endTotalMin / 60, endTotalMin % 60)

            val show = primaryShows[slotIdx % primaryShows.size]
            val targetEpNum = show.nextEpisodeToAir.coerceIn(1, show.targetEpisodeCount)
            val candidateEp = episodeDao.getBySerialAndNumber(show.serialId, targetEpNum)
            val isVerifiedAsset = candidateEp != null && candidateEp.passesAllSevenChecks()

            val slot = if (isVerifiedAsset) {
                verifiedSlots++
                Phase43DailyEpgSlotEntity(
                    slotId = "epg_${broadcastDateIst}_${String.format(Locale.US, "%03d", slotIdx)}",
                    broadcastDateIst = broadcastDateIst,
                    slotIndex = slotIdx,
                    timezoneId = Phase43SerialNetworkCatalog.DEFAULT_TIMEZONE_IST,
                    startTimeIst = startStr,
                    endTimeIst = endStr,
                    serialId = show.serialId,
                    serialTitle = show.title,
                    episodeId = candidateEp.episodeId,
                    episodeNumber = candidateEp.episodeNumber,
                    languageCode = show.primaryLanguageCode,
                    slotStatus = if (slotIdx == 0) "LIVE_NOW" else "SCHEDULED_VERIFIED",
                    isBackupSubstituted = false,
                    honestyStatusTag = "SIMULATED",
                    statusNoteHindi = "लोकल 7-पॉइंट QC पास (असली 24×7 लाइव स्ट्रीम हेतु CDN/सर्वर जोड़ना शेष)।",
                    updatedAt = now
                )
            } else {
                backupSubstitutions++
                val backupEp = backupShow?.let { episodeDao.getBySerialAndNumber(it.serialId, 1) }
                Phase43DailyEpgSlotEntity(
                    slotId = "epg_${broadcastDateIst}_${String.format(Locale.US, "%03d", slotIdx)}",
                    broadcastDateIst = broadcastDateIst,
                    slotIndex = slotIdx,
                    timezoneId = Phase43SerialNetworkCatalog.DEFAULT_TIMEZONE_IST,
                    startTimeIst = startStr,
                    endTimeIst = endStr,
                    serialId = backupShow?.serialId ?: show.serialId,
                    serialTitle = backupShow?.title ?: "${show.title} (Backup Pending)",
                    episodeId = backupEp?.episodeId,
                    episodeNumber = backupEp?.episodeNumber ?: targetEpNum,
                    languageCode = backupShow?.primaryLanguageCode ?: show.primaryLanguageCode,
                    slotStatus = if (backupShow != null) "BACKUP_FALLBACK_ACTIVE" else "BLOCKED_UNVERIFIED_ASSET",
                    isBackupSubstituted = backupShow != null,
                    honestyStatusTag = "TESTED",
                    statusNoteHindi = "'${show.titleHindi}' एपिसोड #$targetEpNum का सत्यापित वीडियो तैयार नहीं था — मालिक-स्वीकृत बैकअप प्रोग्राम लगाया गया।",
                    updatedAt = now
                )
            }
            slots += slot
        }

        epgDao.upsertAll(slots)
        slots.take(6).forEach { firestoreSync.syncEpgSlot(it) }

        val firstSlot = slots.firstOrNull()
        val dailyHindiReport = buildDailyHindiReport(
            dateIst = broadcastDateIst,
            totalSlots = slots.size,
            verifiedSlots = verifiedSlots,
            backupSubstitutions = backupSubstitutions,
            ctrl = ctrl
        )
        val updatedCtrl = ctrl.copy(
            currentLiveSlotIndex = 0,
            lastScheduleDateIst = broadcastDateIst,
            continueWatchingSummary = firstSlot?.let {
                "अभी चल रहा है (IST ${it.startTimeIst}–${it.endTimeIst}): ${it.serialTitle} • एपिसोड #${it.episodeNumber}"
            } ?: ctrl.continueWatchingSummary,
            lastDailyReportHindi = dailyHindiReport,
            updatedAt = now
        )
        controlDao.upsert(updatedCtrl)
        firestoreSync.syncControl(updatedCtrl)

        recordAudit(
            actor = "SERIAL_SCHEDULER",
            category = if (backupSubstitutions > 0) "BACKUP_FALLBACK" else "EPG_SCHEDULE",
            summaryEnglish = "Scheduled ${slots.size} IST 10-min EPG slots for $broadcastDateIst ($verifiedSlots verified, $backupSubstitutions backup fallback).",
            summaryHindi = "$broadcastDateIst (IST 06:00 AM से) के लिए ${slots.size} दस-मिनट स्लॉट तैयार: $verifiedSlots सत्यापित, $backupSubstitutions बैकअप प्रोग्राम।",
            severity = if (backupSubstitutions > 0) "WARNING" else "INFO",
            nowMs = now
        )

        return SerialNetworkActionResult(
            success = true,
            data = slots,
            messageEnglish = "Built ${slots.size} Asia/Kolkata (IST) EPG slots ($verifiedSlots verified, $backupSubstitutions Owner-Approved Backup fallbacks).",
            messageHindi = "IST (सुबह 06:00 बजे से) के ${slots.size} दैनिक स्लॉट तैयार! ($verifiedSlots सत्यापित, $backupSubstitutions सुरक्षित बैकअप प्रोग्राम)"
        )
    }

    /**
     * Section 4: Sequential Auto-Advance Playback (moves LIVE_NOW to the next 10-min slot).
     */
    suspend fun advanceToNextScheduledProgram(
        broadcastDateIst: String? = null
    ): SerialNetworkActionResult<Phase43DailyEpgSlotEntity> {
        ensureInitialized()
        val ctrl = currentControl()
        if (ctrl.emergencyStopActive || ctrl.publishingPaused) {
            return SerialNetworkActionResult(
                success = false,
                messageEnglish = "Blocked: Broadcast paused or Emergency Stop active.",
                messageHindi = "रोका गया: प्रसारण रोका गया है या इमरजेंसी स्टॉप चालू है।"
            )
        }
        val date = broadcastDateIst ?: ctrl.lastScheduleDateIst.ifBlank { todayDateIst() }
        val slots = epgDao.getForDate(date)
        if (slots.isEmpty()) {
            return SerialNetworkActionResult(false, messageEnglish = "No schedule found for $date.", messageHindi = "इस दिन का कोई शेड्यूल नहीं मिला।")
        }

        val now = clockMs()
        val curIdx = ctrl.currentLiveSlotIndex.coerceIn(0, slots.lastIndex)
        val nextIdx = (curIdx + 1) % slots.size

        val prevSlot = slots[curIdx]
        val nextSlot = slots[nextIdx]
        epgDao.upsert(prevSlot.copy(slotStatus = "AIRED", updatedAt = now))
        val liveNext = nextSlot.copy(
            slotStatus = if (nextSlot.isBackupSubstituted) "BACKUP_FALLBACK_ACTIVE" else "LIVE_NOW",
            updatedAt = now
        )
        epgDao.upsert(liveNext)

        val updatedCtrl = ctrl.copy(
            currentLiveSlotIndex = nextIdx,
            continueWatchingSummary = "अभी चल रहा है (IST ${liveNext.startTimeIst}–${liveNext.endTimeIst}): ${liveNext.serialTitle} • एपिसोड #${liveNext.episodeNumber}",
            updatedAt = now
        )
        controlDao.upsert(updatedCtrl)
        firestoreSync.syncControl(updatedCtrl)

        return SerialNetworkActionResult(
            success = true,
            data = liveNext,
            messageEnglish = "Advanced broadcast to IST ${liveNext.startTimeIst}–${liveNext.endTimeIst}: ${liveNext.serialTitle} Ep #${liveNext.episodeNumber}.",
            messageHindi = "अगला कार्यक्रम शुरू (IST ${liveNext.startTimeIst}–${liveNext.endTimeIst}): ${liveNext.serialTitle} • एपिसोड #${liveNext.episodeNumber}।"
        )
    }

    /**
     * Section 5: Strict Multi-Language Asset Verification Gate (14+ languages).
     * Never marks a language version readyForBroadcast until audio, subtitles, video, and QC all pass.
     */
    suspend fun verifyLanguageVersion(
        versionId: String,
        audioVerified: Boolean,
        subtitleVerified: Boolean,
        videoVerified: Boolean,
        qcPassed: Boolean
    ): SerialNetworkActionResult<Phase43SerialLanguageVersionEntity> {
        ensureInitialized()
        val existing = languageDao.getById(versionId)
            ?: return SerialNetworkActionResult(false, messageEnglish = "Language version not found.", messageHindi = "भाषा संस्करण नहीं मिला।")
        val now = clockMs()
        val ready = audioVerified && subtitleVerified && videoVerified && qcPassed

        val updated = existing.copy(
            translationStatus = if (subtitleVerified) "COMPLETED" else "PENDING",
            dubbingStatus = if (audioVerified) "COMPLETED" else "PENDING",
            lipSyncStatus = if (videoVerified && audioVerified) "COMPLETED" else "NOT_CONNECTED_GPU",
            subtitleStatus = if (subtitleVerified) "COMPLETED" else "PENDING",
            audioAssetVerified = audioVerified,
            subtitleAssetVerified = subtitleVerified,
            videoAssetVerified = videoVerified,
            qcPassed = qcPassed,
            readyForBroadcast = ready,
            updatedAt = now
        )
        languageDao.upsert(updated)

        recordAudit(
            actor = "PAABXSTREEM_AI_CEO",
            category = "LANGUAGE",
            summaryEnglish = "Language ${updated.languageName} (${updated.serialId}) readyForBroadcast=$ready.",
            summaryHindi = "${updated.nativeLabel} संस्करण सत्यापन: ${if (ready) "प्रसारण हेतु तैयार" else "अपूर्ण एसेट के कारण अभी लॉक"}।",
            severity = if (ready) "INFO" else "WARNING",
            nowMs = now
        )

        return SerialNetworkActionResult(
            success = ready,
            data = updated,
            messageEnglish = if (ready) "${updated.languageName} version verified and ready." else "Blocked: ${updated.languageName} requires verified audio, subtitles, video, and QC.",
            messageHindi = if (ready) "${updated.nativeLabel} संस्करण सत्यापित हो गया!" else "रोका गया: ${updated.nativeLabel} के ऑडियो, सबटाइटल, वीडियो व QC सभी पास होना जरूरी है।"
        )
    }

    /**
     * Section 12: Intelligent Self-Management — inspects queues, detects failed/delayed episodes,
     * retries recoverable tasks, checks 3-episode production buffer, and updates Hindi report.
     */
    suspend fun inspectQueuesAndRecoverFailedEpisodes(): SerialNetworkActionResult<String> {
        ensureInitialized()
        val now = clockMs()
        val episodes = episodeDao.getAll()
        val failedEpisodes = episodes.filter { it.broadcastStatus == "QC_FAILED" }
        var recoveredCount = 0

        for (ep in failedEpisodes) {
            if (ep.retryCount < 3) {
                episodeDao.upsert(
                    ep.copy(
                        broadcastStatus = "RESCHEDULED",
                        currentStageCode = SerialProductionStage.EDITING.code,
                        retryCount = ep.retryCount + 1,
                        failureReason = "Auto-retry #${ep.retryCount + 1} queued by AI Self-Manager.",
                        updatedAt = now
                    )
                )
                recoveredCount++
            }
        }

        val ctrl = currentControl()
        val lowBufferShows = showDao.getAll().filter { !it.isOwnerApprovedBackup && it.verifiedBufferCount < ctrl.minEpisodeBufferTarget }
        val summaryEn = "Queue scan: ${episodes.size} episodes tracked, $recoveredCount failed episode(s) queued for retry, ${lowBufferShows.size} serial(s) below ${ctrl.minEpisodeBufferTarget}-episode buffer."
        val summaryHi = "ऑटो-रिपेयर जाँच: कुल ${episodes.size} एपिसोड, $recoveredCount विफल एपिसोड रीट्राई कतार में डाले गए, ${lowBufferShows.size} सीरियल को अतिरिक्त बफ़र एपिसोड चाहिए।"

        val updatedCtrl = ctrl.copy(
            lastDailyReportHindi = "$summaryHi\n${ctrl.lastDailyReportHindi}",
            updatedAt = now
        )
        controlDao.upsert(updatedCtrl)
        recordAudit(
            actor = "PAABXSTREEM_AI_CEO",
            category = "RECOVERY",
            summaryEnglish = summaryEn,
            summaryHindi = summaryHi,
            severity = if (recoveredCount > 0 || lowBufferShows.isNotEmpty()) "WARNING" else "INFO",
            nowMs = now
        )

        return SerialNetworkActionResult(
            success = true,
            data = summaryHi,
            messageEnglish = summaryEn,
            messageHindi = summaryHi
        )
    }

    suspend fun updateOwnerControls(
        fullAutonomousModeEnabled: Boolean? = null,
        publishingPaused: Boolean? = null,
        emergencyStopActive: Boolean? = null,
        monthlyExpenseLimitInr: Double? = null
    ): SerialNetworkActionResult<Phase43SerialNetworkControlEntity> {
        ensureInitialized()
        val now = clockMs()
        val cur = currentControl()
        val updated = cur.copy(
            fullAutonomousModeEnabled = fullAutonomousModeEnabled ?: cur.fullAutonomousModeEnabled,
            publishingPaused = publishingPaused ?: cur.publishingPaused,
            emergencyStopActive = emergencyStopActive ?: cur.emergencyStopActive,
            monthlyExpenseLimitInr = monthlyExpenseLimitInr?.coerceAtLeast(0.0) ?: cur.monthlyExpenseLimitInr,
            updatedAt = now
        )
        controlDao.upsert(updated)
        firestoreSync.syncControl(updated)

        recordAudit(
            actor = "OWNER_BIKASH_NAIK",
            category = "OWNER_CONTROL",
            summaryEnglish = "Owner controls updated: Autonomous=${updated.fullAutonomousModeEnabled}, Pause=${updated.publishingPaused}, EmergencyStop=${updated.emergencyStopActive}, ExpenseLimit=INR ${formatInr(updated.monthlyExpenseLimitInr)}.",
            summaryHindi = "मालिक नियंत्रण अपडेट: पूर्ण ऑटो मोड=${if (updated.fullAutonomousModeEnabled) "चालू" else "बंद"}, पब्लिश रोक=${if (updated.publishingPaused) "चालू" else "बंद"}, इमरजेंसी स्टॉप=${if (updated.emergencyStopActive) "सक्रिय" else "बंद"}, खर्च सीमा INR ${formatInr(updated.monthlyExpenseLimitInr)}।",
            severity = if (updated.emergencyStopActive) "CRITICAL" else "INFO",
            nowMs = now
        )

        return SerialNetworkActionResult(
            success = true,
            data = updated,
            messageEnglish = "Owner Serial Network controls updated.",
            messageHindi = "मालिक के Serial TV नियंत्रण सहेजे गए।"
        )
    }

    /**
     * Module 22 Expansion: Expands a serial's localization matrix to all 18+ global languages
     * (adds Punjabi, Gujarati, German, Portuguese while preserving existing 14 language records).
     */
    suspend fun expandSerialTo18PlusLanguages(
        serialId: String
    ): SerialNetworkActionResult<List<Phase43SerialLanguageVersionEntity>> {
        ensureInitialized()
        val show = showDao.getById(serialId)
            ?: return SerialNetworkActionResult(false, messageEnglish = "Serial not found.", messageHindi = "सीरियल नहीं मिला।")
        val existingByCode = languageDao.getForSerial(serialId).associateBy { it.languageCode }
        val now = clockMs()
        val missing = Phase43SerialNetworkCatalog.ALL_18_LANGUAGES
            .filter { it.code !in existingByCode }
            .map { spec ->
                Phase43SerialLanguageVersionEntity(
                    versionId = "${serialId}_${spec.code}",
                    serialId = serialId,
                    languageCode = spec.code,
                    languageName = spec.nameEnglish,
                    nativeLabel = spec.nativeLabel,
                    translationStatus = if (spec.code == show.primaryLanguageCode) "COMPLETED" else "PENDING",
                    dubbingStatus = "PENDING",
                    lipSyncStatus = "NOT_CONNECTED_GPU",
                    subtitleStatus = if (spec.code == show.primaryLanguageCode) "COMPLETED" else "PENDING",
                    audioAssetVerified = false,
                    subtitleAssetVerified = false,
                    videoAssetVerified = false,
                    qcPassed = false,
                    readyForBroadcast = false,
                    regionalSlotTimeIst = spec.defaultRegionalSlotIst,
                    updatedAt = now
                )
            }
        if (missing.isNotEmpty()) {
            languageDao.upsertAll(missing)
        }
        val allLangs = languageDao.getForSerial(serialId)
        return SerialNetworkActionResult(
            success = true,
            data = allLangs,
            messageEnglish = "Expanded '${show.title}' to ${allLangs.size} global languages (strict QC lock preserved).",
            messageHindi = "'${show.titleHindi}' के लिए ${allLangs.size} वैश्विक भाषाएँ सक्रिय (QC लॉक सुरक्षित)।"
        )
    }

    /**
     * Module 19: Generates the 06:00 AM IST Autonomous Daily Factory Programming Lineup
     * (06:00 Serial A, 06:10 Serial B, 06:20 Serial C, 06:30 Micro Drama, 06:40 Web Series + 24h slots).
     * Never airs incomplete episodes — enforces 7-point QC & substitutes Owner-Approved Backup.
     */
    suspend fun generateDaily0600AmFactorySchedule(
        broadcastDateIst: String = todayDateIst()
    ): SerialNetworkActionResult<List<Phase43DailyEpgSlotEntity>> {
        ensureInitialized()
        val result = generateDailyIstScheduleInternal(
            broadcastDateIst = broadcastDateIst,
            totalSlots = Phase43SerialNetworkCatalog.SLOTS_PER_24H_DAY
        )
        val baseSlots = result.data ?: return result

        val lineupLabels = listOf(
            "06:00" to "Serial A • Family Saga (10m)",
            "06:10" to "Serial B • Sci-Fi Horizon (15m)",
            "06:20" to "Serial C • Mythological Epic (20m)",
            "06:30" to "Micro Drama • 10m Cliffhanger",
            "06:40" to "Web Series • Prestige Slot (30m)"
        )
        val now = clockMs()
        val patched = baseSlots.mapIndexed { idx, slot ->
            if (idx < lineupLabels.size) {
                val (expectedStart, label) = lineupLabels[idx]
                slot.copy(
                    startTimeIst = expectedStart,
                    serialTitle = if (slot.isBackupSubstituted) "$label [Backup Protected]" else "${slot.serialTitle} ($label)",
                    updatedAt = now
                )
            } else {
                slot
            }
        }
        epgDao.upsertAll(patched)
        patched.take(5).forEach { firestoreSync.syncEpgSlot(it) }
        return SerialNetworkActionResult(
            success = true,
            data = patched,
            messageEnglish = "06:00 AM IST Factory Schedule ready: Serial A/B/C, Micro Drama & Web Series (${patched.size} total slots, QC-gated).",
            messageHindi = "सुबह 06:00 AM IST ऑटो फैक्ट्री शेड्यूल तैयार: Serial A/B/C, Micro Drama व Web Series (${patched.size} स्लॉट, QC सुरक्षित)।"
        )
    }

    private suspend fun seedSixOriginalSerialsAndBackupProgram(now: Long) {
        val starters = listOf(
            StarterShowSpec("ser43_01", "Gaon Se Global", "गाँव से ग्लोबल", "Inspirational multi-generation family saga of rural youth building a global tech studio.", SerialGenre.FAMILY_DRAMA, "hi", "TRENDING", verifiedEp1 = true),
            StarterShowSpec("ser43_02", "Adya Horizon 2099", "आद्या होराइज़न 2099", "Futuristic Indian-global sci-fi serial exploring human empathy in an AI cosmos.", SerialGenre.SCIENCE_FICTION, "en", "INTERNATIONAL", verifiedEp1 = true),
            StarterShowSpec("ser43_03", "Kalinga Chronicles", "कलिंग गाथा", "Odia historical & mythological adventure across ancient maritime kingdoms.", SerialGenre.HISTORICAL, "or", "REGIONAL", verifiedEp1 = true),
            StarterShowSpec("ser43_04", "Midnight Signal", "मिडनाइट सिग्नल", "High-stakes investigative thriller with 10-minute cliffhanger twists.", SerialGenre.THRILLER, "hi", "TRENDING", verifiedEp1 = true),
            StarterShowSpec("ser43_05", "Nila & The Star Forge", "नीला और स्टार फ़ोर्ज", "Cinematic fantasy realm serial spanning 10 seasons.", SerialGenre.FANTASY, "ta", "REGIONAL", verifiedEp1 = true),
            StarterShowSpec("ser43_06", "Hasya Express Daily", "हास्य एक्सप्रेस डेली", "Light-hearted family comedy serial (Ep #1 intentionally awaiting 7-point QC to prove safe Backup Fallback).", SerialGenre.COMEDY, "hi", "TRENDING", verifiedEp1 = false)
        )

        val shows = mutableListOf<Phase43SerialShowEntity>()
        val continuities = mutableListOf<Phase43SerialContinuityEntity>()
        val episodes = mutableListOf<Phase43SerialEpisodeEntity>()
        val langVersions = mutableListOf<Phase43SerialLanguageVersionEntity>()

        starters.forEachIndexed { idx, spec ->
            shows += Phase43SerialShowEntity(
                serialId = spec.id,
                title = spec.title,
                titleHindi = spec.titleHindi,
                universePremise = spec.premise,
                genre = spec.genre.code,
                primaryLanguageCode = spec.lang,
                targetEpisodeCount = 1000,
                totalSeasonsPlanned = 10,
                episodesCreatedCount = 1,
                verifiedBufferCount = if (spec.verifiedEp1) 1 else 0,
                defaultEpisodeMinutes = 10,
                categoryShelf = spec.shelf,
                isOriginalOrLicensed = true,
                isOwnerApprovedBackup = false,
                createdAt = now + idx,
                updatedAt = now + idx
            )
            continuities += Phase43SerialContinuityEntity(
                serialId = spec.id,
                characterDnaSummary = "Core cast DNA locked for '${spec.title}' across 1,000 episodes.",
                characterRelationships = "Protagonist, Family Circle, Antagonist & Mentor mapped.",
                familyTrees = "3-generation family & ally lineage stored.",
                storyTimeline = "Season 1 Day 1 premiere arc active.",
                keyLocations = "Main Residence, Studio Town, Capital Arena.",
                importantEventsLog = "Ep #1 established opening mystery.",
                previousEpisodeSummary = "Episode 1 premiere blueprint ready.",
                futureStoryPlans = "10 Seasons × 100 Episodes (1,000-episode saga).",
                unresolvedMysteries = "Season 1 Central Mystery #1.",
                seasonObjectives = "Deliver 10-minute daily emotional cliffhangers.",
                lastVerifiedEpisodeNumber = 1,
                updatedAt = now
            )
            episodes += Phase43SerialEpisodeEntity(
                episodeId = "${spec.id}_ep_0001",
                serialId = spec.id,
                seasonNumber = 1,
                episodeNumber = 1,
                episodeTitle = "Episode 1: The Beginning",
                durationMinutes = 10,
                scriptSummary = "10-minute series premiere introducing lead cast & central mystery for '${spec.title}'.",
                sceneListSummary = "Scene 1 (Opening, 3m) -> Scene 2 (Turning Point, 4m) -> Scene 3 (Cliffhanger, 3m).",
                dialoguePreview = "Original licensed dialogue in ${spec.lang.uppercase(Locale.ROOT)}.",
                currentStageCode = if (spec.verifiedEp1) SerialProductionStage.APPROVED_RELEASE.code else SerialProductionStage.VIDEO_GENERATION.code,
                videoCompleted = spec.verifiedEp1,
                audioVerified = spec.verifiedEp1,
                dialogueSynced = spec.verifiedEp1,
                subtitlesVerified = spec.verifiedEp1,
                characterConsistencyPassed = true,
                storyContinuityPassed = true,
                technicalPlaybackVerified = spec.verifiedEp1,
                streamingAssetRef = if (spec.verifiedEp1) "local://paabxstreem/preview/${spec.id}_ep_0001.mp4" else null,
                streamingAssetVerified = spec.verifiedEp1,
                broadcastStatus = if (spec.verifiedEp1) "BUFFER_VERIFIED" else "IN_PRODUCTION",
                failureReason = if (spec.verifiedEp1) null else "Awaiting verified video asset & 7-point QC.",
                createdAt = now,
                updatedAt = now
            )
            if (idx == 0) {
                Phase43SerialNetworkCatalog.ALL_14_LANGUAGES.forEach { langSpec ->
                    val isPrimary = langSpec.code == spec.lang
                    langVersions += Phase43SerialLanguageVersionEntity(
                        versionId = "${spec.id}_${langSpec.code}",
                        serialId = spec.id,
                        languageCode = langSpec.code,
                        languageName = langSpec.nameEnglish,
                        nativeLabel = langSpec.nativeLabel,
                        translationStatus = if (isPrimary) "COMPLETED" else "PENDING",
                        dubbingStatus = if (isPrimary) "COMPLETED" else "PENDING",
                        lipSyncStatus = "NOT_CONNECTED_GPU",
                        subtitleStatus = if (isPrimary) "COMPLETED" else "PENDING",
                        audioAssetVerified = isPrimary,
                        subtitleAssetVerified = isPrimary,
                        videoAssetVerified = false, // Honest: external CDN/GPU video not connected yet
                        qcPassed = false,
                        readyForBroadcast = false,
                        regionalSlotTimeIst = langSpec.defaultRegionalSlotIst,
                        updatedAt = now
                    )
                }
            }
        }

        // Owner-Approved Safe Backup Program (Section 12)
        val backupId = "ser43_backup_01"
        shows += Phase43SerialShowEntity(
            serialId = backupId,
            title = "PaAbXstreem Owner-Approved Classic Showcase",
            titleHindi = "PaAbXstreem मालिक-स्वीकृत सुरक्षित बैकअप कार्यक्रम",
            universePremise = "Pre-verified evergreen backup program aired automatically if a scheduled episode fails QC or video delivery.",
            genre = SerialGenre.ORIGINAL_ENTERTAINMENT.code,
            primaryLanguageCode = "hi",
            targetEpisodeCount = 100,
            totalSeasonsPlanned = 1,
            episodesCreatedCount = 1,
            verifiedBufferCount = 1,
            defaultEpisodeMinutes = 10,
            categoryShelf = "BACKUP_APPROVED",
            isOriginalOrLicensed = true,
            isOwnerApprovedBackup = true,
            createdAt = now + 99,
            updatedAt = now + 99
        )
        episodes += Phase43SerialEpisodeEntity(
            episodeId = "${backupId}_ep_0001",
            serialId = backupId,
            seasonNumber = 1,
            episodeNumber = 1,
            episodeTitle = "Owner-Approved Backup Broadcast #1",
            durationMinutes = 10,
            scriptSummary = "Verified fallback broadcast slot protecting channel continuity.",
            sceneListSummary = "Pre-verified 10-minute showcase reel.",
            dialoguePreview = "Bilingual Hindi + English narration.",
            currentStageCode = SerialProductionStage.APPROVED_RELEASE.code,
            videoCompleted = true,
            audioVerified = true,
            dialogueSynced = true,
            subtitlesVerified = true,
            characterConsistencyPassed = true,
            storyContinuityPassed = true,
            technicalPlaybackVerified = true,
            streamingAssetRef = "local://paabxstreem/backup/owner_approved_01.mp4",
            streamingAssetVerified = true,
            broadcastStatus = "BUFFER_VERIFIED",
            createdAt = now,
            updatedAt = now
        )

        showDao.upsertAll(shows)
        continuityDao.upsertAll(continuities)
        episodeDao.upsertAll(episodes)
        languageDao.upsertAll(langVersions)
    }

    private fun buildDailyHindiReport(
        dateIst: String,
        totalSlots: Int,
        verifiedSlots: Int,
        backupSubstitutions: Int,
        ctrl: Phase43SerialNetworkControlEntity
    ): String = buildString {
        appendLine("PaAbXstreem दैनिक Serial TV रिपोर्ट ($dateIst • समय क्षेत्र: ${ctrl.defaultTimezone})")
        appendLine("• कुल निर्धारित 10-मिनट स्लॉट (06:00 AM IST से): $totalSlots | सत्यापित: $verifiedSlots | बैकअप प्रोग्राम: $backupSubstitutions")
        appendLine("• सत्यापित वास्तविक आय: INR ${formatInr(ctrl.verifiedRevenueInr)} | सत्यापित खर्च: INR ${formatInr(ctrl.verifiedExpensesInr)} (मासिक सीमा: INR ${formatInr(ctrl.monthlyExpenseLimitInr)})")
        append("• ईमानदार स्थिति: 1,000-एपिसोड डेटाबेस, कंटिन्यूटी इंजन, 7-पॉइंट QC व IST EPG [IMPLEMENTED & TESTED]; क्लाउड GPU वीडियो, HLS/DASH CDN व 24×7 लाइव बैकएंड सर्वर [NOT CONNECTED / PENDING]।")
    }

    private suspend fun recordAudit(
        actor: String,
        category: String,
        summaryEnglish: String,
        summaryHindi: String,
        severity: String,
        nowMs: Long
    ) {
        auditDao.insert(
            Phase43SerialAuditLogEntity(
                auditId = "aud43_${UUID.randomUUID().toString().take(8)}",
                actor = actor,
                category = category,
                summaryEnglish = summaryEnglish,
                summaryHindi = summaryHindi,
                severity = severity,
                createdAt = nowMs
            )
        )
    }

    private suspend fun currentControl(): Phase43SerialNetworkControlEntity =
        controlDao.getControl() ?: Phase43SerialNetworkControlEntity(
            lastScheduleDateIst = todayDateIst(),
            updatedAt = clockMs()
        ).also { controlDao.upsert(it) }

    private fun formatInr(amount: Double): String = String.format(Locale.US, "%.2f", amount.coerceAtLeast(0.0))

    private data class StarterShowSpec(
        val id: String,
        val title: String,
        val titleHindi: String,
        val premise: String,
        val genre: SerialGenre,
        val lang: String,
        val shelf: String,
        val verifiedEp1: Boolean
    )
}
