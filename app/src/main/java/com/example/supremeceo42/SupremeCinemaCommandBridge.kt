package com.example.supremeceo42

import com.example.orchestrator25.Tier1ThirtySecondTestReport
import com.example.ott40.OttContentFormat
import java.util.Locale

/**
 * All-in-One Compliant Entertainment Production Categories supported by
 * BIKASH AI STUDIO – Supreme AI CEO & PaAbXstreem OTT.
 *
 * Strictly Google Play compliant (general entertainment & standard rated cinema only;
 * sexually explicit / 18+ adult content generation is prohibited on Play-distributed apps).
 */
enum class SupremeProductionCategory(
    val code: String,
    val displayName: String,
    val displayNameHindi: String,
    val ottFormat: OttContentFormat,
    val defaultGenre: String,
    val defaultVisualStyle: String,
    val styleCategory: String
) {
    CINEMA(
        code = "CINEMA",
        displayName = "Cinema (Hollywood / Bollywood)",
        displayNameHindi = "सिनेमा (बॉलीवुड / हॉलीवुड)",
        ottFormat = OttContentFormat.FEATURE_FILM,
        defaultGenre = "Epic Cinema Drama",
        defaultVisualStyle = "Anamorphic Theatrical Realism",
        styleCategory = "BOLLYWOOD"
    ),
    ACTION_DRAMA(
        code = "ACTION_DRAMA",
        displayName = "Movies (Action / Adventure / Fantasy)",
        displayNameHindi = "एक्शन / एडवेंचर / ड्रामा",
        ottFormat = OttContentFormat.FEATURE_FILM,
        defaultGenre = "Action Adventure",
        defaultVisualStyle = "Dynamic Theatrical Action",
        styleCategory = "HOLLYWOOD"
    ),
    THRILLER(
        code = "THRILLER",
        displayName = "Thriller (Crime / Mystery / Suspense)",
        displayNameHindi = "थ्रिलर / सस्पेंस",
        ottFormat = OttContentFormat.FEATURE_FILM,
        defaultGenre = "Suspense Thriller",
        defaultVisualStyle = "Moody Neo-Noir Cinema",
        styleCategory = "ORIGINAL"
    ),
    HORROR(
        code = "HORROR",
        displayName = "Horror (Supernatural / Psychological)",
        displayNameHindi = "हॉरर / रहस्य",
        ottFormat = OttContentFormat.FEATURE_FILM,
        defaultGenre = "Supernatural Horror",
        defaultVisualStyle = "Atmospheric Chiaroscuro",
        styleCategory = "ORIGINAL"
    ),
    SCI_FI(
        code = "SCI_FI",
        displayName = "Sci-Fi (Futuristic / AI World / Space)",
        displayNameHindi = "साई-फाई / भविष्य लोक",
        ottFormat = OttContentFormat.FEATURE_FILM,
        defaultGenre = "Sci-Fi Futuristic",
        defaultVisualStyle = "Cybernetic IMAX Realism",
        styleCategory = "HOLLYWOOD"
    ),
    DOCUMENTARY(
        code = "DOCUMENTARY",
        displayName = "Documentary (Realistic)",
        displayNameHindi = "डॉक्यूमेंट्री",
        ottFormat = OttContentFormat.DOCUMENTARY,
        defaultGenre = "Documentary",
        defaultVisualStyle = "Naturalistic Cinema Verite",
        styleCategory = "ORIGINAL"
    ),
    TV_SERIAL(
        code = "TV_SERIAL",
        displayName = "TV Shows & Daily Serials",
        displayNameHindi = "टीवी सीरियल",
        ottFormat = OttContentFormat.DAILY_SERIAL,
        defaultGenre = "Emotional Family Drama",
        defaultVisualStyle = "Warm Broadcast Cinema",
        styleCategory = "REGIONAL"
    ),
    WEB_SERIES(
        code = "WEB_SERIES",
        displayName = "Web Series (Multi-Season)",
        displayNameHindi = "वेब सीरीज़",
        ottFormat = OttContentFormat.WEB_SERIES,
        defaultGenre = "Thriller Drama",
        defaultVisualStyle = "Prestige Streaming Cinema",
        styleCategory = "ORIGINAL"
    ),
    MICRO_DRAMA(
        code = "MICRO_DRAMA",
        displayName = "Micro Drama (1–10 Min)",
        displayNameHindi = "माइक्रो ड्रामा (1–10 मिनट)",
        ottFormat = OttContentFormat.MICRO_DRAMA,
        defaultGenre = "Emotional Drama",
        defaultVisualStyle = "High-Hook Mobile Cinema",
        styleCategory = "ORIGINAL"
    ),
    SHORT_FILM(
        code = "SHORT_FILM",
        displayName = "Short Film (Cinematic)",
        displayNameHindi = "शॉर्ट फिल्म",
        ottFormat = OttContentFormat.SHORT_FILM,
        defaultGenre = "Emotional Cinema",
        defaultVisualStyle = "Golden Hour Realism",
        styleCategory = "ORIGINAL"
    ),
    ANIMATION(
        code = "ANIMATION",
        displayName = "Animation (2D / 3D / Realistic)",
        displayNameHindi = "एनीमेशन (2D / 3D)",
        ottFormat = OttContentFormat.ANIMATED_ENTERTAINMENT,
        defaultGenre = "Adventure Fantasy",
        defaultVisualStyle = "Stylized 3D Feature Animation",
        styleCategory = "ORIGINAL"
    ),
    MUSIC_VIDEO(
        code = "MUSIC_VIDEO",
        displayName = "Music & Music Videos",
        displayNameHindi = "म्यूजिक वीडियो",
        ottFormat = OttContentFormat.TRAILER_TEASER,
        defaultGenre = "Musical Romance",
        defaultVisualStyle = "Vibrant Music Video Grade",
        styleCategory = "BOLLYWOOD"
    ),
    REALITY_SHOW(
        code = "REALITY_SHOW",
        displayName = "Reality Entertainment Show",
        displayNameHindi = "रियलिटी शो",
        ottFormat = OttContentFormat.BEHIND_THE_SCENES,
        defaultGenre = "Entertainment Reality",
        defaultVisualStyle = "Broadcast Multi-Cam Studio",
        styleCategory = "ORIGINAL"
    )
}

/**
 * Truthful end-to-end report returned when the Owner runs a single command
 * (e.g., "CREATE A COMPLETE CINEMATIC MOVIE") from Supreme AI CEO.
 */
data class SupremeOneClickCommandReport(
    val commandText: String,
    val projectId: String,
    val movieTitle: String,
    val category: SupremeProductionCategory,
    val language: String,
    val pipelineReport: Tier1ThirtySecondTestReport,
    val publishedToPaAbXstreem: Boolean,
    val publishedOttMovieId: String?,
    val ottPublishDetail: String,
    val posterAndPremierePrepared: Boolean,
    val verifiedSpendUsd: Double = 0.0,
    val blockers: List<String> = emptyList()
)

object SupremePolicyComplianceGuard {
    private val prohibitedExplicitTerms = listOf(
        "porn", "xxx", "explicit sex", "nude film", "uncut adult", "erotica", "hentai", "nsfw"
    )

    fun checkCommandAllowed(commandText: String): String? {
        val normalized = commandText.lowercase(Locale.ROOT)
        val matched = prohibitedExplicitTerms.firstOrNull { normalized.contains(it) }
        return if (matched != null) {
            "Blocked under Google Play Sexual Content Policy: Sexually explicit or adult 18+ content generation/streaming cannot be performed inside a Play-distributed Android app."
        } else {
            null
        }
    }

    fun inferTitleFromCommand(commandText: String, category: SupremeProductionCategory): String {
        val clean = commandText.trim()
        if (clean.equals("CREATE A COMPLETE CINEMATIC MOVIE", ignoreCase = true) || clean.length < 4) {
            return "Bikash Studio Premiere: ${category.displayName.substringBefore("(").trim()}"
        }
        val stripped = clean
            .replace(Regex("^(create|make|generate|produce)\\s+(a\\s+|an\\s+)?(complete\\s+)?(cinematic\\s+)?(movie|film|series|video)\\s*(about|on|titled|:)?\\s*", RegexOption.IGNORE_CASE), "")
            .trim()
        return if (stripped.length >= 3) stripped.take(64) else clean.take(64)
    }

    fun mapLanguageToIsoCode(language: String): String = when (language.trim().lowercase(Locale.ROOT)) {
        "english", "en" -> "en"
        "odia", "oriya", "or" -> "or"
        "bengali", "bn" -> "bn"
        "tamil", "ta" -> "ta"
        "telugu", "te" -> "te"
        "marathi", "mr" -> "mr"
        else -> "hi"
    }
}
