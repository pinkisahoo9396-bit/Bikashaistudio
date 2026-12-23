package com.example.missutoox75

/**
 * Mission 75 (Adya Supreme Adult Series Production Studio) and
 * MISS U TOO X – XXX International (Strictly Isolated 18+ Lawful Entertainment OTT)
 * domain models.
 *
 * Compliance Contract:
 * - Strictly isolated from PaAbXstreem main OTT division.
 * - Lawful, consensual, non-explicit 18+ entertainment metadata and playback infrastructure only.
 * - Zero fake catalog videos or mock streaming URLs.
 */
object MissUTooX75Constants {
    const val DIVISION_BOUNDARY_ID = "MISS_U_TOO_X_18PLUS_DIVISION"
    const val ISOLATED_FROM_DIVISION = "PAABXSTREEM_MAIN_OTT_DIVISION"
    const val XXX_SECTION_ID = "MISS_U_TOO_X_XXX_INTERNATIONAL"
    const val MISSION_75_MODULE_ID = "MISSION_75_ADULT_SERIES_PRODUCTION_STUDIO"
    const val MINIMUM_VERIFIED_AGE = 18
    const val HARD_COST_CAP_INR = 0.0
    const val STORE_DIR_NAME = "missutoox_m75"
    const val STATUS_REPORT_FILE_NAME = "XXX_MODULE_STATUS.json"
}

enum class XxxOttCategory(
    val label: String,
    val testTagSuffix: String,
    val description: String
) {
    XXX_INTERNATIONAL("XXX International", "international", "Global verified 18+ mature entertainment"),
    XXX_DESI("XXX Desi", "desi", "Regional South Asian verified 18+ mature drama"),
    XXX_TRENDING("XXX Trending", "trending", "Top consented 18+ releases by activity"),
    XXX_NEW_RELEASES("XXX New Releases", "new_releases", "Latest verified additions"),
    XXX_POPULAR("XXX Popular Videos", "popular", "Highest watch completion verified titles"),
    BY_COUNTRY("Country-wise", "by_country", "Browse verified titles filtered by country code"),
    BY_LANGUAGE("Language-wise", "by_language", "Browse verified titles filtered by audio language"),
    CREATOR_CHANNELS("Creator Channels", "creators", "Verified independent adult creator studios"),
    VERIFIED_ADULT("Verified Adult Entertainment", "verified_adult", "KYC and consent document verified"),
    RECOMMENDED("Recommended Videos", "recommended", "Personalized within verified 18+ catalog")
}

enum class OttStreamProtocol(val mimeType: String?) {
    HLS_M3U8("application/x-mpegURL"),
    DASH_MPD("application/dash+xml"),
    PROGRESSIVE_MP4("video/mp4"),
    LOCAL_PRIVATE_MP4("video/mp4"),
    UNSUPPORTED(null)
}

enum class ModerationStatus {
    APPROVED_VERIFIED,
    PENDING_OWNER_REVIEW,
    TAKEN_DOWN,
    REJECTED_POLICY
}

enum class SeriesEpisodeStatus {
    CONCEPT_DRAFT,
    SCRIPT_READY,
    CHARACTERS_ASSIGNED,
    IN_PRODUCTION_M73_M74,
    RENDERED_MP4,
    EXPORTED_GALLERY,
    QUALITY_VERIFIED
}

data class SubtitleTrackRef(
    val languageCode: String,
    val label: String,
    val httpsVttUrl: String
)

data class OttCatalogItem(
    val itemId: String,
    val title: String,
    val synopsis: String,
    val categories: List<XxxOttCategory>,
    val countryCode: String,
    val languageCode: String,
    val creatorChannel: String,
    val performerDeclaredAgeYears: Int,
    val performerKycRef: String,
    val consentDocumentId: String,
    val copyrightOwnershipRef: String,
    val streamUrl: String,
    val protocol: OttStreamProtocol,
    val durationSeconds: Long = 0L,
    val contentSha256: String,
    val subtitles: List<SubtitleTrackRef> = emptyList(),
    val moderationStatus: ModerationStatus = ModerationStatus.APPROVED_VERIFIED,
    val isVerifiedAdultEntertainment: Boolean = true,
    val isSyntheticOrAiAssisted: Boolean = false,
    val viewCount: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis(),
    val divisionBoundaryId: String = MissUTooX75Constants.DIVISION_BOUNDARY_ID
)

data class WatchHistoryEntry(
    val itemId: String,
    val title: String,
    val lastPositionMs: Long,
    val durationMs: Long,
    val watchedAtMs: Long
)

data class OttPlaylist(
    val playlistId: String,
    val name: String,
    val itemIds: List<String>,
    val createdAtMs: Long
)

data class ModerationReport(
    val reportId: String,
    val itemId: String,
    val reporterLabel: String,
    val reasonCode: String,
    val details: String,
    val status: String, // OPEN, TAKEDOWN_EXECUTED, DISMISSED
    val createdAtMs: Long,
    val resolvedAtMs: Long? = null
)

data class AgeGateSession(
    val isVerified18Plus: Boolean = false,
    val verifiedAgeYears: Int = 0,
    val policyAccepted: Boolean = false,
    val verifiedAtMs: Long = 0L,
    val birthYear: Int = 0,
    val birthMonth: Int = 0,
    val birthDay: Int = 0
)

data class StreamingHealthCheck(
    val itemId: String?,
    val statusCode: String,
    val protocol: OttStreamProtocol,
    val networkAvailable: Boolean,
    val isMeteredNetwork: Boolean,
    val isSecureHttps: Boolean,
    val canAttemptExoPlayer: Boolean,
    val message: String,
    val checkedAtMs: Long = System.currentTimeMillis()
)

data class FictionalAdultCharacterProfile(
    val characterId: String,
    val name: String,
    val declaredAdultAgeYears: Int,
    val role: String,
    val visualDnaSummary: String,
    val isFictionalOnly: Boolean = true,
    val referencePhotoUris: List<String> = emptyList(),
    val voiceProfileRef: String? = null,
    val consentAttestationId: String = "",
    val realPersonReferenceUsed: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class SeriesEpisode(
    val episodeId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val screenplaySummary: String,
    val durationSeconds: Long = 0L,
    val status: SeriesEpisodeStatus = SeriesEpisodeStatus.CONCEPT_DRAFT,
    val assignedCharacterIds: List<String> = emptyList(),
    val renderedMp4Path: String? = null,
    val galleryExportUri: String? = null,
    val consentAttestationId: String = "",
    val safetyVerified: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class SeriesSeason(
    val seasonNumber: Int,
    val title: String,
    val episodes: List<SeriesEpisode> = emptyList()
)

data class AdultSeriesProject(
    val seriesId: String,
    val title: String,
    val genre: String,
    val logline: String,
    val languageCode: String = "hi",
    val isFictionalAdultOnly: Boolean = true,
    val minimumAgeVerified: Int = 18,
    val consentPolicyRef: String = "",
    val seasons: List<SeriesSeason> = emptyList(),
    val characters: List<FictionalAdultCharacterProfile> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val divisionBoundaryId: String = MissUTooX75Constants.DIVISION_BOUNDARY_ID
)

data class SeriesSafetyCheckResult(
    val allowed: Boolean,
    val reasonCode: String,
    val message: String,
    val blockedTokensFound: List<String> = emptyList()
)
