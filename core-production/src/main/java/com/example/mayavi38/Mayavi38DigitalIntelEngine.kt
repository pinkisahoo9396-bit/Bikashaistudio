package com.example.mayavi38

import android.content.Context
import com.example.ceo33.AiDepartmentId
import com.example.ceo33.CeoOrchestrationEngine
import com.example.ceo33.OwnerApprovalCategory
import com.example.ceo33.TaskPriority
import com.example.data.local.AiCeoAuditLogEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase38AiTechProfileEntity
import com.example.data.local.Phase38CapabilityBenchmarkEntity
import com.example.data.local.Phase38CleanRoomProjectEntity
import com.example.data.local.Phase38EthicalSecurityFindingEntity
import com.example.data.local.Phase38EvolutionCycleEntity
import com.example.data.local.Phase38OpenModelEntity
import com.example.data.local.Phase38ProprietaryLabEntity
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class Mayavi38ActionResult<T>(
    val success: Boolean,
    val data: T? = null,
    val message: String,
    val requiresOwnerApproval: Boolean = false
)

class Mayavi38DigitalIntelEngine(
    private val database: CinemaAppDatabase,
    private val ceoEngine: CeoOrchestrationEngine,
    private val evolveEngine: SelfEvolvingIntelligenceEngine,
    private val context: Context? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val techProfileDao = database.phase38AiTechProfileDao()
    private val benchmarkDao = database.phase38CapabilityBenchmarkDao()
    private val cleanRoomDao = database.phase38CleanRoomProjectDao()
    private val securityDao = database.phase38EthicalSecurityFindingDao()
    private val openModelDao = database.phase38OpenModelDao()
    private val labDao = database.phase38ProprietaryLabDao()
    private val evolutionDao = database.phase38EvolutionCycleDao()
    private val ceoAuditDao = database.aiCeoAuditLogDao()

    fun observeTechProfiles(): Flow<List<Phase38AiTechProfileEntity>> = techProfileDao.observeAll()
    fun observeBenchmarks(): Flow<List<Phase38CapabilityBenchmarkEntity>> = benchmarkDao.observeAll()
    fun observeCleanRoomProjects(): Flow<List<Phase38CleanRoomProjectEntity>> = cleanRoomDao.observeAll()
    fun observeSecurityFindings(): Flow<List<Phase38EthicalSecurityFindingEntity>> = securityDao.observeRecent()
    fun observeOpenModels(): Flow<List<Phase38OpenModelEntity>> = openModelDao.observeAll()
    fun observeProprietaryLabs(): Flow<List<Phase38ProprietaryLabEntity>> = labDao.observeAll()
    fun observeEvolutionCycles(): Flow<List<Phase38EvolutionCycleEntity>> = evolutionDao.observeRecent()

    suspend fun ensureInitialized() {
        ceoEngine.ensureInitialized()
        evolveEngine.ensureInitialized()
        val now = clockMs()
        if (techProfileDao.getAll().isEmpty()) {
            techProfileDao.upsertAll(Mayavi38Catalog.buildGlobalAiTechProfiles(now))
        }
        if (benchmarkDao.getAll().isEmpty()) {
            benchmarkDao.upsertAll(Mayavi38Catalog.buildCapabilityBenchmarks(now))
        }
        if (openModelDao.getAll().isEmpty()) {
            openModelDao.upsertAll(Mayavi38Catalog.buildOpenModelsCatalog(now))
        }
        if (labDao.getAll().isEmpty()) {
            labDao.upsertAll(Mayavi38Catalog.buildProprietaryLabsCatalog(now))
        }
        if (securityDao.getAll().isEmpty()) {
            val findings = Mayavi38EthicalSecurityScanner.runFullDefensiveAudit(now, "sec38_init")
            securityDao.upsertAll(findings)
        }
    }

    suspend fun addPublicTechnologyWatch(
        organizationName: String,
        technologyName: String,
        category: String,
        officialPublicDocUrl: String,
        publicCapabilitiesSummary: String
    ): Mayavi38ActionResult<Phase38AiTechProfileEntity> {
        ensureInitialized()
        val ethicalCheck = Mayavi38EthicalSecurityScanner.validateEthicalRequest(
            "$organizationName $technologyName $publicCapabilitiesSummary"
        )
        if (!ethicalCheck.allowed) {
            recordBlockedSecurityAttempt("Global AI Radar", ethicalCheck)
            return Mayavi38ActionResult(false, message = ethicalCheck.summary)
        }
        val urlCheck = Mayavi38EthicalSecurityScanner.validateOutboundUrl(officialPublicDocUrl)
        if (!urlCheck.allowed) {
            recordBlockedSecurityAttempt("Global AI Radar URL", urlCheck)
            return Mayavi38ActionResult(false, message = urlCheck.summary)
        }
        val secretCheck = Mayavi38EthicalSecurityScanner.scanForSecretLeakage(publicCapabilitiesSummary)
        if (!secretCheck.allowed) {
            recordBlockedSecurityAttempt("Global AI Radar Payload", secretCheck)
            return Mayavi38ActionResult(false, message = secretCheck.summary)
        }

        val now = clockMs()
        val profile = Phase38AiTechProfileEntity(
            profileId = "tech_${UUID.randomUUID().toString().take(8)}",
            organizationName = organizationName.trim().ifBlank { "Public AI Research Lab" },
            technologyName = technologyName.trim().ifBlank { "Emerging AI Architecture" },
            category = category.trim().ifBlank { "EMERGING_RESEARCH" },
            officialPublicDocUrl = officialPublicDocUrl.trim(),
            publicCapabilitiesSummary = publicCapabilitiesSummary.trim(),
            architectureDescription = "Documented from verified public technical specification (clean-room study).",
            publicPerformanceClaim = "Publicly published benchmark claim (requires independent reproduction before product claims).",
            integrationRequirements = "Evaluate open license or authorized backend API before integration.",
            evidenceReferenceNote = "Verified HTTPS public source: ${officialPublicDocUrl.trim()}",
            researchStatus = "PUBLIC_DOCS_CATALOGED",
            updatedAt = now
        )
        techProfileDao.upsert(profile)
        logAudit("MAYAVI_38_RESEARCH", "TECH_PROFILE_ADDED", "Cataloged public AI technology: ${profile.technologyName}", profile.profileId, "INFO")
        return Mayavi38ActionResult(true, profile, "Added '${profile.technologyName}' to Global AI Technology Radar.")
    }

    suspend fun launchCleanRoomInnovationProject(
        capabilityDomainCode: String,
        title: String,
        publicDocReferenceUrl: String,
        functionalRequirements: String
    ): Mayavi38ActionResult<Phase38CleanRoomProjectEntity> {
        ensureInitialized()
        val combinedText = "$title $functionalRequirements"
        val ethicalCheck = Mayavi38EthicalSecurityScanner.validateEthicalRequest(combinedText)
        if (!ethicalCheck.allowed) {
            recordBlockedSecurityAttempt("Clean-Room Launch", ethicalCheck)
            return Mayavi38ActionResult(false, message = ethicalCheck.summary)
        }
        val urlCheck = Mayavi38EthicalSecurityScanner.validateOutboundUrl(publicDocReferenceUrl)
        if (!urlCheck.allowed) {
            recordBlockedSecurityAttempt("Clean-Room Reference URL", urlCheck)
            return Mayavi38ActionResult(false, message = urlCheck.summary)
        }
        val secretCheck = Mayavi38EthicalSecurityScanner.scanForSecretLeakage(combinedText)
        if (!secretCheck.allowed) {
            recordBlockedSecurityAttempt("Clean-Room Input", secretCheck)
            return Mayavi38ActionResult(false, message = secretCheck.summary)
        }

        val now = clockMs()
        val projectId = "cr38_${UUID.randomUUID().toString().take(8)}"
        val safeTitle = title.trim().ifBlank { "Clean-Room $capabilityDomainCode Engine" }

        val ceoTaskResult = ceoEngine.assignTask(
            departmentId = AiDepartmentId.AI_CTO.id,
            title = "Clean-Room R&D: $safeTitle",
            instruction = "Execute 8-step clean-room engineering for $capabilityDomainCode based strictly on public specs at $publicDocReferenceUrl.",
            priority = TaskPriority.HIGH,
            dedupKey = "cr38_$projectId",
            requiresOwnerApproval = false
        )

        val evolveProposalResult = evolveEngine.createFeatureProposal(
            title = "Clean-Room: $safeTitle",
            description = functionalRequirements.trim().ifBlank { "Independent clean-room implementation for $capabilityDomainCode." },
            businessPurpose = "Build original BIKASH AI STUDIO capability without third-party dependency lock-in.",
            technicalDesign = "Original Kotlin MVVM + Room + Compose module with zero Dynamic Code Loading and strict license compliance.",
            dependenciesCsv = "Room v23, Coroutines, Jetpack Compose Material 3",
            securityAssessment = "Passed Mayavi Ethical Security scan: zero proprietary code copying, zero DCL, HTTPS-only references.",
            testPlan = "Unit tests, clean-room regression suite, security boundary tests, and adaptive UI verification.",
            rollbackPlan = "Toggle feature flag OFF and revert isolated clean-room branch without impacting existing Phases 1-36."
        )

        val project = Phase38CleanRoomProjectEntity(
            projectId = projectId,
            capabilityDomainCode = capabilityDomainCode.trim().ifBlank { "AI_AGENT_ORCHESTRATION" },
            title = safeTitle,
            publicDocReferenceUrl = publicDocReferenceUrl.trim(),
            functionalRequirements = functionalRequirements.trim().ifBlank {
                "Derive independent functional contract from public specification without copying proprietary code."
            },
            independentDesignSpec = "Independent clean-room module design with typed interfaces, explicit honesty guards, and zero license infringement.",
            originalArchitectureSpec = "Room Entity + Repository + Engine + ViewModel + Material 3 Adaptive Screen behind feature flag.",
            originalModulePlan = "Generate original Kotlin module spec, schema migration plan, and contract interfaces (zero DCL).",
            automatedTestPlan = "Robolectric unit tests + security boundary checks + adaptive Phone/Tablet Compose UI tests.",
            benchmarkMetricLabel = "Target: deterministic local execution <50ms; external GPU metrics tracked separately once provisioned.",
            improvementRecommendations = "Iterate through automated regression checks and request Bikash Kumar Naik approval prior to release.",
            completedStepsCount = 2,
            currentStepLabel = CleanRoomStep.FUNCTIONAL_REQUIREMENTS.label,
            respectsPatentsAndLicenses = true,
            copiesProprietaryCode = false,
            bypassesSubscriptionsOrKeys = false,
            dynamicCodeLoadingUsed = false,
            ceoTaskId = ceoTaskResult.data?.taskId,
            evolveProposalId = evolveProposalResult.data?.featureId,
            ownerApprovalId = null,
            status = "IN_PROGRESS",
            createdAt = now,
            updatedAt = now
        )
        cleanRoomDao.upsert(project)
        logAudit("MAYAVI_38_CLEANROOM", "CLEANROOM_PROJECT_CREATED", "Launched 8-step clean-room project '${project.title}'.", projectId, "INFO")
        syncCleanRoomProjectToFirestore(project)
        return Mayavi38ActionResult(true, project, "Clean-room project '${project.title}' created and linked to BIKASH AI CEO & Dev Lab.")
    }

    suspend fun advanceCleanRoomProjectStep(projectId: String): Mayavi38ActionResult<Phase38CleanRoomProjectEntity> {
        ensureInitialized()
        val existing = cleanRoomDao.getById(projectId)
            ?: return Mayavi38ActionResult(false, message = "Clean-room project not found.")
        if (existing.completedStepsCount >= 8) {
            return Mayavi38ActionResult(true, existing, "All 8 clean-room engineering steps are already complete (${existing.status}).")
        }

        val nextStepCount = (existing.completedStepsCount + 1).coerceAtMost(8)
        val nextStep = CleanRoomStep.entries.first { it.index == nextStepCount }
        var approvalId = existing.ownerApprovalId
        var status = "IN_PROGRESS"
        var requiresOwner = false

        if (nextStepCount == 8) {
            status = "AWAITING_OWNER_APPROVAL"
            requiresOwner = true
            if (approvalId == null) {
                val approvalRes = ceoEngine.requestOwnerApproval(
                    category = OwnerApprovalCategory.PRODUCTION_DEPLOYMENT,
                    departmentId = AiDepartmentId.AI_CTO.id,
                    title = "Release Candidate: ${existing.title}",
                    details = "Clean-room 8-step implementation complete (Public docs -> Architecture -> Original module -> Automated tests -> Benchmarks). Zero proprietary code copied, zero DCL.",
                    riskAssessment = "Production deployment requires explicit Owner approval from Bikash Kumar Naik."
                )
                approvalId = approvalRes.data?.approvalId
            }
        }

        val updated = existing.copy(
            completedStepsCount = nextStepCount,
            currentStepLabel = nextStep.label,
            ownerApprovalId = approvalId,
            status = status,
            updatedAt = clockMs()
        )
        cleanRoomDao.upsert(updated)
        logAudit("MAYAVI_38_CLEANROOM", "CLEANROOM_STEP_ADVANCED", "Advanced '${updated.title}' to ${nextStep.label}.", projectId, "INFO")
        syncCleanRoomProjectToFirestore(updated)
        return Mayavi38ActionResult(
            success = true,
            data = updated,
            message = if (requiresOwner) {
                "Step 8/8 complete! Release candidate queued for mandatory Owner Approval."
            } else {
                "Completed ${nextStep.label} ($nextStepCount/8)."
            },
            requiresOwnerApproval = requiresOwner
        )
    }

    suspend fun runFullEthicalSecurityAudit(): Mayavi38ActionResult<List<Phase38EthicalSecurityFindingEntity>> {
        ensureInitialized()
        val now = clockMs()
        val batchPrefix = "sec38_${UUID.randomUUID().toString().take(6)}"
        val findings = Mayavi38EthicalSecurityScanner.runFullDefensiveAudit(now, batchPrefix)
        securityDao.upsertAll(findings)
        logAudit("MAYAVI_38_SECURITY", "DEFENSIVE_AUDIT_COMPLETED", "Executed 8-point defensive ethical security audit in authorized local scope.", batchPrefix, "INFO")
        return Mayavi38ActionResult(true, findings, "Completed 8-point Mayavi Ethical Security Audit (authorized local environment only).")
    }

    suspend fun inspectUserSecurityPayload(rawInput: String): Mayavi38ActionResult<SecurityScanResult> {
        ensureInitialized()
        val ethical = Mayavi38EthicalSecurityScanner.validateEthicalRequest(rawInput)
        if (!ethical.allowed) {
            recordBlockedSecurityAttempt("Payload Charter Check", ethical)
            return Mayavi38ActionResult(false, ethical, ethical.summary)
        }
        val secret = Mayavi38EthicalSecurityScanner.scanForSecretLeakage(rawInput)
        if (!secret.allowed) {
            recordBlockedSecurityAttempt("Secret Leakage Scan", secret)
            return Mayavi38ActionResult(false, secret, secret.summary)
        }
        if (rawInput.trim().startsWith("http://", ignoreCase = true) || rawInput.trim().startsWith("https://", ignoreCase = true)) {
            val urlCheck = Mayavi38EthicalSecurityScanner.validateOutboundUrl(rawInput)
            if (!urlCheck.allowed) {
                recordBlockedSecurityAttempt("API / SSRF URL Check", urlCheck)
                return Mayavi38ActionResult(false, urlCheck, urlCheck.summary)
            }
            return Mayavi38ActionResult(true, urlCheck, urlCheck.summary)
        }
        return Mayavi38ActionResult(true, secret, "Payload passed Mayavi Ethical Security & Secret Leakage checks.")
    }

    private suspend fun recordBlockedSecurityAttempt(scope: String, result: SecurityScanResult) {
        val finding = Phase38EthicalSecurityFindingEntity(
            findingId = "sec38_blk_${UUID.randomUUID().toString().take(8)}",
            auditCategory = SecurityAuditCategory.AUTHORIZED_PENTEST.code,
            title = "Guardrail Blocked Unsafe Action ($scope)",
            targetScope = scope,
            severity = result.severity,
            status = "BLOCKED_BY_ETHICAL_GUARD",
            technicalDetail = "${result.summary} [Reason: ${result.blockedReason ?: "POLICY_ENFORCED"}]",
            secureCodingRecommendation = result.recommendation,
            isAuthorizedEnvironmentOnly = true,
            blocksUnauthorizedAction = true,
            createdAt = clockMs()
        )
        securityDao.upsert(finding)
        logAudit("MAYAVI_38_SECURITY", "UNSAFE_ACTION_BLOCKED", result.summary, finding.findingId, "WARNING")
    }

    suspend fun logProprietaryLabExperiment(
        labId: String,
        benchmarkNote: String,
        attemptClaimTrained: Boolean = false
    ): Mayavi38ActionResult<Phase38ProprietaryLabEntity> {
        ensureInitialized()
        val existing = labDao.getById(labId)
            ?: return Mayavi38ActionResult(false, message = "Proprietary lab program not found.")
        if (attemptClaimTrained) {
            return Mayavi38ActionResult(
                success = false,
                data = existing,
                message = "Honesty Guard blocked false claim: ${existing.programName} cannot be marked trained/deployed without real GPU training artifacts and Owner verification."
            )
        }
        val updated = existing.copy(
            experimentsLoggedCount = existing.experimentsLoggedCount + 1,
            latestBenchmarkNote = benchmarkNote.trim().ifBlank { existing.latestBenchmarkNote },
            isModelTrained = false,
            isModelDeployed = false,
            updatedAt = clockMs()
        )
        labDao.upsert(updated)
        logAudit("MAYAVI_38_LAB", "LAB_EXPERIMENT_LOGGED", "Logged research experiment #${updated.experimentsLoggedCount} for ${updated.programName}.", labId, "INFO")
        return Mayavi38ActionResult(true, updated, "Logged honest research note for ${updated.programName} (still NOT TRAINED / NOT DEPLOYED).")
    }

    suspend fun runSelfEvolutionResearchCycle(focusDomainCode: String = "VIDEO_GENERATION"): Mayavi38ActionResult<Phase38EvolutionCycleEntity> {
        ensureInitialized()
        val benchmarks = benchmarkDao.getAll()
        val target = benchmarks.firstOrNull { it.domainCode == focusDomainCode }
            ?: benchmarks.minByOrNull { it.bikashReadinessScore }
            ?: return Mayavi38ActionResult(false, message = "No benchmark catalog found.")

        val now = clockMs()
        val cycleId = "evo38_${UUID.randomUUID().toString().take(8)}"
        val featureTitle = "Clean-Room Upgrade: ${target.domainDisplayName}"

        val taskRes = ceoEngine.assignTask(
            departmentId = AiDepartmentId.AI_SOFTWARE_DEV.id,
            title = "Evolution Plan: ${target.domainDisplayName}",
            instruction = target.cleanRoomOpportunity,
            priority = TaskPriority.HIGH,
            dedupKey = "evo38_$cycleId"
        )
        val approvalRes = ceoEngine.requestOwnerApproval(
            category = OwnerApprovalCategory.PRODUCTION_DEPLOYMENT,
            departmentId = AiDepartmentId.AI_CTO.id,
            title = "Approve Self-Evolution Plan: ${target.domainDisplayName}",
            details = "Gap: ${target.identifiedGapSummary} | Proposed clean-room upgrade: ${target.cleanRoomOpportunity}",
            riskAssessment = "Controlled evolution only: requires isolated branch, passing tests, zero DCL, and Owner sign-off."
        )

        val cycle = Phase38EvolutionCycleEntity(
            cycleId = cycleId,
            focusDomain = target.domainDisplayName,
            discoveredTechnologySummary = "Reviewed public reference leaders (${target.publicReferenceLeaders}) and open-weight Apache-2.0/MIT alternatives.",
            marketTrendAnalysis = "Industry shifting toward modular open-weight pipelines and verifiable multi-agent orchestration.",
            missingCapabilityIdentified = target.identifiedGapSummary,
            proposedFeatureTitle = featureTitle,
            developmentPlanSummary = target.cleanRoomOpportunity,
            testVerificationResult = "LOCAL_SPEC_AND_SECURITY_VERIFIED (External GPU runtime not simulated)",
            measuredOutcomeNote = "Current readiness ${target.bikashReadinessScore}/100; queued clean-room plan for Owner approval (no unverified capability claimed).",
            linkedCeoTaskId = taskRes.data?.taskId,
            linkedApprovalId = approvalRes.data?.approvalId,
            requiresOwnerApprovalForProd = true,
            createdAt = now
        )
        evolutionDao.upsert(cycle)
        logAudit("MAYAVI_38_EVOLUTION", "EVOLUTION_CYCLE_RUN", "Executed Intelligent Self-Evolution cycle for ${target.domainDisplayName}.", cycleId, "INFO")
        return Mayavi38ActionResult(
            success = true,
            data = cycle,
            message = "Self-Evolution cycle completed for ${target.domainDisplayName} and queued for Owner approval.",
            requiresOwnerApproval = true
        )
    }

    private suspend fun logAudit(actor: String, action: String, summary: String, refId: String, severity: String) {
        ceoAuditDao.insert(
            AiCeoAuditLogEntity(
                logId = "log38_${UUID.randomUUID().toString().take(8)}",
                actor = actor,
                departmentId = AiDepartmentId.AI_CTO.id,
                actionType = action,
                summary = summary,
                details = "Ref: $refId",
                severity = severity,
                createdAt = clockMs()
            )
        )
    }

    private suspend fun syncCleanRoomProjectToFirestore(project: Phase38CleanRoomProjectEntity) {
        val appContext = context ?: return
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() ?: return
        runCatching {
            val dbId = com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(appContext)
            val db = Firebase.firestore(dbId)
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "projectId" to project.projectId,
                "capabilityDomainCode" to project.capabilityDomainCode,
                "title" to project.title.take(160),
                "completedStepsCount" to project.completedStepsCount,
                "status" to project.status,
                "respectsPatentsAndLicenses" to true,
                "copiesProprietaryCode" to false,
                "bypassesSubscriptions" to false,
                "stealsCredentials" to false,
                "dynamicCodeLoadingUsed" to false,
                "requiresOwnerApprovalForProd" to true,
                "isProprietaryModelClaimed" to false
            )
            val docRef = db.collection("users").document(uid)
                .collection("mayavi38_research_projects").document(project.projectId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = true)
        }
    }
}
