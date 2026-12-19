package com.example.editor

import com.example.data.CinemaStudioRepository
import com.example.data.models.TimelineClip
import com.example.data.models.TrackType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CinematicTransitionLibraryTest {

    @Test
    fun libraryContains14UniquePresetsCoveringAllStyles() {
        val presets = CinematicTransitionLibrary.presets
        assertEquals(14, presets.size)
        assertEquals(presets.size, presets.map { it.id }.toSet().size)
        assertEquals(CustomTransitionStyle.entries.toSet(), presets.map { it.style }.toSet())

        presets.forEach { preset ->
            assertTrue("Preset ${preset.id} name should not be blank", preset.name.isNotBlank())
            assertTrue("Preset ${preset.id} badge should not be blank", preset.shortBadge.isNotBlank())
            assertTrue(
                "Preset ${preset.id} duration out of bounds",
                preset.defaultDurationMs in CinematicTransitionLibrary.MIN_DURATION_MS..CinematicTransitionLibrary.MAX_DURATION_MS
            )
            assertEquals(preset, CinematicTransitionLibrary.byId(preset.id))
            assertEquals(preset, CinematicTransitionLibrary.byLegacyTransition(preset.legacyTransition))
        }
    }

    @Test
    fun byIdFallsBackToCrossDissolveForUnknownOrNullId() {
        assertEquals(
            CinematicTransitionLibrary.ID_CROSS_DISSOLVE,
            CinematicTransitionLibrary.byId(null).id
        )
        assertEquals(
            CinematicTransitionLibrary.ID_CROSS_DISSOLVE,
            CinematicTransitionLibrary.byId("non_existent_transition").id
        )
    }

    @Test
    fun categoryAndSearchFiltersWorkAccurately() {
        assertEquals(14, CinematicTransitionLibrary.byCategory(TransitionCategory.ALL).size)

        val optical = CinematicTransitionLibrary.byCategory(TransitionCategory.OPTICAL)
        assertEquals(3, optical.size)
        assertTrue(optical.all { it.category == TransitionCategory.OPTICAL })

        val flareSearch = CinematicTransitionLibrary.search("anamorphic")
        assertEquals(1, flareSearch.size)
        assertEquals(CinematicTransitionLibrary.ID_ANAMORPHIC_FLARE, flareSearch.first().id)

        val badgeSearch = CinematicTransitionLibrary.search("GLITCH")
        assertEquals(1, badgeSearch.size)
        assertEquals(CinematicTransitionLibrary.ID_CHROMATIC_GLITCH, badgeSearch.first().id)

        val categoryScopedEmpty = CinematicTransitionLibrary.search("glitch", TransitionCategory.CLASSIC)
        assertTrue(categoryScopedEmpty.isEmpty())
    }

    @Test
    fun easingCurvesRespectBoundariesAndBounds() {
        val samplePoints = listOf(-0.25f, 0f, 0.1f, 0.25f, 0.5f, 0.75f, 0.9f, 1f, 1.5f)
        TransitionEasing.entries.forEach { easing ->
            assertEquals(0f, easing.apply(0f), 0.0001f)
            assertEquals(1f, easing.apply(1f), 0.0001f)
            assertEquals(0f, easing.apply(-0.5f), 0.0001f)
            assertEquals(1f, easing.apply(1.5f), 0.0001f)

            samplePoints.forEach { t ->
                val value = easing.apply(t)
                assertTrue(
                    "Easing ${easing.name} out of [0,1] at t=$t: $value",
                    value in 0f..1f
                )
            }
        }

        // Verify distinct midpoint/quarter behavior between LINEAR and CINEMATIC_EXPO
        assertEquals(0.25f, TransitionEasing.LINEAR.apply(0.25f), 0.0001f)
        assertTrue(TransitionEasing.CINEMATIC_EXPO.apply(0.25f) < 0.1f)
        assertEquals(0.5f, TransitionEasing.EASE_IN_OUT.apply(0.5f), 0.0001f)
    }

    @Test
    fun buildVideoJunctionsOrdersVideoClipsAndIgnoresOtherTracks() {
        val clips = listOf(
            TimelineClip(
                id = "v2",
                trackType = TrackType.VIDEO,
                title = "Second",
                startMs = 5000L,
                durationMs = 4000L,
                transitionOutId = CinematicTransitionLibrary.ID_HARD_CUT
            ),
            TimelineClip(
                id = "a1",
                trackType = TrackType.AUDIO,
                title = "BGM",
                startMs = 0L,
                durationMs = 12000L
            ),
            TimelineClip(
                id = "v1",
                trackType = TrackType.VIDEO,
                title = "First",
                startMs = 0L,
                durationMs = 5000L,
                transitionOutId = CinematicTransitionLibrary.ID_WHIP_PAN,
                transitionOutDurationMs = 600L,
                transitionOutEasing = "CINEMATIC_EXPO"
            ),
            TimelineClip(
                id = "v3",
                trackType = TrackType.VIDEO,
                title = "Third",
                startMs = 9000L,
                durationMs = 3000L
            )
        )

        val junctions = TransitionPlaybackCalculator.buildVideoJunctions(clips)
        assertEquals(2, junctions.size)

        val first = junctions[0]
        assertEquals("v1", first.outgoingClip.id)
        assertEquals("v2", first.incomingClip.id)
        assertEquals(5000L, first.seamMs)
        assertEquals(CinematicTransitionLibrary.ID_WHIP_PAN, first.preset.id)
        assertEquals(600L, first.durationMs)
        assertEquals(TransitionEasing.CINEMATIC_EXPO, first.easing)
        assertTrue(first.isActiveEffect)

        val second = junctions[1]
        assertEquals("v2", second.outgoingClip.id)
        assertEquals("v3", second.incomingClip.id)
        assertEquals(9000L, second.seamMs)
        assertFalse(second.isActiveEffect)
    }

    @Test
    fun resolveActiveTransitionTracksPlayheadInsideSeamWindowAndSkipsHardCuts() {
        val clips = listOf(
            TimelineClip(
                id = "c1",
                trackType = TrackType.VIDEO,
                title = "Opening",
                startMs = 0L,
                durationMs = 6000L,
                transitionOutId = CinematicTransitionLibrary.ID_ANAMORPHIC_FLARE,
                transitionOutDurationMs = 1000L,
                transitionOutEasing = "LINEAR"
            ),
            TimelineClip(
                id = "c2",
                trackType = TrackType.VIDEO,
                title = "Action",
                startMs = 6000L,
                durationMs = 6000L,
                transitionOutId = CinematicTransitionLibrary.ID_HARD_CUT,
                transitionOutDurationMs = 200L,
                transitionOutEasing = "LINEAR"
            ),
            TimelineClip(
                id = "c3",
                trackType = TrackType.VIDEO,
                title = "Finale",
                startMs = 12000L,
                durationMs = 6000L
            )
        )

        // Outside transition window (seam at 6000ms, window 5500..6500ms)
        assertNull(TransitionPlaybackCalculator.resolveActiveTransition(clips, 2000L))
        assertNull(TransitionPlaybackCalculator.resolveActiveTransition(clips, 5499L))
        assertNull(TransitionPlaybackCalculator.resolveActiveTransition(clips, 6501L))

        // Exact seam midpoint -> progress 0.5
        val atSeam = TransitionPlaybackCalculator.resolveActiveTransition(clips, 6000L)
        assertNotNull(atSeam)
        assertEquals(CinematicTransitionLibrary.ID_ANAMORPHIC_FLARE, atSeam!!.preset.id)
        assertEquals("c1", atSeam.outgoingClip.id)
        assertEquals("c2", atSeam.incomingClip.id)
        assertEquals(0.5f, atSeam.rawProgress, 0.001f)
        assertEquals(0.5f, atSeam.easedProgress, 0.001f)

        // Hard cut seam at 12000ms should never resolve an active transition window
        assertNull(TransitionPlaybackCalculator.resolveActiveTransition(clips, 12000L))
    }

    @Test
    fun repositoryTransitionOperationsUpdateClampApplyAllAndClear() {
        val repo = CinemaStudioRepository()

        // Default seeded clips have cinematic transitions
        val initialC1 = repo.timelineClips.value.first { it.id == "c1" }
        assertEquals(CinematicTransitionLibrary.ID_ANAMORPHIC_FLARE, initialC1.transitionOutId)

        // Update single clip with out-of-range duration -> clamped to MAX_DURATION_MS
        repo.updateClipTransition(
            clipId = "c1",
            transitionId = CinematicTransitionLibrary.ID_IRIS_WIPE,
            durationMs = 9999L,
            easingName = "SPRING_SNAP"
        )
        val updatedC1 = repo.timelineClips.value.first { it.id == "c1" }
        assertEquals(CinematicTransitionLibrary.ID_IRIS_WIPE, updatedC1.transitionOutId)
        assertEquals(CinematicTransitionLibrary.MAX_DURATION_MS, updatedC1.transitionOutDurationMs)
        assertEquals("SPRING_SNAP", updatedC1.transitionOutEasing)

        // Apply to all video clips (must leave non-video tracks untouched)
        repo.applyTransitionToAllVideoClips(
            transitionId = CinematicTransitionLibrary.ID_VENETIAN_BLINDS,
            durationMs = 850L,
            easingName = "EASE_IN_OUT"
        )
        val videoClips = repo.timelineClips.value.filter { it.trackType == TrackType.VIDEO }
        val nonVideoClips = repo.timelineClips.value.filter { it.trackType != TrackType.VIDEO }
        assertTrue(videoClips.isNotEmpty())
        assertTrue(videoClips.all {
            it.transitionOutId == CinematicTransitionLibrary.ID_VENETIAN_BLINDS &&
                it.transitionOutDurationMs == 850L &&
                it.transitionOutEasing == "EASE_IN_OUT"
        })
        assertTrue(nonVideoClips.none { it.transitionOutId == CinematicTransitionLibrary.ID_VENETIAN_BLINDS })

        // Clear single clip transition resets to hard_cut
        repo.clearClipTransition("c2")
        val clearedC2 = repo.timelineClips.value.first { it.id == "c2" }
        assertEquals(CinematicTransitionLibrary.ID_HARD_CUT, clearedC2.transitionOutId)
        assertEquals(CinematicTransitionLibrary.MIN_DURATION_MS, clearedC2.transitionOutDurationMs)
        assertEquals("LINEAR", clearedC2.transitionOutEasing)
    }
}
