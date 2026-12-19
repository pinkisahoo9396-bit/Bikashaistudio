package com.example.editor

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface EditorTimelineDao {

    @Query("SELECT * FROM editor_timeline_clips WHERE projectId = :projectId ORDER BY trackType ASC, sortOrder ASC, startOffsetMs ASC")
    fun observeClipsForProject(projectId: String): Flow<List<EditorTimelineClip>>

    @Query("SELECT * FROM editor_timeline_clips WHERE projectId = :projectId ORDER BY trackType ASC, sortOrder ASC, startOffsetMs ASC")
    suspend fun getClipsForProject(projectId: String): List<EditorTimelineClip>

    @Query("SELECT * FROM editor_timeline_clips WHERE projectId = :projectId AND trackType = :trackType ORDER BY sortOrder ASC, startOffsetMs ASC")
    suspend fun getClipsForTrack(projectId: String, trackType: EditorTrackType): List<EditorTimelineClip>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClip(clip: EditorTimelineClip)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(clips: List<EditorTimelineClip>)

    @Update
    suspend fun updateClip(clip: EditorTimelineClip)

    @Query("DELETE FROM editor_timeline_clips WHERE clipId = :clipId")
    suspend fun deleteClip(clipId: String)

    @Query("DELETE FROM editor_timeline_clips WHERE projectId = :projectId")
    suspend fun clearTimelineForProject(projectId: String)

    @Query("UPDATE editor_timeline_clips SET startOffsetMs = :startOffsetMs, durationMs = :durationMs WHERE clipId = :clipId")
    suspend fun updateClipDurationAndOffset(clipId: String, startOffsetMs: Long, durationMs: Long)

    @Query("UPDATE editor_timeline_clips SET volume = :volume WHERE clipId = :clipId")
    suspend fun updateClipVolume(clipId: String, volume: Float)

    @Query("UPDATE editor_timeline_clips SET transition = :transition WHERE clipId = :clipId")
    suspend fun updateClipTransition(clipId: String, transition: CinematicTransition)
}
