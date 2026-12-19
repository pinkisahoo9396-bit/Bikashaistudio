package com.example.vfx18

import com.example.data.local.*

enum class VfxWorkspaceSection(val tabIndex: Int, val title: String, val subtitle: String) {
    VFX_STUDIO(0, "VFX Studio", "Special FX Generator & Scene Effects"),
    CGI_STUDIO(1, "CGI & Library", "3D Assets & Reusable VFX Vault"),
    COMPOSITING_WORKSPACE(2, "Compositor & Timeline", "Layers, Chroma Key & Keyframes"),
    DIRECTOR_AND_RENDER(3, "Director, Render & QC", "AI VFX Director, Queue & Quality")
}

enum class VfxEffectCategory(val displayName: String, val accentHex: String) {
    ENVIRONMENT("Environment Effects", "#00E5FF"),
    ACTION("Action Effects", "#FF6D00"),
    FANTASY("Fantasy Effects", "#B388FF"),
    SCI_FI("Sci-Fi Effects", "#00E676")
}

data class VfxEffectPreset(
    val code: String,
    val title: String,
    val category: VfxEffectCategory,
    val libraryBucket: String, // FIRE, SMOKE, EXPLOSION, WEATHER, ENERGY, MAGIC, SCI_FI
    val defaultDirection: String,
    val defaultPaletteHex: String,
    val defaultBlendMode: String,
    val description: String
)

object VfxCatalog {
    val ALL_30_EFFECTS: List<VfxEffectPreset> = listOf(
        // ENVIRONMENT EFFECTS (8)
        VfxEffectPreset("ENV_RAIN", "Realistic Rain", VfxEffectCategory.ENVIRONMENT, "WEATHER", "TOP_TO_BOTTOM", "#80D8FF", "ADD_SCREEN", "Diagonal motion-blurred rainfall streaks and mist."),
        VfxEffectPreset("ENV_SNOW", "Heavy Snowfall", VfxEffectCategory.ENVIRONMENT, "WEATHER", "TOP_TO_BOTTOM", "#E0F7FA", "ALPHA", "Soft multi-depth drifting snow crystal bokeh."),
        VfxEffectPreset("ENV_FOG", "Dense Fog", VfxEffectCategory.ENVIRONMENT, "WEATHER", "LEFT_TO_RIGHT", "#B0BEC5", "ALPHA", "Volumetric low-lying atmospheric mist bank."),
        VfxEffectPreset("ENV_SMOKE", "Smoke", VfxEffectCategory.ENVIRONMENT, "SMOKE", "BOTTOM_TO_TOP", "#78909C", "ALPHA", "Billowing turbulent cinema smoke plumes."),
        VfxEffectPreset("ENV_DUST_STORM", "Dust Storms", VfxEffectCategory.ENVIRONMENT, "WEATHER", "LEFT_TO_RIGHT", "#D7CCC8", "ALPHA", "Warm grit & desert haze storm particles."),
        VfxEffectPreset("ENV_WIND", "Wind Effects", VfxEffectCategory.ENVIRONMENT, "WEATHER", "LEFT_TO_RIGHT", "#B2EBF2", "ADD_SCREEN", "Aerodynamic air ribbons and debris trails."),
        VfxEffectPreset("ENV_WATER_SPLASH", "Water Splashes", VfxEffectCategory.ENVIRONMENT, "WEATHER", "CENTER_OUTWARD", "#40C4FF", "ADD_SCREEN", "High-speed water droplets & surface crown splash."),
        VfxEffectPreset("ENV_ATMOS_PARTICLES", "Atmospheric Particles", VfxEffectCategory.ENVIRONMENT, "WEATHER", "OMNIDIRECTIONAL", "#FFE082", "ADD_SCREEN", "Floating cinematic dust motes & lens embers."),

        // ACTION EFFECTS (8)
        VfxEffectPreset("ACT_EXPLOSION", "Explosions", VfxEffectCategory.ACTION, "EXPLOSION", "CENTER_OUTWARD", "#FF6D00", "ADD_SCREEN", "High-luminance pyrotechnic fireball burst."),
        VfxEffectPreset("ACT_FIRE", "Fire", VfxEffectCategory.ACTION, "FIRE", "BOTTOM_TO_TOP", "#FF9100", "ADD_SCREEN", "Flickering flame tongues and thermal glow."),
        VfxEffectPreset("ACT_SPARKS", "Sparks", VfxEffectCategory.ACTION, "FIRE", "CENTER_OUTWARD", "#FFD54F", "ADD_SCREEN", "Incandescent metal friction & ember streaks."),
        VfxEffectPreset("ACT_DEBRIS", "Flying Debris", VfxEffectCategory.ACTION, "EXPLOSION", "CENTER_OUTWARD", "#8D6E63", "ALPHA", "Shattered stone & rubble trajectory fragments."),
        VfxEffectPreset("ACT_SHOCKWAVE", "Shockwaves", VfxEffectCategory.ACTION, "EXPLOSION", "CENTER_OUTWARD", "#84FFFF", "ADD_SCREEN", "Expanding refractive pressure ring blast."),
        VfxEffectPreset("ACT_BULLET_IMPACT", "Bullet Impact Effects", VfxEffectCategory.ACTION, "EXPLOSION", "LEFT_TO_RIGHT", "#FFAB40", "ADD_SCREEN", "Directional kinetic spark & concrete dust puff."),
        VfxEffectPreset("ACT_GROUND_DESTRUCTION", "Ground Destruction", VfxEffectCategory.ACTION, "EXPLOSION", "CENTER_OUTWARD", "#A1887F", "MULTIPLY", "Radial ground fracture fissures & crater shadow."),
        VfxEffectPreset("ACT_CINEMATIC_IMPACT", "Cinematic Impact Effects", VfxEffectCategory.ACTION, "EXPLOSION", "CENTER_OUTWARD", "#FF5252", "ADD_SCREEN", "Action impact hit flash + kinetic radial streaks."),

        // FANTASY EFFECTS (8)
        VfxEffectPreset("FAN_MAGICAL_ENERGY", "Magical Energy", VfxEffectCategory.FANTASY, "MAGIC", "OMNIDIRECTIONAL", "#B388FF", "ADD_SCREEN", "Swirling arcane filaments and rune luminescence."),
        VfxEffectPreset("FAN_LIGHTNING", "Lightning Powers", VfxEffectCategory.FANTASY, "ENERGY", "TOP_TO_BOTTOM", "#40C4FF", "ADD_SCREEN", "Forked high-voltage plasma lightning arcs."),
        VfxEffectPreset("FAN_ENERGY_BEAM", "Energy Beams", VfxEffectCategory.FANTASY, "ENERGY", "LEFT_TO_RIGHT", "#18FFFF", "ADD_SCREEN", "Focused high-intensity collimated energy beam."),
        VfxEffectPreset("FAN_PORTAL", "Portals", VfxEffectCategory.FANTASY, "MAGIC", "CENTER_OUTWARD", "#FF9E80", "ADD_SCREEN", "Spinning dimensional vortex ring with spark halo."),
        VfxEffectPreset("FAN_GLOWING_WEAPON", "Glowing Weapons", VfxEffectCategory.FANTASY, "MAGIC", "LEFT_TO_RIGHT", "#FFD740", "ADD_SCREEN", "Enchanted blade edge aura & flare trail."),
        VfxEffectPreset("FAN_SUPERNATURAL_AURA", "Supernatural Aura", VfxEffectCategory.FANTASY, "MAGIC", "BOTTOM_TO_TOP", "#EA80FC", "ADD_SCREEN", "Ethereal spectral outline enveloping character."),
        VfxEffectPreset("FAN_MAGICAL_SHIELD", "Magical Shields", VfxEffectCategory.FANTASY, "MAGIC", "CENTER_OUTWARD", "#64FFDA", "ADD_SCREEN", "Hexagonal crystalline energy barrier dome."),
        VfxEffectPreset("FAN_TRANSFORMATION", "Fantasy Transformations", VfxEffectCategory.FANTASY, "MAGIC", "BOTTOM_TO_TOP", "#FFD180", "ADD_SCREEN", "Rising golden metamorphosis particle ribbons."),

        // SCI-FI EFFECTS (6)
        VfxEffectPreset("SCI_HOLOGRAM", "Holograms", VfxEffectCategory.SCI_FI, "SCI_FI", "OMNIDIRECTIONAL", "#00E5FF", "ADD_SCREEN", "Volumetric cyan wireframe hologram projection."),
        VfxEffectPreset("SCI_HUD_INTERFACE", "Futuristic Interfaces", VfxEffectCategory.SCI_FI, "SCI_FI", "CENTER_OUTWARD", "#1DE9B6", "ADD_SCREEN", "Telemetry rings, reticles & holographic HUD panels."),
        VfxEffectPreset("SCI_LASER", "Laser Effects", VfxEffectCategory.SCI_FI, "SCI_FI", "LEFT_TO_RIGHT", "#FF1744", "ADD_SCREEN", "Coherent crimson tactical laser pulse & flare."),
        VfxEffectPreset("SCI_ENERGY_WEAPON", "Energy Weapons", VfxEffectCategory.SCI_FI, "SCI_FI", "LEFT_TO_RIGHT", "#00E676", "ADD_SCREEN", "Plasma discharge muzzle ring & ionized bolt."),
        VfxEffectPreset("SCI_ROBOTIC", "Robotic Effects", VfxEffectCategory.SCI_FI, "SCI_FI", "OMNIDIRECTIONAL", "#40C4FF", "ADD_SCREEN", "Optical visor scanlines & servo telemetry grid."),
        VfxEffectPreset("SCI_FUTURISTIC_ENV", "Futuristic Environments", VfxEffectCategory.SCI_FI, "SCI_FI", "BACK_TO_FRONT", "#00B0FF", "ADD_SCREEN", "Neon cyber-skyline horizon light pillars & rain mist.")
    )

    fun byCategory(category: VfxEffectCategory): List<VfxEffectPreset> =
        ALL_30_EFFECTS.filter { it.category == category }

    fun findByCode(code: String): VfxEffectPreset? =
        ALL_30_EFFECTS.find { it.code.equals(code, ignoreCase = true) }
}

enum class CgiAssetType(val displayName: String) {
    CHARACTER_3D("3D Character Assets"),
    ENVIRONMENT_3D("3D Environments"),
    VEHICLE("Vehicles"),
    BUILDING("Buildings"),
    CREATURE("Creatures"),
    WEAPON_PROP("Weapons & Props"),
    ANIMATION_3D("3D Animations"),
    LIGHTING_SHADOW("Lighting & Shadows")
}

enum class VfxLibraryCategory(val code: String, val label: String) {
    ALL("ALL", "All"),
    FIRE("FIRE", "Fire"),
    SMOKE("SMOKE", "Smoke"),
    EXPLOSION("EXPLOSION", "Explosion"),
    WEATHER("WEATHER", "Weather"),
    ENERGY("ENERGY", "Energy"),
    MAGIC("MAGIC", "Magic"),
    SCI_FI("SCI_FI", "Sci-Fi"),
    CGI_3D("CGI_3D", "CGI 3D"),
    CUSTOM_USER("CUSTOM_USER", "Custom")
}

data class VfxTimelineKeyframe(
    val startOpacity: Float = 0.85f,
    val endOpacity: Float = 0.85f,
    val startScale: Float = 1.0f,
    val endScale: Float = 1.15f,
    val startPosX: Float = 0.0f,
    val endPosX: Float = 0.0f,
    val startPosY: Float = 0.0f,
    val endPosY: Float = 0.0f,
    val startRotation: Float = 0f,
    val endRotation: Float = 0f
) {
    fun toCompactJson(): String =
        "$startOpacity|$endOpacity|$startScale|$endScale|$startPosX|$endPosX|$startPosY|$endPosY|$startRotation|$endRotation"

    companion object {
        fun fromCompactJson(raw: String): VfxTimelineKeyframe {
            val parts = raw.split("|").mapNotNull { it.toFloatOrNull() }
            if (parts.size < 10) return VfxTimelineKeyframe()
            return VfxTimelineKeyframe(
                startOpacity = parts[0].coerceIn(0f, 1f),
                endOpacity = parts[1].coerceIn(0f, 1f),
                startScale = parts[2].coerceIn(0.2f, 3f),
                endScale = parts[3].coerceIn(0.2f, 3f),
                startPosX = parts[4].coerceIn(-1f, 1f),
                endPosX = parts[5].coerceIn(-1f, 1f),
                startPosY = parts[6].coerceIn(-1f, 1f),
                endPosY = parts[7].coerceIn(-1f, 1f),
                startRotation = parts[8],
                endRotation = parts[9]
            )
        }
    }
}

data class VfxRenderFormatCapability(
    val id: String,
    val label: String,
    val resolution: String,
    val fps: Int,
    val format: String,
    val isLocallySupported: Boolean,
    val notes: String
)

data class VfxConsistencyAuditResult(
    val projectId: String,
    val sceneNumber: Int,
    val characterIdentityPreserved: Boolean,
    val approvedRefsLockedCount: Int,
    val costumeSummary: String,
    val lightingTone: String,
    val environmentAnchor: String,
    val paletteHex: String,
    val effectDirection: String,
    val warnings: List<String>
)

data class VfxQcCheckItem(
    val code: String,
    val title: String,
    val passed: Boolean,
    val detail: String
)

data class VfxControlRoomSnapshot(
    val projectId: String = "default-project",
    val projectTitle: String = "Untitled Film",
    val selectedSceneNumber: Int = 1,
    val availableScenes: List<Int> = listOf(1),
    val paidGenerationApproved: Boolean = false,
    val activeSection: VfxWorkspaceSection = VfxWorkspaceSection.VFX_STUDIO,
    val selectedEffectCategory: VfxEffectCategory = VfxEffectCategory.ENVIRONMENT,
    val libraryFilterCategory: VfxLibraryCategory = VfxLibraryCategory.ALL,
    val librarySearchQuery: String = "",
    val vfxAssets: List<VfxAssetEntity> = emptyList(),
    val cgiAssets: List<Cgi3dAssetEntity> = emptyList(),
    val compositeLayers: List<VfxCompositeLayerEntity> = emptyList(),
    val timelineItems: List<VfxTimelineItemEntity> = emptyList(),
    val timelineVersions: List<VfxTimelineVersionEntity> = emptyList(),
    val canUndoTimeline: Boolean = false,
    val canRedoTimeline: Boolean = false,
    val sceneRecommendations: List<SceneVfxRecommendationEntity> = emptyList(),
    val renderJobs: List<VfxRenderJobEntity> = emptyList(),
    val latestQcReport: VfxQcReportEntity? = null,
    val providers: List<VfxProviderStatusEntity> = emptyList(),
    val consistencyAudit: VfxConsistencyAuditResult? = null,
    val supportedRenderCapabilities: List<VfxRenderFormatCapability> = emptyList(),
    val compositorPreviewPath: String? = null,
    val motionTrackingSupported: Boolean = false,
    val rotoscopingSupported: Boolean = false,
    val previewTimeMs: Long = 1200L
)
