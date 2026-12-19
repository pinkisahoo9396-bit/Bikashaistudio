package com.example.director

import com.example.data.local.SceneShotSelectionDao
import com.example.data.local.SceneShotSelectionEntity
import com.example.data.local.ScreenplaySceneEntity

/**
 * Module 4: Intelligent Shot Selection (AI Shot Director).
 *
 * Analyzes each scene's story context, character emotions, dialogue, action, pacing, and visual
 * continuity to recommend tailored shot sequences across all 10 industry shot types, allowing
 * user editing, approval, and locking.
 */
class IntelligentShotDirector(
    private val shotSelectionDao: SceneShotSelectionDao
) {

    suspend fun recommendShotsForScene(
        projectId: String,
        scene: ScreenplaySceneEntity,
        previousSceneLastShot: SceneShotSelectionEntity? = null,
        forceRegenerateUnlocked: Boolean = false
    ): List<SceneShotSelectionEntity> {
        val existing = shotSelectionDao.getForScene(projectId, scene.sceneNumber)
        if (existing.isNotEmpty() && !forceRegenerateUnlocked) {
            return existing
        }

        // Preserve any shots locked by the user (Module 12)
        val lockedShotsByNum = existing.filter { it.isLocked }.associateBy { it.shotNumber }

        val action = scene.actionDescription.lowercase()
        val emotion = scene.emotionalDirection.ifBlank { "Dramatic tension" }
        val hasDialogue = scene.dialoguesJson.isNotBlank() && scene.dialoguesJson != "[]"
        val isActionHeavy = action.contains("fight") || action.contains("chase") || action.contains("run") ||
            action.contains("explosion") || action.contains("surge") || action.contains("battle")
        val isRevealOrDetail = action.contains("key") || action.contains("artifact") || action.contains("screen") ||
            action.contains("sensor") || action.contains("letter") || action.contains("eyes")

        val generated = mutableListOf<SceneShotSelectionEntity>()
        val continuityBase = if (previousSceneLastShot != null) {
            "Match eyeline & color temperature exiting Scene ${previousSceneLastShot.sceneNumber} (${previousSceneLastShot.shotType})."
        } else {
            "Opening baseline spatial orientation at ${scene.location} (${scene.timeOfDay})."
        }

        // Shot 1: Always orient audience (ESTABLISHING or WIDE)
        val openingShotType = if (scene.sceneNumber == 1 || scene.intExt.contains("EXT", ignoreCase = true)) {
            ShotType.ESTABLISHING
        } else {
            ShotType.WIDE
        }
        generated.add(
            buildShotEntity(
                projectId = projectId,
                sceneNumber = scene.sceneNumber,
                shotNumber = 1,
                type = openingShotType,
                cameraMovement = if (openingShotType == ShotType.ESTABLISHING) "Slow Aerial/Crane Reveal" else "Subtle Dolly Track",
                lighting = "${scene.timeOfDay} motivated key lighting for ${scene.location}",
                justification = "Establishes geography, scale, and atmosphere for ${scene.sceneTitle}.",
                pacingSeconds = 5,
                emotionalBeat = emotion,
                continuityNote = continuityBase
            )
        )

        // Shot 2: Subject framing / kinetic action (TRACKING, MEDIUM, or POV)
        val midShotType = when {
            isActionHeavy -> ShotType.TRACKING
            action.contains("sees") || action.contains("looks") || action.contains("pov") -> ShotType.POV
            else -> ShotType.MEDIUM
        }
        generated.add(
            buildShotEntity(
                projectId = projectId,
                sceneNumber = scene.sceneNumber,
                shotNumber = 2,
                type = midShotType,
                cameraMovement = if (midShotType == ShotType.TRACKING) "3-Axis Gimbal Lead Tracking" else "Slow Push-In",
                lighting = "Subject rim separation matching ${scene.timeOfDay} ambience",
                justification = "Connects character movement and immediate stakes in '${scene.sceneTitle}'.",
                pacingSeconds = if (isActionHeavy) 4 else 6,
                emotionalBeat = emotion,
                continuityNote = "Maintain consistent screen direction from Shot 1."
            )
        )

        // Shot 3: Dialogue interaction / emotional peak (OVER_THE_SHOULDER, CLOSE_UP, or REACTION)
        val peakShotType = when {
            hasDialogue && scene.characterNamesJson.contains(",") -> ShotType.OVER_THE_SHOULDER
            hasDialogue -> ShotType.CLOSE_UP
            else -> ShotType.REACTION
        }
        generated.add(
            buildShotEntity(
                projectId = projectId,
                sceneNumber = scene.sceneNumber,
                shotNumber = 3,
                type = peakShotType,
                cameraMovement = "Locked Tripod / Subtle Steadicam Breathe",
                lighting = "3:1 dramatic facial modeling with catchlights",
                justification = if (hasDialogue) "Grounds spoken subtext and conversational tension." else "Captures character reaction without dialogue.",
                pacingSeconds = 5,
                emotionalBeat = "$emotion (Peak Beat)",
                continuityNote = "Enforce 180-degree rule across dialogue coverage."
            )
        )

        // Shot 4: Intimate / story object punctuation (EXTREME_CLOSE_UP, REACTION, or INSERT)
        val closingShotType = when {
            isRevealOrDetail -> ShotType.INSERT
            emotion.contains("fear", ignoreCase = true) || emotion.contains("resolve", ignoreCase = true) || emotion.contains("intense", ignoreCase = true) -> ShotType.EXTREME_CLOSE_UP
            else -> ShotType.REACTION
        }
        generated.add(
            buildShotEntity(
                projectId = projectId,
                sceneNumber = scene.sceneNumber,
                shotNumber = 4,
                type = closingShotType,
                cameraMovement = "Static Focus Pull",
                lighting = "High-contrast accent highlighting key story detail",
                justification = "Punctuates scene ending before '${scene.sceneTransition}'.",
                pacingSeconds = 3,
                emotionalBeat = "Transition Out ($emotion)",
                continuityNote = "Clean outgoing cut ready for ${scene.sceneTransition}."
            )
        )

        val merged = generated.map { candidate ->
            lockedShotsByNum[candidate.shotNumber] ?: candidate
        }
        shotSelectionDao.upsertAll(merged)
        return merged
    }

    suspend fun updateShotSelection(
        projectId: String,
        sceneNumber: Int,
        shotNumber: Int,
        newShotType: ShotType,
        newCameraMovement: String? = null,
        newJustification: String? = null
    ): Result<SceneShotSelectionEntity> {
        val current = shotSelectionDao.getForScene(projectId, sceneNumber).find { it.shotNumber == shotNumber }
            ?: return Result.failure(IllegalArgumentException("Shot #$shotNumber for Scene #$sceneNumber not found."))
        if (current.isLocked) {
            return Result.failure(IllegalStateException("Shot #$shotNumber in Scene #$sceneNumber is LOCKED. Unlock before editing."))
        }
        val updated = current.copy(
            shotType = newShotType.name,
            lensSpec = newShotType.defaultLens,
            cameraMovement = newCameraMovement ?: current.cameraMovement,
            dramaticJustification = newJustification ?: current.dramaticJustification,
            isApproved = false,
            updatedAt = System.currentTimeMillis()
        )
        shotSelectionDao.upsertShot(updated)
        return Result.success(updated)
    }

    suspend fun setShotApproval(projectId: String, sceneNumber: Int, shotNumber: Int, approved: Boolean) {
        val current = shotSelectionDao.getForScene(projectId, sceneNumber).find { it.shotNumber == shotNumber } ?: return
        shotSelectionDao.upsertShot(current.copy(isApproved = approved, updatedAt = System.currentTimeMillis()))
    }

    suspend fun setShotLocked(projectId: String, sceneNumber: Int, shotNumber: Int, locked: Boolean) {
        val current = shotSelectionDao.getForScene(projectId, sceneNumber).find { it.shotNumber == shotNumber } ?: return
        shotSelectionDao.upsertShot(current.copy(isLocked = locked, updatedAt = System.currentTimeMillis()))
    }

    private fun buildShotEntity(
        projectId: String,
        sceneNumber: Int,
        shotNumber: Int,
        type: ShotType,
        cameraMovement: String,
        lighting: String,
        justification: String,
        pacingSeconds: Int,
        emotionalBeat: String,
        continuityNote: String
    ): SceneShotSelectionEntity {
        return SceneShotSelectionEntity(
            projectId = projectId,
            sceneNumber = sceneNumber,
            shotNumber = shotNumber,
            shotType = type.name,
            lensSpec = type.defaultLens,
            cameraMovement = cameraMovement,
            lightingNotes = lighting,
            dramaticJustification = justification,
            pacingSeconds = pacingSeconds,
            emotionalBeat = emotionalBeat,
            visualContinuityNote = continuityNote
        )
    }
}
