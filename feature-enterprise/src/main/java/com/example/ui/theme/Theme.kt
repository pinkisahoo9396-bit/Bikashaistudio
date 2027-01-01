package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * 'Dark Cinematic' Material 3 Color Scheme
 *
 * Designed with:
 * - Deep Charcoal (#121212) as the foundational matte dark backdrop
 * - Obsidian (#1C1C1C) for elevated cards, modal sheets, and surface panels
 * - Neon Gold (#FFD700) for high-impact cinematic primary accents, active states, and buttons
 */
val DarkCinematicColorScheme: ColorScheme = darkColorScheme(
    primary = NeonGold,               // Neon Gold #FFD700
    onPrimary = DeepCharcoal,         // Deep Charcoal #121212
    primaryContainer = CharcoalElevated, // #242424
    onPrimaryContainer = NeonGoldLight,  // #FFE066
    inversePrimary = NeonGoldDark,    // #CCA700

    secondary = CinemaGold,           // Neon Gold #FFD700
    onSecondary = DeepCharcoal,       // Deep Charcoal #121212
    secondaryContainer = ObsidianBlack, // Obsidian #1C1C1C
    onSecondaryContainer = NeonGoldLight,

    tertiary = CyberCyan,             // Cyan #00E5FF
    onTertiary = DeepCharcoal,
    tertiaryContainer = CharcoalElevated,
    onTertiaryContainer = CyberCyan,

    background = DeepCharcoal,        // Deep Charcoal #121212
    onBackground = TextPrimary,       // Off-White #F8FAFC

    surface = ObsidianBlack,          // Obsidian #1C1C1C
    onSurface = TextPrimary,
    surfaceVariant = CharcoalElevated,// #242424
    onSurfaceVariant = TextSecondary, // Slate #94A3B8
    surfaceTint = NeonGold,           // #FFD700

    outline = CharcoalBorder,         // Border #2E2E2E
    outlineVariant = CharcoalMutedBorder, // Divider #1F1F1F

    error = AdyaElectricRed,
    onError = Color.White,
    errorContainer = Color(0xFF2A1215),
    onErrorContainer = AdyaElectricRed
)

// Backward compatibility alias
val StudioColorScheme = DarkCinematicColorScheme

/**
 * DarkCinematicTheme
 *
 * Material 3 Theme applying the 'Dark Cinematic' palette (Deep Charcoal #121212,
 * Obsidian #1C1C1C, and Neon Gold #FFD700) across navigation hosts, top/bottom bars,
 * dashboard, and all 20 Supreme Cinema Engine screens.
 */
@Composable
fun DarkCinematicTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    @Suppress("DEPRECATION")
                    window.statusBarColor = DeepCharcoal.toArgb()
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = DeepCharcoal.toArgb()
                }
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = DarkCinematicColorScheme,
        typography = Typography,
        content = content
    )
}

/**
 * Standard Theme wrapper alias so all existing component usages continue seamlessly.
 */
@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    DarkCinematicTheme(content = content)
}

/**
 * Convenient static accessor object for direct palette access in Jetpack Compose UI.
 */
object CinematicTheme {
    val colors: ColorScheme
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.colorScheme

    val deepCharcoal: Color get() = DeepCharcoal        // #121212
    val obsidian: Color get() = ObsidianBlack           // #1C1C1C
    val neonGold: Color get() = NeonGold               // #FFD700
    val charcoalElevated: Color get() = CharcoalElevated
    val cardBorder: Color get() = CharcoalBorder
    val textPrimary: Color get() = TextPrimary
    val textSecondary: Color get() = TextSecondary
    val cyberCyan: Color get() = CyberCyan
    val neonEmerald: Color get() = NeonEmerald
}
