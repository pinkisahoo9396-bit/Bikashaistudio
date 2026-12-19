package com.example.premiere49

import android.content.Context
import com.example.data.local.*
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * PHASE 49: WORLD CLASS GLOBAL PREMIERE, BIG-SCREEN DISTRIBUTION & AUTONOMOUS WORLDWIDE OTT PROMOTION ENGINE
 *
 * Coordinated by Central BIKASH AI CEO for Owner Bikash Kumar Naik across BIKASH AI STUDIO & PaAbXstreem.
 * Strict Truthfulness & Rights Guardrails:
 * - Never marks any film LIVE_AND_VERIFIED unless actual video files, HLS/DASH manifests, storage/CDN, rights, and playback are verified.
 * - Never distributes in any territory without verified rights.
 * - Never claims paid ads, Smart TV app store publication, or external contracts without connected APIs & Owner Approval.
 * - Never fabricates audience statistics or actual revenue (Verified Actual Premiere Revenue = INR 0.00 until live verified).
 */
class Phase49GlobalPremiereEngine(
    private val db: CinemaAppDatabase,
    context: Context? = null
) {
    private val planDao = db.phase49MoviePremierePlanDao()
    private val territoryDao = db.phase49TerritoryReleaseDao()
    private val infraDao = db.phase49BigScreenInfraDao()
    private val eventDao = db.phase49PremiereEventDao()
    private val campaignDao = db.phase49MarketingCampaignDao()
    private val intelDao = db.phase49AudienceIntelDao()
    private val partnerDao = db.phase49DistributionPartnerDao()
    private val gateDao = db.phase49PremiereApprovalGateDao()
    private val controlDao = db.phase49PremiereControlDao()
    private val auditDao = db.phase49PremiereAuditLogDao()
    private val centralCeoAuditDao = db.aiCeoAuditLogDao()
    private val firestoreSync = Premiere49FirestoreSync(context)

    fun observePremierePlans(): Flow<List<Phase49MoviePremierePlanEntity>> = planDao.observeAll()
    fun observeTerritories(): Flow<List<Phase49TerritoryReleaseEntity>> = territoryDao.observeAll()
    fun observeBigScreenInfra(): Flow<List<Phase49BigScreenInfraEntity>> = infraDao.observeAll()
    fun observeEvents(): Flow<List<Phase49PremiereEventEntity>> = eventDao.observeAll()
    fun observeCampaigns(): Flow<List<Phase49MarketingCampaignEntity>> = campaignDao.observeAll()
    fun observeAudienceIntel(): Flow<List<Phase49AudienceIntelEntity>> = intelDao.observeAll()
    fun observePartners(): Flow<List<Phase49DistributionPartnerEntity>> = partnerDao.observeAll()
    fun observeApprovalGates(): Flow<List<Phase49PremiereApprovalGateEntity>> = gateDao.observeAll()
    fun observeControl(): Flow<Phase49PremiereControlEntity?> = controlDao.observePrimary()
    fun observeAuditLogs(): Flow<List<Phase49PremiereAuditLogEntity>> = auditDao.observeRecent()

    suspend fun ensureInitialized(): Phase49PremiereControlEntity {
        val now = System.currentTimeMillis()
        if (planDao.getAll().isEmpty()) {
            planDao.upsertAll(seedPremierePlans(now))
        }
        if (territoryDao.getAll().isEmpty()) {
            territoryDao.upsertAll(seed10GlobalTerritories(now))
        }
        if (infraDao.getAll().isEmpty()) {
            infraDao.upsertAll(seedBigScreenAndInfraMatrix(now))
        }
        if (eventDao.getAll().isEmpty()) {
            eventDao.upsertAll(seed8PremiereEventTypes(now))
        }
        if (campaignDao.getAll().isEmpty()) {
            campaignDao.upsertAll(seed10MarketingChannels(now))
        }
        if (intelDao.getAll().isEmpty()) {
            intelDao.upsertAll(seedHonestAudienceIntel(now))
        }
        if (partnerDao.getAll().isEmpty()) {
            partnerDao.upsertAll(seed6PartnerTracks(now))
        }
        if (controlDao.getPrimary() == null) {
            val initial = Phase49PremiereControlEntity(
                configId = PRIMARY_CONFIG_ID,
                defaultTimezone = DEFAULT_TIMEZONE_IST,
                emergencyReleaseSuspensionActive = false,
                verifiedActualPremiereRevenueInr = 0.0,
                projectedPremiereRevenueInr = 0.0,
                totalOneClickPremiereRuns = 0,
                lastOneClick12StepReport = "Ready for ONE CLICK WORLDWIDE PREMIERE & PROMOTION. Verified Revenue: INR 0.00. Cloud CDN/Transcoding & Smart TV distribution honestly marked CONFIGURATION_REQUIRED.",
                lastDailyMarketingReport = "Asia/Kolkata Scheduler Ready • 10 Marketing Channels Cataloged • Paid Ads & External API Publish Locked Pending Owner Approval.",
                updatedAt = now
            )
            controlDao.upsert(initial)
            firestoreSync.syncControl(initial)
            audit("GLOBAL_PREMIERE_CEO", "PREMIERE_PLAN", "Initialized Phase 49 Global Premiere, Big-Screen & Worldwide Promotion Engine.", "INFO")
        }
        return controlDao.getPrimary()!!
    }

    /**
     * SECTION 12: ONE CLICK WORLDWIDE PREMIERE & PROMOTION (All 12 Steps).
     * Inspects real Room/PaAbXstreem state, enforces strict rights/asset/manifest gates,
     * prepares 10-asset promo kit, regional schedules, marketing campaigns, queues Owner Approvals,
     * and dispatches executive report to Central BIKASH AI CEO.
     */
    suspend fun executeOneClickWorldwidePremiereAndPromotion(premiereId: String = "prem49_surya_putra"): Result<String> {
        val control = ensureInitialized()
        if (control.emergencyReleaseSuspensionActive) {
            return Result.failure(IllegalStateException("EMERGENCY RELEASE SUSPENSION active. All worldwide premieres and promotions are halted."))
        }
        val plan = planDao.getById(premiereId) ?: planDao.getAll().firstOrNull()
            ?: return Result.failure(IllegalArgumentException("No premiere plan found."))

        val now = System.currentTimeMillis()
        val istStamp = formatIstTimestamp(now)

        // Step 1 & 2: Inspect movie completion status & verify technical quality
        val ottMoviesCount = db.phase40OttMovieDao().getAll().size
        val serialShowsCount = db.phase43SerialShowDao().getAll().size
        val qualityPassed = plan.productionCompleted && plan.qualityScorePercent >= 85

        // Step 3: Check distribution rights across all 10 territories (NEVER distribute where rightsVerified == false)
        val territories = territoryDao.getAll()
        val licensedTerritories = territories.filter { it.rightsVerified && it.distributionAllowed }
        val blockedTerritories = territories.filter { !it.rightsVerified }

        // Step 4 & 5: Prepare worldwide release strategy & 10-asset automatic promotional kit
        val promoKitAssets = listOf(
            "Official Movie Poster", "Teaser", "Main Cinematic Trailer",
            "Character Intro Videos", "Behind-The-Scenes (BTS)", "Short Vertical Promo Clips",
            "Social Media Posts", "Release Countdown", "Premiere Announcement", "Audience Engagement Campaign"
        )
        val updatedPlan = plan.copy(
            promoKitGeneratedCount = promoKitAssets.size,
            promoKitSummary = "10/10 Promo Blueprints Prepared: ${promoKitAssets.joinToString(", ")} (Talent/music permissions & external media render verified before live publish).",
            currentPipelineStageIndex = computeHonestPipelineStage(plan),
            currentPipelineStageLabel = stageLabelFor(computeHonestPipelineStage(plan)),
            liveVerified = canMarkLiveAndVerified(plan),
            honestStatus = if (canMarkLiveAndVerified(plan)) "LIVE_AND_VERIFIED"
            else if (!plan.ownerRightsApproved) "OWNER_APPROVAL_REQUIRED"
            else "CONFIGURATION_REQUIRED",
            updatedAt = now
        )
        planDao.upsert(updatedPlan)
        firestoreSync.syncPremierePlan(updatedPlan)

        // Step 6 & 7: Prepare regional release schedules & OTT publishing packages (honestly gated if CDN/HLS missing)
        val events = eventDao.getAll()
        events.forEach { ev ->
            val updatedEv = ev.copy(
                honestStatus = if (ev.liveStreamingInfraConfigured && updatedPlan.liveVerified) "LIVE_AND_VERIFIED" else "CONFIGURATION_REQUIRED",
                updatedAt = now
            )
            eventDao.upsert(updatedEv)
        }

        // Step 8: Prepare marketing campaigns across 10 channels in Asia/Kolkata + regional zones
        val campaigns = campaignDao.getAll()
        var readyOrganicCount = 0
        var gatedPaidCount = 0
        campaigns.forEach { camp ->
            val nextStatus = when {
                camp.isPaidAdvertising && !camp.ownerBudgetApproved -> {
                    gatedPaidCount++
                    "OWNER_APPROVAL_REQUIRED"
                }
                !camp.apiAccountConnected -> "CONFIGURATION_REQUIRED"
                else -> {
                    readyOrganicCount++
                    "IMPLEMENTED"
                }
            }
            campaignDao.upsert(camp.copy(honestStatus = nextStatus, updatedAt = now))
        }

        // Step 9: Request explicit Owner Approval for restricted actions (Rights, Paid Ads, Commercial Contracts)
        val existingGates = gateDao.getAll()
        if (!updatedPlan.ownerRightsApproved && existingGates.none { it.category == "FILM_RIGHTS_RELEASE" && it.status == "OWNER_APPROVAL_REQUIRED" }) {
            queueOwnerApproval(
                category = "FILM_RIGHTS_RELEASE",
                title = "Final Owner Release & Territory Rights Sign-Off: ${updatedPlan.movieTitle}",
                hindiExplanation = "${updatedPlan.movieTitle} के विश्वव्यापी अधिकार, प्रीमियर तारीख और बाहरी वितरण के लिए मालिक Bikash Kumar Naik की अंतिम स्वीकृति अनिवार्य है।",
                estimatedCostInr = 0.0
            )
        }
        if (gatedPaidCount > 0 && existingGates.none { it.category == "PAID_AD_BUDGET" && it.status == "OWNER_APPROVAL_REQUIRED" }) {
            queueOwnerApproval(
                category = "PAID_AD_BUDGET",
                title = "Approve Paid Global Advertising Budget (Google Ads / Social Campaigns)",
                hindiExplanation = "पेड विज्ञापन बजट केवल मालिक की स्वीकृति के बाद ही खर्च होगा (वर्तमान स्वीकृत बजट: INR 0.00)।",
                estimatedCostInr = 15000.0
            )
        }

        // Step 10, 11, 12: Authorized publish gate, honest analytics check & Global Premiere Report
        val verifiedRevenueInr = db.phase47FinanceControlDao().getPrimary()?.verifiedActualRevenueInr ?: 0.0
        val report = buildString {
            appendLine("PAABXSTREEM — 12-STEP ONE CLICK WORLDWIDE PREMIERE REPORT ($istStamp IST)")
            appendLine("1. Completion: ${updatedPlan.movieTitle} (Completed=${updatedPlan.productionCompleted}, OTT Catalog=$ottMoviesCount films, $serialShowsCount serials)")
            appendLine("2. Technical Quality: ${updatedPlan.qualityScorePercent}% (QC Passed=$qualityPassed)")
            appendLine("3. Territory Rights: ${licensedTerritories.size}/${territories.size} rights-verified; ${blockedTerritories.size} territories BLOCKED until rights verified")
            appendLine("4. Strategy & 5. Promo Kit: 10/10 promotional assets prepared (Poster, Teaser, Trailer, BTS, Countdown, Social)")
            appendLine("6. Regional Schedules: ${territories.size} territories mapped (Default Asia/Kolkata + global zones)")
            appendLine("7. OTT Package Pipeline: Stage ${updatedPlan.currentPipelineStageIndex}/11 (${updatedPlan.currentPipelineStageLabel}) • Live Verified=${updatedPlan.liveVerified}")
            appendLine("8. Marketing Campaigns: ${campaigns.size} channels planned ($gatedPaidCount paid gated by Owner Budget, $readyOrganicCount connected)")
            appendLine("9. Owner Approvals: ${gateDao.getAll().count { it.status == "OWNER_APPROVAL_REQUIRED" }} pending Bikash Kumar Naik review")
            appendLine("10. Authorized Publishing: External APIs NOT connected -> Zero unauthorized publishing executed")
            appendLine("11. Performance Analytics: Verified Actual Revenue = INR ${"%.2f".format(verifiedRevenueInr)} | Live Telemetry = NO_LIVE_TELEMETRY_YET")
            append("12. Honest Verdict: Planning & Local Engine TESTED; Live Global Streaming, Smart TV Apps & Paid Ads remain CONFIGURATION_REQUIRED / OWNER_APPROVAL_REQUIRED.")
        }

        val updatedCtrl = control.copy(
            verifiedActualPremiereRevenueInr = verifiedRevenueInr,
            totalOneClickPremiereRuns = control.totalOneClickPremiereRuns + 1,
            lastOneClick12StepReport = report,
            lastDailyMarketingReport = "Daily Scheduler ($istStamp IST): ${campaigns.size} channels audited • ${events.size} premiere events tracked • 0 unauthorized posts.",
            updatedAt = now
        )
        controlDao.upsert(updatedCtrl)
        firestoreSync.syncControl(updatedCtrl)

        // Dispatch directly to Central Phase 33 BIKASH AI CEO
        centralCeoAuditDao.insert(
            AiCeoAuditLogEntity(
                logId = "ceoprem49_${UUID.randomUUID().toString().take(8)}",
                actor = "GLOBAL_PREMIERE_CEO_PHASE49",
                departmentId = "dept_ai_marketing",
                actionType = "REPORT_GENERATED",
                summary = "12-Step One-Click Worldwide Premiere & Promotion Executed (${updatedPlan.movieTitle})",
                details = report.take(900),
                severity = "INFO",
                createdAt = now
            )
        )
        audit("GLOBAL_PREMIERE_CEO", "PIPELINE", "Executed 12-Step One-Click Worldwide Premiere for ${updatedPlan.movieTitle}. LiveVerified=${updatedPlan.liveVerified}.", "INFO")
        return Result.success(report)
    }

    /**
     * Module 21 Helper: Returns all 14 global promotional deliverables with localized campaign intent,
     * preserving the existing 10-asset Phase 49 contract on [executeOneClickWorldwidePremiereAndPromotion].
     */
    fun generate14DeliverablePromoBlueprint(movieTitle: String): List<String> = listOf(
        "1. First Look ($movieTitle)",
        "2. Character Posters ($movieTitle)",
        "3. Motion Posters ($movieTitle)",
        "4. Glimpses ($movieTitle)",
        "5. First Teaser ($movieTitle)",
        "6. Official Teaser ($movieTitle)",
        "7. Official Trailer ($movieTitle)",
        "8. Final Trailer ($movieTitle)",
        "9. Behind-The-Scenes BTS Videos ($movieTitle)",
        "10. Character Introductions ($movieTitle)",
        "11. Music Previews ($movieTitle)",
        "12. Release Countdown ($movieTitle)",
        "13. Premiere Announcements ($movieTitle)",
        "14. Post-Release Highlights ($movieTitle)"
    )

    /**
     * SECTION 8 STRICT GATE: Attempts to mark a movie LIVE_AND_VERIFIED.
     * STRICTLY FAILS unless production, QC, rights, master export, HLS/DASH transcoding,
     * subtitles/dubbing, cloud storage/CDN, and actual playback are ALL verified!
     */
    suspend fun attemptMarkMovieLive(premiereId: String): Result<Phase49MoviePremierePlanEntity> {
        val control = ensureInitialized()
        if (control.emergencyReleaseSuspensionActive) {
            return Result.failure(IllegalStateException("Emergency Release Suspension active."))
        }
        val plan = planDao.getById(premiereId)
            ?: return Result.failure(IllegalArgumentException("Premiere plan not found: $premiereId"))

        if (!canMarkLiveAndVerified(plan)) {
            val missing = buildList {
                if (!plan.productionCompleted) add("Production")
                if (!plan.rightsVerified || !plan.ownerRightsApproved) add("Owner-Verified Rights")
                if (!plan.masterExportVerified) add("Master Video Export")
                if (!plan.transcodingHlsDashVerified) add("HLS/DASH Transcoding & Manifest")
                if (!plan.subtitlesAndDubbingVerified) add("Subtitles/Dubbing Validation")
                if (!plan.storageAndCdnConfigured) add("Secure Cloud Storage & CDN")
                if (!plan.playbackVerified) add("Verified Playback")
            }
            audit(
                actor = "OTT_PIPELINE_GUARD",
                category = "RIGHTS_GUARD",
                summary = "Blocked false LIVE claim for ${plan.movieTitle}. Missing verified prerequisites: ${missing.joinToString(", ")}.",
                severity = "WARNING"
            )
            return Result.failure(
                IllegalStateException("Cannot mark movie LIVE_AND_VERIFIED until verified: ${missing.joinToString(", ")}")
            )
        }
        val livePlan = plan.copy(
            liveVerified = true,
            currentPipelineStageIndex = 11,
            currentPipelineStageLabel = stageLabelFor(11),
            honestStatus = "LIVE_AND_VERIFIED",
            updatedAt = System.currentTimeMillis()
        )
        planDao.upsert(livePlan)
        firestoreSync.syncPremierePlan(livePlan)
        return Result.success(livePlan)
    }

    /**
     * SECTION 2 STRICT TERRITORY RIGHTS GATE:
     * Attempts to enable distribution in a territory. Strictly refuses if rightsVerified == false.
     */
    suspend fun attemptEnableTerritoryDistribution(territoryCode: String): Result<Phase49TerritoryReleaseEntity> {
        val control = ensureInitialized()
        if (control.emergencyReleaseSuspensionActive) {
            return Result.failure(IllegalStateException("Emergency Release Suspension active."))
        }
        val territory = territoryDao.getByCode(territoryCode)
            ?: return Result.failure(IllegalArgumentException("Unknown territory: $territoryCode"))

        if (!territory.rightsVerified) {
            audit(
                actor = "TERRITORY_RIGHTS_GUARD",
                category = "RIGHTS_GUARD",
                summary = "BLOCKED distribution in ${territory.territoryName} ($territoryCode): territory rights are NOT verified.",
                severity = "CRITICAL"
            )
            return Result.failure(
                SecurityException("RIGHTS BLOCK: Never distribute content in ${territory.territoryName} without verified territory rights.")
            )
        }
        val enabled = territory.copy(
            distributionAllowed = true,
            honestStatus = "IMPLEMENTED",
            updatedAt = System.currentTimeMillis()
        )
        territoryDao.upsert(enabled)
        firestoreSync.syncTerritory(enabled)
        return Result.success(enabled)
    }

    /**
     * SECTION 5 PAID AD GATE: Blocks paid advertising activation without explicit Owner-approved budget.
     */
    suspend fun attemptActivateMarketingCampaign(campaignId: String): Result<Phase49MarketingCampaignEntity> {
        val control = ensureInitialized()
        if (control.emergencyReleaseSuspensionActive) {
            return Result.failure(IllegalStateException("Emergency Release Suspension active."))
        }
        val camp = campaignDao.getById(campaignId)
            ?: return Result.failure(IllegalArgumentException("Campaign not found: $campaignId"))

        if (camp.isPaidAdvertising && !camp.ownerBudgetApproved) {
            queueOwnerApproval(
                category = "PAID_AD_BUDGET",
                title = "Approve Paid Ad Campaign: ${camp.channelDisplayName} (INR ${"%.2f".format(camp.proposedBudgetInr)})",
                hindiExplanation = "${camp.channelDisplayName} पर पेड प्रचार के लिए मालिक की बजट स्वीकृति अनिवार्य है।",
                estimatedCostInr = camp.proposedBudgetInr
            )
            return Result.failure(SecurityException("OWNER_APPROVAL_REQUIRED: Paid advertising on ${camp.channelDisplayName} requires Owner-approved budget."))
        }
        if (!camp.apiAccountConnected) {
            return Result.failure(IllegalStateException("CONFIGURATION_REQUIRED: Connect authorized ${camp.channelDisplayName} API account before publishing."))
        }
        if (!camp.talentMusicPermissionsVerified) {
            return Result.failure(SecurityException("RIGHTS BLOCK: Obtain talent, music & distribution permissions before publishing."))
        }
        val active = camp.copy(honestStatus = "IMPLEMENTED", updatedAt = System.currentTimeMillis())
        campaignDao.upsert(active)
        return Result.success(active)
    }

    /**
     * SECTION 11 GLOBAL DISTRIBUTION PARTNERSHIP AGENT:
     * Prepares truthful partnership proposal using partnership.bikashaistudio@gmail.com.
     * NEVER signs contracts or grants distribution rights without Owner Approval!
     */
    suspend fun prepareDistributionPartnerProposal(partnerId: String): Result<Phase49DistributionPartnerEntity> {
        ensureInitialized()
        val partner = partnerDao.getById(partnerId)
            ?: return Result.failure(IllegalArgumentException("Partner not found: $partnerId"))

        val updated = partner.copy(
            proposalPrepared = true,
            contactEmailUsed = OFFICIAL_EMAIL,
            responseStatus = "AWAITING_OWNER_APPROVAL",
            contractSignedByOwner = false,
            updatedAt = System.currentTimeMillis()
        )
        partnerDao.upsert(updated)
        queueOwnerApproval(
            category = "DISTRIBUTION_CONTRACT",
            title = "Review Distribution Proposal: ${partner.partnerName}",
            hindiExplanation = "${partner.partnerName} को वितरण प्रस्ताव भेजने या कोई अनुबंध/अधिकार देने से पहले मालिक Bikash Kumar Naik की अनुमति अनिवार्य है।",
            estimatedCostInr = 0.0
        )
        audit("PARTNERSHIP_AGENT", "PARTNER", "Prepared truthful proposal for ${partner.partnerName} ($OFFICIAL_EMAIL). Contract signing strictly locked for Owner.", "INFO")
        return Result.success(updated)
    }

    suspend fun attemptSignDistributionContract(partnerId: String, ownerExplicitlyApproved: Boolean): Result<Phase49DistributionPartnerEntity> {
        ensureInitialized()
        val partner = partnerDao.getById(partnerId)
            ?: return Result.failure(IllegalArgumentException("Partner not found: $partnerId"))
        if (!ownerExplicitlyApproved) {
            return Result.failure(SecurityException("OWNER_APPROVAL_REQUIRED: AI cannot sign distribution contracts or grant rights without Bikash Kumar Naik approval."))
        }
        val signed = partner.copy(
            contractSignedByOwner = true,
            responseStatus = "OUTREACH_PENDING_MANUAL_SEND",
            updatedAt = System.currentTimeMillis()
        )
        partnerDao.upsert(signed)
        audit("OWNER_BIKASH_NAIK", "PARTNER", "Owner approved distribution partnership terms for ${partner.partnerName}.", "INFO")
        return Result.success(signed)
    }

    /**
     * SECTION 3 BIG-SCREEN / SMART TV EXPERIENCE CONTROLS (User Profile, Multilingual Audio, Subtitles, Watchlist).
     */
    suspend fun updateBigScreenViewerPreferences(
        profileName: String? = null,
        audioLanguage: String? = null,
        subtitleLanguage: String? = null,
        incrementWatchlist: Boolean = false
    ): Phase49PremiereControlEntity {
        val current = ensureInitialized()
        val updated = current.copy(
            activeViewerProfileName = profileName ?: current.activeViewerProfileName,
            selectedAudioLanguage = audioLanguage ?: current.selectedAudioLanguage,
            selectedSubtitleLanguage = subtitleLanguage ?: current.selectedSubtitleLanguage,
            watchlistCount = if (incrementWatchlist) current.watchlistCount + 1 else current.watchlistCount,
            updatedAt = System.currentTimeMillis()
        )
        controlDao.upsert(updated)
        firestoreSync.syncControl(updated)
        return updated
    }

    /**
     * SECTION 10 AI PROMOTION SCHEDULER (runs autonomously via WorkManager or UI in Asia/Kolkata).
     */
    suspend fun runScheduledPromotionSweep(): Result<String> {
        val control = ensureInitialized()
        if (control.emergencyReleaseSuspensionActive) {
            return Result.failure(IllegalStateException("Emergency Release Suspension active."))
        }
        val now = System.currentTimeMillis()
        val istStamp = formatIstTimestamp(now)
        val plans = planDao.getAll()
        val campaigns = campaignDao.getAll()
        val summary = "AI Promotion Scheduler ($istStamp Asia/Kolkata): Audited ${plans.size} upcoming release(s) & ${campaigns.size} channels. " +
            "Organic drafts updated; paid ads & external API posting remain gated by Owner Approval / OAuth."
        val updated = control.copy(lastDailyMarketingReport = summary, updatedAt = now)
        controlDao.upsert(updated)
        firestoreSync.syncControl(updated)
        audit("PROMO_SCHEDULER", "MARKETING", summary, "INFO")
        return Result.success(summary)
    }

    /**
     * SECTION 14 EMERGENCY RELEASE SUSPENSION (Owner Kill Switch).
     */
    suspend fun setEmergencyReleaseSuspension(active: Boolean): Phase49PremiereControlEntity {
        val current = ensureInitialized()
        val updated = current.copy(
            emergencyReleaseSuspensionActive = active,
            updatedAt = System.currentTimeMillis()
        )
        controlDao.upsert(updated)
        firestoreSync.syncControl(updated)
        audit(
            actor = "OWNER_BIKASH_NAIK",
            category = "EMERGENCY_SUSPENSION",
            summary = if (active) "EMERGENCY RELEASE SUSPENSION ACTIVATED: All global premieres, territory releases & marketing campaigns suspended."
            else "Emergency Release Suspension lifted by Owner Bikash Kumar Naik.",
            severity = if (active) "CRITICAL" else "INFO"
        )
        return updated
    }

    suspend fun resolveOwnerApprovalGate(gateId: String, approve: Boolean, note: String): Result<Phase49PremiereApprovalGateEntity> {
        ensureInitialized()
        val gate = gateDao.getById(gateId)
            ?: return Result.failure(IllegalArgumentException("Approval gate not found: $gateId"))
        val resolved = gate.copy(
            status = if (approve) "APPROVED_BY_OWNER" else "REJECTED_BY_OWNER",
            ownerDecisionNote = note.take(300),
            resolvedAt = System.currentTimeMillis()
        )
        gateDao.upsert(resolved)
        audit("OWNER_BIKASH_NAIK", "OWNER_APPROVAL", "Owner ${if (approve) "APPROVED" else "REJECTED"} [${gate.category}] ${gate.title}.", "INFO")
        return Result.success(resolved)
    }

    private suspend fun queueOwnerApproval(category: String, title: String, hindiExplanation: String, estimatedCostInr: Double) {
        val gate = Phase49PremiereApprovalGateEntity(
            gateId = "premgate49_${UUID.randomUUID().toString().take(8)}",
            category = category,
            title = title,
            hindiExplanation = hindiExplanation,
            estimatedCostInr = estimatedCostInr.coerceAtLeast(0.0),
            requestedBy = "GLOBAL_PREMIERE_CEO",
            status = "OWNER_APPROVAL_REQUIRED",
            ownerDecisionNote = null,
            createdAt = System.currentTimeMillis()
        )
        gateDao.upsert(gate)
    }

    private fun canMarkLiveAndVerified(plan: Phase49MoviePremierePlanEntity): Boolean =
        plan.productionCompleted &&
            plan.qualityScorePercent >= 85 &&
            plan.rightsVerified &&
            plan.ownerRightsApproved &&
            plan.masterExportVerified &&
            plan.transcodingHlsDashVerified &&
            plan.subtitlesAndDubbingVerified &&
            plan.storageAndCdnConfigured &&
            plan.playbackVerified

    private fun computeHonestPipelineStage(plan: Phase49MoviePremierePlanEntity): Int = when {
        !plan.productionCompleted -> 1
        plan.qualityScorePercent < 85 -> 2
        !plan.rightsVerified -> 3
        !plan.masterExportVerified -> 4
        !plan.transcodingHlsDashVerified -> 5
        !plan.subtitlesAndDubbingVerified -> 6
        !plan.storageAndCdnConfigured -> 7
        !plan.playbackVerified -> 8
        !plan.ownerRightsApproved -> 9
        else -> 11
    }

    private fun stageLabelFor(index: Int): String = when (index) {
        1 -> "1. AI Film Production"
        2 -> "2. Quality Control"
        3 -> "3. Rights Verification"
        4 -> "4. Master Video Export"
        5 -> "5. HLS/DASH Transcoding"
        6 -> "6. Subtitles & Dubbing Validation"
        7 -> "7. OTT CMS & Cloud Storage/CDN"
        8 -> "8. Release Scheduling & Playback Check"
        9 -> "9. Worldwide Distribution (Owner Gate)"
        10 -> "10. Global Marketing Campaign"
        else -> "11. Live Performance Analytics"
    }

    private fun formatIstTimestamp(epochMs: Long): String =
        Instant.ofEpochMilli(epochMs)
            .atZone(ZoneId.of(DEFAULT_TIMEZONE_IST))
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

    private suspend fun audit(actor: String, category: String, summary: String, severity: String) {
        val entry = Phase49PremiereAuditLogEntity(
            auditId = "aud49_${UUID.randomUUID().toString().take(8)}",
            actor = actor,
            category = category,
            summary = summary,
            severity = severity,
            createdAt = System.currentTimeMillis()
        )
        auditDao.insert(entry)
        firestoreSync.syncAuditLog(entry)
    }

    private fun seedPremierePlans(now: Long) = listOf(
        Phase49MoviePremierePlanEntity(
            premiereId = "prem49_surya_putra",
            contentId = "film_surya_putra_01",
            movieTitle = "Surya Putra: Dawn of Konark",
            contentType = "FEATURE_FILM",
            genre = "Mythological Sci-Fi Epic",
            primaryLanguageCode = "hi",
            qualityScorePercent = 92,
            productionCompleted = true,
            rightsVerified = true,
            masterExportVerified = true,
            transcodingHlsDashVerified = false, // Honest: external HLS/DASH transcoder not connected yet
            subtitlesAndDubbingVerified = false,
            storageAndCdnConfigured = false,
            playbackVerified = false,
            liveVerified = false,
            currentPipelineStageIndex = 5,
            currentPipelineStageLabel = "5. HLS/DASH Transcoding",
            targetTerritoriesCsv = "IN, US, UK, CA, AU, EU, ME, SEA, AF, GL",
            recommendedReleaseDateIst = "2027-01-26 20:00 IST (Proposed)",
            promoKitGeneratedCount = 0,
            promoKitSummary = "Pending One-Click Premiere & Promotion execution.",
            ownerRightsApproved = false,
            honestStatus = "CONFIGURATION_REQUIRED",
            updatedAt = now
        ),
        Phase49MoviePremierePlanEntity(
            premiereId = "prem49_gaon_global",
            contentId = "serial_gaon_se_global_s1",
            movieTitle = "Gaon Se Global — Season 1 Premiere",
            contentType = "DAILY_SERIAL",
            genre = "Inspirational Family Drama",
            primaryLanguageCode = "hi",
            qualityScorePercent = 94,
            productionCompleted = true,
            rightsVerified = true,
            masterExportVerified = true,
            transcodingHlsDashVerified = false,
            subtitlesAndDubbingVerified = false,
            storageAndCdnConfigured = false,
            playbackVerified = false,
            liveVerified = false,
            currentPipelineStageIndex = 5,
            currentPipelineStageLabel = "5. HLS/DASH Transcoding",
            targetTerritoriesCsv = "IN, US, UK, CA, ME, SEA",
            recommendedReleaseDateIst = "2027-02-01 19:00 IST (Proposed)",
            promoKitGeneratedCount = 0,
            promoKitSummary = "Pending One-Click Premiere & Promotion execution.",
            ownerRightsApproved = false,
            honestStatus = "CONFIGURATION_REQUIRED",
            updatedAt = now - 1000
        )
    )

    private fun seed10GlobalTerritories(now: Long) = listOf(
        Phase49TerritoryReleaseEntity("ter49_01_in", "IN", "India (Home Premiere Market)", "Asia/Kolkata", "hi,or,ta,te,bn,mr", "en,hi,or,ta,te", "hi,or,ta,te,bn", "U/A 13+", "RIGHTS_VERIFIED_OWNER", true, true, "20:00 IST", "INR", 199.0, 99.0, "IMPLEMENTED", now),
        Phase49TerritoryReleaseEntity("ter49_02_us", "US", "United States", "America/New_York", "en,hi,es", "en,es,hi", "en,es", "PG-13", "ORIGINAL_RIGHTS_DRAFT", false, false, "20:00 EST", "USD", 7.99, 3.99, "OWNER_APPROVAL_REQUIRED", now),
        Phase49TerritoryReleaseEntity("ter49_03_uk", "UK", "United Kingdom", "Europe/London", "en,hi", "en,hi", "en", "12A", "ORIGINAL_RIGHTS_DRAFT", false, false, "20:00 GMT", "GBP", 6.99, 3.49, "OWNER_APPROVAL_REQUIRED", now),
        Phase49TerritoryReleaseEntity("ter49_04_ca", "CA", "Canada", "America/Toronto", "en,fr,hi,pa", "en,fr,hi", "en,fr", "PG", "ORIGINAL_RIGHTS_DRAFT", false, false, "20:00 EST", "CAD", 9.99, 4.99, "OWNER_APPROVAL_REQUIRED", now),
        Phase49TerritoryReleaseEntity("ter49_05_au", "AU", "Australia", "Australia/Sydney", "en,hi", "en,hi", "en", "M", "ORIGINAL_RIGHTS_DRAFT", false, false, "20:00 AEDT", "AUD", 9.99, 4.99, "OWNER_APPROVAL_REQUIRED", now),
        Phase49TerritoryReleaseEntity("ter49_06_eu", "EU", "European Union", "Europe/Berlin", "en,de,fr,es,it", "en,de,fr,es,it", "de,fr,es", "12+", "EXTERNAL_LICENSE_REQUIRED", false, false, "20:00 CET", "EUR", 7.99, 3.99, "CONFIGURATION_REQUIRED", now),
        Phase49TerritoryReleaseEntity("ter49_07_me", "ME", "Middle East & GCC", "Asia/Dubai", "ar,en,hi", "ar,en,hi", "ar,en", "PG-15", "EXTERNAL_LICENSE_REQUIRED", false, false, "21:00 GST", "AED", 24.0, 12.0, "CONFIGURATION_REQUIRED", now),
        Phase49TerritoryReleaseEntity("ter49_08_sea", "SEA", "Southeast Asia", "Asia/Singapore", "en,id,ms,th,hi", "en,id,ms,th", "id,th", "PG-13", "ORIGINAL_RIGHTS_DRAFT", false, false, "20:00 SGT", "SGD", 6.99, 2.99, "OWNER_APPROVAL_REQUIRED", now),
        Phase49TerritoryReleaseEntity("ter49_09_af", "AF", "Africa", "Africa/Johannesburg", "en,fr,sw", "en,fr,sw", "en,fr", "13+", "ORIGINAL_RIGHTS_DRAFT", false, false, "20:00 SAST", "USD", 3.99, 1.99, "OWNER_APPROVAL_REQUIRED", now),
        Phase49TerritoryReleaseEntity("ter49_10_gl", "GL", "Other Supported Territories", "UTC", "en,es,pt,ja,ko", "en,es,pt,ja,ko", "en,es", "13+", "RESTRICTED", false, false, "20:00 UTC", "USD", 5.99, 2.99, "OWNER_APPROVAL_REQUIRED", now)
    )

    private fun seedBigScreenAndInfraMatrix(now: Long) = listOf(
        Phase49BigScreenInfraEntity("inf49_01_atv", "BIG_SCREEN_APP", "Android TV / Google TV Experience", true, true, true, "IMPLEMENTED", "In-app Big-Screen TV Preview Mode with D-Pad focus & 4K metadata ready; standalone Play Store TV bundle requires TV release signing.", "Within zero-cost Android toolchain", now),
        Phase49BigScreenInfraEntity("inf49_02_smarttv", "BIG_SCREEN_APP", "Smart TV Apps (Samsung Tizen / LG webOS)", true, true, true, "CONFIGURATION_REQUIRED", "Requires separate Tizen/webOS web-app packaging & manufacturer store approval.", "Requires Owner budget approval", now),
        Phase49BigScreenInfraEntity("inf49_03_firetv", "BIG_SCREEN_APP", "Amazon Fire TV & Streaming Devices", true, true, true, "CONFIGURATION_REQUIRED", "Requires Amazon Appstore submission & Fire TV hardware testing.", "Requires Owner approval", now),
        Phase49BigScreenInfraEntity("inf49_04_webtv", "BIG_SCREEN_APP", "Web Big-Screen OTT Player", true, true, true, "CONFIGURATION_REQUIRED", "Requires hosted web domain + HLS.js / Shaka Player deployment.", "Requires web hosting approval", now),
        Phase49BigScreenInfraEntity("inf49_05_storage", "STREAMING_INFRA", "Encrypted Cloud Video Object Storage", true, false, false, "CONFIGURATION_REQUIRED", "Connect GCS / AWS S3 / Cloudflare R2 for master cinema files.", "Zero-Cost First: startup credits preferred", now),
        Phase49BigScreenInfraEntity("inf49_06_transcode", "STREAMING_INFRA", "Cloud Transcoding & HLS/DASH Packaging", true, false, true, "CONFIGURATION_REQUIRED", "Requires cloud transcoder (e.g., MediaConvert / Transcoder API) for ABR 4K/1080p/720p ladders.", "Strictly within Owner budget", now),
        Phase49BigScreenInfraEntity("inf49_07_cdn", "STREAMING_INFRA", "Global Multi-Region Video CDN & Traffic Mgmt", true, false, false, "CONFIGURATION_REQUIRED", "Requires Cloud CDN / CloudFront / Cloudflare Stream provisioning.", "Bandwidth cap enforced by Owner", now),
        Phase49BigScreenInfraEntity("inf49_08_drm", "SECURITY_DRM", "Widevine / FairPlay DRM & Geo-Restrictions", true, false, false, "CONFIGURATION_REQUIRED", "Requires licensed DRM key server & cloud token signer for live commercial films.", "Contract requires Owner approval", now),
        Phase49BigScreenInfraEntity("inf49_09_dr", "SECURITY_DRM", "Streaming Analytics, Backup & Disaster Recovery", false, false, false, "IMPLEMENTED", "Local Room + Firestore zero-trust sync active; multi-region video backup requires cloud bucket.", "Zero-cost local active", now)
    )

    private fun seed8PremiereEventTypes(now: Long) = listOf(
        Phase49PremiereEventEntity("evt49_01_world", "prem49_surya_putra", "WORLD_PREMIERE", "Surya Putra — Global World Premiere", "Worldwide (Rights-Verified Only)", "UTC", "2027-01-26 14:30 UTC (Proposed)", false, "CONFIGURATION_REQUIRED", "Scheduled only; live stream requires CDN & verified master.", now),
        Phase49PremiereEventEntity("evt49_02_india", "prem49_surya_putra", "INDIA_PREMIERE", "India Grand Digital Premiere", "India (IN)", "Asia/Kolkata", "2027-01-26 20:00 IST (Proposed)", false, "CONFIGURATION_REQUIRED", "Primary Hindi/Odia/Tamil/Telugu launch window.", now),
        Phase49PremiereEventEntity("evt49_03_regional", "prem49_surya_putra", "REGIONAL_PREMIERE", "Odisha & South India Regional Premiere", "IN Regional", "Asia/Kolkata", "2027-01-26 19:30 IST (Proposed)", false, "CONFIGURATION_REQUIRED", "Multilingual subtitle & dubbing showcase.", now),
        Phase49PremiereEventEntity("evt49_04_digital", "prem49_surya_putra", "DIGITAL_PREMIERE", "PaAbXstreem Official OTT Premiere", "PaAbXstreem App", "Asia/Kolkata", "2027-01-26 20:00 IST (Proposed)", false, "OWNER_APPROVAL_REQUIRED", "Awaiting Owner final release sign-off & HLS manifest.", now),
        Phase49PremiereEventEntity("evt49_05_special", "prem49_surya_putra", "SPECIAL_AUDIENCE", "Founders & Critics Special Preview", "Invite-Only", "Asia/Kolkata", "2027-01-24 19:00 IST (Proposed)", false, "CONFIGURATION_REQUIRED", "Private preview link gated by auth.", now),
        Phase49PremiereEventEntity("evt49_06_trailer", "prem49_surya_putra", "TRAILER_LAUNCH", "Official 4K Trailer Launch Event", "Global", "Asia/Kolkata", "2027-01-10 18:00 IST (Proposed)", false, "CONFIGURATION_REQUIRED", "Requires connected YouTube/Instagram official channels.", now),
        Phase49PremiereEventEntity("evt49_07_countdown", "prem49_surya_putra", "COUNTDOWN_EVENT", "7-Day Global Premiere Countdown", "Global", "Asia/Kolkata", "2027-01-19 to 2027-01-26 IST", false, "IMPLEMENTED", "Local countdown campaign blueprint prepared.", now),
        Phase49PremiereEventEntity("evt49_08_notify", "prem49_surya_putra", "PREMIERE_NOTIFICATION", "Opt-In Premiere Reminder Alerts", "Opt-In Watchlist Users", "Asia/Kolkata", "T-24h & T-15m IST", false, "CONFIGURATION_REQUIRED", "Requires FCM server configuration & user notification consent.", now)
    )

    private fun seed10MarketingChannels(now: Long) = listOf(
        Phase49MarketingCampaignEntity("mkt49_01_yt", "prem49_surya_putra", "YOUTUBE", "YouTube Official Channel", "Teaser, Trailer, Character Intro, BTS, Shorts", "Asia/Kolkata", "Daily 18:00 IST", false, 0.0, false, false, true, "CONFIGURATION_REQUIRED", "Connect authorized YouTube Data API OAuth before publishing.", now),
        Phase49MarketingCampaignEntity("mkt49_02_ig", "prem49_surya_putra", "INSTAGRAM", "Instagram Reels & Posters", "Official Poster, Short Clips, Countdown, Stories", "Asia/Kolkata", "Daily 19:30 IST", false, 0.0, false, false, true, "CONFIGURATION_REQUIRED", "Connect authorized Meta Graph API account before publishing.", now),
        Phase49MarketingCampaignEntity("mkt49_03_fb", "prem49_surya_putra", "FACEBOOK", "Facebook Cinema Community", "Trailer, Premiere Announcement, Engagement Posts", "Asia/Kolkata", "Alt Days 20:00 IST", false, 0.0, false, false, true, "CONFIGURATION_REQUIRED", "Connect authorized Meta Page OAuth before publishing.", now),
        Phase49MarketingCampaignEntity("mkt49_04_tt", "prem49_surya_putra", "TIKTOK", "TikTok International (Supported Regions Only)", "Short Vertical Clips, Character Intros", "America/New_York", "US/UK/EU 19:00 Local", false, 0.0, false, false, true, "CONFIGURATION_REQUIRED", "Strictly excluded in restricted jurisdictions; authorized API required.", now),
        Phase49MarketingCampaignEntity("mkt49_05_gads", "prem49_surya_putra", "GOOGLE_ADS", "Google Ads (Paid Premiere Reach)", "Trailer Ads, Discovery Posters", "Asia/Kolkata", "Launch Week", true, 15000.0, false, false, true, "OWNER_APPROVAL_REQUIRED", "PAID AD: Locked until Bikash Kumar Naik approves budget & connects Google Ads.", now),
        Phase49MarketingCampaignEntity("mkt49_06_seo", "prem49_surya_putra", "SEO", "Search Engine Promotion & Schema Markup", "Movie Metadata, Cast Pages, Premiere FAQs", "Asia/Kolkata", "Pre-Launch T-30d", false, 0.0, false, false, true, "IMPLEMENTED", "Structured movie schema & SEO copy drafted locally.", now),
        Phase49MarketingCampaignEntity("mkt49_07_web", "prem49_surya_putra", "OFFICIAL_WEBSITE", "Official BIKASH AI STUDIO & PaAbXstreem Website", "Premiere Landing Page, Countdown, Press Kit", "Asia/Kolkata", "Pre-Launch T-21d", false, 0.0, false, false, true, "CONFIGURATION_REQUIRED", "Requires live hosted official domain deployment.", now),
        Phase49MarketingCampaignEntity("mkt49_08_email", "prem49_surya_putra", "EMAIL", "Opt-In Email Premiere Campaigns", "Premiere Announcement, Watchlist Reminder", "Asia/Kolkata", "T-7d & Launch Day", false, 0.0, false, false, true, "CONFIGURATION_REQUIRED", "Requires verified SPF/DKIM email sender & consented subscriber list.", now),
        Phase49MarketingCampaignEntity("mkt49_09_creator", "prem49_surya_putra", "CREATOR_COLLAB", "Creator & Film Critic Collaborations", "Reaction Briefs, BTS Exclusives, Press Kit", "Asia/Kolkata", "T-14d IST", true, 5000.0, false, false, true, "OWNER_APPROVAL_REQUIRED", "Paid creator partnerships require explicit Owner budget & agreement approval.", now),
        Phase49MarketingCampaignEntity("mkt49_10_intl", "prem49_surya_putra", "INTERNATIONAL_DEV", "International Diaspora & Film Festival Dev", "Subtitled Trailers, Press Notes, Festival Decks", "UTC", "T-45d Global", false, 0.0, false, false, true, "IMPLEMENTED", "Multilingual global audience outreach blueprints prepared.", now)
    )

    private fun seedHonestAudienceIntel(now: Long) = listOf(
        Phase49AudienceIntelEntity("int49_01_in", "IN", "Hindi, Odia, Tamil, Telugu, Bengali", "Mythological Sci-Fi, Family Serials, Thriller", "NO_LIVE_TELEMETRY_YET", 0L, null, null, "Lead with India (Asia/Kolkata 20:00 IST) premiere + multilingual subtitles; no fabricated viewer counts or popularity guarantees.", now),
        Phase49AudienceIntelEntity("int49_02_us_uk", "US/UK/CA", "English, Hindi Diaspora, Spanish", "Sci-Fi Epics, 10-Min Micro-Dramas", "NO_LIVE_TELEMETRY_YET", 0L, null, null, "Verify international territory rights & English dubbing before launch; evaluate real trailer CTR once YouTube OAuth connects.", now),
        Phase49AudienceIntelEntity("int49_03_me_sea", "ME/SEA", "Arabic, English, Hindi, Indonesian", "Action, Family Drama, Fantasy", "NO_LIVE_TELEMETRY_YET", 0L, null, null, "Prepare Arabic & Bahasa subtitles and obtain regional age classifications prior to territory activation.", now)
    )

    private fun seed6PartnerTracks(now: Long) = listOf(
        Phase49DistributionPartnerEntity("prt49_01_ott", "OTT_DISTRIBUTION", "Global OTT Aggregators & Distribution Houses", OFFICIAL_EMAIL, false, "Prepare non-exclusive PaAbXstreem original catalog licensing deck.", "RESEARCHED", false, now),
        Phase49DistributionPartnerEntity("prt49_02_tv", "SMART_TV_ECOSYSTEM", "Smart TV Ecosystems (Android TV / Google TV / Tizen / webOS / Fire TV)", OFFICIAL_EMAIL, false, "Prepare PaAbXstreem Big-Screen app partnership & featured placement proposal.", "RESEARCHED", false, now),
        Phase49DistributionPartnerEntity("prt49_03_film", "FILM_DISTRIBUTOR", "Regional & International Film Distributors", OFFICIAL_EMAIL, false, "Prepare theatrical/digital windowing inquiry for original AI cinema.", "RESEARCHED", false, now),
        Phase49DistributionPartnerEntity("prt49_04_ad", "AD_NETWORK", "Authorized CTV & OTT Advertising Networks", OFFICIAL_EMAIL, false, "Prepare AVOD / Connected TV ad-demand mediation onboarding inquiry.", "RESEARCHED", false, now),
        Phase49DistributionPartnerEntity("prt49_05_lic", "CONTENT_LICENSING", "Music, Dubbing & Localization Licensing Partners", OFFICIAL_EMAIL, false, "Ensure 100% cleared music, voice & subtitle rights for worldwide territories.", "RESEARCHED", false, now),
        Phase49DistributionPartnerEntity("prt49_06_intl", "INTERNATIONAL_ENTERTAINMENT", "International Entertainment & Co-Production Studios", OFFICIAL_EMAIL, false, "Explore lawful global co-distribution via partnership.bikashaistudio@gmail.com.", "RESEARCHED", false, now)
    )

    companion object {
        const val PRIMARY_CONFIG_ID = "global_premiere_49_primary"
        const val DEFAULT_TIMEZONE_IST = "Asia/Kolkata"
        const val OFFICIAL_EMAIL = "partnership.bikashaistudio@gmail.com"
    }
}
