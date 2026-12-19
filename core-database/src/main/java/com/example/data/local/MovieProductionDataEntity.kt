package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ai.SuggestedColorGradePreset
import com.example.sensors.SensorMotionConfigCodec
import com.example.sensors.SensorMotionProjectConfig
import org.json.JSONArray
import org.json.JSONObject

/**
 * Unified Room database entity persisting core movie production data per project:
 * - Film script title, script content, word count, and Gemini breakdown JSON
 * - Sensor Motion Engine camera configuration, mode, and compiled directive
 * - Active color grade parameters and saved Gemini / genre color grade presets
 */
@Entity(tableName = "movie_production_data")
data class MovieProductionDataEntity(
    @PrimaryKey val projectId: String,
    val projectTitle: String = "",
    val scriptTitle: String = "",
    val scriptContent: String = "",
    val scriptBreakdownJson: String = "",
    val scriptWordCount: Int = 0,
    val sensorMotionConfigJson: String = "{}",
    val sensorMotionDirective: String = "",
    val sensorMotionMode: String = "HANDHELD_SIMULATION",
    val activeColorGradePresetName: String = "Neutral Monitor",
    val activeColorGradeGenre: String = "Natural Realism",
    val activeColorGradeJson: String = "{}",
    val savedColorGradePresetsJson: String = "[]",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Structured JSON codec helpers for converting rich domain models (sensor motion config,
 * active color grade, and genre color grade presets) to/from [MovieProductionDataEntity] columns.
 */
object MovieProductionDataCodec {

    fun countWords(scriptContent: String): Int {
        val trimmed = scriptContent.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
    }

    fun encodeSensorMotion(config: SensorMotionProjectConfig): String =
        SensorMotionConfigCodec.toJson(config)

    fun decodeSensorMotion(json: String): SensorMotionProjectConfig? =
        if (json.isBlank() || json == "{}") null else SensorMotionConfigCodec.fromJson(json)

    fun encodeColorGrade(grade: EditColorGradeEntity): String = JSONObject().apply {
        put("gradeId", grade.gradeId)
        put("projectId", grade.projectId)
        put("sceneNumber", grade.sceneNumber)
        put("presetCode", grade.presetCode)
        put("exposure", grade.exposure.toDouble())
        put("contrast", grade.contrast.toDouble())
        put("highlights", grade.highlights.toDouble())
        put("shadows", grade.shadows.toDouble())
        put("saturation", grade.saturation.toDouble())
        put("temperature", grade.temperature.toDouble())
        put("tint", grade.tint.toDouble())
        put("whiteBalanceKelvin", grade.whiteBalanceKelvin)
        put("lutName", grade.lutName)
        put("lutUri", grade.lutUri)
        put("lutEngineStatus", grade.lutEngineStatus)
        put("isApproved", grade.isApproved)
        put("updatedAt", grade.updatedAt)
    }.toString()

    fun decodeColorGrade(json: String, fallbackProjectId: String): EditColorGradeEntity? {
        if (json.isBlank() || json == "{}") return null
        return runCatching {
            val obj = JSONObject(json)
            EditColorGradeEntity(
                gradeId = obj.optString("gradeId").ifBlank { "grade-$fallbackProjectId-s0" },
                projectId = obj.optString("projectId").ifBlank { fallbackProjectId },
                sceneNumber = obj.optInt("sceneNumber", 0),
                presetCode = obj.optString("presetCode").ifBlank { "AI_CUSTOM" },
                exposure = obj.optDouble("exposure", 0.0).toFloat().coerceIn(-2.0f, 2.0f),
                contrast = obj.optDouble("contrast", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                highlights = obj.optDouble("highlights", 1.0).toFloat().coerceIn(0.5f, 1.5f),
                shadows = obj.optDouble("shadows", 1.0).toFloat().coerceIn(0.5f, 1.5f),
                saturation = obj.optDouble("saturation", 1.0).toFloat().coerceIn(0.0f, 2.0f),
                temperature = obj.optDouble("temperature", 0.0).toFloat().coerceIn(-1.0f, 1.0f),
                tint = obj.optDouble("tint", 0.0).toFloat().coerceIn(-1.0f, 1.0f),
                whiteBalanceKelvin = obj.optInt("whiteBalanceKelvin", 6500).coerceIn(2500, 9500),
                lutName = obj.optString("lutName").ifBlank { "Neutral Monitor" },
                lutUri = obj.optString("lutUri"),
                lutEngineStatus = obj.optString("lutEngineStatus").ifBlank { "ON_DEVICE_COLOR_MATRIX_ONLY" },
                isApproved = obj.optBoolean("isApproved", false),
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
            )
        }.getOrNull()
    }

    fun encodeColorGradePresets(presets: List<SuggestedColorGradePreset>): String {
        val arr = JSONArray()
        presets.forEach { preset ->
            val paletteArr = JSONArray()
            preset.colorPaletteHex.forEach { paletteArr.put(it) }
            arr.put(
                JSONObject().apply {
                    put("presetId", preset.presetId)
                    put("presetName", preset.presetName)
                    put("filmGenre", preset.filmGenre)
                    put("cinematicInspiration", preset.cinematicInspiration)
                    put("lightingDirection", preset.lightingDirection)
                    put("lookRationale", preset.lookRationale)
                    put("colorPaletteHex", paletteArr)
                    put("exposure", preset.exposure.toDouble())
                    put("contrast", preset.contrast.toDouble())
                    put("highlights", preset.highlights.toDouble())
                    put("shadows", preset.shadows.toDouble())
                    put("saturation", preset.saturation.toDouble())
                    put("temperature", preset.temperature.toDouble())
                    put("tint", preset.tint.toDouble())
                    put("whiteBalanceKelvin", preset.whiteBalanceKelvin)
                }
            )
        }
        return arr.toString()
    }

    fun decodeColorGradePresets(json: String): List<SuggestedColorGradePreset> {
        if (json.isBlank() || json == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val swatches = buildList {
                        val pArr = obj.optJSONArray("colorPaletteHex")
                        if (pArr != null) {
                            for (k in 0 until pArr.length()) {
                                val hex = pArr.optString(k).trim()
                                if (hex.isNotEmpty()) add(hex)
                            }
                        }
                    }
                    add(
                        SuggestedColorGradePreset(
                            presetId = obj.optString("presetId").ifBlank { "preset_${i + 1}" },
                            presetName = obj.optString("presetName").ifBlank { "Preset ${i + 1}" },
                            filmGenre = obj.optString("filmGenre").ifBlank { "Cinema" },
                            cinematicInspiration = obj.optString("cinematicInspiration"),
                            lightingDirection = obj.optString("lightingDirection"),
                            lookRationale = obj.optString("lookRationale"),
                            colorPaletteHex = swatches,
                            exposure = obj.optDouble("exposure", 0.0).toFloat().coerceIn(-2.0f, 2.0f),
                            contrast = obj.optDouble("contrast", 1.1).toFloat().coerceIn(0.5f, 2.0f),
                            highlights = obj.optDouble("highlights", 1.0).toFloat().coerceIn(0.5f, 1.5f),
                            shadows = obj.optDouble("shadows", 1.0).toFloat().coerceIn(0.5f, 1.5f),
                            saturation = obj.optDouble("saturation", 1.0).toFloat().coerceIn(0.0f, 2.0f),
                            temperature = obj.optDouble("temperature", 0.0).toFloat().coerceIn(-1.0f, 1.0f),
                            tint = obj.optDouble("tint", 0.0).toFloat().coerceIn(-1.0f, 1.0f),
                            whiteBalanceKelvin = obj.optInt("whiteBalanceKelvin", 6500).coerceIn(2500, 9500)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
