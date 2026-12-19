package com.example.missutoox

import com.example.data.local.MissUTooXAnalyticsRevenueEntity
import com.example.data.local.MissUTooXComplianceRecordEntity
import com.example.data.local.MissUTooXContentItemEntity
import com.example.data.local.MissUTooXDepartmentAuditEntity
import com.example.data.local.MissUTooXDivisionControlEntity
import com.example.data.local.MissUTooXReleaseScheduleEntity
import com.example.data.local.MissUTooXSubscriberAccountEntity
import com.example.data.local.MissUTooXTakedownReportEntity
import com.example.ott40.OttContentFormat

/**
 * MISS U TOO X — Domain Models, Security Boundary Contract, and 13 Integrated Departments.
 *
 * Operates as an independent 18+ Mature Entertainment OTT Business Division inside BIKASH AI STUDIO,
 * strictly isolated from PaAbXstreem (Main OTT) while reusing existing BIKASH AI STUDIO production engines.
 *
 * Google Play & Legal Compliance Policy:
 * Permits legally authorized, non-explicit 18+ / A-Rated / TV-MA mature dramatic entertainment only;
 * strictly rejects underage (<18), non-consensual, copyright-infringing, or sexually explicit content.
 */
object MissUTooXSecurityBoundary {
    const val DIVISION_BOUNDARY_ID = "MISS_U_TOO_X_18PLUS_DIVISION"
    const val PAABXSTREEM_BOUNDARY_ID = "PAABXSTREEM_MAIN_OTT_DIVISION"
    const val MINIMUM_VERIFIED_AGE = 18
    const val HARD_BUDGET_CAP_INR = 0.0

    val SUPPORTED_GLOBAL_LANGUAGES: List<String> = listOf(
        "hi", "en", "or", "bn", "ta", "te", "ml", "kn", "mr",
        "pa", "gu", "es", "fr", "de", "pt", "ja", "ko", "ar"
    )

    val DEFAULT_AUTHORIZED_DUBS: List<String> = listOf("hi", "en", "es", "fr")

    val RESTRICTED_EXPLICIT_MODERATION_TOKENS: Set<String> = setOf(
        "porn", "pornography", "xxx", "hardcore", "explicit sex", "non-consensual",
        "minor", "underage", "teen sex", "illegal", "deepfake without consent",
        "intimate likeness", "revenge porn", "without consent", "unauthorized face"
    )
}

/**
 * All 13 Dedicated Departments of the MISS U TOO X OTT Business Division.
 * Production departments reuse existing BIKASH AI STUDIO engines directly via linked routes
 * rather than duplicating engine code.
 */
enum class MissUTooXDepartment(
    val number: Int,
    val code: String,
    val titleEnglish: String,
    val titleHindi: String,
    val reusedStudioEngineRoute: String,
    val responsibility: String
) {
    MISS_U_TOO_X_AI_CEO(
        1, "MUTX_01_AI_CEO", "Miss U Too X AI CEO", "मिस यू टू एक्स AI CEO",
        "SUPREME_AI_CEO",
        "Independent division orchestration reporting to BIKASH AI STUDIO Supreme AI CEO."
    ),
    MATURE_ENTERTAINMENT_CONTENT_MGMT(
        2, "MUTX_02_CONTENT_MGMT", "18+ Mature Content Management", "18+ मनोरंजन कंटेंट प्रबंधन",
        "MISS_U_TOO_X_OTT",
        "Isolated 18+ / A-rated mature catalog curation, metadata, and strict separation from PaAbXstreem."
    ),
    AI_CREATIVE_PRODUCTION(
        3, "MUTX_03_CREATIVE_PROD", "AI Creative Production", "AI क्रिएटिव प्रोडक्शन",
        "STORY_TO_MOVIE_STUDIO",
        "Reuses BIKASH AI STUDIO Story, Screenplay, and Character DNA engines for 18+ dramatic scripts."
    ),
    AI_VIDEO_PRODUCTION(
        4, "MUTX_04_VIDEO_PROD", "AI Video Production", "AI वीडियो प्रोडक्शन",
        "PHASE23_VIDEO_ENGINE",
        "Reuses existing Tier 3.2 Movie Factory & Tier 2 Free GPU video adapters without duplication."
    ),
    AI_CINEMATOGRAPHY(
        5, "MUTX_05_CINEMATOGRAPHY", "AI Cinematography", "AI सिनेमैटोग्राफी",
        "VISUAL_PRODUCTION_STUDIO",
        "Reuses existing Visual Production Studio camera grammar, lighting & storyboard locks."
    ),
    AI_MUSIC_AND_VFX(
        6, "MUTX_06_MUSIC_VFX", "AI Music & VFX", "AI संगीत एवं VFX",
        "VFX_CONTROL_ROOM",
        "Reuses existing Music/Sound Studio and VFX Control Room pipelines."
    ),
    AI_EDITING(
        7, "MUTX_07_EDITING", "AI Editing", "AI एडिटिंग व रेंडरिंग",
        "POST_PRODUCTION_STUDIO",
        "Reuses existing Timeline Editor, Color LUT, SRT Localization, and Media3 H.264/AAC renderer."
    ),
    CONTENT_QUALITY_CONTROL(
        8, "MUTX_08_QUALITY_CONTROL", "Content Quality Control", "स्वचालित गुणवत्ता जांच (QC)",
        "AUTONOMOUS_QA_CENTER",
        "Automated 9-point production QC, container integrity, and continuity gating before transfer."
    ),
    LEGAL_AND_CONSENT_VERIFICATION(
        9, "MUTX_09_LEGAL_CONSENT", "Legal & Consent Verification", "कानूनी एवं सहमति सत्यापन",
        "LEGAL_MAYAVI_STUDIO",
        "Mandatory 18+ performer age check, signed informed consent SHA-256, copyright & regional compliance."
    ),
    OTT_STREAMING_MANAGEMENT(
        10, "MUTX_10_STREAMING_MGMT", "OTT Streaming Management", "OTT स्ट्रीमिंग प्रबंधन",
        "MISS_U_TOO_X_OTT",
        "Isolated HLS/DASH streaming manifest config, DRM/age-gate rules & Media3 playback readiness."
    ),
    GLOBAL_MARKETING(
        11, "MUTX_11_GLOBAL_MARKETING", "Global Marketing", "अंतरराष्ट्रीय मार्केटिंग",
        "MARKETING_REVENUE_CENTER",
        "Compliant age-gated international launch campaigns, trailers, and 12-language localization."
    ),
    REVENUE_MANAGEMENT(
        12, "MUTX_12_REVENUE_MGMT", "Revenue Management", "रेवेन्यू एवं सब्सक्रिप्शन प्रबंधन",
        "FINANCE_CEO_CENTER",
        "Separate SVOD/PPV/VIP revenue ledger, ₹0.00 cost guard, and Owner financial approval gates."
    ),
    AUTOMATIC_RELEASE_SCHEDULER(
        13, "MUTX_13_RELEASE_SCHEDULER", "Automatic Release Scheduler", "ऑटोमैटिक रिलीज़ शेड्यूलर",
        "GLOBAL_PREMIERE_CENTER",
        "Automated timezone-aware OTT premiere scheduling unlocked only after Owner Approval."
    )
}

data class MissUTooXTransferRequest(
    val title: String,
    val storyConcept: String,
    val genre: String = "18+ Mature Noir Thriller",
    val format: OttContentFormat = OttContentFormat.WEB_SERIES,
    val primaryLanguageCode: String = "hi",
    val approximateDurationMinutes: Int = 18,
    val performerName: String,
    val performerAgeYears: Int,
    val idVerificationRef: String,
    val informedConsentSigned: Boolean,
    val copyrightClearanceRef: String,
    val copyrightVerified: Boolean,
    val allowedRegions: List<String> = listOf("IN", "US", "GB", "CA", "AU", "DE", "JP"),
    val scheduledPremiereUtcIso: String = "2026-12-25T18:30:00Z",
    val estimatedCostInr: Double = 0.0,
    val ownerApprovedFinance: Boolean = false
)

data class MissUTooXComplianceEvaluation(
    val ageVerificationPassed: Boolean,
    val informedConsentPassed: Boolean,
    val copyrightVerified: Boolean,
    val moderationPassed: Boolean,
    val regionalLegalCompliant: Boolean,
    val allGatesPassed: Boolean,
    val moderationVerdict: String,
    val detailSummary: String
)

data class MissUTooXComponentReadiness(
    val completed: List<String>,
    val pending: List<String>,
    val blocked: List<String>,
    val unconfigured: List<String>
)

data class MissUTooXDivisionSnapshot(
    val control: MissUTooXDivisionControlEntity,
    val departments: List<MissUTooXDepartment>,
    val contentLibrary: List<MissUTooXContentItemEntity>,
    val complianceRecords: List<MissUTooXComplianceRecordEntity>,
    val subscribers: List<MissUTooXSubscriberAccountEntity>,
    val releaseSchedules: List<MissUTooXReleaseScheduleEntity>,
    val analyticsRecords: List<MissUTooXAnalyticsRevenueEntity>,
    val recentAudits: List<MissUTooXDepartmentAuditEntity>,
    val readiness: MissUTooXComponentReadiness,
    val takedownReports: List<MissUTooXTakedownReportEntity> = emptyList()
)
