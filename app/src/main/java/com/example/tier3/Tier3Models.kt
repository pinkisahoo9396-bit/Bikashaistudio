package com.example.tier3

import com.example.moviehouse23.ProductionDepartmentId
import com.example.moviehouse23.SharedMovieProjectMemory
import com.example.ott40.OttContentFormat
import com.example.qa57.Phase57HonestStatus
import com.example.qa57.Phase58BlockerControlSnapshot
import com.example.tier2.Tier2ControlCenterSnapshot

/**
 * TIER 3 — HONEST OPERATIONAL READINESS VERDICT.
 * Enforces the mandatory Tier 2 Dependency Gate: Tier 3 may NEVER be declared
 * LIVE_OPERATIONAL while any Tier 2 GPU, device, MP4, or CI blocker remains unresolved.
 */
enum class Tier3OperationalReadiness(val label: String, val summaryHindi: String) {
    LIVE_OPERATIONAL(
        "LIVE_OPERATIONAL",
        "Tier 3 पूर्णतः लाइव व सत्यापित (सभी Tier 2 गेट पास)"
    ),
    BLOCKED_BY_TIER2_DEPENDENCY_GATE(
        "BLOCKED_BY_TIER2_DEPENDENCY_GATE",
        "Tier 3 सुरक्षित विकास व स्थानीय एकीकरण सक्रिय — Tier 2 GPU/डिवाइस ब्लॉकर शेष होने से लाइव ऑपरेशनल नहीं"
    ),
    OWNER_SETUP_REQUIRED(
        "OWNER_SETUP_REQUIRED",
        "मालिक द्वारा बाहरी क्लाउड/GPU/GitHub सेटअप अपेक्षित (बजट ₹0.00 सुरक्षित)"
    )
}

/**
 * TIER 3 — TRANSPARENT FEATURE VERIFICATION CLASSIFICATION (Rule I).
 * Clearly separates implemented code, unit-tested logic, configured workflows,
 * simulated/harness paths, owner-setup blockers, environment blockers, and live-verified execution.
 */
enum class Tier3TruthStatus(val label: String, val weight: Double) {
    IMPLEMENTED("IMPLEMENTED", 0.25),
    SIMULATED("SIMULATED", 0.20),
    OWNER_SETUP_REQUIRED("OWNER_SETUP_REQUIRED", 0.35),
    BLOCKED("BLOCKED", 0.40),
    UNIT_TESTED("UNIT_TESTED", 0.50),
    CONFIGURED("CONFIGURED", 0.60),
    LIVE_VERIFIED("LIVE_VERIFIED", 1.00)
}

/**
 * TIER 3 — ALL 18 MANDATORY MULTI-AGENT FILMMAKING CREW DEPARTMENTS
 * Mapped 1-to-1 onto existing verified ProductionDepartmentId agents (zero duplication).
 */
enum class Tier3SpecialistDepartmentId(
    val number: Int,
    val title: String,
    val mappedMovieHouseAgent: ProductionDepartmentId,
    val primaryMandate: String
) {
    FILM_DIRECTOR(1, "Film Director", ProductionDepartmentId.SUPREME_FILM_DIRECTOR, "Master creative direction across story, acting, camera, VFX, and final cut"),
    CREATIVE_DIRECTOR(2, "Creative Director", ProductionDepartmentId.EXECUTIVE_FILM_PRODUCER, "Franchise vision, genre tone, audience alignment, and zero-cost greenlight"),
    SCREENPLAY_WRITER(3, "Screenplay Writer", ProductionDepartmentId.SCREENPLAY_WRITER, "3-act structure, scene breakdown, pacing, and visual action script"),
    DIALOGUE_WRITER(4, "Dialogue Writer", ProductionDepartmentId.DIALOGUE_WRITER, "Hindi/English/Odia cinematic dialogues and bilingual SRT subtitle scripts"),
    CASTING_DIRECTOR(5, "Casting Director", ProductionDepartmentId.CASTING_DIRECTOR, "Character archetypes, voice casting, and mandatory likeness consent gates"),
    ACTORS_AND_ACTING(6, "Actors and Acting Intelligence", ProductionDepartmentId.ACTING_DIRECTOR, "Scene emotion curves, gesture direction, and performance continuity"),
    DIRECTOR_OF_PHOTOGRAPHY(7, "Director of Photography", ProductionDepartmentId.CINEMATOGRAPHER_DOP, "Lens selection, framing, lighting ratios, and camera movement choreography"),
    ART_DIRECTOR(8, "Art Director", ProductionDepartmentId.PRODUCTION_DESIGNER, "Locations, sets, props, architectural backgrounds, and world continuity"),
    COSTUME_AND_MAKEUP(9, "Costume and Makeup", ProductionDepartmentId.COSTUME_DESIGNER, "Wardrobe locks, fabric palettes, hair/makeup continuity across scenes"),
    ACTION_DIRECTOR(10, "Action Director", ProductionDepartmentId.ACTION_FIGHT_DIRECTOR, "Safe action beats, kinetic choreography, and stunt rhythm"),
    VFX_AND_CGI(11, "VFX and CGI", ProductionDepartmentId.VFX_CGI_SUPERVISOR, "Atmospheric compositing plans, particle overlays, and extension passes"),
    MUSIC_DIRECTOR(12, "Music Director", ProductionDepartmentId.MUSIC_DIRECTOR, "Original leitmotifs, 44.1kHz PCM score synthesis, and emotional cues"),
    SOUND_DESIGNER(13, "Sound Designer", ProductionDepartmentId.SOUND_DESIGNER, "Foley ambience, spatial soundscapes, SFX layering, and mix balance"),
    VOICE_AND_DUBBING(14, "Voice and Dubbing", ProductionDepartmentId.SINGER_VOICE_DIRECTOR, "Multilingual voice synthesis (Tier 1 TTS / Tier 2 Kokoro) and dubbing prep"),
    FILM_EDITOR(15, "Film Editor", ProductionDepartmentId.FILM_EDITOR, "Scene assembly, timeline EDL cuts, Media3 rendering, and pacing"),
    COLORIST(16, "Colorist", ProductionDepartmentId.COLOR_GRADING_ARTIST, "Unified cinematic LUT grading, skin-tone lock, and shot-to-shot matching"),
    PRODUCTION_MANAGER(17, "Production Manager", ProductionDepartmentId.CONTINUITY_SUPERVISOR, "Task assignment, dependency tracking, retries, and production history"),
    QUALITY_ASSURANCE(18, "Quality Assurance", ProductionDepartmentId.QUALITY_CONTROL_DIRECTOR, "10-dimension cinema QC, ISO-BMFF MP4 check, and defect rework routing")
}

/**
 * TIER 3 SYSTEM 7 — ALL 10 MANDATORY SUPREME CINEMA QUALITY CONTROL DIMENSIONS.
 * Every dimension routes failures directly back to its responsible department.
 */
enum class Tier3QualityDimension(
    val number: Int,
    val title: String,
    val responsibleDepartment: Tier3SpecialistDepartmentId
) {
    VISUAL_QUALITY(1, "Visual Quality", Tier3SpecialistDepartmentId.DIRECTOR_OF_PHOTOGRAPHY),
    CHARACTER_CONSISTENCY(2, "Character Consistency", Tier3SpecialistDepartmentId.COSTUME_AND_MAKEUP),
    DIALOGUE_AND_AUDIO(3, "Dialogue & Audio Quality", Tier3SpecialistDepartmentId.VOICE_AND_DUBBING),
    LIP_SYNC(4, "Lip-Sync Accuracy", Tier3SpecialistDepartmentId.ACTORS_AND_ACTING),
    SCENE_CONTINUITY(5, "Scene Continuity", Tier3SpecialistDepartmentId.ART_DIRECTOR),
    EDITING(6, "Editing & Narrative Rhythm", Tier3SpecialistDepartmentId.FILM_EDITOR),
    COLOR_GRADING(7, "Color Grading Consistency", Tier3SpecialistDepartmentId.COLORIST),
    AUDIO_MIXING(8, "Audio Mixing & Loudness", Tier3SpecialistDepartmentId.SOUND_DESIGNER),
    VIDEO_ENCODING(9, "Video Encoding (H.264/AAC ISO-BMFF)", Tier3SpecialistDepartmentId.FILM_EDITOR),
    PLAYBACK_COMPATIBILITY(10, "Playback & Gallery Compatibility", Tier3SpecialistDepartmentId.QUALITY_ASSURANCE)
}

/**
 * TIER 3 CONTROL CENTER — ALL 16 UNIFIED DASHBOARD DOMAINS INSIDE EXISTING AI CEO.
 */
enum class Tier3ControlCenterSection(
    val id: String,
    val title: String,
    val shortTitle: String,
    val mappedCeoTabIndex: Int? = null,
    val mappedRoute: String? = null
) {
    COMPANY_OVERVIEW("company_overview", "Company Overview", "Overview", mappedCeoTabIndex = 0),
    PRODUCTION_CONTROL("production_control", "Production Control", "Production", mappedCeoTabIndex = 6),
    AI_DEPARTMENT_MANAGEMENT("ai_departments", "AI Department Management", "18 Crew", mappedCeoTabIndex = 1),
    MOVIE_FACTORY("movie_factory", "One-Click Movie Factory", "Factory", mappedCeoTabIndex = 6),
    MEDIA_GENERATION("media_generation", "Media Generation (Tier 1/2)", "Media", mappedCeoTabIndex = 5),
    CHARACTER_DNA("character_dna", "Character DNA & Continuity", "Char DNA", mappedRoute = "CHARACTER_DNA"),
    EDITING_AND_RENDERING("editing_rendering", "Editing & Rendering", "Render", mappedRoute = "POST_PRODUCTION"),
    QUALITY_CONTROL("quality_control", "Supreme Quality Control", "10-Dim QC", mappedRoute = "AUTONOMOUS_QA"),
    PAABXSTREEM_OTT("paabxstreem_ott", "PaAbXstreem OTT", "OTT", mappedCeoTabIndex = 1),
    GLOBAL_DISTRIBUTION("global_distribution", "Global Distribution", "Global", mappedRoute = "GLOBAL_PREMIERE"),
    TECHNOLOGY_RESEARCH("tech_research", "Autonomous Tech Research", "Research", mappedRoute = "GPU_GRANTS"),
    FINANCE_AND_RESOURCE("finance_resource", "Finance & Treasury M68 (₹0.00)", "Finance", mappedRoute = "TREASURY_M68"),
    OWNER_APPROVAL_CENTER("owner_approvals", "Owner Approval Center", "Approvals", mappedCeoTabIndex = 4),
    SYSTEM_HEALTH("system_health", "System Health & Rollback", "Health", mappedCeoTabIndex = 2),
    TEST_EVIDENCE("test_evidence", "Test Evidence & CI", "Evidence", mappedRoute = "MAYAVI_QA_CEO"),
    BLOCKER_MANAGEMENT("blocker_management", "Blocker Management", "Blockers", mappedCeoTabIndex = 7)
}

data class Tier2DependencyGateCheck(
    val id: String,
    val checkNumber: Int,
    val name: String,
    val status: Tier3TruthStatus,
    val isLiveReady: Boolean,
    val evidence: String,
    val blockerDetail: String
)

data class Tier2DependencyGateReport(
    val evaluatedAtIso: String,
    val runtimeEnvironment: String,
    val checks: List<Tier2DependencyGateCheck>,
    val overallReadiness: Tier3OperationalReadiness,
    val livePassedCount: Int,
    val unresolvedCount: Int
) {
    val allDependenciesLive: Boolean get() = unresolvedCount == 0 && checks.all { it.isLiveReady }
}

data class Tier3QualityEvaluationItem(
    val dimension: Tier3QualityDimension,
    val status: Tier3TruthStatus,
    val passed: Boolean,
    val scoreOutOf100: Int,
    val evidence: String,
    val reworkRoutedToDepartment: Tier3SpecialistDepartmentId? = null
)

data class Tier3QualityReworkTicket(
    val ticketId: String,
    val projectId: String,
    val failedDimension: Tier3QualityDimension,
    val assignedDepartment: Tier3SpecialistDepartmentId,
    val reason: String,
    val correctiveAction: String,
    val requiresOwnerOrExternalResource: Boolean,
    val status: String = "ROUTED_FOR_CORRECTION"
)

data class Tier3SystemStatusCard(
    val systemNumber: Int,
    val systemName: String,
    val reusedExistingModules: String,
    val truthStatus: Tier3TruthStatus,
    val liveMetricSummary: String,
    val remainingGapOrBlocker: String
)

data class Tier3CrewDepartmentStatus(
    val department: Tier3SpecialistDepartmentId,
    val status: Tier3TruthStatus,
    val activeTaskSummary: String,
    val pendingReworkCount: Int
)

data class Tier3OttWorkflowSummary(
    val catalogMoviesCount: Int,
    val catalogSeriesCount: Int,
    val scheduledReleasesCount: Int,
    val rightsVerifiedCount: Int,
    val rightsPendingOwnerCount: Int,
    val supportedFormats: List<String>,
    val publicReleaseGateStatus: String
)

data class Tier3GlobalDistributionSummary(
    val territoriesConfiguredCount: Int,
    val languagesTrackedCount: Int,
    val bigScreenProfilesCount: Int,
    val partnersTrackedCount: Int,
    val liveTerritoriesCount: Int,
    val legalComplianceSummary: String
)

data class Tier3TechResearchSummary(
    val openSourceModelsTracked: List<String>,
    val freeComputeOptionsTracked: List<String>,
    val freeTechResourcesInDb: Int,
    val grantTracksInDb: Int,
    val partnershipTracksInDb: Int,
    val tosComplianceGuarantee: String
)

data class Tier3FinanceResourceSummary(
    val budgetLimitInr: Double,
    val actualSpendInr: Double,
    val ledgerEntriesCount: Int,
    val pendingFinanceApprovalsCount: Int,
    val localStorageArtifactsCount: Int,
    val paidServicesBlockedWithoutOwner: Boolean
)

data class Tier3SelfImprovementSummary(
    val stableRollbackSnapshotsCount: Int,
    val activeSelfMonitorsCount: Int,
    val selfDevImprovementsTrackedCount: Int,
    val testWeakeningBlocked: Boolean,
    val latestStableVersionTag: String
)

data class Tier3MovieFactoryRunResult(
    val projectId: String,
    val title: String,
    val format: OttContentFormat,
    val languageCode: String,
    val executedAtIso: String,
    val dependencyGate: Tier2DependencyGateReport,
    val movieMemory: SharedMovieProjectMemory,
    val roomStoryPersisted: Boolean,
    val roomCharacterDnaCount: Int,
    val roomStoryboardShotsCount: Int,
    val qualityEvaluations: List<Tier3QualityEvaluationItem>,
    val reworkTickets: List<Tier3QualityReworkTicket>,
    val ottCatalogMovieId: String?,
    val ottPublicReleaseBlockedPendingOwner: Boolean,
    val actualCostInr: Double,
    val summaryEnglish: String,
    val summaryHindi: String
)

data class Tier3OperationsSnapshot(
    val generatedAtIso: String,
    val runtimeEnvironment: String,
    val operationalReadiness: Tier3OperationalReadiness,
    val dependencyGate: Tier2DependencyGateReport,
    val twelveSystems: List<Tier3SystemStatusCard>,
    val eighteenCrewDepartments: List<Tier3CrewDepartmentStatus>,
    val qualityEvaluations: List<Tier3QualityEvaluationItem>,
    val activeReworkTickets: List<Tier3QualityReworkTicket>,
    val ottSummary: Tier3OttWorkflowSummary,
    val globalDistribution: Tier3GlobalDistributionSummary,
    val techResearch: Tier3TechResearchSummary,
    val financeResource: Tier3FinanceResourceSummary,
    val selfImprovement: Tier3SelfImprovementSummary,
    val roomMovieProjectsCount: Int,
    val roomCharacterDnaCount: Int,
    val pendingOwnerApprovalsCount: Int,
    val tier2Snapshot: Tier2ControlCenterSnapshot?,
    val blockerSnapshot: Phase58BlockerControlSnapshot,
    val verifiedCompletionPercent: Double,
    val completionFormulaExplanation: String
)
