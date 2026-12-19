package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface Module31To42Dao {
    // Module 31 — Self-Development Task Backlog
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: M31SelfDevTaskEntity)

    @Query("SELECT * FROM m31_self_dev_tasks WHERE dedupKey = :dedupKey LIMIT 1")
    suspend fun getTaskByDedupKey(dedupKey: String): M31SelfDevTaskEntity?

    @Query("SELECT * FROM m31_self_dev_tasks ORDER BY priorityScore DESC, updatedAt DESC")
    suspend fun getAllTasks(): List<M31SelfDevTaskEntity>

    @Query("SELECT * FROM m31_self_dev_tasks WHERE ownerActionRequired = 1 ORDER BY priorityScore DESC")
    suspend fun getOwnerActionTasks(): List<M31SelfDevTaskEntity>

    // Module 32 — Autonomous Problem Solving Runs
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProblemRun(run: M32ProblemSolvingRunEntity)

    @Query("SELECT * FROM m32_problem_solving_runs ORDER BY completedAt DESC LIMIT :limit")
    suspend fun getRecentProblemRuns(limit: Int = 30): List<M32ProblemSolvingRunEntity>

    // Module 33 — Continuous Improvement Records
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertImprovementRecord(record: M33ImprovementRecordEntity)

    @Query("SELECT * FROM m33_improvement_records ORDER BY recordedAt DESC LIMIT :limit")
    suspend fun getRecentImprovements(limit: Int = 40): List<M33ImprovementRecordEntity>

    // Module 34 — Technology Discovery & Compatibility Matrix
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTechDiscovery(discovery: M34TechDiscoveryEntity)

    @Query("SELECT * FROM m34_tech_discoveries ORDER BY compatibilityScore DESC, evaluatedAt DESC")
    suspend fun getAllTechDiscoveries(): List<M34TechDiscoveryEntity>

    // Module 35 — Resource & Quota Telemetry
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResourceSnapshot(snapshot: M35ResourceSnapshotEntity)

    @Query("SELECT * FROM m35_resource_snapshots ORDER BY capturedAt DESC LIMIT 1")
    suspend fun getLatestResourceSnapshot(): M35ResourceSnapshotEntity?

    // Module 36 — 13 Software Engineering Agents
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSweAgent(agent: M36SoftwareEngAgentEntity)

    @Query("SELECT * FROM m36_software_eng_agents ORDER BY agentNumber ASC")
    suspend fun getAllSweAgents(): List<M36SoftwareEngAgentEntity>

    @Query("SELECT * FROM m36_software_eng_agents WHERE lockedScopeModule = :moduleScope LIMIT 1")
    suspend fun getAgentHoldingModuleLock(moduleScope: String): M36SoftwareEngAgentEntity?

    // Module 41 — Continuous Improvement Cycle History
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCycleRun(cycle: M41ContinuousCycleRunEntity)

    @Query("SELECT * FROM m41_continuous_cycles ORDER BY cycleNumber DESC LIMIT :limit")
    suspend fun getRecentCycleRuns(limit: Int = 20): List<M41ContinuousCycleRunEntity>

    @Query("SELECT COALESCE(MAX(cycleNumber), 0) FROM m41_continuous_cycles")
    suspend fun getMaxCycleNumber(): Int
}
