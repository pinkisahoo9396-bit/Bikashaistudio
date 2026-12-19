package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase43SerialShowDao {
    @Query("SELECT * FROM phase43_serial_shows ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<Phase43SerialShowEntity>>

    @Query("SELECT * FROM phase43_serial_shows ORDER BY createdAt ASC")
    suspend fun getAll(): List<Phase43SerialShowEntity>

    @Query("SELECT * FROM phase43_serial_shows WHERE serialId = :serialId LIMIT 1")
    suspend fun getById(serialId: String): Phase43SerialShowEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase43SerialShowEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase43SerialShowEntity>)
}

@Dao
interface Phase43SerialContinuityDao {
    @Query("SELECT * FROM phase43_serial_continuity ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase43SerialContinuityEntity>>

    @Query("SELECT * FROM phase43_serial_continuity WHERE serialId = :serialId LIMIT 1")
    suspend fun getBySerialId(serialId: String): Phase43SerialContinuityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase43SerialContinuityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase43SerialContinuityEntity>)
}

@Dao
interface Phase43SerialEpisodeDao {
    @Query("SELECT * FROM phase43_serial_episodes ORDER BY updatedAt DESC LIMIT 120")
    fun observeRecent(): Flow<List<Phase43SerialEpisodeEntity>>

    @Query("SELECT * FROM phase43_serial_episodes WHERE serialId = :serialId ORDER BY episodeNumber ASC")
    suspend fun getBySerialId(serialId: String): List<Phase43SerialEpisodeEntity>

    @Query("SELECT * FROM phase43_serial_episodes WHERE serialId = :serialId AND episodeNumber = :episodeNumber LIMIT 1")
    suspend fun getBySerialAndNumber(serialId: String, episodeNumber: Int): Phase43SerialEpisodeEntity?

    @Query("SELECT * FROM phase43_serial_episodes WHERE episodeId = :episodeId LIMIT 1")
    suspend fun getById(episodeId: String): Phase43SerialEpisodeEntity?

    @Query("SELECT * FROM phase43_serial_episodes ORDER BY serialId ASC, episodeNumber ASC")
    suspend fun getAll(): List<Phase43SerialEpisodeEntity>

    @Query("SELECT COUNT(*) FROM phase43_serial_episodes WHERE serialId = :serialId")
    suspend fun countForSerial(serialId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase43SerialEpisodeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase43SerialEpisodeEntity>)
}

@Dao
interface Phase43DailyEpgSlotDao {
    @Query("SELECT * FROM phase43_daily_epg_slots ORDER BY broadcastDateIst DESC, slotIndex ASC LIMIT 144")
    fun observeSchedule(): Flow<List<Phase43DailyEpgSlotEntity>>

    @Query("SELECT * FROM phase43_daily_epg_slots WHERE broadcastDateIst = :dateIst ORDER BY slotIndex ASC")
    suspend fun getForDate(dateIst: String): List<Phase43DailyEpgSlotEntity>

    @Query("SELECT * FROM phase43_daily_epg_slots ORDER BY broadcastDateIst DESC, slotIndex ASC")
    suspend fun getAll(): List<Phase43DailyEpgSlotEntity>

    @Query("DELETE FROM phase43_daily_epg_slots WHERE broadcastDateIst = :dateIst")
    suspend fun clearForDate(dateIst: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase43DailyEpgSlotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase43DailyEpgSlotEntity>)
}

@Dao
interface Phase43SerialLanguageVersionDao {
    @Query("SELECT * FROM phase43_serial_language_versions ORDER BY serialId ASC, languageCode ASC")
    fun observeAll(): Flow<List<Phase43SerialLanguageVersionEntity>>

    @Query("SELECT * FROM phase43_serial_language_versions WHERE serialId = :serialId ORDER BY languageCode ASC")
    suspend fun getForSerial(serialId: String): List<Phase43SerialLanguageVersionEntity>

    @Query("SELECT * FROM phase43_serial_language_versions WHERE versionId = :versionId LIMIT 1")
    suspend fun getById(versionId: String): Phase43SerialLanguageVersionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase43SerialLanguageVersionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase43SerialLanguageVersionEntity>)
}

@Dao
interface Phase43SerialNetworkControlDao {
    @Query("SELECT * FROM phase43_serial_network_control WHERE configId = 'serial_tv_43_primary' LIMIT 1")
    fun observeControl(): Flow<Phase43SerialNetworkControlEntity?>

    @Query("SELECT * FROM phase43_serial_network_control WHERE configId = 'serial_tv_43_primary' LIMIT 1")
    suspend fun getControl(): Phase43SerialNetworkControlEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase43SerialNetworkControlEntity)
}

@Dao
interface Phase43SerialAuditLogDao {
    @Query("SELECT * FROM phase43_serial_audit_logs ORDER BY createdAt DESC LIMIT 120")
    fun observeRecent(): Flow<List<Phase43SerialAuditLogEntity>>

    @Query("SELECT * FROM phase43_serial_audit_logs ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase43SerialAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: Phase43SerialAuditLogEntity)
}
