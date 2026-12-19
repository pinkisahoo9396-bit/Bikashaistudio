package com.example.data.models

import com.example.sensors.HandheldMotionPreset
import org.json.JSONObject

/**
 * Filter categories displayed in the Template Gallery.
 */
enum class TemplateCategory(val displayName: String) {
    ALL("All"),
    ACTION_THRILLER("Action & Thriller"),
    DRAMA_CHARACTER("Drama"),
    SERIES_BROADCAST("TV & Series"),
    SCI_FI_VFX("Sci-Fi & VFX"),
    DOCUMENTARY("Documentary")
}

/**
 * Engine-specific default configuration applied to a project when initialized
 * from a [ProjectTemplatePreset].
 */
data class EngineDefaultConfig(
    val engineNumber: Int,
    val engineLabel: String,
    val defaultPrompt: String,
    val status: String = "Preset Ready",
    val parameters: Map<String, String> = emptyMap()
) {
    fun toParametersJson(presetId: String, presetName: String): String {
        val json = JSONObject().apply {
            put("templateId", presetId)
            put("templateName", presetName)
            put("engineNumber", engineNumber)
            parameters.forEach { (key, value) -> put(key, value) }
        }
        return json.toString()
    }
}

/**
 * Pre-defined cinematic project preset powering the Template Gallery.
 * Selecting a preset initializes a complete Room movie project with coordinated
 * engine settings, camera rig physics, color-grade LUT matrix, and starter script beats.
 */
data class ProjectTemplatePreset(
    val id: String,
    val name: String,
    val tagline: String,
    val category: TemplateCategory,
    val genre: String,
    val defaultLanguage: String,
    val durationMinutes: Int,
    val scenesCount: Int,
    val aspectRatio: String,
    val aspectRatioFloat: Float,
    val targetFps: Int,
    val shutterAngleDegrees: Int,
    val videoQuality: String,
    val visualStyle: String,
    val defaultSynopsis: String,
    val starterScriptTitle: String,
    val starterScriptExcerpt: String,
    val colorGradePresetCode: String,
    val colorGradeLutName: String,
    val colorPaletteHex: List<String>,
    val exposure: Float,
    val contrast: Float,
    val saturation: Float,
    val temperature: Float,
    val whiteBalanceKelvin: Int,
    val motionPreset: HandheldMotionPreset,
    val audioMixProfile: String,
    val highlightEngineNumbers: List<Int>,
    val engineDefaults: List<EngineDefaultConfig>
)

/**
 * Confirmation payload emitted after a project is initialized from a template preset.
 */
data class TemplateInitializationResult(
    val projectId: String,
    val projectTitle: String,
    val presetId: String,
    val presetName: String,
    val configuredEngineCount: Int,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Curated catalog of cinematic project presets for the Template Gallery.
 */
object ProjectTemplateCatalog {

    val presets: List<ProjectTemplatePreset> = listOf(
        ProjectTemplatePreset(
            id = "tpl_action_sequence",
            name = "Action Sequence",
            tagline = "High-velocity chase & stunt set-piece with crisp 90° shutter & punchy Atmos SFX",
            category = TemplateCategory.ACTION_THRILLER,
            genre = "Action Thriller",
            defaultLanguage = "English",
            durationMinutes = 12,
            scenesCount = 8,
            aspectRatio = "2.39:1 Anamorphic",
            aspectRatioFloat = 2.39f,
            targetFps = 48,
            shutterAngleDegrees = 90,
            videoQuality = "4K UHD Master",
            visualStyle = "Anamorphic High-Contrast Action",
            defaultSynopsis = "A relentless rooftop and transit pursuit choreographed for rapid kinetic cuts, practical sparks, and percussive sound design.",
            starterScriptTitle = "Action Sequence — Beat Sheet",
            starterScriptExcerpt = """
                FADE IN:

                EXT. ELEVATED EXPRESSWAY - RAINY NIGHT

                Headlights slice through sheet rain. Traffic weaves at 90 mph as an armored courier van clips a concrete barrier, throwing white sparks across the wet asphalt.

                AGENT KAVYA (32) drops onto the overpass rail, wind whipping her tactical coat, tracking the convoy through a wet scope.

                KAVYA
                (into comms, breathless)
                Target breached Sector Four. Cutting them off at the viaduct.

                SMASH CUT TO:
            """.trimIndent(),
            colorGradePresetCode = "HOLLYWOOD_ACTION",
            colorGradeLutName = "Teal & Amber Blockbuster",
            colorPaletteHex = listOf("#0C1926", "#16384C", "#E07A22", "#FFD166"),
            exposure = 0.05f,
            contrast = 1.28f,
            saturation = 1.12f,
            temperature = -0.06f,
            whiteBalanceKelvin = 5600,
            motionPreset = HandheldMotionPreset.BOURNE_ACTION,
            audioMixProfile = "Dolby Atmos 7.1 Punch • Sub-Bass LFE Boost",
            highlightEngineNumbers = listOf(10, 12, 16, 17, 19),
            engineDefaults = listOf(
                EngineDefaultConfig(
                    engineNumber = 1,
                    engineLabel = "AI Director",
                    defaultPrompt = "Direct a relentless 8-scene action sequence with escalating tempo, clear spatial geography, and crisp 1.8s average shot length.",
                    parameters = mapOf("pacing" to "High-Velocity", "avgShotLengthSec" to "1.8", "aspectRatio" to "2.39:1")
                ),
                EngineDefaultConfig(
                    engineNumber = 10,
                    engineLabel = "Cinematography",
                    defaultPrompt = "35mm & 50mm anamorphic lenses, 48fps capture, 90-degree crisp shutter angle, kinetic tracking & low-angle hero framing.",
                    parameters = mapOf("lens" to "35mm/50mm Anamorphic", "fps" to "48", "shutterAngle" to "90deg", "rig" to "Kinetic Chase Handheld")
                ),
                EngineDefaultConfig(
                    engineNumber = 12,
                    engineLabel = "AI Video Generator",
                    defaultPrompt = "High-motion clarity video synthesis preserving stunt continuity, rain streaks, and metallic spark trails at 48fps.",
                    parameters = mapOf("fps" to "48", "motionStrength" to "0.88", "quality" to "4K UHD Master")
                ),
                EngineDefaultConfig(
                    engineNumber = 16,
                    engineLabel = "Sound Design",
                    defaultPrompt = "Layered sub-bass impacts, tire screeches, rain-sheet foley, and directional Atmos flybys.",
                    parameters = mapOf("mix" to "Dolby Atmos 7.1", "lfeGainDb" to "+3.5", "dialoguePriority" to "Ducking -4dB")
                ),
                EngineDefaultConfig(
                    engineNumber = 17,
                    engineLabel = "VFX Engine",
                    defaultPrompt = "Practical-matched sparks, muzzle flash interactive lighting, atmospheric rain spray, and debris motion blur.",
                    parameters = mapOf("vfxTier" to "Kinetic Practical+", "motionBlur" to "90deg Crisp")
                ),
                EngineDefaultConfig(
                    engineNumber = 19,
                    engineLabel = "Automatic Film Editor",
                    defaultPrompt = "Match-on-action whip-pan cuts, impact J-cuts, and rhythmic montage acceleration into the climax.",
                    parameters = mapOf("cutRhythm" to "Rapid Kinetic", "defaultTransition" to "Whip Pan / Match Cut")
                ),
                EngineDefaultConfig(
                    engineNumber = 20,
                    engineLabel = "Cinema Rendering",
                    defaultPrompt = "Export 4K 2.39:1 HDR10 master at 48fps with high-bitrate motion preservation.",
                    parameters = mapOf("resolution" to "4K UHD", "fps" to "48", "codec" to "HEVC 10-bit")
                )
            )
        ),
        ProjectTemplatePreset(
            id = "tpl_drama_scene",
            name = "Drama Scene",
            tagline = "Character-driven intimate scene with 180° cinema shutter, warm tungsten LUT & dialogue focus",
            category = TemplateCategory.DRAMA_CHARACTER,
            genre = "Character Drama",
            defaultLanguage = "English",
            durationMinutes = 18,
            scenesCount = 6,
            aspectRatio = "1.85:1 Theatrical Flat",
            aspectRatioFloat = 1.85f,
            targetFps = 24,
            shutterAngleDegrees = 180,
            videoQuality = "4K UHD Master",
            visualStyle = "35mm Warm Kodak Film Realism",
            defaultSynopsis = "An emotionally charged chamber drama built around subtle facial micro-expressions, motivated practical lighting, and subtext-rich dialogue.",
            starterScriptTitle = "Drama Scene — Character Study",
            starterScriptExcerpt = """
                FADE IN:

                INT. OLD BOOKSHOP - LATE DUSK

                Warm tungsten desk lamps cast long amber shadows across towering shelves. Outside, blue twilight settles over the street.

                MEERA (41) slides an unopened envelope across the scarred oak counter. ARJUN (44) stares at the postmark without touching it.

                MEERA
                (quietly, holding back)
                You knew this letter was waiting before you even walked through the door.

                ARJUN
                (beat, barely audible)
                If I open it, we can't pretend the last ten years didn't happen.

                FADE OUT.
            """.trimIndent(),
            colorGradePresetCode = "NATURAL_REALISM",
            colorGradeLutName = "Kodak 2383 Warm Tungsten",
            colorPaletteHex = listOf("#1D1614", "#4A3224", "#C88A55", "#F2D5B3"),
            exposure = -0.04f,
            contrast = 1.08f,
            saturation = 0.96f,
            temperature = 0.14f,
            whiteBalanceKelvin = 3800,
            motionPreset = HandheldMotionPreset.ANAMORPHIC_BREATHING,
            audioMixProfile = "Intimate Dialogue Focus 5.1 • Vocal Presence +2dB",
            highlightEngineNumbers = listOf(4, 5, 10, 13, 15),
            engineDefaults = listOf(
                EngineDefaultConfig(
                    engineNumber = 1,
                    engineLabel = "AI Director",
                    defaultPrompt = "Prioritize unhurried emotional beats, lingering close-ups, and silent reaction holds between lines.",
                    parameters = mapOf("pacing" to "Contemplative", "avgShotLengthSec" to "6.5", "aspectRatio" to "1.85:1")
                ),
                EngineDefaultConfig(
                    engineNumber = 4,
                    engineLabel = "Dialogue Generator",
                    defaultPrompt = "Craft layered, naturalistic subtext with restrained pauses and authentic spoken cadence.",
                    parameters = mapOf("dialogueStyle" to "Subtext-Rich Naturalism", "emotionDepth" to "High")
                ),
                EngineDefaultConfig(
                    engineNumber = 5,
                    engineLabel = "Character DNA",
                    defaultPrompt = "Lock subtle facial micro-expressions, naturalistic wardrobe textures, and eye-line consistency across reverses.",
                    parameters = mapOf("identityLock" to "Strict Facial Realism", "lightingMatch" to "Motivated Practical")
                ),
                EngineDefaultConfig(
                    engineNumber = 10,
                    engineLabel = "Cinematography",
                    defaultPrompt = "50mm and 85mm spherical primes at T1.8, 24fps, 180-degree shutter, soft side key with gentle falloff.",
                    parameters = mapOf("lens" to "50mm/85mm Spherical T1.8", "fps" to "24", "shutterAngle" to "180deg", "rig" to "Intimate Breathing")
                ),
                EngineDefaultConfig(
                    engineNumber = 13,
                    engineLabel = "Voice Generator",
                    defaultPrompt = "Close-mic intimate vocal delivery preserving breath nuance, soft dynamics, and room presence.",
                    parameters = mapOf("micPerspective" to "Intimate Boom", "dynamicRange" to "Theatrical")
                ),
                EngineDefaultConfig(
                    engineNumber = 15,
                    engineLabel = "Music Composer",
                    defaultPrompt = "Sparse solo cello and felt piano underscore entering only after pivotal silence.",
                    parameters = mapOf("instrumentation" to "Cello & Felt Piano", "density" to "Minimalist")
                )
            )
        ),
        ProjectTemplatePreset(
            id = "tpl_tv_serial_pilot",
            name = "TV Serial Pilot",
            tagline = "45-minute episodic pilot structured for cold open, 4 act breaks & multi-cast continuity",
            category = TemplateCategory.SERIES_BROADCAST,
            genre = "Episodic Drama Series",
            defaultLanguage = "Hindi",
            durationMinutes = 45,
            scenesCount = 28,
            aspectRatio = "16:9 Broadcast UHD",
            aspectRatioFloat = 16f / 9f,
            targetFps = 24,
            shutterAngleDegrees = 180,
            videoQuality = "4K HDR10+ Streaming",
            visualStyle = "Prestige Streaming Cinema",
            defaultSynopsis = "A gripping series premiere introducing an ensemble cast, a hook-driven cold open, and an episode-ending cliffhanger ready for season arc expansion.",
            starterScriptTitle = "Episode 101 — Pilot Cold Open",
            starterScriptExcerpt = """
                COLD OPEN

                INT. HERITAGE NEWSROOM - DAWN

                Rows of silent monitors flicker to life as breaking-ticker alerts flood the main glass wall.

                ROHAN VERMA (36, sharp-eyed investigative editor) freezes midway through pouring chai as a single encrypted file finishes downloading.

                ROHAN
                (calling down the bullpen)
                Hold the morning broadcast. Everything we aired last night just became evidence.

                SMASH TO MAIN TITLES.

                ACT ONE
            """.trimIndent(),
            colorGradePresetCode = "HOLLYWOOD_ACTION",
            colorGradeLutName = "Prestige Streaming Rec.2020",
            colorPaletteHex = listOf("#111827", "#1E3A5F", "#C9973E", "#E5E7EB"),
            exposure = 0.0f,
            contrast = 1.14f,
            saturation = 1.04f,
            temperature = 0.03f,
            whiteBalanceKelvin = 5200,
            motionPreset = HandheldMotionPreset.STEADICAM_FLOAT,
            audioMixProfile = "Broadcast -24 LKFS • 5.1 Streaming Master",
            highlightEngineNumbers = listOf(2, 3, 6, 7, 18),
            engineDefaults = listOf(
                EngineDefaultConfig(
                    engineNumber = 2,
                    engineLabel = "Story Intelligence",
                    defaultPrompt = "Structure a 45-minute TV pilot with Cold Open, 4 structured Acts, A/B ensemble plots, and a season-hook cliffhanger.",
                    parameters = mapOf("format" to "Episodic Pilot", "actStructure" to "Cold Open + 4 Acts", "cliffhanger" to "Enabled")
                ),
                EngineDefaultConfig(
                    engineNumber = 3,
                    engineLabel = "Screenplay Generator",
                    defaultPrompt = "Format multi-thread episodic screenplay with clear act-out tags and recurring series set locations.",
                    parameters = mapOf("pageTarget" to "45-52", "sceneCount" to "28", "actBreaks" to "4")
                ),
                EngineDefaultConfig(
                    engineNumber = 6,
                    engineLabel = "Character Consistency",
                    defaultPrompt = "Maintain multi-episode ensemble wardrobe, hair, and identity anchors across all recurring cast members.",
                    parameters = mapOf("ensembleTracking" to "Multi-Episode Lock", "continuityStrictness" to "High")
                ),
                EngineDefaultConfig(
                    engineNumber = 7,
                    engineLabel = "World Building",
                    defaultPrompt = "Establish reusable standing sets and series bible lore built to sustain multiple seasons.",
                    parameters = mapOf("standingSets" to "Reusable Series Hub", "seasonArc" to "Multi-Episode")
                ),
                EngineDefaultConfig(
                    engineNumber = 10,
                    engineLabel = "Cinematography",
                    defaultPrompt = "16:9 24fps Steadicam walk-and-talk coverage with balanced broadcast-safe highlights and crisp ensemble two-shots.",
                    parameters = mapOf("aspectRatio" to "16:9", "fps" to "24", "rig" to "Steadicam Walk-and-Talk")
                ),
                EngineDefaultConfig(
                    engineNumber = 18,
                    engineLabel = "Continuity Engine",
                    defaultPrompt = "Audit episodic timeline props, wardrobe continuity, and act-break cliffhanger setup consistency.",
                    parameters = mapOf("auditMode" to "Episodic Bible QC", "loudnessTarget" to "-24 LKFS")
                )
            )
        ),
        ProjectTemplatePreset(
            id = "tpl_scifi_noir",
            name = "Sci-Fi Noir Feature",
            tagline = "Neo-futuristic world building with volumetric cyan/amber grade & 2.39:1 scope framing",
            category = TemplateCategory.SCI_FI_VFX,
            genre = "Sci-Fi Noir",
            defaultLanguage = "English",
            durationMinutes = 110,
            scenesCount = 42,
            aspectRatio = "2.39:1 Anamorphic",
            aspectRatioFloat = 2.39f,
            targetFps = 24,
            shutterAngleDegrees = 180,
            videoQuality = "4K HDR10+ Master",
            visualStyle = "Neo-Noir Volumetric Anamorphic",
            defaultSynopsis = "A rain-slicked futuristic mystery combining architectural world-building, synthetic memory intrigue, and sweeping atmospheric visuals.",
            starterScriptTitle = "Sci-Fi Noir — Opening Sequence",
            starterScriptExcerpt = """
                FADE IN:

                EXT. SKYWAY DISTRICT 9 - PERPETUAL NIGHT

                Holographic rain advertisements wash cyan light across soaked brutalist towers. A silent mag-lev glides overhead through low clouds.

                DETECTIVE VIKRAM (38) tilts his collar against the drizzle, examining a cracked neural glass key on the parapet.
            """.trimIndent(),
            colorGradePresetCode = "DARK_THRILLER",
            colorGradeLutName = "Cyber Cyan & Sodium Noir",
            colorPaletteHex = listOf("#07131C", "#0D3B4C", "#00B4D8", "#F59E0B"),
            exposure = -0.10f,
            contrast = 1.24f,
            saturation = 1.06f,
            temperature = -0.16f,
            whiteBalanceKelvin = 4600,
            motionPreset = HandheldMotionPreset.CRANE_SWEEP,
            audioMixProfile = "Dolby Atmos 7.1 Synth & Atmospheric Drone",
            highlightEngineNumbers = listOf(7, 8, 11, 15, 17),
            engineDefaults = listOf(
                EngineDefaultConfig(
                    engineNumber = 7,
                    engineLabel = "World Building",
                    defaultPrompt = "Architect dense neo-noir urban geography, megastructure lighting rules, and atmospheric weather consistency.",
                    parameters = mapOf("worldTone" to "Neo-Noir Futurism", "weather" to "Perpetual Rain & Fog")
                ),
                EngineDefaultConfig(
                    engineNumber = 11,
                    engineLabel = "AI Image Generator",
                    defaultPrompt = "Generate 2.39:1 anamorphic concept stills with volumetric cyan haze and sodium-amber wet reflections.",
                    parameters = mapOf("aspectRatio" to "2.39:1", "lighting" to "Volumetric Neon Noir")
                ),
                EngineDefaultConfig(
                    engineNumber = 15,
                    engineLabel = "Music Composer",
                    defaultPrompt = "Analog brass swells layered over brooding sub-harmonic synth arpeggios.",
                    parameters = mapOf("palette" to "Analog Synth + Brass", "mood" to "Noir Mystery")
                ),
                EngineDefaultConfig(
                    engineNumber = 17,
                    engineLabel = "VFX Engine",
                    defaultPrompt = "Holographic signage reflections, volumetric atmospheric mist, and futuristic skyline set extensions.",
                    parameters = mapOf("setExtensions" to "Sci-Fi Megacity", "atmosphere" to "Volumetric Rain")
                )
            )
        ),
        ProjectTemplatePreset(
            id = "tpl_documentary_short",
            name = "Documentary Short",
            tagline = "Observational handheld cinema with clean dialogue mastering & naturalistic daylight color",
            category = TemplateCategory.DOCUMENTARY,
            genre = "Documentary",
            defaultLanguage = "English",
            durationMinutes = 22,
            scenesCount = 10,
            aspectRatio = "16:9 Naturalistic",
            aspectRatioFloat = 16f / 9f,
            targetFps = 30,
            shutterAngleDegrees = 180,
            videoQuality = "4K UHD Master",
            visualStyle = "Naturalistic Observational Cinema",
            defaultSynopsis = "An authentic human portrait weaving observational verite footage, interview soundbites, and archival textures into a festival-ready short.",
            starterScriptTitle = "Documentary Short — Treatment & Beat Map",
            starterScriptExcerpt = """
                SEQUENCE 1 — MORNING RITUAL

                EXT. RIVERBANK WORKSHOP - EARLY MORNING

                Natural golden mist lifts off the water. Ambient birdsong and rhythmic chisel strikes establish place before any narration enters.

                INTERVIEW (V.O.)
                Every tool in this room belonged to three generations before me.
            """.trimIndent(),
            colorGradePresetCode = "DOCUMENTARY",
            colorGradeLutName = "Natural Daylight Rec.709",
            colorPaletteHex = listOf("#1B262C", "#32504B", "#7A9E7E", "#E8DFCA"),
            exposure = 0.02f,
            contrast = 1.05f,
            saturation = 1.00f,
            temperature = 0.05f,
            whiteBalanceKelvin = 5600,
            motionPreset = HandheldMotionPreset.DOCUMENTARY_HANDHELD,
            audioMixProfile = "Broadcast Stereo / 5.1 • Voice Clarity & Ambience Bed",
            highlightEngineNumbers = listOf(2, 10, 13, 16, 19),
            engineDefaults = listOf(
                EngineDefaultConfig(
                    engineNumber = 10,
                    engineLabel = "Cinematography",
                    defaultPrompt = "Organic handheld shoulder rig at 30fps, available daylight, candid eye-level framing.",
                    parameters = mapOf("fps" to "30", "rig" to "Documentary Handheld", "lighting" to "Available Natural Light")
                ),
                EngineDefaultConfig(
                    engineNumber = 16,
                    engineLabel = "Sound Design",
                    defaultPrompt = "Natural location ambience beds gently ducked beneath crystal-clear interview voice tracks.",
                    parameters = mapOf("voiceClarity" to "Enhanced", "ambienceBed" to "Location Stereo")
                ),
                EngineDefaultConfig(
                    engineNumber = 19,
                    engineLabel = "Automatic Film Editor",
                    defaultPrompt = "L-cut interview transitions weaving observational B-roll seamlessly over narrative voiceover.",
                    parameters = mapOf("cutStyle" to "Verite L-Cut / J-Cut", "pacing" to "Measured Observational")
                )
            )
        ),
        ProjectTemplatePreset(
            id = "tpl_horror_suspense",
            name = "Psychological Suspense",
            tagline = "Slow-burn dread with low-key chiaroscuro lighting, 2.00:1 framing & sub-bass tension audio",
            category = TemplateCategory.ACTION_THRILLER,
            genre = "Psychological Horror",
            defaultLanguage = "English",
            durationMinutes = 95,
            scenesCount = 36,
            aspectRatio = "2.00:1 Univisium",
            aspectRatioFloat = 2.00f,
            targetFps = 24,
            shutterAngleDegrees = 180,
            videoQuality = "4K UHD Master",
            visualStyle = "Low-Key Chiaroscuro Suspense",
            defaultSynopsis = "An atmospheric slow-burn thriller harnessing negative frame space, creeping camera geometry, and razor-sharp silence.",
            starterScriptTitle = "Psychological Suspense — Opening Tension",
            starterScriptExcerpt = """
                FADE IN:

                INT. MOUNTAIN SANATORIUM CORRIDOR - 3:00 AM

                A single fluorescent tube hums at the far end of an impossibly long hallway. Every shadow stretches twice its natural length.

                DR. ANANYA (34) stops beside Room 408. From inside comes the faint, rhythmic ticking of a wall clock that has no battery.
            """.trimIndent(),
            colorGradePresetCode = "HORROR",
            colorGradeLutName = "Cold Desaturated Slate",
            colorPaletteHex = listOf("#090C10", "#1E293B", "#475569", "#94A3B8"),
            exposure = -0.18f,
            contrast = 1.32f,
            saturation = 0.72f,
            temperature = -0.22f,
            whiteBalanceKelvin = 4200,
            motionPreset = HandheldMotionPreset.ANAMORPHIC_BREATHING,
            audioMixProfile = "Atmos 7.1 Infrasonic Tension • Precision Silence",
            highlightEngineNumbers = listOf(7, 10, 15, 16, 19),
            engineDefaults = listOf(
                EngineDefaultConfig(
                    engineNumber = 10,
                    engineLabel = "Cinematography",
                    defaultPrompt = "2.00:1 Univisium framing with asymmetrical negative space, slow imperceptible push-ins, and hard single-source chiaroscuro shadows.",
                    parameters = mapOf("aspectRatio" to "2.00:1", "fps" to "24", "lighting" to "Low-Key Chiaroscuro")
                ),
                EngineDefaultConfig(
                    engineNumber = 15,
                    engineLabel = "Music Composer",
                    defaultPrompt = "Dissonant bowed strings, sustained sub-bass drones, and abrupt acoustic dead-air drops.",
                    parameters = mapOf("tensionCurve" to "Slow-Burn Crescendo", "subBass" to "Infrasonic")
                ),
                EngineDefaultConfig(
                    engineNumber = 16,
                    engineLabel = "Sound Design",
                    defaultPrompt = "Hyper-detailed room tone, distant creaks, and spatialized off-screen audio cues.",
                    parameters = mapOf("spatialCues" to "Off-Screen 360", "silenceContrast" to "High")
                )
            )
        )
    )

    fun findById(id: String): ProjectTemplatePreset? = presets.firstOrNull { it.id == id }

    fun filter(
        category: TemplateCategory = TemplateCategory.ALL,
        query: String = ""
    ): List<ProjectTemplatePreset> {
        val cleanQuery = query.trim()
        return presets.filter { preset ->
            val matchesCategory = category == TemplateCategory.ALL || preset.category == category
            val matchesQuery = cleanQuery.isBlank() ||
                preset.name.contains(cleanQuery, ignoreCase = true) ||
                preset.tagline.contains(cleanQuery, ignoreCase = true) ||
                preset.genre.contains(cleanQuery, ignoreCase = true) ||
                preset.visualStyle.contains(cleanQuery, ignoreCase = true) ||
                preset.aspectRatio.contains(cleanQuery, ignoreCase = true) ||
                preset.audioMixProfile.contains(cleanQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }
}
