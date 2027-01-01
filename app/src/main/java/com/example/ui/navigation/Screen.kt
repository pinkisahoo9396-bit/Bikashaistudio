package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp

/**
 * Screen
 *
 * Sealed class defining type-safe routes for all 20 Supreme Cinema Engine modules
 * as well as the primary Hollywood Studio dashboards and production workspaces.
 */
sealed class Screen(
    val route: String,
    val title: String,
    val engineNumber: Int? = null,
    val defaultIcon: ImageVector = Icons.Default.MovieCreation
) {
    // Core Studio Workspaces
    object Dashboard : Screen(route = "studio_dashboard", title = "Studio Dashboard", defaultIcon = Icons.Default.Dashboard)
    object SupremeEnginesHub : Screen(route = "supreme_engines_hub", title = "Supreme Cinema Engines", defaultIcon = Icons.Default.Hub)
    object OneClickStudio : Screen(route = "one_click_movie_studio", title = "1-Click Movie Studio", defaultIcon = Icons.Default.AutoAwesomeMotion)
    object ProductionManager : Screen(route = "production_manager", title = "Production Manager", defaultIcon = Icons.Default.PrecisionManufacturing)
    object AiDirectorStudio : Screen(route = "ai_director_studio", title = "AI Movie Director", defaultIcon = Icons.Default.AutoAwesome)
    object FilmEditor : Screen(route = "professional_film_editor", title = "Film Editor", defaultIcon = Icons.Default.MovieFilter)
    object TimelineEditor : Screen(route = "timeline_editor", title = "Timeline Editor", defaultIcon = Icons.Default.ViewTimeline)
    object CommandCenter : Screen(route = "ai_command_center", title = "AI Command Center", defaultIcon = Icons.Default.Analytics)
    object AiModelsHub : Screen(route = "ai_models_hub", title = "AI Models Hub", defaultIcon = Icons.Default.IntegrationInstructions)
    object CharacterDnaStudio : Screen(route = "character_dna_studio", title = "Character DNA & Swap", defaultIcon = Icons.Default.Face)
    object MyProjectsVault : Screen(route = "my_projects_vault", title = "My Film Projects", defaultIcon = Icons.Default.VideoLibrary)
    object CensorCertificate : Screen(route = "censor_certificate", title = "Censor Certificate", defaultIcon = Icons.Default.Verified)
    object DistributionPublish : Screen(route = "distribution_publish", title = "PaAbStream & Publish", defaultIcon = Icons.Default.Publish)
    object SensorSelfHealing : Screen(route = "sensor_self_healing", title = "Sensor & Self-Heal", defaultIcon = Icons.Default.Security)
    object DiagnosticReport : Screen(route = "diagnostic_report", title = "20 Engines Diagnostic", defaultIcon = Icons.Default.Analytics)
    object ProductionDashboard : Screen(route = "production_dashboard", title = "Production Dashboard", defaultIcon = Icons.Default.Speed)
    object ApiDashboard : Screen(route = "api_usage_dashboard", title = "API Usage Dashboard", defaultIcon = Icons.Default.BarChart)
    object EngineTelemetry : Screen(route = "engine_telemetry_dashboard", title = "Engine Telemetry", defaultIcon = Icons.Default.Timeline)
    object ExportPresets : Screen(route = "cinema_export_presets", title = "Export Presets", defaultIcon = Icons.Default.AspectRatio)
    object ProjectDashboard : Screen(route = "project_dashboard", title = "Project Dashboard", defaultIcon = Icons.Default.FolderSpecial)
    object ScriptToCinema : Screen(route = "script_to_cinema", title = "Script-to-Cinema", defaultIcon = Icons.Default.AutoStories)
    object ProductionControlCenter : Screen(route = "production_control_center", title = "Control Center", defaultIcon = Icons.Default.PrecisionManufacturing)
    object CreativeControlRoom : Screen(route = "creative_control_room", title = "Creative Control Room", defaultIcon = Icons.Default.AutoFixHigh)
    object MasterControlEcosystem : Screen(route = "master_control_ecosystem", title = "Master Control Ecosystem", defaultIcon = Icons.Default.Hub)
    object CinemaEngineRegistry : Screen(route = "cinema_engine_registry", title = "Engine Readiness", defaultIcon = Icons.Default.Verified)
    object VisualProductionStudio : Screen(route = "visual_production_studio", title = "Visual Production Studio", defaultIcon = Icons.Default.MovieCreation)
    object CharacterConsistencyHub : Screen(route = "character_consistency_hub", title = "Character DNA Hub", defaultIcon = Icons.Default.Fingerprint)
    object StoryToMovieStudio : Screen(route = "story_to_movie_studio", title = "Story-to-Movie Studio", defaultIcon = Icons.Default.Theaters)
    object VoiceLipSyncControlRoom : Screen(route = "voice_lipsync_control_room", title = "Voice & Lip-Sync Studio", defaultIcon = Icons.Default.RecordVoiceOver)
    object MusicSoundStudio : Screen(route = "music_sound_studio", title = "Music & Sound Studio", defaultIcon = Icons.Default.LibraryMusic)
    object VfxControlRoom : Screen(route = "vfx_control_room", title = "Supreme VFX Control Room", defaultIcon = Icons.Default.BlurOn)
    object PostProductionStudio : Screen(route = "post_production_studio", title = "Post-Production Studio", defaultIcon = Icons.Default.MovieFilter)
    object AiColorGrade : Screen(route = "ai_cinematic_color_grade", title = "AI Color Grade", defaultIcon = Icons.Default.Palette)
    object ProjectGallery : Screen(route = "project_gallery", title = "Project Gallery", defaultIcon = Icons.Default.PhotoLibrary)
    object TemplateGallery : Screen(route = "template_gallery", title = "Template Gallery", defaultIcon = Icons.Default.DashboardCustomize)
    object Phase23VideoEngine : Screen(route = "phase23_real_video_engine", title = "Real Video Engine", defaultIcon = Icons.Default.MovieCreation)
    object Phase24AudioEngine : Screen(route = "phase24_supreme_audio_engine", title = "Supreme Audio Engine", defaultIcon = Icons.Default.RecordVoiceOver)
    object Phase25MovieOrchestrator : Screen(route = "phase25_movie_orchestrator", title = "One-Click Orchestrator", defaultIcon = Icons.Default.MovieCreation)
    object GlobalPartnershipCenter : Screen(route = "global_partnership_center", title = "Global Partnerships", defaultIcon = Icons.Default.Public)
    object MarketingRevenueCenter : Screen(route = "marketing_revenue_center", title = "Marketing & Revenue", defaultIcon = Icons.Default.Campaign)
    object AiCeoCommandCenter : Screen(route = "ai_ceo_command_center", title = "AI CEO Command", defaultIcon = Icons.Default.AutoAwesome)
    object RealWorldOperationsCenter : Screen(route = "real_world_operations_center", title = "Real-World Ops", defaultIcon = Icons.Default.Hub)
    object MayaviCinemaEcosystem : Screen(route = "mayavi_cinema_ecosystem", title = "Mayavi Cinema AI", defaultIcon = Icons.Default.MovieCreation)
    object SelfEvolvingIntelligence : Screen(route = "self_evolving_intelligence", title = "Self-Evolving AI", defaultIcon = Icons.Default.Build)
    object MayaviDigitalIntelligence : Screen(route = "mayavi_digital_intelligence", title = "Mayavi Digital Intel", defaultIcon = Icons.Default.Public)
    object SupremeMovieStudio : Screen(route = "supreme_movie_studio", title = "Supreme Film Studio", defaultIcon = Icons.Default.MovieCreation)
    object PaAbXstreemOtt : Screen(route = "paabxstreem_ott_network", title = "PAABXSTREEM OTT", defaultIcon = Icons.Default.LiveTv)
    object EmpireOs : Screen(route = "empire_os_command_center", title = "Empire OS", defaultIcon = Icons.Default.Public)
    object SupremeAiCeo : Screen(route = "supreme_ai_ceo_os", title = "Supreme AI CEO", defaultIcon = Icons.Default.AutoAwesome)
    object SerialTvNetwork : Screen(route = "paabxstreem_serial_network", title = "Serial TV Network", defaultIcon = Icons.Default.LiveTv)
    object GpuGrantsCenter : Screen(route = "phase45_gpu_grants_center", title = "Free GPU & Grants", defaultIcon = Icons.Default.Memory)
    object FinanceCeoCenter : Screen(route = "phase47_finance_ceo_center", title = "Finance CEO", defaultIcon = Icons.Default.AccountBalance)
    object AiCompanyBrain : Screen(route = "phase48_ai_company_brain", title = "AI Company Brain", defaultIcon = Icons.Default.Hub)
    object GlobalPremiereCenter : Screen(route = "phase49_global_premiere_center", title = "Global Premiere & TV", defaultIcon = Icons.Default.Public)
    object GlobalInfraCenter : Screen(route = "phase50_global_infra_center", title = "Global Infra & Tech", defaultIcon = Icons.Default.Dns)
    object LegalMayaviStudio : Screen(route = "phase51_legal_mayavi_studio", title = "Legal & Mayavi AI", defaultIcon = Icons.Default.Gavel)
    object ZeroCostGenius : Screen(route = "phase52_zero_cost_genius", title = "Zero-Cost Genius", defaultIcon = Icons.Default.Bolt)
    object AutonomousQaCenter : Screen(route = "phase54_autonomous_qa_center", title = "Autonomous QA", defaultIcon = Icons.Default.Devices)
    object MayaviTestingEcosystem : Screen(route = "phase55_mayavi_testing_ecosystem", title = "Mayavi QA CEO", defaultIcon = Icons.Default.VerifiedUser)
    object MissUTooXOtt : Screen(route = "miss_u_too_x_ott_division", title = "MISS U TOO X (18+ OTT)", defaultIcon = Icons.Default.LiveTv)
    object MovieTransformationStudio : Screen(route = "movie_transformation_studio", title = "Movie Transformation Studio", defaultIcon = Icons.Default.AutoFixHigh)
    object SupremeSamyamBrain : Screen(route = "supreme_samyam_brain", title = "Supreme Samyam Brain", defaultIcon = Icons.Default.Psychology)
    object AdyaSongsStudio : Screen(route = "adya_songs_studio", title = "ADYA AI Songs Studio", defaultIcon = Icons.Default.MusicNote)
    object MultilingualCaptionEngine : Screen(route = "multilingual_caption_engine", title = "Multilingual Captions & AI", defaultIcon = Icons.Default.Subtitles)
    object AndroidWorkstation : Screen(route = "android_workstation", title = "Android AI Workstation", defaultIcon = Icons.Default.Memory)
    object SupremeCeo24Hub : Screen(route = "supreme_ceo_24_hub", title = "CEO 24 Engineers", defaultIcon = Icons.Default.Hub)
    object DramaMakerStudio : Screen(route = "drama_maker_studio", title = "Drama Maker Studio", defaultIcon = Icons.Default.TheaterComedy)

    // Phase 7 Production Launch, Auth & Subscriptions
    object Onboarding : Screen(route = "onboarding_screen", title = "Onboarding", defaultIcon = Icons.Default.AutoAwesomeMotion)
    object Auth : Screen(route = "auth_screen", title = "Account & Sign In", defaultIcon = Icons.Default.Lock)
    object UserProfile : Screen(route = "user_dashboard_screen", title = "User Dashboard", defaultIcon = Icons.Default.AccountCircle)
    object Subscriptions : Screen(route = "subscriptions_screen", title = "Subscriptions & Credits", defaultIcon = Icons.Default.Stars)
    object AdminDashboard : Screen(route = "admin_dashboard_screen", title = "Admin Console", defaultIcon = Icons.Default.AdminPanelSettings)
    object PrivacyTerms : Screen(route = "privacy_terms_screen", title = "Privacy & Legal", defaultIcon = Icons.Default.PrivacyTip)
    object About : Screen(route = "about_app_screen", title = "About Cinema Studio", defaultIcon = Icons.Default.Info)

    // Phase 8 Supreme Cinema AI Intelligence & Orchestration Console
    object AiDirectorConsole : Screen(route = "ai_director_console_screen", title = "Supreme Director Console", defaultIcon = Icons.Default.AutoAwesome)

    // API Key Sentinel & Autonomous Direct Video Generation Engine
    object ApiKeySentinelVideo : Screen(route = "api_key_sentinel_video", title = "Key Guardian & Direct Video", defaultIcon = Icons.Default.VpnKey)

    // Phase 2 Dedicated Engines
    object StoryGenerator : Screen(route = "story_generator_studio", title = "AI Story Generator", defaultIcon = Icons.Default.AutoStories)
    object ScreenplayEditor : Screen(route = "screenplay_editor_studio", title = "Screenplay Editor", defaultIcon = Icons.Default.Description)
    object DialogueStudio : Screen(route = "dialogue_studio", title = "Hindi Dialogue Studio", defaultIcon = Icons.Default.Forum)
    object CharacterDnaDedicated : Screen(route = "character_dna_engine_studio", title = "Character DNA Studio", defaultIcon = Icons.Default.Fingerprint)
    object StoryboardStudio : Screen(route = "storyboard_studio", title = "Storyboard Studio", defaultIcon = Icons.Default.PhotoLibrary)

    // Phase 3 Dedicated AI Image & Video Studio Destinations
    object ImageStudio : Screen(route = "image_studio_screen", title = "AI Image Studio", defaultIcon = Icons.Default.Image)
    object VideoStudio : Screen(route = "video_studio_screen", title = "AI Video Studio", defaultIcon = Icons.Default.MovieCreation)
    object ModelSelection : Screen(route = "model_selection_screen", title = "Model Selection", defaultIcon = Icons.Default.Hub)
    object ProviderConfiguration : Screen(route = "provider_config_screen", title = "Provider Configuration", defaultIcon = Icons.Default.Settings)
    object GenerationQueue : Screen(route = "generation_queue_screen", title = "Generation Queue", defaultIcon = Icons.Default.Schedule)
    object GenerationHistory : Screen(route = "generation_history_screen", title = "Generation History", defaultIcon = Icons.Default.History)
    object SceneGenerationWorkspace : Screen(route = "scene_workspace_screen", title = "Scene Generation Workspace", defaultIcon = Icons.Default.Theaters)
    object GeneratedAssetsGallery : Screen(route = "assets_gallery_screen", title = "Generated Assets Gallery", defaultIcon = Icons.Default.PhotoLibrary)

    // 20 Independent Supreme Cinema Engine Modules
    object Engine01Director : Screen(route = "engine/01_director", title = "AI Director", engineNumber = 1, defaultIcon = Icons.Default.AutoAwesome)
    object Engine02Story : Screen(route = "engine/02_story", title = "Story Intelligence", engineNumber = 2, defaultIcon = Icons.AutoMirrored.Filled.MenuBook)
    object Engine03Screenplay : Screen(route = "engine/03_screenplay", title = "Screenplay Generator", engineNumber = 3, defaultIcon = Icons.Default.Description)
    object Engine04Dialogue : Screen(route = "engine/04_dialogue", title = "Dialogue Generator", engineNumber = 4, defaultIcon = Icons.Default.Forum)
    object Engine05CharacterDna : Screen(route = "engine/05_character_dna", title = "Character DNA", engineNumber = 5, defaultIcon = Icons.Default.Fingerprint)
    object Engine06CharacterConsistency : Screen(route = "engine/06_character_consistency", title = "Character Consistency", engineNumber = 6, defaultIcon = Icons.Default.Face)
    object Engine07WorldBuilding : Screen(route = "engine/07_world_building", title = "World Building", engineNumber = 7, defaultIcon = Icons.Default.Public)
    object Engine08SceneGenerator : Screen(route = "engine/08_scene_generator", title = "Scene Generator", engineNumber = 8, defaultIcon = Icons.Default.Theaters)
    object Engine09Storyboard : Screen(route = "engine/09_storyboard", title = "Storyboard Generator", engineNumber = 9, defaultIcon = Icons.Default.PhotoLibrary)
    object Engine10Cinematography : Screen(route = "engine/10_cinematography", title = "Cinematography Engine", engineNumber = 10, defaultIcon = Icons.Default.Videocam)
    object Engine11ImageGenerator : Screen(route = "engine/11_image_generator", title = "AI Image Generator", engineNumber = 11, defaultIcon = Icons.Default.Image)
    object Engine12VideoGenerator : Screen(route = "engine/12_video_generator", title = "AI Video Generator", engineNumber = 12, defaultIcon = Icons.Default.MovieCreation)
    object Engine13VoiceGenerator : Screen(route = "engine/13_voice_generator", title = "Voice Generator", engineNumber = 13, defaultIcon = Icons.Default.Mic)
    object Engine14LipSync : Screen(route = "engine/14_lip_sync", title = "Lip Sync Engine", engineNumber = 14, defaultIcon = Icons.Default.RecordVoiceOver)
    object Engine15MusicComposer : Screen(route = "engine/15_music_composer", title = "Music Composer", engineNumber = 15, defaultIcon = Icons.Default.MusicNote)
    object Engine16SoundDesign : Screen(route = "engine/16_sound_design", title = "Sound Design", engineNumber = 16, defaultIcon = Icons.AutoMirrored.Filled.VolumeUp)
    object Engine17VfxEngine : Screen(route = "engine/17_vfx_engine", title = "VFX Engine", engineNumber = 17, defaultIcon = Icons.Default.BlurOn)
    object Engine18Continuity : Screen(route = "engine/18_continuity", title = "Continuity Engine", engineNumber = 18, defaultIcon = Icons.Default.VerifiedUser)
    object Engine19FilmEditor : Screen(route = "engine/19_film_editor", title = "Automatic Film Editor", engineNumber = 19, defaultIcon = Icons.Default.MovieFilter)
    object Engine20CinemaRendering : Screen(route = "engine/20_cinema_rendering", title = "Cinema Rendering Engine", engineNumber = 20, defaultIcon = Icons.Default.HighQuality)

    companion object {
        val ALL_20_ENGINES = listOf(
            Engine01Director,
            Engine02Story,
            Engine03Screenplay,
            Engine04Dialogue,
            Engine05CharacterDna,
            Engine06CharacterConsistency,
            Engine07WorldBuilding,
            Engine08SceneGenerator,
            Engine09Storyboard,
            Engine10Cinematography,
            Engine11ImageGenerator,
            Engine12VideoGenerator,
            Engine13VoiceGenerator,
            Engine14LipSync,
            Engine15MusicComposer,
            Engine16SoundDesign,
            Engine17VfxEngine,
            Engine18Continuity,
            Engine19FilmEditor,
            Engine20CinemaRendering
        )

        fun fromEngineNumber(number: Int): Screen {
            return ALL_20_ENGINES.find { it.engineNumber == number } ?: Engine01Director
        }

        fun fromRoute(route: String?): Screen {
            return (ALL_20_ENGINES + listOf(
                Dashboard, SupremeEnginesHub, OneClickStudio, ProductionManager, AiDirectorStudio,
                FilmEditor, TimelineEditor, CommandCenter, AiModelsHub, CharacterDnaStudio,
                MyProjectsVault, CensorCertificate, DistributionPublish, SensorSelfHealing,
                StoryGenerator, ScreenplayEditor, DialogueStudio, CharacterDnaDedicated, StoryboardStudio,
                ImageStudio, VideoStudio, ModelSelection, ProviderConfiguration,
                GenerationQueue, GenerationHistory, SceneGenerationWorkspace, GeneratedAssetsGallery,
                DiagnosticReport, ProductionDashboard, ApiDashboard, EngineTelemetry, ExportPresets, ProjectDashboard, ScriptToCinema,
                Onboarding, Auth, UserProfile, Subscriptions, AdminDashboard, PrivacyTerms, About,
                AiDirectorConsole, ApiKeySentinelVideo, ProductionControlCenter, CreativeControlRoom, MasterControlEcosystem, CinemaEngineRegistry,
                VisualProductionStudio, CharacterConsistencyHub, StoryToMovieStudio, VoiceLipSyncControlRoom, MusicSoundStudio, VfxControlRoom, PostProductionStudio, AiColorGrade, ProjectGallery, TemplateGallery, Phase23VideoEngine, Phase24AudioEngine, Phase25MovieOrchestrator, GlobalPartnershipCenter, MarketingRevenueCenter, AiCeoCommandCenter, RealWorldOperationsCenter, MayaviCinemaEcosystem, SelfEvolvingIntelligence, MayaviDigitalIntelligence, SupremeMovieStudio, PaAbXstreemOtt, EmpireOs, SupremeAiCeo, SerialTvNetwork, GpuGrantsCenter, FinanceCeoCenter, AiCompanyBrain, GlobalPremiereCenter, GlobalInfraCenter, LegalMayaviStudio, ZeroCostGenius, AutonomousQaCenter, MayaviTestingEcosystem, MissUTooXOtt, MovieTransformationStudio, SupremeSamyamBrain, AdyaSongsStudio, MultilingualCaptionEngine, AndroidWorkstation, SupremeCeo24Hub, DramaMakerStudio
            )).find { it.route == route } ?: Dashboard
        }
    }
}
