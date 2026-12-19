package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Module17To30Dao {

    @Query("SELECT * FROM ent_production_orders ORDER BY updatedAt DESC")
    fun observeProductionOrders(): Flow<List<Ent17To30ProductionOrderEntity>>

    @Query("SELECT * FROM ent_production_orders ORDER BY updatedAt DESC")
    suspend fun getAllProductionOrders(): List<Ent17To30ProductionOrderEntity>

    @Query("SELECT * FROM ent_production_orders WHERE orderId = :orderId LIMIT 1")
    suspend fun getProductionOrderById(orderId: String): Ent17To30ProductionOrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProductionOrder(order: Ent17To30ProductionOrderEntity)

    @Query("SELECT * FROM ent_promo_campaigns ORDER BY scheduledPublishEpochMs ASC")
    fun observePromoCampaigns(): Flow<List<Ent17To30PromoCampaignEntity>>

    @Query("SELECT * FROM ent_promo_campaigns WHERE productionOrderId = :orderId ORDER BY deliverableCode ASC")
    suspend fun getPromoCampaignsForOrder(orderId: String): List<Ent17To30PromoCampaignEntity>

    @Query("SELECT * FROM ent_promo_campaigns ORDER BY updatedAt DESC")
    suspend fun getAllPromoCampaigns(): List<Ent17To30PromoCampaignEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPromoCampaigns(campaigns: List<Ent17To30PromoCampaignEntity>)

    @Query("SELECT * FROM ent_release_calendar ORDER BY adjustedEpochMs ASC")
    fun observeReleaseCalendar(): Flow<List<Ent17To30ReleaseCalendarEntity>>

    @Query("SELECT * FROM ent_release_calendar ORDER BY adjustedEpochMs ASC")
    suspend fun getAllReleaseCalendar(): List<Ent17To30ReleaseCalendarEntity>

    @Query("SELECT * FROM ent_release_calendar WHERE productionOrderId = :orderId ORDER BY plannedEpochMs ASC")
    suspend fun getReleaseCalendarForOrder(orderId: String): List<Ent17To30ReleaseCalendarEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReleaseCalendarEntries(entries: List<Ent17To30ReleaseCalendarEntity>)

    @Query("SELECT * FROM ent_revenue_intelligence ORDER BY channelCode ASC")
    fun observeRevenueIntelligence(): Flow<List<Ent17To30RevenueIntelligenceEntity>>

    @Query("SELECT * FROM ent_revenue_intelligence ORDER BY channelCode ASC")
    suspend fun getAllRevenueIntelligence(): List<Ent17To30RevenueIntelligenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRevenueChannels(channels: List<Ent17To30RevenueIntelligenceEntity>)

    @Query("SELECT * FROM ent_resource_allocations ORDER BY evaluatedAt DESC")
    fun observeResourceAllocations(): Flow<List<Ent17To30ResourceAllocationEntity>>

    @Query("SELECT * FROM ent_resource_allocations ORDER BY evaluatedAt DESC")
    suspend fun getAllResourceAllocations(): List<Ent17To30ResourceAllocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResourceAllocation(allocation: Ent17To30ResourceAllocationEntity)

    @Query("SELECT * FROM ent_qc14_audits ORDER BY auditedAt DESC")
    fun observeQc14Audits(): Flow<List<Ent17To30Qc14AuditEntity>>

    @Query("SELECT * FROM ent_qc14_audits WHERE productionOrderId = :orderId ORDER BY auditedAt DESC LIMIT 1")
    suspend fun getLatestQc14ForOrder(orderId: String): Ent17To30Qc14AuditEntity?

    @Query("SELECT * FROM ent_qc14_audits ORDER BY auditedAt DESC")
    suspend fun getAllQc14Audits(): List<Ent17To30Qc14AuditEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQc14Audit(audit: Ent17To30Qc14AuditEntity)

    @Query("SELECT * FROM ent_dept22_dispatches ORDER BY departmentNumber ASC")
    fun observeDepartmentDispatches(): Flow<List<Ent17To30DepartmentDispatchEntity>>

    @Query("SELECT * FROM ent_dept22_dispatches WHERE productionOrderId = :orderId ORDER BY departmentNumber ASC")
    suspend fun getDepartmentDispatchesForOrder(orderId: String): List<Ent17To30DepartmentDispatchEntity>

    @Query("SELECT * FROM ent_dept22_dispatches ORDER BY updatedAt DESC LIMIT 100")
    suspend fun getRecentDepartmentDispatches(): List<Ent17To30DepartmentDispatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDepartmentDispatches(dispatches: List<Ent17To30DepartmentDispatchEntity>)
}
