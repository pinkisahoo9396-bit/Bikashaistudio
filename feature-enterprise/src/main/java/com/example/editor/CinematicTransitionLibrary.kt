package com.example.editor

import com.example.data.models.TimelineClip
import com.example.data.models.TrackType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Categories organizing the custom cinematic transitions library inside the
 * KineMaster Pro Video Editor and Supreme 9-Track Timeline Editor.
 */
enum class TransitionCategory(val label: String) {
    ALL("All"),
    CLASSIC("Classic"),
    OPTICAL("Optical"),
    MOTION("Motion"),
    GEOMETRIC("Geometric"),
    STYLIZED("Stylized")
}

/**
 * Interpolation curves controlling pacing across a clip-to-clip transition seam.
 */
enum class TransitionEasing(val label: String) {
    LINEAR("Linear"),
    EASE_IN_OUT("Ease In/Out"),
    CINEMATIC_EXPO("Cinematic Expo"),
    SPRING_SNAP("Spring Snap");

    fun apply(rawProgress: Float): Float {
        val t = rawProgress.coerceIn(0f, 1f)
        return when (this) {
            LINEAR -> t
            EASE_IN_OUT -> (0.5f - 0.5f * cos(t * PI)).toFloat().coerceIn(0f, 1f)
            CINEMATIC_EXPO -> when {
                t <= 0f -> 0f
                t >= 1f -> 1f
                t < 0.5f -> (0.5 * 2.0.pow(20.0 * t - 10.0)).toFloat().coerceIn(0f, 1f)
                else -> (1.0 - 0.5 * 2.0.pow(-20.0 * t + 10.0)).toFloat().coerceIn(0f, 1f)
            }
            SPRING_SNAP -> {
                if (t <= 0f) return 0f
                if (t >= 1f) return 1f
                val damped = 1.0 - (2.0.pow(-8.0 * t) * cos(t * 2.2 * PI))
                damped.toFloat().coerceIn(0f, 1f)
            }
        }
    }

    companion object {
        fun fromNameOrDefault(name: String?): TransitionEasing =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: EASE_IN_OUT
    }
}

/**
 * Visual rendering algorithms implemented in both the live Compose Canvas preview
 * and the Android Canvas hardware MP4 rendering pipeline.
 */
enum class CustomTransitionStyle {
    HARD_CUT,
    CROSS_DISSOLVE,
    DIP_TO_BLACK,
    DIP_TO_WHITE,
    ANAMORPHIC_FLARE,
    FILM_BURN,
    SHUTTER_FLASH,
    WHIP_PAN,
    ZOOM_PUNCH,
    SLIDE_PUSH,
    IRIS_WIPE,
    DIAGONAL_WIPE,
    VENETIAN_BLINDS,
    CHROMATIC_GLITCH
}

/**
 * Full metadata descriptor for a custom cinematic transition preset.
 */
data class CinematicTransitionPreset(
    val id: String,
    val name: String,
    val shortBadge: String,
    val category: TransitionCategory,
    val description: String,
    val defaultDurationMs: Long,
    val defaultEasing: TransitionEasing,
    val accentColorHex: Long,
    val style: CustomTransitionStyle,
    val legacyTransition: CinematicTransition
)

/**
 * Applied transition configuration attached to the outgoing seam of a timeline clip.
 */
data class ClipTransitionConfig(
    val transitionId: String = CinematicTransitionLibrary.ID_CROSS_DISSOLVE,
    val durationMs: Long = 800L,
    val easing: TransitionEasing = TransitionEasing.EASE_IN_OUT
) {
    val preset: CinematicTransitionPreset
        get() = CinematicTransitionLibrary.byId(transitionId)
}

/**
 * Active transition seam resolved at a specific playhead timestamp.
 */
data class ActiveTransitionWindow(
    val outgoingClip: TimelineClip,
    val incomingClip: TimelineClip,
    val seamMs: Long,
    val preset: CinematicTransitionPreset,
    val durationMs: Long,
    val easing: TransitionEasing,
    val rawProgress: Float,
    val easedProgress: Float
)

/**
 * Represents a clickable junction seam between two consecutive video clips on the timeline.
 */
data class TimelineTransitionJunction(
    val outgoingClip: TimelineClip,
    val incomingClip: TimelineClip,
    val seamMs: Long,
    val preset: CinematicTransitionPreset,
    val durationMs: Long,
    val easing: TransitionEasing
) {
    val isActiveEffect: Boolean
        get() = preset.style != CustomTransitionStyle.HARD_CUT
}

/**
 * Curated library of 14 custom cinematic transitions built for the KineMaster Pro
 * Video Editor and Supreme Timeline Editor.
 */
object CinematicTransitionLibrary {

    const val ID_HARD_CUT = "hard_cut"
    const val ID_CROSS_DISSOLVE = "cross_dissolve"
    const val ID_DIP_TO_BLACK = "dip_to_black"
    const val ID_DIP_TO_WHITE = "dip_to_white"
    const val ID_ANAMORPHIC_FLARE = "anamorphic_flare"
    const val ID_FILM_BURN = "film_burn"
    const val ID_SHUTTER_FLASH = "shutter_flash"
    const val ID_WHIP_PAN = "whip_pan"
    const val ID_ZOOM_PUNCH = "zoom_punch"
    const val ID_SLIDE_PUSH = "slide_push"
    const val ID_IRIS_WIPE = "iris_wipe"
    const val ID_DIAGONAL_WIPE = "diagonal_wipe"
    const val ID_VENETIAN_BLINDS = "venetian_blinds"
    const val ID_CHROMATIC_GLITCH = "chromatic_glitch"

    const val MIN_DURATION_MS = 200L
    const val MAX_DURATION_MS = 2500L

    val presets: List<CinematicTransitionPreset> = listOf(
        CinematicTransitionPreset(
            id = ID_HARD_CUT,
            name = "Direct Cut",
            shortBadge = "CUT",
            category = TransitionCategory.CLASSIC,
            description = "Instantaneous zero-frame editorial cut with crisp rhythm.",
            defaultDurationMs = 200L,
            defaultEasing = TransitionEasing.LINEAR,
            accentColorHex = 0xFF94A3B8,
            style = CustomTransitionStyle.HARD_CUT,
            legacyTransition = CinematicTransition.CUT
        ),
        CinematicTransitionPreset(
            id = ID_CROSS_DISSOLVE,
            name = "Cross Dissolve",
            shortBadge = "X-DIS",
            category = TransitionCategory.CLASSIC,
            description = "Silky luminance cross-fade linking two emotional beats.",
            defaultDurationMs = 900L,
            defaultEasing = TransitionEasing.EASE_IN_OUT,
            accentColorHex = 0xFF38BDF8,
            style = CustomTransitionStyle.CROSS_DISSOLVE,
            legacyTransition = CinematicTransition.CROSS_DISSOLVE
        ),
        CinematicTransitionPreset(
            id = ID_DIP_TO_BLACK,
            name = "Dip to Black",
            shortBadge = "DIP-B",
            category = TransitionCategory.CLASSIC,
            description = "Classical theatrical dip through deep obsidian black.",
            defaultDurationMs = 1000L,
            defaultEasing = TransitionEasing.EASE_IN_OUT,
            accentColorHex = 0xFFE2E8F0,
            style = CustomTransitionStyle.DIP_TO_BLACK,
            legacyTransition = CinematicTransition.DIP_TO_BLACK
        ),
        CinematicTransitionPreset(
            id = ID_DIP_TO_WHITE,
            name = "Dip to White",
            shortBadge = "DIP-W",
            category = TransitionCategory.CLASSIC,
            description = "High-exposure flashback whiteout flare between scenes.",
            defaultDurationMs = 800L,
            defaultEasing = TransitionEasing.CINEMATIC_EXPO,
            accentColorHex = 0xFFFEF08A,
            style = CustomTransitionStyle.DIP_TO_WHITE,
            legacyTransition = CinematicTransition.FADE_TO_WHITE
        ),
        CinematicTransitionPreset(
            id = ID_ANAMORPHIC_FLARE,
            name = "Anamorphic Flare",
            shortBadge = "FLARE",
            category = TransitionCategory.OPTICAL,
            description = "Widescreen cyan-gold optical streak sweeping across the lens.",
            defaultDurationMs = 900L,
            defaultEasing = TransitionEasing.CINEMATIC_EXPO,
            accentColorHex = 0xFF00E5FF,
            style = CustomTransitionStyle.ANAMORPHIC_FLARE,
            legacyTransition = CinematicTransition.ANAMORPHIC_FLARE
        ),
        CinematicTransitionPreset(
            id = ID_FILM_BURN,
            name = "35mm Film Burn",
            shortBadge = "BURN",
            category = TransitionCategory.OPTICAL,
            description = "Organic amber-crimson celluloid light leak across the splice.",
            defaultDurationMs = 1000L,
            defaultEasing = TransitionEasing.EASE_IN_OUT,
            accentColorHex = 0xFFFF6B35,
            style = CustomTransitionStyle.FILM_BURN,
            legacyTransition = CinematicTransition.FILM_BURN
        ),
        CinematicTransitionPreset(
            id = ID_SHUTTER_FLASH,
            name = "Shutter Flash",
            shortBadge = "SHUT",
            category = TransitionCategory.OPTICAL,
            description = "Dual-blade cinema camera shutter snap with rim flash.",
            defaultDurationMs = 500L,
            defaultEasing = TransitionEasing.SPRING_SNAP,
            accentColorHex = 0xFFFFD700,
            style = CustomTransitionStyle.SHUTTER_FLASH,
            legacyTransition = CinematicTransition.SHUTTER_FLASH
        ),
        CinematicTransitionPreset(
            id = ID_WHIP_PAN,
            name = "Whip Pan Sweep",
            shortBadge = "WHIP",
            category = TransitionCategory.MOTION,
            description = "High-velocity horizontal camera whip with directional motion blur.",
            defaultDurationMs = 500L,
            defaultEasing = TransitionEasing.CINEMATIC_EXPO,
            accentColorHex = 0xFFF43F5E,
            style = CustomTransitionStyle.WHIP_PAN,
            legacyTransition = CinematicTransition.WHIP_PAN
        ),
        CinematicTransitionPreset(
            id = ID_ZOOM_PUNCH,
            name = "Zoom Punch Warp",
            shortBadge = "ZOOM",
            category = TransitionCategory.MOTION,
            description = "Dynamic dolly-in scale punch accelerating into the next shot.",
            defaultDurationMs = 600L,
            defaultEasing = TransitionEasing.CINEMATIC_EXPO,
            accentColorHex = 0xFFA855F7,
            style = CustomTransitionStyle.ZOOM_PUNCH,
            legacyTransition = CinematicTransition.ZOOM_PUNCH
        ),
        CinematicTransitionPreset(
            id = ID_SLIDE_PUSH,
            name = "Cinema Slide Push",
            shortBadge = "SLIDE",
            category = TransitionCategory.MOTION,
            description = "Seamless frame-to-frame lateral push with razor edge highlight.",
            defaultDurationMs = 700L,
            defaultEasing = TransitionEasing.EASE_IN_OUT,
            accentColorHex = 0xFF10B981,
            style = CustomTransitionStyle.SLIDE_PUSH,
            legacyTransition = CinematicTransition.SLIDE_PUSH
        ),
        CinematicTransitionPreset(
            id = ID_IRIS_WIPE,
            name = "Iris Aperture Wipe",
            shortBadge = "IRIS",
            category = TransitionCategory.GEOMETRIC,
            description = "Classic cinema lens aperture closing and blooming into next clip.",
            defaultDurationMs = 900L,
            defaultEasing = TransitionEasing.EASE_IN_OUT,
            accentColorHex = 0xFFF59E0B,
            style = CustomTransitionStyle.IRIS_WIPE,
            legacyTransition = CinematicTransition.IRIS_WIPE
        ),
        CinematicTransitionPreset(
            id = ID_DIAGONAL_WIPE,
            name = "Diagonal Cinema Wipe",
            shortBadge = "DIAG",
            category = TransitionCategory.GEOMETRIC,
            description = "Angled 30-degree blockbuster sweep with luminous feather edge.",
            defaultDurationMs = 750L,
            defaultEasing = TransitionEasing.EASE_IN_OUT,
            accentColorHex = 0xFF06B6D4,
            style = CustomTransitionStyle.DIAGONAL_WIPE,
            legacyTransition = CinematicTransition.DIAGONAL_WIPE
        ),
        CinematicTransitionPreset(
            id = ID_VENETIAN_BLINDS,
            name = "Venetian Blinds",
            shortBadge = "BLIND",
            category = TransitionCategory.GEOMETRIC,
            description = "Multi-slat film-noir horizontal louver reveal between scenes.",
            defaultDurationMs = 850L,
            defaultEasing = TransitionEasing.EASE_IN_OUT,
            accentColorHex = 0xFFEAB308,
            style = CustomTransitionStyle.VENETIAN_BLINDS,
            legacyTransition = CinematicTransition.VENETIAN_BLINDS
        ),
        CinematicTransitionPreset(
            id = ID_CHROMATIC_GLITCH,
            name = "RGB Chromatic Glitch",
            shortBadge = "GLITCH",
            category = TransitionCategory.STYLIZED,
            description = "High-energy RGB channel split and scanline slice for action cuts.",
            defaultDurationMs = 550L,
            defaultEasing = TransitionEasing.SPRING_SNAP,
            accentColorHex = 0xFFEC4899,
            style = CustomTransitionStyle.CHROMATIC_GLITCH,
            legacyTransition = CinematicTransition.CHROMATIC_GLITCH
        )
    )

    private val presetMap: Map<String, CinematicTransitionPreset> = presets.associateBy { it.id }

    fun byId(id: String?): CinematicTransitionPreset =
        presetMap[id] ?: presetMap.getValue(ID_CROSS_DISSOLVE)

    fun byCategory(category: TransitionCategory): List<CinematicTransitionPreset> =
        if (category == TransitionCategory.ALL) presets else presets.filter { it.category == category }

    fun search(query: String, category: TransitionCategory = TransitionCategory.ALL): List<CinematicTransitionPreset> {
        val base = byCategory(category)
        val clean = query.trim()
        if (clean.isEmpty()) return base
        return base.filter { preset ->
            preset.name.contains(clean, ignoreCase = true) ||
                preset.shortBadge.contains(clean, ignoreCase = true) ||
                preset.description.contains(clean, ignoreCase = true) ||
                preset.category.label.contains(clean, ignoreCase = true)
        }
    }

    fun byLegacyTransition(transition: CinematicTransition): CinematicTransitionPreset =
        presets.firstOrNull { it.legacyTransition == transition } ?: byId(ID_CROSS_DISSOLVE)

    fun clampDuration(durationMs: Long): Long =
        durationMs.coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)
}

/**
 * Pure timeline calculation utility for resolving clip-to-clip transition junctions
 * and real-time playback transition windows.
 */
object TransitionPlaybackCalculator {

    /**
     * Builds ordered transition junctions between every adjacent pair of VIDEO clips.
     */
    fun buildVideoJunctions(clips: List<TimelineClip>): List<TimelineTransitionJunction> {
        val videoClips = clips
            .filter { it.trackType == TrackType.VIDEO }
            .sortedBy { it.startMs }
        if (videoClips.size < 2) return emptyList()

        return buildList {
            for (i in 0 until videoClips.lastIndex) {
                val outgoing = videoClips[i]
                val incoming = videoClips[i + 1]
                val seamMs = outgoing.startMs + outgoing.durationMs
                val preset = CinematicTransitionLibrary.byId(outgoing.transitionOutId)
                val durationMs = CinematicTransitionLibrary.clampDuration(outgoing.transitionOutDurationMs)
                val easing = TransitionEasing.fromNameOrDefault(outgoing.transitionOutEasing)
                add(
                    TimelineTransitionJunction(
                        outgoingClip = outgoing,
                        incomingClip = incoming,
                        seamMs = seamMs,
                        preset = preset,
                        durationMs = durationMs,
                        easing = easing
                    )
                )
            }
        }
    }

    /**
     * Resolves whether [playheadMs] currently falls inside an active transition window
     * centered on the seam between two consecutive VIDEO clips.
     */
    fun resolveActiveTransition(
        clips: List<TimelineClip>,
        playheadMs: Long
    ): ActiveTransitionWindow? {
        val junctions = buildVideoJunctions(clips)
        for (junction in junctions) {
            if (!junction.isActiveEffect) continue
            val maxAllowed = minOf(
                junction.durationMs,
                (junction.outgoingClip.durationMs * 0.8f).toLong().coerceAtLeast(200L),
                (junction.incomingClip.durationMs * 0.8f).toLong().coerceAtLeast(200L)
            )
            val halfWindow = maxAllowed / 2L
            val windowStart = (junction.seamMs - halfWindow).coerceAtLeast(0L)
            val windowEnd = junction.seamMs + halfWindow
            if (playheadMs in windowStart..windowEnd && windowEnd > windowStart) {
                val raw = ((playheadMs - windowStart).toFloat() / (windowEnd - windowStart).toFloat())
                    .coerceIn(0f, 1f)
                return ActiveTransitionWindow(
                    outgoingClip = junction.outgoingClip,
                    incomingClip = junction.incomingClip,
                    seamMs = junction.seamMs,
                    preset = junction.preset,
                    durationMs = maxAllowed,
                    easing = junction.easing,
                    rawProgress = raw,
                    easedProgress = junction.easing.apply(raw)
                )
            }
        }
        return null
    }
}
