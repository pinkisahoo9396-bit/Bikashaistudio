package com.example.editor19

import android.content.Context
import android.util.Log
import com.example.data.local.*
import com.example.editor.EditorTimelineClip
import com.example.editor.EditorTrackType
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AiDirectorEditor19"

/**
 * AiDirectorEditingAndContinuityEngine
 *
 * Phase 19 Modules 2 & 8:
 * - AI Director Editing Engine: inspects Story, Screenplay, Characters, Storyboard, Dialogue,
 *   Audio/SFX, VFX, and Timeline to recommend scene order, shot durations, transitions, framing,
 *   emotional pacing, action rhythm, and dialogue sync. Never overwrites user-approved edits!
 * - AI Story Continuity Editor: 9-check narrative, visual, costume, dialogue, location, lighting,
 *   audio & timeline-gap continuity auditor with persisted suggested fixes.
 */
class AiDirectorEditingAndContinuityEngine(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val timelineEngine: FilmEditorTimelineAndSyncEngine
) {
    private val geminiModel by lazy {
        runCatching {
            Firebase.ai.generativeModel(
                modelName = com.example.ai.providers.GeminiModelFallbackPolicy.PRIMARY_MODEL,
                generationConfig = com.google.firebase.ai.type.generationConfig {
                    thinkingConfig = com.google.firebase.ai.type.thinkingConfig {
                        thinkingLevel = com.google.firebase.ai.type.ThinkingLevel.LOW
                    }
                }
            )
        }.getOrNull()
    }

    suspend fun generateDirectorEditRecommendations(
        projectId: String,
        useCloudGemini: Boolean = false
    ): List<DirectorEditSuggestionEntity> = withContext(Dispatchers.IO) {
        val scenes = database.screenplayDao().getScenesDirect(projectId).sortedBy { it.sceneNumber }
        val clips = database.editorTimelineDao().getClipsForProject(projectId)
        val clipMeta = database.phase19ClipMetadataDao().getForProject(projectId).associateBy { it.clipId }
        val shots = database.storyboardDao().getShotsDirect(projectId)
        val dialogues = database.dialogueLineItemDao().getLinesForProject(projectId)
        val audioClips = database.audioTimelineClipDao().getClipsForProject(projectId)
        val vfxItems = database.vfxTimelineItemDao().getForProject(projectId)

        val videoClips = clips.filter { it.trackType == EditorTrackType.MAIN_VIDEO && (it.sceneNumber ?: 0) > 0 }
        val suggestions = mutableListOf<DirectorEditSuggestionEntity>()

        // Optional Firebase AI Logic editorial note if enabled and initialized
        var geminiEditorialNote: String? = null
        if (useCloudGemini && scenes.isNotEmpty() && com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) {
            try {
                val prompt = buildString {
                    appendLine("Act as a master Hollywood film editor. Give one concise pacing tip per scene.")
                    scenes.take(6).forEach {
                        appendLine("Scene ${it.sceneNumber} (${it.timeOfDay}): ${it.sceneTitle} - ${it.emotionalDirection}")
                    }
                }
                val (response, _) = withTimeout(60_000L) {
                    com.example.ai.providers.GeminiResilientExecutor.generateTextWithFallback(prompt)
                }
                geminiEditorialNote = response.text?.take(320)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Gemini optional director pass skipped safely: ${t.message}")
            }
        }

        val aiTag = if (!geminiEditorialNote.isNullOrBlank()) "Firebase AI Logic + Timeline Analyzer" else "Screenplay & Timeline Analyzer"

        scenes.forEachIndexed { idx, scene ->
            val vClip = videoClips.find { it.sceneNumber == scene.sceneNumber }
            val meta = vClip?.let { clipMeta[it.clipId] }
            val isApproved = meta?.isUserApproved == true || meta?.isLocked == true

            val emotionLower = "${scene.emotionalDirection} ${scene.actionDescription}".lowercase()
            val recommendedDurationMs = when {
                emotionLower.contains("chase") || emotionLower.contains("action") || emotionLower.contains("fight") -> 3200L
                emotionLower.contains("grief") || emotionLower.contains("romantic") || emotionLower.contains("quiet") -> 5500L
                else -> 4200L
            }
            val recommendedTransition = when {
                emotionLower.contains("fight") || emotionLower.contains("chase") || emotionLower.contains("explosion") -> Phase19Transition.ACTION_WHIP_PAN
                idx == 0 -> Phase19Transition.FADE_IN
                scene.sceneTransition.contains("MATCH", true) -> Phase19Transition.MATCH_CUT
                else -> Phase19Transition.CROSS_DISSOLVE
            }
            val sceneShots = shots.filter { it.sceneNumber == scene.sceneNumber }
            val hasCloseUp = sceneShots.any { it.cameraAngle.contains("Close", true) }
            val scDlgCount = dialogues.count { it.sceneNumber == scene.sceneNumber }
            val hasVfx = vfxItems.any { it.sceneNumber == scene.sceneNumber }
            val hasAudio = audioClips.any { it.sceneNumber == scene.sceneNumber }

            // 1. Pacing & Transition recommendation
            suggestions += DirectorEditSuggestionEntity(
                projectId = projectId,
                sceneNumber = scene.sceneNumber,
                category = "TRANSITION",
                title = "Scene #${scene.sceneNumber} Transition & Rhythm (${recommendedTransition.displayName})",
                rationale = if (isApproved) {
                    "User edit is APPROVED & LOCKED — AI suggestion held for review only (never overwrites automatically)."
                } else {
                    "Matches '${scene.emotionalDirection}' mood${if (!hasCloseUp) "; consider Close-Up cutaway for dialogue emphasis" else ""}." +
                        (geminiEditorialNote?.let { " AI Note: ${it.take(90)}" } ?: "")
                },
                recommendedValue = "${recommendedTransition.name}|${recommendedDurationMs}",
                targetClipId = vClip?.clipId,
                payloadJson = JSONObject().apply {
                    put("transition", recommendedTransition.name)
                    put("durationMs", recommendedDurationMs)
                    put("framing", if (hasCloseUp) "Wide -> Close-Up Alternation" else "Add Close-Up Beat")
                }.toString(),
                aiSource = aiTag,
                status = if (isApproved) "SKIPPED_APPROVED_EDIT" else "PENDING"
            )

            // 2. Audio / Dialogue / VFX sync hint
            if (scDlgCount > 0 || hasVfx || hasAudio) {
                suggestions += DirectorEditSuggestionEntity(
                    projectId = projectId,
                    sceneNumber = scene.sceneNumber,
                    category = "DIALOGUE_SYNC",
                    title = "Scene #${scene.sceneNumber} AV & VFX Alignment",
                    rationale = "Align $scDlgCount dialogue cue(s), duck BGM -9dB under speech, and anchor ${if (hasVfx) "VFX composite layer" else "natural rim glow"}.",
                    recommendedValue = "DUCK_MUSIC_ALIGN_DIALOGUE",
                    targetClipId = vClip?.clipId,
                    aiSource = aiTag,
                    status = "PENDING"
                )
            }
        }

        database.directorEditSuggestionDao().clearPendingForProject(projectId)
        database.directorEditSuggestionDao().upsertAll(suggestions)
        suggestions
    }

    /**
     * Applies or rejects an AI Director recommendation.
     * STRICT RULE: Never overwrites a clip marked `isUserApproved` or `isLocked`.
     */
    suspend fun respondToSuggestion(
        suggestionId: String,
        decision: String, // APPROVED, MODIFIED, REJECTED
        userNotes: String = ""
    ): Result<DirectorEditSuggestionEntity> = withContext(Dispatchers.IO) {
        val item = database.directorEditSuggestionDao().getById(suggestionId)
            ?: return@withContext Result.failure(IllegalArgumentException("Suggestion not found."))

        val targetClipId = item.targetClipId
        if (decision.equals("APPROVED", true) && targetClipId != null) {
            val meta = database.phase19ClipMetadataDao().getByClipId(targetClipId)
            if (meta?.isUserApproved == true || meta?.isLocked == true) {
                val blocked = item.copy(
                    status = "SKIPPED_APPROVED_EDIT",
                    userNotes = "Preserved user-approved/locked clip edit automatically.",
                    updatedAt = System.currentTimeMillis()
                )
                database.directorEditSuggestionDao().upsert(blocked)
                return@withContext Result.failure(
                    IllegalStateException("Target clip is User-Approved & Locked; AI Director will never overwrite it.")
                )
            }

            if (item.category == "TRANSITION") {
                val parts = item.recommendedValue.split("|")
                val trans = Phase19Transition.fromString(parts.getOrNull(0))
                val dur = parts.getOrNull(1)?.toLongOrNull() ?: 4000L
                val clip = database.editorTimelineDao().getClipsForProject(item.projectId).find { it.clipId == item.targetClipId }
                if (clip != null) {
                    timelineEngine.setClipTransition(item.projectId, clip.clipId, trans)
                    timelineEngine.moveOrTrimClip(item.projectId, clip.clipId, clip.startOffsetMs, dur)
                }
            } else if (item.category == "DIALOGUE_SYNC") {
                timelineEngine.inspectAndSynchronizeAudio(item.projectId, mixMasterWav = false, duckMusicUnderDialogue = true)
            }
        }

        val updated = item.copy(
            status = decision.uppercase(),
            userNotes = userNotes,
            updatedAt = System.currentTimeMillis()
        )
        database.directorEditSuggestionDao().upsert(updated)
        Result.success(updated)
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // MODULE 8: AI Story Continuity Editor (9 Comprehensive Checks)
    // ═══════════════════════════════════════════════════════════════════════════

    suspend fun runFullStoryContinuityAudit(projectId: String): Pair<StoryContinuityReportEntity, Pair<List<ContinuityAuditCheck>, List<ContinuitySuggestedFix>>> =
        withContext(Dispatchers.IO) {
            val scenes = database.screenplayDao().getScenesDirect(projectId).sortedBy { it.sceneNumber }
            val clips = database.editorTimelineDao().getClipsForProject(projectId)
            val videoClips = clips.filter { it.trackType == EditorTrackType.MAIN_VIDEO && (it.sceneNumber ?: 0) > 0 }
                .sortedBy { it.startOffsetMs }
            val profiles = database.supremeCharacterProfileDao().getProfiles(projectId)
            val costumes = database.characterCostumeTimelineDao().getCostumesForProject(projectId)
            val refs = database.characterReferenceAssetDao().getReferencesForProject(projectId)
            val dialogues = database.dialogueLineItemDao().getLinesForProject(projectId)
            val organized = timelineEngine.organizeProjectAssets(projectId)

            val checks = mutableListOf<ContinuityAuditCheck>()
            val fixes = mutableListOf<ContinuitySuggestedFix>()

            // 1. Scene Order
            val sceneSeq = videoClips.mapNotNull { it.sceneNumber }
            val outOfOrder = sceneSeq != sceneSeq.sorted()
            checks += ContinuityAuditCheck(
                checkNumber = 1,
                dimension = "Scene Order",
                status = if (outOfOrder) "ISSUE" else "PASS",
                detail = if (outOfOrder) "Timeline video scene order $sceneSeq is out of sequential narrative order." else "Scenes follow sequential narrative progression (${sceneSeq.size} clips)."
            )
            if (outOfOrder) {
                fixes += ContinuitySuggestedFix(
                    fixId = "fix-order",
                    dimension = "Scene Order",
                    title = "Sort Timeline Scenes Sequentially",
                    description = "Re-align video track clips by ascending screenplay scene number.",
                    actionCode = "REORDER_SCENES"
                )
            }

            // 2. Missing Scenes
            val timelineSceneSet = sceneSeq.toSet()
            val missingFromTimeline = scenes.map { it.sceneNumber }.filter { it !in timelineSceneSet }
            checks += ContinuityAuditCheck(
                checkNumber = 2,
                dimension = "Missing Scenes",
                status = if (missingFromTimeline.isNotEmpty() || scenes.isEmpty()) "ISSUE" else "PASS",
                detail = when {
                    scenes.isEmpty() -> "No screenplay scenes exist in project."
                    missingFromTimeline.isNotEmpty() -> "Missing scenes on editor timeline: $missingFromTimeline"
                    else -> "All ${scenes.size} screenplay scenes are represented on timeline."
                },
                sceneNumbers = missingFromTimeline
            )
            if (missingFromTimeline.isNotEmpty()) {
                fixes += ContinuitySuggestedFix(
                    fixId = "fix-missing-sc",
                    dimension = "Missing Scenes",
                    title = "Assemble Missing Screenplay Scenes",
                    description = "Re-sync timeline to include scenes $missingFromTimeline without overwriting locked edits.",
                    actionCode = "REBUILD_MISSING_SCENES",
                    targetSceneNumber = missingFromTimeline.first()
                )
            }

            // 3. Character Appearance Changes
            val charsWithoutRefs = profiles.filter { p -> refs.none { it.characterId == p.characterId && it.isApproved } }
            checks += ContinuityAuditCheck(
                checkNumber = 3,
                dimension = "Character Appearance",
                status = if (charsWithoutRefs.isNotEmpty()) "WARNING" else "PASS",
                detail = if (charsWithoutRefs.isEmpty()) {
                    "All ${profiles.size} character profile(s) have locked appearance DNA / references."
                } else {
                    "${charsWithoutRefs.size} character(s) lack approved face reference images (${charsWithoutRefs.joinToString { it.characterName }})."
                }
            )

            // 4. Costume Inconsistencies
            val unapprovedCostumeChanges = costumes.count { !it.isApproved && !it.isPlannedChange }
            checks += ContinuityAuditCheck(
                checkNumber = 4,
                dimension = "Costume Consistency",
                status = if (unapprovedCostumeChanges > 0) "WARNING" else "PASS",
                detail = if (unapprovedCostumeChanges > 0) {
                    "$unapprovedCostumeChanges unapproved costume change(s) across adjacent scenes."
                } else {
                    "Costume timeline continuous across ${costumes.size} wardrobe arc(s)."
                }
            )

            // 5. Dialogue Continuity
            val scenesMissingDialogue = scenes.filter { s ->
                s.dialoguesJson.length > 5 && dialogues.none { it.sceneNumber == s.sceneNumber } &&
                    clips.none { it.trackType == EditorTrackType.CHARACTER_DIALOGUE && it.sceneNumber == s.sceneNumber }
            }.map { it.sceneNumber }
            checks += ContinuityAuditCheck(
                checkNumber = 5,
                dimension = "Dialogue Continuity",
                status = if (scenesMissingDialogue.isNotEmpty()) "WARNING" else "PASS",
                detail = if (scenesMissingDialogue.isNotEmpty()) {
                    "Scenes $scenesMissingDialogue have scripted dialogue not yet placed on Dialogue track."
                } else {
                    "All scripted scenes align cleanly with dialogue track / cue sheet."
                },
                sceneNumbers = scenesMissingDialogue
            )

            // 6. Location Inconsistencies
            val missingLoc = scenes.filter { it.location.isBlank() }.map { it.sceneNumber }
            checks += ContinuityAuditCheck(
                checkNumber = 6,
                dimension = "Location Consistency",
                status = if (missingLoc.isNotEmpty()) "WARNING" else "PASS",
                detail = if (missingLoc.isNotEmpty()) "Scenes $missingLoc lack explicit location headings." else "All scene slugline locations consistent."
            )

            // 7. Lighting Differences (Abrupt Night <-> Day cuts with hard CUT transition)
            val lightingJumps = mutableListOf<Int>()
            for (i in 0 until scenes.lastIndex) {
                val a = scenes[i]
                val b = scenes[i + 1]
                val dayNightFlip = (a.timeOfDay.contains("NIGHT", true) && b.timeOfDay.contains("DAY", true)) ||
                    (a.timeOfDay.contains("DAY", true) && b.timeOfDay.contains("NIGHT", true))
                val nextClip = videoClips.find { it.sceneNumber == b.sceneNumber }
                if (dayNightFlip && nextClip?.transition?.name == "CUT") {
                    lightingJumps += b.sceneNumber
                }
            }
            checks += ContinuityAuditCheck(
                checkNumber = 7,
                dimension = "Lighting Differences",
                status = if (lightingJumps.isNotEmpty()) "WARNING" else "PASS",
                detail = if (lightingJumps.isNotEmpty()) {
                    "Time-of-day lighting jump into Scene(s) $lightingJumps uses hard CUT; Dip-to-Black or Cross Dissolve recommended."
                } else {
                    "Lighting & time-of-day transitions smooth across adjacent scenes."
                },
                sceneNumbers = lightingJumps
            )
            if (lightingJumps.isNotEmpty()) {
                fixes += ContinuitySuggestedFix(
                    fixId = "fix-lighting-trans",
                    dimension = "Lighting Differences",
                    title = "Add Dip-to-Black Over Time-of-Day Cut",
                    description = "Smooth Night/Day luminance jump on Scene #${lightingJumps.first()}.",
                    actionCode = "SMOOTH_LIGHTING_TRANSITION",
                    targetSceneNumber = lightingJumps.first()
                )
            }

            // 8. Audio Continuity
            val noAudioScenes = organized.incompleteScenes.filter { sc ->
                organized.assetsByScene[sc].orEmpty().none { it.assetType in listOf("DIALOGUE", "BACKGROUND_MUSIC", "SOUND_EFFECTS") }
            }
            checks += ContinuityAuditCheck(
                checkNumber = 8,
                dimension = "Audio Continuity",
                status = if (noAudioScenes.isNotEmpty()) "WARNING" else "PASS",
                detail = if (noAudioScenes.isNotEmpty()) {
                    "Scenes $noAudioScenes have zero audio/BGM stems; risk of dead air."
                } else {
                    "Continuous audio bed & dialogue presence verified."
                },
                sceneNumbers = noAudioScenes
            )

            // 9. Timeline Gaps
            val gaps = mutableListOf<Long>()
            for (i in 0 until videoClips.lastIndex) {
                val endA = videoClips[i].startOffsetMs + videoClips[i].durationMs
                val startB = videoClips[i + 1].startOffsetMs
                if (startB - endA > 120L) gaps += (startB - endA)
            }
            checks += ContinuityAuditCheck(
                checkNumber = 9,
                dimension = "Timeline Gaps",
                status = if (gaps.isNotEmpty()) "ISSUE" else "PASS",
                detail = if (gaps.isNotEmpty()) "${gaps.size} black gap(s) detected totaling ${gaps.sum()}ms on Main Video track." else "Zero unintended black gaps on Main Video track."
            )
            if (gaps.isNotEmpty()) {
                fixes += ContinuitySuggestedFix(
                    fixId = "fix-gaps",
                    dimension = "Timeline Gaps",
                    title = "Ripple Close Timeline Black Gaps",
                    description = "Close ${gaps.sum()}ms of unintentional gaps while preserving clip durations.",
                    actionCode = "CLOSE_TIMELINE_GAPS"
                )
            }

            val passCount = checks.count { it.status == "PASS" }
            val warnCount = checks.count { it.status == "WARNING" }
            val issueCount = checks.count { it.status == "ISSUE" }
            val overall = when {
                issueCount > 0 -> "ISSUES_FOUND"
                warnCount > 0 -> "WARNINGS"
                else -> "PASS"
            }

            val checksJson = JSONArray().apply {
                checks.forEach { c ->
                    put(JSONObject().apply {
                        put("checkNumber", c.checkNumber)
                        put("dimension", c.dimension)
                        put("status", c.status)
                        put("detail", c.detail)
                    })
                }
            }.toString()
            val fixesJson = JSONArray().apply {
                fixes.forEach { f ->
                    put(JSONObject().apply {
                        put("fixId", f.fixId)
                        put("dimension", f.dimension)
                        put("title", f.title)
                        put("description", f.description)
                        put("actionCode", f.actionCode)
                        put("targetSceneNumber", f.targetSceneNumber)
                    })
                }
            }.toString()

            val entity = StoryContinuityReportEntity(
                projectId = projectId,
                overallStatus = overall,
                totalChecks = 9,
                passedCount = passCount,
                warningCount = warnCount,
                issueCount = issueCount,
                checksJson = checksJson,
                suggestedFixesJson = fixesJson,
                summary = "Continuity $overall: $passCount/9 passed, $warnCount warning(s), $issueCount issue(s)."
            )
            database.storyContinuityReportDao().insert(entity)
            entity to (checks to fixes)
        }

    suspend fun applySuggestedContinuityFix(projectId: String, fix: ContinuitySuggestedFix): Result<String> =
        withContext(Dispatchers.IO) {
            val clips = database.editorTimelineDao().getClipsForProject(projectId)
            val meta = database.phase19ClipMetadataDao().getForProject(projectId).associateBy { it.clipId }
            val videoClips = clips.filter { it.trackType == EditorTrackType.MAIN_VIDEO }

            when (fix.actionCode) {
                "REORDER_SCENES" -> {
                    val ordered = videoClips.sortedWith(compareBy({ it.sceneNumber ?: 0 }, { it.startOffsetMs })).map { it.clipId }
                    timelineEngine.reorderVideoClips(projectId, ordered)
                    Result.success("Reordered ${ordered.size} video clips sequentially.")
                }
                "CLOSE_TIMELINE_GAPS" -> {
                    var cursor = 0L
                    videoClips.sortedBy { it.startOffsetMs }.forEach { clip ->
                        val isLocked = meta[clip.clipId]?.isLocked == true
                        if (!isLocked && clip.startOffsetMs != cursor) {
                            database.editorTimelineDao().updateClipDurationAndOffset(clip.clipId, cursor, clip.durationMs)
                        }
                        cursor = maxOf(cursor + clip.durationMs, clip.startOffsetMs + clip.durationMs)
                    }
                    timelineEngine.saveEditVersionSnapshot(projectId, MovieEditVersionType.DRAFT_EDIT, "Closed Timeline Gaps", "FIX_GAPS")
                    Result.success("Closed timeline black gaps smoothly.")
                }
                "SMOOTH_LIGHTING_TRANSITION" -> {
                    val clip = videoClips.find { it.sceneNumber == fix.targetSceneNumber }
                        ?: return@withContext Result.failure(IllegalArgumentException("Target clip not found."))
                    if (meta[clip.clipId]?.isLocked == true) {
                        return@withContext Result.failure(IllegalStateException("Target clip is approved & locked."))
                    }
                    timelineEngine.setClipTransition(projectId, clip.clipId, Phase19Transition.DIP_TO_BLACK)
                    Result.success("Applied Dip to Black transition to Scene #${fix.targetSceneNumber}.")
                }
                "REBUILD_MISSING_SCENES" -> {
                    timelineEngine.assembleProjectTimelineFromUpstream(projectId, preserveApprovedClips = true)
                    Result.success("Re-assembled missing screenplay scenes cleanly.")
                }
                else -> Result.success("Marked '${fix.title}' as reviewed.")
            }
        }
}
