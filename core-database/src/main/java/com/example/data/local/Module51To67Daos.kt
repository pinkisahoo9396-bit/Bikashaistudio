package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Module51To67Dao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCinemaLedger(entity: M51CinemaBrainLedgerEntity)

    @Query("SELECT * FROM m51_cinema_brain_ledgers ORDER BY updatedAt DESC")
    suspend fun getAllCinemaLedgers(): List<M51CinemaBrainLedgerEntity>

    @Query("SELECT * FROM m51_cinema_brain_ledgers ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestCinemaLedger(): M51CinemaBrainLedgerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMovieRun(entity: M52MoviePipelineRunEntity)

    @Query("SELECT * FROM m52_movie_pipeline_runs ORDER BY updatedAt DESC")
    suspend fun getAllMovieRuns(): List<M52MoviePipelineRunEntity>

    @Query("SELECT * FROM m52_movie_pipeline_runs ORDER BY updatedAt DESC")
    fun observeMovieRuns(): Flow<List<M52MoviePipelineRunEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSongProduction(entity: M54SongProductionEntity)

    @Query("SELECT * FROM m54_song_productions ORDER BY createdAt DESC")
    suspend fun getAllSongProductions(): List<M54SongProductionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocalizationPackages(entities: List<M58LocalizationPackageEntity>)

    @Query("SELECT * FROM m58_localization_packages WHERE projectId = :projectId ORDER BY languageCode ASC")
    suspend fun getLocalizationsForProject(projectId: String): List<M58LocalizationPackageEntity>

    @Query("SELECT COUNT(*) FROM m58_localization_packages")
    suspend fun countAllLocalizations(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQc16Report(entity: M62Qc16ReportEntity)

    @Query("SELECT * FROM m62_qc16_reports ORDER BY auditedAt DESC LIMIT 1")
    suspend fun getLatestQc16Report(): M62Qc16ReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReleaseAcceptance(entity: M64ReleaseAcceptanceEntity)

    @Query("SELECT * FROM m64_release_acceptances ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestReleaseAcceptance(): M64ReleaseAcceptanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertZeroBugAudit(entity: P66ZeroBugAuditEntity)

    @Query("SELECT * FROM p66_zero_bug_audits ORDER BY auditedAt DESC LIMIT 1")
    suspend fun getLatestZeroBugAudit(): P66ZeroBugAuditEntity?
}
