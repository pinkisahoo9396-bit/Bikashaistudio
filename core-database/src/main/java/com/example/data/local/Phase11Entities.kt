package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Module 5: Persistent scene version snapshots & regeneration audit trail.
 */
@Entity(tableName = "phase11_scene_revisions")
data class SceneRevisionHistoryEntity(
    @PrimaryKey val revisionId: String,
    val projectId: String,
    val sceneNumber: Int,
    val versionNumber: Int,
    val improvementGoal: String, // REALISM, CINEMATOGRAPHY, EMOTION, EXPRESSION, LIGHTING, CAMERA_MOVEMENT, ACTION, CONTINUITY, DIALOGUE
    val previousActionSnapshot: String,
    val previousEmotionalSnapshot: String,
    val previousPromptSnapshot: String,
    val proposedAction: String,
    val proposedEmotionalDirection: String,
    val proposedPrompt: String,
    val status: String = "PROPOSED", // PROPOSED, APPROVED, APPLIED, REJECTED, RESTORED
    val aiSource: String = "DETERMINISTIC_INTELLIGENCE",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Module 10: Centralized Multi-Language & Provider-Aware Cinematic Prompt Studio.
 */
@Entity(tableName = "phase11_prompt_studio")
data class CinematicPromptTemplateEntity(
    @PrimaryKey val promptId: String,
    val projectId: String,
    val sceneNumber: Int? = null,
    val promptCategory: String, // IMAGE, TEXT_TO_VIDEO, IMAGE_TO_VIDEO, CHARACTER_REF, ENVIRONMENT, CAMERA_MOVEMENT, LIGHTING, ACTION, FACIAL_EXPRESSION, VOICE, SOUND_EFFECTS, MUSIC
    val language: String = "English", // English, Hindi, Odia
    val providerId: String,
    val capabilityNotes: String,
    val title: String,
    val promptBody: String,
    val isSaved: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Module 9: Consecutive-scene Continuity Warning User Resolutions (Approve / Dismiss).
 */
@Entity(
    tableName = "phase11_continuity_resolutions",
    primaryKeys = ["projectId", "warningKey"]
)
data class ContinuityAlertResolutionEntity(
    val projectId: String,
    val warningKey: String,
    val sceneNumber: Int,
    val dimension: String,
    val decision: String, // APPROVED, DISMISSED
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Module 2 / 3 / 11: Editable creative recommendation approvals & locks.
 */
@Entity(
    tableName = "phase11_creative_decisions",
    primaryKeys = ["projectId", "decisionId"]
)
data class CreativeSuggestionDecisionEntity(
    val projectId: String,
    val decisionId: String,
    val domainCategory: String, // DIRECTOR_SCENE, STORY_2_0, SHOT_SPEC, PERFORMANCE, MOVIE_REVIEW
    val targetKey: String,
    val status: String, // SUGGESTED, ACCEPTED, REJECTED, EDITED, LOCKED
    val payloadJson: String = "{}",
    val isLocked: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
