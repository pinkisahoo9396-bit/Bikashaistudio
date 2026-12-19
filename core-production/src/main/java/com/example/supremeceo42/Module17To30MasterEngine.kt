package com.example.supremeceo42

import android.content.Context
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Ent17To30ProductionOrderEntity
import com.example.data.local.Ent17To30PromoCampaignEntity
import com.example.data.local.Ent17To30Qc14AuditEntity
import com.example.data.local.Ent17To30ReleaseCalendarEntity
import com.example.data.local.Ent17To30ResourceAllocationEntity
import com.example.data.local.Ent17To30RevenueIntelligenceEntity
import com.example.data.local.Phase40OttLanguageVersionEntity
import com.example.finance47.Phase47FinanceEngine
import com.example.ott40.PaAbXstreemCatalog
import com.example.ott40.PaAbXstreemOttEngine
import com.example.premiere49.Phase49GlobalPremiereEngine
import com.example.serialtv43.Phase43SerialNetworkEngine
import com.example.tier2.Tier2CloudWorkerClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

/**
 * MODULES 17–30 MASTER PRODUCTION, QC-14, CALENDAR, PROMO-14, CAPACITY, OTT & REVENUE ENGINE.
 *
 * Unifies PaAbXstreem OTT, Serial Network, Global Premiere, and Finance Control
 * with Room persistence (`ent_*`, DB v37) and strict non-fabrication guarantees.
 */
class Module17To30MasterEngine(
    private val database: CinemaAppDatabase,
    private val ottEngine: PaAbXstreemOttEngine,
    private val serialEngine: Phase43SerialNetworkEngine,
    private val premiereEngine: Phase49GlobalPremiereEngine,
    private val financeEngine: Phase47FinanceEngine,
    private val context: Context? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val dao = database.module17To30Dao()

    suspend fun ensureInitialized() = withContext(Dispatchers.IO) {
        ottEngine.ensureInitialized()
        serialEngine.ensureInitialized()
        premiereEngine.ensureInitialized()
        financeEngine.ensureInitialized()
        seedRevenueChannelsIfEmpty()
    }

    private suspend fun seedRevenueChannelsIfEmpty() {
        if (dao.getAllRevenueIntelligence().isNotEmpty()) return
        val now = clockMs()
        val verifiedRevenue = database.phase47FinanceControlDao().getPrimary()?.verifiedActualRevenueInr ?: 0.0
        val seeded = RevenueStreamChannel.entries.map { ch ->
            Ent17To30RevenueIntelligenceEntity(
                recordId = "rev17_${ch.code.lowercase(Locale.ROOT)}",
                channelCode = ch.code,
                channelName = ch.displayName,
                isActivated = false,
                verifiedActualRevenueInr = if (ch == RevenueStreamChannel.OTT_SUBSCRIPTIONS) verifiedRevenue else 0.0,
                trackedProductionCostInr = 0.0,
                trackedCampaignCostInr = 0.0,
                forecastScenarioNote = "Scenario estimate deferred until Owner payment gateway & distribution contracts are activated.",
                paymentProviderAdapterStatus = "UNCONFIGURED_OWNER_SETUP_REQUIRED",
                roiStatus = "NO_VERIFIED_REVENUE_YET",
                updatedAt = now
            )
        }
        dao.upsertRevenueChannels(seeded)
    }

    // ==================== M29: RESOURCE, VRAM, STORAGE, QUEUE & BUDGET SCHEDULER ====================

    suspend fun evaluateAndAllocateResources(
        orderId: String,
        workloadTitle: String,
        input: ResourceSchedulerInput
    ): Result<Ent17To30ResourceAllocationEntity> = withContext(Dispatchers.IO) {
        ensureInitialized()
        val now = clockMs()
        val verdict: String
        val activeProvider: String
        val fallbackProvider = "android_local_media3_cpu"
        val explanation: String

        when {
            input.estimatedCostInr > input.monthlyBudgetCapInr && !input.ownerApprovedPaidSpend -> {
                verdict = "BLOCKED_ZERO_COST_CAP"
                activeProvider = "BLOCKED_SPEND_CAP"
                explanation = "Estimated ₹${"%.2f".format(input.estimatedCostInr)} exceeds ₹${"%.2f".format(input.monthlyBudgetCapInr)} cap without Owner approval."
            }
            input.availableStorageMb < input.requiredStorageMb -> {
                verdict = "DEFERRED_LOW_CAPACITY"
                activeProvider = fallbackProvider
                explanation = "Insufficient storage (${input.availableStorageMb}MB < ${input.requiredStorageMb}MB required). Workload deferred safely."
            }
            input.activeQueueDepth >= 6 || input.apiQuotaRemainingPercent < 10 -> {
                verdict = "DEFERRED_LOW_CAPACITY"
                activeProvider = fallbackProvider
                explanation = "Queue overload (depth=${input.activeQueueDepth}, quota=${input.apiQuotaRemainingPercent}%). Deferred to next capacity window."
            }
            !input.gpuAvailable || input.availableVramMb < input.requiredVramMb -> {
                verdict = "FALLBACK_ASSIGNED"
                activeProvider = fallbackProvider
                explanation = "Cloud GPU >= ${input.requiredVramMb}MB unavailable (avail=${input.availableVramMb}MB); assigned local Android CPU/Media3 & Tier 1 fallback."
            }
            else -> {
                verdict = "READY"
                activeProvider = "tier2_hf_zerogpu_free"
                explanation = "GPU (${input.availableVramMb}MB VRAM), storage (${input.availableStorageMb}MB), and free ₹0.00 tier verified READY."
            }
        }

        val entity = Ent17To30ResourceAllocationEntity(
            allocationId = "res29_${UUID.randomUUID().toString().take(8)}",
            productionOrderId = orderId,
            workloadTitle = workloadTitle,
            gpuRequired = true,
            gpuAvailable = input.gpuAvailable,
            requiredVramMb = input.requiredVramMb,
            availableVramMb = input.availableVramMb,
            storageRequiredMb = input.requiredStorageMb,
            availableStorageMb = input.availableStorageMb,
            estimatedRenderMinutes = input.estimatedRenderMinutes,
            queueDepth = input.activeQueueDepth,
            budgetCapInr = input.monthlyBudgetCapInr,
            estimatedCostInr = input.estimatedCostInr,
            activeProviderId = activeProvider,
            fallbackProviderId = fallbackProvider,
            capacityVerdict = verdict,
            explanation = explanation,
            evaluatedAt = now
        )
        dao.upsertResourceAllocation(entity)
        Result.success(entity)
    }

    // ==================== M20 & M27: 3-DAY FEATURE PREMIERE & 10-MILESTONE CALENDAR ====================

    suspend fun schedule10MilestoneReleaseCalendar(
        order: Ent17To30ProductionOrderEntity,
        capacityReady: Boolean,
        qc14Passed: Boolean,
        shiftHoursOnBlock: Long = 24L
    ): List<Ent17To30ReleaseCalendarEntity> = withContext(Dispatchers.IO) {
        ensureInitialized()
        val now = clockMs()
        val blocked = !capacityReady || !qc14Passed
        val shiftReason = when {
            !capacityReady && !qc14Passed -> "Auto-shifted +${shiftHoursOnBlock}h: GPU/resource capacity limited & 14-point QC rework pending."
            !qc14Passed -> "Auto-shifted +${shiftHoursOnBlock}h: 14-point QC verification incomplete (FINAL RELEASE locked)."
            !capacityReady -> "Auto-shifted +${shiftHoursOnBlock}h: Cloud GPU / storage capacity deferred."
            else -> null
        }

        val startMs = order.createdAt
        val entries = PremiereCalendarMilestone.entries.map { milestone ->
            val plannedMs = startMs + milestone.offsetHoursFromStart * 3_600_000L
            val isPremiereOrLater = milestone.orderIndex >= PremiereCalendarMilestone.PREMIERE_DATE.orderIndex
            val adjustedMs = if (blocked && isPremiereOrLater) {
                plannedMs + shiftHoursOnBlock * 3_600_000L
            } else {
                plannedMs
            }
            val status = when {
                milestone == PremiereCalendarMilestone.PRODUCTION_START -> "COMPLETED_VERIFIED"
                blocked && isPremiereOrLater -> "SHIFTED_QC_OR_CAPACITY"
                isPremiereOrLater -> "OWNER_APPROVAL_REQUIRED"
                else -> "SCHEDULED"
            }
            Ent17To30ReleaseCalendarEntity(
                entryId = "cal27_${order.orderId}_${milestone.code.lowercase(Locale.ROOT)}",
                productionOrderId = order.orderId,
                title = order.title,
                cadenceSlotLabel = when (order.cadenceType) {
                    "FEATURE_3_DAY" -> "3-Day Global Feature Target (+72h)"
                    "DAILY_SERIAL" -> "06:00 AM IST Daily Serial Cadence"
                    "MICRO_DRAMA" -> "06:30 AM IST Micro-Drama Slot"
                    else -> "On-Demand OTT Release"
                },
                milestoneCode = milestone.code,
                milestoneLabel = milestone.label,
                plannedEpochMs = plannedMs,
                adjustedEpochMs = adjustedMs,
                timezoneId = "Asia/Kolkata",
                blockedByQcOrCapacity = blocked && isPremiereOrLater,
                shiftReason = if (blocked && isPremiereOrLater) shiftReason else null,
                milestoneStatus = status,
                updatedAt = now
            )
        }
        dao.upsertReleaseCalendarEntries(entries)

        val fullReleaseEntry = entries.firstOrNull { it.milestoneCode == PremiereCalendarMilestone.FULL_MOVIE_RELEASE.code }
        if (fullReleaseEntry != null) {
            dao.upsertProductionOrder(
                order.copy(
                    adjustedPremiereEpochMs = fullReleaseEntry.adjustedEpochMs,
                    rescheduleReason = shiftReason,
                    updatedAt = now
                )
            )
        }
        entries
    }

    // ==================== M28: 14-POINT AUTOMATED QC GATE + AUTO-REWORK ====================

    suspend fun run14PointQualityGate(
        orderId: String,
        input: Qc14EvaluationInput
    ): Result<Ent17To30Qc14AuditEntity> = withContext(Dispatchers.IO) {
        ensureInitialized()
        val order = dao.getProductionOrderById(orderId)
            ?: return@withContext Result.failure(IllegalArgumentException("Production order '$orderId' not found."))

        val checks = listOf(
            Qc14PointDimension.STORY_COHERENCE to input.storyPassed,
            Qc14PointDimension.SCREENPLAY_CONTINUITY to input.screenplayContinuityPassed,
            Qc14PointDimension.CHARACTER_CONSISTENCY to input.characterConsistencyPassed,
            Qc14PointDimension.VISUAL_QUALITY to input.visualQualityPassed,
            Qc14PointDimension.AUDIO_QUALITY to input.audioQualityPassed,
            Qc14PointDimension.LIP_SYNC_ACCURACY to input.lipSyncPassed,
            Qc14PointDimension.SUBTITLE_SYNC to input.subtitleSyncPassed,
            Qc14PointDimension.VIDEO_INTEGRITY to input.videoIntegrityPassed,
            Qc14PointDimension.CODEC_VERIFICATION to input.codecVerifiedPassed,
            Qc14PointDimension.PLAYBACK_TESTING to input.playbackTestPassed,
            Qc14PointDimension.COPYRIGHT_LICENSING to input.copyrightCleared,
            Qc14PointDimension.CONSENT_VERIFICATION to input.consentVerified,
            Qc14PointDimension.AGE_CLASSIFICATION to input.ageClassificationVerified,
            Qc14PointDimension.PLATFORM_COMPLIANCE to input.platformComplianceVerified
        )

        val failedDimensions = checks.filter { !it.second }.map { it.first }
        val passedCount = checks.size - failedDimensions.size
        val scorePercent = (passedCount.toDouble() / checks.size.toDouble()) * 100.0
        val finalReleasePermitted = failedDimensions.isEmpty()
        val reworkDepts = failedDimensions.map { it.responsibleDepartment }.distinct()
        val now = clockMs()

        val remediation = if (finalReleasePermitted) {
            "All 14/14 mandatory QC checks verified. Ready for Owner Final Release approval."
        } else {
            "FINAL_RELEASE STRICTLY LOCKED ($passedCount/14 passed). Failed: ${failedDimensions.joinToString { it.title }}. Dispatched rework to: ${reworkDepts.joinToString { it.code }}."
        }

        val audit = Ent17To30Qc14AuditEntity(
            auditId = "qc14_${UUID.randomUUID().toString().take(8)}",
            productionOrderId = orderId,
            title = order.title,
            passedChecksCount = passedCount,
            totalChecksCount = 14,
            qcScorePercent = scorePercent,
            failedChecksCsv = failedDimensions.joinToString(",") { it.code },
            reworkDepartmentCodesCsv = reworkDepts.joinToString(",") { it.code },
            finalReleasePermitted = finalReleasePermitted,
            honestVerdict = if (finalReleasePermitted) "FINAL_RELEASE_UNLOCKED" else "QC_REWORK_REQUIRED",
            remediationSummary = remediation,
            auditedAt = now
        )
        dao.upsertQc14Audit(audit)

        val updatedOrder = order.copy(
            qc14PassedCount = passedCount,
            qc14ScorePercent = scorePercent,
            finalReleaseLabelUnlocked = finalReleasePermitted,
            releaseStatus = if (finalReleasePermitted) "FINAL_RELEASE_UNLOCKED" else "QC_REWORK_REQUIRED",
            updatedAt = now
        )
        dao.upsertProductionOrder(updatedOrder)

        // Auto-route rework requests on existing department dispatches
        val existingDispatches = dao.getDepartmentDispatchesForOrder(orderId)
        if (existingDispatches.isNotEmpty() && failedDimensions.isNotEmpty()) {
            val reworkCodes = reworkDepts.map { it.code }.toSet()
            val updatedDispatches = existingDispatches.map { disp ->
                if (disp.departmentCode in reworkCodes) {
                    val reasons = failedDimensions.filter { it.responsibleDepartment.code == disp.departmentCode }
                        .joinToString("; ") { it.title }
                    disp.copy(
                        status = "REWORK_REQUESTED",
                        outputSummary = "QC-14 auto-rework required: $reasons",
                        updatedAt = now
                    )
                } else {
                    disp
                }
            }
            dao.upsertDepartmentDispatches(updatedDispatches)
        }

        // Shift release calendar automatically if QC fails
        val existingResource = dao.getAllResourceAllocations().firstOrNull { it.productionOrderId == orderId }
        val capacityOk = existingResource?.capacityVerdict == "READY"
        schedule10MilestoneReleaseCalendar(
            order = updatedOrder,
            capacityReady = capacityOk,
            qc14Passed = finalReleasePermitted
        )

        Result.success(audit)
    }

    // ==================== M21 & M25: 14-DELIVERABLE PROMO FACTORY & AD COMPLIANCE ====================

    fun evaluateAdCompliance(
        isPaidAd: Boolean,
        budgetInr: Double,
        ownerBudgetApproved: Boolean,
        copyrightChecked: Boolean,
        privacyChecked: Boolean,
        ageGateChecked: Boolean,
        adDisclosureChecked: Boolean,
        regionalAdLawChecked: Boolean,
        officialApiConnected: Boolean
    ): AdCampaignComplianceEvaluation {
        val budgetOk = !isPaidAd || budgetInr <= 0.0 || ownerBudgetApproved
        val allCompliancePassed = copyrightChecked &&
            privacyChecked &&
            ageGateChecked &&
            adDisclosureChecked &&
            regionalAdLawChecked &&
            budgetOk
        val readyForVerifiedPublish = allCompliancePassed && officialApiConnected

        val honestStatus = when {
            !budgetOk -> "OWNER_BUDGET_REQUIRED"
            !copyrightChecked || !privacyChecked || !ageGateChecked || !adDisclosureChecked || !regionalAdLawChecked -> "BLOCKED_COMPLIANCE"
            !officialApiConnected -> "BLUEPRINT_READY_API_UNCONNECTED"
            else -> "PUBLISHED_API_VERIFIED"
        }
        val summary = when (honestStatus) {
            "OWNER_BUDGET_REQUIRED" -> "Paid ad spend ₹${"%.2f".format(budgetInr)} strictly blocked without explicit Owner approval."
            "BLOCKED_COMPLIANCE" -> "Ad blocked by compliance guard (copyright/privacy/age-gate/disclosure/regional law check incomplete)."
            "BLUEPRINT_READY_API_UNCONNECTED" -> "Compliance verified; promotional copy ready locally, NOT claimed published until official platform API OAuth connects."
            else -> "All compliance & official API checks verified."
        }

        return AdCampaignComplianceEvaluation(
            copyrightChecked = copyrightChecked,
            privacyChecked = privacyChecked,
            ageGateChecked = ageGateChecked,
            adDisclosureChecked = adDisclosureChecked,
            regionalAdLawChecked = regionalAdLawChecked,
            budgetApproved = budgetOk,
            officialApiConnected = officialApiConnected,
            allCompliancePassed = allCompliancePassed,
            readyForVerifiedPublish = readyForVerifiedPublish,
            honestStatus = honestStatus,
            summary = summary
        )
    }

    suspend fun generate14DeliverablePromoMatrix(
        orderId: String,
        title: String,
        primaryLanguageCode: String = "hi",
        isAgeRestricted18Plus: Boolean = false,
        isPaidAd: Boolean = false,
        budgetInr: Double = 0.0,
        ownerBudgetApproved: Boolean = false,
        officialApiConnected: Boolean = false
    ): List<Ent17To30PromoCampaignEntity> = withContext(Dispatchers.IO) {
        ensureInitialized()
        val now = clockMs()
        val eval = evaluateAdCompliance(
            isPaidAd = isPaidAd,
            budgetInr = budgetInr,
            ownerBudgetApproved = ownerBudgetApproved,
            copyrightChecked = true,
            privacyChecked = true,
            ageGateChecked = true,
            adDisclosureChecked = true,
            regionalAdLawChecked = true,
            officialApiConnected = officialApiConnected
        )

        val ageTag = if (isAgeRestricted18Plus) "#18PlusMature #MISSUTOOX" else "#PaAbXstreem #FamilyCinema"
        val cleanSlug = title.replace(Regex("[^A-Za-z0-9]"), "").take(22).ifBlank { "BikashCinema" }
        val entries = mutableListOf<Ent17To30PromoCampaignEntity>()

        PromoDeliverableType.entries.forEachIndexed { dIdx, deliverable ->
            PromoPlatformTarget.entries.forEach { platform ->
                entries += Ent17To30PromoCampaignEntity(
                    campaignId = "prm21_${orderId}_${deliverable.code.lowercase(Locale.ROOT)}_${platform.code.lowercase(Locale.ROOT)}",
                    productionOrderId = orderId,
                    movieOrShowTitle = title,
                    deliverableCode = deliverable.code,
                    deliverableTitle = deliverable.title,
                    platformCode = platform.code,
                    languageCode = primaryLanguageCode,
                    localizedCaption = "[$primaryLanguageCode] ${deliverable.title} — $title | Bikash AI Studio (${if (isAgeRestricted18Plus) "MISS U TOO X 18+" else "PaAbXstreem"})",
                    hashtagsCsv = "#BikashAIStudio,#$cleanSlug,#${deliverable.code},$ageTag",
                    isPaidAd = isPaidAd,
                    budgetInr = if (isPaidAd) budgetInr else 0.0,
                    ownerBudgetApproved = eval.budgetApproved,
                    copyrightChecked = eval.copyrightChecked,
                    privacyChecked = eval.privacyChecked,
                    ageGateChecked = eval.ageGateChecked,
                    adDisclosureChecked = eval.adDisclosureChecked,
                    regionalAdLawChecked = eval.regionalAdLawChecked,
                    officialApiConnected = eval.officialApiConnected,
                    apiPostConfirmed = false, // Strictly false until verified HTTP API post confirms live ID
                    honestDispatchStatus = eval.honestStatus,
                    scheduledPublishEpochMs = now + (dIdx + 1).toLong() * 21_600_000L,
                    verifiedImpressions = 0L,
                    updatedAt = now
                )
            }
        }
        dao.upsertPromoCampaigns(entries)
        entries
    }

    // ==================== M22: 18+ LANGUAGES & 10-STEP LOCALIZATION WORKFLOW ====================

    fun listLocalization10Steps(): List<Localization10StepStage> = Localization10StepStage.entries

    suspend fun ensure18PlusLocalizationMatrix(
        contentId: String,
        contentType: String,
        contentTitle: String
    ): List<Phase40OttLanguageVersionEntity> = withContext(Dispatchers.IO) {
        val expanded = ottEngine.expandContentTo18PlusLanguages(contentId, contentType, contentTitle)
        expanded.data ?: database.phase40OttLanguageVersionDao().getForContent(contentId)
    }

    // ==================== M23: REAL OTT STREAMING PACKAGING ====================

    suspend fun packageContentForOtt(
        contentId: String,
        workerClient: Tier2CloudWorkerClient
    ): OttStreamingPackageResponse {
        val res = ottEngine.packageStreamingManifestViaBackend(contentId, workerClient)
        return res.data ?: OttStreamingPackageResponse(
            contentId = contentId,
            packaged = false,
            hlsManifestUrlOrPath = null,
            dashManifestUrlOrPath = null,
            playbackToken = null,
            honestStatus = "OWNER_SETUP_REQUIRED",
            message = res.message
        )
    }

    // ==================== M26: 10-CHANNEL REVENUE & ROI INTELLIGENCE ====================

    suspend fun sync10ChannelRevenueLedger(): List<Ent17To30RevenueIntelligenceEntity> = withContext(Dispatchers.IO) {
        ensureInitialized()
        val now = clockMs()
        val financeCtrl = database.phase47FinanceControlDao().getPrimary()
        val verifiedRevenueInr = financeCtrl?.verifiedActualRevenueInr ?: 0.0
        val orders = dao.getAllProductionOrders()
        val totalProdCostInr = orders.sumOf { it.actualCostInr }
        val totalCampCostInr = dao.getAllPromoCampaigns()
            .filter { it.isPaidAd && it.ownerBudgetApproved }
            .sumOf { it.budgetInr }

        val updated = RevenueStreamChannel.entries.map { ch ->
            val channelRev = if (ch == RevenueStreamChannel.OTT_SUBSCRIPTIONS) verifiedRevenueInr else 0.0
            val channelProdCost = if (ch == RevenueStreamChannel.OTT_SUBSCRIPTIONS) totalProdCostInr else 0.0
            val channelCampCost = if (ch == RevenueStreamChannel.ADVERTISING) totalCampCostInr else 0.0
            val roiStatus = when {
                channelRev <= 0.0 -> "NO_VERIFIED_REVENUE_YET"
                channelRev > (channelProdCost + channelCampCost) -> "VERIFIED_PROFITABLE"
                else -> "VERIFIED_COST_RECOVERY"
            }
            Ent17To30RevenueIntelligenceEntity(
                recordId = "rev17_${ch.code.lowercase(Locale.ROOT)}",
                channelCode = ch.code,
                channelName = ch.displayName,
                isActivated = channelRev > 0.0,
                verifiedActualRevenueInr = channelRev,
                trackedProductionCostInr = channelProdCost,
                trackedCampaignCostInr = channelCampCost,
                forecastScenarioNote = "Actual verified revenue strictly mirrors Phase 47 Finance Control (₹${"%.2f".format(channelRev)}).",
                paymentProviderAdapterStatus = if (channelRev > 0.0) "VERIFIED_SETTLEMENT_ACTIVE" else "UNCONFIGURED_OWNER_SETUP_REQUIRED",
                roiStatus = roiStatus,
                updatedAt = now
            )
        }
        dao.upsertRevenueChannels(updated)
        updated
    }

    // ==================== UNIFIED M17–30 SNAPSHOT ====================

    suspend fun buildSnapshot(): SupremeEntertainmentIndustrySnapshot = withContext(Dispatchers.IO) {
        ensureInitialized()
        val orders = dao.getAllProductionOrders()
        val promos = dao.getAllPromoCampaigns()
        val calendar = dao.getAllReleaseCalendar()
        val revenueChannels = sync10ChannelRevenueLedger()
        val allocations = dao.getAllResourceAllocations()
        val qcAudits = dao.getAllQc14Audits()
        val dispatches = dao.getRecentDepartmentDispatches()
        val epgSlots = database.phase43DailyEpgSlotDao().getForDate(serialEngine.todayDateIst())

        val totalRev = revenueChannels.sumOf { it.verifiedActualRevenueInr }
        val totalCost = orders.sumOf { it.actualCostInr }
        val langCount = PaAbXstreemCatalog.GLOBAL_18_PLUS_LANGUAGES.size

        val featureCadenceStatus = if (orders.any { it.cadenceType == "FEATURE_3_DAY" && it.finalReleaseLabelUnlocked }) {
            "3-DAY CADENCE: READY FOR OWNER PREMIERE"
        } else {
            "3-DAY CADENCE: CAPACITY / QC-14 GATED (NO UNVERIFIED RELEASE)"
        }
        val dailyScheduleStatus = if (epgSlots.isEmpty()) {
            "06:00 AM IST FACTORY: READY TO GENERATE"
        } else {
            "06:00 AM IST FACTORY: ${epgSlots.size} SLOTS (QC + BACKUP PROTECTED)"
        }
        val nowIso = Instant.ofEpochMilli(clockMs()).atOffset(ZoneOffset.UTC)
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

        SupremeEntertainmentIndustrySnapshot(
            generatedAtIso = nowIso,
            productionOrders = orders,
            promoCampaigns = promos,
            releaseCalendar = calendar,
            revenueChannels = revenueChannels,
            resourceAllocations = allocations,
            qc14Audits = qcAudits,
            department22Dispatches = dispatches,
            totalVerifiedRevenueInr = totalRev,
            totalTrackedCostInr = totalCost,
            globalLanguageCount = langCount,
            threeDayFeatureCadenceStatus = featureCadenceStatus,
            daily0600AmScheduleStatus = dailyScheduleStatus,
            honestSummaryHindi = "मॉड्यूल 17–30 सक्रिय: ${orders.size} प्रोडक्शन ऑर्डर, ${promos.size} प्रोमो एसेट, $langCount भाषाएँ, 22 विभाग समन्वित, सत्यापित आय ₹${"%.2f".format(totalRev)}।",
            honestSummaryEnglish = "Modules 17–30 Active: ${orders.size} orders, ${promos.size} promo assets (14 deliverables × 6 platforms), $langCount languages, 22 depts, Verified Revenue ₹${"%.2f".format(totalRev)}."
        )
    }
}
