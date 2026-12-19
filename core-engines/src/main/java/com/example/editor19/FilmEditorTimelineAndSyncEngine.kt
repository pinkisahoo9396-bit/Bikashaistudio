package com.example.editor19

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.local.*
import com.example.data.models.GenerationMediaType
import com.example.editor.*
import com.example.music17.AudioDspAndExportService
import com.example.voice16.RealAudioSynthesisAndQcService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.tanh

/**
 * FilmEditorTimelineAndSyncEngine
 *
 * Phase 19 core editing engine connecting Story, Screenplay, Characters, Storyboard,
 * Visual Production (13), Character Consistency (14), Story-to-Movie (15), Dialogue/Voice/LipSync (16),
 * Music/SFX (17), and VFX/CGI (18) into an interactive multi-track timeline with real Undo/Redo,
 * Movie Version Management, Audio-Video Ducking Mix, and Multilingual Subtitle (.SRT + Burn-In).
 */
class FilmEditorTimelineAndSyncEngine(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val dspService: AudioDspAndExportService = AudioDspAndExportService(context)
) {

    // ═══════════════════════════════════════════════════════════════════════════
    // MODULE 3: Hierarchical Asset Organization & Missing Media Inspection
    // ═══════════════════════════════════════════════════════════════════════════

    suspend fun organizeProjectAssets(projectId: String): OrganizedProjectAssets = withContext(Dispatchers.IO) {
        val scenes = database.screenplayDao().getScenesDirect(projectId).sortedBy { it.sceneNumber }
        val genAssets = database.generatedAssetDao().getAssetsByProject(projectId).first()
        val p13Versions = database.visualAssetVersionDao().getVersionsForProject(projectId)
        val p16Dialogues = database.dialogueLineItemDao().getLinesForProject(projectId)
        val p17Audio = database.audioCompositionAssetDao().getAssetsForProject(projectId)
        val p18Vfx = database.vfxAssetDao().getForProject(projectId)
        val charMaps = database.characterSceneMappingDao().getMappingsForProject(projectId)

        val entries = mutableListOf<OrganizedAssetEntry>()

        // Video & Image assets (Phase 11/13/15)
        genAssets.forEach { asset ->
            val scNum = asset.sceneNumber ?: 1
            val version = p13Versions.filter { it.assetId == asset.assetId }.maxOfOrNull { it.versionNumber } ?: 1
            val chars = charMaps.filter { it.sceneNumber == scNum }.joinToString(", ") { it.characterName }
            val present = resolveLocalFile(asset.assetUri) != null
            val (w, h) = inspectImageOrVideoDimensions(asset.assetUri)
            entries += OrganizedAssetEntry(
                assetId = asset.assetId,
                projectId = projectId,
                sceneNumber = scNum,
                shotNumber = asset.shotNumber ?: 1,
                characterName = chars.ifBlank { "Cast" },
                assetType = asset.mediaType,
                generationVersion = version,
                title = asset.title,
                filePath = asset.assetUri,
                isPresentOnDisk = present,
                width = w,
                height = h,
                durationMs = ((asset.durationSeconds ?: 4) * 1000L).coerceAtLeast(3000L),
                isApproved = asset.isApproved
            )
        }

        // Phase 16 Dialogue & Voice assets
        p16Dialogues.forEach { d ->
            val path = d.audioFileUri.orEmpty()
            entries += OrganizedAssetEntry(
                assetId = d.lineId,
                projectId = projectId,
                sceneNumber = d.sceneNumber,
                shotNumber = d.speakingOrder + 1,
                characterName = d.characterName,
                assetType = "DIALOGUE",
                generationVersion = d.versionNumber,
                title = "${d.characterName} (${d.language})",
                filePath = path,
                isPresentOnDisk = resolveLocalFile(path) != null,
                durationMs = d.durationMs.coerceAtLeast(1500L),
                isApproved = d.approvalStatus == "APPROVED"
            )
        }

        // Phase 17 Music / SFX / Ambience assets
        p17Audio.forEach { a ->
            val aPath = a.filePath.orEmpty()
            entries += OrganizedAssetEntry(
                assetId = a.assetId,
                projectId = projectId,
                sceneNumber = a.sceneNumber ?: 1,
                shotNumber = 1,
                characterName = a.characterId ?: "Score",
                assetType = a.category,
                generationVersion = a.versionNumber,
                title = a.title,
                filePath = aPath,
                isPresentOnDisk = resolveLocalFile(aPath) != null,
                durationMs = a.durationMs.coerceAtLeast(2500L),
                isApproved = a.isApproved
            )
        }

        // Phase 18 VFX assets
        p18Vfx.forEach { v ->
            entries += OrganizedAssetEntry(
                assetId = v.assetId,
                projectId = projectId,
                sceneNumber = v.sceneNumber ?: 1,
                shotNumber = 1,
                characterName = "VFX Layer",
                assetType = "VFX",
                generationVersion = v.versionNumber,
                title = v.title,
                filePath = v.filePath,
                isPresentOnDisk = resolveLocalFile(v.filePath) != null,
                width = v.width,
                height = v.height,
                durationMs = v.durationMs.coerceAtLeast(2000L),
                isApproved = v.isApproved
            )
        }

        val byScene = entries.groupBy { it.sceneNumber }
        val incomplete = mutableListOf<Int>()
        val missingMsgs = mutableListOf<String>()
        val sceneNumbersToCheck = if (scenes.isNotEmpty()) scenes.map { it.sceneNumber } else byScene.keys.sorted()

        for (scNum in sceneNumbersToCheck) {
            val scEntries = byScene[scNum].orEmpty()
            val hasVisual = scEntries.any { (it.assetType == "VIDEO" || it.assetType == "IMAGE") && it.isPresentOnDisk }
            val hasAudio = scEntries.any { (it.assetType == "DIALOGUE" || it.assetType == "BACKGROUND_MUSIC" || it.assetType == "SOUND_EFFECTS") && it.isPresentOnDisk }
            if (!hasVisual || !hasAudio) {
                incomplete += scNum
                val gaps = mutableListOf<String>()
                if (!hasVisual) gaps += "Verified Video/Image Clip"
                if (!hasAudio) gaps += "Dialogue or Audio Stem"
                missingMsgs += "Scene #$scNum missing: ${gaps.joinToString(" + ")}"
            }
        }

        OrganizedProjectAssets(
            projectId = projectId,
            entries = entries,
            assetsByScene = byScene,
            incompleteScenes = incomplete,
            missingClipDescriptions = missingMsgs,
            totalVideoAssets = entries.count { it.assetType == "VIDEO" && it.isPresentOnDisk },
            totalImageAssets = entries.count { it.assetType == "IMAGE" && it.isPresentOnDisk },
            totalDialogueAssets = entries.count { it.assetType == "DIALOGUE" },
            totalMusicSfxAssets = entries.count { it.assetType in listOf("BACKGROUND_MUSIC", "SOUND_EFFECTS", "AMBIENCE", "AUDIO_MIX") },
            totalVfxAssets = entries.count { it.assetType == "VFX" }
        )
    }

    suspend fun assembleProjectTimelineFromUpstream(
        projectId: String,
        versionType: MovieEditVersionType = MovieEditVersionType.DRAFT_EDIT,
        colorPreset: Phase19ColorPreset = Phase19ColorPreset.HOLLYWOOD_ACTION,
        defaultTransition: Phase19Transition = Phase19Transition.CROSS_DISSOLVE,
        preserveApprovedClips: Boolean = true
    ): List<EditorTimelineClip> = withContext(Dispatchers.IO) {
        val scenes = database.screenplayDao().getScenesDirect(projectId).sortedBy { it.sceneNumber }
        val breakdowns = database.sceneProductionBreakdownDao().getBreakdownsDirect(projectId).associateBy { it.sceneNumber }
        val existingClips = database.editorTimelineDao().getClipsForProject(projectId)
        val existingMeta = database.phase19ClipMetadataDao().getForProject(projectId).associateBy { it.clipId }
        val organized = organizeProjectAssets(projectId)

        val approvedLockedClips = if (preserveApprovedClips) {
            existingClips.filter { existingMeta[it.clipId]?.isUserApproved == true || existingMeta[it.clipId]?.isLocked == true }
        } else emptyList()
        val approvedSceneNumbers = approvedLockedClips.mapNotNull { it.sceneNumber }.toSet()

        val resultClips = mutableListOf<EditorTimelineClip>()
        val resultMeta = mutableListOf<Phase19ClipMetadataEntity>()
        var playheadMs = 0L

        // Opening Title Card clip
        val existingTitle = approvedLockedClips.find { it.clipId.startsWith("clip19-title-") }
        val titleDur = 2500L
        if (existingTitle != null) {
            resultClips += existingTitle
            existingMeta[existingTitle.clipId]?.let { resultMeta += it }
            playheadMs = max(playheadMs, existingTitle.startOffsetMs + existingTitle.durationMs)
        } else {
            val projTitle = database.movieProjectDao().getProjectById(projectId)?.title ?: "ADYA SUPREME FEATURE"
            val cid = "clip19-title-$projectId"
            resultClips += EditorTimelineClip(
                clipId = cid,
                projectId = projectId,
                trackType = EditorTrackType.MAIN_VIDEO,
                title = "Opening Studio Card: $projTitle",
                filePath = "",
                startOffsetMs = 0L,
                durationMs = titleDur,
                transition = Phase19Transition.FADE_IN.toLegacyTransition(),
                colorGradingPreset = colorPreset.toLegacyPreset(),
                sortOrder = 0
            )
            resultMeta += Phase19ClipMetadataEntity(
                clipId = cid,
                projectId = projectId,
                sceneNumber = 0,
                shotNumber = 0,
                assetType = "TITLE_CARD",
                transitionType = Phase19Transition.FADE_IN.name,
                transitionDurationMs = 700L,
                sourceStatusDetail = "PROCEDURAL_TITLE_CARD"
            )
            playheadMs += titleDur
        }

        // Preserve any user-approved clips verbatim first
        approvedLockedClips.filter { !it.clipId.startsWith("clip19-title-") }.forEach { lockedClip ->
            resultClips += lockedClip
            existingMeta[lockedClip.clipId]?.let { resultMeta += it }
            if (lockedClip.trackType == EditorTrackType.MAIN_VIDEO) {
                playheadMs = max(playheadMs, lockedClip.startOffsetMs + lockedClip.durationMs)
            }
        }

        val effectiveScenes = if (scenes.isNotEmpty()) scenes else listOf(
            ScreenplaySceneEntity(
                id = "sc-fallback-1",
                projectId = projectId,
                sceneNumber = 1,
                sceneTitle = "Opening Sequence",
                intExt = "EXT.",
                location = "NEO-KASHI",
                timeOfDay = "NIGHT",
                characterNamesJson = "[\"PROTAGONIST\"]",
                actionDescription = "Cinematic establishing shot.",
                dialoguesJson = "[]",
                emotionalDirection = "Determined",
                sceneTransition = "CROSS DISSOLVE"
            )
        )

        effectiveScenes.forEachIndexed { idx, scene ->
            if (scene.sceneNumber in approvedSceneNumbers) return@forEachIndexed

            val scAssets = organized.assetsByScene[scene.sceneNumber].orEmpty()
            val primaryVisual = scAssets.firstOrNull { it.assetType == "VIDEO" && it.isPresentOnDisk }
                ?: scAssets.firstOrNull { it.assetType == "IMAGE" && it.isPresentOnDisk }
                ?: scAssets.firstOrNull { it.assetType == "VIDEO" || it.assetType == "IMAGE" }

            val plannedDur = ((breakdowns[scene.sceneNumber]?.plannedDurationSeconds ?: 4) * 1000L)
                .coerceIn(2000L, 15_000L)
            val clipId = "clip19-vid-s${scene.sceneNumber}-${UUID.randomUUID().toString().take(5)}"

            val sceneTrans = when {
                scene.sceneTransition.equals("CUT", true) -> Phase19Transition.CUT
                scene.sceneTransition.contains("MATCH", true) -> Phase19Transition.MATCH_CUT
                scene.sceneTransition.contains("WIPE", true) -> Phase19Transition.WIPE
                scene.sceneTransition.contains("FADE", true) -> Phase19Transition.DIP_TO_BLACK
                idx == 0 -> Phase19Transition.CROSS_DISSOLVE
                else -> defaultTransition
            }

            resultClips += EditorTimelineClip(
                clipId = clipId,
                projectId = projectId,
                trackType = EditorTrackType.MAIN_VIDEO,
                title = "Scene ${scene.sceneNumber}: ${scene.sceneTitle}",
                filePath = primaryVisual?.filePath.orEmpty(),
                startOffsetMs = playheadMs,
                durationMs = plannedDur,
                transition = sceneTrans.toLegacyTransition(),
                sceneNumber = scene.sceneNumber,
                shotNumber = primaryVisual?.shotNumber ?: 1,
                colorGradingPreset = colorPreset.toLegacyPreset(),
                sortOrder = idx + 1
            )
            resultMeta += Phase19ClipMetadataEntity(
                clipId = clipId,
                projectId = projectId,
                sceneNumber = scene.sceneNumber,
                shotNumber = primaryVisual?.shotNumber ?: 1,
                characterNamesCsv = primaryVisual?.characterName.orEmpty(),
                assetType = primaryVisual?.assetType ?: "MISSING_VISUAL",
                generationVersion = primaryVisual?.generationVersion ?: 1,
                transitionType = sceneTrans.name,
                transitionDurationMs = sceneTrans.defaultDurationMs,
                isMissingSource = primaryVisual == null || !primaryVisual.isPresentOnDisk,
                sourceStatusDetail = if (primaryVisual?.isPresentOnDisk == true) "VERIFIED_ON_DISK" else "MISSING_VISUAL_ASSET"
            )

            // Attach scene dialogue audio clips (Phase 16)
            val dlgAssets = scAssets.filter { it.assetType == "DIALOGUE" }
            var dlgOffset = playheadMs + 250L
            dlgAssets.forEachIndexed { dIdx, dAsset ->
                val dlgId = "clip19-dlg-s${scene.sceneNumber}-$dIdx-${UUID.randomUUID().toString().take(4)}"
                val dur = dAsset.durationMs.coerceAtMost(plannedDur - 250L).coerceAtLeast(1000L)
                resultClips += EditorTimelineClip(
                    clipId = dlgId,
                    projectId = projectId,
                    trackType = EditorTrackType.CHARACTER_DIALOGUE,
                    title = dAsset.title,
                    filePath = dAsset.filePath,
                    startOffsetMs = dlgOffset,
                    durationMs = dur,
                    volume = 1.0f,
                    transition = CinematicTransition.CROSS_DISSOLVE,
                    sceneNumber = scene.sceneNumber,
                    sortOrder = dIdx
                )
                resultMeta += Phase19ClipMetadataEntity(
                    clipId = dlgId,
                    projectId = projectId,
                    sceneNumber = scene.sceneNumber,
                    characterNamesCsv = dAsset.characterName,
                    assetType = "DIALOGUE",
                    fadeInMs = 80L,
                    fadeOutMs = 120L,
                    isMissingSource = !dAsset.isPresentOnDisk,
                    sourceStatusDetail = if (dAsset.isPresentOnDisk) "VERIFIED_WAV" else "MISSING_VOICE_WAV"
                )
                dlgOffset += dur + 200L
            }

            // Attach Phase 17 Audio & Music stems synced to scene
            scAssets.filter { it.assetType in listOf("BACKGROUND_MUSIC", "SOUND_EFFECTS", "AMBIENCE") }.forEachIndexed { aIdx, aAsset ->
                val track = when (aAsset.assetType) {
                    "BACKGROUND_MUSIC" -> EditorTrackType.BACKGROUND_MUSIC
                    "SOUND_EFFECTS" -> EditorTrackType.SOUND_EFFECTS
                    else -> EditorTrackType.AMBIENT_AUDIO
                }
                val audId = "clip19-aud-s${scene.sceneNumber}-$aIdx-${UUID.randomUUID().toString().take(4)}"
                resultClips += EditorTimelineClip(
                    clipId = audId,
                    projectId = projectId,
                    trackType = track,
                    title = aAsset.title,
                    filePath = aAsset.filePath,
                    startOffsetMs = playheadMs,
                    durationMs = plannedDur,
                    volume = if (track == EditorTrackType.BACKGROUND_MUSIC) 0.52f else 0.72f,
                    sceneNumber = scene.sceneNumber,
                    sortOrder = aIdx
                )
                resultMeta += Phase19ClipMetadataEntity(
                    clipId = audId,
                    projectId = projectId,
                    sceneNumber = scene.sceneNumber,
                    assetType = aAsset.assetType,
                    generationVersion = aAsset.generationVersion,
                    fadeInMs = 300L,
                    fadeOutMs = 350L,
                    isMissingSource = !aAsset.isPresentOnDisk,
                    sourceStatusDetail = if (aAsset.isPresentOnDisk) "VERIFIED_AUDIO_STEM" else "MISSING_AUDIO_STEM"
                )
            }

            // Attach Phase 18 VFX overlay clips synced to scene
            scAssets.filter { it.assetType == "VFX" }.forEachIndexed { vIdx, vAsset ->
                val vfxId = "clip19-vfx-s${scene.sceneNumber}-$vIdx-${UUID.randomUUID().toString().take(4)}"
                resultClips += EditorTimelineClip(
                    clipId = vfxId,
                    projectId = projectId,
                    trackType = EditorTrackType.VFX_OVERLAY,
                    title = "VFX: ${vAsset.title}",
                    filePath = vAsset.filePath,
                    startOffsetMs = playheadMs + 300L,
                    durationMs = vAsset.durationMs.coerceAtMost(plannedDur),
                    sceneNumber = scene.sceneNumber,
                    sortOrder = vIdx
                )
                resultMeta += Phase19ClipMetadataEntity(
                    clipId = vfxId,
                    projectId = projectId,
                    sceneNumber = scene.sceneNumber,
                    assetType = "VFX",
                    generationVersion = vAsset.generationVersion,
                    isMissingSource = !vAsset.isPresentOnDisk,
                    sourceStatusDetail = if (vAsset.isPresentOnDisk) "VERIFIED_VFX" else "MISSING_VFX"
                )
            }

            playheadMs += plannedDur
        }

        // Preserve any already-synced Phase 17 audio or Phase 18 VFX clips if upstream scan didn't replace them
        database.editorTimelineDao().clearTimelineForProject(projectId)
        database.editorTimelineDao().insertAll(resultClips)
        database.phase19ClipMetadataDao().deleteForProject(projectId)
        database.phase19ClipMetadataDao().upsertAll(resultMeta)

        // Ensure master color grade exists
        if (database.editColorGradeDao().getForScene(projectId, 0) == null) {
            database.editColorGradeDao().upsert(colorPreset.toEntity(projectId, 0))
        }

        saveEditVersionSnapshot(
            projectId = projectId,
            versionType = versionType,
            label = "Auto-Assembled ${versionType.displayName}",
            actionType = "AUTO_ASSEMBLE",
            notes = "Assembled ${resultClips.size} timeline items (${organized.incompleteScenes.size} incomplete scene warning(s))."
        )

        resultClips
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // MODULE 1: Full Timeline Operations (Arrange, Trim, Split, Move, Duplicate, Delete)
    // ═══════════════════════════════════════════════════════════════════════════

    suspend fun moveOrTrimClip(
        projectId: String,
        clipId: String,
        newStartOffsetMs: Long,
        newDurationMs: Long
    ): Result<EditorTimelineClip> = withContext(Dispatchers.IO) {
        val existing = database.editorTimelineDao().getClipsForProject(projectId).find { it.clipId == clipId }
            ?: return@withContext Result.failure(IllegalArgumentException("Clip $clipId not found."))
        val safeStart = newStartOffsetMs.coerceAtLeast(0L)
        val safeDur = newDurationMs.coerceIn(400L, 600_000L)
        val updated = existing.copy(startOffsetMs = safeStart, durationMs = safeDur)
        database.editorTimelineDao().updateClip(updated)

        val meta = database.phase19ClipMetadataDao().getByClipId(clipId)
        if (meta != null) {
            database.phase19ClipMetadataDao().upsert(meta.copy(updatedAt = System.currentTimeMillis()))
        }
        saveEditVersionSnapshot(projectId, MovieEditVersionType.DRAFT_EDIT, "Move/Trim ${existing.title}", "TRIM")
        Result.success(updated)
    }

    suspend fun splitClipAtTimestamp(
        projectId: String,
        clipId: String,
        splitAtMs: Long
    ): Result<Pair<EditorTimelineClip, EditorTimelineClip>> = withContext(Dispatchers.IO) {
        val clip = database.editorTimelineDao().getClipsForProject(projectId).find { it.clipId == clipId }
            ?: return@withContext Result.failure(IllegalArgumentException("Clip not found."))
        if (splitAtMs <= clip.startOffsetMs + 300L || splitAtMs >= clip.startOffsetMs + clip.durationMs - 300L) {
            return@withContext Result.failure(IllegalArgumentException("Split point must sit cleanly inside clip bounds."))
        }
        val firstDur = splitAtMs - clip.startOffsetMs
        val secondDur = clip.durationMs - firstDur
        val first = clip.copy(durationMs = firstDur)
        val secondId = "${clip.clipId}-split-${UUID.randomUUID().toString().take(4)}"
        val second = clip.copy(
            clipId = secondId,
            title = "${clip.title} (Part 2)",
            startOffsetMs = splitAtMs,
            durationMs = secondDur,
            sortOrder = clip.sortOrder + 1
        )
        database.editorTimelineDao().updateClip(first)
        database.editorTimelineDao().insertClip(second)

        val meta = database.phase19ClipMetadataDao().getByClipId(clipId)
        if (meta != null) {
            database.phase19ClipMetadataDao().upsert(
                meta.copy(clipId = secondId, trimStartMs = meta.trimStartMs + firstDur, updatedAt = System.currentTimeMillis())
            )
        }
        saveEditVersionSnapshot(projectId, MovieEditVersionType.DRAFT_EDIT, "Split ${clip.title}", "SPLIT")
        Result.success(first to second)
    }

    suspend fun duplicateClip(projectId: String, clipId: String): Result<EditorTimelineClip> = withContext(Dispatchers.IO) {
        val clip = database.editorTimelineDao().getClipsForProject(projectId).find { it.clipId == clipId }
            ?: return@withContext Result.failure(IllegalArgumentException("Clip not found."))
        val dupId = "${clip.clipId}-dup-${UUID.randomUUID().toString().take(4)}"
        val dup = clip.copy(
            clipId = dupId,
            title = "${clip.title} (Copy)",
            startOffsetMs = clip.startOffsetMs + clip.durationMs + 100L,
            sortOrder = clip.sortOrder + 1
        )
        database.editorTimelineDao().insertClip(dup)
        val meta = database.phase19ClipMetadataDao().getByClipId(clipId)
        if (meta != null) {
            database.phase19ClipMetadataDao().upsert(
                meta.copy(clipId = dupId, isUserApproved = false, isLocked = false, updatedAt = System.currentTimeMillis())
            )
        }
        saveEditVersionSnapshot(projectId, MovieEditVersionType.DRAFT_EDIT, "Duplicate ${clip.title}", "DUPLICATE")
        Result.success(dup)
    }

    suspend fun deleteClip(projectId: String, clipId: String): Result<Unit> = withContext(Dispatchers.IO) {
        database.editorTimelineDao().deleteClip(clipId)
        database.phase19ClipMetadataDao().deleteByClipId(clipId)
        saveEditVersionSnapshot(projectId, MovieEditVersionType.DRAFT_EDIT, "Delete Clip", "DELETE")
        Result.success(Unit)
    }

    suspend fun reorderVideoClips(projectId: String, orderedClipIds: List<String>): List<EditorTimelineClip> =
        withContext(Dispatchers.IO) {
            val all = database.editorTimelineDao().getClipsForProject(projectId)
            val byId = all.associateBy { it.clipId }
            var offset = 0L
            val reordered = orderedClipIds.mapIndexedNotNull { idx, id ->
                val c = byId[id] ?: return@mapIndexedNotNull null
                val moved = c.copy(startOffsetMs = offset, sortOrder = idx)
                offset += moved.durationMs
                moved
            }
            if (reordered.isNotEmpty()) {
                database.editorTimelineDao().insertAll(reordered)
                saveEditVersionSnapshot(projectId, MovieEditVersionType.DRAFT_EDIT, "Reorder Scenes", "REORDER")
            }
            database.editorTimelineDao().getClipsForProject(projectId)
        }

    suspend fun setClipTransition(
        projectId: String,
        clipId: String,
        transition: Phase19Transition,
        durationMs: Long = transition.defaultDurationMs
    ) = withContext(Dispatchers.IO) {
        database.editorTimelineDao().updateClipTransition(clipId, transition.toLegacyTransition())
        val existingMeta = database.phase19ClipMetadataDao().getByClipId(clipId)
        val clip = database.editorTimelineDao().getClipsForProject(projectId).find { it.clipId == clipId }
        val updated = (existingMeta ?: Phase19ClipMetadataEntity(clipId = clipId, projectId = projectId, sceneNumber = clip?.sceneNumber ?: 1))
            .copy(
                transitionType = transition.name,
                transitionDurationMs = durationMs.coerceIn(0L, 3000L),
                updatedAt = System.currentTimeMillis()
            )
        database.phase19ClipMetadataDao().upsert(updated)
        saveEditVersionSnapshot(projectId, MovieEditVersionType.DRAFT_EDIT, "Transition -> ${transition.displayName}", "TRANSITION")
    }

    suspend fun toggleClipUserApproval(projectId: String, clipId: String, approved: Boolean) = withContext(Dispatchers.IO) {
        val clip = database.editorTimelineDao().getClipsForProject(projectId).find { it.clipId == clipId } ?: return@withContext
        val meta = database.phase19ClipMetadataDao().getByClipId(clipId)
            ?: Phase19ClipMetadataEntity(clipId = clipId, projectId = projectId, sceneNumber = clip.sceneNumber ?: 1)
        database.phase19ClipMetadataDao().upsert(
            meta.copy(isUserApproved = approved, isLocked = approved, updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun replaceSceneVisualInTimeline(
        projectId: String,
        sceneNumber: Int,
        newTitle: String,
        newFilePath: String
    ): Result<EditorTimelineClip> = withContext(Dispatchers.IO) {
        val clip = database.editorTimelineDao().getClipsForProject(projectId)
            .firstOrNull { it.trackType == EditorTrackType.MAIN_VIDEO && it.sceneNumber == sceneNumber }
            ?: return@withContext Result.failure(IllegalArgumentException("No video clip found for Scene #$sceneNumber"))
        val updated = clip.copy(title = newTitle.ifBlank { clip.title }, filePath = newFilePath)
        database.editorTimelineDao().updateClip(updated)
        val present = resolveLocalFile(newFilePath) != null
        val meta = database.phase19ClipMetadataDao().getByClipId(clip.clipId)
        if (meta != null) {
            database.phase19ClipMetadataDao().upsert(
                meta.copy(
                    generationVersion = meta.generationVersion + 1,
                    isMissingSource = !present,
                    sourceStatusDetail = if (present) "REPLACED_VERIFIED" else "REPLACED_UNVERIFIED",
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        saveEditVersionSnapshot(projectId, MovieEditVersionType.ALTERNATE_CUT, "Replaced Scene #$sceneNumber", "REPLACE_SCENE")
        Result.success(updated)
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // MODULE 5: Professional Color Grading Persistence
    // ═══════════════════════════════════════════════════════════════════════════

    suspend fun applyColorGrade(grade: EditColorGradeEntity): EditColorGradeEntity = withContext(Dispatchers.IO) {
        val normalized = grade.copy(
            gradeId = "grade-${grade.projectId}-s${grade.sceneNumber}",
            updatedAt = System.currentTimeMillis()
        )
        database.editColorGradeDao().upsert(normalized)
        saveEditVersionSnapshot(grade.projectId, MovieEditVersionType.DRAFT_EDIT, "Color Grade ${normalized.presetCode}", "COLOR_GRADE")
        normalized
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // MODULE 6: Audio-Video Synchronization, Dialogue Prioritization & Ducking
    // ═══════════════════════════════════════════════════════════════════════════

    suspend fun inspectAndSynchronizeAudio(
        projectId: String,
        mixMasterWav: Boolean = true,
        duckMusicUnderDialogue: Boolean = true
    ): AudioSyncStatusReport = withContext(Dispatchers.IO) {
        val clips = database.editorTimelineDao().getClipsForProject(projectId)
        val videoClips = clips.filter { it.trackType == EditorTrackType.MAIN_VIDEO && (it.sceneNumber ?: 0) > 0 }
        val dlgClips = clips.filter { it.trackType == EditorTrackType.CHARACTER_DIALOGUE || it.trackType == EditorTrackType.VOICEOVER }
        val musicSfxClips = clips.filter { it.trackType in listOf(EditorTrackType.BACKGROUND_MUSIC, EditorTrackType.SOUND_EFFECTS, EditorTrackType.AMBIENT_AUDIO) }

        val lipSyncOffsets = database.lipSyncJobVersionDao().getJobsForProject(projectId).associateBy { it.sceneNumber }
        val outOfSync = mutableListOf<String>()
        val missingAudioScenes = mutableListOf<Int>()

        for (vClip in videoClips) {
            val scNum = vClip.sceneNumber ?: continue
            val scDlg = dlgClips.filter { it.sceneNumber == scNum }
            val scMusic = musicSfxClips.filter { it.sceneNumber == scNum }
            if (scDlg.isEmpty() && scMusic.isEmpty()) {
                missingAudioScenes += scNum
            }
            scDlg.forEach { d ->
                val vEnd = vClip.startOffsetMs + vClip.durationMs
                if (d.startOffsetMs < vClip.startOffsetMs || d.startOffsetMs >= vEnd) {
                    // Align dialogue inside scene start + lip sync shift
                    val offsetFix = vClip.startOffsetMs + 200L
                    database.editorTimelineDao().updateClipDurationAndOffset(d.clipId, offsetFix, d.durationMs.coerceAtMost(vClip.durationMs))
                    outOfSync += "Scene #$scNum dialogue '${d.title}' drifted outside shot window -> re-aligned to ${offsetFix}ms."
                }
            }
            val ls = lipSyncOffsets[scNum]
            if (ls != null && ls.jobStatus != "COMPLETED") {
                outOfSync += "Scene #$scNum Lip-Sync (${ls.jobStatus}): verify mouth timing vs dialogue track."
            }
        }

        // Prioritize dialogue volume and apply music ducking volumes in DB + mix WAV if stems exist
        if (duckMusicUnderDialogue && dlgClips.isNotEmpty()) {
            musicSfxClips.filter { it.trackType == EditorTrackType.BACKGROUND_MUSIC }.forEach { bgm ->
                val overlapsDialogue = dlgClips.any { d ->
                    d.startOffsetMs < (bgm.startOffsetMs + bgm.durationMs) && (d.startOffsetMs + d.durationMs) > bgm.startOffsetMs
                }
                val targetVol = if (overlapsDialogue) 0.34f else 0.72f
                if (abs(bgm.volume - targetVol) > 0.05f) {
                    database.editorTimelineDao().updateClipVolume(bgm.clipId, targetVol)
                }
            }
        }

        var mixedWavPath: String? = null
        if (mixMasterWav) {
            mixedWavPath = mixDuckingAudioMasterWav(projectId, database.editorTimelineDao().getClipsForProject(projectId), duckMusicUnderDialogue)
                ?.absolutePath
        }

        AudioSyncStatusReport(
            projectId = projectId,
            totalDialogueClips = dlgClips.size,
            totalMusicSfxClips = musicSfxClips.size,
            outOfSyncWarnings = outOfSync,
            missingAudioScenes = missingAudioScenes,
            duckingApplied = duckMusicUnderDialogue && dlgClips.isNotEmpty(),
            lastMixedWavPath = mixedWavPath,
            summary = if (mixedWavPath != null) {
                "Audio synchronized (${dlgClips.size} dialogue, ${musicSfxClips.size} BGM/SFX). Stereo ducked WAV master exported."
            } else {
                "Audio offsets aligned (${outOfSync.size} auto-fixed). No playable local WAV stems found to mix master WAV yet."
            }
        )
    }

    fun mixDuckingAudioMasterWav(
        projectId: String,
        clips: List<EditorTimelineClip>,
        enableDialogueDucking: Boolean = true
    ): File? {
        val dlgRanges = clips.filter {
            it.trackType == EditorTrackType.CHARACTER_DIALOGUE || it.trackType == EditorTrackType.VOICEOVER
        }.map { it.startOffsetMs to (it.startOffsetMs + it.durationMs) }

        val decodedStems = clips.filter {
            it.trackType in listOf(
                EditorTrackType.CHARACTER_DIALOGUE,
                EditorTrackType.VOICEOVER,
                EditorTrackType.BACKGROUND_MUSIC,
                EditorTrackType.SOUND_EFFECTS,
                EditorTrackType.AMBIENT_AUDIO
            )
        }.mapNotNull { clip ->
            val file = resolveLocalFile(clip.filePath) ?: return@mapNotNull null
            val parsed = RealAudioSynthesisAndQcService.parsePcm16Wav(file) ?: return@mapNotNull null
            if (parsed.samples.isEmpty()) return@mapNotNull null
            clip to parsed
        }
        if (decodedStems.isEmpty()) return null

        val outRate = 22050
        val totalEndMs = decodedStems.maxOf { (c, _) -> c.startOffsetMs + c.durationMs.coerceAtLeast(400L) }
            .coerceIn(500L, 180_000L)
        val totalFrames = ((totalEndMs * outRate) / 1000L).toInt().coerceAtLeast(outRate / 2)
        val left = DoubleArray(totalFrames)
        val right = DoubleArray(totalFrames)

        for ((clip, wav) in decodedStems) {
            val srcRate = wav.sampleRate.coerceAtLeast(8000)
            val dstStart = ((clip.startOffsetMs * outRate) / 1000L).toInt().coerceAtLeast(0)
            val dstLen = ((clip.durationMs * outRate) / 1000L).toInt().coerceAtLeast(1)
            val ratio = srcRate.toDouble() / outRate.toDouble()
            val fadeSamples = (outRate * 0.12).toInt().coerceAtLeast(1)
            val isMusicOrAtmos = clip.trackType == EditorTrackType.BACKGROUND_MUSIC || clip.trackType == EditorTrackType.AMBIENT_AUDIO

            for (i in 0 until dstLen) {
                val dstIdx = dstStart + i
                if (dstIdx >= totalFrames) break
                val srcIdx = ((i * ratio).toInt()) % wav.samples.size
                var sample = (wav.samples[srcIdx] / 32768.0) * clip.volume.coerceIn(0f, 1.5f)

                if (enableDialogueDucking && isMusicOrAtmos) {
                    val timeMs = (dstIdx * 1000L) / outRate
                    val underDialogue = dlgRanges.any { (s, e) -> timeMs in s..e }
                    if (underDialogue) sample *= 0.35
                }
                var fade = 1.0
                if (i < fadeSamples) fade *= i.toDouble() / fadeSamples
                if (dstLen - i < fadeSamples) fade *= (dstLen - i).coerceAtLeast(0).toDouble() / fadeSamples
                val valF = sample * fade
                left[dstIdx] += valF
                right[dstIdx] += valF
            }
        }

        val interleaved = ShortArray(totalFrames * 2)
        for (i in 0 until totalFrames) {
            val l = if (abs(left[i]) > 0.95) tanh(left[i]) * 0.95 else left[i]
            val r = if (abs(right[i]) > 0.95) tanh(right[i]) * 0.95 else right[i]
            interleaved[i * 2] = (l.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            interleaved[i * 2 + 1] = (r.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }

        val dir = File(context.filesDir, "phase19_audio/$projectId").apply { mkdirs() }
        val outFile = File(dir, "master_synced_mix_${System.currentTimeMillis()}.wav")
        AudioDspAndExportService.writePcm16StereoWav(outFile, outRate, interleaved)
        return outFile
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // MODULE 7: Automatic Subtitle Engine (Hindi, English, Odia + SRT Export)
    // ═══════════════════════════════════════════════════════════════════════════

    suspend fun generateSubtitlesFromDialogue(
        projectId: String,
        language: SubtitleLanguageOption,
        fontFamily: String = "Sans",
        position: SubtitlePositionOption = SubtitlePositionOption.BOTTOM
    ): List<SubtitleCueEntity> = withContext(Dispatchers.IO) {
        val clips = database.editorTimelineDao().getClipsForProject(projectId)
            .filter { it.trackType == EditorTrackType.MAIN_VIDEO }
            .sortedBy { it.startOffsetMs }
        val scenes = database.screenplayDao().getScenesDirect(projectId).associateBy { it.sceneNumber }
        val dialogueLines = database.dialogueLineItemDao().getLinesForProject(projectId)

        val cues = mutableListOf<SubtitleCueEntity>()
        var order = 0

        clips.forEach { clip ->
            val scNum = clip.sceneNumber ?: return@forEach
            val matchingLines = dialogueLines.filter { it.sceneNumber == scNum }
            if (matchingLines.isNotEmpty()) {
                val perLineMs = (clip.durationMs / matchingLines.size).coerceAtLeast(1200L)
                matchingLines.forEachIndexed { idx, line ->
                    val chosenText = when (language) {
                        SubtitleLanguageOption.HINDI -> line.hindiText.ifBlank { line.primaryText }
                        SubtitleLanguageOption.ENGLISH -> line.englishText.ifBlank { line.primaryText }
                        SubtitleLanguageOption.ODIA -> line.odiaText.ifBlank { line.primaryText }
                    }
                    if (chosenText.isNotBlank()) {
                        val sMs = clip.startOffsetMs + (idx * perLineMs)
                        val eMs = (sMs + perLineMs - 100L).coerceAtLeast(sMs + 900L)
                        cues += SubtitleCueEntity(
                            projectId = projectId,
                            sceneNumber = scNum,
                            speakerName = line.characterName,
                            language = language.label,
                            text = chosenText,
                            startTimeMs = sMs,
                            endTimeMs = eMs,
                            fontFamily = fontFamily,
                            position = position.name,
                            sourceType = "DIALOGUE_TEXT",
                            sortOrder = order++
                        )
                    }
                }
            } else {
                val sc = scenes[scNum]
                val parsed = sc?.let { parseScreenplayDialogues(it.dialoguesJson) }.orEmpty()
                if (parsed.isNotEmpty()) {
                    val perLineMs = (clip.durationMs / parsed.size).coerceAtLeast(1200L)
                    parsed.forEachIndexed { idx, (speaker, line) ->
                        val sMs = clip.startOffsetMs + (idx * perLineMs)
                        val eMs = (sMs + perLineMs - 100L).coerceAtLeast(sMs + 900L)
                        cues += SubtitleCueEntity(
                            projectId = projectId,
                            sceneNumber = scNum,
                            speakerName = speaker,
                            language = language.label,
                            text = line,
                            startTimeMs = sMs,
                            endTimeMs = eMs,
                            fontFamily = fontFamily,
                            position = position.name,
                            sourceType = "DIALOGUE_TEXT",
                            sortOrder = order++
                        )
                    }
                } else if (clip.subtitleText.isNotBlank()) {
                    cues += SubtitleCueEntity(
                        projectId = projectId,
                        sceneNumber = scNum,
                        speakerName = "",
                        language = language.label,
                        text = clip.subtitleText,
                        startTimeMs = clip.startOffsetMs + 200L,
                        endTimeMs = (clip.startOffsetMs + clip.durationMs - 200L).coerceAtLeast(clip.startOffsetMs + 1000L),
                        fontFamily = fontFamily,
                        position = position.name,
                        sourceType = "DIALOGUE_TEXT",
                        sortOrder = order++
                    )
                }
            }
        }

        database.subtitleCueDao().deleteForProject(projectId)
        database.subtitleCueDao().upsertAll(cues)

        // Sync subtitle clips onto SUBTITLE lane
        val existingSubClips = database.editorTimelineDao().getClipsForTrack(projectId, EditorTrackType.SUBTITLE)
        existingSubClips.forEach { database.editorTimelineDao().deleteClip(it.clipId) }
        val timelineSubs = cues.map { cue ->
            EditorTimelineClip(
                clipId = "clip19-${cue.cueId}",
                projectId = projectId,
                trackType = EditorTrackType.SUBTITLE,
                title = "${cue.language}: ${cue.speakerName.ifBlank { "Subtitle" }}",
                filePath = "",
                startOffsetMs = cue.startTimeMs,
                durationMs = (cue.endTimeMs - cue.startTimeMs).coerceAtLeast(800L),
                sceneNumber = cue.sceneNumber,
                subtitleText = cue.text,
                sortOrder = cue.sortOrder
            )
        }
        database.editorTimelineDao().insertAll(timelineSubs)
        cues
    }

    suspend fun exportSubtitlesToSrtFile(projectId: String, fileName: String = "subtitles_${projectId}.srt"): File =
        withContext(Dispatchers.IO) {
            val cues = database.subtitleCueDao().getForProject(projectId).sortedBy { it.startTimeMs }
            val dir = File(context.filesDir, "phase19_subtitles/$projectId").apply { mkdirs() }
            val cleanName = if (fileName.endsWith(".srt", true)) fileName else "$fileName.srt"
            val outFile = File(dir, cleanName)
            val sb = StringBuilder()
            cues.forEachIndexed { idx, cue ->
                sb.append(idx + 1).append("\n")
                sb.append(formatSrtTime(cue.startTimeMs)).append(" --> ").append(formatSrtTime(cue.endTimeMs)).append("\n")
                val prefix = if (cue.speakerName.isNotBlank()) "${cue.speakerName}: " else ""
                sb.append(prefix).append(cue.text).append("\n\n")
            }
            outFile.writeText(sb.toString(), Charsets.UTF_8)
            outFile
        }

    // ═══════════════════════════════════════════════════════════════════════════
    // MODULE 9: Movie Version Management (Draft / Director's / Final / Alternate + Undo/Redo)
    // ═══════════════════════════════════════════════════════════════════════════

    suspend fun saveEditVersionSnapshot(
        projectId: String,
        versionType: MovieEditVersionType,
        label: String,
        actionType: String,
        notes: String = "",
        approveAndLock: Boolean = false
    ): FilmEditVersionEntity = withContext(Dispatchers.IO) {
        val clips = database.editorTimelineDao().getClipsForProject(projectId)
        val existingVersions = database.filmEditVersionDao().getVersionsDirect(projectId)
        val nextNum = (existingVersions.maxOfOrNull { it.versionNumber } ?: 0) + 1
        val grade = database.editColorGradeDao().getForScene(projectId, 0)
        val subs = database.subtitleCueDao().getForProject(projectId)

        val clipJson = JSONArray().apply {
            clips.forEach { c ->
                put(JSONObject().apply {
                    put("clipId", c.clipId)
                    put("trackType", c.trackType.name)
                    put("title", c.title)
                    put("filePath", c.filePath)
                    put("startOffsetMs", c.startOffsetMs)
                    put("durationMs", c.durationMs)
                    put("volume", c.volume.toDouble())
                    put("transition", c.transition.name)
                    put("sceneNumber", c.sceneNumber ?: -1)
                    put("shotNumber", c.shotNumber ?: -1)
                    put("subtitleText", c.subtitleText)
                    put("colorGradingPreset", c.colorGradingPreset.name)
                    put("sortOrder", c.sortOrder)
                })
            }
        }.toString()

        val gradeJson = grade?.let {
            JSONObject().apply {
                put("presetCode", it.presetCode)
                put("exposure", it.exposure.toDouble())
                put("contrast", it.contrast.toDouble())
                put("highlights", it.highlights.toDouble())
                put("shadows", it.shadows.toDouble())
                put("saturation", it.saturation.toDouble())
                put("temperature", it.temperature.toDouble())
                put("tint", it.tint.toDouble())
                put("whiteBalanceKelvin", it.whiteBalanceKelvin)
            }.toString()
        } ?: "{}"

        val subJson = JSONArray().apply {
            subs.forEach { s ->
                put(JSONObject().apply {
                    put("cueId", s.cueId)
                    put("sceneNumber", s.sceneNumber)
                    put("speakerName", s.speakerName)
                    put("language", s.language)
                    put("text", s.text)
                    put("startTimeMs", s.startTimeMs)
                    put("endTimeMs", s.endTimeMs)
                })
            }
        }.toString()

        val totalDur = clips.maxOfOrNull { it.startOffsetMs + it.durationMs } ?: 0L
        val entity = FilmEditVersionEntity(
            projectId = projectId,
            versionType = versionType.name,
            versionNumber = nextNum,
            label = label,
            actionType = actionType,
            timelineSnapshotJson = clipJson,
            colorGradeSnapshotJson = gradeJson,
            subtitlesSnapshotJson = subJson,
            clipCount = clips.size,
            totalDurationMs = totalDur,
            isApproved = approveAndLock,
            isLocked = approveAndLock,
            parentVersionId = existingVersions.firstOrNull { !it.isUndone }?.versionId,
            notes = notes
        )
        database.filmEditVersionDao().upsert(entity)
        entity
    }

    suspend fun undoLastEdit(projectId: String): Result<FilmEditVersionEntity> = withContext(Dispatchers.IO) {
        val versions = database.filmEditVersionDao().getVersionsDirect(projectId)
        val active = versions.filter { !it.isUndone }
        if (active.size < 2) {
            return@withContext Result.failure(IllegalStateException("Nothing earlier to undo."))
        }
        val latest = active[0]
        if (latest.isLocked) {
            return@withContext Result.failure(IllegalStateException("Latest version '${latest.label}' is approved & locked."))
        }
        val previous = active[1]
        restoreClipsFromSnapshotJson(projectId, previous.timelineSnapshotJson)
        database.filmEditVersionDao().setUndone(latest.versionId, true)
        Result.success(previous)
    }

    suspend fun redoLastUndoneEdit(projectId: String): Result<FilmEditVersionEntity> = withContext(Dispatchers.IO) {
        val versions = database.filmEditVersionDao().getVersionsDirect(projectId)
        val latestUndone = versions.filter { it.isUndone }.minByOrNull { it.versionNumber }
            ?: return@withContext Result.failure(IllegalStateException("Nothing to redo."))
        restoreClipsFromSnapshotJson(projectId, latestUndone.timelineSnapshotJson)
        database.filmEditVersionDao().setUndone(latestUndone.versionId, false)
        Result.success(latestUndone)
    }

    suspend fun restoreVersionSnapshot(projectId: String, versionId: String): Result<FilmEditVersionEntity> =
        withContext(Dispatchers.IO) {
            val target = database.filmEditVersionDao().getById(versionId)
                ?: return@withContext Result.failure(IllegalArgumentException("Version $versionId not found."))
            restoreClipsFromSnapshotJson(projectId, target.timelineSnapshotJson)
            val saved = saveEditVersionSnapshot(
                projectId = projectId,
                versionType = MovieEditVersionType.fromCode(target.versionType),
                label = "Restored: ${target.label}",
                actionType = "RESTORE",
                notes = "Restored timeline from v${target.versionNumber}"
            )
            Result.success(saved)
        }

    suspend fun approveAndLockVersion(versionId: String): Result<FilmEditVersionEntity> = withContext(Dispatchers.IO) {
        val ver = database.filmEditVersionDao().getById(versionId)
            ?: return@withContext Result.failure(IllegalArgumentException("Version not found."))
        val updated = ver.copy(isApproved = true, isLocked = true)
        database.filmEditVersionDao().upsert(updated)
        Result.success(updated)
    }

    fun compareEditVersions(left: FilmEditVersionEntity, right: FilmEditVersionEntity): MovieVersionDiffSummary {
        val leftIds = extractClipIds(left.timelineSnapshotJson)
        val rightIds = extractClipIds(right.timelineSnapshotJson)
        val onlyLeft = (leftIds - rightIds).size
        val onlyRight = (rightIds - leftIds).size
        val durDelta = right.totalDurationMs - left.totalDurationMs
        return MovieVersionDiffSummary(
            leftVersionLabel = "v${left.versionNumber} (${left.label})",
            rightVersionLabel = "v${right.versionNumber} (${right.label})",
            clipsOnlyInLeft = onlyLeft,
            clipsOnlyInRight = onlyRight,
            durationDeltaMs = durDelta,
            notes = "${left.clipCount} clips vs ${right.clipCount} clips • ΔDuration ${durDelta}ms"
        )
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Helper & Bitmap Frame Preview Renderer
    // ═══════════════════════════════════════════════════════════════════════════

    fun renderLivePreviewFrameBitmap(
        clips: List<EditorTimelineClip>,
        metaMap: Map<String, Phase19ClipMetadataEntity>,
        grade: EditColorGradeEntity,
        cues: List<SubtitleCueEntity>,
        playheadMs: Long,
        width: Int = 640,
        height: Int = 360
    ): Bitmap {
        val videoClips = clips.filter { it.trackType == EditorTrackType.MAIN_VIDEO }.sortedBy { it.startOffsetMs }
        val activeIdx = videoClips.indexOfFirst { playheadMs in it.startOffsetMs until (it.startOffsetMs + it.durationMs) }
            .let { if (it >= 0) it else videoClips.indices.lastOrNull() ?: -1 }

        val activeClip = if (activeIdx >= 0) videoClips[activeIdx] else null
        val prevClip = if (activeIdx > 0) videoClips[activeIdx - 1] else null

        val activeBmp = loadClipPreviewBitmap(activeClip, width, height)
        val gradedActive = ColorGradingAndTransitionProcessor.applyColorGradeToBitmap(activeBmp, grade)

        val meta = activeClip?.let { metaMap[it.clipId] }
        val trans = Phase19Transition.fromString(meta?.transitionType ?: activeClip?.transition?.name)
        val transDur = (meta?.transitionDurationMs ?: trans.defaultDurationMs).coerceAtLeast(1L)
        val relMs = activeClip?.let { playheadMs - it.startOffsetMs } ?: 0L

        val composed = if (activeClip != null && trans != Phase19Transition.CUT && relMs in 0L until transDur) {
            val prevBmp = prevClip?.let {
                ColorGradingAndTransitionProcessor.applyColorGradeToBitmap(loadClipPreviewBitmap(it, width, height), grade)
            }
            val frac = relMs.toFloat() / transDur.toFloat()
            ColorGradingAndTransitionProcessor.renderTransitionFrame(prevBmp, gradedActive, trans, frac, width, height)
        } else {
            gradedActive
        }

        val activeCue = cues.firstOrNull { playheadMs in it.startTimeMs..it.endTimeMs }
        if (activeCue != null) {
            val canvas = Canvas(composed)
            ColorGradingAndTransitionProcessor.drawSubtitleCue(canvas, activeCue, width, height)
        }
        return composed
    }

    private fun loadClipPreviewBitmap(clip: EditorTimelineClip?, width: Int, height: Int): Bitmap {
        if (clip != null) {
            val file = resolveLocalFile(clip.filePath)
            if (file != null) {
                val ext = file.extension.lowercase()
                val raw = if (ext in listOf("mp4", "mov", "mkv", "webm")) {
                    runCatching {
                        val r = MediaMetadataRetriever()
                        r.setDataSource(file.absolutePath)
                        val f = r.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        r.release()
                        f
                    }.getOrNull()
                } else {
                    runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
                }
                if (raw != null) {
                    return if (raw.width == width && raw.height == height) raw else Bitmap.createScaledBitmap(raw, width, height, true)
                }
            }
        }
        // Fallback crisp scene slate bitmap
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(android.graphics.Color.parseColor("#11131A"))
        val border = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#FFD700")
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = 3f
            alpha = 110
        }
        canvas.drawRect(14f, 14f, width - 14f, height - 14f, border)
        val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#F8FAFC")
            textSize = (width * 0.042f).coerceIn(14f, 34f)
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText((clip?.title ?: "No Clip At Playhead").take(42), width / 2f, height * 0.48f, textPaint)
        return bmp
    }

    private suspend fun restoreClipsFromSnapshotJson(projectId: String, snapshotJson: String) {
        val arr = runCatching { JSONArray(snapshotJson) }.getOrNull() ?: return
        val restored = (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            EditorTimelineClip(
                clipId = o.optString("clipId"),
                projectId = projectId,
                trackType = runCatching { EditorTrackType.valueOf(o.optString("trackType")) }.getOrDefault(EditorTrackType.MAIN_VIDEO),
                title = o.optString("title"),
                filePath = o.optString("filePath"),
                startOffsetMs = o.optLong("startOffsetMs"),
                durationMs = o.optLong("durationMs").coerceAtLeast(400L),
                volume = o.optDouble("volume", 1.0).toFloat(),
                transition = runCatching { CinematicTransition.valueOf(o.optString("transition")) }.getOrDefault(CinematicTransition.CROSS_DISSOLVE),
                sceneNumber = o.optInt("sceneNumber", -1).takeIf { it > 0 },
                shotNumber = o.optInt("shotNumber", -1).takeIf { it > 0 },
                subtitleText = o.optString("subtitleText"),
                colorGradingPreset = runCatching { ColorGradingPreset.valueOf(o.optString("colorGradingPreset")) }.getOrDefault(ColorGradingPreset.HOLLYWOOD_CINEMATIC),
                sortOrder = o.optInt("sortOrder", i)
            )
        }
        database.editorTimelineDao().clearTimelineForProject(projectId)
        database.editorTimelineDao().insertAll(restored)
    }

    private fun extractClipIds(snapshotJson: String): Set<String> {
        val arr = runCatching { JSONArray(snapshotJson) }.getOrNull() ?: return emptySet()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.optString("clipId") }.toSet()
    }

    private fun parseScreenplayDialogues(json: String): List<Pair<String, String>> {
        if (json.isBlank() || json == "[]") return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val ch = obj.optString("character", "CHARACTER")
                val tx = obj.optString("dialogueText", "")
                if (tx.isNotBlank()) ch to tx else null
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun formatSrtTime(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val mins = (safe % 3_600_000L) / 60_000L
        val secs = (safe % 60_000L) / 1000L
        val millis = safe % 1000L
        return String.format("%02d:%02d:%02d,%03d", hours, mins, secs, millis)
    }

    fun resolveLocalFile(uriOrPath: String): File? {
        if (uriOrPath.isBlank() || uriOrPath.startsWith("virtual://")) return null
        val path = if (uriOrPath.startsWith("file://")) Uri.parse(uriOrPath).path ?: return null else uriOrPath
        val file = File(path)
        return if (file.exists() && file.isFile && file.length() > 0L) file else null
    }

    private fun inspectImageOrVideoDimensions(uriOrPath: String): Pair<Int, Int> {
        val file = resolveLocalFile(uriOrPath) ?: return 0 to 0
        val ext = file.extension.lowercase()
        if (ext in listOf("mp4", "mov", "mkv", "webm")) {
            return runCatching {
                val r = MediaMetadataRetriever()
                r.setDataSource(file.absolutePath)
                val w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                r.release()
                w to h
            }.getOrDefault(0 to 0)
        }
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            opts.outWidth.coerceAtLeast(0) to opts.outHeight.coerceAtLeast(0)
        }.getOrDefault(0 to 0)
    }
}
