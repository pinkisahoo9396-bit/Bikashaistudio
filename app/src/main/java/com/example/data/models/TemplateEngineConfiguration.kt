package com.example.data.models

import com.example.data.local.EditColorGradeEntity
import com.example.engines.CinematicEngineType
import com.example.sensors.SensorMotionMode
import com.example.sensors.SensorMotionProjectConfig

/**
 * Complete resolved engine configuration bundle mapped from a predefined [ProjectTemplatePreset].
 * Serves as the single source of truth for both the Compose [com.example.ui.components.TemplateGallery]
 * preview UI and Room project initialization across all 20 Supreme Cinema Engines.
 */
data class TemplateEngineConfiguration(
    val preset: ProjectTemplatePreset,
    val engineConfigsByNumber: Map<Int, EngineDefaultConfig>,
    val engineConfigsByType: Map<CinematicEngineType, EngineDefaultConfig>,
    val primaryConfiguredEngines: List<EngineDefaultConfig>,
    val colorGradeConfig: EditColorGradeEntity,
    val sensorMotionConfig: SensorMotionProjectConfig,
    val renderProfileSummary: String
) {
    fun configForEngine(engineNumber: Int): EngineDefaultConfig? = engineConfigsByNumber[engineNumber]

    fun configForEngine(engineType: CinematicEngineType): EngineDefaultConfig? =
        engineConfigsByType[engineType]

    val configuredEngineCount: Int
        get() = engineConfigsByNumber.size
}

/**
 * Deterministic mapper converting every predefined [ProjectTemplatePreset] in
 * [ProjectTemplateCatalog] into its structured [TemplateEngineConfiguration] across
 * all 20 engines, color-grade LUT matrix, and camera sensor motion profile.
 */
object TemplateEngineConfigMapper {

    val presetConfigurations: Map<String, TemplateEngineConfiguration> by lazy {
        ProjectTemplateCatalog.presets.associate { preset ->
            preset.id to mapPresetToEngineConfiguration(preset)
        }
    }

    fun resolveForPresetId(presetId: String): TemplateEngineConfiguration? =
        presetConfigurations[presetId]

    fun resolveEngineConfig(
        preset: ProjectTemplatePreset,
        engineNumber: Int
    ): EngineDefaultConfig =
        mapPresetToEngineConfiguration(preset).engineConfigsByNumber.getValue(engineNumber)

    fun resolveEngineConfig(
        preset: ProjectTemplatePreset,
        engineType: CinematicEngineType
    ): EngineDefaultConfig =
        mapPresetToEngineConfiguration(preset).engineConfigsByType.getValue(engineType)

    fun buildAllTwentyEngineConfigs(
        preset: ProjectTemplatePreset
    ): Map<Int, EngineDefaultConfig> {
        val specializedByNumber = preset.engineDefaults.associateBy { it.engineNumber }
        return SUPREME_20_ENGINES.associate { module ->
            val resolved = specializedByNumber[module.engineNumber] ?: EngineDefaultConfig(
                engineNumber = module.engineNumber,
                engineLabel = module.title,
                defaultPrompt = "${preset.name} preset (${preset.aspectRatio} • ${preset.targetFps}fps) configured for ${module.title}.",
                status = "Idle",
                parameters = mapOf(
                    "genre" to preset.genre,
                    "aspectRatio" to preset.aspectRatio,
                    "targetFps" to preset.targetFps.toString(),
                    "shutterAngleDegrees" to preset.shutterAngleDegrees.toString(),
                    "videoQuality" to preset.videoQuality,
                    "colorGradeLut" to preset.colorGradeLutName,
                    "audioMixProfile" to preset.audioMixProfile
                )
            )
            module.engineNumber to resolved
        }
    }

    fun mapPresetToEngineConfiguration(
        preset: ProjectTemplatePreset,
        projectId: String = "template-preview-${preset.id}"
    ): TemplateEngineConfiguration {
        val byNumber = buildAllTwentyEngineConfigs(preset)
        val byType = CinematicEngineType.entries.associateWith { type ->
            byNumber[type.engineNumber] ?: EngineDefaultConfig(
                engineNumber = type.engineNumber,
                engineLabel = type.title,
                defaultPrompt = "${preset.name} preset configured for ${type.title}.",
                status = "Idle",
                parameters = mapOf(
                    "genre" to preset.genre,
                    "aspectRatio" to preset.aspectRatio,
                    "targetFps" to preset.targetFps.toString()
                )
            )
        }
        val colorGrade = EditColorGradeEntity(
            gradeId = "grade-$projectId-s0",
            projectId = projectId,
            sceneNumber = 0,
            presetCode = preset.colorGradePresetCode,
            exposure = preset.exposure,
            contrast = preset.contrast,
            saturation = preset.saturation,
            temperature = preset.temperature,
            whiteBalanceKelvin = preset.whiteBalanceKelvin,
            lutName = preset.colorGradeLutName
        )
        val sensorMotion = SensorMotionProjectConfig(
            sceneNumber = 1,
            mode = SensorMotionMode.HANDHELD_SIMULATION,
            preset = preset.motionPreset,
            intensity = preset.motionPreset.defaultIntensity,
            frequencyHz = preset.motionPreset.defaultFrequencyHz,
            stabilizationDamping = preset.motionPreset.defaultDamping,
            dutchRollBiasDeg = preset.motionPreset.defaultDutchBiasDeg,
            lockHorizon = true,
            targetFps = preset.targetFps
        )
        val summary = "${preset.aspectRatio} • ${preset.targetFps}fps / ${preset.shutterAngleDegrees}° • ${preset.videoQuality}"
        return TemplateEngineConfiguration(
            preset = preset,
            engineConfigsByNumber = byNumber,
            engineConfigsByType = byType,
            primaryConfiguredEngines = preset.engineDefaults,
            colorGradeConfig = colorGrade,
            sensorMotionConfig = sensorMotion,
            renderProfileSummary = summary
        )
    }
}
