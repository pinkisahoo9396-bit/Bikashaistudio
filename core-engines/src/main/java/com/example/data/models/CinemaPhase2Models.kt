package com.example.data.models

/**
 * Phase 2 Domain Models for Adya Supreme Cinema Engine:
 * 1. AI Story Intelligence Engine
 * 2. Screenplay Engine
 * 3. Hindi Cinematic Dialogue Engine
 * 4. Character DNA Engine
 * 5. Storyboard Planning Engine
 */

data class AiStoryIntelligence(
    val projectId: String,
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
    val generatedAt: Long = System.currentTimeMillis()
)

data class ScreenplayScene(
    val id: String,
    val projectId: String,
    val sceneNumber: Int,
    val sceneTitle: String,
    val intExt: String,          // "INT.", "EXT.", "INT./EXT."
    val location: String,
    val timeOfDay: String,        // "DAY", "NIGHT", "DUSK", "DAWN", "CONTINUOUS"
    val characterNames: List<String>,
    val actionDescription: String,
    val dialogues: List<SceneDialogue>,
    val emotionalDirection: String,
    val sceneTransition: String   // "CUT TO:", "SMASH CUT TO:", "DISSOLVE TO:", "FADE OUT:"
)

data class SceneDialogue(
    val character: String,
    val dialogueText: String,
    val deliveryInstruction: String,
    val language: String = "Hindi",
    val emotionalExpression: String = ""
)

data class HindiDialogueResult(
    val characterName: String,
    val dialogueHindiDevanagari: String,
    val dialogueHinglish: String,
    val dialogueEnglishSub: String,
    val dialogueOdia: String,
    val emotionalExpressions: String,
    val deliveryInstructions: String,
    val sceneContext: String
)

data class CharacterDnaProfile(
    val characterId: String,
    val projectId: String,
    val name: String,
    val ageDescription: String,
    val facialAppearance: String,
    val hairstyle: String,
    val clothing: String,
    val bodyAppearance: String,
    val personality: String,
    val voiceDescription: String,
    val referenceImageUri: String? = null,
    val consistencyDisclaimer: String = "Neural facial embedding conditioned. Full 100% video consistency requires compatible diffusion checkpoints.",
    val createdAt: Long = System.currentTimeMillis(),
    val relationships: String = "",
    val backstory: String = "",
    val speakingStyle: String = "",
    val connectedSceneNumbers: List<Int> = emptyList()
)

data class StoryboardShotEntry(
    val id: String,
    val projectId: String,
    val sceneNumber: Int,
    val shotNumber: Int,
    val visualDescription: String,
    val characterPositioning: String,
    val cameraAngle: String,
    val cameraMovement: String,
    val lighting: String,
    val environment: String,
    val imageGenerationPrompt: String,
    val videoGenerationPrompt: String
)
