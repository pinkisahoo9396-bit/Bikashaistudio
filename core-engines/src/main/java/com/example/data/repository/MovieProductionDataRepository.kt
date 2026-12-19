package com.example.data.repository

import com.example.ai.SuggestedColorGradePreset
import com.example.data.local.EditColorGradeEntity
import com.example.data.local.MovieProductionDataCodec
import com.example.data.local.MovieProductionDataDao
import com.example.data.local.MovieProductionDataEntity
import com.example.sensors.SensorMotionConfigCodec
import com.example.sensors.SensorMotionProjectConfig
import kotlinx.coroutines.flow.Flow

/**
 * Repository abstracting Room [MovieProductionDataDao] access for ViewModels.
 * Ensures per-project updates to script content, sensor motion configuration, or
 * color grade presets atomically preserve the other stored domains.
 */
class MovieProductionDataRepository(
    private val dao: MovieProductionDataDao
) {
    val allProductionData: Flow<List<MovieProductionDataEntity>> = dao.observeAllProductionData()

    fun observeProjectProductionData(projectId: String): Flow<MovieProductionDataEntity?> =
        dao.observeByProjectId(projectId)

    suspend fun getProjectProductionData(projectId: String): MovieProductionDataEntity? =
        dao.getByProjectId(projectId)

    suspend fun saveProductionData(data: MovieProductionDataEntity) {
        dao.upsert(data.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun saveScriptContent(
        projectId: String,
        projectTitle: String,
        scriptTitle: String,
        scriptContent: String,
        breakdownJson: String? = null
    ): MovieProductionDataEntity {
        val now = System.currentTimeMillis()
        val wordCount = MovieProductionDataCodec.countWords(scriptContent)
        val existing = dao.getByProjectId(projectId)
        val updated = (existing ?: MovieProductionDataEntity(projectId = projectId)).copy(
            projectTitle = projectTitle.ifBlank { existing?.projectTitle.orEmpty() },
            scriptTitle = scriptTitle.ifBlank { existing?.scriptTitle.orEmpty() },
            scriptContent = scriptContent,
            scriptBreakdownJson = breakdownJson ?: existing?.scriptBreakdownJson.orEmpty(),
            scriptWordCount = wordCount,
            updatedAt = now
        )
        dao.upsert(updated)
        return updated
    }

    suspend fun saveSensorMotionConfig(
        projectId: String,
        projectTitle: String,
        config: SensorMotionProjectConfig
    ): MovieProductionDataEntity {
        val now = System.currentTimeMillis()
        val directive = SensorMotionConfigCodec.compileCameraDirective(config)
        val finalized = config.copy(
            cameraDirectiveSummary = directive,
            savedAtEpochMs = now
        )
        val configJson = MovieProductionDataCodec.encodeSensorMotion(finalized)
        val existing = dao.getByProjectId(projectId)
        val updated = (existing ?: MovieProductionDataEntity(projectId = projectId)).copy(
            projectTitle = projectTitle.ifBlank { existing?.projectTitle.orEmpty() },
            sensorMotionConfigJson = configJson,
            sensorMotionDirective = directive,
            sensorMotionMode = finalized.mode.name,
            updatedAt = now
        )
        dao.upsert(updated)
        return updated
    }

    suspend fun saveColorGradeData(
        projectId: String,
        projectTitle: String,
        activeGrade: EditColorGradeEntity,
        activePresetName: String = activeGrade.lutName,
        activeGenre: String = activeGrade.presetCode,
        presets: List<SuggestedColorGradePreset>? = null
    ): MovieProductionDataEntity {
        val now = System.currentTimeMillis()
        val existing = dao.getByProjectId(projectId)
        val encodedGrade = MovieProductionDataCodec.encodeColorGrade(activeGrade.copy(projectId = projectId))
        val encodedPresets = presets?.let { MovieProductionDataCodec.encodeColorGradePresets(it) }
            ?: existing?.savedColorGradePresetsJson
            ?: "[]"
        val updated = (existing ?: MovieProductionDataEntity(projectId = projectId)).copy(
            projectTitle = projectTitle.ifBlank { existing?.projectTitle.orEmpty() },
            activeColorGradePresetName = activePresetName.ifBlank { activeGrade.lutName },
            activeColorGradeGenre = activeGenre.ifBlank { activeGrade.presetCode },
            activeColorGradeJson = encodedGrade,
            savedColorGradePresetsJson = encodedPresets,
            updatedAt = now
        )
        dao.upsert(updated)
        return updated
    }

    suspend fun deleteProjectProductionData(projectId: String) {
        dao.deleteByProjectId(projectId)
    }
}
