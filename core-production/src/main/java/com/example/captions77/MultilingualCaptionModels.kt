package com.example.captions77

/**
 * Data models for the Supreme Multilingual Caption & AI Performance Engine (Module 77).
 * Strictly preserves ZERO_COST_CAP = ₹0.00 and zero-fabrication honesty rules.
 */
enum class CaptionLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val isRtl: Boolean = false
) {
    HINDI("hi", "Hindi", "हिन्दी"),
    ENGLISH("en", "English", "English"),
    ODIA("or", "Odia", "ଓଡ଼ିଆ"),
    KOREAN("ko", "Korean", "한국어"),
    JAPANESE("ja", "Japanese", "日本語"),
    CHINESE("zh", "Chinese", "中文"),
    SPANISH("es", "Spanish", "Español"),
    FRENCH("fr", "French", "Français"),
    ARABIC("ar", "Arabic", "العربية", isRtl = true);

    companion object {
        fun fromCode(code: String): CaptionLanguage? =
            entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
    }
}

enum class SubtitleExportFormat(val extension: String, val label: String) {
    SRT("srt", "SubRip (.srt)"),
    VTT("vtt", "WebVTT (.vtt)"),
    TTML("ttml", "TTML XML (.ttml)"),
    ASS("ass", "SubStation Alpha (.ass)")
}

enum class SocialPlatform(val displayName: String, val maxCaptionChars: Int) {
    YOUTUBE("YouTube", 5000),
    INSTAGRAM("Instagram", 2200),
    FACEBOOK("Facebook", 5000),
    TIKTOK("TikTok", 2200),
    X("X", 280)
}

enum class CaptionJobStatus(val label: String) {
    QUEUED("QUEUED"),
    RUNNING("RUNNING"),
    CHECKPOINTED("CHECKPOINTED"),
    COMPLETED("COMPLETED"),
    FAILED("FAILED"),
    BLOCKED_NO_AUTH("BLOCKED_NO_AUTH")
}

enum class QcSeverity(val label: String) {
    INFO("INFO"),
    WARNING("WARNING"),
    ERROR("ERROR")
}

data class SubtitleCue(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val speaker: String = "",
    val languageCode: String = "und",
    val confidence: Float? = null
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
    val charCount: Int get() = text.replace("\n", "").length
    val charsPerSecond: Double
        get() = if (durationMs <= 0L) 0.0 else charCount / (durationMs / 1000.0)
}

data class SubtitleTrack(
    val trackId: String,
    val title: String,
    val languageCode: String,
    val languageName: String,
    val cues: List<SubtitleCue>,
    val sourceMethod: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val isRtl: Boolean = CaptionLanguage.fromCode(languageCode)?.isRtl == true
)

data class SubtitleQcIssue(
    val cueIndex: Int,
    val code: String,
    val severity: QcSeverity,
    val message: String
)

data class SubtitleQcReport(
    val languageCode: String,
    val totalCues: Int,
    val errorCount: Int,
    val warningCount: Int,
    val maxCharsPerSecond: Double,
    val averageCharsPerSecond: Double,
    val totalDurationMs: Long,
    val encodingValid: Boolean,
    val timingValid: Boolean,
    val parityMatchesSource: Boolean,
    val issues: List<SubtitleQcIssue>
) {
    val passed: Boolean get() = errorCount == 0 && encodingValid && timingValid
}

data class SocialCaptionBundle(
    val platform: SocialPlatform,
    val languageCode: String,
    val title: String,
    val caption: String,
    val description: String,
    val hashtags: List<String>,
    val keywords: List<String>,
    val promotionalAdCopy: String,
    val generatedByModel: String,
    val characterCount: Int = caption.length,
    val withinPlatformLimit: Boolean = caption.length <= platform.maxCaptionChars
)

/**
 * Strictly honest analytics record. External platforms remain NOT_CONNECTED with zero values
 * until real OAuth 2.0 platform analytics APIs return verified data.
 */
data class PlatformAnalyticsSnapshot(
    val platform: SocialPlatform,
    val connectionStatus: String = "NOT_CONNECTED",
    val accountAuthorized: Boolean = false,
    val views: Long = 0L,
    val watchTimeMinutes: Double = 0.0,
    val audienceRetentionPercent: Double? = null,
    val engagementRatePercent: Double? = null,
    val shares: Long = 0L,
    val comments: Long = 0L,
    val clickThroughRatePercent: Double? = null,
    val genuineDownloads: Long = 0L,
    val subscriptionConversions: Long = 0L,
    val verifiedRevenueInr: Double = 0.0,
    val adSpendInr: Double = 0.0,
    val blockerReason: String = "Authorized platform OAuth 2.0 analytics API not connected."
)

data class PerformanceOptimizationReport(
    val status: String,
    val hasLiveVerifiedAnalytics: Boolean,
    val successfulLanguages: List<String>,
    val captionRecommendations: List<String>,
    val titleAndThumbnailRecommendations: List<String>,
    val scheduleRecommendations: List<String>,
    val costInr: Double = 0.0,
    val generatedAtMs: Long = System.currentTimeMillis()
)

data class AudioExtractionResult(
    val success: Boolean,
    val outputFilePath: String? = null,
    val mimeType: String? = null,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val hasAudioTrack: Boolean = false,
    val message: String
)

data class CaptionCheckpoint(
    val jobId: String,
    val projectId: String,
    val status: CaptionJobStatus,
    val sourceLanguage: String,
    val completedLanguages: List<String>,
    val exportedFiles: List<String>,
    val lastError: String? = null,
    val costInr: Double = 0.0,
    val updatedAtMs: Long = System.currentTimeMillis()
)
