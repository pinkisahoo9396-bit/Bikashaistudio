package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase40OttMovieDao {
    @Query("SELECT * FROM phase40_ott_movies ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase40OttMovieEntity>>

    @Query("SELECT * FROM phase40_ott_movies ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase40OttMovieEntity>

    @Query("SELECT * FROM phase40_ott_movies WHERE movieId = :movieId LIMIT 1")
    suspend fun getById(movieId: String): Phase40OttMovieEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase40OttMovieEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase40OttMovieEntity>)
}

@Dao
interface Phase40OttSeriesDao {
    @Query("SELECT * FROM phase40_ott_series ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase40OttSeriesEntity>>

    @Query("SELECT * FROM phase40_ott_series ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase40OttSeriesEntity>

    @Query("SELECT * FROM phase40_ott_series WHERE seriesId = :seriesId LIMIT 1")
    suspend fun getById(seriesId: String): Phase40OttSeriesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase40OttSeriesEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase40OttSeriesEntity>)
}

@Dao
interface Phase40OttSeasonDao {
    @Query("SELECT * FROM phase40_ott_seasons ORDER BY seriesId ASC, seasonNumber ASC")
    fun observeAll(): Flow<List<Phase40OttSeasonEntity>>

    @Query("SELECT * FROM phase40_ott_seasons WHERE seriesId = :seriesId ORDER BY seasonNumber ASC")
    suspend fun getForSeries(seriesId: String): List<Phase40OttSeasonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase40OttSeasonEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase40OttSeasonEntity>)
}

@Dao
interface Phase40OttEpisodeDao {
    @Query("SELECT * FROM phase40_ott_episodes ORDER BY seriesId ASC, episodeNumber ASC")
    fun observeAll(): Flow<List<Phase40OttEpisodeEntity>>

    @Query("SELECT * FROM phase40_ott_episodes ORDER BY seriesId ASC, episodeNumber ASC")
    suspend fun getAll(): List<Phase40OttEpisodeEntity>

    @Query("SELECT * FROM phase40_ott_episodes WHERE episodeId = :episodeId LIMIT 1")
    suspend fun getById(episodeId: String): Phase40OttEpisodeEntity?

    @Query("SELECT * FROM phase40_ott_episodes WHERE seriesId = :seriesId ORDER BY episodeNumber ASC")
    suspend fun getForSeries(seriesId: String): List<Phase40OttEpisodeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase40OttEpisodeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase40OttEpisodeEntity>)
}

@Dao
interface Phase40OttLanguageVersionDao {
    @Query("SELECT * FROM phase40_ott_languages ORDER BY contentId ASC, languageCode ASC")
    fun observeAll(): Flow<List<Phase40OttLanguageVersionEntity>>

    @Query("SELECT * FROM phase40_ott_languages WHERE langVersionId = :id LIMIT 1")
    suspend fun getById(id: String): Phase40OttLanguageVersionEntity?

    @Query("SELECT * FROM phase40_ott_languages WHERE contentId = :contentId ORDER BY languageCode ASC")
    suspend fun getForContent(contentId: String): List<Phase40OttLanguageVersionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase40OttLanguageVersionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase40OttLanguageVersionEntity>)
}

@Dao
interface Phase40OttReleaseCalendarDao {
    @Query("SELECT * FROM phase40_ott_release_calendar ORDER BY scheduledEpochMs ASC")
    fun observeAll(): Flow<List<Phase40OttReleaseCalendarEntity>>

    @Query("SELECT * FROM phase40_ott_release_calendar ORDER BY scheduledEpochMs ASC")
    suspend fun getAll(): List<Phase40OttReleaseCalendarEntity>

    @Query("SELECT * FROM phase40_ott_release_calendar WHERE calendarId = :calendarId LIMIT 1")
    suspend fun getById(calendarId: String): Phase40OttReleaseCalendarEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase40OttReleaseCalendarEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase40OttReleaseCalendarEntity>)
}

@Dao
interface Phase40OttSubscriptionDao {
    @Query("SELECT * FROM phase40_ott_subscriptions ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase40OttSubscriptionEntity>>

    @Query("SELECT * FROM phase40_ott_subscriptions ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase40OttSubscriptionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase40OttSubscriptionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase40OttSubscriptionEntity>)
}

@Dao
interface Phase40OttWatchlistDao {
    @Query("SELECT * FROM phase40_ott_watchlists ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<Phase40OttWatchlistEntity>>

    @Query("SELECT * FROM phase40_ott_watchlists WHERE contentId = :contentId LIMIT 1")
    suspend fun getByContentId(contentId: String): Phase40OttWatchlistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase40OttWatchlistEntity)

    @Query("DELETE FROM phase40_ott_watchlists WHERE contentId = :contentId")
    suspend fun deleteByContentId(contentId: String)

    @Query("DELETE FROM phase40_ott_watchlists")
    suspend fun clearAll()
}

@Dao
interface Phase40OttViewingHistoryDao {
    @Query("SELECT * FROM phase40_ott_viewing_history ORDER BY lastWatchedAt DESC")
    fun observeAll(): Flow<List<Phase40OttViewingHistoryEntity>>

    @Query("SELECT * FROM phase40_ott_viewing_history ORDER BY lastWatchedAt DESC")
    suspend fun getAll(): List<Phase40OttViewingHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase40OttViewingHistoryEntity)

    @Query("DELETE FROM phase40_ott_viewing_history")
    suspend fun clearAll()
}

@Dao
interface Phase40OttStreamingAssetDao {
    @Query("SELECT * FROM phase40_ott_streaming_assets ORDER BY assetId ASC")
    fun observeAll(): Flow<List<Phase40OttStreamingAssetEntity>>

    @Query("SELECT * FROM phase40_ott_streaming_assets ORDER BY assetId ASC")
    suspend fun getAll(): List<Phase40OttStreamingAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase40OttStreamingAssetEntity>)
}

@Dao
interface Phase40OttContentRightsDao {
    @Query("SELECT * FROM phase40_ott_content_rights ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase40OttContentRightsEntity>>

    @Query("SELECT * FROM phase40_ott_content_rights ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase40OttContentRightsEntity>

    @Query("SELECT * FROM phase40_ott_content_rights WHERE contentId = :contentId LIMIT 1")
    suspend fun getByContentId(contentId: String): Phase40OttContentRightsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase40OttContentRightsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase40OttContentRightsEntity>)
}

@Dao
interface Phase40OttModerationDao {
    @Query("SELECT * FROM phase40_ott_moderation_records ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase40OttModerationRecordEntity>>

    @Query("SELECT * FROM phase40_ott_moderation_records WHERE contentId = :contentId LIMIT 1")
    suspend fun getByContentId(contentId: String): Phase40OttModerationRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase40OttModerationRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase40OttModerationRecordEntity>)
}

@Dao
interface Phase40OttAnalyticsDao {
    @Query("SELECT * FROM phase40_ott_analytics ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase40OttAnalyticsEntity>>

    @Query("SELECT * FROM phase40_ott_analytics ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase40OttAnalyticsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase40OttAnalyticsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase40OttAnalyticsEntity>)

    @Query("DELETE FROM phase40_ott_analytics WHERE dataProvenance = 'LOCAL_APP_EVENT'")
    suspend fun clearPersonalLocalEvents()
}

@Dao
interface Phase40OttGovernanceDao {
    @Query("SELECT * FROM phase40_ott_governance_state WHERE configId = 'paabxstreem_primary_governance' LIMIT 1")
    fun observeConfig(): Flow<Phase40OttGovernanceStateEntity?>

    @Query("SELECT * FROM phase40_ott_governance_state WHERE configId = 'paabxstreem_primary_governance' LIMIT 1")
    suspend fun getConfig(): Phase40OttGovernanceStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase40OttGovernanceStateEntity)
}

@Dao
interface Phase40OttAuditLogDao {
    @Query("SELECT * FROM phase40_ott_audit_logs ORDER BY createdAt DESC LIMIT 120")
    fun observeRecent(): Flow<List<Phase40OttAuditLogEntity>>

    @Query("SELECT * FROM phase40_ott_audit_logs ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase40OttAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: Phase40OttAuditLogEntity)
}
