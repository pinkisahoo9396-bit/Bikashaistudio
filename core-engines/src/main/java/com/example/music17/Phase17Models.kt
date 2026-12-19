package com.example.music17

import com.example.data.local.*
import com.example.voice16.AudioQcDecisionStatus

// ─── Module 1: 14 Cinematic Music Categories ──────────────────────────────────
enum class MusicCategoryPreset(
    val label: String,
    val baseTempoBpm: Int,
    val scaleSemitones: IntArray,
    val baseFreqHz: Double,
    val defaultInstruments: String,
    val defaultAtmosphere: String
) {
    ROMANTIC("Romantic", 78, intArrayOf(0, 2, 4, 7, 9, 12), 261.63, "Acoustic Guitar, Warm Strings, Bansuri", "Tender Warmth"),
    SAD_EMOTIONAL("Sad Emotional", 66, intArrayOf(0, 2, 3, 7, 8, 12), 220.0, "Solo Cello, Piano, Soft Pad", "Melancholic"),
    ACTION_BGM("Action Background", 132, intArrayOf(0, 3, 5, 7, 10, 12), 146.83, "Taiko Drums, Brass, Synth Bass, Staccato Strings", "Adrenaline Drive"),
    SUSPENSE("Suspense", 92, intArrayOf(0, 1, 4, 6, 7, 11), 164.81, "Tremolo Strings, Sub Pulse, Metallic Drone", "Tense Uncertainty"),
    HORROR("Horror", 72, intArrayOf(0, 1, 3, 6, 8, 11), 110.0, "Dissonant Choir, Bowed Waterphone, Sub Rumble", "Unsettling Dread"),
    THRILLER("Thriller", 114, intArrayOf(0, 2, 3, 6, 7, 10), 174.61, "Ticking Percussion, Dark Synth Arp, Low Strings", "Relentless Pursuit"),
    HERO_INTRO("Hero Introduction", 108, intArrayOf(0, 2, 4, 7, 9, 12), 196.0, "French Horns, Dhol/Taiko, Heroic Brass, Choir", "Noble Power"),
    VILLAIN_INTRO("Villain Introduction", 88, intArrayOf(0, 1, 3, 7, 8, 12), 130.81, "Low Trombones, Distorted Cello, Deep Timpani", "Menacing Aura"),
    VICTORY("Victory", 120, intArrayOf(0, 2, 4, 5, 7, 9, 11, 12), 261.63, "Triumphant Brass, Crash Cymbals, Full Orchestra", "Triumphant Glory"),
    WAR("War", 140, intArrayOf(0, 3, 5, 6, 7, 10), 146.83, "War Drums, Horns, Low Brass Ostinato, Choir", "Epic Conflict"),
    DEVOTIONAL_CINEMATIC("Devotional Cinematic", 82, intArrayOf(0, 2, 4, 7, 9, 12), 246.94, "Tanpura Drone, Sitar, Bells, Flute, Strings", "Sacred Serenity"),
    COMEDY("Comedy", 118, intArrayOf(0, 2, 4, 7, 9, 12), 293.66, "Pizzicato Strings, Woodwinds, Marimba", "Playful Light"),
    EMOTIONAL_CLIMAX("Emotional Climax", 96, intArrayOf(0, 2, 3, 5, 7, 8, 12), 220.0, "Soaring Violins, Grand Piano, Swell Tympani", "Cathartic Peak"),
    END_CREDITS("End Credits", 98, intArrayOf(0, 2, 4, 7, 9, 12), 246.94, "Full Orchestral Suite, Warm Piano, Harp", "Reflective Resolution")
}

// ─── Module 2: 9 Dedicated Background Music Themes ────────────────────────────
enum class BgmThemePreset(val label: String, val linkedCategory: MusicCategoryPreset) {
    SCENE_SPECIFIC("Scene-Specific BGM", MusicCategoryPreset.ACTION_BGM),
    CHARACTER_THEME("Character Theme", MusicCategoryPreset.HERO_INTRO),
    HERO_THEME("Hero Theme", MusicCategoryPreset.HERO_INTRO),
    VILLAIN_THEME("Villain Theme", MusicCategoryPreset.VILLAIN_INTRO),
    ROMANTIC_THEME("Romantic Theme", MusicCategoryPreset.ROMANTIC),
    SUSPENSE_THEME("Suspense Theme", MusicCategoryPreset.SUSPENSE),
    EMOTIONAL_THEME("Emotional Theme", MusicCategoryPreset.SAD_EMOTIONAL),
    ACTION_THEME("Action Theme", MusicCategoryPreset.ACTION_BGM),
    CLIMAX_THEME("Climax Theme", MusicCategoryPreset.EMOTIONAL_CLIMAX)
}

// ─── Module 3: 17 Sound Effect Categories ─────────────────────────────────────
enum class SfxTypePreset(val label: String, val family: String, val defaultDurationMs: Long) {
    PUNCH("Punch", "Combat", 850L),
    FIGHT("Fight Choreography", "Combat", 2200L),
    EXPLOSION("Explosion", "Impact", 2600L),
    GUNFIRE("Gunfire", "Weapon", 900L),
    VEHICLE("Vehicle Engine & Pass", "Mechanical", 3000L),
    FOOTSTEPS("Footsteps", "Foley", 2400L),
    DOOR("Door Open / Slam", "Foley", 1200L),
    WIND("Wind Gust", "Weather", 3200L),
    RAIN("Rain Texture", "Weather", 3500L),
    THUNDER("Thunder Clap", "Weather", 2800L),
    FIRE("Fire Crackle", "Elemental", 3000L),
    WATER("Water Flow / Splash", "Elemental", 2500L),
    CROWD_AMBIENCE("Crowd Ambience", "Crowd", 3500L),
    NATURE("Nature / Birds / Leaves", "Nature", 3200L),
    MECHANICAL("Mechanical Gears / Lock", "Mechanical", 1600L),
    CREATURE("Creature Growl", "Creature", 2000L),
    MAGICAL_FANTASY("Magical & Fantasy Shimmer", "Fantasy", 2400L)
}

// ─── Module 4: 13 Environmental Ambience Presets ──────────────────────────────
enum class EnvironmentAmbiencePreset(
    val label: String,
    val keywords: List<String>,
    val preferredTimeOfDay: String
) {
    FOREST("Forest Ambience", listOf("forest", "jungle", "woods", "trees"), "ANY"),
    VILLAGE("Village Ambience", listOf("village", "rural", "gaon", "hut", "farm"), "DAY"),
    CITY_TRAFFIC("City Traffic", listOf("city", "street", "road", "highway", "market", "urban"), "DAY"),
    RAINY_NIGHT("Rainy Night", listOf("rain", "wet", "monsoon", "storm"), "NIGHT"),
    STORM("Storm Atmosphere", listOf("storm", "cyclone", "thunder", "gale", "harbor"), "NIGHT"),
    OCEAN_WAVES("Ocean Waves", listOf("ocean", "sea", "beach", "harbor", "coast", "port"), "ANY"),
    MOUNTAIN_WIND("Mountain Wind", listOf("mountain", "cliff", "peak", "hill", "snow"), "ANY"),
    HOSPITAL("Hospital Ambience", listOf("hospital", "clinic", "icu", "ward"), "ANY"),
    INDOOR_ROOM_TONE("Indoor Room Tone", listOf("room", "office", "house", "apartment", "corridor", "int"), "ANY"),
    BATTLEFIELD("Battlefield Ambience", listOf("battle", "war", "trench", "fort", "arena"), "ANY"),
    TEMPLE("Temple Ambience", listOf("temple", "mandir", "shrine", "ashram", "ghat"), "DAWN"),
    HAUNTED("Haunted Environment", listOf("haunted", "ghost", "cemetery", "crypt", "abandoned"), "NIGHT"),
    SPACE("Space Atmosphere", listOf("space", "orbit", "station", "spaceship", "cosmos"), "ANY")
}

// ─── Module 5: 9 Action Sound Design Presets ──────────────────────────────────
enum class ActionSoundPreset(val label: String, val defaultDurationMs: Long) {
    FIGHT_CHOREOGRAPHY("Fight Choreography Combo", 2600L),
    HEAVY_IMPACT("Heavy Body / Shield Impact", 1100L),
    MOVEMENT_WHOOSH("Fast Movement Whoosh", 900L),
    WEAPON_HANDLING("Weapon Draw / Cock / Clang", 1100L),
    EXPLOSION_BLAST("Cinematic Explosion Blast", 2800L),
    DEBRIS_FALL("Debris & Shatter Cascade", 2100L),
    VEHICLE_CHASE("Vehicle Tire Screech & Roar", 2800L),
    CINEMATIC_TRANSITION_HIT("Trailer Braaam & Sub Drop", 1800L),
    SLOW_MOTION_FX("Slow-Motion Bass Warp", 2400L)
}

// ─── Module 7: 8 Multi-Track Audio Timeline Tracks ────────────────────────────
enum class Phase17AudioTrack(val label: String, val colorHex: Long) {
    DIALOGUE("Dialogue", 0xFFDB2777),
    CHARACTER_VOICES("Character Voices", 0xFF06B6D4),
    BACKGROUND_MUSIC("Background Music", 0xFF10B981),
    SOUND_EFFECTS("Sound Effects", 0xFFF59E0B),
    ENVIRONMENTAL_AMBIENCE("Environmental Ambience", 0xFF3B82F6),
    FOLEY("Foley", 0xFFEC4899),
    CINEMATIC_TRANSITIONS("Cinematic Transitions", 0xFF8B5CF6),
    NARRATION("Narration (Optional Only)", 0xFFA855F7)
}

// ─── Module 10: 8 Music Transition Intelligence Types ─────────────────────────
enum class MusicTransitionType(val label: String, val description: String) {
    FADE_TRANSITION("Fade Transition", "Smooth equal-power fade between adjacent scene cues."),
    SUSPENSE_BUILD_UP("Suspense Build-Up", "Gradual rising filter & harmonic pulse ahead of reveal."),
    ACTION_ESCALATION("Action Escalation", "Tempo-aligned percussive swell leading into combat or chase."),
    EMOTIONAL_TRANSITION("Emotional Transition", "Warm string sustain bridge softening dialogue emotion."),
    SCENE_ENDING("Scene-Ending Cadence", "Decrescendo tail resolving cleanly on scene cut."),
    CLIMAX_BUILD_UP("Climax Build-Up", "High-intensity orchestral crescendo to narrative peak."),
    DRAMATIC_SILENCE("Silence Before Dramatic Moment", "Intentional 1.2s–2.0s breath before key line or shock beat."),
    CROSS_SCENE_CONTINUATION("Music Continuation Across Scenes", "Carries active motif across consecutive connected scenes.")
}

data class MusicGenerationRequest(
    val projectId: String,
    val sceneNumber: Int? = 1,
    val title: String = "Scene Score",
    val promptDescription: String,
    val genre: String = "Action Drama",
    val sceneDescription: String = "",
    val emotionalAtmosphere: String = "Heroic Tension",
    val category: MusicCategoryPreset = MusicCategoryPreset.HERO_INTRO,
    val durationSeconds: Int = 8,
    val instruments: String = "Strings, Taiko, Horns, Bansuri",
    val tempoBpm: Int = 108,
    val intensityLevel: Float = 0.78f,
    val language: String = "Hindi",
    val culturalInfluence: String = "Indian Cinematic Orchestral",
    val providerId: String = "local-dsp-synth",
    val paidApproved: Boolean = false
)

data class AudioMixSettings(
    val clipId: String,
    val volume: Float = 0.85f,
    val pan: Float = 0.0f,
    val fadeInMs: Long = 200L,
    val fadeOutMs: Long = 350L,
    val eqLowDb: Float = 0f,
    val eqMidDb: Float = 0f,
    val eqHighDb: Float = 0f,
    val compressionRatio: Float = 1.6f,
    val reverbMix: Float = 0.12f,
    val noiseReductionAmount: Float = 0.0f
)

data class AudioMixResult(
    val success: Boolean,
    val versionEntity: AudioTimelineVersionEntity? = null,
    val outputAsset: AudioCompositionAssetEntity? = null,
    val measuredLoudnessLufs: Double = -60.0,
    val measuredPeakAmplitude: Double = 0.0,
    val clippingDetected: Boolean = false,
    val message: String
)

data class MusicTransitionRecommendation(
    val fromSceneNumber: Int,
    val toSceneNumber: Int,
    val transitionType: MusicTransitionType,
    val suggestedLeadInMs: Long,
    val recommendedCuePrompt: String,
    val rationale: String
)

data class Phase17AudioQcCheck(
    val checkName: String,
    val status: AudioQcDecisionStatus,
    val isAutomatedMeasurement: Boolean, // True = deterministic file/DSP/timeline check; False = subjective AI note
    val detail: String
)

data class Phase17AudioQcReport(
    val projectId: String,
    val sceneNumber: Int?,
    val overallStatus: AudioQcDecisionStatus,
    val checks: List<Phase17AudioQcCheck>,
    val warnings: List<String>,
    val blockingReasons: List<String>,
    val measuredLoudnessLufs: Double?,
    val summary: String
)

data class MusicSoundWorkspaceSnapshot(
    val projectId: String = "",
    val selectedSceneNumber: Int = 1,
    val paidGenerationApproved: Boolean = false,
    val includeOptionalNarration: Boolean = false,
    val activeLanguage: String = "Hindi",
    val assets: List<AudioCompositionAssetEntity> = emptyList(),
    val characterAudioIdentities: List<CharacterAudioIdentityEntity> = emptyList(),
    val characters: List<SupremeCharacterProfileEntity> = emptyList(),
    val timelineClips: List<AudioTimelineClipEntity> = emptyList(),
    val timelineVersions: List<AudioTimelineVersionEntity> = emptyList(),
    val scenePlans: List<SceneAudioDirectorPlanEntity> = emptyList(),
    val transitionRecommendations: List<MusicTransitionRecommendation> = emptyList(),
    val providerStatuses: List<AudioProviderStatusRecordEntity> = emptyList(),
    val exportRecords: List<AudioMixExportRecordEntity> = emptyList(),
    val latestQcReport: Phase17AudioQcReport? = null,
    val exportProgressPercent: Int = 0
)
