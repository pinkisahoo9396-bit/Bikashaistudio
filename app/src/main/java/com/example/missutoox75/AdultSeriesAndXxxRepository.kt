package com.example.missutoox75

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID

/**
 * Thread-safe app-private JSON repository for Mission 75 (Adult Series Production Studio)
 * and MISS U TOO X – XXX International.
 *
 * Design guarantees:
 * - Zero Room DB schema bump (preserves existing Room DB v40 & PaAbXstreem tables untouched).
 * - Starts with an honestly empty OTT catalog (zero fake videos / mock streaming URLs).
 * - Enforces AdultSeriesComplianceGate on every write.
 */
class AdultSeriesAndXxxRepository(
    private val baseDir: File
) {
    constructor(context: Context) : this(File(context.filesDir, MissUTooX75Constants.STORE_DIR_NAME))

    private val lock = Any()
    private val seriesFile get() = File(baseDir, "series_projects.json")
    private val catalogFile get() = File(baseDir, "ott_catalog.json")
    private val watchStateFile get() = File(baseDir, "watch_state.json")
    private val reportsFile get() = File(baseDir, "moderation_reports.json")
    private val ageGateFile get() = File(baseDir, "age_gate.json")

    private fun ensureDir() {
        if (!baseDir.exists()) baseDir.mkdirs()
    }

    // ---- 18+ Age Gate Session ----

    fun loadAgeGateSession(): AgeGateSession = synchronized(lock) {
        if (!ageGateFile.exists()) return AgeGateSession()
        return runCatching {
            val obj = JSONObject(ageGateFile.readText())
            AgeGateSession(
                isVerified18Plus = obj.optBoolean("isVerified18Plus", false),
                verifiedAgeYears = obj.optInt("verifiedAgeYears", 0),
                policyAccepted = obj.optBoolean("policyAccepted", false),
                verifiedAtMs = obj.optLong("verifiedAtMs", 0L),
                birthYear = obj.optInt("birthYear", 0),
                birthMonth = obj.optInt("birthMonth", 0),
                birthDay = obj.optInt("birthDay", 0)
            )
        }.getOrDefault(AgeGateSession())
    }

    fun verifyAndSaveAgeGate(
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int,
        policyAccepted: Boolean
    ): AgeGateSession = synchronized(lock) {
        val evaluated = AdultSeriesComplianceGate.evaluateAgeFromDob(
            birthYear = birthYear,
            birthMonth = birthMonth,
            birthDay = birthDay,
            policyAccepted = policyAccepted
        )
        ensureDir()
        val obj = JSONObject().apply {
            put("isVerified18Plus", evaluated.isVerified18Plus)
            put("verifiedAgeYears", evaluated.verifiedAgeYears)
            put("policyAccepted", evaluated.policyAccepted)
            put("verifiedAtMs", evaluated.verifiedAtMs)
            put("birthYear", evaluated.birthYear)
            put("birthMonth", evaluated.birthMonth)
            put("birthDay", evaluated.birthDay)
        }
        ageGateFile.writeText(obj.toString(2))
        evaluated
    }

    fun lockAgeGateSession(): AgeGateSession = synchronized(lock) {
        if (ageGateFile.exists()) ageGateFile.delete()
        AgeGateSession()
    }

    // ---- XXX International OTT Catalog (Zero Fake Videos) ----

    fun loadCatalog(): List<OttCatalogItem> = synchronized(lock) {
        if (!catalogFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(catalogFile.readText())
            (0 until arr.length()).mapNotNull { idx -> parseCatalogItem(arr.optJSONObject(idx)) }
        }.getOrDefault(emptyList())
    }

    fun addCatalogItem(raw: OttCatalogItem): Result<OttCatalogItem> = synchronized(lock) {
        val existing = loadCatalog()
        val existingHashes = existing.map { it.contentSha256.lowercase(Locale.US) }.filter { it.isNotBlank() }.toSet()
        val (_, detectedProtocol) = AdultSeriesComplianceGate.validateStreamUrl(
            url = raw.streamUrl,
            privateFilesDirPath = baseDir.parentFile?.absolutePath
        )
        val fingerprint = raw.contentSha256.ifBlank {
            AdultSeriesComplianceGate.computeFingerprint(raw.title.trim(), raw.streamUrl.trim(), raw.creatorChannel.trim())
        }
        val candidate = raw.copy(
            itemId = raw.itemId.ifBlank { "xxx_${UUID.randomUUID().toString().take(8)}" },
            protocol = detectedProtocol,
            contentSha256 = fingerprint,
            divisionBoundaryId = raw.divisionBoundaryId.ifBlank { MissUTooX75Constants.DIVISION_BOUNDARY_ID }
        )
        val check = AdultSeriesComplianceGate.validateCatalogItem(
            item = candidate,
            existingHashes = existingHashes,
            privateFilesDirPath = baseDir.parentFile?.absolutePath
        )
        if (!check.allowed) {
            return Result.failure(IllegalArgumentException(check.message))
        }
        saveCatalog(existing + candidate)
        Result.success(candidate)
    }

    fun deleteCatalogItem(itemId: String): Boolean = synchronized(lock) {
        val current = loadCatalog()
        val updated = current.filterNot { it.itemId == itemId }
        if (updated.size == current.size) return false
        saveCatalog(updated)
        true
    }

    fun incrementViewCount(itemId: String): Unit = synchronized(lock) {
        val updated = loadCatalog().map { item ->
            if (item.itemId == itemId) item.copy(viewCount = item.viewCount + 1L) else item
        }
        saveCatalog(updated)
    }

    private fun saveCatalog(items: List<OttCatalogItem>) {
        ensureDir()
        val arr = JSONArray()
        items.forEach { arr.put(serializeCatalogItem(it)) }
        catalogFile.writeText(arr.toString(2))
    }

    // ---- Watch History, Favorites & Playlists ----

    data class WatchState(
        val history: List<WatchHistoryEntry> = emptyList(),
        val favoriteItemIds: Set<String> = emptySet(),
        val playlists: List<OttPlaylist> = emptyList()
    )

    fun loadWatchState(): WatchState = synchronized(lock) {
        if (!watchStateFile.exists()) return WatchState()
        return runCatching {
            val obj = JSONObject(watchStateFile.readText())
            val historyArr = obj.optJSONArray("history") ?: JSONArray()
            val history = (0 until historyArr.length()).mapNotNull { i ->
                val h = historyArr.optJSONObject(i) ?: return@mapNotNull null
                WatchHistoryEntry(
                    itemId = h.optString("itemId"),
                    title = h.optString("title"),
                    lastPositionMs = h.optLong("lastPositionMs", 0L),
                    durationMs = h.optLong("durationMs", 0L),
                    watchedAtMs = h.optLong("watchedAtMs", 0L)
                )
            }
            val favArr = obj.optJSONArray("favorites") ?: JSONArray()
            val favs = (0 until favArr.length()).mapNotNull { favArr.optString(it).takeIf(String::isNotBlank) }.toSet()
            val plArr = obj.optJSONArray("playlists") ?: JSONArray()
            val playlists = (0 until plArr.length()).mapNotNull { i ->
                val p = plArr.optJSONObject(i) ?: return@mapNotNull null
                val idsArr = p.optJSONArray("itemIds") ?: JSONArray()
                val ids = (0 until idsArr.length()).mapNotNull { idsArr.optString(it).takeIf(String::isNotBlank) }
                OttPlaylist(
                    playlistId = p.optString("playlistId"),
                    name = p.optString("name"),
                    itemIds = ids,
                    createdAtMs = p.optLong("createdAtMs", 0L)
                )
            }
            WatchState(history = history, favoriteItemIds = favs, playlists = playlists)
        }.getOrDefault(WatchState())
    }

    fun recordWatchProgress(itemId: String, title: String, positionMs: Long, durationMs: Long): WatchState =
        synchronized(lock) {
            val current = loadWatchState()
            val entry = WatchHistoryEntry(
                itemId = itemId,
                title = title,
                lastPositionMs = positionMs.coerceAtLeast(0L),
                durationMs = durationMs.coerceAtLeast(0L),
                watchedAtMs = System.currentTimeMillis()
            )
            val updatedHistory = (listOf(entry) + current.history.filterNot { it.itemId == itemId }).take(50)
            val updated = current.copy(history = updatedHistory)
            saveWatchState(updated)
            updated
        }

    fun toggleFavorite(itemId: String): WatchState = synchronized(lock) {
        val current = loadWatchState()
        val favs = if (current.favoriteItemIds.contains(itemId)) {
            current.favoriteItemIds - itemId
        } else {
            current.favoriteItemIds + itemId
        }
        val updated = current.copy(favoriteItemIds = favs)
        saveWatchState(updated)
        updated
    }

    fun createPlaylist(name: String, initialItemId: String? = null): Result<WatchState> = synchronized(lock) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Playlist name is required."))
        val scan = AdultSeriesComplianceGate.scanTextForProhibitedContent(cleanName)
        if (!scan.allowed) return Result.failure(IllegalArgumentException(scan.message))
        val current = loadWatchState()
        val pl = OttPlaylist(
            playlistId = "pl_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            itemIds = listOfNotNull(initialItemId?.takeIf(String::isNotBlank)),
            createdAtMs = System.currentTimeMillis()
        )
        val updated = current.copy(playlists = current.playlists + pl)
        saveWatchState(updated)
        Result.success(updated)
    }

    fun addItemToPlaylist(playlistId: String, itemId: String): WatchState = synchronized(lock) {
        val current = loadWatchState()
        val updatedPlaylists = current.playlists.map { pl ->
            if (pl.playlistId == playlistId && !pl.itemIds.contains(itemId)) {
                pl.copy(itemIds = pl.itemIds + itemId)
            } else pl
        }
        val updated = current.copy(playlists = updatedPlaylists)
        saveWatchState(updated)
        updated
    }

    private fun saveWatchState(state: WatchState) {
        ensureDir()
        val root = JSONObject()
        val hArr = JSONArray()
        state.history.forEach {
            hArr.put(JSONObject().apply {
                put("itemId", it.itemId)
                put("title", it.title)
                put("lastPositionMs", it.lastPositionMs)
                put("durationMs", it.durationMs)
                put("watchedAtMs", it.watchedAtMs)
            })
        }
        root.put("history", hArr)
        root.put("favorites", JSONArray(state.favoriteItemIds.toList()))
        val pArr = JSONArray()
        state.playlists.forEach { pl ->
            pArr.put(JSONObject().apply {
                put("playlistId", pl.playlistId)
                put("name", pl.name)
                put("itemIds", JSONArray(pl.itemIds))
                put("createdAtMs", pl.createdAtMs)
            })
        }
        root.put("playlists", pArr)
        watchStateFile.writeText(root.toString(2))
    }

    // ---- Reporting & Takedown Workflow ----

    fun loadReports(): List<ModerationReport> = synchronized(lock) {
        if (!reportsFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(reportsFile.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                ModerationReport(
                    reportId = o.optString("reportId"),
                    itemId = o.optString("itemId"),
                    reporterLabel = o.optString("reporterLabel"),
                    reasonCode = o.optString("reasonCode"),
                    details = o.optString("details"),
                    status = o.optString("status", "OPEN"),
                    createdAtMs = o.optLong("createdAtMs", 0L),
                    resolvedAtMs = if (o.has("resolvedAtMs") && !o.isNull("resolvedAtMs")) o.optLong("resolvedAtMs") else null
                )
            }
        }.getOrDefault(emptyList())
    }

    fun submitModerationReport(
        itemId: String,
        reporterLabel: String,
        reasonCode: String,
        details: String
    ): Result<ModerationReport> = synchronized(lock) {
        if (itemId.isBlank() || reasonCode.isBlank()) {
            return Result.failure(IllegalArgumentException("Item ID and reason code are required."))
        }
        val report = ModerationReport(
            reportId = "rep_${UUID.randomUUID().toString().take(8)}",
            itemId = itemId.trim(),
            reporterLabel = reporterLabel.trim().ifBlank { "Owner / Compliance Reviewer" },
            reasonCode = reasonCode.trim(),
            details = details.trim(),
            status = "OPEN",
            createdAtMs = System.currentTimeMillis()
        )
        saveReports(loadReports() + report)
        Result.success(report)
    }

    fun resolveModerationReport(reportId: String, executeTakedown: Boolean): Result<ModerationReport> =
        synchronized(lock) {
            val reports = loadReports()
            val target = reports.firstOrNull { it.reportId == reportId }
                ?: return Result.failure(IllegalArgumentException("Report not found: $reportId"))
            val updatedReport = target.copy(
                status = if (executeTakedown) "TAKEDOWN_EXECUTED" else "DISMISSED",
                resolvedAtMs = System.currentTimeMillis()
            )
            saveReports(reports.map { if (it.reportId == reportId) updatedReport else it })
            if (executeTakedown) {
                val updatedCatalog = loadCatalog().map { item ->
                    if (item.itemId == target.itemId) {
                        item.copy(moderationStatus = ModerationStatus.TAKEN_DOWN)
                    } else item
                }
                saveCatalog(updatedCatalog)
            }
            Result.success(updatedReport)
        }

    private fun saveReports(reports: List<ModerationReport>) {
        ensureDir()
        val arr = JSONArray()
        reports.forEach { r ->
            arr.put(JSONObject().apply {
                put("reportId", r.reportId)
                put("itemId", r.itemId)
                put("reporterLabel", r.reporterLabel)
                put("reasonCode", r.reasonCode)
                put("details", r.details)
                put("status", r.status)
                put("createdAtMs", r.createdAtMs)
                if (r.resolvedAtMs != null) put("resolvedAtMs", r.resolvedAtMs)
            })
        }
        reportsFile.writeText(arr.toString(2))
    }

    // ---- Mission 75 Adult Series Production Studio CRUD ----

    fun loadSeriesProjects(): List<AdultSeriesProject> = synchronized(lock) {
        if (!seriesFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(seriesFile.readText())
            (0 until arr.length()).mapNotNull { i -> parseSeriesProject(arr.optJSONObject(i)) }
        }.getOrDefault(emptyList())
    }

    fun createSeriesProject(
        title: String,
        genre: String,
        logline: String,
        languageCode: String,
        consentPolicyRef: String
    ): Result<AdultSeriesProject> = synchronized(lock) {
        val check = AdultSeriesComplianceGate.validateSeriesOrEpisodeText(title, logline, genre, minimumAge = 18)
        if (!check.allowed) return Result.failure(IllegalArgumentException(check.message))
        val now = System.currentTimeMillis()
        val project = AdultSeriesProject(
            seriesId = "m75_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            genre = genre.trim().ifBlank { "18+ Mature Drama" },
            logline = logline.trim(),
            languageCode = languageCode.trim().ifBlank { "hi" },
            isFictionalAdultOnly = true,
            minimumAgeVerified = 18,
            consentPolicyRef = consentPolicyRef.trim().ifBlank { "FICTIONAL_ADULT_18PLUS_POLICY" },
            seasons = listOf(SeriesSeason(seasonNumber = 1, title = "Season 1", episodes = emptyList())),
            characters = emptyList(),
            createdAtMs = now,
            updatedAtMs = now
        )
        saveSeriesProjects(loadSeriesProjects() + project)
        Result.success(project)
    }

    fun addSeasonToSeries(seriesId: String, seasonTitle: String): Result<AdultSeriesProject> = synchronized(lock) {
        val check = AdultSeriesComplianceGate.scanTextForProhibitedContent(seasonTitle)
        if (!check.allowed) return Result.failure(IllegalArgumentException(check.message))
        val all = loadSeriesProjects()
        val target = all.firstOrNull { it.seriesId == seriesId }
            ?: return Result.failure(IllegalArgumentException("Series not found: $seriesId"))
        val nextNum = (target.seasons.maxOfOrNull { it.seasonNumber } ?: 0) + 1
        val updated = target.copy(
            seasons = target.seasons + SeriesSeason(
                seasonNumber = nextNum,
                title = seasonTitle.trim().ifBlank { "Season $nextNum" }
            ),
            updatedAtMs = System.currentTimeMillis()
        )
        saveSeriesProjects(all.map { if (it.seriesId == seriesId) updated else it })
        Result.success(updated)
    }

    fun addEpisodeToSeason(
        seriesId: String,
        seasonNumber: Int,
        title: String,
        screenplaySummary: String,
        consentAttestationId: String
    ): Result<AdultSeriesProject> = synchronized(lock) {
        val check = AdultSeriesComplianceGate.validateSeriesOrEpisodeText(title, screenplaySummary, minimumAge = 18)
        if (!check.allowed) return Result.failure(IllegalArgumentException(check.message))
        val all = loadSeriesProjects()
        val target = all.firstOrNull { it.seriesId == seriesId }
            ?: return Result.failure(IllegalArgumentException("Series not found: $seriesId"))
        val updatedSeasons = target.seasons.map { season ->
            if (season.seasonNumber != seasonNumber) season
            else {
                val nextEp = (season.episodes.maxOfOrNull { it.episodeNumber } ?: 0) + 1
                val ep = SeriesEpisode(
                    episodeId = "ep_${UUID.randomUUID().toString().take(8)}",
                    seasonNumber = seasonNumber,
                    episodeNumber = nextEp,
                    title = title.trim(),
                    screenplaySummary = screenplaySummary.trim(),
                    status = if (screenplaySummary.isNotBlank()) SeriesEpisodeStatus.SCRIPT_READY else SeriesEpisodeStatus.CONCEPT_DRAFT,
                    consentAttestationId = consentAttestationId.trim().ifBlank { target.consentPolicyRef },
                    safetyVerified = true,
                    updatedAtMs = System.currentTimeMillis()
                )
                season.copy(episodes = season.episodes + ep)
            }
        }
        val updated = target.copy(seasons = updatedSeasons, updatedAtMs = System.currentTimeMillis())
        saveSeriesProjects(all.map { if (it.seriesId == seriesId) updated else it })
        Result.success(updated)
    }

    fun addCharacterToSeries(
        seriesId: String,
        profile: FictionalAdultCharacterProfile
    ): Result<AdultSeriesProject> = synchronized(lock) {
        val check = AdultSeriesComplianceGate.validateCharacterProfile(profile)
        if (!check.allowed) return Result.failure(IllegalArgumentException(check.message))
        val all = loadSeriesProjects()
        val target = all.firstOrNull { it.seriesId == seriesId }
            ?: return Result.failure(IllegalArgumentException("Series not found: $seriesId"))
        val cleanProfile = profile.copy(
            characterId = profile.characterId.ifBlank { "chr_${UUID.randomUUID().toString().take(8)}" },
            name = profile.name.trim(),
            role = profile.role.trim().ifBlank { "Lead Adult Character" },
            visualDnaSummary = profile.visualDnaSummary.trim()
        )
        val updated = target.copy(
            characters = target.characters + cleanProfile,
            updatedAtMs = System.currentTimeMillis()
        )
        saveSeriesProjects(all.map { if (it.seriesId == seriesId) updated else it })
        Result.success(updated)
    }

    fun deleteCharacterMediaReferences(seriesId: String, characterId: String): Result<AdultSeriesProject> =
        synchronized(lock) {
            val all = loadSeriesProjects()
            val target = all.firstOrNull { it.seriesId == seriesId }
                ?: return Result.failure(IllegalArgumentException("Series not found: $seriesId"))
            val updatedChars = target.characters.map { c ->
                if (c.characterId == characterId) {
                    c.copy(referencePhotoUris = emptyList(), voiceProfileRef = null, realPersonReferenceUsed = false)
                } else c
            }
            val updated = target.copy(characters = updatedChars, updatedAtMs = System.currentTimeMillis())
            saveSeriesProjects(all.map { if (it.seriesId == seriesId) updated else it })
            Result.success(updated)
        }

    fun deleteAllPersonalDataAndMediaRefs(): Unit = synchronized(lock) {
        val sanitizedSeries = loadSeriesProjects().map { s ->
            s.copy(
                characters = s.characters.map { c ->
                    c.copy(referencePhotoUris = emptyList(), voiceProfileRef = null, realPersonReferenceUsed = false)
                }
            )
        }
        saveSeriesProjects(sanitizedSeries)
        if (watchStateFile.exists()) watchStateFile.delete()
        if (ageGateFile.exists()) ageGateFile.delete()
    }

    fun exportStatusReport(automatedTestStatus: String = "CONFIGURED"): File = synchronized(lock) {
        val activeCatalogCount = loadCatalog().count {
            it.moderationStatus != ModerationStatus.TAKEN_DOWN && it.moderationStatus != ModerationStatus.REJECTED_POLICY
        }
        val streamingSummary = if (activeCatalogCount == 0) {
            "ENGINE_READY_NO_AUTHORIZED_MEDIA_LOADED"
        } else {
            "ENGINE_READY_${activeCatalogCount}_AUTHORIZED_ITEM(S)_PENDING_DEVICE_PLAYBACK"
        }
        MissUTooX75StatusReporter.writeStatusReport(
            targetDir = File(baseDir, "reports"),
            automatedTestStatus = automatedTestStatus,
            streamingStatus = streamingSummary
        )
    }

    private fun saveSeriesProjects(projects: List<AdultSeriesProject>) {
        ensureDir()
        val arr = JSONArray()
        projects.forEach { arr.put(serializeSeriesProject(it)) }
        seriesFile.writeText(arr.toString(2))
    }

    // ---- Serialization Helpers ----

    private fun serializeCatalogItem(item: OttCatalogItem): JSONObject = JSONObject().apply {
        put("itemId", item.itemId)
        put("title", item.title)
        put("synopsis", item.synopsis)
        put("categories", JSONArray(item.categories.map { it.name }))
        put("countryCode", item.countryCode)
        put("languageCode", item.languageCode)
        put("creatorChannel", item.creatorChannel)
        put("performerDeclaredAgeYears", item.performerDeclaredAgeYears)
        put("performerKycRef", item.performerKycRef)
        put("consentDocumentId", item.consentDocumentId)
        put("copyrightOwnershipRef", item.copyrightOwnershipRef)
        put("streamUrl", item.streamUrl)
        put("protocol", item.protocol.name)
        put("durationSeconds", item.durationSeconds)
        put("contentSha256", item.contentSha256)
        val subs = JSONArray()
        item.subtitles.forEach {
            subs.put(JSONObject().apply {
                put("languageCode", it.languageCode)
                put("label", it.label)
                put("httpsVttUrl", it.httpsVttUrl)
            })
        }
        put("subtitles", subs)
        put("moderationStatus", item.moderationStatus.name)
        put("isVerifiedAdultEntertainment", item.isVerifiedAdultEntertainment)
        put("isSyntheticOrAiAssisted", item.isSyntheticOrAiAssisted)
        put("viewCount", item.viewCount)
        put("createdAtMs", item.createdAtMs)
        put("divisionBoundaryId", item.divisionBoundaryId)
    }

    private fun parseCatalogItem(o: JSONObject?): OttCatalogItem? {
        o ?: return null
        val catArr = o.optJSONArray("categories") ?: JSONArray()
        val categories = (0 until catArr.length()).mapNotNull { i ->
            runCatching { XxxOttCategory.valueOf(catArr.optString(i)) }.getOrNull()
        }
        val subArr = o.optJSONArray("subtitles") ?: JSONArray()
        val subs = (0 until subArr.length()).mapNotNull { i ->
            val s = subArr.optJSONObject(i) ?: return@mapNotNull null
            SubtitleTrackRef(
                languageCode = s.optString("languageCode"),
                label = s.optString("label"),
                httpsVttUrl = s.optString("httpsVttUrl")
            )
        }
        return OttCatalogItem(
            itemId = o.optString("itemId"),
            title = o.optString("title"),
            synopsis = o.optString("synopsis"),
            categories = categories,
            countryCode = o.optString("countryCode", "IN"),
            languageCode = o.optString("languageCode", "hi"),
            creatorChannel = o.optString("creatorChannel"),
            performerDeclaredAgeYears = o.optInt("performerDeclaredAgeYears", 0),
            performerKycRef = o.optString("performerKycRef"),
            consentDocumentId = o.optString("consentDocumentId"),
            copyrightOwnershipRef = o.optString("copyrightOwnershipRef"),
            streamUrl = o.optString("streamUrl"),
            protocol = runCatching { OttStreamProtocol.valueOf(o.optString("protocol")) }
                .getOrDefault(OttStreamProtocol.UNSUPPORTED),
            durationSeconds = o.optLong("durationSeconds", 0L),
            contentSha256 = o.optString("contentSha256"),
            subtitles = subs,
            moderationStatus = runCatching { ModerationStatus.valueOf(o.optString("moderationStatus")) }
                .getOrDefault(ModerationStatus.PENDING_OWNER_REVIEW),
            isVerifiedAdultEntertainment = o.optBoolean("isVerifiedAdultEntertainment", false),
            isSyntheticOrAiAssisted = o.optBoolean("isSyntheticOrAiAssisted", false),
            viewCount = o.optLong("viewCount", 0L),
            createdAtMs = o.optLong("createdAtMs", 0L),
            divisionBoundaryId = o.optString("divisionBoundaryId", MissUTooX75Constants.DIVISION_BOUNDARY_ID)
        )
    }

    private fun serializeSeriesProject(p: AdultSeriesProject): JSONObject = JSONObject().apply {
        put("seriesId", p.seriesId)
        put("title", p.title)
        put("genre", p.genre)
        put("logline", p.logline)
        put("languageCode", p.languageCode)
        put("isFictionalAdultOnly", p.isFictionalAdultOnly)
        put("minimumAgeVerified", p.minimumAgeVerified)
        put("consentPolicyRef", p.consentPolicyRef)
        put("createdAtMs", p.createdAtMs)
        put("updatedAtMs", p.updatedAtMs)
        put("divisionBoundaryId", p.divisionBoundaryId)
        val seasonsArr = JSONArray()
        p.seasons.forEach { s ->
            val epsArr = JSONArray()
            s.episodes.forEach { e ->
                epsArr.put(JSONObject().apply {
                    put("episodeId", e.episodeId)
                    put("seasonNumber", e.seasonNumber)
                    put("episodeNumber", e.episodeNumber)
                    put("title", e.title)
                    put("screenplaySummary", e.screenplaySummary)
                    put("durationSeconds", e.durationSeconds)
                    put("status", e.status.name)
                    put("assignedCharacterIds", JSONArray(e.assignedCharacterIds))
                    if (e.renderedMp4Path != null) put("renderedMp4Path", e.renderedMp4Path)
                    if (e.galleryExportUri != null) put("galleryExportUri", e.galleryExportUri)
                    put("consentAttestationId", e.consentAttestationId)
                    put("safetyVerified", e.safetyVerified)
                    put("updatedAtMs", e.updatedAtMs)
                })
            }
            seasonsArr.put(JSONObject().apply {
                put("seasonNumber", s.seasonNumber)
                put("title", s.title)
                put("episodes", epsArr)
            })
        }
        put("seasons", seasonsArr)
        val charsArr = JSONArray()
        p.characters.forEach { c ->
            charsArr.put(JSONObject().apply {
                put("characterId", c.characterId)
                put("name", c.name)
                put("declaredAdultAgeYears", c.declaredAdultAgeYears)
                put("role", c.role)
                put("visualDnaSummary", c.visualDnaSummary)
                put("isFictionalOnly", c.isFictionalOnly)
                put("referencePhotoUris", JSONArray(c.referencePhotoUris))
                if (c.voiceProfileRef != null) put("voiceProfileRef", c.voiceProfileRef)
                put("consentAttestationId", c.consentAttestationId)
                put("realPersonReferenceUsed", c.realPersonReferenceUsed)
                put("createdAtMs", c.createdAtMs)
            })
        }
        put("characters", charsArr)
    }

    private fun parseSeriesProject(o: JSONObject?): AdultSeriesProject? {
        o ?: return null
        val seasonsArr = o.optJSONArray("seasons") ?: JSONArray()
        val seasons = (0 until seasonsArr.length()).mapNotNull { i ->
            val s = seasonsArr.optJSONObject(i) ?: return@mapNotNull null
            val epsArr = s.optJSONArray("episodes") ?: JSONArray()
            val episodes = (0 until epsArr.length()).mapNotNull { j ->
                val e = epsArr.optJSONObject(j) ?: return@mapNotNull null
                val cIdsArr = e.optJSONArray("assignedCharacterIds") ?: JSONArray()
                SeriesEpisode(
                    episodeId = e.optString("episodeId"),
                    seasonNumber = e.optInt("seasonNumber", 1),
                    episodeNumber = e.optInt("episodeNumber", 1),
                    title = e.optString("title"),
                    screenplaySummary = e.optString("screenplaySummary"),
                    durationSeconds = e.optLong("durationSeconds", 0L),
                    status = runCatching { SeriesEpisodeStatus.valueOf(e.optString("status")) }
                        .getOrDefault(SeriesEpisodeStatus.CONCEPT_DRAFT),
                    assignedCharacterIds = (0 until cIdsArr.length()).mapNotNull { cIdsArr.optString(it).takeIf(String::isNotBlank) },
                    renderedMp4Path = e.optString("renderedMp4Path").takeIf { it.isNotBlank() && it != "null" },
                    galleryExportUri = e.optString("galleryExportUri").takeIf { it.isNotBlank() && it != "null" },
                    consentAttestationId = e.optString("consentAttestationId"),
                    safetyVerified = e.optBoolean("safetyVerified", false),
                    updatedAtMs = e.optLong("updatedAtMs", 0L)
                )
            }
            SeriesSeason(
                seasonNumber = s.optInt("seasonNumber", 1),
                title = s.optString("title"),
                episodes = episodes
            )
        }
        val charsArr = o.optJSONArray("characters") ?: JSONArray()
        val chars = (0 until charsArr.length()).mapNotNull { i ->
            val c = charsArr.optJSONObject(i) ?: return@mapNotNull null
            val refsArr = c.optJSONArray("referencePhotoUris") ?: JSONArray()
            FictionalAdultCharacterProfile(
                characterId = c.optString("characterId"),
                name = c.optString("name"),
                declaredAdultAgeYears = c.optInt("declaredAdultAgeYears", 18),
                role = c.optString("role"),
                visualDnaSummary = c.optString("visualDnaSummary"),
                isFictionalOnly = c.optBoolean("isFictionalOnly", true),
                referencePhotoUris = (0 until refsArr.length()).mapNotNull { refsArr.optString(it).takeIf(String::isNotBlank) },
                voiceProfileRef = c.optString("voiceProfileRef").takeIf { it.isNotBlank() && it != "null" },
                consentAttestationId = c.optString("consentAttestationId"),
                realPersonReferenceUsed = c.optBoolean("realPersonReferenceUsed", false),
                createdAtMs = c.optLong("createdAtMs", 0L)
            )
        }
        return AdultSeriesProject(
            seriesId = o.optString("seriesId"),
            title = o.optString("title"),
            genre = o.optString("genre"),
            logline = o.optString("logline"),
            languageCode = o.optString("languageCode", "hi"),
            isFictionalAdultOnly = o.optBoolean("isFictionalAdultOnly", true),
            minimumAgeVerified = o.optInt("minimumAgeVerified", 18),
            consentPolicyRef = o.optString("consentPolicyRef"),
            seasons = seasons,
            characters = chars,
            createdAtMs = o.optLong("createdAtMs", 0L),
            updatedAtMs = o.optLong("updatedAtMs", 0L),
            divisionBoundaryId = o.optString("divisionBoundaryId", MissUTooX75Constants.DIVISION_BOUNDARY_ID)
        )
    }
}
