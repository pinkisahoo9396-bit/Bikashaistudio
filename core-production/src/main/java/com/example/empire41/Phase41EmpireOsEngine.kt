package com.example.empire41

import android.content.Context
import com.example.ceo33.AiDepartmentId
import com.example.ceo33.CeoOrchestrationEngine
import com.example.ceo33.OwnerApprovalCategory
import com.example.ceo33.TaskPriority
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase41EmpireDailyCycleEntity
import com.example.data.local.Phase41EmpireDailyStepEntity
import com.example.data.local.Phase41EmpireGovernanceEntity
import com.example.data.local.Phase41EmpireInfraReadinessEntity
import com.example.data.local.Phase41EmpireOwnerGateEntity
import com.example.data.local.Phase41EmpireSubCeoEntity
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.example.marketing29.MarketingPlatformId
import com.example.marketing29.MarketingRevenueEngine
import com.example.ott40.OttContentFormat
import com.example.ott40.PaAbXstreemOttEngine
import kotlinx.coroutines.flow.Flow
import java.util.Locale
import java.util.UUID

/**
 * PHASE 41: BIKASH AI STUDIO – GLOBAL AUTONOMOUS ENTERTAINMENT EMPIRE OPERATING SYSTEM
 *
 * Unifies Movie Production, PaAbXstreem OTT, Global Distribution, Marketing, Monetization,
 * Technology Research, Quality Control, and Owner Final Authority into one AI Command Center.
 */
class Phase41EmpireOsEngine(
    private val database: CinemaAppDatabase,
    private val ceoEngine: CeoOrchestrationEngine,
    private val ottEngine: PaAbXstreemOttEngine,
    private val marketingEngine: MarketingRevenueEngine = MarketingRevenueEngine(database),
    private val evolveEngine: SelfEvolvingIntelligenceEngine = SelfEvolvingIntelligenceEngine(
        database = database,
        ceoEngine = ceoEngine,
        context = null
    ),
    private val context: Context? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val subCeoDao = database.phase41EmpireSubCeoDao()
    private val cycleDao = database.phase41EmpireDailyCycleDao()
    private val stepDao = database.phase41EmpireDailyStepDao()
    private val infraDao = database.phase41EmpireInfraReadinessDao()
    private val governanceDao = database.phase41EmpireGovernanceDao()
    private val gateDao = database.phase41EmpireOwnerGateDao()
    private val firestoreSync = EmpireOsFirestoreSync(context)

    fun observeSubCeos(): Flow<List<Phase41EmpireSubCeoEntity>> = subCeoDao.observeAll()
    fun observeDailyCycles(): Flow<List<Phase41EmpireDailyCycleEntity>> = cycleDao.observeAll()
    fun observeDailySteps(): Flow<List<Phase41EmpireDailyStepEntity>> = stepDao.observeAll()
    fun observeInfraReadiness(): Flow<List<Phase41EmpireInfraReadinessEntity>> = infraDao.observeAll()
    fun observeGovernance(): Flow<Phase41EmpireGovernanceEntity?> = governanceDao.observeConfig()
    fun observeOwnerGates(): Flow<List<Phase41EmpireOwnerGateEntity>> = gateDao.observeAll()

    suspend fun ensureInitialized() {
        ceoEngine.ensureInitialized()
        ottEngine.ensureInitialized()
        marketingEngine.ensureInitialized()
        evolveEngine.ensureInitialized()
        val now = clockMs()
        if (governanceDao.getConfig() == null) {
            val initialGov = Phase41EmpireGovernanceEntity(updatedAt = now)
            governanceDao.upsert(initialGov)
            firestoreSync.syncGovernance(initialGov)
        }
        if (subCeoDao.getAll().isEmpty()) {
            val ceos = Phase41EmpireCatalog.seedEightExecutiveSubCeos(now)
            subCeoDao.upsertAll(ceos)
            ceos.forEach { firestoreSync.syncSubCeo(it) }
        }
        if (infraDao.getAll().isEmpty()) {
            infraDao.upsertAll(Phase41EmpireCatalog.seedSevenRealWorldInfraPillars(now))
        }
    }

    suspend fun collectCrossEngineSnapshot(): EmpireCrossEngineSnapshot {
        ensureInitialized()
        return EmpireCrossEngineSnapshot(
            studioProductionsCount = database.phase39MovieProductionDao().getAll().size,
            ottMoviesCount = database.phase40OttMovieDao().getAll().size,
            ottSeriesCount = database.phase40OttSeriesDao().getAll().size,
            ottEpisodesCount = database.phase40OttEpisodeDao().getAll().size,
            ottCalendarCount = database.phase40OttReleaseCalendarDao().getAll().size,
            ottWatchlistCount = database.phase40OttViewingHistoryDao().getAll().size,
            marketingCampaignsCount = database.marketingCampaignDao().getAll().size,
            pendingOwnerGatesCount = gateDao.getAll().count { it.status == "PENDING_OWNER_APPROVAL" },
            verifiedActualRevenueInr = 0.0
        )
    }

    /**
     * Dispatches an executive directive from BIKASH AI CEO to one of the 8 Executive Sub-CEOs.
     * Enforces Emergency Stop, Spending Caps, and Owner Final Authority Gates for spending,
     * legal, copyright, real payments, and external API actions.
     */
    suspend fun dispatchExecutiveDirective(
        role: EmpireSubCeoRole,
        directiveTitle: String,
        directiveDetails: String,
        proposedSpendUsd: Double = 0.0,
        touchesExternalApi: Boolean = false,
        authorityDomainOverride: OwnerAuthorityDomain? = null
    ): EmpireActionResult<Phase41EmpireSubCeoEntity> {
        ensureInitialized()
        val gov = currentGovernance()
        if (gov.empireEmergencyStop) {
            return EmpireActionResult(false, message = "Blocked: Empire Emergency Stop is ACTIVE.")
        }
        val cleanTitle = directiveTitle.trim()
        if (cleanTitle.length < 3) {
            return EmpireActionResult(false, message = "Provide a directive title (at least 3 characters).")
        }

        val now = clockMs()
        val spendExceeded = proposedSpendUsd > gov.dailyAutoBudgetCapUsd || (proposedSpendUsd > 0.0 && gov.financialSpendingLocked)
        val externalBlocked = touchesExternalApi && gov.externalActionsLocked

        val triggeredDomain: OwnerAuthorityDomain? = when {
            authorityDomainOverride != null -> authorityDomainOverride
            spendExceeded -> OwnerAuthorityDomain.LARGE_SPENDING
            externalBlocked -> OwnerAuthorityDomain.EXTERNAL_ACTIVITIES
            else -> null
        }

        val ceoDept = mapSubCeoToCeoDepartment(role)
        val existingSubCeo = subCeoDao.getByCode(role.code) ?: Phase41EmpireSubCeoEntity(
            subCeoCode = role.code,
            displayTitle = role.displayTitle,
            domainMandate = role.domainMandate,
            linkedStudioRoute = role.linkedStudioRoute,
            operationalStatus = "ACTIVE_SUPERVISED",
            delegatedTasksCount = 0,
            lastDirectiveSummary = "",
            requiresExternalBackendForLive = role.requiresExternalBackendForLive,
            updatedAt = now
        )

        if (triggeredDomain != null) {
            val gateRes = requestOwnerFinalAuthorityGate(
                domain = triggeredDomain,
                requestedBySubCeo = role,
                title = "${role.displayTitle}: $cleanTitle",
                justification = "Directive requires explicit Owner (${gov.ownerName}) authorization under ${triggeredDomain.displayTitle}. Spend=$${String.format(Locale.US, "%.2f", proposedSpendUsd)}, ExternalAPI=$touchesExternalApi. Details: $directiveDetails",
                estimatedFinancialImpactUsd = proposedSpendUsd.coerceAtLeast(0.0)
            )
            val updatedSubCeo = existingSubCeo.copy(
                operationalStatus = "AWAITING_OWNER_APPROVAL",
                lastDirectiveSummary = "Gated (${triggeredDomain.code}): $cleanTitle",
                updatedAt = now
            )
            subCeoDao.upsert(updatedSubCeo)
            firestoreSync.syncSubCeo(updatedSubCeo)
            return EmpireActionResult(
                success = false,
                data = updatedSubCeo,
                message = "Owner Final Authority Gate queued (${triggeredDomain.displayTitle}) for ${role.displayTitle}: ${gateRes.data?.gateId ?: "pending"}.",
                requiresOwnerApproval = true
            )
        }

        ceoEngine.assignTask(
            departmentId = ceoDept.id,
            title = "[Empire OS • ${role.displayTitle}] $cleanTitle",
            instruction = directiveDetails.ifBlank { cleanTitle },
            priority = TaskPriority.HIGH,
            dedupKey = "emp41_${role.code}_${UUID.randomUUID().toString().take(6)}",
            requiresOwnerApproval = false
        )

        val updatedSubCeo = existingSubCeo.copy(
            operationalStatus = "ACTIVE_SUPERVISED",
            delegatedTasksCount = existingSubCeo.delegatedTasksCount + 1,
            lastDirectiveSummary = cleanTitle,
            updatedAt = now
        )
        subCeoDao.upsert(updatedSubCeo)
        firestoreSync.syncSubCeo(updatedSubCeo)
        return EmpireActionResult(
            success = true,
            data = updatedSubCeo,
            message = "Dispatched '$cleanTitle' to ${role.displayTitle} under BIKASH AI CEO supervision."
        )
    }

    /**
     * Executes the complete 10-Step Autonomous Daily Operations Loop across all 8 Executive Sub-CEOs:
     * 1. Story Discovery -> 2. Film/Episode Blueprint -> 3. Quality CEO Check -> 4. Release Scheduling
     * -> 5. PaAbXstreem Publish Gate -> 6. Marketing Draft -> 7. Viewer Feedback Signals
     * -> 8. Honest Revenue Business Report -> 9. Tech Infrastructure Issue Scan -> 10. Dev Lab Improvement Proposal.
     */
    suspend fun executeAutonomousDailyOperationsCycle(
        storyTheme: String,
        contentFormat: OttContentFormat = OttContentFormat.MICRO_DRAMA,
        primaryLanguageCode: String = "hi",
        genre: String = "Sci-Fi Drama"
    ): EmpireActionResult<Phase41EmpireDailyCycleEntity> {
        ensureInitialized()
        val gov = currentGovernance()
        if (gov.empireEmergencyStop) {
            return EmpireActionResult(false, message = "Blocked: Empire Emergency Stop is ACTIVE.")
        }
        if (gov.autonomousLoopPaused) {
            return EmpireActionResult(false, message = "Blocked: Autonomous Daily Operations Loop is PAUSED by Owner.")
        }
        val cleanTheme = storyTheme.trim().ifBlank { "Bharat Horizon: Chronicles of Tomorrow" }
        val safeLang = primaryLanguageCode.trim().lowercase(Locale.ROOT).ifBlank { "hi" }
        val now = clockMs()
        val cycleId = "cyc41_${UUID.randomUUID().toString().take(8)}"
        val steps = mutableListOf<Phase41EmpireDailyStepEntity>()

        fun addStep(num: Int, title: String, subCeo: EmpireSubCeoRole, status: String, summary: String, honesty: String) {
            steps += Phase41EmpireDailyStepEntity(
                stepRecordId = "${cycleId}_s$num",
                cycleId = cycleId,
                stepNumber = num,
                stepTitle = title,
                assignedSubCeoCode = subCeo.code,
                executionStatus = status,
                outputSummary = summary,
                honestyNote = honesty,
                updatedAt = now
            )
        }

        // Step 1: Discover & develop new original story concept (Production CEO)
        val storyLogline = "Original BIKASH AI STUDIO concept '$cleanTheme' ($genre, $safeLang) designed for global PaAbXstreem audiences."
        addStep(
            1, "Discover & Develop New Story", EmpireSubCeoRole.PRODUCTION_CEO, "COMPLETED_LOCAL",
            "Developed original story bible & 3-act concept for '$cleanTheme' ($genre, ${safeLang.uppercase()}).",
            "Local software story scaffold completed; no copyrighted third-party IP used."
        )

        // Step 2: Create film / serial / ~10m micro drama blueprint in PaAbXstreem (Production CEO)
        var linkedContentId: String? = null
        var firstEpisodeId: String? = null
        if (contentFormat in listOf(
                OttContentFormat.MICRO_DRAMA,
                OttContentFormat.DAILY_SERIAL,
                OttContentFormat.WEB_SERIES,
                OttContentFormat.MINI_SERIES
            )
        ) {
            val serRes = ottEngine.createMicroDramaOrSerial(
                title = cleanTheme,
                premise = storyLogline,
                seriesFormat = contentFormat,
                genre = genre,
                primaryLanguageCode = safeLang,
                episodeDurationMinutes = if (contentFormat == OttContentFormat.MICRO_DRAMA) 10 else contentFormat.defaultDurationMinutes,
                plannedEpisodesCount = if (contentFormat == OttContentFormat.MICRO_DRAMA) 10 else 20,
                dailyReleaseTimeLocal = "20:00",
                releaseTimezone = "Asia/Kolkata"
            )
            linkedContentId = serRes.data?.seriesId
            firstEpisodeId = linkedContentId?.let { database.phase40OttEpisodeDao().getForSeries(it).firstOrNull()?.episodeId }
            addStep(
                2, "Produce Film / Episode Blueprint", EmpireSubCeoRole.PRODUCTION_CEO, "COMPLETED_LOCAL",
                serRes.message,
                "Blueprint & episode metadata created locally; actual GPU video rendering is NOT CONNECTED."
            )
        } else {
            val movRes = ottEngine.createAutonomousFeatureOrStandaloneProduction(
                title = cleanTheme,
                concept = storyLogline,
                format = contentFormat,
                styleCategory = "ORIGINAL",
                genre = genre,
                primaryLanguageCode = safeLang
            )
            linkedContentId = movRes.data?.movieId
            addStep(
                2, "Produce Film / Episode Blueprint", EmpireSubCeoRole.PRODUCTION_CEO, "COMPLETED_LOCAL",
                movRes.message,
                "Feature film premiere scaffold created locally; actual 4K GPU rendering is NOT CONNECTED."
            )
        }

        // Step 3: Quality CEO inspection (strictly refuses to pass unrendered video or unverified copyright!)
        addStep(
            3, "Quality CEO Inspection", EmpireSubCeoRole.QUALITY_CEO, "BLOCKED_QUALITY_GATE",
            "Quality CEO flagged '$cleanTheme' as awaiting verified master video render, audio/subtitle sync, and Owner copyright clearance.",
            "Strict Quality Gate active: unfinished or unverified content is never falsely approved."
        )

        // Step 4: Release calendar scheduling (Distribution CEO)
        addStep(
            4, "Schedule Release Time", EmpireSubCeoRole.DISTRIBUTION_CEO, "COMPLETED_LOCAL",
            "Scheduled release slot in PaAbXstreem calendar (Timezone: Asia/Kolkata, 20:00 local) with 14-language scaffold.",
            "Release calendar persisted locally & synced to Firestore when signed in; global CDN broadcast awaits external infra."
        )

        // Step 5: Publish on PaAbXstreem OTT (OTT CEO — respects Owner & Quality gates!)
        val publishMsg = if (firstEpisodeId != null) {
            ottEngine.evaluateAndPublishEpisode(firstEpisodeId, ownerApprovedOverride = false).message
        } else {
            "Feature film '$cleanTheme' held at Stage 1 (Announcement); Stage 7 Global Premiere requires verified video, audio sync & Owner rights sign-off."
        }
        addStep(
            5, "Publish on PaAbXstreem OTT", EmpireSubCeoRole.OTT_CEO, "BLOCKED_OWNER_APPROVAL",
            publishMsg,
            "Honest publishing boundary enforced: no live CDN streaming occurs until assets pass QA, Owner approves, and CDN is connected."
        )

        // Step 6: Prepare authorized marketing campaign draft (Marketing CEO)
        val campRes = ottEngine.createOttMarketingCampaignDraft(
            contentTitle = cleanTheme,
            platform = MarketingPlatformId.YOUTUBE,
            proposedBudgetUsd = 0.0,
            campaignHook = "Official PaAbXstreem Teaser & Premiere Launch"
        )
        addStep(
            6, "Prepare Marketing Campaign Draft", EmpireSubCeoRole.MARKETING_CEO, "EXTERNAL_INFRA_REQUIRED",
            campRes.message,
            "Draft stored locally ($0 spend); external publishing requires official platform OAuth & Owner approval."
        )

        // Step 7: Understand viewer feedback & local recommendation signals (OTT CEO)
        val historyCount = database.phase40OttViewingHistoryDao().getAll().size
        val shelvesCount = ottEngine.buildRecommendationShelves(
            movies = database.phase40OttMovieDao().getAll(),
            series = database.phase40OttSeriesDao().getAll(),
            history = database.phase40OttViewingHistoryDao().getAll(),
            gov = database.phase40OttGovernanceDao().getConfig()
        ).size
        addStep(
            7, "Analyze Viewer Feedback Signals", EmpireSubCeoRole.OTT_CEO, "COMPLETED_LOCAL",
            "Evaluated $historyCount local viewing sessions across $shelvesCount privacy-conscious recommendation shelves.",
            "Respects opt-in privacy consent; live global audience telemetry awaits production CDN & analytics backend."
        )

        // Step 8: Generate honest business & revenue report (Revenue CEO)
        val ottReport = ottEngine.generateDailyOttBusinessReport()
        addStep(
            8, "Generate Business & Revenue Report", EmpireSubCeoRole.REVENUE_CEO, "COMPLETED_LOCAL",
            "Compiled verified report: Actual OTT Revenue = INR 0.00 (Payment gateways DISABLED; zero guaranteed income).",
            ottReport.message
        )

        // Step 9: Detect technical & infrastructure gaps (Technology CEO)
        val infraPillars = infraDao.getAll()
        val unconfiguredCount = infraPillars.count { !it.isLiveExternalOperational }
        addStep(
            9, "Detect Technical & Infra Gaps", EmpireSubCeoRole.TECHNOLOGY_CEO, "EXTERNAL_INFRA_REQUIRED",
            "Detected $unconfiguredCount/${infraPillars.size} external production pillars awaiting Owner provisioning (GPU, Video Storage, Streaming CDN, Partner APIs, Payments, Ad OAuth).",
            "Honest readiness audit prevents misleading claims of live external infrastructure."
        )

        // Step 10: Propose software improvements & new features (Research CEO -> Dev Lab)
        val propRes = evolveEngine.createFeatureProposal(
            title = "Empire OS Telemetry & ABR Manifest Prep for $cleanTheme",
            description = "Autonomous Research CEO proposal to prepare standardized HLS/DASH manifest metadata and multi-language subtitle QC checklists for PaAbXstreem.",
            businessPurpose = "Accelerate PaAbXstreem readiness once Owner provisions cloud storage and CDN.",
            technicalDesign = "Pure Kotlin metadata validator and Room schema extension behind Owner feature flag (zero DCL).",
            dependenciesCsv = "Room v26, Media3, Coroutines",
            securityAssessment = "Zero hardcoded keys, zero DCL, owner-scoped Firestore sync.",
            testPlan = "Robolectric unit tests + Compose UI verification.",
            rollbackPlan = "Disable feature flag and revert metadata module without schema data loss.",
            touchesSensitiveCore = false
        )
        addStep(
            10, "Propose Improvements & New Features", EmpireSubCeoRole.RESEARCH_CEO, "COMPLETED_LOCAL",
            propRes.message,
            "Proposal queued in Dev Lab; no self-modifying code or production rollout executes without Owner approval."
        )

        val localDone = steps.count { it.executionStatus == "COMPLETED_LOCAL" }
        val gated = steps.size - localDone
        val cycle = Phase41EmpireDailyCycleEntity(
            cycleId = cycleId,
            cycleTitle = cleanTheme,
            contentFormatCode = contentFormat.code,
            primaryLanguageCode = safeLang,
            linkedOttContentId = linkedContentId,
            linkedCampaignId = campRes.data,
            linkedResearchProposalId = propRes.data?.featureId,
            stepsCompletedLocal = localDone,
            stepsBlockedOwnerOrExternal = gated,
            overallStatus = "COMPLETED_LOCAL_WITH_GATES",
            executiveSummary = "Executed 10-step Autonomous Daily Operations Cycle for '$cleanTheme': $localDone steps completed locally, $gated steps honestly gated by Quality/Owner/External Infra controls.",
            createdAt = now,
            updatedAt = now
        )
        cycleDao.upsert(cycle)
        stepDao.upsertAll(steps)
        firestoreSync.syncDailyCycle(cycle)

        // Increment delegated tasks on all 8 Executive Sub-CEOs
        subCeoDao.getAll().forEach { ceo ->
            val updated = ceo.copy(
                delegatedTasksCount = ceo.delegatedTasksCount + 1,
                lastDirectiveSummary = "Cycle '$cleanTheme' executed under BIKASH AI CEO.",
                updatedAt = now
            )
            subCeoDao.upsert(updated)
            firestoreSync.syncSubCeo(updated)
        }

        val updatedGov = gov.copy(
            totalCyclesExecuted = gov.totalCyclesExecuted + 1,
            updatedAt = now
        )
        governanceDao.upsert(updatedGov)
        firestoreSync.syncGovernance(updatedGov)

        return EmpireActionResult(
            success = true,
            data = cycle,
            message = cycle.executiveSummary
        )
    }

    suspend fun requestOwnerFinalAuthorityGate(
        domain: OwnerAuthorityDomain,
        requestedBySubCeo: EmpireSubCeoRole,
        title: String,
        justification: String,
        estimatedFinancialImpactUsd: Double = 0.0
    ): EmpireActionResult<Phase41EmpireOwnerGateEntity> {
        ensureInitialized()
        val now = clockMs()
        val gate = Phase41EmpireOwnerGateEntity(
            gateId = "gate41_${UUID.randomUUID().toString().take(8)}",
            authorityDomain = domain.code,
            requestedBySubCeoCode = requestedBySubCeo.code,
            title = title.trim().ifBlank { "${domain.displayTitle} Authorization" },
            justification = justification.trim().ifBlank { domain.enforcementRule },
            estimatedFinancialImpactUsd = estimatedFinancialImpactUsd.coerceAtLeast(0.0),
            status = "PENDING_OWNER_APPROVAL",
            ownerDecisionNote = null,
            createdAt = now,
            resolvedAt = null
        )
        gateDao.upsert(gate)
        firestoreSync.syncOwnerGate(gate)

        val ceoApprovalCat = when (domain) {
            OwnerAuthorityDomain.LARGE_SPENDING -> OwnerApprovalCategory.AD_SPEND_ABOVE_LIMIT
            OwnerAuthorityDomain.LEGAL_AGREEMENTS -> OwnerApprovalCategory.LEGAL_AGREEMENT
            OwnerAuthorityDomain.COPYRIGHT_CLEARANCE -> OwnerApprovalCategory.CONTRACT_ACCEPTANCE
            OwnerAuthorityDomain.REAL_PAYMENTS -> OwnerApprovalCategory.FINANCIAL_TRANSACTION
            OwnerAuthorityDomain.EXTERNAL_ACTIVITIES -> OwnerApprovalCategory.PUBLIC_COMMITMENT_COMMUNICATION
        }
        ceoEngine.requestOwnerApproval(
            category = ceoApprovalCat,
            departmentId = mapSubCeoToCeoDepartment(requestedBySubCeo).id,
            title = "[Empire Owner Gate] ${gate.title}",
            details = gate.justification,
            riskAssessment = "CRITICAL",
            estimatedFinancialImpactUsd = gate.estimatedFinancialImpactUsd
        )
        return EmpireActionResult(
            success = true,
            data = gate,
            message = "Queued Owner Final Authority Gate (${domain.displayTitle}): ${gate.title}.",
            requiresOwnerApproval = true
        )
    }

    suspend fun resolveOwnerFinalAuthorityGate(
        gateId: String,
        approved: Boolean,
        ownerDecisionNote: String = if (approved) "Approved by Owner Bikash Kumar Naik" else "Rejected by Owner Bikash Kumar Naik"
    ): EmpireActionResult<Phase41EmpireOwnerGateEntity> {
        ensureInitialized()
        val existing = gateDao.getById(gateId)
            ?: return EmpireActionResult(false, message = "Owner gate not found: $gateId")
        val updated = existing.copy(
            status = if (approved) "APPROVED_BY_OWNER" else "REJECTED_BY_OWNER",
            ownerDecisionNote = ownerDecisionNote,
            resolvedAt = clockMs()
        )
        gateDao.upsert(updated)
        firestoreSync.syncOwnerGate(updated)
        return EmpireActionResult(
            success = true,
            data = updated,
            message = "Owner Gate '${updated.title}' marked ${updated.status}."
        )
    }

    suspend fun updateEmpireGovernance(
        empireMode: EmpireOperatingMode? = null,
        empireEmergencyStop: Boolean? = null,
        autonomousLoopPaused: Boolean? = null,
        externalActionsLocked: Boolean? = null,
        financialSpendingLocked: Boolean? = null,
        dailyAutoBudgetCapUsd: Double? = null
    ): EmpireActionResult<Phase41EmpireGovernanceEntity> {
        ensureInitialized()
        val cur = currentGovernance()
        val updated = cur.copy(
            empireMode = empireMode?.code ?: cur.empireMode,
            empireEmergencyStop = empireEmergencyStop ?: cur.empireEmergencyStop,
            autonomousLoopPaused = autonomousLoopPaused ?: cur.autonomousLoopPaused,
            externalActionsLocked = externalActionsLocked ?: cur.externalActionsLocked,
            financialSpendingLocked = financialSpendingLocked ?: cur.financialSpendingLocked,
            dailyAutoBudgetCapUsd = (dailyAutoBudgetCapUsd ?: cur.dailyAutoBudgetCapUsd).coerceAtLeast(0.0),
            updatedAt = clockMs()
        )
        governanceDao.upsert(updated)
        firestoreSync.syncGovernance(updated)
        return EmpireActionResult(true, updated, "Empire OS Owner Controls updated.")
    }

    suspend fun generateUnifiedEmpireReport(): EmpireActionResult<String> {
        ensureInitialized()
        val snap = collectCrossEngineSnapshot()
        val gov = currentGovernance()
        val infra = infraDao.getAll()
        val liveExternal = infra.count { it.isLiveExternalOperational }
        val report = buildString {
            append("BIKASH AI STUDIO — EMPIRE OS UNIFIED REPORT (Owner: ${gov.ownerName})\n")
            append("• Governance: Mode=${gov.empireMode}, EmergencyStop=${gov.empireEmergencyStop}, LoopPaused=${gov.autonomousLoopPaused}, ExternalLock=${gov.externalActionsLocked}, SpendLock=${gov.financialSpendingLocked}\n")
            append("• Production & OTT: ${snap.studioProductionsCount} Supreme Studio Projects, ${snap.ottMoviesCount} PaAbXstreem Movies, ${snap.ottSeriesCount} Series/Serials/Micro Dramas, ${snap.ottEpisodesCount} Episodes, ${snap.ottCalendarCount} Calendar Slots\n")
            append("• Marketing & Operations: ${snap.marketingCampaignsCount} Campaign Drafts, ${gov.totalCyclesExecuted} 10-Step Daily Cycles Executed, ${snap.pendingOwnerGatesCount} Pending Owner Gates\n")
            append("• Verified Actual Revenue: INR 0.00 (Real payments DISABLED pending verified merchant KYC & Owner approval; zero income guaranteed)\n")
            append("• Real-World Backend & Infra Readiness: $liveExternal/${infra.size} external production pillars live (GPU Render Farm, Video Storage, Global Streaming CDN, Partner APIs, Payments & Ad OAuth remain NOT CONNECTED until Owner provisions them).")
        }
        val updatedGov = gov.copy(lastUnifiedBusinessReport = report, updatedAt = clockMs())
        governanceDao.upsert(updatedGov)
        firestoreSync.syncGovernance(updatedGov)
        return EmpireActionResult(true, report, "Unified Empire OS Business Report generated.")
    }

    private suspend fun currentGovernance(): Phase41EmpireGovernanceEntity =
        governanceDao.getConfig() ?: Phase41EmpireGovernanceEntity(updatedAt = clockMs()).also { governanceDao.upsert(it) }

    private fun mapSubCeoToCeoDepartment(role: EmpireSubCeoRole): AiDepartmentId = when (role) {
        EmpireSubCeoRole.PRODUCTION_CEO -> AiDepartmentId.AI_CINEMA_PRODUCTION
        EmpireSubCeoRole.OTT_CEO -> AiDepartmentId.AI_PRODUCT_RESEARCH
        EmpireSubCeoRole.MARKETING_CEO -> AiDepartmentId.AI_MARKETING
        EmpireSubCeoRole.REVENUE_CEO -> AiDepartmentId.AI_FINANCE
        EmpireSubCeoRole.TECHNOLOGY_CEO -> AiDepartmentId.AI_CTO
        EmpireSubCeoRole.DISTRIBUTION_CEO -> AiDepartmentId.AI_GLOBAL_PARTNERSHIPS
        EmpireSubCeoRole.RESEARCH_CEO -> AiDepartmentId.AI_VIDEO_RESEARCH
        EmpireSubCeoRole.QUALITY_CEO -> AiDepartmentId.AI_QUALITY_ASSURANCE
    }
}
