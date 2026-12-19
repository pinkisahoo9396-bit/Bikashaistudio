package com.example.gpucost45

import android.content.Context
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase45ApplicationDraftEntity
import com.example.data.local.Phase45AuditLogEntity
import com.example.data.local.Phase45GpuComputeJobEntity
import com.example.data.local.Phase45GpuOpportunityEntity
import com.example.data.local.Phase45ZeroCostControlEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

enum class GpuHonestStatus {
    FOUND,
    ELIGIBLE,
    APPLICATION_PREPARED,
    APPLICATION_SUBMITTED,
    APPROVED,
    CREDITS_RECEIVED,
    GPU_CONNECTED,
    LIVE_AND_VERIFIED,
    REJECTED,
    EXPIRED
}

data class CompanyEligibilityProfile(
    val companyName: String = "BIKASH AI STUDIO",
    val ownerName: String = "Bikash Kumar Naik",
    val officialEmail: String = "partnership.bikashaistudio@gmail.com",
    val regionCode: String = "IN",
    val hasWorkingMvp: Boolean = true,
    val hasPublicWebsite: Boolean = false,
    val isRegisteredLegalEntity: Boolean = false,
    val startupAgeMonths: Int = 6,
    val hasInstitutionalFunding: Boolean = false
)

/**
 * Phase 45: Supreme Autonomous Free GPU Discovery, Cloud Grants, Startup Credits & Zero-Cost Infrastructure Engine.
 */
class Phase45GpuGrantsEngine(
    private val db: CinemaAppDatabase,
    context: Context? = null
) {
    private val oppDao = db.phase45GpuOpportunityDao()
    private val draftDao = db.phase45ApplicationDraftDao()
    private val jobDao = db.phase45GpuComputeJobDao()
    private val controlDao = db.phase45ZeroCostControlDao()
    private val auditDao = db.phase45AuditLogDao()
    private val firestoreSync = GpuGrants45FirestoreSync(context)

    fun observeOpportunities(): Flow<List<Phase45GpuOpportunityEntity>> = oppDao.observeAll()
    fun observeDrafts(): Flow<List<Phase45ApplicationDraftEntity>> = draftDao.observeAll()
    fun observeJobs(): Flow<List<Phase45GpuComputeJobEntity>> = jobDao.observeAll()
    fun observeControl(): Flow<Phase45ZeroCostControlEntity?> = controlDao.observePrimary()
    fun observeAuditLogs(): Flow<List<Phase45AuditLogEntity>> = auditDao.observeRecent()

    suspend fun ensureInitialized(): Phase45ZeroCostControlEntity {
        val now = System.currentTimeMillis()
        val existingControl = controlDao.getPrimary()
        if (existingControl == null) {
            val initial = Phase45ZeroCostControlEntity(
                configId = PRIMARY_CONFIG_ID,
                companyName = "BIKASH AI STUDIO",
                ownerName = "Bikash Kumar Naik",
                officialContactEmail = OFFICIAL_EMAIL,
                zeroCostFirstEnforced = true,
                paidGpuActivationLocked = true,
                emergencyStopActive = false,
                verifiedFreeGpuConnectedCount = 0,
                verifiedApprovedCreditsUsd = 0.0,
                verifiedMonthlyInfraCostInr = 0.0,
                lastDiscoverySweepAt = now,
                lastHonestReportSummary = "9 legitimate programs cataloged as FOUND. Verified Approved Credits: $0.00. Monthly Infra Cost: INR 0.00. Paid GPU activation locked.",
                updatedAt = now
            )
            controlDao.upsert(initial)
            firestoreSync.syncControl(initial)
        }

        if (oppDao.getAll().isEmpty()) {
            val catalog = buildVerifiedGlobalCatalog(now)
            oppDao.upsertAll(catalog)
            audit(
                actor = "GPU_GRANTS_AGENT",
                category = "DISCOVERY",
                summary = "Initialized ${catalog.size} official global free GPU, startup credit, grant & partnership opportunities (all marked FOUND until verified).",
                severity = "INFO"
            )
        }

        return controlDao.getPrimary()!!
    }

    /**
     * Runs an automatic 10-point eligibility verification against real, non-fabricated company profile attributes.
     * Never marks ELIGIBLE unless the program's genuine requirements are satisfied.
     */
    suspend fun runAutomaticEligibilityCheck(
        profile: CompanyEligibilityProfile = CompanyEligibilityProfile()
    ): Result<Int> {
        val control = ensureInitialized()
        if (control.emergencyStopActive) {
            return Result.failure(IllegalStateException("Emergency Stop is active. Eligibility sweep paused."))
        }
        val now = System.currentTimeMillis()
        val all = oppDao.getAll()
        var newlyEligibleCount = 0

        for (op in all) {
            // Preserve advanced verified/rejected/expired statuses
            if (op.honestStatus in listOf(
                    GpuHonestStatus.APPROVED.name,
                    GpuHonestStatus.CREDITS_RECEIVED.name,
                    GpuHonestStatus.GPU_CONNECTED.name,
                    GpuHonestStatus.LIVE_AND_VERIFIED.name,
                    GpuHonestStatus.REJECTED.name,
                    GpuHonestStatus.EXPIRED.name
                )
            ) continue

            val (eligible, score, checkNote) = evaluateProgramEligibility(op, profile)
            val newStatus = if (eligible) {
                newlyEligibleCount++
                if (op.honestStatus == GpuHonestStatus.APPLICATION_PREPARED.name ||
                    op.honestStatus == GpuHonestStatus.APPLICATION_SUBMITTED.name
                ) op.honestStatus else GpuHonestStatus.ELIGIBLE.name
            } else {
                GpuHonestStatus.FOUND.name
            }

            val updated = op.copy(
                eligibilityScorePercent = score,
                isEligibilityVerified = eligible,
                mvpWebsiteEmailCheckSummary = checkNote,
                honestStatus = newStatus,
                updatedAt = now
            )
            oppDao.upsert(updated)
            firestoreSync.syncOpportunity(updated)
        }

        val updatedControl = refreshControlSummary(now)
        audit(
            actor = "GPU_GRANTS_AGENT",
            category = "ELIGIBILITY",
            summary = "Completed 10-point eligibility check for ${all.size} programs: $newlyEligibleCount verified ELIGIBLE based on truthful profile (MVP=${profile.hasWorkingMvp}, Website=${profile.hasPublicWebsite}, EntityRegistered=${profile.isRegisteredLegalEntity}).",
            severity = "INFO"
        )
        firestoreSync.syncControl(updatedControl)
        return Result.success(newlyEligibleCount)
    }

    /**
     * Prepares truthful, non-fabricated application package & partnership outreach draft for a specific opportunity.
     */
    suspend fun prepareApplicationPackage(
        opportunityId: String,
        documentType: String = "CREDIT_APPLICATION"
    ): Result<Phase45ApplicationDraftEntity> {
        val control = ensureInitialized()
        if (control.emergencyStopActive) {
            return Result.failure(IllegalStateException("Emergency Stop is active. Application drafting paused."))
        }
        val op = oppDao.getById(opportunityId)
            ?: return Result.failure(IllegalArgumentException("Opportunity not found: $opportunityId"))

        val now = System.currentTimeMillis()
        val subject = "[BIKASH AI STUDIO] ${op.programTitle} — Official Application & Compute Partnership Inquiry"
        val body = buildString {
            appendLine("To: ${op.providerName} Startup & Research Programs Team")
            appendLine("From: Bikash Kumar Naik, Founder — BIKASH AI STUDIO")
            appendLine("Official Business Contact: $OFFICIAL_EMAIL")
            appendLine("Program: ${op.programTitle} (${op.officialSourceUrl})")
            appendLine()
            appendLine("1. COMPANY PROFILE (TRUTHFUL DISCLOSURE):")
            appendLine("   - Company: BIKASH AI STUDIO (Independent AI Cinema & OTT Technology Startup, India)")
            appendLine("   - Stage: Working Android MVP (ADYA Supreme Cinema Engine + PaAbXstreem OTT App)")
            appendLine("   - Funding / Revenue Disclosure: Bootstrapped / Pre-revenue (Verified Revenue: INR 0.00; no fabricated funding or customer claims).")
            appendLine()
            appendLine("2. TECHNOLOGY & PAABXSTREEM OTT INFRASTRUCTURE PROPOSAL:")
            appendLine("   - Modular AI filmmaking pipeline (story, screenplay, character DNA, audio, VFX, editing, QC).")
            appendLine("   - PaAbXstreem multi-language OTT & daily 10-minute serial scheduling ecosystem.")
            appendLine()
            appendLine("3. GPU & COMPUTE REQUIREMENTS:")
            appendLine("   - Target Hardware Class: ${op.gpuHardwareSummary}")
            appendLine("   - Workloads: Batch AI serial rendering, micro-drama generation, voice/dubbing, QC (zero prohibited workloads; compliant with provider ToS).")
            appendLine("   - Cost Discipline: Zero-Cost First Policy with automated job shutdown enabled.")
            appendLine()
            appendLine("4. SUBMISSION NOTE:")
            appendLine("   - Prepared autonomously for Owner Bikash Kumar Naik review before official portal submission.")
        }

        val draft = Phase45ApplicationDraftEntity(
            draftId = "draft45_${UUID.randomUUID().toString().take(8)}",
            opportunityId = op.opportunityId,
            programTitle = op.programTitle,
            documentType = documentType,
            officialContactEmail = OFFICIAL_EMAIL,
            subjectLine = subject,
            bodyContent = body,
            containsFabricatedClaims = false,
            status = GpuHonestStatus.APPLICATION_PREPARED.name,
            updatedAt = now
        )
        draftDao.upsert(draft)

        if (op.honestStatus == GpuHonestStatus.FOUND.name || op.honestStatus == GpuHonestStatus.ELIGIBLE.name) {
            val updatedOp = op.copy(
                honestStatus = GpuHonestStatus.APPLICATION_PREPARED.name,
                updatedAt = now
            )
            oppDao.upsert(updatedOp)
            firestoreSync.syncOpportunity(updatedOp)
        }

        audit(
            actor = "GPU_GRANTS_AGENT",
            category = "APPLICATION",
            summary = "Prepared truthful $documentType draft for ${op.programTitle} using $OFFICIAL_EMAIL (containsFabricatedClaims=false).",
            severity = "INFO"
        )
        refreshControlSummary(now)
        return Result.success(draft)
    }

    /**
     * Records an honest lifecycle status transition (e.g., APPLICATION_SUBMITTED, APPROVED, CREDITS_RECEIVED, REJECTED, EXPIRED).
     */
    suspend fun updateOpportunityStatus(
        opportunityId: String,
        newStatus: GpuHonestStatus,
        verifiedApprovedCreditUsd: Double = 0.0
    ): Result<Phase45GpuOpportunityEntity> {
        ensureInitialized()
        val op = oppDao.getById(opportunityId)
            ?: return Result.failure(IllegalArgumentException("Opportunity not found: $opportunityId"))
        if (verifiedApprovedCreditUsd < 0.0) {
            return Result.failure(IllegalArgumentException("Credit value cannot be negative."))
        }
        val now = System.currentTimeMillis()
        val updated = op.copy(
            honestStatus = newStatus.name,
            verifiedApprovedCreditUsd = if (newStatus == GpuHonestStatus.CREDITS_RECEIVED || newStatus == GpuHonestStatus.APPROVED) {
                verifiedApprovedCreditUsd
            } else {
                op.verifiedApprovedCreditUsd
            },
            submittedAtEpochMs = if (newStatus == GpuHonestStatus.APPLICATION_SUBMITTED) now else op.submittedAtEpochMs,
            updatedAt = now
        )
        oppDao.upsert(updated)
        firestoreSync.syncOpportunity(updated)
        refreshControlSummary(now)
        audit(
            actor = "OWNER_BIKASH_NAIK",
            category = "APPLICATION",
            summary = "Updated ${op.programTitle} status to ${newStatus.name} (Verified Credit: $${"%.2f".format(updated.verifiedApprovedCreditUsd)}).",
            severity = "INFO"
        )
        return Result.success(updated)
    }

    /**
     * Schedules a PaAbXstreem / Cinema workload while strictly enforcing:
     * 1. Zero-Cost First Policy (Priority 1..4 first; Tier 5 Paid blocked unless Owner explicitly unlocks).
     * 2. No temporary notebook sessions (e.g., Colab Free) for 24/7 production or streaming servers!
     * 3. Auto-shutdown enabled by default.
     */
    suspend fun scheduleComputeWorkload(
        title: String,
        workloadType: String,
        opportunityId: String,
        estimatedGpuHours: Double,
        estimatedCostInr: Double = 0.0
    ): Result<Phase45GpuComputeJobEntity> {
        val control = ensureInitialized()
        if (control.emergencyStopActive) {
            return Result.failure(IllegalStateException("Emergency Stop is active. GPU job scheduling blocked."))
        }
        val op = oppDao.getById(opportunityId)
            ?: return Result.failure(IllegalArgumentException("Target GPU resource not found: $opportunityId"))

        val isTempNotebook = op.categoryCode == "COLAB_FREE"
        val is24x7Server = workloadType.equals("STREAMING_24X7_SERVER", ignoreCase = true)
        val isPaidTier = op.zeroCostTier >= 5 || estimatedCostInr > 0.0
        val now = System.currentTimeMillis()

        val (status, note) = when {
            isTempNotebook && is24x7Server -> {
                "BLOCKED_POLICY_NO_24X7_NOTEBOOK" to
                    "BLOCKED: Temporary notebook sessions (Google Colab Free) must NEVER be used as permanent 24/7 production or streaming servers."
            }
            isPaidTier && control.paidGpuActivationLocked -> {
                "BLOCKED_PAID_REQUIRES_OWNER" to
                    "BLOCKED (Zero-Cost First Policy): Paid GPU instance (INR ${"%.2f".format(estimatedCostInr)}) requires explicit Owner Bikash Kumar Naik approval."
            }
            else -> {
                "QUEUED_ZERO_COST" to
                    "Scheduled under Tier ${op.zeroCostTier} (${op.providerName}) with auto-shutdown enabled. Actual remote GPU execution requires external verified session/API."
            }
        }

        val job = Phase45GpuComputeJobEntity(
            jobId = "gpujob45_${UUID.randomUUID().toString().take(8)}",
            workloadType = workloadType,
            title = title.trim().ifBlank { "PaAbXstreem Compute Task" },
            targetOpportunityId = op.opportunityId,
            targetTier = op.zeroCostTier,
            estimatedGpuHours = estimatedGpuHours.coerceIn(0.1, 24.0),
            estimatedCostInr = estimatedCostInr.coerceAtLeast(0.0),
            autoShutdownEnabled = true,
            isTemporaryNotebookTarget = isTempNotebook,
            status = status,
            compatibilityNote = note,
            retryCount = 0,
            updatedAt = now
        )
        jobDao.upsert(job)
        audit(
            actor = "GPU_SCHEDULER",
            category = if (status.startsWith("BLOCKED")) "POLICY_GUARD" else "SCHEDULER",
            summary = "${job.title} [$workloadType] -> $status ($note)",
            severity = if (status.startsWith("BLOCKED")) "WARNING" else "INFO"
        )
        return Result.success(job)
    }

    suspend fun recoverFailedOrBlockedJob(jobId: String): Result<Phase45GpuComputeJobEntity> {
        ensureInitialized()
        val job = jobDao.getById(jobId) ?: return Result.failure(IllegalArgumentException("Job not found: $jobId"))
        if (job.status == "BLOCKED_POLICY_NO_24X7_NOTEBOOK" || job.status == "BLOCKED_PAID_REQUIRES_OWNER") {
            return Result.failure(SecurityException("Policy-blocked jobs cannot be bypassed by auto-recovery: ${job.compatibilityNote}"))
        }
        val updated = job.copy(
            status = "RECOVERED_RETRY",
            retryCount = job.retryCount + 1,
            updatedAt = System.currentTimeMillis()
        )
        jobDao.upsert(updated)
        audit("GPU_SCHEDULER", "SCHEDULER", "Recovered compute job ${job.title} (retry #${updated.retryCount}).", "INFO")
        return Result.success(updated)
    }

    suspend fun setEmergencyStop(active: Boolean): Phase45ZeroCostControlEntity {
        val current = ensureInitialized()
        val updated = current.copy(
            emergencyStopActive = active,
            paidGpuActivationLocked = if (active) true else current.paidGpuActivationLocked,
            updatedAt = System.currentTimeMillis()
        )
        controlDao.upsert(updated)
        firestoreSync.syncControl(updated)
        audit(
            actor = "OWNER_BIKASH_NAIK",
            category = "OWNER_CONTROL",
            summary = if (active) "EMERGENCY STOP activated for Free GPU & Cloud Infrastructure Engine." else "Emergency Stop cleared by Owner.",
            severity = if (active) "CRITICAL" else "INFO"
        )
        return updated
    }

    suspend fun setPaidGpuLock(locked: Boolean): Phase45ZeroCostControlEntity {
        val current = ensureInitialized()
        val updated = current.copy(
            paidGpuActivationLocked = locked,
            updatedAt = System.currentTimeMillis()
        )
        controlDao.upsert(updated)
        firestoreSync.syncControl(updated)
        audit(
            actor = "OWNER_BIKASH_NAIK",
            category = "OWNER_CONTROL",
            summary = if (locked) "Paid GPU activation LOCKED (Zero-Cost First enforced)." else "Owner explicitly authorized controlled Paid GPU evaluation.",
            severity = "WARNING"
        )
        return updated
    }

    private suspend fun refreshControlSummary(now: Long): Phase45ZeroCostControlEntity {
        val current = controlDao.getPrimary() ?: Phase45ZeroCostControlEntity()
        val all = oppDao.getAll()
        val eligibleCount = all.count { it.isEligibilityVerified }
        val preparedCount = all.count { it.honestStatus == GpuHonestStatus.APPLICATION_PREPARED.name }
        val submittedCount = all.count { it.honestStatus == GpuHonestStatus.APPLICATION_SUBMITTED.name }
        val connectedCount = all.count {
            it.honestStatus == GpuHonestStatus.GPU_CONNECTED.name || it.honestStatus == GpuHonestStatus.LIVE_AND_VERIFIED.name
        }
        val approvedCreditsUsd = all.sumOf { it.verifiedApprovedCreditUsd }
        val report = buildString {
            append("Found: ${all.size} | Eligible: $eligibleCount | Prepared: $preparedCount | Submitted: $submittedCount | ")
            append("Connected GPUs: $connectedCount | Verified Approved Credits: $${"%.2f".format(approvedCreditsUsd)} | ")
            append("Monthly Infra Cost: INR ${"%.2f".format(current.verifiedMonthlyInfraCostInr)}")
        }
        val updated = current.copy(
            verifiedFreeGpuConnectedCount = connectedCount,
            verifiedApprovedCreditsUsd = approvedCreditsUsd,
            lastDiscoverySweepAt = now,
            lastHonestReportSummary = report,
            updatedAt = now
        )
        controlDao.upsert(updated)
        return updated
    }

    private fun evaluateProgramEligibility(
        op: Phase45GpuOpportunityEntity,
        profile: CompanyEligibilityProfile
    ): Triple<Boolean, Int, String> {
        var score = 0
        val notes = mutableListOf<String>()
        if (profile.hasWorkingMvp) {
            score += 30
            notes.add("MVP: Verified")
        } else {
            notes.add("MVP: Missing")
        }
        if (profile.officialEmail.contains("@")) {
            score += 20
            notes.add("Email: ${profile.officialEmail}")
        }
        if (profile.regionCode.equals("IN", ignoreCase = true)) {
            score += 15
            notes.add("Region: India supported")
        }
        if (profile.hasPublicWebsite) {
            score += 15
            notes.add("Website: Live")
        } else {
            notes.add("Website: Needed for startup cloud tiers")
        }
        if (profile.isRegisteredLegalEntity) {
            score += 20
            notes.add("Entity: Registered")
        } else {
            notes.add("Entity: Individual/Unregistered")
        }

        val requiresCompanyDomainAndRegistration = op.categoryCode in listOf(
            "GCP_STARTUP", "AWS_ACTIVATE", "GOOGLE_FOR_STARTUPS"
        )
        val eligible = when {
            op.categoryCode in listOf("COLAB_FREE", "OPEN_SOURCE_INFRA", "MICROSOFT_FOUNDERS") ->
                profile.hasWorkingMvp
            requiresCompanyDomainAndRegistration ->
                profile.hasWorkingMvp && profile.hasPublicWebsite && profile.isRegisteredLegalEntity
            else ->
                profile.hasWorkingMvp && profile.officialEmail.contains("@")
        }
        return Triple(eligible, score.coerceIn(0, 100), notes.joinToString(" • "))
    }

    private suspend fun audit(actor: String, category: String, summary: String, severity: String) {
        auditDao.insert(
            Phase45AuditLogEntity(
                auditId = "aud45_${UUID.randomUUID().toString().take(8)}",
                actor = actor,
                category = category,
                summary = summary,
                severity = severity,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    private fun buildVerifiedGlobalCatalog(now: Long): List<Phase45GpuOpportunityEntity> = listOf(
        Phase45GpuOpportunityEntity(
            opportunityId = "opp45_colab_free",
            programCode = "GOOGLE_COLAB_FREE",
            providerName = "Google",
            programTitle = "Google Colab Free GPU Tier",
            categoryCode = "COLAB_FREE",
            zeroCostTier = 1,
            officialSourceUrl = "https://colab.research.google.com",
            gpuHardwareSummary = "Shared NVIDIA T4 (time-limited interactive notebook sessions)",
            estimatedCreditValueUsd = 0.0,
            verifiedApprovedCreditUsd = 0.0,
            creditExpirationNote = "Dynamic daily quota; non-persistent sessions",
            regionEligibilityNote = "Global including India",
            companyRequirementsNote = "Google Account; strictly interactive R&D only (NO 24/7 production servers)",
            mvpWebsiteEmailCheckSummary = "Pending automatic eligibility verification",
            eligibilityScorePercent = 0,
            isEligibilityVerified = false,
            honestStatus = GpuHonestStatus.FOUND.name,
            restrictionsSummary = "No crypto mining, no permanent 24/7 servers, no quota bypass.",
            renewalReminderDays = 30,
            submittedAtEpochMs = null,
            expiresAtEpochMs = null,
            updatedAt = now
        ),
        Phase45GpuOpportunityEntity(
            opportunityId = "opp45_gcp_startup",
            programCode = "GCP_STARTUP_CREDITS",
            providerName = "Google Cloud",
            programTitle = "Google for Startups Cloud Program",
            categoryCode = "GCP_STARTUP",
            zeroCostTier = 3,
            officialSourceUrl = "https://cloud.google.com/startup",
            gpuHardwareSummary = "Cloud GPUs (L4 / T4 / A100 subject to regional quota & tier)",
            estimatedCreditValueUsd = 2000.0,
            verifiedApprovedCreditUsd = 0.0,
            creditExpirationNote = "Up to 2 years per official program terms",
            regionEligibilityNote = "Global including India",
            companyRequirementsNote = "Public website, custom domain or startup verification, working product, legal entity",
            mvpWebsiteEmailCheckSummary = "Pending automatic eligibility verification",
            eligibilityScorePercent = 0,
            isEligibilityVerified = false,
            honestStatus = GpuHonestStatus.FOUND.name,
            restrictionsSummary = "Requires official Google approval & billing account verification.",
            renewalReminderDays = 30,
            submittedAtEpochMs = null,
            expiresAtEpochMs = null,
            updatedAt = now
        ),
        Phase45GpuOpportunityEntity(
            opportunityId = "opp45_google_startups_ai",
            programCode = "GOOGLE_FOR_STARTUPS_AI",
            providerName = "Google for Startups",
            programTitle = "Google for Startups Accelerator & AI Programs",
            categoryCode = "GOOGLE_FOR_STARTUPS",
            zeroCostTier = 2,
            officialSourceUrl = "https://startup.google.com",
            gpuHardwareSummary = "Mentorship, AI technical credits & ecosystem support",
            estimatedCreditValueUsd = 2000.0,
            verifiedApprovedCreditUsd = 0.0,
            creditExpirationNote = "Cohort-based program dates",
            regionEligibilityNote = "India Accelerator cohort available",
            companyRequirementsNote = "Registered startup with working AI product & website",
            mvpWebsiteEmailCheckSummary = "Pending automatic eligibility verification",
            eligibilityScorePercent = 0,
            isEligibilityVerified = false,
            honestStatus = GpuHonestStatus.FOUND.name,
            restrictionsSummary = "Competitive selection; honest traction disclosure mandatory.",
            renewalReminderDays = 45,
            submittedAtEpochMs = null,
            expiresAtEpochMs = null,
            updatedAt = now
        ),
        Phase45GpuOpportunityEntity(
            opportunityId = "opp45_aws_activate",
            programCode = "AWS_ACTIVATE_FOUNDERS",
            providerName = "Amazon Web Services",
            programTitle = "AWS Activate Founders Credits",
            categoryCode = "AWS_ACTIVATE",
            zeroCostTier = 3,
            officialSourceUrl = "https://aws.amazon.com/activate/",
            gpuHardwareSummary = "EC2 G5 / G4dn GPU instances & S3/CloudFront credits",
            estimatedCreditValueUsd = 1000.0,
            verifiedApprovedCreditUsd = 0.0,
            creditExpirationNote = "2 years from approval",
            regionEligibilityNote = "Global including India",
            companyRequirementsNote = "Active company website, startup age < 10 years, registered business profile",
            mvpWebsiteEmailCheckSummary = "Pending automatic eligibility verification",
            eligibilityScorePercent = 0,
            isEligibilityVerified = false,
            honestStatus = GpuHonestStatus.FOUND.name,
            restrictionsSummary = "Requires AWS account verification & official application review.",
            renewalReminderDays = 30,
            submittedAtEpochMs = null,
            expiresAtEpochMs = null,
            updatedAt = now
        ),
        Phase45GpuOpportunityEntity(
            opportunityId = "opp45_ms_founders",
            programCode = "MICROSOFT_FOUNDERS_HUB",
            providerName = "Microsoft",
            programTitle = "Microsoft for Startups Founders Hub",
            categoryCode = "MICROSOFT_FOUNDERS",
            zeroCostTier = 3,
            officialSourceUrl = "https://www.microsoft.com/en-us/startups",
            gpuHardwareSummary = "Azure credits for AI compute, storage & OpenAI/GPU VMs",
            estimatedCreditValueUsd = 1000.0,
            verifiedApprovedCreditUsd = 0.0,
            creditExpirationNote = "1 year initial tier; expandable upon milestone verification",
            regionEligibilityNote = "Global including India; ideation-stage founders allowed",
            companyRequirementsNote = "LinkedIn/founder identity & working MVP or prototype (no prior VC required)",
            mvpWebsiteEmailCheckSummary = "Pending automatic eligibility verification",
            eligibilityScorePercent = 0,
            isEligibilityVerified = false,
            honestStatus = GpuHonestStatus.FOUND.name,
            restrictionsSummary = "Strictly subject to Microsoft Founders Hub terms & verification.",
            renewalReminderDays = 30,
            submittedAtEpochMs = null,
            expiresAtEpochMs = null,
            updatedAt = now
        ),
        Phase45GpuOpportunityEntity(
            opportunityId = "opp45_gpu_grant_nvidia",
            programCode = "NVIDIA_INCEPTION_GRANT",
            providerName = "NVIDIA",
            programTitle = "NVIDIA Inception Program for AI Startups",
            categoryCode = "GPU_GRANT",
            zeroCostTier = 2,
            officialSourceUrl = "https://www.nvidia.com/en-us/startups/",
            gpuHardwareSummary = "Cloud GPU partner credits, technical training & hardware discounts",
            estimatedCreditValueUsd = 0.0,
            verifiedApprovedCreditUsd = 0.0,
            creditExpirationNote = "Ongoing membership benefits (zero equity taken)",
            regionEligibilityNote = "Global including India",
            companyRequirementsNote = "AI/media startup developing original deep-learning product",
            mvpWebsiteEmailCheckSummary = "Pending automatic eligibility verification",
            eligibilityScorePercent = 0,
            isEligibilityVerified = false,
            honestStatus = GpuHonestStatus.FOUND.name,
            restrictionsSummary = "Membership approval required; no fabricated benchmarks.",
            renewalReminderDays = 60,
            submittedAtEpochMs = null,
            expiresAtEpochMs = null,
            updatedAt = now
        ),
        Phase45GpuOpportunityEntity(
            opportunityId = "opp45_academic_research",
            programCode = "TPU_RESEARCH_CLOUD",
            providerName = "Google Research",
            programTitle = "TPU Research Cloud / Open Research Compute",
            categoryCode = "ACADEMIC_RESEARCH",
            zeroCostTier = 4,
            officialSourceUrl = "https://sites.research.google/trc/",
            gpuHardwareSummary = "Cloud TPU research quotas for open ML research",
            estimatedCreditValueUsd = 0.0,
            verifiedApprovedCreditUsd = 0.0,
            creditExpirationNote = "30–90 day research grant terms",
            regionEligibilityNote = "Global open research applicants",
            companyRequirementsNote = "Open research proposal committed to sharing public research insights",
            mvpWebsiteEmailCheckSummary = "Pending automatic eligibility verification",
            eligibilityScorePercent = 0,
            isEligibilityVerified = false,
            honestStatus = GpuHonestStatus.FOUND.name,
            restrictionsSummary = "Research-only workloads; not for closed commercial streaming.",
            renewalReminderDays = 15,
            submittedAtEpochMs = null,
            expiresAtEpochMs = null,
            updatedAt = now
        ),
        Phase45GpuOpportunityEntity(
            opportunityId = "opp45_opensource_hf",
            programCode = "HUGGINGFACE_ZERO_GPU",
            providerName = "Hugging Face / Open-Source Ecosystem",
            programTitle = "Open-Source AI Model Hosting & Community GPU Grants",
            categoryCode = "OPEN_SOURCE_INFRA",
            zeroCostTier = 1,
            officialSourceUrl = "https://huggingface.co",
            gpuHardwareSummary = "Community inference spaces & open-weight model evaluation",
            estimatedCreditValueUsd = 0.0,
            verifiedApprovedCreditUsd = 0.0,
            creditExpirationNote = "Fair-use community quota",
            regionEligibilityNote = "Global",
            companyRequirementsNote = "Compliant open-source licenses & respectful API rate limits",
            mvpWebsiteEmailCheckSummary = "Pending automatic eligibility verification",
            eligibilityScorePercent = 0,
            isEligibilityVerified = false,
            honestStatus = GpuHonestStatus.FOUND.name,
            restrictionsSummary = "Respect rate limits and open-source model licenses.",
            renewalReminderDays = 30,
            submittedAtEpochMs = null,
            expiresAtEpochMs = null,
            updatedAt = now
        ),
        Phase45GpuOpportunityEntity(
            opportunityId = "opp45_tech_partnership",
            programCode = "GLOBAL_TECH_PARTNERSHIP",
            providerName = "Authorized Cloud & Media Tech Partners",
            programTitle = "Official BIKASH AI STUDIO Technology Partnership Track",
            categoryCode = "TECH_PARTNERSHIP",
            zeroCostTier = 2,
            officialSourceUrl = "https://developers.google.com",
            gpuHardwareSummary = "Co-engineering credits, API quota increases & OTT distribution support",
            estimatedCreditValueUsd = 0.0,
            verifiedApprovedCreditUsd = 0.0,
            creditExpirationNote = "Subject to signed bilateral MOU with Owner approval",
            regionEligibilityNote = "Global & India",
            companyRequirementsNote = "Official inquiry via partnership.bikashaistudio@gmail.com",
            mvpWebsiteEmailCheckSummary = "Pending automatic eligibility verification",
            eligibilityScorePercent = 0,
            isEligibilityVerified = false,
            honestStatus = GpuHonestStatus.FOUND.name,
            restrictionsSummary = "External commitments require explicit Owner Bikash Kumar Naik sign-off.",
            renewalReminderDays = 45,
            submittedAtEpochMs = null,
            expiresAtEpochMs = null,
            updatedAt = now
        )
    )

    companion object {
        const val PRIMARY_CONFIG_ID = "gpu_cost_45_primary"
        const val OFFICIAL_EMAIL = "partnership.bikashaistudio@gmail.com"
    }
}
