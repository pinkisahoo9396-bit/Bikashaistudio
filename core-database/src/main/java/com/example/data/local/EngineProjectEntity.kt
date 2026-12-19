package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local Room Entity representing the persistence state for an individual Supreme Cinema Engine (01 to 20).
 * Stores prompts, parameters, execution logs, and sync tracking for offline-first resilience.
 */
@Entity(
    tableName = "engine_project_states",
    primaryKeys = ["projectId", "engineNumber"]
)
data class EngineProjectStateEntity(
    val projectId: String,
    val engineNumber: Int,
    val engineTitle: String,
    val status: String = "Idle",
    val inputPrompt: String = "",
    val outputLog: String = "",
    val parametersJson: String = "{}",
    val progress: Float = 0.0f,
    val executionCount: Int = 0,
    val lastUpdatedTimestamp: Long = System.currentTimeMillis(),
    val isSyncedToFirestore: Boolean = false
)

/**
 * Local Room Entity representing a full movie project definition.
 */
@Entity(
    tableName = "movie_projects"
)
data class MovieProjectEntity(
    @PrimaryKey val projectId: String,
    val title: String,
    val genre: String,
    val language: String,
    val durationMinutes: Int,
    val visualStyle: String,
    val videoQuality: String,
    val status: String,
    val scenesCount: Int,
    val completionPercent: Int,
    val lastEdited: String,
    val synopsis: String,
    val director: String = "Bikash Kumar Naik",
    val lastUpdatedTimestamp: Long = System.currentTimeMillis(),
    val isSyncedToFirestore: Boolean = false
)
