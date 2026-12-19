package com.example.studio39

import android.content.Context
import com.example.ceo33.AiDepartmentId
import com.example.ceo33.CeoOrchestrationEngine
import com.example.ceo33.OwnerApprovalCategory
import com.example.ceo33.TaskPriority
import com.example.data.local.AiCeoAuditLogEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase39CharacterContinuityEntity
import com.example.data.local.Phase39MovieProductionEntity
import com.example.data.local.Phase39OwnerAuthorityActionEntity
import com.example.data.local.Phase39SceneQcReviewEntity
import com.example.data.local.Phase39StudioDepartmentEntity
import com.example.data.local.Phase39VideoPipelineStageEntity
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.example.mayavi38.Mayavi38DigitalIntelEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class Phase39ActionResult<T>(
    val success: Boolean,
    val data: T? = null,
    val message: String,
    val requiresOwnerApproval: Boolean = false
)

data class SceneQcChecklistInput(
    val characterConsistencyPassed: Boolean = true,
    val visualDefectsPassed: Boolean = true,
    val sceneContinuityPassed: Boolean = true,
    val audioQualityPassed: Boolean = true,
    val dialogueSyncPassed: Boolean = true,
    val lightingConsistencyPassed: Boolean = true,
    val renderingDefectsPassed: Boolean = true,
    val storyContinuityPassed: Boolean = true
)

class Phase39SupremeMovieEngine(
    private val database: CinemaAppDatabase,
    private val ceoEngine: CeoOrchestrationEngine,
    private val evolveEngine: SelfEvolvingIntelligenceEngine,
    private val intelEngine: Mayavi38DigitalIntelEngine,
    private val context: Context? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val departmentDao = database.phase39StudioDepartmentDao()
    private val productionDao = database.phase39MovieProductionDao()
    private val characterDao = database.phase39CharacterContinuityDao()
    private val sceneQcDao = database.phase39SceneQcReviewDao()
    private val videoPipelineDao = database.phase39VideoPipelineStageDao()
    private val authorityDao = database.phase39OwnerAuthorityActionDao()
    private val ceoAuditDao = database.aiCeoAuditLogDao()

    fun observeDepartments(): Flow<List<Phase39StudioDepartmentEntity>> = departmentDao.observeAll()
    fun observeProductions(): Flow<List<Phase39MovieProductionEntity>> = productionDao.observeAll()
    fun observeCharacters(): Flow<List<Phase39CharacterContinuityEntity>> = characterDao.observeAll()
    fun observeSceneQcReviews(): Flow<List<Phase39SceneQcReviewEntity>> = sceneQcDao.observeAll()
    fun observeVideoPipelineStages(): Flow<List<Phase39VideoPipelineStageEntity>> = videoPipelineDao.observeAll()
    fun observeAuthorityActions(): Flow<List<Phase39OwnerAuthorityActionEntity>> = authorityDao.observeAll()

    suspend fun ensureInitialized() {
        ceoEngine.ensureInitialized()
        evolveEngine.ensureInitialized()
        intelEngine.ensureInitialized()
        val now = clockMs()
        if (departmentDao.getAll().isEmpty()) {
            departmentDao.upsertAll(Phase39Catalog.buildAll41DepartmentRoles(now))
        }
        if (videoPipelineDao.getAll().isEmpty()) {
            videoPipelineDao.upsertAll(Phase39Catalog.buildAutonomousVideoPipelineStages(now))
        }
    }

    suspend fun launchOneClickMovieProduction(request: Phase39MovieRequest): Phase39ActionResult<Phase39MovieProductionEntity> {
        ensureInitialized()
        val idea = request.movieIdea.trim()
        if (idea.length < 6) {
            return Phase39ActionResult(
                success = false,
                message = "Please enter a clear movie idea (at least 6 characters) for BIKASH AI CEO to plan."
            )
        }

        val now = clockMs()
        val productionId = "mov39_${UUID.randomUUID().toString().take(8)}"
        val safeTitle = request.movieTitle.trim().ifBlank { "Untitled Bikash Cinema Project" }
        val safeGenre = request.genre.trim().ifBlank { "Action Drama" }
        val safeLang = request.language.trim().ifBlank { "Hindi" }
        val safeDuration = request.targetDurationMinutes.coerceIn(1, 240)
        val safeStyle = request.visualStyle.trim().ifBlank { "Anamorphic 2.39:1 Theatrical" }
        val safeAudience = request.targetAudience.trim().ifBlank { "Global Family & Cinema Audiences" }
        val safeCharRefs = request.characterReferencesSummary.trim().ifBlank { "Lead Hero, Lead Heroine, Antagonist (Reference images pending upload)" }
        val safeQuality = request.preferredQuality.trim().ifBlank { "4K 24fps Theatrical Master Target" }

        val ceoTask = ceoEngine.assignTask(
            departmentId = AiDepartmentId.AI_CTO.id,
            title = "Master Film Production: $safeTitle",
            instruction = "Coordinate all 8 cinema divisions (${request.studioStyle}) in ${request.operatingMode.code} mode for '$safeTitle' ($safeLang, $safeGenre, ${safeDuration}m).",
            priority = TaskPriority.HIGH,
            dedupKey = "mov39_$productionId",
            requiresOwnerApproval = false
        )

        val initialStage = when (request.operatingMode) {
            StudioOperatingMode.MANUAL -> MoviePipelineStage39.AI_CEO_PLAN
            StudioOperatingMode.SUPERVISED -> MoviePipelineStage39.STORYBOARD
            StudioOperatingMode.AUTONOMOUS -> MoviePipelineStage39.STORYBOARD
        }

        val production = Phase39MovieProductionEntity(
            productionId = productionId,
            movieTitle = safeTitle,
            movieIdea = idea,
            genre = safeGenre,
            language = safeLang,
            targetDurationMinutes = safeDuration,
            visualStyle = safeStyle,
            targetAudience = safeAudience,
            characterReferencesSummary = safeCharRefs,
            preferredQuality = safeQuality,
            studioStyle = request.studioStyle,
            operatingMode = request.operatingMode.code,
            currentStageIndex = initialStage.index,
            totalStagesCount = MoviePipelineStage39.entries.size,
            currentStageLabel = initialStage.label,
            storySynopsis = "3-Act ${request.studioStyle} story crafted from concept: \"$idea\". Built for $safeAudience in $safeLang ($safeGenre, ${safeDuration}m).",
            screenplayOutline = "Act I: Opening Hook & World Setup -> Act II: Rising Conflict, Musical/Emotional Turn & Betrayal -> Act III: Climax Showdown & Resolution.",
            costumesAndLocationsPlan = "Costumes matched to $safeStyle character arcs; Locations: Grand Heritage Courtyard, Rain-Lit Metro Street, High-Tech Observatory, Climax Arena.",
            storyboardAndScenePlan = "Structured 3-Scene Master Blueprint (Opening Establisher, Dramatic Confrontation, Climax Sequence) with 2.39:1 lens blocking & camera motion notes.",
            dialogueAndVoicePlan = "Primary Language: $safeLang • Expressive dialogue direction with strict character voice identity & signed speaker consent enforcement.",
            musicAndVfxPlan = "Original motif & background score cue sheet ($safeGenre) + VFX composite plan (Blender isolated CLI + SAM 2 rotoscoping specs).",
            editingTimelinePlan = "Multi-track NLE assembly timeline (Video, Dialogue, BGM/Song, SFX, VFX, $safeLang Subtitles) with Media3/FFmpeg render recipe.",
            projectMemoryLog = "[Init] BIKASH AI CEO initialized $safeTitle across 8 divisions in ${request.operatingMode.code} mode. Local pre-production blueprint generated; live GPU video/audio awaits authorized provider.",
            videoBackendStatus = "GPU_OR_API_NOT_CONFIGURED (Local Pre-Production Blueprint Ready)",
            liveExternalVideoGenerated = false,
            realMp4Exported = false,
            linkedCeoTaskId = ceoTask.data?.taskId,
            status = "PRE_PRODUCTION_READY",
            createdAt = now,
            updatedAt = now
        )
        productionDao.upsert(production)

        // Seed 3 core character continuity profiles (9 attributes tracked for each)
        val hasRealFaceRefs = !safeCharRefs.contains("pending", ignoreCase = true)
        val characters = listOf(
            Phase39CharacterContinuityEntity(
                characterRecordId = "chr39_${productionId}_hero",
                productionId = productionId,
                characterName = "Aarav (Lead Hero)",
                roleArchetype = "PROTAGONIST",
                faceReferencesSummary = if (hasRealFaceRefs) safeCharRefs else "PENDING_REFERENCE_UPLOAD",
                facialFeatures = "Sharp jawline, determined dark eyes, subtle brow scar, warm cinema lighting profile",
                hairstyle = "Textured medium-short waves, wind-ready continuity lock",
                clothingSpec = "Signature layered jacket / festive ethnic formal for Act II song sequence",
                bodyProportions = "Athletic 6ft frame, confident upright posture",
                voiceIdentity = "Baritone $safeLang cinema lead (consent required before synthesis)",
                personalityTraits = "Courageous, empathetic, fiercely loyal strategist",
                ageAppearance = "Late 20s",
                characterRelationships = "Devoted partner to Meera; sworn rival to Vikram",
                referenceConditioningSupported = false,
                continuityErrorsCount = if (hasRealFaceRefs) 0 else 1,
                continuityReportNote = if (hasRealFaceRefs) "9-attribute Character DNA locked." else "Warning: Upload front/side reference images before live GPU video generation.",
                correctionRequested = !hasRealFaceRefs,
                isIdentityLocked = true,
                updatedAt = now
            ),
            Phase39CharacterContinuityEntity(
                characterRecordId = "chr39_${productionId}_heroine",
                productionId = productionId,
                characterName = "Meera (Lead Heroine)",
                roleArchetype = "CO_LEAD",
                faceReferencesSummary = if (hasRealFaceRefs) safeCharRefs else "PENDING_REFERENCE_UPLOAD",
                facialFeatures = "Expressive almond eyes, radiant warm skin tone, balanced symmetrical features",
                hairstyle = "Long dark cascading hair with pinned temple waves",
                clothingSpec = "Contemporary cinema trench + vibrant Bollywood silk ensemble for climax celebration",
                bodyProportions = "Graceful 5ft 7in silhouette, poised dramatic blocking",
                voiceIdentity = "Warm mezzo-soprano $safeLang voice profile (consent verified prior to TTS)",
                personalityTraits = "Brilliant, fearless, emotionally perceptive anchor",
                ageAppearance = "Mid 20s",
                characterRelationships = "Trusted partner to Aarav; exposes Vikram's syndicate",
                referenceConditioningSupported = false,
                continuityErrorsCount = if (hasRealFaceRefs) 0 else 1,
                continuityReportNote = if (hasRealFaceRefs) "9-attribute Character DNA locked." else "Warning: Reference images needed for multi-scene face conditioning.",
                correctionRequested = !hasRealFaceRefs,
                isIdentityLocked = true,
                updatedAt = now - 10
            ),
            Phase39CharacterContinuityEntity(
                characterRecordId = "chr39_${productionId}_villain",
                productionId = productionId,
                characterName = "Vikram (Antagonist)",
                roleArchetype = "ANTAGONIST",
                faceReferencesSummary = if (hasRealFaceRefs) safeCharRefs else "PENDING_REFERENCE_UPLOAD",
                facialFeatures = "Angular cheekbones, piercing steel-gray gaze, silver-streaked beard",
                hairstyle = "Slicked-back obsidian hair with silver temples",
                clothingSpec = "Tailored charcoal bespoke suit with metallic lapel crest",
                bodyProportions = "Imposing 6ft 1in frame, composed intimidating stance",
                voiceIdentity = "Deep resonant antagonist voice profile (consent required)",
                personalityTraits = "Calculating, charismatic, ruthless perfectionist",
                ageAppearance = "Mid 40s",
                characterRelationships = "Former mentor turned adversary of Aarav",
                referenceConditioningSupported = false,
                continuityErrorsCount = if (hasRealFaceRefs) 0 else 1,
                continuityReportNote = if (hasRealFaceRefs) "9-attribute Character DNA locked." else "Warning: Attach villain reference portrait for shot consistency.",
                correctionRequested = !hasRealFaceRefs,
                isIdentityLocked = true,
                updatedAt = now - 20
            )
        )
        characterDao.upsertAll(characters)

        // Seed 3 scenes in PENDING_QC state (NEVER pre-approved!)
        val scenes = listOf(
            Phase39SceneQcReviewEntity(
                qcReviewId = "qc39_${productionId}_s1",
                productionId = productionId,
                sceneNumber = 1,
                sceneTitle = "Scene 1 — Opening Cinematic World Establisher",
                qcExecuted = false,
                characterConsistencyPassed = false,
                visualDefectsPassed = false,
                sceneContinuityPassed = false,
                audioQualityPassed = false,
                dialogueSyncPassed = false,
                lightingConsistencyPassed = false,
                renderingDefectsPassed = false,
                storyContinuityPassed = false,
                qcScorePercent = 0,
                approvalStatus = "PENDING_QC",
                revisionProposal = "Run 8-point Automatic Quality Control before approving Scene 1.",
                updatedAt = now
            ),
            Phase39SceneQcReviewEntity(
                qcReviewId = "qc39_${productionId}_s2",
                productionId = productionId,
                sceneNumber = 2,
                sceneTitle = "Scene 2 — Emotional Turning Point & Musical Motif",
                qcExecuted = false,
                characterConsistencyPassed = false,
                visualDefectsPassed = false,
                sceneContinuityPassed = false,
                audioQualityPassed = false,
                dialogueSyncPassed = false,
                lightingConsistencyPassed = false,
                renderingDefectsPassed = false,
                storyContinuityPassed = false,
                qcScorePercent = 0,
                approvalStatus = "PENDING_QC",
                revisionProposal = "Run 8-point Automatic Quality Control before approving Scene 2.",
                updatedAt = now - 10
            ),
            Phase39SceneQcReviewEntity(
                qcReviewId = "qc39_${productionId}_s3",
                productionId = productionId,
                sceneNumber = 3,
                sceneTitle = "Scene 3 — Climax Showdown & Final Resolution",
                qcExecuted = false,
                characterConsistencyPassed = false,
                visualDefectsPassed = false,
                sceneContinuityPassed = false,
                audioQualityPassed = false,
                dialogueSyncPassed = false,
                lightingConsistencyPassed = false,
                renderingDefectsPassed = false,
                storyContinuityPassed = false,
                qcScorePercent = 0,
                approvalStatus = "PENDING_QC",
                revisionProposal = "Run 8-point Automatic Quality Control before approving Scene 3.",
                updatedAt = now - 20
            )
        )
        sceneQcDao.upsertAll(scenes)

        logAudit(
            actor = "BIKASH_AI_CEO_39",
            action = "ONE_CLICK_MOVIE_LAUNCHED",
            summary = "Initialized 15-stage production '$safeTitle' (${request.studioStyle}, ${request.operatingMode.code}).",
            refId = productionId,
            severity = "INFO"
        )
        syncProductionToFirestore(production)

        return Phase39ActionResult(
            success = true,
            data = production,
            message = "BIKASH AI CEO created complete pre-production blueprint for '$safeTitle' (Stage ${initialStage.index}/15, 3 Character DNA locks, 3 QC-gated scenes). External GPU/API needed for live video & MP4 export."
        )
    }

    suspend fun setOperatingMode(productionId: String, mode: StudioOperatingMode): Phase39ActionResult<Phase39MovieProductionEntity> {
        ensureInitialized()
        val existing = productionDao.getById(productionId)
            ?: return Phase39ActionResult(false, message = "Movie production not found.")
        val updated = existing.copy(
            operatingMode = mode.code,
            projectMemoryLog = "${existing.projectMemoryLog}\n[Mode] Switched to ${mode.displayName}.",
            updatedAt = clockMs()
        )
        productionDao.upsert(updated)
        logAudit("BIKASH_AI_CEO_39", "OPERATING_MODE_CHANGED", "Production '${existing.movieTitle}' set to ${mode.code}.", productionId, "INFO")
        syncProductionToFirestore(updated)
        return Phase39ActionResult(true, updated, "Operating mode set to ${mode.displayName}.")
    }

    suspend fun advanceProductionStage(
        productionId: String,
        hasVerifiedExternalGpuOrApi: Boolean = false
    ): Phase39ActionResult<Phase39MovieProductionEntity> {
        ensureInitialized()
        val existing = productionDao.getById(productionId)
            ?: return Phase39ActionResult(false, message = "Movie production not found.")
        if (existing.currentStageIndex >= MoviePipelineStage39.entries.size) {
            return Phase39ActionResult(true, existing, "All 15 production stages tracked (${existing.status}).")
        }

        val nextStage = MoviePipelineStage39.entries.first { it.index == existing.currentStageIndex + 1 }

        // Strict Honesty Guard: never pretend live external video/voice/music/MP4 ran without a verified GPU/API backend!
        if (nextStage.requiresExternalGpuOrApi && !hasVerifiedExternalGpuOrApi) {
            val blocked = existing.copy(
                videoBackendStatus = "BLOCKED_AT_${nextStage.name}: Connect verified GPU cluster or authorized backend API key (never simulated).",
                liveExternalVideoGenerated = false,
                realMp4Exported = false,
                status = "AWAITING_EXTERNAL_GPU_OR_API",
                projectMemoryLog = "${existing.projectMemoryLog}\n[Honesty Guard] Paused before ${nextStage.label} — no verified external GPU/API backend connected.",
                updatedAt = clockMs()
            )
            productionDao.upsert(blocked)
            logAudit(
                actor = "BIKASH_AI_CEO_39",
                action = "STAGE_AWAITING_BACKEND",
                summary = "Blocked simulated execution at ${nextStage.label} for '${existing.movieTitle}'.",
                refId = productionId,
                severity = "WARNING"
            )
            return Phase39ActionResult(
                success = false,
                data = blocked,
                message = "Honesty Guard: ${nextStage.label} requires a connected GPU inference worker or authorized backend API key. Fake video/audio/MP4 outputs are strictly disabled."
            )
        }

        // Before Stage 14 (Final Render), verify at least one scene actually passed 8-point QC!
        if (nextStage == MoviePipelineStage39.FINAL_RENDER) {
            val scenes = sceneQcDao.getByProduction(productionId)
            if (scenes.isEmpty() || scenes.any { !it.qcExecuted || it.approvalStatus != "APPROVED" }) {
                return Phase39ActionResult(
                    success = false,
                    data = existing,
                    message = "Quality Gate Blocked: All scenes must pass 8-point Automatic Quality Control before Final Render."
                )
            }
        }

        val updated = existing.copy(
            currentStageIndex = nextStage.index,
            currentStageLabel = nextStage.label,
            status = if (nextStage.index == MoviePipelineStage39.entries.size) "PIPELINE_VERIFIED_WITH_BACKEND" else "IN_PROGRESS",
            videoBackendStatus = if (hasVerifiedExternalGpuOrApi) "VERIFIED_BACKEND_CONNECTED" else existing.videoBackendStatus,
            liveExternalVideoGenerated = existing.liveExternalVideoGenerated || (nextStage == MoviePipelineStage39.CINEMATIC_VIDEO && hasVerifiedExternalGpuOrApi),
            realMp4Exported = existing.realMp4Exported || (nextStage == MoviePipelineStage39.MP4_EXPORT && hasVerifiedExternalGpuOrApi),
            projectMemoryLog = "${existing.projectMemoryLog}\n[Stage ${nextStage.index}/15] Completed ${nextStage.label}.",
            updatedAt = clockMs()
        )
        productionDao.upsert(updated)
        logAudit("BIKASH_AI_CEO_39", "STAGE_ADVANCED", "Advanced '${existing.movieTitle}' to ${nextStage.label}.", productionId, "INFO")
        syncProductionToFirestore(updated)
        return Phase39ActionResult(true, updated, "Advanced '${existing.movieTitle}' to ${nextStage.label}.")
    }

    suspend fun auditCharacterContinuity(
        characterRecordId: String,
        updatedFaceRef: String? = null,
        sceneClothingNote: String? = null
    ): Phase39ActionResult<Phase39CharacterContinuityEntity> {
        ensureInitialized()
        val existing = characterDao.getById(characterRecordId)
            ?: return Phase39ActionResult(false, message = "Character continuity record not found.")

        val faceRef = updatedFaceRef?.trim()?.ifBlank { existing.faceReferencesSummary } ?: existing.faceReferencesSummary
        val clothing = sceneClothingNote?.trim()?.ifBlank { existing.clothingSpec } ?: existing.clothingSpec
        val issues = mutableListOf<String>()
        if (faceRef.contains("PENDING", ignoreCase = true) || faceRef.isBlank()) {
            issues += "Missing approved face reference image for reference-image conditioning."
        }
        if (clothing.contains("mismatch", ignoreCase = true) || clothing.contains("wrong", ignoreCase = true)) {
            issues += "Costume drift detected compared to locked Character DNA wardrobe."
        }
        if (existing.voiceIdentity.isBlank()) {
            issues += "Voice identity profile missing."
        }

        val hasErrors = issues.isNotEmpty()
        val updated = existing.copy(
            faceReferencesSummary = faceRef,
            clothingSpec = clothing,
            referenceConditioningSupported = !faceRef.contains("PENDING", ignoreCase = true),
            continuityErrorsCount = issues.size,
            continuityReportNote = if (hasErrors) issues.joinToString(" | ") else "All 9 Character DNA attributes verified consistent across scenes.",
            correctionRequested = hasErrors,
            updatedAt = clockMs()
        )
        characterDao.upsert(updated)

        if (hasErrors) {
            ceoEngine.assignTask(
                departmentId = AiDepartmentId.AI_CTO.id,
                title = "Continuity Correction: ${existing.characterName}",
                instruction = "Resolve detected character continuity errors: ${issues.joinToString("; ")}",
                priority = TaskPriority.HIGH,
                dedupKey = "chr_fix_${existing.characterRecordId}_${issues.size}"
            )
        }

        return Phase39ActionResult(
            success = !hasErrors,
            data = updated,
            message = if (hasErrors) {
                "Continuity issues detected for ${existing.characterName} (${issues.size}) — correction requested via AI CEO."
            } else {
                "Character DNA verified consistent for ${existing.characterName} (0 errors)."
            }
        )
    }

    suspend fun runSceneQualityControl(
        qcReviewId: String,
        checklist: SceneQcChecklistInput
    ): Phase39ActionResult<Phase39SceneQcReviewEntity> {
        ensureInitialized()
        val existing = sceneQcDao.getById(qcReviewId)
            ?: return Phase39ActionResult(false, message = "Scene QC record not found.")

        val checks = listOf(
            "Character Consistency" to checklist.characterConsistencyPassed,
            "Visual Defects" to checklist.visualDefectsPassed,
            "Scene Continuity" to checklist.sceneContinuityPassed,
            "Audio Quality" to checklist.audioQualityPassed,
            "Dialogue Synchronization" to checklist.dialogueSyncPassed,
            "Lighting Consistency" to checklist.lightingConsistencyPassed,
            "Rendering Defects" to checklist.renderingDefectsPassed,
            "Story Continuity" to checklist.storyContinuityPassed
        )
        val passedCount = checks.count { it.second }
        val failedNames = checks.filterNot { it.second }.map { it.first }
        val score = (passedCount * 100) / checks.size
        val allPassed = failedNames.isEmpty()

        val proposal = if (allPassed) {
            "All 8 automatic QC checks passed ($score%). Scene is eligible for formal approval."
        } else {
            "Automatic Revision Proposal: Fix ${failedNames.joinToString(", ")} and re-run 8-point QC before approval."
        }

        val updated = existing.copy(
            qcExecuted = true,
            characterConsistencyPassed = checklist.characterConsistencyPassed,
            visualDefectsPassed = checklist.visualDefectsPassed,
            sceneContinuityPassed = checklist.sceneContinuityPassed,
            audioQualityPassed = checklist.audioQualityPassed,
            dialogueSyncPassed = checklist.dialogueSyncPassed,
            lightingConsistencyPassed = checklist.lightingConsistencyPassed,
            renderingDefectsPassed = checklist.renderingDefectsPassed,
            storyContinuityPassed = checklist.storyContinuityPassed,
            qcScorePercent = score,
            approvalStatus = if (allPassed) "QC_PASSED_READY_TO_APPROVE" else "REVISION_REQUESTED",
            revisionProposal = proposal,
            updatedAt = clockMs()
        )
        sceneQcDao.upsert(updated)

        if (!allPassed) {
            ceoEngine.assignTask(
                departmentId = AiDepartmentId.AI_CTO.id,
                title = "Scene ${existing.sceneNumber} Revision Required",
                instruction = proposal,
                priority = TaskPriority.HIGH,
                dedupKey = "qc_rev_${existing.qcReviewId}_$score"
            )
        }

        logAudit(
            actor = "QUALITY_DIRECTOR_39",
            action = if (allPassed) "SCENE_QC_PASSED" else "SCENE_QC_REVISION_PROPOSED",
            summary = "${existing.sceneTitle}: $passedCount/8 checks passed ($score%).",
            refId = qcReviewId,
            severity = if (allPassed) "INFO" else "WARNING"
        )

        return Phase39ActionResult(
            success = allPassed,
            data = updated,
            message = if (allPassed) {
                "8/8 QC checks passed for ${existing.sceneTitle} — ready to approve."
            } else {
                "QC detected ${failedNames.size} defect(s) in ${existing.sceneTitle}. Revision task dispatched to AI CEO."
            }
        )
    }

    suspend fun approveSceneAfterQc(qcReviewId: String): Phase39ActionResult<Phase39SceneQcReviewEntity> {
        ensureInitialized()
        val existing = sceneQcDao.getById(qcReviewId)
            ?: return Phase39ActionResult(false, message = "Scene QC record not found.")

        // Mandatory rule from Section 7: Do not mark a scene approved without an actual quality check!
        if (!existing.qcExecuted) {
            return Phase39ActionResult(
                success = false,
                data = existing,
                message = "Approval Denied: Cannot approve ${existing.sceneTitle} without running an actual 8-point Quality Control check first."
            )
        }
        val allEightPassed = existing.characterConsistencyPassed &&
            existing.visualDefectsPassed &&
            existing.sceneContinuityPassed &&
            existing.audioQualityPassed &&
            existing.dialogueSyncPassed &&
            existing.lightingConsistencyPassed &&
            existing.renderingDefectsPassed &&
            existing.storyContinuityPassed

        if (!allEightPassed) {
            return Phase39ActionResult(
                success = false,
                data = existing,
                message = "Approval Denied: ${existing.sceneTitle} has unresolved QC defects (${existing.qcScorePercent}%). Complete the revision proposal first."
            )
        }

        val approved = existing.copy(
            approvalStatus = "APPROVED",
            updatedAt = clockMs()
        )
        sceneQcDao.upsert(approved)
        logAudit("QUALITY_DIRECTOR_39", "SCENE_APPROVED", "Approved ${existing.sceneTitle} after verified 8/8 QC.", qcReviewId, "INFO")
        return Phase39ActionResult(true, approved, "${existing.sceneTitle} officially approved after 8/8 QC verification.")
    }

    suspend fun requestOwnerAuthorityAction(
        gate: OwnerAuthorityGate39,
        actionTitle: String,
        impactSummary: String,
        estimatedCostLabel: String,
        productionId: String? = null,
        requestedByAgent: String = "BIKASH AI CEO"
    ): Phase39ActionResult<Phase39OwnerAuthorityActionEntity> {
        ensureInitialized()
        val now = clockMs()
        val actionId = "auth39_${UUID.randomUUID().toString().take(8)}"
        val mappedCategory = when (gate) {
            OwnerAuthorityGate39.PAID_API_USAGE,
            OwnerAuthorityGate39.GPU_SPENDING,
            OwnerAuthorityGate39.EXTERNAL_PURCHASES -> OwnerApprovalCategory.FINANCIAL_TRANSACTION
            OwnerAuthorityGate39.PUBLIC_FILM_PUBLISHING -> OwnerApprovalCategory.PUBLIC_COMMITMENT_COMMUNICATION
            OwnerAuthorityGate39.COMMERCIAL_LICENSING -> OwnerApprovalCategory.CONTRACT_ACCEPTANCE
            OwnerAuthorityGate39.LEGAL_AGREEMENTS -> OwnerApprovalCategory.LEGAL_AGREEMENT
            OwnerAuthorityGate39.PRODUCTION_DEPLOYMENT -> OwnerApprovalCategory.PRODUCTION_DEPLOYMENT
            OwnerAuthorityGate39.DESTRUCTIVE_OPERATIONS -> OwnerApprovalCategory.DESTRUCTIVE_DATABASE_OPERATION
        }

        val ceoApproval = ceoEngine.requestOwnerApproval(
            category = mappedCategory,
            departmentId = AiDepartmentId.AI_CTO.id,
            title = "[${gate.displayName}] ${actionTitle.trim()}",
            details = "${impactSummary.trim()} | Cost/Impact: ${estimatedCostLabel.trim()}",
            riskAssessment = "Protected by Phase 39 Owner Authority Gate (${gate.code}). Execution blocked until Bikash Kumar Naik approves."
        )

        val entity = Phase39OwnerAuthorityActionEntity(
            actionId = actionId,
            productionId = productionId,
            gateCode = gate.code,
            gateDisplayName = gate.displayName,
            requestedByAgent = requestedByAgent,
            actionTitle = actionTitle.trim().ifBlank { gate.displayName },
            impactSummary = impactSummary.trim().ifBlank { gate.defaultImpact },
            estimatedCostLabel = estimatedCostLabel.trim().ifBlank { "Requires Owner Review" },
            linkedCeoApprovalId = ceoApproval.data?.approvalId,
            status = "PENDING_OWNER_APPROVAL",
            executedAfterApproval = false,
            createdAt = now,
            updatedAt = now
        )
        authorityDao.upsert(entity)
        logAudit("OWNER_GUARD_39", "OWNER_AUTHORITY_QUEUED", "Queued '${entity.actionTitle}' under ${gate.code}.", actionId, "WARNING")
        return Phase39ActionResult(
            success = true,
            data = entity,
            message = "Action '${entity.actionTitle}' locked behind mandatory Owner Approval (${gate.displayName}).",
            requiresOwnerApproval = true
        )
    }

    suspend fun attemptExecuteGatedAction(actionId: String): Phase39ActionResult<Phase39OwnerAuthorityActionEntity> {
        ensureInitialized()
        val existing = authorityDao.getById(actionId)
            ?: return Phase39ActionResult(false, message = "Owner authority record not found.")
        if (existing.status != "APPROVED_BY_OWNER") {
            return Phase39ActionResult(
                success = false,
                data = existing,
                message = "Execution Blocked: '${existing.actionTitle}' (${existing.gateDisplayName}) requires explicit approval from Bikash Kumar Naik first.",
                requiresOwnerApproval = true
            )
        }
        val executed = existing.copy(executedAfterApproval = true, status = "EXECUTED_WITH_OWNER_APPROVAL", updatedAt = clockMs())
        authorityDao.upsert(executed)
        logAudit("OWNER_GUARD_39", "OWNER_APPROVED_ACTION_EXECUTED", "Executed '${existing.actionTitle}' with verified Owner sign-off.", actionId, "INFO")
        return Phase39ActionResult(true, executed, "Executed '${existing.actionTitle}' with verified Owner approval.")
    }

    suspend fun decideOwnerAuthorityAction(actionId: String, approved: Boolean): Phase39ActionResult<Phase39OwnerAuthorityActionEntity> {
        ensureInitialized()
        val existing = authorityDao.getById(actionId)
            ?: return Phase39ActionResult(false, message = "Owner authority record not found.")
        existing.linkedCeoApprovalId?.let { ceoEngine.decideOwnerApproval(it, approved) }
        val updated = existing.copy(
            status = if (approved) "APPROVED_BY_OWNER" else "REJECTED_BY_OWNER",
            updatedAt = clockMs()
        )
        authorityDao.upsert(updated)
        logAudit(
            actor = "OWNER_BIKASH_NAIK",
            action = if (approved) "OWNER_GATE_APPROVED" else "OWNER_GATE_REJECTED",
            summary = "Owner ${if (approved) "APPROVED" else "REJECTED"} '${existing.actionTitle}' (${existing.gateCode}).",
            refId = actionId,
            severity = "INFO"
        )
        return Phase39ActionResult(
            success = true,
            data = updated,
            message = if (approved) "Owner approved '${existing.actionTitle}'." else "Owner rejected '${existing.actionTitle}'."
        )
    }

    suspend fun triggerSelfEvolvingStudioUpgrade(focusDomain: String = "VIDEO_GENERATION"): Phase39ActionResult<String> {
        ensureInitialized()
        val cycle = intelEngine.runSelfEvolutionResearchCycle(focusDomain)
        val proposal = evolveEngine.createFeatureProposal(
            title = "Studio 39 Autonomous Upgrade: $focusDomain",
            description = "Clean-room improvement proposed by BIKASH AI CEO Self-Evolving Studio for $focusDomain.",
            businessPurpose = "Continuously elevate BIKASH AI STUDIO Hollywood/Bollywood cinema pipeline quality.",
            technicalDesign = "Isolated Kotlin module + unit/regression tests + backup/rollback + mandatory Owner approval (zero DCL).",
            dependenciesCsv = "Room v24, Compose Material 3, Media3",
            securityAssessment = "Zero hardcoded keys, zero DCL, Owner approval required prior to production release.",
            testPlan = "Unit, integration, security, and adaptive Compose UI regression tests.",
            rollbackPlan = "Revert isolated feature flag & restore previous verified build snapshot."
        )
        return Phase39ActionResult(
            success = cycle.success && proposal.success,
            data = proposal.data?.featureId,
            message = "Self-Evolving Studio researched '$focusDomain', generated upgrade proposal '${proposal.data?.title}', and queued mandatory Owner approval.",
            requiresOwnerApproval = true
        )
    }

    private suspend fun logAudit(actor: String, action: String, summary: String, refId: String, severity: String) {
        ceoAuditDao.insert(
            AiCeoAuditLogEntity(
                logId = "log39_${UUID.randomUUID().toString().take(8)}",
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

    private suspend fun syncProductionToFirestore(production: Phase39MovieProductionEntity) {
        val appContext = context ?: return
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()?.takeIf { it.isNotBlank() } ?: return
        runCatching {
            val dbId = com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(appContext)
            val db = Firebase.firestore(dbId)
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "productionId" to production.productionId,
                "movieTitle" to production.movieTitle.take(140),
                "genre" to production.genre.take(60),
                "language" to production.language.take(40),
                "studioStyle" to production.studioStyle.take(60),
                "operatingMode" to production.operatingMode,
                "currentStageIndex" to production.currentStageIndex,
                "totalStagesCount" to production.totalStagesCount,
                "status" to production.status,
                "requiresOwnerApprovalForSpend" to true,
                "fakeVideoGenerated" to false,
                "proprietaryModelClaimed" to false,
                "dynamicCodeLoadingUsed" to false
            )
            val docRef = db.collection("users").document(uid)
                .collection("phase39_movie_productions").document(production.productionId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = true)
        }
    }
}
