package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Tier31CompanyMemoryDao {
    @Query("SELECT * FROM tier31_company_memory ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Tier31CompanyMemoryEntity>>

    @Query("SELECT * FROM tier31_company_memory WHERE projectId = :projectId ORDER BY updatedAt DESC")
    suspend fun getForProject(projectId: String): List<Tier31CompanyMemoryEntity>

    @Query("SELECT * FROM tier31_company_memory WHERE projectId = :projectId AND memoryCategory = :category AND memoryKey = :key LIMIT 1")
    suspend fun getByCompositeKey(projectId: String, category: String, key: String): Tier31CompanyMemoryEntity?

    @Query("SELECT * FROM tier31_company_memory ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Tier31CompanyMemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: Tier31CompanyMemoryEntity)
}

@Dao
interface Tier31OrchestratedTaskDao {
    @Query("SELECT * FROM tier31_orchestrated_tasks ORDER BY priority ASC, createdAt ASC")
    fun observeAll(): Flow<List<Tier31OrchestratedTaskEntity>>

    @Query("SELECT * FROM tier31_orchestrated_tasks ORDER BY priority ASC, createdAt ASC")
    suspend fun getAll(): List<Tier31OrchestratedTaskEntity>

    @Query("SELECT * FROM tier31_orchestrated_tasks WHERE projectId = :projectId ORDER BY priority ASC, createdAt ASC")
    suspend fun getForProject(projectId: String): List<Tier31OrchestratedTaskEntity>

    @Query("SELECT * FROM tier31_orchestrated_tasks WHERE taskId = :taskId LIMIT 1")
    suspend fun getById(taskId: String): Tier31OrchestratedTaskEntity?

    @Query("SELECT * FROM tier31_orchestrated_tasks WHERE projectId = :projectId AND dedupKey = :dedupKey LIMIT 1")
    suspend fun getByDedupKey(projectId: String, dedupKey: String): Tier31OrchestratedTaskEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreDuplicate(task: Tier31OrchestratedTaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: Tier31OrchestratedTaskEntity)
}

@Dao
interface Tier31DepartmentMessageDao {
    @Query("SELECT * FROM tier31_department_messages ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Tier31DepartmentMessageEntity>>

    @Query("SELECT * FROM tier31_department_messages WHERE projectId = :projectId ORDER BY createdAt ASC")
    suspend fun getForProject(projectId: String): List<Tier31DepartmentMessageEntity>

    @Query("SELECT * FROM tier31_department_messages ORDER BY createdAt DESC LIMIT 100")
    suspend fun getRecent(): List<Tier31DepartmentMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: Tier31DepartmentMessageEntity)

    @Query("UPDATE tier31_department_messages SET acknowledged = 1 WHERE messageId = :messageId")
    suspend fun markAcknowledged(messageId: String)
}

@Dao
interface Tier31KnowledgeGraphDao {
    @Query("SELECT * FROM tier31_knowledge_graph_nodes WHERE projectId = :projectId ORDER BY createdAt ASC")
    suspend fun getNodesForProject(projectId: String): List<Tier31KnowledgeGraphNodeEntity>

    @Query("SELECT * FROM tier31_knowledge_graph_nodes ORDER BY updatedAt DESC")
    suspend fun getAllNodes(): List<Tier31KnowledgeGraphNodeEntity>

    @Query("SELECT * FROM tier31_knowledge_graph_nodes WHERE nodeId = :nodeId LIMIT 1")
    suspend fun getNodeById(nodeId: String): Tier31KnowledgeGraphNodeEntity?

    @Query("SELECT * FROM tier31_knowledge_graph_nodes WHERE projectId = :projectId AND nodeType = :nodeType AND refId = :refId LIMIT 1")
    suspend fun getNodeByRef(projectId: String, nodeType: String, refId: String): Tier31KnowledgeGraphNodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNode(node: Tier31KnowledgeGraphNodeEntity)

    @Query("DELETE FROM tier31_knowledge_graph_nodes WHERE nodeId = :nodeId")
    suspend fun deleteNodeById(nodeId: String)

    @Query("SELECT * FROM tier31_knowledge_graph_edges WHERE projectId = :projectId ORDER BY createdAt ASC")
    suspend fun getEdgesForProject(projectId: String): List<Tier31KnowledgeGraphEdgeEntity>

    @Query("SELECT * FROM tier31_knowledge_graph_edges WHERE fromNodeId = :nodeId OR toNodeId = :nodeId")
    suspend fun getEdgesTouchingNode(nodeId: String): List<Tier31KnowledgeGraphEdgeEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEdgeIgnoreDuplicate(edge: Tier31KnowledgeGraphEdgeEntity): Long
}

@Dao
interface Tier31ErrorRecoveryDao {
    @Query("SELECT * FROM tier31_error_recovery_history ORDER BY createdAt DESC LIMIT 100")
    fun observeRecent(): Flow<List<Tier31ErrorRecoveryEntity>>

    @Query("SELECT * FROM tier31_error_recovery_history WHERE taskId = :taskId ORDER BY createdAt ASC")
    suspend fun getForTask(taskId: String): List<Tier31ErrorRecoveryEntity>

    @Query("SELECT * FROM tier31_error_recovery_history ORDER BY createdAt DESC LIMIT 100")
    suspend fun getRecent(): List<Tier31ErrorRecoveryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: Tier31ErrorRecoveryEntity)
}
