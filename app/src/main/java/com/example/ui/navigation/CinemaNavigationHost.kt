package com.example.ui.navigation

import androidx.compose.animation.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.screens.*

/**
 * CinemaNavigationHost
 *
 * Dedicated Navigation Host composable managing routes between core Studio destinations
 * and all 20 Supreme Cinema Engine modules. Supports type-safe state transitions,
 * predictive back-handling, and centralized screen rendering.
 */
@Composable
fun CinemaNavigationHost(
    viewModel: CinemaStudioViewModel,
    currentScreen: AppScreen,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize()
    ) {
        when (currentScreen) {
            AppScreen.DASHBOARD -> {
                CinematicDashboard(viewModel = viewModel)
            }
            AppScreen.SUPREME_ENGINES -> {
                SupremeCinemaEnginesScreen(viewModel = viewModel)
            }
            AppScreen.ONE_CLICK_STUDIO -> {
                OneClickMovieStudioScreen(viewModel = viewModel)
            }
            AppScreen.AI_STUDIO -> {
                WorldClassAiStudioScreen(viewModel = viewModel)
            }
            AppScreen.EDITOR -> {
                AdyaProStudioScreen(viewModel = viewModel)
            }
            AppScreen.TIMELINE_EDITOR -> {
                TimelineEditorScreen(viewModel = viewModel)
            }
            AppScreen.COMMAND_CENTER -> {
                AdyaCommandCenterScreen(viewModel = viewModel)
            }
            AppScreen.AI_MODELS_HUB -> {
                AiModelsHubScreen(viewModel = viewModel)
            }
            AppScreen.CHARACTERS -> {
                CharacterSwapScreen(viewModel = viewModel)
            }
            AppScreen.MY_PROJECTS -> {
                MyProjectsScreen(viewModel = viewModel)
            }
            AppScreen.CENSOR -> {
                CensorCertificateScreen(viewModel = viewModel)
            }
            AppScreen.DISTRIBUTION -> {
                DistributionPublishScreen(viewModel = viewModel)
            }
            AppScreen.SHIELD -> {
                SelfHealingScreen(viewModel = viewModel)
            }
            AppScreen.STORY_GENERATOR -> {
                StoryGeneratorScreen(viewModel = viewModel)
            }
            AppScreen.SCREENPLAY_EDITOR -> {
                ScreenplayEditorScreen(viewModel = viewModel)
            }
            AppScreen.DIALOGUE_STUDIO -> {
                DialogueStudioScreen(viewModel = viewModel)
            }
            AppScreen.CHARACTER_DNA_STUDIO -> {
                CharacterDnaStudioScreen(viewModel = viewModel)
            }
            AppScreen.STORYBOARD_STUDIO -> {
                StoryboardStudioScreen(viewModel = viewModel)
            }
            AppScreen.IMAGE_STUDIO -> {
                AiImageStudioScreen(viewModel = viewModel)
            }
            AppScreen.VIDEO_STUDIO -> {
                AiVideoStudioScreen(viewModel = viewModel)
            }
            AppScreen.MODEL_SELECTION -> {
                ModelSelectionScreen(viewModel = viewModel)
            }
            AppScreen.PROVIDER_CONFIGURATION -> {
                ProviderConfigurationScreen(viewModel = viewModel)
            }
            AppScreen.GENERATION_QUEUE -> {
                GenerationQueueScreen(viewModel = viewModel)
            }
            AppScreen.GENERATION_HISTORY -> {
                GenerationHistoryScreen(viewModel = viewModel)
            }
            AppScreen.SCENE_GENERATION_WORKSPACE -> {
                SceneGenerationWorkspaceScreen(viewModel = viewModel)
            }
            AppScreen.GENERATED_ASSETS_GALLERY -> {
                GeneratedAssetsGalleryScreen(viewModel = viewModel)
            }
            AppScreen.PRODUCTION_MANAGER -> {
                MovieProductionManagerScreen(viewModel = viewModel)
            }
            AppScreen.DIAGNOSTIC_REPORT -> {
                DiagnosticReportScreen(cinemaStudioViewModel = viewModel)
            }
            AppScreen.PRODUCTION_DASHBOARD -> {
                ProductionDashboardScreen(cinemaStudioViewModel = viewModel)
            }
            AppScreen.API_DASHBOARD -> {
                ApiDashboardScreen(cinemaStudioViewModel = viewModel)
            }
            AppScreen.ONBOARDING -> {
                OnboardingScreen(viewModel = viewModel)
            }
            AppScreen.AUTH -> {
                AuthScreen(viewModel = viewModel)
            }
            AppScreen.USER_DASHBOARD -> {
                UserDashboardScreen(viewModel = viewModel)
            }
            AppScreen.SUBSCRIPTION -> {
                SubscriptionScreen(viewModel = viewModel)
            }
            AppScreen.ADMIN_DASHBOARD -> {
                AdminDashboardScreen(viewModel = viewModel)
            }
            AppScreen.PRIVACY_TERMS -> {
                PrivacyTermsScreen(viewModel = viewModel)
            }
            AppScreen.ABOUT_APP -> {
                AboutAppScreen(viewModel = viewModel)
            }
            AppScreen.AI_DIRECTOR_CONSOLE -> {
                AiDirectorConsoleScreen(viewModel = viewModel)
            }
            AppScreen.API_KEY_SENTINEL_VIDEO -> {
                ApiKeySentinelVideoScreen(viewModel = viewModel)
            }
            AppScreen.ENGINE_TELEMETRY -> {
                EngineTelemetryDashboardScreen(
                    engineController = viewModel.engineController,
                    viewModel = viewModel
                )
            }
            AppScreen.EXPORT_PRESETS -> {
                CinemaExportPresetsScreen(viewModel = viewModel)
            }
            AppScreen.PROJECT_DASHBOARD -> {
                ProjectDashboardScreen(viewModel = viewModel)
            }
            AppScreen.SCRIPT_TO_CINEMA -> {
                ScriptToCinemaScreen(viewModel = viewModel)
            }
            AppScreen.PRODUCTION_CONTROL_CENTER -> {
                ProductionControlCenterScreen(viewModel = viewModel)
            }
            AppScreen.CREATIVE_CONTROL_ROOM -> {
                CreativeControlRoomScreen(viewModel = viewModel)
            }
            AppScreen.MASTER_CONTROL_ECOSYSTEM -> {
                MasterControlEcosystemScreen(viewModel = viewModel)
            }
            AppScreen.CINEMA_ENGINE_REGISTRY -> {
                com.example.ui.components.CinemaEngineRegistryScreen(viewModel = viewModel)
            }
            AppScreen.VISUAL_PRODUCTION_STUDIO -> {
                VisualProductionStudioScreen(viewModel = viewModel)
            }
            AppScreen.CHARACTER_CONSISTENCY_HUB -> {
                CharacterConsistencyHubScreen(viewModel = viewModel)
            }
            AppScreen.STORY_TO_MOVIE_STUDIO -> {
                StoryToMovieStudioScreen(viewModel = viewModel)
            }
            AppScreen.VOICE_LIPSYNC_CONTROL_ROOM -> {
                VoiceLipSyncControlRoomScreen(viewModel = viewModel)
            }
            AppScreen.MUSIC_SOUND_STUDIO -> {
                MusicSoundStudioScreen(viewModel = viewModel)
            }
            AppScreen.VFX_CONTROL_ROOM -> {
                VfxControlRoomScreen(viewModel = viewModel)
            }
            AppScreen.POST_PRODUCTION_STUDIO -> {
                PostProductionStudioScreen(viewModel = viewModel)
            }
            AppScreen.ENGINE_07_WORLD_BUILDING -> {
                Engine07WorldBuildingScreen(viewModel = viewModel)
            }
            AppScreen.AI_COLOR_GRADE -> {
                AiCinematicColorGradeScreen(viewModel = viewModel)
            }
            AppScreen.PROJECT_GALLERY -> {
                ProjectGalleryScreen(viewModel = viewModel)
            }
            AppScreen.TEMPLATE_GALLERY -> {
                TemplateGalleryScreen(viewModel = viewModel)
            }
            AppScreen.PHASE23_VIDEO_ENGINE -> {
                Phase23VideoStudioScreen(viewModel = viewModel)
            }
            AppScreen.PHASE24_AUDIO_ENGINE -> {
                Phase24AudioStudioScreen(viewModel = viewModel)
            }
            AppScreen.PHASE25_MOVIE_ORCHESTRATOR -> {
                Phase25MovieOrchestratorScreen(
                    projectId = viewModel.currentProjectId.value,
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenAudioStudio = { viewModel.navigateTo(AppScreen.PHASE24_AUDIO_ENGINE) },
                    onOpenFilmEditor = { viewModel.navigateTo(AppScreen.EDITOR) },
                    onOpenCharacterStudio = { viewModel.navigateTo(AppScreen.CHARACTER_CONSISTENCY_HUB) },
                    onOpenVideoStudio = { viewModel.navigateTo(AppScreen.PHASE23_VIDEO_ENGINE) }
                )
            }
            AppScreen.GLOBAL_PARTNERSHIP_CENTER -> {
                GlobalPartnershipCenterScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) }
                )
            }
            AppScreen.MARKETING_REVENUE_CENTER -> {
                MarketingRevenueCenterScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenAiCeoCenter = { viewModel.navigateTo(AppScreen.AI_CEO_COMMAND_CENTER) }
                )
            }
            AppScreen.AI_CEO_COMMAND_CENTER -> {
                AiCeoCommandCenterScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenMarketingCenter = { viewModel.navigateTo(AppScreen.MARKETING_REVENUE_CENTER) },
                    onOpenPartnershipCenter = { viewModel.navigateTo(AppScreen.GLOBAL_PARTNERSHIP_CENTER) },
                    onOpenRealWorldOps = { viewModel.navigateTo(AppScreen.REAL_WORLD_OPERATIONS_CENTER) }
                )
            }
            AppScreen.REAL_WORLD_OPERATIONS_CENTER -> {
                RealWorldOperationsCenterScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenAiCeoCenter = { viewModel.navigateTo(AppScreen.AI_CEO_COMMAND_CENTER) }
                )
            }
            AppScreen.MAYAVI_CINEMA_ECOSYSTEM -> {
                MayaviCinemaEcosystemScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenSelfEvolving = { viewModel.navigateTo(AppScreen.SELF_EVOLVING_INTELLIGENCE) },
                    onOpenStudioRoute = { key ->
                        when (key) {
                            "STORY" -> viewModel.navigateTo(AppScreen.STORY_TO_MOVIE_STUDIO)
                            "CHARACTER_DNA" -> viewModel.navigateTo(AppScreen.CHARACTER_CONSISTENCY_HUB)
                            "STORYBOARD" -> viewModel.navigateTo(AppScreen.STORYBOARD_STUDIO)
                            "VIDEO" -> viewModel.navigateTo(AppScreen.PHASE23_VIDEO_ENGINE)
                            "AUDIO" -> viewModel.navigateTo(AppScreen.PHASE24_AUDIO_ENGINE)
                            "VFX" -> viewModel.navigateTo(AppScreen.VFX_CONTROL_ROOM)
                            "EDITOR" -> viewModel.navigateTo(AppScreen.EDITOR)
                            "EXPORT" -> viewModel.navigateTo(AppScreen.POST_PRODUCTION_STUDIO)
                            else -> viewModel.navigateTo(AppScreen.DASHBOARD)
                        }
                    }
                )
            }
            AppScreen.SELF_EVOLVING_INTELLIGENCE -> {
                SelfEvolvingIntelligenceScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenMayaviEcosystem = { viewModel.navigateTo(AppScreen.MAYAVI_CINEMA_ECOSYSTEM) }
                )
            }
            AppScreen.MAYAVI_DIGITAL_INTELLIGENCE -> {
                MayaviDigitalIntelScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenAiCeo = { viewModel.navigateTo(AppScreen.AI_CEO_COMMAND_CENTER) },
                    onOpenSelfEvolve = { viewModel.navigateTo(AppScreen.SELF_EVOLVING_INTELLIGENCE) },
                    onOpenMayaviCinema = { viewModel.navigateTo(AppScreen.MAYAVI_CINEMA_ECOSYSTEM) }
                )
            }
            AppScreen.SUPREME_MOVIE_STUDIO -> {
                Phase39SupremeStudioScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenStudioRoute = { key ->
                        when (key) {
                            "AI_CEO" -> viewModel.navigateTo(AppScreen.AI_CEO_COMMAND_CENTER)
                            "STORY" -> viewModel.navigateTo(AppScreen.STORY_TO_MOVIE_STUDIO)
                            "CHARACTER_DNA", "COSTUME" -> viewModel.navigateTo(AppScreen.CHARACTER_CONSISTENCY_HUB)
                            "STORYBOARD" -> viewModel.navigateTo(AppScreen.STORYBOARD_STUDIO)
                            "CINEMATOGRAPHY" -> viewModel.navigateTo(AppScreen.VISUAL_PRODUCTION_STUDIO)
                            "VIDEO" -> viewModel.navigateTo(AppScreen.PHASE23_VIDEO_ENGINE)
                            "AUDIO" -> viewModel.navigateTo(AppScreen.PHASE24_AUDIO_ENGINE)
                            "VFX" -> viewModel.navigateTo(AppScreen.VFX_CONTROL_ROOM)
                            "EDITOR" -> viewModel.navigateTo(AppScreen.EDITOR)
                            "RENDER" -> viewModel.navigateTo(AppScreen.POST_PRODUCTION_STUDIO)
                            "RESEARCH_LAB" -> viewModel.navigateTo(AppScreen.MAYAVI_DIGITAL_INTELLIGENCE)
                            else -> viewModel.navigateTo(AppScreen.DASHBOARD)
                        }
                    }
                )
            }
            AppScreen.PAABXSTREEM_OTT -> {
                Phase40PaAbXstreemScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenStudioRoute = { key ->
                        viewModel.navigateTo(CinemaRouteMapper.resolvePaAbXstreemRoute(key))
                    }
                )
            }
            AppScreen.EMPIRE_OS -> {
                Phase41EmpireOsScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenStudioRoute = { key ->
                        when (key) {
                            "AI_CEO" -> viewModel.navigateTo(AppScreen.AI_CEO_COMMAND_CENTER)
                            "SUPREME_STUDIO" -> viewModel.navigateTo(AppScreen.SUPREME_MOVIE_STUDIO)
                            "PAABXSTREEM_OTT" -> viewModel.navigateTo(AppScreen.PAABXSTREEM_OTT)
                            "MARKETING_REVENUE" -> viewModel.navigateTo(AppScreen.MARKETING_REVENUE_CENTER)
                            "SELF_EVOLVING_AI" -> viewModel.navigateTo(AppScreen.SELF_EVOLVING_INTELLIGENCE)
                            "MAYAVI_DIGITAL_INTEL" -> viewModel.navigateTo(AppScreen.MAYAVI_DIGITAL_INTELLIGENCE)
                            "CHARACTER_DNA" -> viewModel.navigateTo(AppScreen.CHARACTER_CONSISTENCY_HUB)
                            "VIDEO_ENGINE" -> viewModel.navigateTo(AppScreen.PHASE23_VIDEO_ENGINE)
                            "FILM_EDITOR" -> viewModel.navigateTo(AppScreen.EDITOR)
                            else -> viewModel.navigateTo(AppScreen.EMPIRE_OS)
                        }
                    }
                )
            }
            AppScreen.SUPREME_AI_CEO -> {
                Phase42SupremeAiCeoScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenRoute = { key ->
                        viewModel.navigateTo(CinemaRouteMapper.resolveSupremeAiCeoRoute(key))
                    }
                )
            }
            AppScreen.SERIAL_TV_NETWORK -> {
                Phase43SerialNetworkScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenRoute = { key ->
                        when (key) {
                            "SUPREME_AI_CEO" -> viewModel.navigateTo(AppScreen.SUPREME_AI_CEO)
                            "PAABXSTREEM_OTT" -> viewModel.navigateTo(AppScreen.PAABXSTREEM_OTT)
                            "EMPIRE_OS" -> viewModel.navigateTo(AppScreen.EMPIRE_OS)
                            else -> viewModel.navigateTo(AppScreen.SERIAL_TV_NETWORK)
                        }
                    }
                )
            }
            AppScreen.GPU_GRANTS_CENTER -> {
                Phase45GpuGrantsScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenRoute = { key ->
                        when (key) {
                            "FINANCE_CEO" -> viewModel.navigateTo(AppScreen.FINANCE_CEO_CENTER)
                            "AI_COMPANY_BRAIN" -> viewModel.navigateTo(AppScreen.AI_COMPANY_BRAIN)
                            else -> viewModel.navigateTo(AppScreen.GPU_GRANTS_CENTER)
                        }
                    }
                )
            }
            AppScreen.FINANCE_CEO_CENTER -> {
                Phase47FinanceScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenRoute = { key ->
                        viewModel.navigateTo(CinemaRouteMapper.resolveFinanceCeoRoute(key))
                    }
                )
            }
            AppScreen.AI_COMPANY_BRAIN -> {
                Phase48CompanyBrainScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenRoute = { key ->
                        viewModel.navigateTo(CinemaRouteMapper.resolveCompanyBrainRoute(key))
                    }
                )
            }
            AppScreen.GLOBAL_PREMIERE_CENTER -> {
                Phase49GlobalPremiereScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenRoute = { key ->
                        when (key) {
                            "AI_COMPANY_BRAIN" -> viewModel.navigateTo(AppScreen.AI_COMPANY_BRAIN)
                            "FINANCE_CEO" -> viewModel.navigateTo(AppScreen.FINANCE_CEO_CENTER)
                            "PAABXSTREEM_OTT" -> viewModel.navigateTo(AppScreen.PAABXSTREEM_OTT)
                            "SERIAL_TV_NETWORK" -> viewModel.navigateTo(AppScreen.SERIAL_TV_NETWORK)
                            "GLOBAL_INFRA" -> viewModel.navigateTo(AppScreen.GLOBAL_INFRA_CENTER)
                            else -> viewModel.navigateTo(AppScreen.GLOBAL_PREMIERE_CENTER)
                        }
                    }
                )
            }
            AppScreen.GLOBAL_INFRA_CENTER -> {
                Phase50GlobalInfraScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onNavigateModule = { key ->
                        when (key) {
                            "AI_COMPANY_BRAIN" -> viewModel.navigateTo(AppScreen.AI_COMPANY_BRAIN)
                            "GLOBAL_PREMIERE" -> viewModel.navigateTo(AppScreen.GLOBAL_PREMIERE_CENTER)
                            "FINANCE_CEO" -> viewModel.navigateTo(AppScreen.FINANCE_CEO_CENTER)
                            "GPU_GRANTS" -> viewModel.navigateTo(AppScreen.GPU_GRANTS_CENTER)
                            "LEGAL_MAYAVI" -> viewModel.navigateTo(AppScreen.LEGAL_MAYAVI_STUDIO)
                            else -> viewModel.navigateTo(AppScreen.GLOBAL_INFRA_CENTER)
                        }
                    }
                )
            }
            AppScreen.LEGAL_MAYAVI_STUDIO -> {
                Phase51LegalMayaviScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onNavigateModule = { key ->
                        when (key) {
                            "AI_COMPANY_BRAIN" -> viewModel.navigateTo(AppScreen.AI_COMPANY_BRAIN)
                            "GLOBAL_INFRA" -> viewModel.navigateTo(AppScreen.GLOBAL_INFRA_CENTER)
                            "GLOBAL_PREMIERE" -> viewModel.navigateTo(AppScreen.GLOBAL_PREMIERE_CENTER)
                            "FINANCE_CEO" -> viewModel.navigateTo(AppScreen.FINANCE_CEO_CENTER)
                            "ZERO_COST_GENIUS" -> viewModel.navigateTo(AppScreen.ZERO_COST_GENIUS)
                            else -> viewModel.navigateTo(AppScreen.LEGAL_MAYAVI_STUDIO)
                        }
                    }
                )
            }
            AppScreen.ZERO_COST_GENIUS -> {
                Phase52ZeroCostGeniusScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) }
                )
            }
            AppScreen.AUTONOMOUS_QA_CENTER -> {
                Phase54AutonomousQaScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenMovieOrchestrator = { viewModel.navigateTo(AppScreen.PHASE25_MOVIE_ORCHESTRATOR) },
                    onOpenAiCeo = { viewModel.navigateTo(AppScreen.SUPREME_AI_CEO) }
                )
            }
            AppScreen.MAYAVI_TESTING_ECOSYSTEM -> {
                Phase55MayaviTestingScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenMovieOrchestrator = { viewModel.navigateTo(AppScreen.PHASE25_MOVIE_ORCHESTRATOR) },
                    onOpenMultiDeviceQa54 = { viewModel.navigateTo(AppScreen.AUTONOMOUS_QA_CENTER) },
                    onOpenAiCeo = { viewModel.navigateTo(AppScreen.SUPREME_AI_CEO) }
                )
            }
            AppScreen.MISS_U_TOO_X_OTT -> {
                MissUTooXOttScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenStudioRoute = { key ->
                        when (key) {
                            "SUPREME_AI_CEO" -> viewModel.navigateTo(AppScreen.SUPREME_AI_CEO)
                            "STORY_TO_MOVIE_STUDIO" -> viewModel.navigateTo(AppScreen.STORY_TO_MOVIE_STUDIO)
                            "PHASE23_VIDEO_ENGINE" -> viewModel.navigateTo(AppScreen.PHASE23_VIDEO_ENGINE)
                            "VISUAL_PRODUCTION_STUDIO" -> viewModel.navigateTo(AppScreen.VISUAL_PRODUCTION_STUDIO)
                            "VFX_CONTROL_ROOM" -> viewModel.navigateTo(AppScreen.VFX_CONTROL_ROOM)
                            "POST_PRODUCTION_STUDIO" -> viewModel.navigateTo(AppScreen.POST_PRODUCTION_STUDIO)
                            "AUTONOMOUS_QA_CENTER" -> viewModel.navigateTo(AppScreen.AUTONOMOUS_QA_CENTER)
                            "LEGAL_MAYAVI_STUDIO" -> viewModel.navigateTo(AppScreen.LEGAL_MAYAVI_STUDIO)
                            "MARKETING_REVENUE_CENTER" -> viewModel.navigateTo(AppScreen.MARKETING_REVENUE_CENTER)
                            "FINANCE_CEO_CENTER" -> viewModel.navigateTo(AppScreen.FINANCE_CEO_CENTER)
                            "GLOBAL_PREMIERE_CENTER" -> viewModel.navigateTo(AppScreen.GLOBAL_PREMIERE_CENTER)
                            "MOVIE_TRANSFORMATION_STUDIO" -> viewModel.navigateTo(AppScreen.MOVIE_TRANSFORMATION_STUDIO)
                            "SUPREME_SAMYAM_BRAIN" -> viewModel.navigateTo(AppScreen.SUPREME_SAMYAM_BRAIN)
                            else -> viewModel.navigateTo(AppScreen.MISS_U_TOO_X_OTT)
                        }
                    }
                )
            }
            AppScreen.MOVIE_TRANSFORMATION_STUDIO -> {
                com.example.ui.screens.movietransform73.MovieTransformationStudioScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenStudioRoute = { key ->
                        when (key) {
                            "CHARACTER_DNA" -> viewModel.navigateTo(AppScreen.CHARACTER_CONSISTENCY_HUB)
                            "VOICE_LIPSYNC" -> viewModel.navigateTo(AppScreen.VOICE_LIPSYNC_CONTROL_ROOM)
                            "VFX_ROOM" -> viewModel.navigateTo(AppScreen.VFX_CONTROL_ROOM)
                            "AUDIO_ENGINE" -> viewModel.navigateTo(AppScreen.PHASE24_AUDIO_ENGINE)
                            "AI_COLOR_GRADE" -> viewModel.navigateTo(AppScreen.AI_COLOR_GRADE)
                            "FILM_EDITOR" -> viewModel.navigateTo(AppScreen.EDITOR)
                            else -> viewModel.navigateTo(AppScreen.MOVIE_TRANSFORMATION_STUDIO)
                        }
                    }
                )
            }
            AppScreen.SUPREME_SAMYAM_BRAIN -> {
                com.example.ui.screens.samyambrain.SupremeSamyamBrainScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenStudioRoute = { key ->
                        viewModel.navigateTo(CinemaRouteMapper.resolveSupremeAiCeoRoute(key))
                    }
                )
            }
            AppScreen.ADYA_SONGS_STUDIO -> {
                com.example.ui.screens.songs78.AdyaSongsStudioScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenCinemaVideoStudio = { viewModel.navigateTo(AppScreen.VIDEO_STUDIO) }
                )
            }
            AppScreen.MULTILINGUAL_CAPTION_ENGINE -> {
                com.example.ui.screens.captions77.MultilingualCaptionEngineScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) }
                )
            }
            AppScreen.ANDROID_WORKSTATION -> {
                com.example.ui.screens.workstation.AndroidWorkstationScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenSongsStudio = { viewModel.navigateTo(AppScreen.ADYA_SONGS_STUDIO) },
                    onOpenCaptionsStudio = { viewModel.navigateTo(AppScreen.MULTILINGUAL_CAPTION_ENGINE) },
                    onOpenVideoStudio = { viewModel.navigateTo(AppScreen.VIDEO_STUDIO) }
                )
            }
            AppScreen.SUPREME_CEO_24_HUB -> {
                com.example.ui.screens.ceo79.SupremeCeo24Screen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenSongsStudio = { viewModel.navigateTo(AppScreen.ADYA_SONGS_STUDIO) },
                    onOpenCaptionsStudio = { viewModel.navigateTo(AppScreen.MULTILINGUAL_CAPTION_ENGINE) },
                    onOpenWorkstation = { viewModel.navigateTo(AppScreen.ANDROID_WORKSTATION) },
                    onOpenVideoStudio = { viewModel.navigateTo(AppScreen.VIDEO_STUDIO) }
                )
            }
            AppScreen.DRAMA_MAKER_STUDIO -> {
                com.example.ui.screens.drama80.DramaMakerScreen(
                    onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onOpenStoryboard = { viewModel.navigateTo(AppScreen.STORYBOARD_STUDIO) },
                    onOpenVideoStudio = { viewModel.navigateTo(AppScreen.VIDEO_STUDIO) },
                    onOpenSongsStudio = { viewModel.navigateTo(AppScreen.ADYA_SONGS_STUDIO) },
                    onOpenFilmEditor = { viewModel.navigateTo(AppScreen.EDITOR) }
                )
            }
        }
    }
}
