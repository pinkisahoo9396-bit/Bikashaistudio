package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ==========================================
// DARK CINEMATIC PALETTE: Deep Charcoal (#121212), Obsidian (#1C1C1C) & Neon Gold (#FFD700)
// ==========================================

// Core Surfaces
val DeepCharcoal = Color(0xFF121212)         // Deep charcoal foundation background (#121212)
val ObsidianBlack = Color(0xFF1C1C1C)        // Rich obsidian surface card layer (#1C1C1C)
val ObsidianCore = Color(0xFF0D0D0D)         // Ultra-deep obsidian letterbox & backdrop
val CharcoalElevated = Color(0xFF242424)     // Elevated charcoal surface component
val CharcoalBorder = Color(0xFF2E2E2E)       // Sleek metallic card border
val CharcoalMutedBorder = Color(0xFF1F1F1F)  // Low-profile boundary divider

// Neon Gold Accents & Highlights
val NeonGold = Color(0xFFFFD700)             // Electric neon gold primary accent (#FFD700)
val NeonGoldLight = Color(0xFFFFE066)        // Luminous highlight gold
val NeonGoldDark = Color(0xFFCCA700)         // Deep burnished gold
val CinemaGold = Color(0xFFFFD700)           // Classic cinema warm neon gold (#FFD700)
val NeonGoldGlow = Color(0x33FFD700)         // Subtle 20% optical flare glow

// Studio Background & Surface Aliases
val StudioBackground = DeepCharcoal          // Deep charcoal app foundation (#121212)
val StudioSurface = ObsidianBlack            // Obsidian card surface (#1C1C1C)
val StudioSurfaceVariant = CharcoalElevated  // Elevated charcoal surface
val StudioCardBorder = CharcoalBorder        // Border line for cinematic cards
val StudioCardBackground = StudioSurface     // Card fill background

// Adya Intelligent Futuristic AI Accents
val AdyaNeonOrange = Color(0xFFFF5722)
val AdyaElectricRed = Color(0xFFE11D48)
val AdyaCyberCyan = Color(0xFF00E5FF)
val AdyaQuantumPurple = Color(0xFF8B5CF6)
val CyberCyan = Color(0xFF00E5FF)
val NeonEmerald = Color(0xFF10B981)
val RoyalPurple = Color(0xFF8B5CF6)

// Compatibility aliases
val KineOrange = AdyaNeonOrange
val KineRed = AdyaElectricRed
val NeonCyan = CyberCyan
val NeonAmber = Color(0xFFF59E0B)
val CrimsonRed = Color(0xFFDC2626)

// Cinematic Text & Contrast Tokens
val TextPrimary = Color(0xFFF8FAFC)          // Crisp off-white cinema typography
val TextSecondary = Color(0xFF94A3B8)        // Soft slate metadata typography
val TextMuted = Color(0xFF64748B)            // Low-contrast sub-label copy
val TextGold = NeonGold                      // Neon gold emphasized typography (#FFD700)

// Multi-Track Film Editor Colors
val TrackVideoColor = Color(0xFF2563EB)
val TrackOverlayColor = Color(0xFFD97706)
val TrackAudioColor = Color(0xFF059669)
val TrackVoiceColor = Color(0xFF7C3AED)
val TrackSubtitleColor = Color(0xFFDB2777)
