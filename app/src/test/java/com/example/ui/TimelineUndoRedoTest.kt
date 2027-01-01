package com.example.ui

import com.example.data.CinemaStudioRepository
import com.example.data.models.TrackType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineUndoRedoTest {

    @Test
    fun addUndoRedoRestoresExactTimelineState() {
        val repo = CinemaStudioRepository()
        val initialCount = repo.timelineClips.value.size
        assertFalse(repo.canUndoTimeline.value)
        assertFalse(repo.canRedoTimeline.value)

        repo.addClip(TrackType.VIDEO, "Opening Drone Shot", 5000L)
        assertEquals(initialCount + 1, repo.timelineClips.value.size)
        assertTrue(repo.canUndoTimeline.value)
        assertFalse(repo.canRedoTimeline.value)

        assertTrue(repo.undoTimelineEdit())
        assertEquals(initialCount, repo.timelineClips.value.size)
        assertFalse(repo.canUndoTimeline.value)
        assertTrue(repo.canRedoTimeline.value)

        assertTrue(repo.redoTimelineEdit())
        assertEquals(initialCount + 1, repo.timelineClips.value.size)
        assertTrue(repo.canUndoTimeline.value)
        assertFalse(repo.canRedoTimeline.value)
    }

    @Test
    fun newEditClearsRedoStackAndEnforcesHistoryCap() {
        val repo = CinemaStudioRepository()
        repo.addClip(TrackType.AUDIO, "BGM Take 1", 3000L)
        assertTrue(repo.undoTimelineEdit())
        assertTrue(repo.canRedoTimeline.value)

        // New edit must invalidate redo history
        repo.addClip(TrackType.AUDIO, "BGM Take 2", 4000L)
        assertFalse(repo.canRedoTimeline.value)

        // Exceed 30-step cap and verify bounded undo count
        repeat(40) { idx ->
            repo.addClip(TrackType.VIDEO, "Scene $idx", 1000L)
        }
        var undoSteps = 0
        while (repo.undoTimelineEdit()) {
            undoSteps++
        }
        assertEquals(30, undoSteps)
        assertFalse(repo.undoTimelineEdit())
    }
}
