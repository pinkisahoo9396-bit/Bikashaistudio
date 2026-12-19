package com.example.ai

import com.example.data.local.EditColorGradeEntity

data class SuggestedColorGradePreset(
    val presetId: String,
    val presetName: String,
    val filmGenre: String,
    val cinematicInspiration: String,
    val lightingDirection: String,
    val lookRationale: String,
    val colorPaletteHex: List<String>,
    val exposure: Float,
    val contrast: Float,
    val highlights: Float,
    val shadows: Float,
    val saturation: Float,
    val temperature: Float,
    val tint: Float,
    val whiteBalanceKelvin: Int
) {
    /**
     * Converts this Gemini-suggested grading preset directly into an [EditColorGradeEntity]
     * compatible with the on-device ColorMatrix preview and MediaCodec MP4 render pipeline.
     */
    fun toEditColorGradeEntity(
        projectId: String,
        sceneNumber: Int = 0
    ): EditColorGradeEntity {
        val code = filmGenre
            .uppercase()
            .replace(Regex("[^A-Z0-9]+"), "_")
            .trim('_')
            .ifBlank { "GEMINI_CUSTOM" }
            .take(32)
        return EditColorGradeEntity(
            gradeId = "grade-$projectId-s$sceneNumber",
            projectId = projectId,
            sceneNumber = sceneNumber,
            presetCode = "AI_$code",
            exposure = exposure.coerceIn(-2.0f, 2.0f),
            contrast = contrast.coerceIn(0.5f, 2.0f),
            highlights = highlights.coerceIn(0.5f, 1.5f),
            shadows = shadows.coerceIn(0.5f, 1.5f),
            saturation = saturation.coerceIn(0.0f, 2.0f),
            temperature = temperature.coerceIn(-1.0f, 1.0f),
            tint = tint.coerceIn(-1.0f, 1.0f),
            whiteBalanceKelvin = whiteBalanceKelvin.coerceIn(2500, 9500),
            lutName = "Gemini AI: $presetName ($filmGenre)",
            lutEngineStatus = "ON_DEVICE_COLOR_MATRIX_ONLY",
            updatedAt = System.currentTimeMillis()
        )
    }
}
