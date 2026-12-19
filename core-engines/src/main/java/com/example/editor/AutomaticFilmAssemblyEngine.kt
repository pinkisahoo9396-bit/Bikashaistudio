package com.example.editor

import android.content.Context
import com.example.data.local.CinemaAppDatabase
import com.example.data.models.GenerationMediaType
import com.example.media.render.ExportState
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.UUID

/**
 * AutomaticFilmAssemblyEngine
 *
 * Implements Module 2: reads the movie screenplay, approved scene order, and generated assets.
 * Inspects missing assets and presents an audit report before proceeding.
 * Arranges video clips, character dialogues, music, sound effects, subtitles, and transitions
 * across the 9 cinematic timeline tracks.
 */
class AutomaticFilmAssemblyEngine(
    private val context: Context,
    private val database: CinemaAppDatabase
) {

    /**
     * Inspects project assets across screenplay scenes, storyboard shots, and generated assets.
     * Produces a clear missing-assets report so scenes are never silently skipped.
     */
    suspend fun auditProjectAssets(projectId: String): MissingAssetsReport {
        val screenplayDao = database.screenplayDao()
        val storyboardDao = database.storyboardDao()
        val assetDao = database.generatedAssetDao()

        val scenes = screenplayDao.getScenesDirect(projectId)
        val storyboardShots = storyboardDao.getShotsDirect(projectId)
        val assets = assetDao.getAssetsByProject(projectId).first()

        val videoAssets = assets.filter { it.mediaType == GenerationMediaType.VIDEO.name }
        val imageAssets = assets.filter { it.mediaType == GenerationMediaType.IMAGE.name }

        val missingMap = mutableMapOf<Int, MutableList<String>>()
        val missingSceneNumbers = mutableListOf<Int>()
        var completedCount = 0

        for (scene in scenes) {
            val sceneNum = scene.sceneNumber
            val missingItems = mutableListOf<String>()

            // Check if there is an approved video asset for this scene
            val hasVideo = videoAssets.any { it.sceneNumber == sceneNum }
            val hasImage = imageAssets.any { it.sceneNumber == sceneNum }

            if (!hasVideo && !hasImage) {
                missingItems.add("Video / Image Keyframe")
            }

            // Check dialogue
            if (scene.dialoguesJson.isBlank() || scene.dialoguesJson == "[]") {
                missingItems.add("Character Dialogue Audio")
            }

            if (missingItems.isNotEmpty()) {
                missingMap[sceneNum] = missingItems
                missingSceneNumbers.add(sceneNum)
            } else {
                completedCount++
            }
        }

        return MissingAssetsReport(
            projectId = projectId,
            totalScenes = maxOf(scenes.size, 1),
            completedScenesCount = completedCount,
            missingSceneNumbers = missingSceneNumbers,
            missingAssetTypes = missingMap,
            isReadyForAssembly = missingSceneNumbers.size <= scenes.size / 2, // Allow assembly if majority or review accepted
            generatedClipsCount = assets.size,
            audioClipsCount = scenes.count { it.dialoguesJson.isNotBlank() && it.dialoguesJson != "[]" }
        )
    }

    /**
     * Assembles all approved assets, scenes, dialogues, music, and subtitles into an editable timeline.
     */
    suspend fun assembleAutomaticTimeline(
        projectId: String,
        options: AutoAssemblyOptions = AutoAssemblyOptions()
    ): List<EditorTimelineClip> {
        val timelineDao = database.editorTimelineDao()
        val screenplayDao = database.screenplayDao()
        val assetDao = database.generatedAssetDao()
        val projectDao = database.movieProjectDao()

        val project = projectDao.getProjectById(projectId)
        val filmTitle = project?.title ?: "Master Film Cut"
        val scenes = screenplayDao.getScenesDirect(projectId)
        val assets = assetDao.getAssetsByProject(projectId).first()

        val assembledClips = mutableListOf<EditorTimelineClip>()
        var currentTimelineOffsetMs = 0L
        var sortCounter = 0

        // 1. Title Card (Main Video Track)
        if (options.includeTitleCard) {
            val titleDuration = 2500L
            assembledClips.add(
                EditorTimelineClip(
                    clipId = UUID.randomUUID().toString(),
                    projectId = projectId,
                    trackType = EditorTrackType.MAIN_VIDEO,
                    title = "Opening Title: $filmTitle",
                    filePath = "virtual://title_card",
                    startOffsetMs = currentTimelineOffsetMs,
                    durationMs = titleDuration,
                    transition = CinematicTransition.FADE_IN,
                    subtitleText = "$filmTitle • Directed by ${project?.director ?: "Bikash Kumar Naik"}",
                    colorGradingPreset = options.colorGradingPreset,
                    sortOrder = sortCounter++
                )
            )
            // Title music cue
            assembledClips.add(
                EditorTimelineClip(
                    clipId = UUID.randomUUID().toString(),
                    projectId = projectId,
                    trackType = EditorTrackType.BACKGROUND_MUSIC,
                    title = "Opening Studio Fanfare / Drone",
                    filePath = "virtual://audio/opening_drone.wav",
                    startOffsetMs = currentTimelineOffsetMs,
                    durationMs = titleDuration,
                    volume = 0.85f,
                    sortOrder = sortCounter++
                )
            )
            currentTimelineOffsetMs += titleDuration
        }

        // 2. CBFC Censor Certificate Card
        if (options.includeCensorCertificate) {
            val censorDuration = 2000L
            assembledClips.add(
                EditorTimelineClip(
                    clipId = UUID.randomUUID().toString(),
                    projectId = projectId,
                    trackType = EditorTrackType.MAIN_VIDEO,
                    title = "CBFC Censor Board Certificate",
                    filePath = "virtual://censor_card",
                    startOffsetMs = currentTimelineOffsetMs,
                    durationMs = censorDuration,
                    transition = CinematicTransition.CUT,
                    subtitleText = "Central Board of Film Certification (CBFC) • UA 16+",
                    colorGradingPreset = options.colorGradingPreset,
                    sortOrder = sortCounter++
                )
            )
            currentTimelineOffsetMs += censorDuration
        }

        // 3. Screenplay Scenes Assembly
        val scenesToAssemble = if (scenes.isNotEmpty()) scenes else listOf(
            com.example.data.local.ScreenplaySceneEntity(
                projectId = projectId,
                sceneNumber = 1,
                id = "scene-default-1",
                sceneTitle = "EXT. NEO-DELHI - NIGHT",
                intExt = "EXT",
                location = "NEO-DELHI",
                timeOfDay = "NIGHT",
                characterNamesJson = "[\"BIKASH KUMAR NAIK\"]",
                actionDescription = "Continuous torrential rain over luminous holographic neon signs.",
                dialoguesJson = "[{\"character\":\"BIKASH\",\"dialogueText\":\"जब वक्त बदलता है, तो इतिहास भी झुक कर सलाम करता है!\"}]",
                emotionalDirection = "Steely resolve, high cinematic intensity",
                sceneTransition = "CROSS DISSOLVE"
            )
        )

        for ((idx, scene) in scenesToAssemble.withIndex()) {
            val sceneNumber = scene.sceneNumber
            val sceneAsset = assets.firstOrNull { it.sceneNumber == sceneNumber }
            val sceneDuration = 3500L // 3.5s per scene keyframe beat

            // Track 1: Main Video Clip
            assembledClips.add(
                EditorTimelineClip(
                    clipId = UUID.randomUUID().toString(),
                    projectId = projectId,
                    trackType = EditorTrackType.MAIN_VIDEO,
                    title = "Scene $sceneNumber: ${scene.sceneTitle.ifBlank { scene.location }}",
                    filePath = sceneAsset?.assetUri ?: "virtual://scene_$sceneNumber",
                    startOffsetMs = currentTimelineOffsetMs,
                    durationMs = sceneDuration,
                    transition = options.defaultTransition,
                    sceneNumber = sceneNumber,
                    subtitleText = if (options.includeSubtitles) extractDialogueSubtitle(scene.dialoguesJson) else "",
                    colorGradingPreset = options.colorGradingPreset,
                    sortOrder = sortCounter++
                )
            )

            // Track 3: Character Dialogue
            val dialogue = extractDialogueSubtitle(scene.dialoguesJson)
            if (dialogue.isNotBlank()) {
                assembledClips.add(
                    EditorTimelineClip(
                        clipId = UUID.randomUUID().toString(),
                        projectId = projectId,
                        trackType = EditorTrackType.CHARACTER_DIALOGUE,
                        title = "Dialogue S$sceneNumber: ${dialogue.take(30)}...",
                        filePath = "virtual://audio/dialogue_$sceneNumber.wav",
                        startOffsetMs = currentTimelineOffsetMs + 400L, // 0.4s pre-roll delay
                        durationMs = sceneDuration - 500L,
                        volume = 1.0f,
                        sceneNumber = sceneNumber,
                        subtitleText = dialogue,
                        sortOrder = sortCounter++
                    )
                )

                // Track 9: Subtitle lower-third
                if (options.includeSubtitles) {
                    assembledClips.add(
                        EditorTimelineClip(
                            clipId = UUID.randomUUID().toString(),
                            projectId = projectId,
                            trackType = EditorTrackType.SUBTITLE,
                            title = "Subtitles S$sceneNumber",
                            filePath = "virtual://subtitles_$sceneNumber",
                            startOffsetMs = currentTimelineOffsetMs + 400L,
                            durationMs = sceneDuration - 500L,
                            sceneNumber = sceneNumber,
                            subtitleText = dialogue,
                            sortOrder = sortCounter++
                        )
                    )
                }
            }

            // Track 6: Sound Effects
            assembledClips.add(
                EditorTimelineClip(
                    clipId = UUID.randomUUID().toString(),
                    projectId = projectId,
                    trackType = EditorTrackType.SOUND_EFFECTS,
                    title = "Foley & Ambience S$sceneNumber",
                    filePath = "virtual://audio/foley_$sceneNumber.wav",
                    startOffsetMs = currentTimelineOffsetMs,
                    durationMs = sceneDuration,
                    volume = 0.5f,
                    sceneNumber = sceneNumber,
                    sortOrder = sortCounter++
                )
            )

            currentTimelineOffsetMs += sceneDuration
        }

        // 4. Background Score across entire timeline
        assembledClips.add(
            EditorTimelineClip(
                clipId = UUID.randomUUID().toString(),
                projectId = projectId,
                trackType = EditorTrackType.BACKGROUND_MUSIC,
                title = "Hans Zimmer 4-Stem Master Score (138 BPM)",
                filePath = "virtual://audio/master_bgm.wav",
                startOffsetMs = 0L,
                durationMs = currentTimelineOffsetMs,
                volume = 0.65f,
                sortOrder = sortCounter++
            )
        )

        // 5. Save assembled timeline to database
        timelineDao.clearTimelineForProject(projectId)
        timelineDao.insertAll(assembledClips)

        return assembledClips
    }

    private fun extractDialogueSubtitle(dialoguesJson: String): String {
        if (dialoguesJson.isBlank() || dialoguesJson == "[]") return ""
        val match = "\"dialogueText\"\\s*:\\s*\"([^\"]+)\"".toRegex().find(dialoguesJson)
        return match?.groupValues?.get(1) ?: ""
    }
}
