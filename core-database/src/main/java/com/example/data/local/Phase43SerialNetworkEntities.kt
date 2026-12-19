package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * PHASE 43: PAABXSTREEM – SUPREME AUTONOMOUS GLOBAL SERIAL TELEVISION NETWORK
 * 7 durable Room tables powering 1,000-episode AI serials, continuity bible memory,
 * 10-minute verified episodes, 24-hour Asia/Kolkata (IST) EPG broadcast scheduler,
 * 14+ language production verification, Owner Control Center, and immutable audit logs.
 */

@Entity(tableName = "phase43_serial_shows")
data class Phase43SerialShowEntity(
    @PrimaryKey val serialId: String,
    val title: String,
    val titleHindi: String,
    val universePremise: String,
    val genre: String,
    val primaryLanguageCode: String,
    val targetEpisodeCount: Int = 1000,
    val totalSeasonsPlanned: Int = 10,
    val episodesCreatedCount: Int = 0,
    val verifiedBufferCount: Int = 0,
    val defaultEpisodeMinutes: Int = 10,
    val categoryShelf: String = "TRENDING", // TRENDING, REGIONAL, INTERNATIONAL, BACKUP_APPROVED
    val isOriginalOrLicensed: Boolean = true,
    val isOwnerApprovedBackup: Boolean = false,
    val posterAndTrailerStatus: String = "METADATA_READY_EXTERNAL_RENDER_PENDING",
    val operationalStatus: String = "ACTIVE_PRODUCTION", // ACTIVE_PRODUCTION, PAUSED, COMPLETED
    val nextEpisodeToAir: Int = 1,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "phase43_serial_continuity")
data class Phase43SerialContinuityEntity(
    @PrimaryKey val serialId: String,
    val characterDnaSummary: String,
    val characterRelationships: String,
    val familyTrees: String,
    val storyTimeline: String,
    val keyLocations: String,
    val importantEventsLog: String,
    val previousEpisodeSummary: String,
    val futureStoryPlans: String,
    val unresolvedMysteries: String,
    val seasonObjectives: String,
    val lastVerifiedEpisodeNumber: Int = 0,
    val contradictionsBlockedCount: Int = 0,
    val updatedAt: Long
)

@Entity(
    tableName = "phase43_serial_episodes",
    indices = [Index(value = ["serialId", "episodeNumber"], unique = true)]
)
data class Phase43SerialEpisodeEntity(
    @PrimaryKey val episodeId: String,
    val serialId: String,
    val seasonNumber: Int,
    val episodeNumber: Int, // 1..1000
    val episodeTitle: String,
    val durationMinutes: Int = 10, // Default 10 min, supports 1..10 min
    val scriptSummary: String,
    val sceneListSummary: String,
    val dialoguePreview: String,
    val currentStageCode: String, // 1 of 12 SerialProductionStage codes
    val videoCompleted: Boolean = false,
    val audioVerified: Boolean = false,
    val dialogueSynced: Boolean = false,
    val subtitlesVerified: Boolean = false,
    val characterConsistencyPassed: Boolean = false,
    val storyContinuityPassed: Boolean = false,
    val technicalPlaybackVerified: Boolean = false,
    val streamingAssetRef: String? = null,
    val streamingAssetVerified: Boolean = false,
    val broadcastStatus: String = "IN_PRODUCTION", // IN_PRODUCTION, QC_FAILED, BUFFER_VERIFIED, BROADCAST_READY, AIRED, RESCHEDULED
    val failureReason: String? = null,
    val retryCount: Int = 0,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun passesAllSevenChecks(): Boolean =
        videoCompleted &&
            audioVerified &&
            dialogueSynced &&
            subtitlesVerified &&
            characterConsistencyPassed &&
            storyContinuityPassed &&
            technicalPlaybackVerified &&
            streamingAssetVerified &&
            !streamingAssetRef.isNullOrBlank()
}

@Entity(
    tableName = "phase43_daily_epg_slots",
    indices = [Index(value = ["broadcastDateIst", "slotIndex"], unique = true)]
)
data class Phase43DailyEpgSlotEntity(
    @PrimaryKey val slotId: String,
    val broadcastDateIst: String, // YYYY-MM-DD in Asia/Kolkata
    val slotIndex: Int, // 0..143 (0 = 06:00-06:10 IST ... 143 = 05:50-06:00 IST)
    val timezoneId: String = "Asia/Kolkata",
    val startTimeIst: String, // e.g., "06:00"
    val endTimeIst: String, // e.g., "06:10"
    val serialId: String,
    val serialTitle: String,
    val episodeId: String?,
    val episodeNumber: Int,
    val languageCode: String,
    val slotStatus: String, // SCHEDULED_VERIFIED, LIVE_NOW, AIRED, BACKUP_FALLBACK_ACTIVE, BLOCKED_UNVERIFIED_ASSET, PAUSED_BY_OWNER
    val isBackupSubstituted: Boolean = false,
    val honestyStatusTag: String, // IMPLEMENTED, TESTED, SIMULATED, NOT CONNECTED, PENDING
    val statusNoteHindi: String,
    val updatedAt: Long
)

@Entity(
    tableName = "phase43_serial_language_versions",
    indices = [Index(value = ["serialId", "languageCode"], unique = true)]
)
data class Phase43SerialLanguageVersionEntity(
    @PrimaryKey val versionId: String,
    val serialId: String,
    val languageCode: String,
    val languageName: String,
    val nativeLabel: String,
    val translationStatus: String, // PENDING, COMPLETED
    val dubbingStatus: String, // PENDING, COMPLETED
    val lipSyncStatus: String, // PENDING, NOT_CONNECTED_GPU, COMPLETED
    val subtitleStatus: String, // PENDING, COMPLETED
    val audioAssetVerified: Boolean = false,
    val subtitleAssetVerified: Boolean = false,
    val videoAssetVerified: Boolean = false,
    val qcPassed: Boolean = false,
    val readyForBroadcast: Boolean = false,
    val regionalSlotTimeIst: String,
    val updatedAt: Long
)

@Entity(tableName = "phase43_serial_network_control")
data class Phase43SerialNetworkControlEntity(
    @PrimaryKey val configId: String = "serial_tv_43_primary",
    val ownerName: String = "Bikash Kumar Naik",
    val businessContactEmail: String = "partnership.bikashaistudio@gmail.com",
    val defaultTimezone: String = "Asia/Kolkata",
    val fullAutonomousModeEnabled: Boolean = true,
    val publishingPaused: Boolean = false,
    val emergencyStopActive: Boolean = false,
    val monthlyExpenseLimitInr: Double = 0.0,
    val verifiedExpensesInr: Double = 0.0,
    val verifiedRevenueInr: Double = 0.0,
    val currentLiveSlotIndex: Int = 0,
    val lastScheduleDateIst: String = "",
    val minEpisodeBufferTarget: Int = 3,
    val continueWatchingSummary: String = "अभी कोई एपिसोड शुरू नहीं हुआ है। नीचे EPG से पहला स्लॉट देखें।",
    val lastDailyReportHindi: String = "दैनिक Serial TV नेटवर्क रिपोर्ट तैयार करने के लिए 'दैनिक IST शेड्यूल चलाएँ' दबाएँ।",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase43_serial_audit_logs")
data class Phase43SerialAuditLogEntity(
    @PrimaryKey val auditId: String,
    val actor: String, // PAABXSTREEM_AI_CEO, BIKASH_AI_CEO, SERIAL_SCHEDULER, CONTINUITY_ENGINE, OWNER_BIKASH_NAIK
    val category: String, // SERIAL_CREATE, CONTINUITY, EPISODE_QC, EPG_SCHEDULE, BACKUP_FALLBACK, RECOVERY, LANGUAGE, OWNER_CONTROL
    val summaryEnglish: String,
    val summaryHindi: String,
    val severity: String, // INFO, WARNING, CRITICAL
    val createdAt: Long
)
