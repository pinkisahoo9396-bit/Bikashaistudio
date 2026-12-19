package com.example.model

import java.util.UUID

/**
 * MultiTrackType defines the high-level classification of tracks on the editing timeline:
 * - VIDEO: Primary A-roll footage, secondary B-roll, cutaways, camera angles.
 * - AUDIO: Character dialogues, director voiceovers, background score/music, SFX, ambient atmos.
 * - SUBTITLE: Multilingual subtitles, opening/closing titles, dialogue closed-captions, credits.
 * - VFX: Particle systems, chroma green-screen keying, visual effect overlays, lighting flares.
 */
enum class MultiTrackType(val displayName: String, val defaultColorHex: String) {
    VIDEO("Video Track", "#2563EB"),
    AUDIO("Audio Track", "#059669"),
    SUBTITLE("Subtitle Track", "#FFD700"),
    VFX("VFX & Overlay Track", "#8B5CF6")
}

/**
 * TrackMediaType categorizes the nature of assets referenced within timeline clips.
 */
enum class TrackMediaType {
    VIDEO,
    AUDIO,
    IMAGE,
    SUBTITLE_TEXT,
    VFX_OVERLAY
}

/**
 * AssetReference represents an external or generated media asset bound to a clip.
 * Encapsulates file URI/path, duration, dimensions, sample rates, and metadata.
 */
data class AssetReference(
    val assetId: String = UUID.randomUUID().toString(),
    val name: String,
    val uri: String,
    val mediaType: TrackMediaType,
    val mimeType: String = "",
    val originalDurationMs: Long = 0L,
    val width: Int = 1920,
    val height: Int = 1080,
    val frameRate: Float = 24.0f,
    val sampleRateHz: Int = 48000,
    val audioChannels: Int = 2,
    val fileSizeByte: Long = 0L,
    val thumbnailUri: String? = null,
    val checksum: String? = null,
    val metadata: Map<String, String> = emptyMap()
)

/**
 * ClipTransition defines in/out visual or audio transitions between consecutive clips.
 */
data class ClipTransition(
    val type: String = "CUT", // CUT, FADE_IN, FADE_OUT, CROSS_DISSOLVE, WIPE, DIP_TO_BLACK
    val durationMs: Long = 500L
)

/**
 * TrackClip represents an individual media clip placed on a timeline track.
 * Holds timeline placement (start offset), displayed duration, source in/out trim points,
 * speed, volume, transitions, color grading, subtitles, and asset reference.
 */
data class TrackClip(
    val clipId: String = UUID.randomUUID().toString(),
    val name: String,
    val trackId: String,
    val assetReference: AssetReference? = null,
    val startOffsetMs: Long = 0L,
    val durationMs: Long = 4000L,
    val sourceInMs: Long = 0L,
    val sourceOutMs: Long = sourceInMs + durationMs,
    val playbackSpeed: Float = 1.0f,
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val opacity: Float = 1.0f,
    val subtitleText: String? = null,
    val subtitleLanguage: String? = null,
    val vfxShaderOrFilter: String? = null,
    val colorGradingPreset: String? = null,
    val transitionIn: ClipTransition? = null,
    val transitionOut: ClipTransition? = null,
    val isLocked: Boolean = false,
    val zIndex: Int = 0
) {
    val endOffsetMs: Long
        get() = startOffsetMs + durationMs

    fun containsTime(timeMs: Long): Boolean {
        return timeMs in startOffsetMs until endOffsetMs
    }
}

/**
 * TimelineTrack represents a single horizontal lane in the multi-track film timeline.
 * Supports Video, Audio, Subtitle, and VFX track types with Mute, Solo, Lock, and Volume controls.
 */
data class TimelineTrack(
    val trackId: String = UUID.randomUUID().toString(),
    val name: String,
    val trackType: MultiTrackType,
    val trackIndex: Int = 0,
    val isMuted: Boolean = false,
    val isSolo: Boolean = false,
    val isLocked: Boolean = false,
    val isVisible: Boolean = true,
    val volume: Float = 1.0f,
    val pan: Float = 0.0f, // -1.0f (Left) to +1.0f (Right)
    val colorHex: String = trackType.defaultColorHex,
    val clips: List<TrackClip> = emptyList()
) {
    val totalDurationMs: Long
        get() = clips.maxOfOrNull { it.endOffsetMs } ?: 0L

    fun getClipAt(timeMs: Long): TrackClip? {
        return clips.firstOrNull { it.containsTime(timeMs) }
    }

    fun addClip(clip: TrackClip): TimelineTrack {
        val updatedClips = (clips + clip.copy(trackId = this.trackId)).sortedBy { it.startOffsetMs }
        return copy(clips = updatedClips)
    }

    fun removeClip(clipId: String): TimelineTrack {
        return copy(clips = clips.filterNot { it.clipId == clipId })
    }

    fun updateClip(updatedClip: TrackClip): TimelineTrack {
        val updatedClips = clips.map { if (it.clipId == updatedClip.clipId) updatedClip else it }
            .sortedBy { it.startOffsetMs }
        return copy(clips = updatedClips)
    }

    fun splitClipAt(clipId: String, splitPointMs: Long): TimelineTrack {
        val clip = clips.find { it.clipId == clipId } ?: return this
        if (splitPointMs <= clip.startOffsetMs || splitPointMs >= clip.endOffsetMs) return this

        val firstDuration = splitPointMs - clip.startOffsetMs
        val secondDuration = clip.endOffsetMs - splitPointMs

        val firstClip = clip.copy(
            durationMs = firstDuration,
            sourceOutMs = clip.sourceInMs + firstDuration
        )

        val secondClip = clip.copy(
            clipId = UUID.randomUUID().toString(),
            name = "${clip.name} (Part 2)",
            startOffsetMs = splitPointMs,
            durationMs = secondDuration,
            sourceInMs = clip.sourceInMs + firstDuration,
            sourceOutMs = clip.sourceOutMs
        )

        val newClips = clips.map { if (it.clipId == clipId) firstClip else it } + secondClip
        return copy(clips = newClips.sortedBy { it.startOffsetMs })
    }
}

/**
 * MultiTrackTimeline groups all tracks (Video, Audio, Subtitle, VFX) for a movie project.
 */
data class MultiTrackTimeline(
    val timelineId: String = UUID.randomUUID().toString(),
    val projectId: String,
    val name: String = "Supreme Cinema Timeline",
    val tracks: List<TimelineTrack> = emptyList(),
    val frameRate: Float = 24.0f
) {
    val totalDurationMs: Long
        get() = tracks.maxOfOrNull { it.totalDurationMs } ?: 0L

    val videoTracks: List<TimelineTrack>
        get() = tracks.filter { it.trackType == MultiTrackType.VIDEO }

    val audioTracks: List<TimelineTrack>
        get() = tracks.filter { it.trackType == MultiTrackType.AUDIO }

    val subtitleTracks: List<TimelineTrack>
        get() = tracks.filter { it.trackType == MultiTrackType.SUBTITLE }

    val vfxTracks: List<TimelineTrack>
        get() = tracks.filter { it.trackType == MultiTrackType.VFX }

    fun findTrack(trackId: String): TimelineTrack? {
        return tracks.find { it.trackId == trackId }
    }

    fun updateTrack(updatedTrack: TimelineTrack): MultiTrackTimeline {
        return copy(tracks = tracks.map { if (it.trackId == updatedTrack.trackId) updatedTrack else it })
    }
}
