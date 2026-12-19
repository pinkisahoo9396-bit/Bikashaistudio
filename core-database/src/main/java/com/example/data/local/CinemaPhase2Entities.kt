package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "project_story_intelligence")
data class StoryIntelligenceEntity(
    @PrimaryKey val projectId: String,
    val movieTitle: String,
    val genre: String,
    val language: String,
    val durationMinutes: Int,
    val storyConcept: String,
    val targetAudience: String,
    val visualStyle: String,
    val logline: String,
    val synopsis: String,
    val completeStory: String,
    val beginning: String,
    val middle: String,
    val climax: String,
    val ending: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "project_screenplay_scenes",
    primaryKeys = ["projectId", "sceneNumber"]
)
data class ScreenplaySceneEntity(
    val projectId: String,
    val sceneNumber: Int,
    val id: String,
    val sceneTitle: String,
    val intExt: String,
    val location: String,
    val timeOfDay: String,
    val characterNamesJson: String,  // JSON array string
    val actionDescription: String,
    val dialoguesJson: String,       // JSON array of SceneDialogue
    val emotionalDirection: String,
    val sceneTransition: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "project_character_dna",
    primaryKeys = ["projectId", "characterId"]
)
data class CharacterDnaEntity(
    val projectId: String,
    val characterId: String,
    val name: String,
    val ageDescription: String,
    val facialAppearance: String,
    val hairstyle: String,
    val clothing: String,
    val bodyAppearance: String,
    val personality: String,
    val voiceDescription: String,
    val referenceImageUri: String?,
    val consistencyDisclaimer: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "project_storyboard_shots",
    primaryKeys = ["projectId", "sceneNumber", "shotNumber"]
)
data class StoryboardShotEntity(
    val projectId: String,
    val sceneNumber: Int,
    val shotNumber: Int,
    val id: String,
    val visualDescription: String,
    val characterPositioning: String,
    val cameraAngle: String,
    val cameraMovement: String,
    val lighting: String,
    val environment: String,
    val imageGenerationPrompt: String,
    val videoGenerationPrompt: String,
    val updatedAt: Long = System.currentTimeMillis()
)
