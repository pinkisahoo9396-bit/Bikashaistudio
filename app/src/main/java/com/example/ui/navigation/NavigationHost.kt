package com.example.ui.navigation

import androidx.compose.animation.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.ui.CinemaStudioViewModel
import com.example.ui.screens.*

/**
 * NavigationHost
 *
 * Primary Jetpack Compose Navigation Host component utilizing NavHost and the
 * Screen sealed class to manage routing across all 20 Supreme Cinema Engine modules
 * and primary Hollywood production studio screens.
 */
@Composable
fun NavigationHost(
    navController: NavHostController,
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier,
    startDestination: String = Screen.Dashboard.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier.fillMaxSize()
    ) {
        // --- Core Studio Workspaces ---
        composable(Screen.Dashboard.route) {
            CinematicDashboard(viewModel = viewModel)
        }

        composable(Screen.SupremeEnginesHub.route) {
            SupremeCinemaEnginesScreen(viewModel = viewModel)
        }

        composable(Screen.OneClickStudio.route) {
            OneClickMovieStudioScreen(viewModel = viewModel)
        }

        composable(Screen.AiDirectorStudio.route) {
            WorldClassAiStudioScreen(viewModel = viewModel)
        }

        composable(Screen.FilmEditor.route) {
            AdyaProStudioScreen(viewModel = viewModel)
        }

        composable(Screen.TimelineEditor.route) {
            TimelineEditorScreen(viewModel = viewModel)
        }

        composable(Screen.CommandCenter.route) {
            AdyaCommandCenterScreen(viewModel = viewModel)
        }

        composable(Screen.AiModelsHub.route) {
            AiModelsHubScreen(viewModel = viewModel)
        }

        composable(Screen.CharacterDnaStudio.route) {
            CharacterSwapScreen(viewModel = viewModel)
        }

        composable(Screen.MyProjectsVault.route) {
            MyProjectsScreen(viewModel = viewModel)
        }

        composable(Screen.CensorCertificate.route) {
            CensorCertificateScreen(viewModel = viewModel)
        }

        composable(Screen.DistributionPublish.route) {
            DistributionPublishScreen(viewModel = viewModel)
        }

        composable(Screen.SensorSelfHealing.route) {
            SelfHealingScreen(viewModel = viewModel)
        }

        composable(Screen.ProductionManager.route) {
            MovieProductionManagerScreen(viewModel = viewModel)
        }

        composable(Screen.DiagnosticReport.route) {
            DiagnosticReportScreen(cinemaStudioViewModel = viewModel)
        }

        composable(Screen.ProductionDashboard.route) {
            ProductionDashboardScreen(cinemaStudioViewModel = viewModel)
        }

        composable(Screen.ApiDashboard.route) {
            ApiDashboardScreen(cinemaStudioViewModel = viewModel)
        }

        composable(Screen.EngineTelemetry.route) {
            EngineTelemetryDashboardScreen(
                engineController = viewModel.engineController,
                viewModel = viewModel
            )
        }

        composable(Screen.ExportPresets.route) {
            CinemaExportPresetsScreen(viewModel = viewModel)
        }

        composable(Screen.ProjectDashboard.route) {
            ProjectDashboardScreen(viewModel = viewModel)
        }

        composable(Screen.ScriptToCinema.route) {
            ScriptToCinemaScreen(viewModel = viewModel)
        }

        composable(Screen.ProductionControlCenter.route) {
            ProductionControlCenterScreen(viewModel = viewModel)
        }

        composable(Screen.CreativeControlRoom.route) {
            CreativeControlRoomScreen(viewModel = viewModel)
        }

        composable(Screen.MasterControlEcosystem.route) {
            MasterControlEcosystemScreen(viewModel = viewModel)
        }

        composable(Screen.CinemaEngineRegistry.route) {
            com.example.ui.components.CinemaEngineRegistryScreen(viewModel = viewModel)
        }

        composable(Screen.VisualProductionStudio.route) {
            VisualProductionStudioScreen(viewModel = viewModel)
        }

        composable(Screen.CharacterConsistencyHub.route) {
            CharacterConsistencyHubScreen(viewModel = viewModel)
        }

        composable(Screen.StoryToMovieStudio.route) {
            StoryToMovieStudioScreen(viewModel = viewModel)
        }

        composable(Screen.VoiceLipSyncControlRoom.route) {
            VoiceLipSyncControlRoomScreen(viewModel = viewModel)
        }

        composable(Screen.MusicSoundStudio.route) {
            MusicSoundStudioScreen(viewModel = viewModel)
        }

        composable(Screen.VfxControlRoom.route) {
            VfxControlRoomScreen(viewModel = viewModel)
        }

        composable(Screen.PostProductionStudio.route) {
            PostProductionStudioScreen(viewModel = viewModel)
        }

        composable(Screen.AiColorGrade.route) {
            AiCinematicColorGradeScreen(viewModel = viewModel)
        }

        composable(Screen.ProjectGallery.route) {
            ProjectGalleryScreen(viewModel = viewModel)
        }

        composable(Screen.TemplateGallery.route) {
            TemplateGalleryScreen(viewModel = viewModel)
        }

        composable(Screen.Phase23VideoEngine.route) {
            Phase23VideoStudioScreen(viewModel = viewModel)
        }

        composable(Screen.Phase24AudioEngine.route) {
            Phase24AudioStudioScreen(viewModel = viewModel)
        }

        composable(Screen.Phase25MovieOrchestrator.route) {
            Phase25MovieOrchestratorScreen(
                projectId = viewModel.currentProjectId.value,
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenAudioStudio = { viewModel.navigateTo(com.example.ui.AppScreen.PHASE24_AUDIO_ENGINE) },
                onOpenFilmEditor = { viewModel.navigateTo(com.example.ui.AppScreen.EDITOR) },
                onOpenCharacterStudio = { viewModel.navigateTo(com.example.ui.AppScreen.CHARACTER_CONSISTENCY_HUB) },
                onOpenVideoStudio = { viewModel.navigateTo(com.example.ui.AppScreen.PHASE23_VIDEO_ENGINE) }
            )
        }

        composable(Screen.GlobalPartnershipCenter.route) {
            GlobalPartnershipCenterScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                }
            )
        }

        composable(Screen.MarketingRevenueCenter.route) {
            MarketingRevenueCenterScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenAiCeoCenter = {
                    viewModel.navigateTo(com.example.ui.AppScreen.AI_CEO_COMMAND_CENTER)
                }
            )
        }

        composable(Screen.AiCeoCommandCenter.route) {
            AiCeoCommandCenterScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenMarketingCenter = {
                    viewModel.navigateTo(com.example.ui.AppScreen.MARKETING_REVENUE_CENTER)
                },
                onOpenPartnershipCenter = {
                    viewModel.navigateTo(com.example.ui.AppScreen.GLOBAL_PARTNERSHIP_CENTER)
                },
                onOpenRealWorldOps = {
                    viewModel.navigateTo(com.example.ui.AppScreen.REAL_WORLD_OPERATIONS_CENTER)
                }
            )
        }

        composable(Screen.RealWorldOperationsCenter.route) {
            RealWorldOperationsCenterScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenAiCeoCenter = {
                    viewModel.navigateTo(com.example.ui.AppScreen.AI_CEO_COMMAND_CENTER)
                }
            )
        }

        composable(Screen.MayaviCinemaEcosystem.route) {
            MayaviCinemaEcosystemScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenSelfEvolving = {
                    viewModel.navigateTo(com.example.ui.AppScreen.SELF_EVOLVING_INTELLIGENCE)
                },
                onOpenStudioRoute = { key ->
                    val target = when (key) {
                        "STORY" -> com.example.ui.AppScreen.STORY_TO_MOVIE_STUDIO
                        "CHARACTER_DNA" -> com.example.ui.AppScreen.CHARACTER_CONSISTENCY_HUB
                        "STORYBOARD" -> com.example.ui.AppScreen.STORYBOARD_STUDIO
                        "VIDEO" -> com.example.ui.AppScreen.PHASE23_VIDEO_ENGINE
                        "AUDIO" -> com.example.ui.AppScreen.PHASE24_AUDIO_ENGINE
                        "VFX" -> com.example.ui.AppScreen.VFX_CONTROL_ROOM
                        "EDITOR" -> com.example.ui.AppScreen.EDITOR
                        "EXPORT" -> com.example.ui.AppScreen.POST_PRODUCTION_STUDIO
                        else -> com.example.ui.AppScreen.DASHBOARD
                    }
                    viewModel.navigateTo(target)
                }
            )
        }

        composable(Screen.SelfEvolvingIntelligence.route) {
            SelfEvolvingIntelligenceScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenMayaviEcosystem = {
                    viewModel.navigateTo(com.example.ui.AppScreen.MAYAVI_CINEMA_ECOSYSTEM)
                }
            )
        }

        composable(Screen.MayaviDigitalIntelligence.route) {
            MayaviDigitalIntelScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenAiCeo = {
                    viewModel.navigateTo(com.example.ui.AppScreen.AI_CEO_COMMAND_CENTER)
                },
                onOpenSelfEvolve = {
                    viewModel.navigateTo(com.example.ui.AppScreen.SELF_EVOLVING_INTELLIGENCE)
                },
                onOpenMayaviCinema = {
                    viewModel.navigateTo(com.example.ui.AppScreen.MAYAVI_CINEMA_ECOSYSTEM)
                }
            )
        }

        composable(Screen.SupremeMovieStudio.route) {
            Phase39SupremeStudioScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenStudioRoute = { key ->
                    val target = when (key) {
                        "AI_CEO" -> com.example.ui.AppScreen.AI_CEO_COMMAND_CENTER
                        "STORY" -> com.example.ui.AppScreen.STORY_TO_MOVIE_STUDIO
                        "CHARACTER_DNA", "COSTUME" -> com.example.ui.AppScreen.CHARACTER_CONSISTENCY_HUB
                        "STORYBOARD" -> com.example.ui.AppScreen.STORYBOARD_STUDIO
                        "CINEMATOGRAPHY" -> com.example.ui.AppScreen.VISUAL_PRODUCTION_STUDIO
                        "VIDEO" -> com.example.ui.AppScreen.PHASE23_VIDEO_ENGINE
                        "AUDIO" -> com.example.ui.AppScreen.PHASE24_AUDIO_ENGINE
                        "VFX" -> com.example.ui.AppScreen.VFX_CONTROL_ROOM
                        "EDITOR" -> com.example.ui.AppScreen.EDITOR
                        "RENDER" -> com.example.ui.AppScreen.POST_PRODUCTION_STUDIO
                        "RESEARCH_LAB" -> com.example.ui.AppScreen.MAYAVI_DIGITAL_INTELLIGENCE
                        else -> com.example.ui.AppScreen.DASHBOARD
                    }
                    viewModel.navigateTo(target)
                }
            )
        }

        composable(Screen.PaAbXstreemOtt.route) {
            Phase40PaAbXstreemScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenStudioRoute = { key ->
                    viewModel.navigateTo(CinemaRouteMapper.resolvePaAbXstreemRoute(key))
                }
            )
        }

        composable(Screen.EmpireOs.route) {
            Phase41EmpireOsScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenStudioRoute = { key ->
                    val target = when (key) {
                        "AI_CEO" -> com.example.ui.AppScreen.AI_CEO_COMMAND_CENTER
                        "SUPREME_STUDIO" -> com.example.ui.AppScreen.SUPREME_MOVIE_STUDIO
                        "PAABXSTREEM_OTT" -> com.example.ui.AppScreen.PAABXSTREEM_OTT
                        "MARKETING_REVENUE" -> com.example.ui.AppScreen.MARKETING_REVENUE_CENTER
                        "SELF_EVOLVING_AI" -> com.example.ui.AppScreen.SELF_EVOLVING_INTELLIGENCE
                        "MAYAVI_DIGITAL_INTEL" -> com.example.ui.AppScreen.MAYAVI_DIGITAL_INTELLIGENCE
                        "CHARACTER_DNA" -> com.example.ui.AppScreen.CHARACTER_CONSISTENCY_HUB
                        "VIDEO_ENGINE" -> com.example.ui.AppScreen.PHASE23_VIDEO_ENGINE
                        "FILM_EDITOR" -> com.example.ui.AppScreen.EDITOR
                        else -> com.example.ui.AppScreen.EMPIRE_OS
                    }
                    viewModel.navigateTo(target)
                }
            )
        }

        composable(Screen.SupremeAiCeo.route) {
            Phase42SupremeAiCeoScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenRoute = { key ->
                    viewModel.navigateTo(CinemaRouteMapper.resolveSupremeAiCeoRoute(key))
                }
            )
        }

        composable(Screen.SerialTvNetwork.route) {
            Phase43SerialNetworkScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenRoute = { key ->
                    val target = when (key) {
                        "SUPREME_AI_CEO" -> com.example.ui.AppScreen.SUPREME_AI_CEO
                        "PAABXSTREEM_OTT" -> com.example.ui.AppScreen.PAABXSTREEM_OTT
                        "EMPIRE_OS" -> com.example.ui.AppScreen.EMPIRE_OS
                        else -> com.example.ui.AppScreen.SERIAL_TV_NETWORK
                    }
                    viewModel.navigateTo(target)
                }
            )
        }

        composable(Screen.GpuGrantsCenter.route) {
            Phase45GpuGrantsScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenRoute = { key ->
                    val target = when (key) {
                        "FINANCE_CEO" -> com.example.ui.AppScreen.FINANCE_CEO_CENTER
                        "AI_COMPANY_BRAIN" -> com.example.ui.AppScreen.AI_COMPANY_BRAIN
                        else -> com.example.ui.AppScreen.GPU_GRANTS_CENTER
                    }
                    viewModel.navigateTo(target)
                }
            )
        }

        composable(Screen.FinanceCeoCenter.route) {
            Phase47FinanceScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenRoute = { key ->
                    viewModel.navigateTo(CinemaRouteMapper.resolveFinanceCeoRoute(key))
                }
            )
        }

        composable(Screen.AiCompanyBrain.route) {
            Phase48CompanyBrainScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenRoute = { key ->
                    viewModel.navigateTo(CinemaRouteMapper.resolveCompanyBrainRoute(key))
                }
            )
        }

        composable(Screen.GlobalPremiereCenter.route) {
            Phase49GlobalPremiereScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenRoute = { key ->
                    val target = when (key) {
                        "AI_COMPANY_BRAIN" -> com.example.ui.AppScreen.AI_COMPANY_BRAIN
                        "FINANCE_CEO" -> com.example.ui.AppScreen.FINANCE_CEO_CENTER
                        "PAABXSTREEM_OTT" -> com.example.ui.AppScreen.PAABXSTREEM_OTT
                        "SERIAL_TV_NETWORK" -> com.example.ui.AppScreen.SERIAL_TV_NETWORK
                        "GLOBAL_INFRA" -> com.example.ui.AppScreen.GLOBAL_INFRA_CENTER
                        else -> com.example.ui.AppScreen.GLOBAL_PREMIERE_CENTER
                    }
                    viewModel.navigateTo(target)
                }
            )
        }

        composable(Screen.GlobalInfraCenter.route) {
            Phase50GlobalInfraScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onNavigateModule = { key ->
                    val target = when (key) {
                        "AI_COMPANY_BRAIN" -> com.example.ui.AppScreen.AI_COMPANY_BRAIN
                        "GLOBAL_PREMIERE" -> com.example.ui.AppScreen.GLOBAL_PREMIERE_CENTER
                        "FINANCE_CEO" -> com.example.ui.AppScreen.FINANCE_CEO_CENTER
                        "GPU_GRANTS" -> com.example.ui.AppScreen.GPU_GRANTS_CENTER
                        "LEGAL_MAYAVI" -> com.example.ui.AppScreen.LEGAL_MAYAVI_STUDIO
                        else -> com.example.ui.AppScreen.GLOBAL_INFRA_CENTER
                    }
                    viewModel.navigateTo(target)
                }
            )
        }

        composable(Screen.LegalMayaviStudio.route) {
            Phase51LegalMayaviScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onNavigateModule = { key ->
                    val target = when (key) {
                        "AI_COMPANY_BRAIN" -> com.example.ui.AppScreen.AI_COMPANY_BRAIN
                        "GLOBAL_INFRA" -> com.example.ui.AppScreen.GLOBAL_INFRA_CENTER
                        "GLOBAL_PREMIERE" -> com.example.ui.AppScreen.GLOBAL_PREMIERE_CENTER
                        "FINANCE_CEO" -> com.example.ui.AppScreen.FINANCE_CEO_CENTER
                        "ZERO_COST_GENIUS" -> com.example.ui.AppScreen.ZERO_COST_GENIUS
                        else -> com.example.ui.AppScreen.LEGAL_MAYAVI_STUDIO
                    }
                    viewModel.navigateTo(target)
                }
            )
        }

        composable(Screen.ZeroCostGenius.route) {
            Phase52ZeroCostGeniusScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                }
            )
        }

        composable(Screen.AutonomousQaCenter.route) {
            Phase54AutonomousQaScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenMovieOrchestrator = {
                    viewModel.navigateTo(com.example.ui.AppScreen.PHASE25_MOVIE_ORCHESTRATOR)
                },
                onOpenAiCeo = {
                    viewModel.navigateTo(com.example.ui.AppScreen.SUPREME_AI_CEO)
                }
            )
        }

        composable(Screen.MayaviTestingEcosystem.route) {
            Phase55MayaviTestingScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                    }
                },
                onOpenMovieOrchestrator = {
                    viewModel.navigateTo(com.example.ui.AppScreen.PHASE25_MOVIE_ORCHESTRATOR)
                },
                onOpenMultiDeviceQa54 = {
                    viewModel.navigateTo(com.example.ui.AppScreen.AUTONOMOUS_QA_CENTER)
                },
                onOpenAiCeo = {
                    viewModel.navigateTo(com.example.ui.AppScreen.SUPREME_AI_CEO)
                }
            )
        }

        // --- Phase 7 Production Launch, Auth & Subscriptions ---
        composable(Screen.Onboarding.route) {
            OnboardingScreen(viewModel = viewModel)
        }
        composable(Screen.Auth.route) {
            AuthScreen(viewModel = viewModel)
        }
        composable(Screen.UserProfile.route) {
            UserDashboardScreen(viewModel = viewModel)
        }
        composable(Screen.Subscriptions.route) {
            SubscriptionScreen(viewModel = viewModel)
        }
        composable(Screen.AdminDashboard.route) {
            AdminDashboardScreen(viewModel = viewModel)
        }
        composable(Screen.PrivacyTerms.route) {
            PrivacyTermsScreen(viewModel = viewModel)
        }
        composable(Screen.About.route) {
            AboutAppScreen(viewModel = viewModel)
        }
        composable(Screen.AiDirectorConsole.route) {
            AiDirectorConsoleScreen(viewModel = viewModel)
        }
        composable(Screen.ApiKeySentinelVideo.route) {
            ApiKeySentinelVideoScreen(viewModel = viewModel)
        }

        // --- Phase 2 Dedicated Cinema Studio Routes ---
        composable(Screen.StoryGenerator.route) {
            StoryGeneratorScreen(viewModel = viewModel)
        }
        composable(Screen.ScreenplayEditor.route) {
            ScreenplayEditorScreen(viewModel = viewModel)
        }
        composable(Screen.DialogueStudio.route) {
            DialogueStudioScreen(viewModel = viewModel)
        }
        composable(Screen.CharacterDnaDedicated.route) {
            CharacterDnaStudioScreen(viewModel = viewModel)
        }
        composable(Screen.StoryboardStudio.route) {
            StoryboardStudioScreen(viewModel = viewModel)
        }

        // --- Phase 3 Dedicated AI Image & Video Studio Routes ---
        composable(Screen.ImageStudio.route) {
            AiImageStudioScreen(viewModel = viewModel)
        }
        composable(Screen.VideoStudio.route) {
            AiVideoStudioScreen(viewModel = viewModel)
        }
        composable(Screen.ModelSelection.route) {
            ModelSelectionScreen(viewModel = viewModel)
        }
        composable(Screen.ProviderConfiguration.route) {
            ProviderConfigurationScreen(viewModel = viewModel)
        }
        composable(Screen.GenerationQueue.route) {
            GenerationQueueScreen(viewModel = viewModel)
        }
        composable(Screen.GenerationHistory.route) {
            GenerationHistoryScreen(viewModel = viewModel)
        }
        composable(Screen.SceneGenerationWorkspace.route) {
            SceneGenerationWorkspaceScreen(viewModel = viewModel)
        }
        composable(Screen.GeneratedAssetsGallery.route) {
            GeneratedAssetsGalleryScreen(viewModel = viewModel)
        }

        // --- 20 Individual Supreme Cinema Engine Module Routes ---
        composable(Screen.Engine01Director.route) {
            Engine01DirectorScreen(viewModel = viewModel)
        }
        composable(Screen.Engine02Story.route) {
            Engine02StoryScreen(viewModel = viewModel)
        }
        composable(Screen.Engine03Screenplay.route) {
            Engine03ScreenplayScreen(viewModel = viewModel)
        }
        composable(Screen.Engine04Dialogue.route) {
            Engine04DialogueScreen(viewModel = viewModel)
        }
        composable(Screen.Engine05CharacterDna.route) {
            Engine05CharacterDnaScreen(viewModel = viewModel)
        }
        composable(Screen.Engine06CharacterConsistency.route) {
            Engine06CharacterConsistencyScreen(viewModel = viewModel)
        }
        composable(Screen.Engine07WorldBuilding.route) {
            Engine07WorldBuildingScreen(viewModel = viewModel)
        }
        composable(Screen.Engine08SceneGenerator.route) {
            Engine08SceneGeneratorScreen(viewModel = viewModel)
        }
        composable(Screen.Engine09Storyboard.route) {
            Engine09StoryboardScreen(viewModel = viewModel)
        }
        composable(Screen.Engine10Cinematography.route) {
            Engine10CinematographyScreen(viewModel = viewModel)
        }
        composable(Screen.Engine11ImageGenerator.route) {
            Engine11ImageGeneratorScreen(viewModel = viewModel)
        }
        composable(Screen.Engine12VideoGenerator.route) {
            Engine12VideoGeneratorScreen(viewModel = viewModel)
        }
        composable(Screen.Engine13VoiceGenerator.route) {
            Engine13VoiceGeneratorScreen(viewModel = viewModel)
        }
        composable(Screen.Engine14LipSync.route) {
            Engine14LipSyncScreen(viewModel = viewModel)
        }
        composable(Screen.Engine15MusicComposer.route) {
            Engine15MusicComposerScreen(viewModel = viewModel)
        }
        composable(Screen.Engine16SoundDesign.route) {
            Engine16SoundDesignScreen(viewModel = viewModel)
        }
        composable(Screen.Engine17VfxEngine.route) {
            Engine17VfxEngineScreen(viewModel = viewModel)
        }
        composable(Screen.Engine18Continuity.route) {
            Engine18ContinuityScreen(viewModel = viewModel)
        }
        composable(Screen.Engine19FilmEditor.route) {
            Engine19FilmEditorScreen(viewModel = viewModel)
        }
        composable(Screen.Engine20CinemaRendering.route) {
            Engine20CinemaRenderingScreen(viewModel = viewModel)
        }
        composable(Screen.MissUTooXOtt.route) {
            MissUTooXOttScreen(
                onBack = {
                    viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                },
                onOpenStudioRoute = { key ->
                    val target = when (key) {
                        "SUPREME_AI_CEO" -> com.example.ui.AppScreen.SUPREME_AI_CEO
                        "STORY_TO_MOVIE_STUDIO" -> com.example.ui.AppScreen.STORY_TO_MOVIE_STUDIO
                        "PHASE23_VIDEO_ENGINE" -> com.example.ui.AppScreen.PHASE23_VIDEO_ENGINE
                        "VISUAL_PRODUCTION_STUDIO" -> com.example.ui.AppScreen.VISUAL_PRODUCTION_STUDIO
                        "VFX_CONTROL_ROOM" -> com.example.ui.AppScreen.VFX_CONTROL_ROOM
                        "POST_PRODUCTION_STUDIO" -> com.example.ui.AppScreen.POST_PRODUCTION_STUDIO
                        "AUTONOMOUS_QA_CENTER" -> com.example.ui.AppScreen.AUTONOMOUS_QA_CENTER
                        "LEGAL_MAYAVI_STUDIO" -> com.example.ui.AppScreen.LEGAL_MAYAVI_STUDIO
                        "MARKETING_REVENUE_CENTER" -> com.example.ui.AppScreen.MARKETING_REVENUE_CENTER
                        "FINANCE_CEO_CENTER" -> com.example.ui.AppScreen.FINANCE_CEO_CENTER
                        "GLOBAL_PREMIERE_CENTER" -> com.example.ui.AppScreen.GLOBAL_PREMIERE_CENTER
                        "MOVIE_TRANSFORMATION_STUDIO" -> com.example.ui.AppScreen.MOVIE_TRANSFORMATION_STUDIO
                        "SUPREME_SAMYAM_BRAIN" -> com.example.ui.AppScreen.SUPREME_SAMYAM_BRAIN
                        else -> com.example.ui.AppScreen.MISS_U_TOO_X_OTT
                    }
                    viewModel.navigateTo(target)
                }
            )
        }
        composable(Screen.MovieTransformationStudio.route) {
            com.example.ui.screens.movietransform73.MovieTransformationStudioScreen(
                onBack = {
                    viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                },
                onOpenStudioRoute = { key ->
                    val target = when (key) {
                        "CHARACTER_DNA" -> com.example.ui.AppScreen.CHARACTER_CONSISTENCY_HUB
                        "VOICE_LIPSYNC" -> com.example.ui.AppScreen.VOICE_LIPSYNC_CONTROL_ROOM
                        "VFX_ROOM" -> com.example.ui.AppScreen.VFX_CONTROL_ROOM
                        "AUDIO_ENGINE" -> com.example.ui.AppScreen.PHASE24_AUDIO_ENGINE
                        "AI_COLOR_GRADE" -> com.example.ui.AppScreen.AI_COLOR_GRADE
                        "FILM_EDITOR" -> com.example.ui.AppScreen.EDITOR
                        else -> com.example.ui.AppScreen.MOVIE_TRANSFORMATION_STUDIO
                    }
                    viewModel.navigateTo(target)
                }
            )
        }
        composable(Screen.SupremeSamyamBrain.route) {
            com.example.ui.screens.samyambrain.SupremeSamyamBrainScreen(
                onBack = {
                    viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                },
                onOpenStudioRoute = { key ->
                    viewModel.navigateTo(CinemaRouteMapper.resolveSupremeAiCeoRoute(key))
                }
            )
        }
        composable(Screen.AdyaSongsStudio.route) {
            com.example.ui.screens.songs78.AdyaSongsStudioScreen(
                onBack = {
                    viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                },
                onOpenCinemaVideoStudio = {
                    viewModel.navigateTo(com.example.ui.AppScreen.VIDEO_STUDIO)
                }
            )
        }
        composable(Screen.MultilingualCaptionEngine.route) {
            com.example.ui.screens.captions77.MultilingualCaptionEngineScreen(
                onBack = {
                    viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                }
            )
        }
        composable(Screen.AndroidWorkstation.route) {
            com.example.ui.screens.workstation.AndroidWorkstationScreen(
                onBack = {
                    viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD)
                },
                onOpenSongsStudio = {
                    viewModel.navigateTo(com.example.ui.AppScreen.ADYA_SONGS_STUDIO)
                },
                onOpenCaptionsStudio = {
                    viewModel.navigateTo(com.example.ui.AppScreen.MULTILINGUAL_CAPTION_ENGINE)
                },
                onOpenVideoStudio = {
                    viewModel.navigateTo(com.example.ui.AppScreen.VIDEO_STUDIO)
                }
            )
        }
        composable(Screen.SupremeCeo24Hub.route) {
            com.example.ui.screens.ceo79.SupremeCeo24Screen(
                onBack = { viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD) },
                onOpenSongsStudio = { viewModel.navigateTo(com.example.ui.AppScreen.ADYA_SONGS_STUDIO) },
                onOpenCaptionsStudio = { viewModel.navigateTo(com.example.ui.AppScreen.MULTILINGUAL_CAPTION_ENGINE) },
                onOpenWorkstation = { viewModel.navigateTo(com.example.ui.AppScreen.ANDROID_WORKSTATION) },
                onOpenVideoStudio = { viewModel.navigateTo(com.example.ui.AppScreen.VIDEO_STUDIO) }
            )
        }
        composable(Screen.DramaMakerStudio.route) {
            com.example.ui.screens.drama80.DramaMakerScreen(
                onBack = { viewModel.navigateTo(com.example.ui.AppScreen.DASHBOARD) },
                onOpenStoryboard = { viewModel.navigateTo(com.example.ui.AppScreen.STORYBOARD_STUDIO) },
                onOpenVideoStudio = { viewModel.navigateTo(com.example.ui.AppScreen.VIDEO_STUDIO) },
                onOpenSongsStudio = { viewModel.navigateTo(com.example.ui.AppScreen.ADYA_SONGS_STUDIO) },
                onOpenFilmEditor = { viewModel.navigateTo(com.example.ui.AppScreen.EDITOR) }
            )
        }
    }
}
