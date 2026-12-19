package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Phase 12 Module 8: User-scoped & project-scoped credit ledger with reservation support
 * and explicit backend payment verification status.
 */
@Entity(tableName = "phase12_credit_ledger")
data class CreditLedgerEntity(
    @PrimaryKey val entryId: String,
    val userId: String,
    val projectId: String,
    val actionType: String, // RESERVE, CONSUME, REFUND, TOPUP_LOCAL, ADMIN_ADJUST, RELEASE_RESERVATION
    val amount: Int,
    val reservedDelta: Int = 0,
    val balanceAfter: Int,
    val reservedAfter: Int,
    val description: String,
    val relatedJobId: String? = null,
    val userConfirmed: Boolean = false,
    val backendBillingVerified: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Phase 12 Module 10: Persistent Studio Notification & Alert Center across all 8 required triggers.
 */
@Entity(tableName = "phase12_notifications")
data class StudioNotificationEntity(
    @PrimaryKey val notificationId: String,
    val userId: String,
    val projectId: String,
    val triggerType: String, // GENERATION_COMPLETED, VIDEO_FAILED, RENDERING_COMPLETED, PRODUCTION_PAUSED, PROVIDER_UNAVAILABLE, STORAGE_WARNING, CREDIT_WARNING, USER_APPROVAL_REQUIRED
    val severity: String,    // INFO, WARNING, CRITICAL
    val title: String,
    val message: String,
    val isRead: Boolean = false,
    val dispatchedToSystem: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Phase 12 Module 9 & 11: Security Audit Log & Safe Error Telemetry (secrets/keys always redacted).
 */
@Entity(tableName = "phase12_security_audit_logs")
data class SecurityAuditLogEntity(
    @PrimaryKey val logId: String,
    val userId: String,
    val actorRole: String, // ADMIN, CREATOR, GUEST
    val action: String,
    val targetResource: String,
    val sanitizedDetail: String,
    val outcome: String, // ALLOWED, DENIED_RBAC, RATE_LIMITED, VALIDATION_ERROR, ERROR
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Phase 12 Module 5: Extended Master Asset Catalog metadata covering all 13 asset categories,
 * rename overrides, real file sizes, and version history metadata.
 */
@Entity(tableName = "phase12_asset_catalog")
data class AssetCatalogMetadataEntity(
    @PrimaryKey val assetId: String,
    val projectId: String,
    val userId: String,
    val assetCategory: String, // 13 categories: CHARACTER_REFERENCE, CHARACTER_PORTRAIT, LOCATION_CONCEPT, BACKGROUND_IMAGE, STORYBOARD_FRAME, GENERATED_IMAGE, GENERATED_VIDEO, DIALOGUE_AUDIO, VOICE_PROFILE, MUSIC_TRACK, SOUND_EFFECT, VFX_ASSET, FINAL_MOVIE_EXPORT
    val displayName: String,
    val fileUri: String,
    val fileSizeBytes: Long = 0L,
    val versionNumber: Int = 1,
    val versionHistorySummary: String = "v1 initial",
    val updatedAt: Long = System.currentTimeMillis()
)
