package com.example.editor

import kotlin.math.roundToInt

/**
 * Curated categories organizing cinematic Look-Up Tables (LUTs) inside the Color Grading tab.
 */
enum class LutCategory(val label: String) {
    ALL("All"),
    HOLLYWOOD("Hollywood"),
    FILM_STOCK("Film Stock"),
    MOOD_NOIR("Mood & Noir"),
    VIBRANT_NEON("Vibrant & Neon")
}

/**
 * Descriptor for a cinematic Look-Up Table (LUT) combining 3-stop tonal colors
 * (Shadows / Midtones / Highlights) with real 4x5 ColorMatrix grading parameters.
 */
data class CinematicLutPreset(
    val id: String,
    val name: String,
    val shortCode: String,
    val category: LutCategory,
    val description: String,
    val lutFileTag: String,
    val shadowHex: Long,
    val midtoneHex: Long,
    val highlightHex: Long,
    val accentHex: Long,
    val contrast: Float,
    val saturation: Float,
    val temperature: Float,
    val tint: Float,
    val vignette: Float,
    val legacyPreset: ColorGradingPreset,
    val legacyAliases: List<String> = emptyList()
)

/**
 * Per-clip color grading state combining a selected LUT with fine-tune controls.
 */
data class ClipColorGradeConfig(
    val lutId: String = CinematicLutLibrary.ID_REC709_NATURAL,
    val intensity: Float = 1.0f,
    val contrastDelta: Float = 0f,
    val saturationDelta: Float = 0f,
    val warmthDelta: Float = 0f
) {
    val preset: CinematicLutPreset
        get() = CinematicLutLibrary.byIdOrFilterName(lutId)
}

/**
 * Curated library of 12 professional cinematic LUTs (Look-Up Tables) with real
 * 4x5 ColorMatrix calculation and legacy preset mapping.
 */
object CinematicLutLibrary {

    const val ID_REC709_NATURAL = "rec709_natural"
    const val ID_HOLLYWOOD_TEAL_ORANGE = "hollywood_teal_orange"
    const val ID_KODAK_2383 = "kodak_2383_print"
    const val ID_ARRI_LOGC_CINEMA = "arri_logc_cinema"
    const val ID_BOLLYWOOD_GOLDEN = "bollywood_golden_epic"
    const val ID_DUNE_DESERT_AMBER = "dune_desert_amber"
    const val ID_FUJI_ETERNA = "fuji_eterna_250d"
    const val ID_EASTMAN_NOIR = "eastman_double_x_noir"
    const val ID_NORDIC_THRILLER = "nordic_thriller_slate"
    const val ID_MOONLIGHT_INDIGO = "moonlight_indigo"
    const val ID_BLADE_CYBERPUNK = "blade_runner_neon"
    const val ID_EMERALD_SCIFI = "emerald_anamorphic_scifi"

    val presets: List<CinematicLutPreset> = listOf(
        CinematicLutPreset(
            id = ID_REC709_NATURAL,
            name = "Rec.709 Natural Raw",
            shortCode = "REC.709",
            category = LutCategory.HOLLYWOOD,
            description = "Clean studio reference neutral gamma with balanced skin fidelity.",
            lutFileTag = "Rec709_Studio_Neutral.cube",
            shadowHex = 0xFF0F172A,
            midtoneHex = 0xFF2563EB,
            highlightHex = 0xFFE2E8F0,
            accentHex = 0xFF94A3B8,
            contrast = 1.0f,
            saturation = 1.0f,
            temperature = 0.0f,
            tint = 0.0f,
            vignette = 0.08f,
            legacyPreset = ColorGradingPreset.DOCUMENTARY,
            legacyAliases = listOf("Normal", "Natural HDR", "Documentary")
        ),
        CinematicLutPreset(
            id = ID_HOLLYWOOD_TEAL_ORANGE,
            name = "Hollywood Teal & Orange",
            shortCode = "TEAL-GOLD",
            category = LutCategory.HOLLYWOOD,
            description = "Blockbuster complementary teal shadows and luminous warm skin highlights.",
            lutFileTag = "Blockbuster_TealOrange_D65.cube",
            shadowHex = 0xFF0E2A3A,
            midtoneHex = 0xFF1D6F8A,
            highlightHex = 0xFFF48C42,
            accentHex = 0xFFF59E0B,
            contrast = 1.24f,
            saturation = 1.18f,
            temperature = 0.14f,
            tint = -0.04f,
            vignette = 0.28f,
            legacyPreset = ColorGradingPreset.HOLLYWOOD_CINEMATIC,
            legacyAliases = listOf("Hollywood Teal & Orange", "Hollywood Cinematic")
        ),
        CinematicLutPreset(
            id = ID_KODAK_2383,
            name = "Kodak 2383 35mm Print",
            shortCode = "KODAK 2383",
            category = LutCategory.FILM_STOCK,
            description = "Iconic 35mm theatrical print film roll-off with velvety blacks and amber mids.",
            lutFileTag = "Kodak_2383_D65_Print.cube",
            shadowHex = 0xFF13222A,
            midtoneHex = 0xFF8C5A3C,
            highlightHex = 0xFFFFD89B,
            accentHex = 0xFFFFD700,
            contrast = 1.28f,
            saturation = 1.12f,
            temperature = 0.22f,
            tint = 0.02f,
            vignette = 0.32f,
            legacyPreset = ColorGradingPreset.ACTION_FILM,
            legacyAliases = listOf("Action Film", "Kodak 2383")
        ),
        CinematicLutPreset(
            id = ID_ARRI_LOGC_CINEMA,
            name = "ARRI Alexa LogC",
            shortCode = "ARRI LOGC",
            category = LutCategory.HOLLYWOOD,
            description = "Organic wide-latitude digital cinema curve with creamy highlight compression.",
            lutFileTag = "ARRI_LogC_to_Cinema709.cube",
            shadowHex = 0xFF182230,
            midtoneHex = 0xFF476A8A,
            highlightHex = 0xFFF2D5B3,
            accentHex = 0xFF38BDF8,
            contrast = 1.15f,
            saturation = 1.06f,
            temperature = 0.06f,
            tint = 0.0f,
            vignette = 0.18f,
            legacyPreset = ColorGradingPreset.HOLLYWOOD_CINEMATIC,
            legacyAliases = listOf("ARRI Alexa LogC")
        ),
        CinematicLutPreset(
            id = ID_BOLLYWOOD_GOLDEN,
            name = "Bollywood Golden Royale",
            shortCode = "GOLD EPIC",
            category = LutCategory.VIBRANT_NEON,
            description = "Rich celebratory amber-gold warmth with saturated royal crimson depth.",
            lutFileTag = "Bollywood_Golden_Royale.cube",
            shadowHex = 0xFF4A0E2E,
            midtoneHex = 0xFFB45309,
            highlightHex = 0xFFFDE047,
            accentHex = 0xFFFFAB00,
            contrast = 1.18f,
            saturation = 1.32f,
            temperature = 0.36f,
            tint = 0.08f,
            vignette = 0.22f,
            legacyPreset = ColorGradingPreset.WARM_BOLLYWOOD,
            legacyAliases = listOf("Bollywood Golden", "Warm Bollywood", "Romantic Film")
        ),
        CinematicLutPreset(
            id = ID_DUNE_DESERT_AMBER,
            name = "Arrakis Desert Amber",
            shortCode = "DESERT",
            category = LutCategory.HOLLYWOOD,
            description = "Sun-scorched ochre midtones and dusty bronze shadows for epic vistas.",
            lutFileTag = "Arrakis_Ochre_IMAX.cube",
            shadowHex = 0xFF2B1C14,
            midtoneHex = 0xFFB06D3B,
            highlightHex = 0xFFF3C98B,
            accentHex = 0xFFEA580C,
            contrast = 1.22f,
            saturation = 0.92f,
            temperature = 0.42f,
            tint = 0.04f,
            vignette = 0.35f,
            legacyPreset = ColorGradingPreset.ROMANTIC_FILM,
            legacyAliases = listOf("Desert Amber")
        ),
        CinematicLutPreset(
            id = ID_FUJI_ETERNA,
            name = "Fuji Eterna 250D Soft",
            shortCode = "FUJI 250D",
            category = LutCategory.FILM_STOCK,
            description = "Delicate pastel shadow separation and understated natural film grain feel.",
            lutFileTag = "Fuji_Eterna_250D_Soft.cube",
            shadowHex = 0xFF1B2E2B,
            midtoneHex = 0xFF5D8A7D,
            highlightHex = 0xFFF5E6D3,
            accentHex = 0xFF34D399,
            contrast = 1.06f,
            saturation = 0.94f,
            temperature = 0.08f,
            tint = -0.06f,
            vignette = 0.20f,
            legacyPreset = ColorGradingPreset.ROMANTIC_FILM,
            legacyAliases = listOf("Fuji Eterna")
        ),
        CinematicLutPreset(
            id = ID_EASTMAN_NOIR,
            name = "Eastman Double-X Noir",
            shortCode = "NOIR 5222",
            category = LutCategory.MOOD_NOIR,
            description = "High-contrast silver-gelatin monochrome with deep crushed obsidian blacks.",
            lutFileTag = "Eastman_5222_DoubleX_BW.cube",
            shadowHex = 0xFF050507,
            midtoneHex = 0xFF475569,
            highlightHex = 0xFFE2E8F0,
            accentHex = 0xFFCBD5E1,
            contrast = 1.44f,
            saturation = 0.0f,
            temperature = -0.05f,
            tint = 0.0f,
            vignette = 0.48f,
            legacyPreset = ColorGradingPreset.DARK_THRILLER,
            legacyAliases = listOf("Noir Film Classic", "Dark Thriller")
        ),
        CinematicLutPreset(
            id = ID_NORDIC_THRILLER,
            name = "Nordic Thriller Slate",
            shortCode = "SLATE",
            category = LutCategory.MOOD_NOIR,
            description = "Bleach-bypass desaturated steel blues and brooding overcast tension.",
            lutFileTag = "Nordic_BleachBypass_Slate.cube",
            shadowHex = 0xFF0B131E,
            midtoneHex = 0xFF334E68,
            highlightHex = 0xFFBCCCDC,
            accentHex = 0xFF60A5FA,
            contrast = 1.34f,
            saturation = 0.56f,
            temperature = -0.28f,
            tint = -0.04f,
            vignette = 0.42f,
            legacyPreset = ColorGradingPreset.DARK_THRILLER,
            legacyAliases = listOf("Nordic Slate")
        ),
        CinematicLutPreset(
            id = ID_MOONLIGHT_INDIGO,
            name = "Moonlight Midnight Blue",
            shortCode = "MOONLIGHT",
            category = LutCategory.MOOD_NOIR,
            description = "Nocturnal sapphire shadows and crystalline moonlight skin reflections.",
            lutFileTag = "Moonlight_Indigo_Night.cube",
            shadowHex = 0xFF090D24,
            midtoneHex = 0xFF1E3A8A,
            highlightHex = 0xFF93C5FD,
            accentHex = 0xFF818CF8,
            contrast = 1.26f,
            saturation = 1.08f,
            temperature = -0.38f,
            tint = 0.08f,
            vignette = 0.38f,
            legacyPreset = ColorGradingPreset.COOL_BLUE_CINEMA,
            legacyAliases = listOf("Cool Blue Cinema")
        ),
        CinematicLutPreset(
            id = ID_BLADE_CYBERPUNK,
            name = "Blade Runner Neon 2049",
            shortCode = "CYBER 2049",
            category = LutCategory.VIBRANT_NEON,
            description = "Electric cyan rain highlights colliding with hypnotic ultraviolet magenta.",
            lutFileTag = "Cyberpunk_Neon2049_HDR.cube",
            shadowHex = 0xFF1A0B2E,
            midtoneHex = 0xFF7C3AED,
            highlightHex = 0xFF00E5FF,
            accentHex = 0xFFEC4899,
            contrast = 1.30f,
            saturation = 1.42f,
            temperature = -0.18f,
            tint = 0.24f,
            vignette = 0.34f,
            legacyPreset = ColorGradingPreset.FANTASY_FILM,
            legacyAliases = listOf("Cyberpunk Neon", "Fantasy Film", "Pixar 3D Vibrance")
        ),
        CinematicLutPreset(
            id = ID_EMERALD_SCIFI,
            name = "Emerald Sci-Fi Anamorphic",
            shortCode = "EMERALD",
            category = LutCategory.VIBRANT_NEON,
            description = "Atmospheric phosphor emerald midtones with dark metallic sci-fi shadows.",
            lutFileTag = "SciFi_Phosphor_Emerald.cube",
            shadowHex = 0xFF051B16,
            midtoneHex = 0xFF059669,
            highlightHex = 0xFFA7F3D0,
            accentHex = 0xFF10B981,
            contrast = 1.32f,
            saturation = 1.15f,
            temperature = -0.22f,
            tint = -0.26f,
            vignette = 0.40f,
            legacyPreset = ColorGradingPreset.HORROR_FILM,
            legacyAliases = listOf("Horror Film")
        )
    )

    private val byIdMap: Map<String, CinematicLutPreset> = presets.associateBy { it.id }

    fun byIdOrFilterName(key: String?): CinematicLutPreset {
        if (key.isNullOrBlank()) return byIdMap.getValue(ID_REC709_NATURAL)
        byIdMap[key]?.let { return it }
        return presets.firstOrNull { preset ->
            preset.name.equals(key, ignoreCase = true) ||
                preset.shortCode.equals(key, ignoreCase = true) ||
                preset.legacyAliases.any { it.equals(key, ignoreCase = true) }
        } ?: byIdMap.getValue(ID_REC709_NATURAL)
    }

    fun byLegacyPreset(preset: ColorGradingPreset): CinematicLutPreset =
        presets.firstOrNull { it.legacyPreset == preset } ?: byIdMap.getValue(ID_HOLLYWOOD_TEAL_ORANGE)

    fun byCategory(category: LutCategory): List<CinematicLutPreset> =
        if (category == LutCategory.ALL) presets else presets.filter { it.category == category }

    fun search(query: String, category: LutCategory = LutCategory.ALL): List<CinematicLutPreset> {
        val base = byCategory(category)
        val clean = query.trim()
        if (clean.isEmpty()) return base
        return base.filter { lut ->
            lut.name.contains(clean, ignoreCase = true) ||
                lut.shortCode.contains(clean, ignoreCase = true) ||
                lut.description.contains(clean, ignoreCase = true) ||
                lut.lutFileTag.contains(clean, ignoreCase = true) ||
                lut.category.label.contains(clean, ignoreCase = true)
        }
    }

    /**
     * Computes a 4x5 (20-element) ColorMatrix array blending from neutral identity (intensity = 0)
     * to the full LUT + fine-tune parameters (intensity = 1).
     */
    fun computeColorMatrixValues(
        lut: CinematicLutPreset,
        intensity: Float = 1.0f,
        contrastDelta: Float = 0f,
        saturationDelta: Float = 0f,
        warmthDelta: Float = 0f
    ): FloatArray {
        val w = intensity.coerceIn(0f, 1f)
        val effectiveContrast = (1f + (lut.contrast - 1f) * w + contrastDelta).coerceIn(0.4f, 2.2f)
        val effectiveSat = (1f + (lut.saturation - 1f) * w + saturationDelta).coerceIn(0f, 2.2f)
        val effectiveTemp = (lut.temperature * w + warmthDelta).coerceIn(-0.8f, 0.8f)
        val effectiveTint = (lut.tint * w).coerceIn(-0.6f, 0.6f)

        // Saturation matrix (Rec.709 luma coefficients)
        val lumR = 0.2126f
        val lumG = 0.7152f
        val lumB = 0.0722f
        val invSat = 1f - effectiveSat

        val rGain = (1f + effectiveTemp * 0.28f + effectiveTint * 0.08f).coerceIn(0.4f, 1.8f)
        val gGain = (1f - effectiveTint * 0.16f).coerceIn(0.4f, 1.8f)
        val bGain = (1f - effectiveTemp * 0.28f + effectiveTint * 0.10f).coerceIn(0.4f, 1.8f)
        val contrastTranslate = 128f * (1f - effectiveContrast)

        val sr = invSat * lumR
        val sg = invSat * lumG
        val sb = invSat * lumB

        return floatArrayOf(
            (sr + effectiveSat) * effectiveContrast * rGain, sg * effectiveContrast * rGain, sb * effectiveContrast * rGain, 0f, contrastTranslate,
            sr * effectiveContrast * gGain, (sg + effectiveSat) * effectiveContrast * gGain, sb * effectiveContrast * gGain, 0f, contrastTranslate,
            sr * effectiveContrast * bGain, sg * effectiveContrast * bGain, (sb + effectiveSat) * effectiveContrast * bGain, 0f, contrastTranslate,
            0f, 0f, 0f, 1f, 0f
        )
    }

    /**
     * Blends between neutral Rec.709 tones and the target LUT's [shadow, midtone, highlight]
     * palette according to [intensity] and [warmthDelta] for live Canvas preview rendering.
     */
    fun computeBlendedPreviewPalette(
        lut: CinematicLutPreset,
        intensity: Float = 1.0f,
        warmthDelta: Float = 0f
    ): List<Long> {
        val neutral = byIdMap.getValue(ID_REC709_NATURAL)
        val factor = intensity.coerceIn(0f, 1f)
        val shadow = blendArgb(neutral.shadowHex, lut.shadowHex, factor, warmthDelta)
        val midtone = blendArgb(neutral.midtoneHex, lut.midtoneHex, factor, warmthDelta)
        val highlight = blendArgb(neutral.highlightHex, lut.highlightHex, factor, warmthDelta)
        return listOf(highlight, midtone, shadow)
    }

    private fun blendArgb(baseHex: Long, targetHex: Long, t: Float, warmthDelta: Float): Long {
        val br = ((baseHex shr 16) and 0xFF).toInt()
        val bg = ((baseHex shr 8) and 0xFF).toInt()
        val bb = (baseHex and 0xFF).toInt()

        val tr = ((targetHex shr 16) and 0xFF).toInt()
        val tg = ((targetHex shr 8) and 0xFF).toInt()
        val tb = (targetHex and 0xFF).toInt()

        val warmShift = (warmthDelta.coerceIn(-0.5f, 0.5f) * 48f).roundToInt()
        val r = ((br + (tr - br) * t).roundToInt() + warmShift).coerceIn(0, 255)
        val g = (bg + (tg - bg) * t).roundToInt().coerceIn(0, 255)
        val b = ((bb + (tb - bb) * t).roundToInt() - warmShift).coerceIn(0, 255)

        return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }
}
