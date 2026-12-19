package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MissUTooXDao {

    @Query("SELECT * FROM missutoox_division_control WHERE controlId = 'MISS_U_TOO_X_MAIN' LIMIT 1")
    fun observeControl(): Flow<MissUTooXDivisionControlEntity?>

    @Query("SELECT * FROM missutoox_division_control WHERE controlId = 'MISS_U_TOO_X_MAIN' LIMIT 1")
    suspend fun getControl(): MissUTooXDivisionControlEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertControl(control: MissUTooXDivisionControlEntity)

    @Query("SELECT * FROM missutoox_content_library WHERE divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' ORDER BY updatedAt DESC")
    fun observeContentLibrary(): Flow<List<MissUTooXContentItemEntity>>

    @Query("SELECT * FROM missutoox_content_library WHERE divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' ORDER BY updatedAt DESC")
    suspend fun getAllContentItems(): List<MissUTooXContentItemEntity>

    @Query("SELECT * FROM missutoox_content_library WHERE contentId = :contentId AND divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' LIMIT 1")
    suspend fun getContentById(contentId: String): MissUTooXContentItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContent(item: MissUTooXContentItemEntity)

    @Query("SELECT * FROM missutoox_compliance_records WHERE divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' ORDER BY createdAt DESC")
    fun observeComplianceRecords(): Flow<List<MissUTooXComplianceRecordEntity>>

    @Query("SELECT * FROM missutoox_compliance_records WHERE contentId = :contentId AND divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' ORDER BY createdAt DESC")
    suspend fun getComplianceForContent(contentId: String): List<MissUTooXComplianceRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompliance(record: MissUTooXComplianceRecordEntity)

    @Query("SELECT * FROM missutoox_user_subscriptions WHERE divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' ORDER BY createdAt DESC")
    fun observeSubscribers(): Flow<List<MissUTooXSubscriberAccountEntity>>

    @Query("SELECT * FROM missutoox_user_subscriptions WHERE divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' ORDER BY createdAt DESC")
    suspend fun getAllSubscribers(): List<MissUTooXSubscriberAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscriber(account: MissUTooXSubscriberAccountEntity)

    @Query("SELECT * FROM missutoox_release_schedule WHERE divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' ORDER BY updatedAt DESC")
    fun observeReleaseSchedules(): Flow<List<MissUTooXReleaseScheduleEntity>>

    @Query("SELECT * FROM missutoox_release_schedule WHERE contentId = :contentId AND divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' LIMIT 1")
    suspend fun getScheduleForContent(contentId: String): MissUTooXReleaseScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReleaseSchedule(schedule: MissUTooXReleaseScheduleEntity)

    @Query("SELECT * FROM missutoox_analytics_revenue WHERE divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' ORDER BY recordedAt DESC")
    fun observeAnalytics(): Flow<List<MissUTooXAnalyticsRevenueEntity>>

    @Query("SELECT * FROM missutoox_analytics_revenue WHERE divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' ORDER BY recordedAt DESC")
    suspend fun getAllAnalytics(): List<MissUTooXAnalyticsRevenueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnalytics(record: MissUTooXAnalyticsRevenueEntity)

    @Query("SELECT * FROM missutoox_department_audit WHERE divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' ORDER BY createdAt DESC LIMIT 100")
    fun observeAuditLogs(): Flow<List<MissUTooXDepartmentAuditEntity>>

    @Query("SELECT * FROM missutoox_department_audit WHERE divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' ORDER BY createdAt DESC LIMIT 100")
    suspend fun getRecentAuditLogs(): List<MissUTooXDepartmentAuditEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudit(log: MissUTooXDepartmentAuditEntity)

    @Query("SELECT * FROM missutoox_takedown_reports WHERE divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' ORDER BY createdAt DESC")
    fun observeTakedownReports(): Flow<List<MissUTooXTakedownReportEntity>>

    @Query("SELECT * FROM missutoox_takedown_reports WHERE divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' ORDER BY createdAt DESC")
    suspend fun getAllTakedownReports(): List<MissUTooXTakedownReportEntity>

    @Query("SELECT * FROM missutoox_takedown_reports WHERE reportId = :reportId AND divisionBoundaryId = 'MISS_U_TOO_X_18PLUS_DIVISION' LIMIT 1")
    suspend fun getTakedownReportById(reportId: String): MissUTooXTakedownReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTakedownReport(report: MissUTooXTakedownReportEntity)
}
