package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Phase 19 Room DAOs — Automatic Film Editor, AI Director Editing & Master Rendering.
 */

@Dao
interface Phase19ClipMetadataDao {
    @Query("SELECT * FROM phase19_clip_metadata WHERE projectId = :projectId ORDER BY sceneNumber ASC, shotNumber ASC")
    fun observeForProject(projectId: String): Flow<List<Phase19ClipMetadataEntity>>

    @Query("SELECT * FROM phase19_clip_metadata WHERE projectId = :projectId ORDER BY sceneNumber ASC, shotNumber ASC")
    suspend fun getForProject(projectId: String): List<Phase19ClipMetadataEntity>

    @Query("SELECT * FROM phase19_clip_metadata WHERE clipId = :clipId LIMIT 1")
    suspend fun getByClipId(clipId: String): Phase19ClipMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase19ClipMetadataEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase19ClipMetadataEntity>)

    @Query("DELETE FROM phase19_clip_metadata WHERE clipId = :clipId")
    suspend fun deleteByClipId(clipId: String)

    @Query("DELETE FROM phase19_clip_metadata WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface FilmEditVersionDao {
    @Query("SELECT * FROM phase19_edit_versions WHERE projectId = :projectId ORDER BY versionNumber DESC, createdAt DESC")
    fun observeVersions(projectId: String): Flow<List<FilmEditVersionEntity>>

    @Query("SELECT * FROM phase19_edit_versions WHERE projectId = :projectId ORDER BY versionNumber DESC, createdAt DESC")
    suspend fun getVersionsDirect(projectId: String): List<FilmEditVersionEntity>

    @Query("SELECT * FROM phase19_edit_versions WHERE versionId = :versionId LIMIT 1")
    suspend fun getById(versionId: String): FilmEditVersionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(version: FilmEditVersionEntity)

    @Query("UPDATE phase19_edit_versions SET isUndone = :undone WHERE versionId = :versionId")
    suspend fun setUndone(versionId: String, undone: Boolean)
}

@Dao
interface SubtitleCueDao {
    @Query("SELECT * FROM phase19_subtitle_cues WHERE projectId = :projectId ORDER BY startTimeMs ASC, sortOrder ASC")
    fun observeForProject(projectId: String): Flow<List<SubtitleCueEntity>>

    @Query("SELECT * FROM phase19_subtitle_cues WHERE projectId = :projectId ORDER BY startTimeMs ASC, sortOrder ASC")
    suspend fun getForProject(projectId: String): List<SubtitleCueEntity>

    @Query("SELECT * FROM phase19_subtitle_cues WHERE projectId = :projectId AND language = :language ORDER BY startTimeMs ASC, sortOrder ASC")
    suspend fun getForProjectAndLanguage(projectId: String, language: String): List<SubtitleCueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(cue: SubtitleCueEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(cues: List<SubtitleCueEntity>)

    @Query("DELETE FROM phase19_subtitle_cues WHERE cueId = :cueId")
    suspend fun deleteById(cueId: String)

    @Query("DELETE FROM phase19_subtitle_cues WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface EditColorGradeDao {
    @Query("SELECT * FROM phase19_color_grades WHERE projectId = :projectId ORDER BY sceneNumber ASC")
    fun observeForProject(projectId: String): Flow<List<EditColorGradeEntity>>

    @Query("SELECT * FROM phase19_color_grades WHERE projectId = :projectId ORDER BY sceneNumber ASC")
    suspend fun getForProject(projectId: String): List<EditColorGradeEntity>

    @Query("SELECT * FROM phase19_color_grades WHERE projectId = :projectId AND sceneNumber = :sceneNumber LIMIT 1")
    suspend fun getForScene(projectId: String, sceneNumber: Int): EditColorGradeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(grade: EditColorGradeEntity)
}

@Dao
interface DirectorEditSuggestionDao {
    @Query("SELECT * FROM phase19_director_suggestions WHERE projectId = :projectId ORDER BY sceneNumber ASC, createdAt DESC")
    fun observeForProject(projectId: String): Flow<List<DirectorEditSuggestionEntity>>

    @Query("SELECT * FROM phase19_director_suggestions WHERE projectId = :projectId ORDER BY sceneNumber ASC, createdAt DESC")
    suspend fun getForProject(projectId: String): List<DirectorEditSuggestionEntity>

    @Query("SELECT * FROM phase19_director_suggestions WHERE suggestionId = :id LIMIT 1")
    suspend fun getById(id: String): DirectorEditSuggestionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DirectorEditSuggestionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<DirectorEditSuggestionEntity>)

    @Query("DELETE FROM phase19_director_suggestions WHERE projectId = :projectId AND status = 'PENDING'")
    suspend fun clearPendingForProject(projectId: String)
}

@Dao
interface StoryContinuityReportDao {
    @Query("SELECT * FROM phase19_continuity_reports WHERE projectId = :projectId ORDER BY createdAt DESC LIMIT 1")
    fun observeLatest(projectId: String): Flow<StoryContinuityReportEntity?>

    @Query("SELECT * FROM phase19_continuity_reports WHERE projectId = :projectId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestForProject(projectId: String): StoryContinuityReportEntity?

    @Query("SELECT * FROM phase19_continuity_reports WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getForProject(projectId: String): List<StoryContinuityReportEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: StoryContinuityReportEntity)
}

@Dao
interface OneClickAssemblyJobDao {
    @Query("SELECT * FROM phase19_assembly_jobs WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeForProject(projectId: String): Flow<List<OneClickAssemblyJobEntity>>

    @Query("SELECT * FROM phase19_assembly_jobs WHERE projectId = :projectId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestForProject(projectId: String): OneClickAssemblyJobEntity?

    @Query("SELECT * FROM phase19_assembly_jobs WHERE jobId = :jobId LIMIT 1")
    suspend fun getById(jobId: String): OneClickAssemblyJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(job: OneClickAssemblyJobEntity)
}

@Dao
interface MasterRenderJobDao {
    @Query("SELECT * FROM phase19_render_jobs WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeForProject(projectId: String): Flow<List<MasterRenderJobEntity>>

    @Query("SELECT * FROM phase19_render_jobs WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getForProject(projectId: String): List<MasterRenderJobEntity>

    @Query("SELECT * FROM phase19_render_jobs WHERE jobId = :jobId LIMIT 1")
    suspend fun getById(jobId: String): MasterRenderJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(job: MasterRenderJobEntity)
}
