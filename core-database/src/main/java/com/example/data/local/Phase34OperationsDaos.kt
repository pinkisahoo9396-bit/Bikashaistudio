package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SocialOAuthIntegrationDao {
    @Query("SELECT * FROM phase34_social_integrations ORDER BY displayName ASC")
    fun observeAll(): Flow<List<SocialOAuthIntegrationEntity>>

    @Query("SELECT * FROM phase34_social_integrations ORDER BY displayName ASC")
    suspend fun getAll(): List<SocialOAuthIntegrationEntity>

    @Query("SELECT * FROM phase34_social_integrations WHERE platformId = :platformId LIMIT 1")
    suspend fun getById(platformId: String): SocialOAuthIntegrationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SocialOAuthIntegrationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SocialOAuthIntegrationEntity>)
}

@Dao
interface PaymentGatewayIntegrationDao {
    @Query("SELECT * FROM phase34_payment_gateways ORDER BY displayName ASC")
    fun observeAll(): Flow<List<PaymentGatewayIntegrationEntity>>

    @Query("SELECT * FROM phase34_payment_gateways ORDER BY displayName ASC")
    suspend fun getAll(): List<PaymentGatewayIntegrationEntity>

    @Query("SELECT * FROM phase34_payment_gateways WHERE gatewayId = :gatewayId LIMIT 1")
    suspend fun getById(gatewayId: String): PaymentGatewayIntegrationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PaymentGatewayIntegrationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<PaymentGatewayIntegrationEntity>)
}

@Dao
interface DepartmentExecutionRunDao {
    @Query("SELECT * FROM phase34_execution_runs ORDER BY updatedAt DESC LIMIT 120")
    fun observeRecent(): Flow<List<DepartmentExecutionRunEntity>>

    @Query("SELECT * FROM phase34_execution_runs ORDER BY updatedAt DESC")
    suspend fun getAll(): List<DepartmentExecutionRunEntity>

    @Query("SELECT * FROM phase34_execution_runs WHERE runId = :runId LIMIT 1")
    suspend fun getById(runId: String): DepartmentExecutionRunEntity?

    @Query("SELECT * FROM phase34_execution_runs WHERE departmentId = :departmentId ORDER BY updatedAt DESC")
    suspend fun getByDepartment(departmentId: String): List<DepartmentExecutionRunEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DepartmentExecutionRunEntity)
}

@Dao
interface BikashVisionModelRecordDao {
    @Query("SELECT * FROM phase34_vision_model_records ORDER BY category ASC, title ASC")
    fun observeAll(): Flow<List<BikashVisionModelRecordEntity>>

    @Query("SELECT * FROM phase34_vision_model_records ORDER BY category ASC, title ASC")
    suspend fun getAll(): List<BikashVisionModelRecordEntity>

    @Query("SELECT * FROM phase34_vision_model_records WHERE recordId = :recordId LIMIT 1")
    suspend fun getById(recordId: String): BikashVisionModelRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BikashVisionModelRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<BikashVisionModelRecordEntity>)
}
