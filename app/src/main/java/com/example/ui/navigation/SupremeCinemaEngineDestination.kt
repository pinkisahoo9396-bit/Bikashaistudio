package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp

/**
 * SupremeCinemaEngineDestination
 *
 * Sealed class / Enum architecture representing all 20 Supreme Cinema Engine modules
 * and core studio workspaces for clean type-safe routing, backstack handling,
 * and individual engine screening in BIKASH AI STUDIO.
 */
sealed class SupremeCinemaEngineDestination(
    val engineNumber: Int,
    val route: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val defaultIcon: ImageVector
) {
    object Engine01Director : SupremeCinemaEngineDestination(
        engineNumber = 1,
        route = "engine_01_director",
        title = "AI Director",
        subtitle = "Master Autonomous Film Direction",
        category = "Direction & Leadership",
        defaultIcon = Icons.Default.AutoAwesome
    )

    object Engine02Story : SupremeCinemaEngineDestination(
        engineNumber = 2,
        route = "engine_02_story",
        title = "Story Intelligence",
        subtitle = "Narrative Architecture & Premise",
        category = "Writing & Narrative",
        defaultIcon = Icons.AutoMirrored.Filled.MenuBook
    )

    object Engine03Screenplay : SupremeCinemaEngineDestination(
        engineNumber = 3,
        route = "engine_03_screenplay",
        title = "Screenplay Generator",
        subtitle = "Industry Standard Scriptwriting",
        category = "Writing & Narrative",
        defaultIcon = Icons.Default.Description
    )

    object Engine04Dialogue : SupremeCinemaEngineDestination(
        engineNumber = 4,
        route = "engine_04_dialogue",
        title = "Dialogue Generator",
        subtitle = "Emotional Subtext & Vernacular",
        category = "Writing & Narrative",
        defaultIcon = Icons.Default.Forum
    )

    object Engine05CharacterDna : SupremeCinemaEngineDestination(
        engineNumber = 5,
        route = "engine_05_character_dna",
        title = "Character DNA",
        subtitle = "Identity, Biometrics & Appearance",
        category = "Character & Casting",
        defaultIcon = Icons.Default.Fingerprint
    )

    object Engine06CharacterConsistency : SupremeCinemaEngineDestination(
        engineNumber = 6,
        route = "engine_06_character_consistency",
        title = "Character Consistency",
        subtitle = "Multi-Scene Face & Rig Lock",
        category = "Character & Casting",
        defaultIcon = Icons.Default.Face
    )

    object Engine07WorldBuilding : SupremeCinemaEngineDestination(
        engineNumber = 7,
        route = "engine_07_world_building",
        title = "World Building",
        subtitle = "Locations & Environmental Physics",
        category = "Art & Production Design",
        defaultIcon = Icons.Default.Public
    )

    object Engine08SceneGenerator : SupremeCinemaEngineDestination(
        engineNumber = 8,
        route = "engine_08_scene_generator",
        title = "Scene Generator",
        subtitle = "Beat-by-Beat Scene Breakdown",
        category = "Production & Staging",
        defaultIcon = Icons.Default.Theaters
    )

    object Engine09Storyboard : SupremeCinemaEngineDestination(
        engineNumber = 9,
        route = "engine_09_storyboard",
        title = "Storyboard Generator",
        subtitle = "Visual Sequence Pre-visualization",
        category = "Pre-Visualization",
        defaultIcon = Icons.Default.PhotoLibrary
    )

    object Engine10Cinematography : SupremeCinemaEngineDestination(
        engineNumber = 10,
        route = "engine_10_cinematography",
        title = "Cinematography Engine",
        subtitle = "Camera Shots, Lenses & Lighting",
        category = "Cinematography & Visuals",
        defaultIcon = Icons.Default.Videocam
    )

    object Engine11ImageGenerator : SupremeCinemaEngineDestination(
        engineNumber = 11,
        route = "engine_11_image_generator",
        title = "AI Image Generator",
        subtitle = "Photorealistic Cinema Keyframes",
        category = "Visual Synthesis",
        defaultIcon = Icons.Default.Image
    )

    object Engine12VideoGenerator : SupremeCinemaEngineDestination(
        engineNumber = 12,
        route = "engine_12_video_generator",
        title = "AI Video Generator",
        subtitle = "Neural Film Clip Synthesis",
        category = "Visual Synthesis",
        defaultIcon = Icons.Default.MovieCreation
    )

    object Engine13VoiceGenerator : SupremeCinemaEngineDestination(
        engineNumber = 13,
        route = "engine_13_voice_generator",
        title = "Voice Generator",
        subtitle = "Multilingual Neural Voiceover",
        category = "Audio & Speech",
        defaultIcon = Icons.Default.Mic
    )

    object Engine14LipSync : SupremeCinemaEngineDestination(
        engineNumber = 14,
        route = "engine_14_lip_sync",
        title = "Lip Sync Engine",
        subtitle = "Phoneme-to-Viseme Synchronization",
        category = "Audio & Speech",
        defaultIcon = Icons.Default.RecordVoiceOver
    )

    object Engine15MusicComposer : SupremeCinemaEngineDestination(
        engineNumber = 15,
        route = "engine_15_music_composer",
        title = "Music Composer",
        subtitle = "Generative Adaptive Film Score",
        category = "Music & Sound",
        defaultIcon = Icons.Default.MusicNote
    )

    object Engine16SoundDesign : SupremeCinemaEngineDestination(
        engineNumber = 16,
        route = "engine_16_sound_design",
        title = "Sound Design",
        subtitle = "Foley & Cinematic SFX",
        category = "Music & Sound",
        defaultIcon = Icons.AutoMirrored.Filled.VolumeUp
    )

    object Engine17VfxEngine : SupremeCinemaEngineDestination(
        engineNumber = 17,
        route = "engine_17_vfx_engine",
        title = "VFX Engine",
        subtitle = "Compositing, Particles & Flares",
        category = "Post-Production",
        defaultIcon = Icons.Default.BlurOn
    )

    object Engine18Continuity : SupremeCinemaEngineDestination(
        engineNumber = 18,
        route = "engine_18_continuity",
        title = "Continuity Engine",
        subtitle = "Wardrobe, Lighting & Prop Guard",
        category = "Quality & Integrity",
        defaultIcon = Icons.Default.VerifiedUser
    )

    object Engine19FilmEditor : SupremeCinemaEngineDestination(
        engineNumber = 19,
        route = "engine_19_film_editor",
        title = "Automatic Film Editor",
        subtitle = "Multi-Track Timeline Assembly",
        category = "Editing & Assembly",
        defaultIcon = Icons.Default.MovieFilter
    )

    object Engine20CinemaRendering : SupremeCinemaEngineDestination(
        engineNumber = 20,
        route = "engine_20_cinema_rendering",
        title = "Cinema Rendering Engine",
        subtitle = "4K Master Export & Delivery",
        category = "Export & Delivery",
        defaultIcon = Icons.Default.HighQuality
    )

    companion object {
        val ALL_ENGINES: List<SupremeCinemaEngineDestination> = listOf(
            Engine01Director,
            Engine02Story,
            Engine03Screenplay,
            Engine04Dialogue,
            Engine05CharacterDna,
            Engine06CharacterConsistency,
            Engine07WorldBuilding,
            Engine08SceneGenerator,
            Engine09Storyboard,
            Engine10Cinematography,
            Engine11ImageGenerator,
            Engine12VideoGenerator,
            Engine13VoiceGenerator,
            Engine14LipSync,
            Engine15MusicComposer,
            Engine16SoundDesign,
            Engine17VfxEngine,
            Engine18Continuity,
            Engine19FilmEditor,
            Engine20CinemaRendering
        )

        fun findByNumber(number: Int): SupremeCinemaEngineDestination {
            return ALL_ENGINES.find { it.engineNumber == number } ?: Engine01Director
        }

        fun findByRoute(route: String): SupremeCinemaEngineDestination? {
            return ALL_ENGINES.find { it.route == route }
        }
    }
}
