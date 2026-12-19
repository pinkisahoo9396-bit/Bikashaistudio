package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// ==================== PHASE 35 MAYAVI CINEMA DAOs ====================

@Dao
interface MayaviCinemaAgentDao {
    @Query("SELECT * FROM phase35_cinema_agents ORDER BY divisionCode ASC, agentId ASC")
    fun observeAll(): Flow<List<MayaviCinemaAgentEntity>>

    @Query("SELECT * FROM phase35_cinema_agents ORDER BY divisionCode ASC, agentId ASC")
    suspend fun getAll(): List<MayaviCinemaAgentEntity>

    @Query("SELECT * FROM phase35_cinema_agents WHERE agentId = :agentId")
    suspend fun getById(agentId: String): MayaviCinemaAgentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(agent: MayaviCinemaAgentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(agents: List<MayaviCinemaAgentEntity>)
}

@Dao
interface MayaviProductionSessionDao {
    @Query("SELECT * FROM phase35_production_sessions ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MayaviProductionSessionEntity>>

    @Query("SELECT * FROM phase35_production_sessions ORDER BY updatedAt DESC")
    suspend fun getAll(): List<MayaviProductionSessionEntity>

    @Query("SELECT * FROM phase35_production_sessions WHERE sessionId = :sessionId")
    suspend fun getById(sessionId: String): MayaviProductionSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: MayaviProductionSessionEntity)
}

@Dao
interface MayaviAgentStageRunDao {
    @Query("SELECT * FROM phase35_stage_runs WHERE sessionId = :sessionId ORDER BY stageIndex ASC")
    fun observeBySession(sessionId: String): Flow<List<MayaviAgentStageRunEntity>>

    @Query("SELECT * FROM phase35_stage_runs ORDER BY updatedAt DESC LIMIT 100")
    fun observeRecent(): Flow<List<MayaviAgentStageRunEntity>>

    @Query("SELECT * FROM phase35_stage_runs WHERE sessionId = :sessionId ORDER BY stageIndex ASC")
    suspend fun getBySession(sessionId: String): List<MayaviAgentStageRunEntity>

    @Query("SELECT * FROM phase35_stage_runs WHERE stageRunId = :stageRunId")
    suspend fun getById(stageRunId: String): MayaviAgentStageRunEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stageRun: MayaviAgentStageRunEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(stageRuns: List<MayaviAgentStageRunEntity>)
}

@Dao
interface MayaviVideoSoftwareModuleDao {
    @Query("SELECT * FROM phase35_video_software_modules ORDER BY category ASC, moduleCode ASC")
    fun observeAll(): Flow<List<MayaviVideoSoftwareModuleEntity>>

    @Query("SELECT * FROM phase35_video_software_modules ORDER BY category ASC, moduleCode ASC")
    suspend fun getAll(): List<MayaviVideoSoftwareModuleEntity>

    @Query("SELECT * FROM phase35_video_software_modules WHERE moduleId = :moduleId")
    suspend fun getById(moduleId: String): MayaviVideoSoftwareModuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(module: MayaviVideoSoftwareModuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(modules: List<MayaviVideoSoftwareModuleEntity>)
}

// ==================== PHASE 36 SELF-EVOLVING INTELLIGENCE DAOs ====================

@Dao
interface SelfEvolvingAuditReportDao {
    @Query("SELECT * FROM phase36_audit_reports ORDER BY createdAt DESC LIMIT 30")
    fun observeRecent(): Flow<List<SelfEvolvingAuditReportEntity>>

    @Query("SELECT * FROM phase36_audit_reports ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatest(): SelfEvolvingAuditReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: SelfEvolvingAuditReportEntity)
}

@Dao
interface SelfEvolvingFeatureProposalDao {
    @Query("SELECT * FROM phase36_feature_proposals ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<SelfEvolvingFeatureProposalEntity>>

    @Query("SELECT * FROM phase36_feature_proposals ORDER BY updatedAt DESC")
    suspend fun getAll(): List<SelfEvolvingFeatureProposalEntity>

    @Query("SELECT * FROM phase36_feature_proposals WHERE featureId = :featureId")
    suspend fun getById(featureId: String): SelfEvolvingFeatureProposalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(proposal: SelfEvolvingFeatureProposalEntity)
}

@Dao
interface SelfEvolvingTechRadarDao {
    @Query("SELECT * FROM phase36_tech_radar ORDER BY qualityScore DESC, domainCode ASC")
    fun observeAll(): Flow<List<SelfEvolvingTechRadarEntity>>

    @Query("SELECT * FROM phase36_tech_radar ORDER BY qualityScore DESC, domainCode ASC")
    suspend fun getAll(): List<SelfEvolvingTechRadarEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SelfEvolvingTechRadarEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SelfEvolvingTechRadarEntity>)
}

@Dao
interface SelfEvolvingOptimizationRepairDao {
    @Query("SELECT * FROM phase36_optimization_repairs ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<SelfEvolvingOptimizationRepairEntity>>

    @Query("SELECT * FROM phase36_optimization_repairs ORDER BY updatedAt DESC")
    suspend fun getAll(): List<SelfEvolvingOptimizationRepairEntity>

    @Query("SELECT * FROM phase36_optimization_repairs WHERE recordId = :recordId")
    suspend fun getById(recordId: String): SelfEvolvingOptimizationRepairEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: SelfEvolvingOptimizationRepairEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<SelfEvolvingOptimizationRepairEntity>)
}
