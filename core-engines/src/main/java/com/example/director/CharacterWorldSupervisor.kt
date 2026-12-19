package com.example.director

import com.example.data.local.CinemaAppDatabase
import com.example.editor.ContinuityAuditManager

/**
 * Module 5: Automatic Character and World Supervisor.
 *
 * Connects Character DNA and World Building records prior to scene generation:
 * - Reference image availability
 * - Approved appearance descriptions & clothing details
 * - Voice profiles
 * - Location references & scene environment
 * - Previous scene continuity
 *
 * Explicitly warns when selected providers cannot guarantee biometric identity preservation.
 */
class CharacterWorldSupervisor(
    private val database: CinemaAppDatabase,
    private val continuityAuditManager: ContinuityAuditManager
) {

    suspend fun inspectSceneReadiness(
        projectId: String,
        sceneNumber: Int,
        selectedProviderId: String
    ): WorldConsistencyAudit {
        val scenes = database.screenplayDao().getScenesDirect(projectId).sortedBy { it.sceneNumber }
        val characters = database.characterDnaDao().getCharactersDirect(projectId)
        val story = database.storyIntelligenceDao().getStory(projectId)
        val approvals = database.creativeApprovalDao().getForProject(projectId)
        val baseContinuity = continuityAuditManager.auditProjectContinuity(projectId)

        val currentScene = scenes.find { it.sceneNumber == sceneNumber }
        val prevScene = scenes.lastOrNull { it.sceneNumber < sceneNumber }

        val passed = mutableListOf<String>()
        val warnings = mutableListOf<CharacterWorldWarning>()

        if (currentScene == null) {
            warnings.add(
                CharacterWorldWarning(
                    sceneNumber = sceneNumber,
                    domain = "LOCATION",
                    severity = "CRITICAL",
                    message = "Scene #$sceneNumber does not exist in Screenplay database.",
                    recommendation = "Generate or create Scene #$sceneNumber before launching visual synthesis."
                )
            )
        } else {
            // Check location & environment
            if (currentScene.location.isBlank()) {
                warnings.add(
                    CharacterWorldWarning(
                        sceneNumber = sceneNumber,
                        domain = "LOCATION",
                        severity = "WARNING",
                        message = "Scene #$sceneNumber has no location reference name.",
                        recommendation = "Assign a world location in the Production Plan or Screenplay Editor."
                    )
                )
            } else {
                passed.add("Location reference set: ${currentScene.location} (${currentScene.timeOfDay})")
            }

            if (currentScene.actionDescription.isBlank()) {
                warnings.add(
                    CharacterWorldWarning(
                        sceneNumber = sceneNumber,
                        domain = "ENVIRONMENT",
                        severity = "WARNING",
                        message = "Scene #$sceneNumber lacks visual environment/action description.",
                        recommendation = "Describe lighting, weather, and blocking before generating frames."
                    )
                )
            } else {
                passed.add("Scene environment & blocking context present (${currentScene.actionDescription.length} chars).")
            }

            // Previous scene continuity check
            if (prevScene != null) {
                if (prevScene.timeOfDay.isNotBlank() &&
                    currentScene.timeOfDay.isNotBlank() &&
                    prevScene.location.equals(currentScene.location, ignoreCase = true) &&
                    prevScene.timeOfDay != currentScene.timeOfDay &&
                    currentScene.sceneTransition.contains("CONTINUOUS", ignoreCase = true)
                ) {
                    warnings.add(
                        CharacterWorldWarning(
                            sceneNumber = sceneNumber,
                            domain = "CONTINUITY",
                            severity = "WARNING",
                            message = "Time-of-day jumps from ${prevScene.timeOfDay} to ${currentScene.timeOfDay} across continuous cut at ${currentScene.location}.",
                            recommendation = "Update transition to 'DISSOLVE TO:' or align lighting time-of-day."
                        )
                    )
                } else {
                    passed.add("Prior scene (#${prevScene.sceneNumber} -> #$sceneNumber) transition continuity checked.")
                }
            }
        }

        // Character DNA supervision
        if (characters.isEmpty()) {
            warnings.add(
                CharacterWorldWarning(
                    sceneNumber = sceneNumber,
                    domain = "CHARACTER_REFERENCE",
                    severity = "CRITICAL",
                    message = "Zero Character DNA profiles registered for project.",
                    recommendation = "Create and approve Character DNA profiles before generating scene visuals or voices."
                )
            )
        } else {
            val charAppearanceApproved = approvals.any {
                it.assetCategory == CreativeDomain.CHARACTER_APPEARANCE.name &&
                    (it.approvalStatus == "APPROVED" || it.isLocked)
            }
            if (!charAppearanceApproved) {
                warnings.add(
                    CharacterWorldWarning(
                        sceneNumber = sceneNumber,
                        domain = "APPEARANCE",
                        severity = "WARNING",
                        message = "Character appearance profiles have not been explicitly approved/locked by user.",
                        recommendation = "Review and approve Character Appearance in User Approval Controls."
                    )
                )
            } else {
                passed.add("Character appearance approval verified.")
            }

            characters.forEach { char ->
                if (char.referenceImageUri.isNullOrBlank()) {
                    warnings.add(
                        CharacterWorldWarning(
                            sceneNumber = sceneNumber,
                            domain = "CHARACTER_REFERENCE",
                            severity = "WARNING",
                            message = "Character '${char.name}' has no uploaded reference image URI.",
                            recommendation = "Attach a character reference image to guide image-to-image consistency."
                        )
                    )
                } else {
                    passed.add("Reference image URI bound for ${char.name}.")
                }

                if (char.facialAppearance.isBlank()) {
                    warnings.add(
                        CharacterWorldWarning(
                            sceneNumber = sceneNumber,
                            domain = "APPEARANCE",
                            severity = "WARNING",
                            message = "Character '${char.name}' lacks detailed facial appearance description.",
                            recommendation = "Complete facial traits in Character DNA Manager."
                        )
                    )
                }
                if (char.clothing.isBlank()) {
                    warnings.add(
                        CharacterWorldWarning(
                            sceneNumber = sceneNumber,
                            domain = "CLOTHING",
                            severity = "WARNING",
                            message = "Character '${char.name}' lacks clothing/wardrobe details.",
                            recommendation = "Specify wardrobe palette and costume accessories for cross-scene consistency."
                        )
                    )
                }
                if (char.voiceDescription.isBlank()) {
                    warnings.add(
                        CharacterWorldWarning(
                            sceneNumber = sceneNumber,
                            domain = "VOICE_PROFILE",
                            severity = "WARNING",
                            message = "Character '${char.name}' has no defined voice profile.",
                            recommendation = "Specify vocal pitch/accent/cadence before Voice Generation."
                        )
                    )
                }
            }
        }

        if (story != null && story.visualStyle.isNotBlank()) {
            passed.add("World visual style locked: ${story.visualStyle}")
        }

        baseContinuity.warnings
            .filter { it.sceneNumber == sceneNumber }
            .forEach { cw ->
                warnings.add(
                    CharacterWorldWarning(
                        sceneNumber = cw.sceneNumber,
                        domain = "CONTINUITY",
                        severity = cw.severity,
                        message = cw.description,
                        recommendation = "Review Continuity Engine warning for Scene #${cw.sceneNumber}."
                    )
                )
            }

        val disclaimer = buildString {
            append("Identity Preservation Disclosure: ")
            append("Provider '$selectedProviderId' uses text/reference prompt conditioning and cannot guarantee 100% pixel-identical facial biometric preservation across multiple generated shots. ")
            append("Review each generated scene keyframe and clip manually before final approval.")
        }

        return WorldConsistencyAudit(
            projectId = projectId,
            sceneNumber = sceneNumber,
            passedChecks = passed.distinct(),
            warnings = warnings.distinctBy { "${it.domain}:${it.message}" },
            identityPreservationDisclaimer = disclaimer,
            isReadyWithWarnings = warnings.none { it.severity == "CRITICAL" }
        )
    }
}
