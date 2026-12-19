package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "m51_cinema_brain_ledgers",
    indices = [
        Index(value = ["projectId"], unique = true),
        Index(value = ["updatedAt"])
    ]
)
data class M51CinemaBrainLedgerEntity(
    @PrimaryKey val ledgerId: String,
    val projectId: String,
    val title: String,
    val syncedFacetsCsv: String,
    val continuityScorePercent: Int,
    val continuityIssuesJson: String,
    val sharedMemoryVersion: Int,
    val realityStatus: String,
    val evidenceSummary: String,
    val updatedAt: Long
)

@Entity(
    tableName = "m52_movie_pipeline_runs",
    indices = [
        Index(value = ["projectId"]),
        Index(value = ["releaseState"]),
        Index(value = ["updatedAt"])
    ]
)
data class M52MoviePipelineRunEntity(
    @PrimaryKey val runId: String,
    val projectId: String,
    val title: String,
    val genre: String,
    val styleFamily: String,
    val languageCode: String,
    val completedStepsCount: Int,
    val completedStepsCsv: String,
    val ownerDirectionApproved: Boolean,
    val realVideoRendered: Boolean,
    val playbackVerified: Boolean,
    val completedMovieClaimPermitted: Boolean,
    val releaseState: String,
    val realityStatus: String,
    val mp4Path: String?,
    val mp4Sha256: String?,
    val honestSummary: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "m54_song_productions",
    indices = [
        Index(value = ["languageCode"]),
        Index(value = ["createdAt"])
    ]
)
data class M54SongProductionEntity(
    @PrimaryKey val songId: String,
    val title: String,
    val languageCode: String,
    val songTypeCode: String,
    val lyricsSnippet: String,
    val completedWorkflowsCsv: String,
    val audioWavPath: String?,
    val audioSha256: String?,
    val commercialLicenseVerified: Boolean,
    val voiceCloningAuthorized: Boolean,
    val musicVideoStatus: String,
    val overallStatus: String,
    val evidenceSummary: String,
    val createdAt: Long
)

@Entity(
    tableName = "m58_localization_packages",
    indices = [
        Index(value = ["projectId"]),
        Index(value = ["languageCode"])
    ]
)
data class M58LocalizationPackageEntity(
    @PrimaryKey val packageId: String,
    val projectId: String,
    val languageCode: String,
    val languageName: String,
    val localizedTitle: String,
    val localizedDescription: String,
    val srtContentSample: String,
    val srtValid: Boolean,
    val dubbingScriptReady: Boolean,
    val qualityCheckPassed: Boolean,
    val regionalRatingCode: String,
    val updatedAt: Long
)

@Entity(
    tableName = "m62_qc16_reports",
    indices = [
        Index(value = ["projectId"]),
        Index(value = ["auditedAt"])
    ]
)
data class M62Qc16ReportEntity(
    @PrimaryKey val reportId: String,
    val projectId: String,
    val passedCount: Int,
    val totalChecks: Int,
    val failedDimensionsCsv: String,
    val autoRepairTasksCreated: Int,
    val releasePermitted: Boolean,
    val realityStatus: String,
    val summary: String,
    val auditedAt: Long
)

@Entity(
    tableName = "m64_release_acceptances",
    indices = [
        Index(value = ["projectId"], unique = true),
        Index(value = ["currentState"])
    ]
)
data class M64ReleaseAcceptanceEntity(
    @PrimaryKey val acceptanceId: String,
    val projectId: String,
    val filmTitle: String,
    val currentState: String,
    val passedChecksCount: Int,
    val failedChecksCsv: String,
    val readyForLiveRelease: Boolean,
    val blockerReason: String,
    val updatedAt: Long
)

@Entity(
    tableName = "p66_zero_bug_audits",
    indices = [
        Index(value = ["auditedAt"])
    ]
)
data class P66ZeroBugAuditEntity(
    @PrimaryKey val auditId: String,
    val verifiedCount: Int,
    val blockedOrPendingCount: Int,
    val failedCount: Int,
    val totalDimensions: Int,
    val criticalBugsOpenCount: Int,
    val zeroKnownCriticalBugsCertified: Boolean,
    val repairTasksCreatedCount: Int,
    val dimensionStatusesJson: String,
    val honestScopeNote: String,
    val auditedAt: Long
)
