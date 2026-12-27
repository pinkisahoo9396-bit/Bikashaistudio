package com.example.drama80

import java.util.UUID

enum class DramaGenre(val displayName: String, val signatureMotif: String) {
    FAMILY_SAGA("Family Saga", "Generational secrets & reunion"),
    ROMANTIC_THRILLER("Romantic Thriller", "Love tested by hidden betrayal"),
    MYTHOLOGICAL_EPIC("Mythological Epic", "Dharma, sacrifice & destiny"),
    SOCIAL_DRAMA("Social Drama", "Truth vs entrenched silence"),
    CRIME_NOIR("Crime Noir", "Shadows, alibis & moral fallout"),
    HISTORICAL_DYNASTY("Historical Dynasty", "Crown intrigue & loyalty"),
    COMEDY_DRAMA("Comedy Drama", "Warm wit under real stakes"),
    ODIA_HERITAGE("Odia Heritage", "Coastal roots, pride & homecoming")
}

enum class DramaTone(val displayName: String, val pacingMultiplier: Float) {
    HEARTFELT("Heartfelt", 1.0f),
    HIGH_TENSION("High Tension", 0.88f),
    MELODRAMATIC("Melodramatic", 1.12f),
    INSPIRING("Inspiring", 0.96f),
    SUSPENSEFUL("Suspenseful", 0.90f),
    BITTERSWEET("Bittersweet", 1.08f)
}

enum class DramaLanguage(val displayName: String, val bcp47Tag: String) {
    ENGLISH("English", "en-IN"),
    HINDI("Hindi", "hi-IN"),
    ODIA("Odia", "or-IN"),
    BENGALI("Bengali", "bn-IN"),
    TAMIL("Tamil", "ta-IN"),
    TELUGU("Telugu", "te-IN"),
    HINGLISH("Hinglish", "en-IN")
}

enum class DramaFormat(val displayName: String, val targetRuntimeSec: Int, val targetScenes: Int, val aspectHint: String) {
    VERTICAL_SHORT("Vertical Short (9:16)", 75, 3, "9:16"),
    MINI_EPISODE("Mini Episode (5m)", 300, 4, "16:9"),
    TV_SERIAL("TV Serial (22m)", 1320, 5, "16:9"),
    WEB_SERIES("Web Series (45m)", 2700, 6, "2.39:1")
}

enum class CliffhangerStyle(val displayName: String, val hookTemplate: String) {
    SHOCK_REVEAL("Shock Reveal", "An unmistakable piece of evidence shatters who everyone trusted."),
    BETRAYAL_TWIST("Betrayal Twist", "The closest ally makes a quiet call that changes sides."),
    EMOTIONAL_REUNION("Emotional Reunion", "A silhouette thought lost forever steps into the doorway."),
    UNANSWERED_CALL("Unanswered Call", "The phone rings with an urgent voice—and abruptly cuts to silence."),
    COUNTDOWN_CRISIS("Countdown Crisis", "Two truths collide with only moments left before the verdict."),
    MORAL_DILEMMA("Moral Dilemma", "Saving family means sacrificing the one secret keeping them free.")
}

enum class CharacterRole(val displayName: String, val badgeCode: String) {
    PROTAGONIST("Protagonist", "LEAD"),
    ANTAGONIST("Antagonist", "RIVAL"),
    MENTOR("Mentor", "GUIDE"),
    CATALYST("Catalyst", "SPARK"),
    COMIC_RELIEF("Comic Relief", "WIT"),
    FOIL("Foil", "MIRROR")
}

data class DramaCharacter(
    val id: String = UUID.randomUUID().toString().take(8),
    val name: String,
    val role: CharacterRole,
    val motivation: String,
    val secret: String = "",
    val signatureLine: String = "",
    val voicePitch: Float = 1.0f,
    val voiceRate: Float = 0.96f
)

data class DramaDialogueLine(
    val id: String = UUID.randomUUID().toString().take(8),
    val speaker: String,
    val emotion: String,
    val text: String,
    val cameraCue: String = "MCU",
    val durationSec: Int = 4
)

data class DramaSceneBeat(
    val id: String = UUID.randomUUID().toString().take(8),
    val sceneNumber: Int,
    val actLabel: String,
    val slugline: String,
    val summary: String,
    val conflictNote: String,
    val cameraFraming: String,
    val lightingMood: String,
    val emotionIntensity: Float,
    val isCliffhangerBeat: Boolean = false,
    val dialogueLines: List<DramaDialogueLine> = emptyList()
)

data class DramaEpisode(
    val id: String = UUID.randomUUID().toString().take(8),
    val episodeNumber: Int,
    val title: String,
    val synopsis: String,
    val cliffhangerStyle: CliffhangerStyle,
    val cliffhangerHook: String,
    val scenes: List<DramaSceneBeat>,
    val generatedBySource: String = "LOCAL_BLUEPRINT",
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val estimatedRuntimeSec: Int
        get() = scenes.sumOf { beat ->
            val dialogueSec = beat.dialogueLines.sumOf { it.durationSec.coerceAtLeast(2) }
            dialogueSec + 6 // action/establishing pause per scene
        }
}

data class DramaSeriesProject(
    val id: String = UUID.randomUUID().toString().take(10),
    val title: String,
    val logline: String,
    val genre: DramaGenre = DramaGenre.FAMILY_SAGA,
    val tone: DramaTone = DramaTone.HEARTFELT,
    val language: DramaLanguage = DramaLanguage.HINDI,
    val format: DramaFormat = DramaFormat.MINI_EPISODE,
    val targetEpisodes: Int = 8,
    val characters: List<DramaCharacter> = emptyList(),
    val episodes: List<DramaEpisode> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class DramaShotSpec(
    val shotCode: String,
    val sceneNumber: Int,
    val framing: String,
    val subject: String,
    val lighting: String,
    val durationSec: Int,
    val note: String
)

data class DramaProductionAudit(
    val totalScenes: Int,
    val totalLines: Int,
    val totalWords: Int,
    val estimatedRuntimeSec: Int,
    val peakTension: Float,
    val averageTension: Float,
    val tensionCurve: List<Float>,
    val characterLineCounts: Map<String, Int>,
    val hasCliffhangerEnding: Boolean,
    val readinessScore: Int,
    val pacingNotes: List<String>
)
