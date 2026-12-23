package com.example.ui.navigation

import com.example.finance47.Phase47FinanceViewModel
import com.example.ui.AppScreen

/**
 * Shared route-key resolver used by both [CinemaNavigationHost] and [NavigationHost]
 * so every cross-screen CTA, Mayavi Crew department card, Tier 3 domain chip, and Module 68
 * Treasury link resolves deterministically with zero dead-end routes.
 */
object CinemaRouteMapper {

    fun resolveSupremeAiCeoRoute(key: String): AppScreen {
        if (key == "TREASURY_M68" || key == "treasury_m68") {
            Phase47FinanceViewModel.requestInitialTab(4)
            return AppScreen.FINANCE_CEO_CENTER
        }
        return when (key) {
            "SUPREME_STUDIO", "supreme_movie_studio" -> AppScreen.SUPREME_MOVIE_STUDIO
            "STORY_STUDIO", "STORY_TO_MOVIE_STUDIO", "story_to_movie_studio" -> AppScreen.STORY_TO_MOVIE_STUDIO
            "PAABXSTREEM_OTT", "paabxstreem_ott_network", "paabxstreem_ott" -> AppScreen.PAABXSTREEM_OTT
            "MISS_U_TOO_X_OTT", "miss_u_too_x_ott_division" -> AppScreen.MISS_U_TOO_X_OTT
            "MOVIE_TRANSFORMATION_STUDIO", "MOVIE_TRANSFORM", "movie_transformation_studio" -> AppScreen.MOVIE_TRANSFORMATION_STUDIO
            "SUPREME_SAMYAM_BRAIN", "SAMYAM_BRAIN", "supreme_samyam_brain" -> AppScreen.SUPREME_SAMYAM_BRAIN
            "PHASE25_MOVIE_ORCHESTRATOR", "phase25_movie_orchestrator", "ONE_CLICK_ORCHESTRATOR" -> AppScreen.PHASE25_MOVIE_ORCHESTRATOR
            "EMPIRE_OS" -> AppScreen.EMPIRE_OS
            "CHARACTER_DNA", "character_consistency_hub" -> AppScreen.CHARACTER_CONSISTENCY_HUB
            "VISUAL_STUDIO", "visual_production_studio", "CINEMATOGRAPHY", "CINEMATOGRAPHY_STUDIO" -> AppScreen.VISUAL_PRODUCTION_STUDIO
            "STORYBOARD", "STORYBOARD_STUDIO", "storyboard_studio" -> AppScreen.STORYBOARD_STUDIO
            "AI_DIRECTOR_CONSOLE", "DIRECTOR_CONSOLE", "ai_director_console" -> AppScreen.AI_DIRECTOR_CONSOLE
            "SCRIPT_TO_CINEMA", "JSON_PROMPT_ENGINE", "script_to_cinema" -> AppScreen.SCRIPT_TO_CINEMA
            "IMAGE_STUDIO" -> AppScreen.IMAGE_STUDIO
            "VIDEO_ENGINE", "phase23_video_engine" -> AppScreen.PHASE23_VIDEO_ENGINE
            "AUDIO_ENGINE", "phase24_audio_engine" -> AppScreen.PHASE24_AUDIO_ENGINE
            "MUSIC_STUDIO", "music_sound_studio" -> AppScreen.MUSIC_SOUND_STUDIO
            "VFX_ROOM", "vfx_control_room" -> AppScreen.VFX_CONTROL_ROOM
            "FILM_EDITOR" -> AppScreen.EDITOR
            "POST_PRODUCTION", "post_production_studio" -> AppScreen.POST_PRODUCTION_STUDIO
            "MARKETING_REVENUE", "MARKETING_REVENUE_CENTER", "marketing_revenue_center" -> AppScreen.MARKETING_REVENUE_CENTER
            "FINANCE_CEO", "FINANCE_CEO_CENTER" -> AppScreen.FINANCE_CEO_CENTER
            "GPU_GRANTS", "GPU_GRANTS_CENTER" -> AppScreen.GPU_GRANTS_CENTER
            "AI_COMPANY_BRAIN" -> AppScreen.AI_COMPANY_BRAIN
            "AI_CEO" -> AppScreen.AI_CEO_COMMAND_CENTER
            "SERIAL_TV_NETWORK", "serial_tv_network" -> AppScreen.SERIAL_TV_NETWORK
            "GLOBAL_PARTNERSHIPS", "global_partnership_center" -> AppScreen.GLOBAL_PARTNERSHIP_CENTER
            "GLOBAL_PREMIERE", "GLOBAL_PREMIERE_CENTER", "global_premiere_center" -> AppScreen.GLOBAL_PREMIERE_CENTER
            "GLOBAL_INFRA", "global_infra_center" -> AppScreen.GLOBAL_INFRA_CENTER
            "LEGAL_MAYAVI", "legal_mayavi_studio" -> AppScreen.LEGAL_MAYAVI_STUDIO
            "ZERO_COST_GENIUS" -> AppScreen.ZERO_COST_GENIUS
            "SELF_EVOLVING_AI" -> AppScreen.SELF_EVOLVING_INTELLIGENCE
            "AUTONOMOUS_QA", "AUTONOMOUS_QA_CENTER", "phase54_autonomous_qa_center" -> AppScreen.AUTONOMOUS_QA_CENTER
            "MAYAVI_QA_CEO", "phase55_mayavi_testing_ecosystem" -> AppScreen.MAYAVI_TESTING_ECOSYSTEM
            else -> AppScreen.SUPREME_AI_CEO
        }
    }

    fun resolveCompanyBrainRoute(key: String): AppScreen {
        if (key == "TREASURY_M68" || key == "treasury_m68") {
            Phase47FinanceViewModel.requestInitialTab(4)
            return AppScreen.FINANCE_CEO_CENTER
        }
        return when (key) {
            "SUPREME_STUDIO", "supreme_movie_studio" -> AppScreen.SUPREME_MOVIE_STUDIO
            "STORY_STUDIO", "STORY_TO_MOVIE_STUDIO", "story_to_movie_studio" -> AppScreen.STORY_TO_MOVIE_STUDIO
            "CHARACTER_DNA", "character_consistency_hub" -> AppScreen.CHARACTER_CONSISTENCY_HUB
            "VISUAL_STUDIO", "visual_production_studio" -> AppScreen.VISUAL_PRODUCTION_STUDIO
            "VOICE_LIPSYNC", "voice_lipsync_control_room" -> AppScreen.VOICE_LIPSYNC_CONTROL_ROOM
            "VIDEO_ENGINE", "phase23_video_engine" -> AppScreen.PHASE23_VIDEO_ENGINE
            "AUDIO_ENGINE", "phase24_audio_engine" -> AppScreen.PHASE24_AUDIO_ENGINE
            "MUSIC_STUDIO", "music_sound_studio" -> AppScreen.MUSIC_SOUND_STUDIO
            "VFX_ROOM", "vfx_control_room" -> AppScreen.VFX_CONTROL_ROOM
            "FILM_EDITOR" -> AppScreen.EDITOR
            "POST_PRODUCTION", "post_production_studio" -> AppScreen.POST_PRODUCTION_STUDIO
            "PHASE25_MOVIE_ORCHESTRATOR", "phase25_movie_orchestrator", "ONE_CLICK_ORCHESTRATOR" -> AppScreen.PHASE25_MOVIE_ORCHESTRATOR
            "SERIAL_TV_NETWORK", "serial_tv_network" -> AppScreen.SERIAL_TV_NETWORK
            "PAABXSTREEM_OTT", "paabxstreem_ott_network", "paabxstreem_ott" -> AppScreen.PAABXSTREEM_OTT
            "MISS_U_TOO_X_OTT", "miss_u_too_x_ott_division" -> AppScreen.MISS_U_TOO_X_OTT
            "MOVIE_TRANSFORMATION_STUDIO", "MOVIE_TRANSFORM", "movie_transformation_studio" -> AppScreen.MOVIE_TRANSFORMATION_STUDIO
            "SUPREME_SAMYAM_BRAIN", "SAMYAM_BRAIN", "supreme_samyam_brain" -> AppScreen.SUPREME_SAMYAM_BRAIN
            "MARKETING_REVENUE", "MARKETING_REVENUE_CENTER", "marketing_revenue_center" -> AppScreen.MARKETING_REVENUE_CENTER
            "FINANCE_CEO", "FINANCE_CEO_CENTER" -> AppScreen.FINANCE_CEO_CENTER
            "GPU_GRANTS", "GPU_GRANTS_CENTER" -> AppScreen.GPU_GRANTS_CENTER
            "SELF_EVOLVING_AI" -> AppScreen.SELF_EVOLVING_INTELLIGENCE
            "AI_CEO" -> AppScreen.AI_CEO_COMMAND_CENTER
            "SUPREME_AI_CEO" -> AppScreen.SUPREME_AI_CEO
            "GLOBAL_PARTNERSHIPS", "global_partnership_center" -> AppScreen.GLOBAL_PARTNERSHIP_CENTER
            "GLOBAL_PREMIERE", "GLOBAL_PREMIERE_CENTER", "global_premiere_center" -> AppScreen.GLOBAL_PREMIERE_CENTER
            "GLOBAL_INFRA", "global_infra_center" -> AppScreen.GLOBAL_INFRA_CENTER
            "LEGAL_MAYAVI", "legal_mayavi_studio" -> AppScreen.LEGAL_MAYAVI_STUDIO
            "ZERO_COST_GENIUS" -> AppScreen.ZERO_COST_GENIUS
            "AUTONOMOUS_QA", "AUTONOMOUS_QA_CENTER", "phase54_autonomous_qa_center" -> AppScreen.AUTONOMOUS_QA_CENTER
            "MAYAVI_QA_CEO", "phase55_mayavi_testing_ecosystem" -> AppScreen.MAYAVI_TESTING_ECOSYSTEM
            else -> AppScreen.AI_COMPANY_BRAIN
        }
    }

    fun resolvePaAbXstreemRoute(key: String): AppScreen {
        if (key == "TREASURY_M68" || key == "treasury_m68") {
            Phase47FinanceViewModel.requestInitialTab(4)
            return AppScreen.FINANCE_CEO_CENTER
        }
        return when (key) {
            "AI_CEO" -> AppScreen.AI_CEO_COMMAND_CENTER
            "SUPREME_AI_CEO" -> AppScreen.SUPREME_AI_CEO
            "STORY" -> AppScreen.STORY_TO_MOVIE_STUDIO
            "CHARACTER_DNA" -> AppScreen.CHARACTER_CONSISTENCY_HUB
            "STORYBOARD" -> AppScreen.STORYBOARD_STUDIO
            "CINEMATOGRAPHY" -> AppScreen.VISUAL_PRODUCTION_STUDIO
            "VIDEO" -> AppScreen.PHASE23_VIDEO_ENGINE
            "AUDIO" -> AppScreen.PHASE24_AUDIO_ENGINE
            "VFX" -> AppScreen.VFX_CONTROL_ROOM
            "EDITOR" -> AppScreen.EDITOR
            "RENDER" -> AppScreen.POST_PRODUCTION_STUDIO
            "SUPREME_FILM" -> AppScreen.SUPREME_MOVIE_STUDIO
            "FINANCE_CEO", "FINANCE_CEO_CENTER" -> AppScreen.FINANCE_CEO_CENTER
            "GLOBAL_PREMIERE", "GLOBAL_PREMIERE_CENTER" -> AppScreen.GLOBAL_PREMIERE_CENTER
            "SERIAL_TV_NETWORK" -> AppScreen.SERIAL_TV_NETWORK
            "MISS_U_TOO_X_OTT" -> AppScreen.MISS_U_TOO_X_OTT
            else -> AppScreen.PAABXSTREEM_OTT
        }
    }

    fun resolveFinanceCeoRoute(key: String): AppScreen = when (key) {
        "AI_COMPANY_BRAIN" -> AppScreen.AI_COMPANY_BRAIN
        "GPU_GRANTS", "GPU_GRANTS_CENTER" -> AppScreen.GPU_GRANTS_CENTER
        "SUPREME_AI_CEO" -> AppScreen.SUPREME_AI_CEO
        "PAABXSTREEM_OTT" -> AppScreen.PAABXSTREEM_OTT
        "MISS_U_TOO_X_OTT" -> AppScreen.MISS_U_TOO_X_OTT
        "GLOBAL_PREMIERE", "GLOBAL_PREMIERE_CENTER" -> AppScreen.GLOBAL_PREMIERE_CENTER
        else -> AppScreen.FINANCE_CEO_CENTER
    }
}
