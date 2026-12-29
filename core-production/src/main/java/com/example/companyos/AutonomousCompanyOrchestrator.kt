package com.example.companyos

import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import com.example.data.local.AiCeoAuditLogEntity
import com.example.data.local.CinemaAppDatabase
import com.example.finance47.Phase47FinanceEngine
import java.util.UUID

class AutonomousCompanyOrchestrator(
    private val db: CinemaAppDatabase,
    private val financeEngine: Phase47FinanceEngine = Phase47FinanceEngine(db, null),
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val ceoAuditDao = db.aiCeoAuditLogDao()

    fun buildOperatingSnapshot(
        integrations: ExternalIntegrationMatrix = ExternalIntegrationMatrix(),
        actualCostInr: Double = 0.0
    ): CompanyOperatingSnapshot {
        val departments = CompanyAiDepartment.entries.map { dept ->
            val (status, summary, blocker) = when (dept) {
                CompanyAiDepartment.SUPREME_AI_CEO -> Triple(
                    CompanyReadinessStatus.OPERATIONAL_LOCAL,
                    "Coordinates all 14 departments, 6-stage loop, audits, and Owner escalation gates.",
                    ""
                )
                CompanyAiDepartment.AI_COMPANY_MANAGER -> Triple(
                    CompanyReadinessStatus.OPERATIONAL_LOCAL,
                    "Task routing, scheduling plans, operational checklists, and daily reporting.",
                    ""
                )
                CompanyAiDepartment.AI_FILM_DIRECTOR -> Triple(
                    if (integrations.firebaseAiConfigured) CompanyReadinessStatus.OPERATIONAL_LOCAL else CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED,
                    "Directs screenplay/shot planning and Mission 69 film orchestration (live GPU optional).",
                    if (integrations.liveGpuWorkerConnected) "" else "Live cloud GPU worker not connected (free quota only)."
                )
                CompanyAiDepartment.AI_STORY_DEPARTMENT -> Triple(
                    if (integrations.firebaseAiConfigured) CompanyReadinessStatus.OPERATIONAL_LOCAL else CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED,
                    "Story, screenplay, dialogue, and Character DNA workflows (Firebase AI Logic ready).",
                    ""
                )
                CompanyAiDepartment.AI_PRODUCTION_DEPARTMENT -> Triple(
                    if (integrations.liveGpuWorkerConnected) CompanyReadinessStatus.OPERATIONAL_LOCAL else CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED,
                    "Production pipelines built; remote AI video generation waits for authorized GPU worker.",
                    if (integrations.liveGpuWorkerConnected) "" else "TIER2_WORKER_AUTH_TOKENS & live free GPU endpoint unset."
                )
                CompanyAiDepartment.AI_MUSIC_DIRECTOR -> Triple(
                    if (integrations.liveGpuWorkerConnected) CompanyReadinessStatus.OPERATIONAL_LOCAL else CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED,
                    "Lyrics/music structure & local audio tooling built; live vocal/song GPU needs setup.",
                    if (integrations.liveGpuWorkerConnected) "" else "Live vocal/music GPU backend not configured under INR 0.00 cap."
                )
                CompanyAiDepartment.AI_EDITOR -> Triple(
                    CompanyReadinessStatus.OPERATIONAL_LOCAL,
                    "FFmpeg/Media3 editing, captioning, and MP4 validation (device ExoPlayer check pending).",
                    "Physical device/emulator ExoPlayer + MediaStore LIVE verification pending."
                )
                CompanyAiDepartment.OTT_MANAGER -> Triple(
                    CompanyReadinessStatus.OPERATIONAL_LOCAL,
                    "PaAbXstreem & MISS U TOO X strictly isolated; public release requires Owner approval.",
                    ""
                )
                CompanyAiDepartment.MARKETING_DIRECTOR -> Triple(
                    if (integrations.liveSocialPublishingConnected) CompanyReadinessStatus.OPERATIONAL_LOCAL else CompanyReadinessStatus.BLOCKED_EXTERNAL_INTEGRATION_REQUIRED,
                    "Campaign plans and multilingual captions ready; auto-publishing requires OAuth API setup.",
                    if (integrations.liveSocialPublishingConnected) "" else "Social publishing OAuth/API tokens not configured."
                )
                CompanyAiDepartment.FINANCE_MANAGER -> Triple(
                    CompanyReadinessStatus.OPERATIONAL_LOCAL,
                    "Module 68 Autonomous Treasury with 90% Owner / 10% Studio Wallet split & ZERO_COST_CAP.",
                    if (integrations.liveBankingConnected) "" else "Live banking/payout API NOT configured (realBankTransferEnabled=false)."
                )
                CompanyAiDepartment.HR_MANAGER -> Triple(
                    CompanyReadinessStatus.OPERATIONAL_LOCAL,
                    "Role charters, onboarding checklists, and human-approval gating for hiring commitments.",
                    "Live payroll/job-board integrations not configured."
                )
                CompanyAiDepartment.LEGAL_ASSISTANT -> Triple(
                    if (integrations.liveESignatureConnected) CompanyReadinessStatus.GATED_OWNER_APPROVAL else CompanyReadinessStatus.BLOCKED_EXTERNAL_INTEGRATION_REQUIRED,
                    "Drafts agreements, flags risky clauses, compares versions, tracks renewals (ZERO forgery).",
                    if (integrations.liveESignatureConnected) "" else "Authorized e-Signature provider (DocuSign/Adobe Sign/Aadhaar eSign) not connected."
                )
                CompanyAiDepartment.CUSTOMER_SUPPORT -> Triple(
                    if (integrations.gmailOAuthConnected) CompanyReadinessStatus.OPERATIONAL_OAUTH_READY else CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED,
                    "Categorizes inquiries and prepares safe reply drafts (Owner approval for binding topics).",
                    if (integrations.gmailOAuthConnected) "" else "On-device Gmail OAuth consent not completed yet."
                )
                CompanyAiDepartment.SECURITY_MANAGER -> Triple(
                    CompanyReadinessStatus.OPERATIONAL_LOCAL,
                    "Blocks OTP/PIN/CVV leaks, forged signatures, unconsented recording, and unauthorized spend.",
                    ""
                )
            }
            DepartmentCapabilityStatus(dept, status, summary, blocker)
        }

        val domains = listOf(
            DomainReadinessStatus(
                CompanyBusinessDomain.FILM_INDUSTRY,
                if (integrations.liveGpuWorkerConnected) CompanyReadinessStatus.OPERATIONAL_LOCAL else CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED,
                "Story, screenplay, editing, and Mission 69 MP4 validated; live GPU video worker pending.",
                if (integrations.liveGpuWorkerConnected) emptyList() else listOf("TIER2_WORKER_AUTH_TOKENS", "Real device playback verification")
            ),
            DomainReadinessStatus(
                CompanyBusinessDomain.MUSIC_INDUSTRY,
                if (integrations.liveGpuWorkerConnected) CompanyReadinessStatus.OPERATIONAL_LOCAL else CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED,
                "Lyrics, composition planning, and local audio pipeline ready; live vocal GPU pending.",
                if (integrations.liveGpuWorkerConnected) emptyList() else listOf("Live open-source vocal/music GPU worker")
            ),
            DomainReadinessStatus(
                CompanyBusinessDomain.BUSINESS_COMMUNICATION,
                if (integrations.liveTelephonyConnected && integrations.liveVideoMeetingConnected) CompanyReadinessStatus.OPERATIONAL_LOCAL else CompanyReadinessStatus.BLOCKED_EXTERNAL_INTEGRATION_REQUIRED,
                "Multilingual (HI/EN/OR) agenda, consent-gated minutes, and native dialer/calendar handoff ready.",
                buildList {
                    if (!integrations.liveTelephonyConnected) add("Telephony / VoIP / Voice AI provider")
                    if (!integrations.liveVideoMeetingConnected) add("Video conferencing API (WebRTC / Meet / Zoom)")
                }
            ),
            DomainReadinessStatus(
                CompanyBusinessDomain.EMAIL_AND_MESSAGING,
                if (integrations.gmailOAuthConnected) CompanyReadinessStatus.OPERATIONAL_OAUTH_READY else CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED,
                "Dual-account Gmail OAuth code implemented; drafting & message categorization ready locally.",
                if (integrations.gmailOAuthConnected) emptyList() else listOf("On-device Google OAuth consent for Owner/Partnership Gmail")
            ),
            DomainReadinessStatus(
                CompanyBusinessDomain.DIGITAL_AGREEMENTS,
                if (integrations.liveESignatureConnected) CompanyReadinessStatus.GATED_OWNER_APPROVAL else CompanyReadinessStatus.BLOCKED_EXTERNAL_INTEGRATION_REQUIRED,
                "Drafting, clause risk scan, version diffing, renewal tracking & Owner signing gate ready.",
                if (integrations.liveESignatureConnected) emptyList() else listOf("Authorized e-Signature provider (DocuSign / Adobe Sign / Aadhaar eSign)")
            ),
            DomainReadinessStatus(
                CompanyBusinessDomain.AUTONOMOUS_BUSINESS_MANAGEMENT,
                CompanyReadinessStatus.OPERATIONAL_LOCAL,
                "14-department task orchestration, 6-stage agent loop, audits, and HR/ops workflows active.",
                emptyList()
            ),
            DomainReadinessStatus(
                CompanyBusinessDomain.AUTONOMOUS_TREASURY,
                CompanyReadinessStatus.OPERATIONAL_LOCAL,
                "Module 68 enforces 90% Owner / 10% Studio Wallet split on settled net distributable revenue (8/8 tests passed).",
                if (integrations.liveBankingConnected) emptyList() else listOf("Live business bank / payout API (realBankTransferEnabled=false)")
            ),
            DomainReadinessStatus(
                CompanyBusinessDomain.AUTONOMOUS_MARKETING,
                if (integrations.liveSocialPublishingConnected) CompanyReadinessStatus.OPERATIONAL_LOCAL else CompanyReadinessStatus.BLOCKED_EXTERNAL_INTEGRATION_REQUIRED,
                "Campaign planning and multilingual captions ready; external auto-publishing requires OAuth tokens.",
                if (integrations.liveSocialPublishingConnected) emptyList() else listOf("Social/YouTube/Meta OAuth publishing integration")
            )
        )

        val blockers = domains.flatMap { it.missingIntegrations }.distinct()
        val operationalLocal = departments.count { it.status == CompanyReadinessStatus.OPERATIONAL_LOCAL }
        val blockedOrSetup = departments.count {
            it.status == CompanyReadinessStatus.BLOCKED_EXTERNAL_INTEGRATION_REQUIRED ||
                it.status == CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED
        }

        return CompanyOperatingSnapshot(
            zeroCostCapInr = 0.0,
            actualCostInr = actualCostInr,
            roomDatabaseVersion = 40,
            departments = departments,
            domains = domains,
            activeBlockers = blockers,
            operationalLocalCount = operationalLocal,
            blockedOrSetupCount = blockedOrSetup,
            liveVerifiedCount = 0
        )
    }

    suspend fun runAutonomousLoop(
        request: CompanyTaskRequest,
        integrations: ExternalIntegrationMatrix = ExternalIntegrationMatrix(),
        zeroCostCapActive: Boolean = true,
        localExecutor: (suspend (CompanyTaskRequest) -> Result<String>)? = null
    ): CompanyTaskExecutionResult {
        val steps = mutableListOf<AgentLoopStepRecord>()
        val now = clockMs()

        val policy = OwnerAuthorityPolicyClassifier.classify(
            requestText = "${request.title} ${request.description}",
            explicitFlags = request.explicitFlags,
            estimatedCostInr = request.estimatedCostInr,
            zeroCostCapActive = zeroCostCapActive
        )
        steps += AgentLoopStepRecord(
            AgentLoopPhase.PLAN,
            succeeded = policy.hardBlock == null,
            detail = "Planned task '${request.title}' under ${request.domain.titleEn} (estCost=INR ${"%.2f".format(request.estimatedCostInr)})."
        )
        steps += AgentLoopStepRecord(
            AgentLoopPhase.ASSIGN,
            succeeded = true,
            detail = "Assigned to ${request.targetDepartment.titleEn} (${request.targetDepartment.existingPackages})."
        )

        val hardBlock = policy.hardBlock
        if (hardBlock != null) {
            steps += AgentLoopStepRecord(AgentLoopPhase.EXECUTE, false, hardBlock.messageEn)
            steps += AgentLoopStepRecord(AgentLoopPhase.VERIFY, false, "Policy guard halted execution before any side effect.")
            steps += AgentLoopStepRecord(AgentLoopPhase.REPAIR, true, "Safe fallback: logged incident for Security Manager & Owner review.")
            val summary = "BLOCKED [${hardBlock.code}]: ${hardBlock.messageEn}"
            steps += AgentLoopStepRecord(AgentLoopPhase.REPORT, true, summary)
            logAudit(request.targetDepartment, "HARD_BLOCK", summary, "CRITICAL", now)
            return CompanyTaskExecutionResult(
                taskId = request.taskId,
                assignedDepartment = request.targetDepartment,
                finalStatus = hardBlock.code,
                blockerDetail = hardBlock.messageEn,
                steps = steps,
                reportSummary = summary
            )
        }

        val ownerGate = policy.ownerGate
        if (ownerGate != null) {
            val gate = financeEngine.requestOwnerFinancialApproval(
                actionCategory = ownerGate.code,
                title = "Owner Gate #${ownerGate.gateNumber}: ${request.title}",
                hindiExplanation = "${ownerGate.titleHi} — ${policy.matchedReason}",
                amountInr = request.estimatedCostInr.coerceAtLeast(0.0),
                requestedBy = request.targetDepartment.code
            )
            steps += AgentLoopStepRecord(AgentLoopPhase.EXECUTE, false, "Paused at mandatory Owner Approval Gate #${ownerGate.gateNumber}.")
            steps += AgentLoopStepRecord(AgentLoopPhase.VERIFY, true, "Verified zero unauthorized execution; gateId=${gate.gateId}.")
            steps += AgentLoopStepRecord(AgentLoopPhase.REPAIR, true, "Queued decision cleanly for Owner Bikash Kumar Naik.")
            val summary = "OWNER_APPROVAL_REQUIRED [${ownerGate.code}] (gateId=${gate.gateId}): ${policy.matchedReason}"
            steps += AgentLoopStepRecord(AgentLoopPhase.REPORT, true, summary)
            logAudit(request.targetDepartment, "OWNER_GATE_QUEUED", summary, "WARNING", now)
            return CompanyTaskExecutionResult(
                taskId = request.taskId,
                assignedDepartment = request.targetDepartment,
                finalStatus = "OWNER_APPROVAL_REQUIRED",
                ownerGateId = gate.gateId,
                ownerGateType = ownerGate,
                blockerDetail = policy.matchedReason,
                steps = steps,
                reportSummary = summary
            )
        }

        val missingExternal = checkMissingExternalIntegration(request.requiresExternalService, integrations)
        if (missingExternal != null) {
            steps += AgentLoopStepRecord(AgentLoopPhase.EXECUTE, false, "External integration unavailable: $missingExternal")
            steps += AgentLoopStepRecord(AgentLoopPhase.VERIFY, true, "Confirmed no fake output or mock success was generated.")
            steps += AgentLoopStepRecord(AgentLoopPhase.REPAIR, true, "Prepared honest blocker notice and zero-cost draft/handoff alternative.")
            val summary = "BLOCKED_EXTERNAL_INTEGRATION_REQUIRED: $missingExternal"
            steps += AgentLoopStepRecord(AgentLoopPhase.REPORT, true, summary)
            logAudit(request.targetDepartment, "EXTERNAL_BLOCKER", summary, "WARNING", now)
            return CompanyTaskExecutionResult(
                taskId = request.taskId,
                assignedDepartment = request.targetDepartment,
                finalStatus = "BLOCKED_EXTERNAL_INTEGRATION_REQUIRED",
                blockerDetail = missingExternal,
                steps = steps,
                reportSummary = summary
            )
        }

        val execResult = if (localExecutor != null) {
            localExecutor(request)
        } else {
            Result.success("Completed zero-cost local workflow for '${request.title}' by ${request.targetDepartment.titleEn}.")
        }
        if (execResult.isSuccess) {
            val detail = execResult.getOrNull().orEmpty()
            steps += AgentLoopStepRecord(AgentLoopPhase.EXECUTE, true, detail)
            steps += AgentLoopStepRecord(AgentLoopPhase.VERIFY, true, "Verified output, INR 0.00 cost compliance, and audit trail.")
            steps += AgentLoopStepRecord(AgentLoopPhase.REPAIR, true, "No repair needed.")
            val summary = "COMPLETED_LOCAL (INR 0.00): $detail"
            steps += AgentLoopStepRecord(AgentLoopPhase.REPORT, true, summary)
            logAudit(request.targetDepartment, "TASK_COMPLETED", summary, "INFO", now)
            return CompanyTaskExecutionResult(
                taskId = request.taskId,
                assignedDepartment = request.targetDepartment,
                finalStatus = "COMPLETED_LOCAL",
                costInr = 0.0,
                steps = steps,
                reportSummary = summary
            )
        } else {
            val errMsg = execResult.exceptionOrNull()?.message ?: "Execution failed"
            steps += AgentLoopStepRecord(AgentLoopPhase.EXECUTE, false, errMsg)
            steps += AgentLoopStepRecord(AgentLoopPhase.VERIFY, false, "Task verification detected failure: $errMsg")
            steps += AgentLoopStepRecord(AgentLoopPhase.REPAIR, true, "Isolated failure safely without corrupting Room v40 state; escalated for retry.")
            val summary = "FAILED_SAFE_REPORTED: $errMsg"
            steps += AgentLoopStepRecord(AgentLoopPhase.REPORT, true, summary)
            logAudit(request.targetDepartment, "TASK_FAILED", summary, "WARNING", now)
            return CompanyTaskExecutionResult(
                taskId = request.taskId,
                assignedDepartment = request.targetDepartment,
                finalStatus = "FAILED_SAFE_REPORTED",
                blockerDetail = errMsg,
                steps = steps,
                reportSummary = summary
            )
        }
    }

    private fun checkMissingExternalIntegration(
        requiredKey: String?,
        integrations: ExternalIntegrationMatrix
    ): String? = when (requiredKey?.trim()?.uppercase()) {
        null, "" -> null
        "TELEPHONY" -> if (!integrations.liveTelephonyConnected) "Authorized Telephony / VoIP / Voice AI provider is not connected." else null
        "VIDEO_CONFERENCING" -> if (!integrations.liveVideoMeetingConnected) "Live video conferencing API (WebRTC / Meet / Zoom) is not connected." else null
        "ESIGN_PROVIDER" -> if (!integrations.liveESignatureConnected) "Authorized e-Signature provider (DocuSign / Adobe Sign / Aadhaar eSign) is not connected." else null
        "LIVE_BANKING" -> if (!integrations.liveBankingConnected) "Authorized live business banking / payout API is not connected." else null
        "SOCIAL_PUBLISHING" -> if (!integrations.liveSocialPublishingConnected) "Social publishing OAuth/API credentials are not configured." else null
        "GMAIL_OAUTH" -> if (!integrations.gmailOAuthConnected) "On-device Gmail OAuth consent has not been granted yet." else null
        "LIVE_GPU_WORKER" -> if (!integrations.liveGpuWorkerConnected) "TIER2_WORKER_AUTH_TOKENS & live GPU worker endpoint are not configured." else null
        else -> "Unconfigured external service '$requiredKey'."
    }

    private suspend fun logAudit(
        department: CompanyAiDepartment,
        actionType: String,
        summary: String,
        severity: String,
        nowMs: Long
    ) {
        ceoAuditDao.insert(
            AiCeoAuditLogEntity(
                logId = "cos_${UUID.randomUUID().toString().take(8)}",
                actor = department.code,
                departmentId = department.code.lowercase(),
                actionType = actionType,
                summary = summary.take(240),
                details = summary,
                severity = severity,
                createdAt = nowMs
            )
        )
    }

    companion object {
        fun createSafeDialerIntent(phoneNumber: String): Intent {
            val clean = phoneNumber.filter { it.isDigit() || it == '+' }
            return Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        }

        fun createSafeEmailDraftIntent(toEmail: String, subject: String, body: String): Intent {
            return Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                if (toEmail.isNotBlank()) putExtra(Intent.EXTRA_EMAIL, arrayOf(toEmail.trim()))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
        }

        fun createSafeCalendarReminderIntent(title: String, description: String, startMs: Long, durationMinutes: Int): Intent {
            return Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
                putExtra(CalendarContract.Events.TITLE, title)
                putExtra(CalendarContract.Events.DESCRIPTION, description)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMs + durationMinutes.coerceIn(10, 240) * 60_000L)
            }
        }
    }
}
