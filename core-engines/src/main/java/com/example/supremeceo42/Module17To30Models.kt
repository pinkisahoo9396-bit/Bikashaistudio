package com.example.supremeceo42

import com.example.data.local.Ent17To30DepartmentDispatchEntity
import com.example.data.local.Ent17To30ProductionOrderEntity
import com.example.data.local.Ent17To30PromoCampaignEntity
import com.example.data.local.Ent17To30Qc14AuditEntity
import com.example.data.local.Ent17To30ReleaseCalendarEntity
import com.example.data.local.Ent17To30ResourceAllocationEntity
import com.example.data.local.Ent17To30RevenueIntelligenceEntity
import com.example.missutoox.MissUTooXSecurityBoundary
import com.example.ott40.OttContentFormat
import com.example.tier3.brain.BrainDepartmentId

/**
 * MODULES 17 TO 30 — UNIFIED GLOBAL AUTONOMOUS ENTERTAINMENT INDUSTRY DOMAIN MODELS.
 */

// ==================== M17: ALL 22 AUTONOMOUS CONTENT PRODUCTION CATEGORIES ====================

enum class EntertainmentContentCategory(
    val number: Int,
    val code: String,
    val displayEnglish: String,
    val displayHindi: String,
    val ottFormat: OttContentFormat,
    val styleCategory: String,
    val defaultGenre: String,
    val defaultDurationMinutes: Int,
    val isSerialCadence: Boolean = false,
    val isAgeRestricted18Plus: Boolean = false
) {
    FEATURE_FILMS(1, "FEATURE_FILMS", "Feature Films", "फ़ीचर फ़िल्में", OttContentFormat.FEATURE_FILM, "ORIGINAL", "Cinematic Drama", 120),
    HOLLYWOOD_FILMS(2, "HOLLYWOOD_FILMS", "Hollywood-style Films", "हॉलीवुड स्टाइल फ़िल्में", OttContentFormat.FEATURE_FILM, "HOLLYWOOD", "Global Theatrical Epic", 130),
    BOLLYWOOD_FILMS(3, "BOLLYWOOD_FILMS", "Bollywood-style Films", "बॉलीवुड स्टाइल फ़िल्में", OttContentFormat.FEATURE_FILM, "BOLLYWOOD", "Musical Family Drama", 135),
    TELEVISION_SERIALS(4, "TELEVISION_SERIALS", "Television Serials", "टीवी सीरियल", OttContentFormat.DAILY_SERIAL, "REGIONAL", "Family Saga", 20, isSerialCadence = true),
    WEB_SERIES(5, "WEB_SERIES", "Web Series", "वेब सीरीज़", OttContentFormat.WEB_SERIES, "ORIGINAL", "Prestige Drama", 45, isSerialCadence = true),
    MICRO_DRAMAS(6, "MICRO_DRAMAS", "Micro Dramas", "माइक्रो ड्रामा", OttContentFormat.MICRO_DRAMA, "ORIGINAL", "High-Hook Cliffhanger", 10, isSerialCadence = true),
    SHORT_FILMS(7, "SHORT_FILMS", "Short Films", "शॉर्ट फ़िल्में", OttContentFormat.SHORT_FILM, "ORIGINAL", "Festival Short", 18),
    DAILY_OTT_EPISODES(8, "DAILY_OTT_EPISODES", "Daily OTT Episodes", "दैनिक OTT एपिसोड", OttContentFormat.DAILY_SERIAL, "ORIGINAL", "Daily Drama", 15, isSerialCadence = true),
    MINI_SERIES(9, "MINI_SERIES", "Mini Series", "मिनी सीरीज़", OttContentFormat.MINI_SERIES, "ORIGINAL", "Limited Series", 30, isSerialCadence = true),
    ANTHOLOGY_SERIES(10, "ANTHOLOGY_SERIES", "Anthology Series", "एंथोलॉजी सीरीज़", OttContentFormat.MINI_SERIES, "ORIGINAL", "Anthology", 30, isSerialCadence = true),
    DOCUMENTARIES(11, "DOCUMENTARIES", "Documentaries", "डॉक्यूमेंट्री", OttContentFormat.DOCUMENTARY, "ORIGINAL", "Documentary", 50),
    ANIMATION_FILMS(12, "ANIMATION_FILMS", "Animation Films", "एनीमेशन फ़िल्में", OttContentFormat.ANIMATED_ENTERTAINMENT, "ORIGINAL", "Animated Adventure", 90),
    FANTASY_SERIES(13, "FANTASY_SERIES", "Fantasy Series", "फैंटेसी सीरीज़", OttContentFormat.WEB_SERIES, "HOLLYWOOD", "High Fantasy", 45, isSerialCadence = true),
    MYTHOLOGICAL(14, "MYTHOLOGICAL", "Mythological Entertainment", "पौराणिक मनोरंजन", OttContentFormat.FEATURE_FILM, "BOLLYWOOD", "Mythological Epic", 110),
    HORROR_THRILLER(15, "HORROR_THRILLER", "Horror & Thriller", "हॉरर व थ्रिलर", OttContentFormat.FEATURE_FILM, "ORIGINAL", "Supernatural Thriller", 105),
    ACTION_ADVENTURE(16, "ACTION_ADVENTURE", "Action & Adventure", "एक्शन व एडवेंचर", OttContentFormat.FEATURE_FILM, "HOLLYWOOD", "Action Adventure", 115),
    ROMANCE_LOVE(17, "ROMANCE_LOVE", "Romance & Love Stories", "रोमांस व प्रेम कहानियाँ", OttContentFormat.FEATURE_FILM, "BOLLYWOOD", "Romantic Drama", 110),
    DARK_FANTASY(18, "DARK_FANTASY", "Dark Fantasy", "डार्क फैंटेसी", OttContentFormat.WEB_SERIES, "ORIGINAL", "Dark Fantasy", 45, isSerialCadence = true),
    ZOMBIE_POST_APOCALYPTIC(19, "ZOMBIE_POST_APOCALYPTIC", "Zombie & Post-Apocalyptic", "ज़ॉम्बी व पोस्ट-एपोकैलिप्टिक", OttContentFormat.FEATURE_FILM, "HOLLYWOOD", "Post-Apocalyptic Survival", 110),
    SCIENCE_FICTION(20, "SCIENCE_FICTION", "Science Fiction", "साइंस फ़िक्शन", OttContentFormat.FEATURE_FILM, "HOLLYWOOD", "Sci-Fi", 125),
    MYSTERY_CRIME(21, "MYSTERY_CRIME", "Mystery & Crime Dramas", "मिस्ट्री व क्राइम ड्रामा", OttContentFormat.WEB_SERIES, "ORIGINAL", "Crime Mystery", 40, isSerialCadence = true),
    LAWFUL_MATURE_18_PLUS(22, "LAWFUL_MATURE_18_PLUS", "Lawful Age-Restricted 18+ (MISS U TOO X)", "कानूनी 18+ वयस्क मनोरंजन (MISS U TOO X)", OttContentFormat.WEB_SERIES, "ORIGINAL", "18+ Mature Noir Thriller", 30, isSerialCadence = false, isAgeRestricted18Plus = true);

    val targetDivisionBoundaryId: String
        get() = if (isAgeRestricted18Plus) {
            MissUTooXSecurityBoundary.DIVISION_BOUNDARY_ID
        } else {
            MissUTooXSecurityBoundary.PAABXSTREEM_BOUNDARY_ID
        }
}

// ==================== M18: ONE-CLICK CHARACTER-TO-MOVIE (PHOTO INPUT & 28 STEPS) ====================

data class CharacterReferencePhotoInput(
    val characterName: String,
    val photoUri: String,
    val consentConfirmed: Boolean,
    val rightsConfirmed: Boolean,
    val isRealPersonLikeness: Boolean = true,
    val subjectIsMinor: Boolean = false,
    val intimateOrNonConsensualLikeness: Boolean = false,
    val visualNotes: String = "",
    val costumeNotes: String = "Heroic cinematic costume continuity lock",
    val voiceProfileHint: String = "Clear expressive cinematic voice"
)

data class CharacterToMovieRequest(
    val title: String,
    val storyConcept: String = "",
    val directionNotes: String = "",
    val category: EntertainmentContentCategory = EntertainmentContentCategory.FEATURE_FILMS,
    val primaryLanguageCode: String = "hi",
    val targetDurationMinutes: Int = category.defaultDurationMinutes,
    val characterPhotos: List<CharacterReferencePhotoInput> = emptyList(),
    val performerAgeYears: Int = 24,
    val performerIdRef: String = "VERIFIED_ADULT_STUDIO_TALENT",
    val copyrightClearanceRef: String = "ORIGINAL_BIKASH_AI_STUDIO_IP",
    val estimatedCostInr: Double = 0.0,
    val ownerApprovedPaidSpend: Boolean = false
)

enum class CharacterToMovieStep28(
    val stepNumber: Int,
    val code: String,
    val title: String,
    val department: UnifiedDepartment22
) {
    STEP_01_STORY(1, "STORY", "Story Creation", UnifiedDepartment22.STORY),
    STEP_02_SCREENPLAY(2, "SCREENPLAY", "Screenplay Generation", UnifiedDepartment22.SCREENPLAY),
    STEP_03_BREAKDOWN(3, "BREAKDOWN", "Scene Breakdown", UnifiedDepartment22.SCREENPLAY),
    STEP_04_CHARACTER_DNA(4, "CHARACTER_DNA", "Character DNA Generation", UnifiedDepartment22.CHARACTER_DNA),
    STEP_05_FACE_APPEARANCE_LOCK(5, "FACE_APPEARANCE_LOCK", "Face & Appearance Lock", UnifiedDepartment22.CHARACTER_DNA),
    STEP_06_COSTUME_DESIGN(6, "COSTUME_DESIGN", "Costume & Wardrobe Design", UnifiedDepartment22.CHARACTER_DNA),
    STEP_07_VOICE_ASSIGNMENT(7, "VOICE_ASSIGNMENT", "Voice Profile Assignment", UnifiedDepartment22.VOICE),
    STEP_08_DIALOGUE_SCRIPT(8, "DIALOGUE_SCRIPT", "Multilingual Dialogue", UnifiedDepartment22.ACTING),
    STEP_09_STORYBOARD(9, "STORYBOARD", "Storyboard Framing", UnifiedDepartment22.CINEMATOGRAPHY),
    STEP_10_SHOT_LIST(10, "SHOT_LIST", "Shot List Planning", UnifiedDepartment22.CINEMATOGRAPHY),
    STEP_11_CAMERA_ANGLES(11, "CAMERA_ANGLES", "Camera Angles & Lenses", UnifiedDepartment22.CINEMATOGRAPHY),
    STEP_12_LIGHTING(12, "LIGHTING", "Lighting Choreography", UnifiedDepartment22.CINEMATOGRAPHY),
    STEP_13_LOCATION_DESIGN(13, "LOCATION_DESIGN", "Location & Set Design", UnifiedDepartment22.AI_IMAGE),
    STEP_14_ACTING_MOTION(14, "ACTING_MOTION", "Acting & Motion Capture", UnifiedDepartment22.MOTION_CAPTURE),
    STEP_15_VIDEO_GENERATION(15, "VIDEO_GENERATION", "AI Video Generation", UnifiedDepartment22.AI_VIDEO),
    STEP_16_AI_VOICE(16, "AI_VOICE", "AI Voice Synthesis", UnifiedDepartment22.VOICE),
    STEP_17_LIP_SYNC(17, "LIP_SYNC", "Lip-Sync Alignment", UnifiedDepartment22.ACTING),
    STEP_18_MUSIC_SCORE(18, "MUSIC_SCORE", "Original Music Score", UnifiedDepartment22.MUSIC),
    STEP_19_SFX(19, "SFX", "Sound Effects & Foley", UnifiedDepartment22.SOUND),
    STEP_20_VFX_CGI(20, "VFX_CGI", "VFX & CGI Compositing", UnifiedDepartment22.VFX),
    STEP_21_EDITING(21, "EDITING", "Timeline Editing", UnifiedDepartment22.EDITING),
    STEP_22_COLOR_GRADING(22, "COLOR_GRADING", "Cinema Color Grading", UnifiedDepartment22.EDITING),
    STEP_23_AUDIO_MIXING(23, "AUDIO_MIXING", "Ducked Audio Mixing", UnifiedDepartment22.SOUND),
    STEP_24_FINAL_RENDER(24, "FINAL_RENDER", "H.264/AAC MP4 Rendering", UnifiedDepartment22.RENDERING),
    STEP_25_QUALITY_CONTROL(25, "QUALITY_CONTROL", "14-Point Quality Control", UnifiedDepartment22.QA),
    STEP_26_LOCALIZATION(26, "LOCALIZATION", "18+ Language Localization", UnifiedDepartment22.LOCALIZATION),
    STEP_27_OTT_PACKAGING(27, "OTT_PACKAGING", "OTT Packaging & Manifest", UnifiedDepartment22.OTT_DISTRIBUTION),
    STEP_28_RELEASE_SCHEDULING(28, "RELEASE_SCHEDULING", "Global Release Scheduling", UnifiedDepartment22.MARKETING)
}

// ==================== M19: DAILY AUTONOMOUS SERIAL & MICRO DRAMA FACTORY ====================

data class DailyFactorySlotSpec(
    val slotOrder: Int,
    val startTimeIst: String,
    val slotCategoryLabel: String,
    val format: OttContentFormat,
    val durationMinutes: Int
)

object DailyFactoryProgrammingLineup {
    val SUPPORTED_EPISODE_DURATIONS_MIN = listOf(10, 15, 20, 30, 45)

    val DEFAULT_0600_AM_LINEUP: List<DailyFactorySlotSpec> = listOf(
        DailyFactorySlotSpec(1, "06:00", "Serial A (Family Saga)", OttContentFormat.DAILY_SERIAL, 10),
        DailyFactorySlotSpec(2, "06:10", "Serial B (Sci-Fi Horizon)", OttContentFormat.DAILY_SERIAL, 15),
        DailyFactorySlotSpec(3, "06:20", "Serial C (Mythological Epic)", OttContentFormat.DAILY_SERIAL, 20),
        DailyFactorySlotSpec(4, "06:30", "Micro Drama (10m Cliffhanger)", OttContentFormat.MICRO_DRAMA, 10),
        DailyFactorySlotSpec(5, "06:40", "Web Series (Prestige Hour)", OttContentFormat.WEB_SERIES, 30)
    )
}

// ==================== M21: 14 PROMO DELIVERABLES & PLATFORMS ====================

enum class PromoDeliverableType(val number: Int, val code: String, val title: String) {
    FIRST_LOOK(1, "FIRST_LOOK", "First Look"),
    CHARACTER_POSTERS(2, "CHARACTER_POSTERS", "Character Posters"),
    MOTION_POSTERS(3, "MOTION_POSTERS", "Motion Posters"),
    GLIMPSES(4, "GLIMPSES", "Glimpses"),
    FIRST_TEASER(5, "FIRST_TEASER", "First Teaser"),
    OFFICIAL_TEASER(6, "OFFICIAL_TEASER", "Official Teaser"),
    OFFICIAL_TRAILER(7, "OFFICIAL_TRAILER", "Official Trailer"),
    FINAL_TRAILER(8, "FINAL_TRAILER", "Final Trailer"),
    BTS_VIDEOS(9, "BTS_VIDEOS", "Behind-The-Scenes (BTS) Videos"),
    CHARACTER_INTROS(10, "CHARACTER_INTROS", "Character Introductions"),
    MUSIC_PREVIEWS(11, "MUSIC_PREVIEWS", "Music Previews"),
    RELEASE_COUNTDOWN(12, "RELEASE_COUNTDOWN", "Release Countdown"),
    PREMIERE_ANNOUNCEMENTS(13, "PREMIERE_ANNOUNCEMENTS", "Premiere Announcements"),
    POST_RELEASE_HIGHLIGHTS(14, "POST_RELEASE_HIGHLIGHTS", "Post-Release Highlights")
}

enum class PromoPlatformTarget(val code: String, val displayName: String, val apiIntegrationNote: String) {
    YOUTUBE("YOUTUBE", "YouTube", "Official YouTube Data API v3 OAuth"),
    INSTAGRAM("INSTAGRAM", "Instagram", "Official Meta Graph API OAuth"),
    FACEBOOK("FACEBOOK", "Facebook", "Official Meta Pages/Marketing API"),
    X_TWITTER("X_TWITTER", "X (Twitter)", "Official X API v2 OAuth 2.0"),
    OFFICIAL_OTT_WEB("OFFICIAL_OTT_WEB", "Official OTT Website", "PaAbXstreem / MISS U TOO X Web Hub"),
    PARTNER_CHANNELS("PARTNER_CHANNELS", "Authorized Partner Channels", "Signed Partner Syndication Feeds")
}

// ==================== M22: 10-STEP MULTILINGUAL LOCALIZATION ====================

enum class Localization10StepStage(val stepNumber: Int, val code: String, val title: String) {
    SCRIPT_TRANSLATION(1, "SCRIPT_TRANSLATION", "Script Translation"),
    CULTURAL_ADAPTATION(2, "CULTURAL_ADAPTATION", "Cultural Adaptation"),
    DIALOGUE_TIMING(3, "DIALOGUE_TIMING", "Dialogue Timing Match"),
    AI_VOICE_GENERATION(4, "AI_VOICE_GENERATION", "AI Voice Generation"),
    EMOTION_PRESERVATION(5, "EMOTION_PRESERVATION", "Emotion & Tone Preservation"),
    LIP_SYNC_ALIGNMENT(6, "LIP_SYNC_ALIGNMENT", "Lip-Sync Alignment"),
    SUBTITLE_GENERATION(7, "SUBTITLE_GENERATION", "Subtitle Generation (SRT/VTT)"),
    SUBTITLE_SYNC_CHECK(8, "SUBTITLE_SYNC_CHECK", "Subtitle Sync Verification"),
    AUDIO_MIX_ADAPTATION(9, "AUDIO_MIX_ADAPTATION", "Audio Mix Adaptation"),
    LOCALIZATION_QC_LOCK(10, "LOCALIZATION_QC_LOCK", "QC Gate Verification")
}

// ==================== M24: REPORTING & TAKEDOWN WORKFLOW ====================

enum class MissUTooXTakedownReason(val code: String, val label: String) {
    NON_CONSENSUAL_LIKENESS("NON_CONSENSUAL_LIKENESS", "Unauthorized / Non-Consensual Likeness"),
    MINOR_SAFETY_RISK("MINOR_SAFETY_RISK", "Suspected Minor / Underage Violation"),
    COPYRIGHT_DMCA("COPYRIGHT_DMCA", "Copyright / IP Infringement Claim"),
    EXPLICIT_VIOLATION("EXPLICIT_VIOLATION", "Policy-Prohibited Explicit Content"),
    PRIVACY_REQUEST("PRIVACY_REQUEST", "Performer Privacy / Consent Revocation")
}

// ==================== M25: AD COMPLIANCE ====================

data class AdCampaignComplianceEvaluation(
    val copyrightChecked: Boolean,
    val privacyChecked: Boolean,
    val ageGateChecked: Boolean,
    val adDisclosureChecked: Boolean,
    val regionalAdLawChecked: Boolean,
    val budgetApproved: Boolean,
    val officialApiConnected: Boolean,
    val allCompliancePassed: Boolean,
    val readyForVerifiedPublish: Boolean,
    val honestStatus: String,
    val summary: String
)

// ==================== M26: ALL 10 MONETIZATION & REVENUE CHANNELS ====================

enum class RevenueStreamChannel(val number: Int, val code: String, val displayName: String) {
    OTT_SUBSCRIPTIONS(1, "OTT_SUBSCRIPTIONS", "OTT Subscriptions (SVOD)"),
    ADVERTISING(2, "ADVERTISING", "Advertising (AVOD / Campaigns)"),
    LICENSED_CONTENT(3, "LICENSED_CONTENT", "Licensed Content Catalog"),
    FILM_LICENSING(4, "FILM_LICENSING", "Feature Film Licensing"),
    STREAMING_PARTNERSHIPS(5, "STREAMING_PARTNERSHIPS", "Streaming Platform Partnerships"),
    INTERNATIONAL_DISTRIBUTION(6, "INTERNATIONAL_DISTRIBUTION", "International Territory Distribution"),
    SPONSORSHIPS(7, "SPONSORSHIPS", "Production Sponsorships"),
    BRAND_PARTNERSHIPS(8, "BRAND_PARTNERSHIPS", "Authorized Brand Partnerships"),
    MERCHANDISE(9, "MERCHANDISE", "Official Studio Merchandise"),
    CONTENT_SYNDICATION(10, "CONTENT_SYNDICATION", "Global Content Syndication")
}

// ==================== M27: ALL 10 PREMIERE & RELEASE CALENDAR MILESTONES ====================

enum class PremiereCalendarMilestone(val orderIndex: Int, val code: String, val label: String, val offsetHoursFromStart: Long) {
    PRODUCTION_START(1, "PRODUCTION_START", "Production Start", 0L),
    PRODUCTION_MILESTONES(2, "PRODUCTION_MILESTONES", "Story, DNA & Rough Cut Milestones", 18L),
    TEASER_RELEASE(3, "TEASER_RELEASE", "Teaser Release", 30L),
    GLIMPSE_RELEASE(4, "GLIMPSE_RELEASE", "Character Glimpses", 40L),
    TRAILER_RELEASE(5, "TRAILER_RELEASE", "Official Trailer Release", 54L),
    PREMIERE_DATE(6, "PREMIERE_DATE", "Global Premiere Date", 72L),
    FULL_MOVIE_RELEASE(7, "FULL_MOVIE_RELEASE", "Full Movie OTT Release", 72L),
    REGIONAL_RELEASES(8, "REGIONAL_RELEASES", "Multilingual Regional Releases", 78L),
    PROMOTIONAL_CAMPAIGNS(9, "PROMOTIONAL_CAMPAIGNS", "Post-Release Promo Campaigns", 84L),
    REVENUE_TRACKING(10, "REVENUE_TRACKING", "Verified Revenue & ROI Tracking", 96L)
}

// ==================== M28: ALL 14 MANDATORY QC GATE CHECKS ====================

enum class Qc14PointDimension(
    val number: Int,
    val code: String,
    val title: String,
    val responsibleDepartment: UnifiedDepartment22
) {
    STORY_COHERENCE(1, "STORY_COHERENCE", "Story Coherence & Structure", UnifiedDepartment22.STORY),
    SCREENPLAY_CONTINUITY(2, "SCREENPLAY_CONTINUITY", "Screenplay & Narrative Continuity", UnifiedDepartment22.SCREENPLAY),
    CHARACTER_CONSISTENCY(3, "CHARACTER_CONSISTENCY", "Character Visual & DNA Consistency", UnifiedDepartment22.CHARACTER_DNA),
    VISUAL_QUALITY(4, "VISUAL_QUALITY", "Visual Quality & Framing", UnifiedDepartment22.CINEMATOGRAPHY),
    AUDIO_QUALITY(5, "AUDIO_QUALITY", "Audio Quality & Clarity", UnifiedDepartment22.SOUND),
    LIP_SYNC_ACCURACY(6, "LIP_SYNC_ACCURACY", "Lip-Sync Alignment Accuracy", UnifiedDepartment22.ACTING),
    SUBTITLE_SYNC(7, "SUBTITLE_SYNC", "Subtitle Timing & Encoding (SRT/VTT)", UnifiedDepartment22.LOCALIZATION),
    VIDEO_INTEGRITY(8, "VIDEO_INTEGRITY", "Video Container & Stream Integrity", UnifiedDepartment22.RENDERING),
    CODEC_VERIFICATION(9, "CODEC_VERIFICATION", "Codec Verification (H.264/AAC)", UnifiedDepartment22.RENDERING),
    PLAYBACK_TESTING(10, "PLAYBACK_TESTING", "ExoPlayer / Media3 Playback Verification", UnifiedDepartment22.QA),
    COPYRIGHT_LICENSING(11, "COPYRIGHT_LICENSING", "Copyright & Asset Licensing Clearance", UnifiedDepartment22.OTT_DISTRIBUTION),
    CONSENT_VERIFICATION(12, "CONSENT_VERIFICATION", "Likeness & Voice Consent Verification", UnifiedDepartment22.CHARACTER_DNA),
    AGE_CLASSIFICATION(13, "AGE_CLASSIFICATION", "Age Rating & Division Isolation Check", UnifiedDepartment22.OTT_DISTRIBUTION),
    PLATFORM_COMPLIANCE(14, "PLATFORM_COMPLIANCE", "Google Play & Regional Law Compliance", UnifiedDepartment22.QA)
}

data class Qc14EvaluationInput(
    val storyPassed: Boolean = true,
    val screenplayContinuityPassed: Boolean = true,
    val characterConsistencyPassed: Boolean = true,
    val visualQualityPassed: Boolean = false,
    val audioQualityPassed: Boolean = true,
    val lipSyncPassed: Boolean = false,
    val subtitleSyncPassed: Boolean = true,
    val videoIntegrityPassed: Boolean = false,
    val codecVerifiedPassed: Boolean = false,
    val playbackTestPassed: Boolean = false,
    val copyrightCleared: Boolean = true,
    val consentVerified: Boolean = true,
    val ageClassificationVerified: Boolean = true,
    val platformComplianceVerified: Boolean = true
)

// ==================== M29: RESOURCE & CAPACITY SCHEDULER ====================

data class ResourceSchedulerInput(
    val gpuAvailable: Boolean = false,
    val availableVramMb: Int = 0,
    val requiredVramMb: Int = 12288,
    val availableStorageMb: Int = 1024,
    val requiredStorageMb: Int = 512,
    val activeQueueDepth: Int = 0,
    val estimatedRenderMinutes: Int = 20,
    val monthlyBudgetCapInr: Double = 0.0,
    val estimatedCostInr: Double = 0.0,
    val ownerApprovedPaidSpend: Boolean = false,
    val apiQuotaRemainingPercent: Int = 100
)

// ==================== M30: ALL 22 ENTERTAINMENT INDUSTRY DEPARTMENTS ====================

enum class UnifiedDepartment22(
    val number: Int,
    val code: String,
    val title: String,
    val brainDept: BrainDepartmentId,
    val linkedRoute: String,
    val dependenciesCsv: String
) {
    STORY(1, "DEPT_01_STORY", "Story Department", BrainDepartmentId.STORY_SCREENPLAY, "STORY_TO_MOVIE_STUDIO", ""),
    SCREENPLAY(2, "DEPT_02_SCREENPLAY", "Screenplay Department", BrainDepartmentId.STORY_SCREENPLAY, "STORY_TO_MOVIE_STUDIO", "DEPT_01_STORY"),
    CHARACTER_DNA(3, "DEPT_03_CHARACTER_DNA", "Character DNA Department", BrainDepartmentId.CHARACTER_DNA, "CHARACTER_DNA_STUDIO", "DEPT_01_STORY"),
    ACTING(4, "DEPT_04_ACTING", "Acting & Performance Department", BrainDepartmentId.ACTING_DIALOGUE, "VOICE_ACTING_STUDIO", "DEPT_02_SCREENPLAY,DEPT_03_CHARACTER_DNA"),
    VOICE(5, "DEPT_05_VOICE", "AI Voice Department", BrainDepartmentId.ACTING_DIALOGUE, "AUDIO_STUDIO", "DEPT_04_ACTING"),
    MOTION_CAPTURE(6, "DEPT_06_MOCAP", "Motion Capture Department", BrainDepartmentId.ACTING_DIALOGUE, "VISUAL_PRODUCTION_STUDIO", "DEPT_03_CHARACTER_DNA"),
    CINEMATOGRAPHY(7, "DEPT_07_CINEMATOGRAPHY", "Cinematography Department", BrainDepartmentId.CINEMATOGRAPHY, "VISUAL_PRODUCTION_STUDIO", "DEPT_02_SCREENPLAY"),
    AI_VIDEO(8, "DEPT_08_AI_VIDEO", "AI Video Generation Department", BrainDepartmentId.VFX_CGI, "PHASE23_VIDEO_ENGINE", "DEPT_07_CINEMATOGRAPHY,DEPT_09_AI_IMAGE"),
    AI_IMAGE(9, "DEPT_09_AI_IMAGE", "AI Image & Concept Art Department", BrainDepartmentId.CINEMATOGRAPHY, "VISUAL_PRODUCTION_STUDIO", "DEPT_03_CHARACTER_DNA"),
    MUSIC(10, "DEPT_10_MUSIC", "Music Composition Department", BrainDepartmentId.MUSIC_SOUND, "AUDIO_STUDIO", "DEPT_02_SCREENPLAY"),
    SOUND(11, "DEPT_11_SOUND", "Sound Effects & Mixing Department", BrainDepartmentId.MUSIC_SOUND, "AUDIO_STUDIO", "DEPT_05_VOICE,DEPT_10_MUSIC"),
    VFX(12, "DEPT_12_VFX", "VFX Department", BrainDepartmentId.VFX_CGI, "VFX_CONTROL_ROOM", "DEPT_08_AI_VIDEO"),
    CGI(13, "DEPT_13_CGI", "CGI & 3D Worlds Department", BrainDepartmentId.VFX_CGI, "VFX_CONTROL_ROOM", "DEPT_09_AI_IMAGE"),
    EDITING(14, "DEPT_14_EDITING", "Film Editing & Color Department", BrainDepartmentId.EDITING_RENDERING, "POST_PRODUCTION_STUDIO", "DEPT_08_AI_VIDEO,DEPT_12_VFX"),
    RENDERING(15, "DEPT_15_RENDERING", "Rendering & Mastering Department", BrainDepartmentId.EDITING_RENDERING, "POST_PRODUCTION_STUDIO", "DEPT_14_EDITING,DEPT_11_SOUND"),
    LOCALIZATION(16, "DEPT_16_LOCALIZATION", "Multilingual Localization (18+ Langs)", BrainDepartmentId.GLOBAL_DISTRIBUTION, "PAABXSTREEM_OTT", "DEPT_05_VOICE,DEPT_14_EDITING"),
    QA(17, "DEPT_17_QA", "14-Point Quality Assurance Department", BrainDepartmentId.QUALITY_ASSURANCE, "MAYAVI_QA_CEO", "DEPT_15_RENDERING,DEPT_16_LOCALIZATION"),
    OTT_DISTRIBUTION(18, "DEPT_18_OTT_DIST", "OTT Distribution (PaAbXstreem / MUTX)", BrainDepartmentId.PAABXSTREEM_OTT, "PAABXSTREEM_OTT", "DEPT_17_QA"),
    ADVERTISING(19, "DEPT_19_ADVERTISING", "Global Advertising Compliance", BrainDepartmentId.GLOBAL_DISTRIBUTION, "GLOBAL_PREMIERE_CENTER", "DEPT_18_OTT_DIST"),
    MARKETING(20, "DEPT_20_MARKETING", "Global Cinematic Promotion (14 Assets)", BrainDepartmentId.GLOBAL_DISTRIBUTION, "MARKETING_REVENUE_CENTER", "DEPT_18_OTT_DIST"),
    REVENUE_INTELLIGENCE(21, "DEPT_21_REVENUE", "Revenue & ROI Intelligence (10 Channels)", BrainDepartmentId.FINANCE_RESOURCE, "FINANCE_CEO_CENTER", "DEPT_18_OTT_DIST,DEPT_19_ADVERTISING"),
    CUSTOMER_SUPPORT(22, "DEPT_22_SUPPORT", "Audience Trust, Moderation & Takedown Support", BrainDepartmentId.AI_CEO, "MISS_U_TOO_X_OTT", "DEPT_18_OTT_DIST")
}

// ==================== M23 & SNAPSHOT MODELS ====================

data class OttStreamingPackageResponse(
    val contentId: String,
    val packaged: Boolean,
    val hlsManifestUrlOrPath: String?,
    val dashManifestUrlOrPath: String?,
    val playbackToken: String?,
    val honestStatus: String,
    val message: String
)

data class SupremeEntertainmentIndustrySnapshot(
    val generatedAtIso: String,
    val productionOrders: List<Ent17To30ProductionOrderEntity>,
    val promoCampaigns: List<Ent17To30PromoCampaignEntity>,
    val releaseCalendar: List<Ent17To30ReleaseCalendarEntity>,
    val revenueChannels: List<Ent17To30RevenueIntelligenceEntity>,
    val resourceAllocations: List<Ent17To30ResourceAllocationEntity>,
    val qc14Audits: List<Ent17To30Qc14AuditEntity>,
    val department22Dispatches: List<Ent17To30DepartmentDispatchEntity>,
    val totalVerifiedRevenueInr: Double,
    val totalTrackedCostInr: Double,
    val globalLanguageCount: Int,
    val threeDayFeatureCadenceStatus: String,
    val daily0600AmScheduleStatus: String,
    val honestSummaryHindi: String,
    val honestSummaryEnglish: String
)
