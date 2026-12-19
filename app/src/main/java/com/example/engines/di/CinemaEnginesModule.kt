package com.example.engines.di

import android.content.Context
import com.example.engines.AudioCinemaEngineAdapter
import com.example.engines.CharacterWorldCinemaEngineAdapter
import com.example.engines.CinemaBackendGateway
import com.example.engines.CinemaEngine
import com.example.engines.CinematicEngineType
import com.example.engines.CinematicRegistry
import com.example.engines.EngineRegistry
import com.example.engines.EngineTelemetry
import com.example.engines.EngineTelemetryLogger
import com.example.engines.ErrorHandlingBackendStub
import com.example.engines.MotionVisualCinemaEngineAdapter
import com.example.engines.ProjectFactory
import com.example.engines.RenderingCinemaEngineAdapter
import com.example.engines.ScriptingCinemaEngineAdapter
import com.example.security.EncryptedSecretManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntKey
import dagger.multibindings.IntoMap
import javax.inject.Singleton

/**
 * Hilt module binding [CinematicRegistry] and [EngineTelemetryLogger] to their singletons.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class CinemaEngineBindingsModule {

    @Binds
    @Singleton
    abstract fun bindCinematicRegistry(impl: EngineRegistry): CinematicRegistry

    @Binds
    @Singleton
    abstract fun bindEngineTelemetryLogger(impl: EngineTelemetry): EngineTelemetryLogger
}

/**
 * Hilt module providing all 20 cinematic engines via Dagger/Hilt `@IntoMap` multibindings
 * (`Map<Int, ProjectFactory>`) and exposing all refactored domain adapters under the unified
 * [CinemaEngine] interface (`Map<Int, CinemaEngine>`).
 *
 * Replaces the five legacy empty subclasses with concrete adapters backed by an injectable
 * [CinemaBackendGateway] error-handling stub (`ErrorHandlingBackendStub`) returning
 * [com.example.engines.EngineState.ApiNotConfigured] or throwing [NotImplementedError] for
 * unconfigured backends, with zero hard-coded `delay()` calls.
 */
@Module
@InstallIn(SingletonComponent::class)
object CinemaEnginesModule {

    @Provides
    @Singleton
    fun provideSecurityEncryptedSecretManager(
        @ApplicationContext context: Context
    ): EncryptedSecretManager =
        EncryptedSecretManager.getInstance(context)

    @Provides
    @Singleton
    fun provideCinemaBackendGateway(): CinemaBackendGateway =
        ErrorHandlingBackendStub()

    @Provides
    @Singleton
    fun provideProviderAvailabilityManager(
        @ApplicationContext context: Context
    ): com.example.ai.providers.ProviderAvailabilityManager {
        val dao = runCatching {
            com.example.data.local.CinemaAppDatabase.getDatabase(context).providerConfigDao()
        }.getOrNull()
        return com.example.ai.providers.ProviderAvailabilityManager(
            context = context,
            providerConfigDao = dao
        )
    }

    @Provides
    @Singleton
    fun provideUnifiedCinemaEngines(
        engines: Map<Int, @JvmSuppressWildcards ProjectFactory>
    ): Map<Int, CinemaEngine> =
        engines.mapNotNull { (key, engine) ->
            (engine as? CinemaEngine)?.let { key to it }
        }.toMap()

    // ── Pre-Production: Scripting & Narrative (Engines 1..3) ──

    @Provides
    @IntoMap
    @IntKey(1)
    fun provideDirectorEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        ScriptingCinemaEngineAdapter(CinematicEngineType.DIRECTOR, context, secretManager, backendGateway)

    @Provides
    @IntoMap
    @IntKey(2)
    fun provideStoryEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        ScriptingCinemaEngineAdapter(CinematicEngineType.STORY, context, secretManager, backendGateway)

    @Provides
    @IntoMap
    @IntKey(3)
    fun provideScreenplayEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        ScriptingCinemaEngineAdapter(CinematicEngineType.SCREENPLAY, context, secretManager, backendGateway)

    // ── Pre-Production: Character DNA & World Building (Engines 4..6) ──

    @Provides
    @IntoMap
    @IntKey(4)
    fun provideCharacterDnaEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        CharacterWorldCinemaEngineAdapter(CinematicEngineType.CHARACTER_DNA, context, secretManager, backendGateway)

    @Provides
    @IntoMap
    @IntKey(5)
    fun provideWorldBuildingEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        CharacterWorldCinemaEngineAdapter(CinematicEngineType.WORLD_BUILDING, context, secretManager, backendGateway)

    @Provides
    @IntoMap
    @IntKey(6)
    fun provideStoryboardEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        CharacterWorldCinemaEngineAdapter(CinematicEngineType.STORYBOARD, context, secretManager, backendGateway)

    // ── Production: Cinematography & Diffusion Motion (Engines 7..9) ──

    @Provides
    @IntoMap
    @IntKey(7)
    fun provideCinematographyEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        MotionVisualCinemaEngineAdapter(CinematicEngineType.CINEMATOGRAPHY, context, secretManager, backendGateway)

    @Provides
    @IntoMap
    @IntKey(8)
    fun provideImageDiffusionEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        MotionVisualCinemaEngineAdapter(CinematicEngineType.IMAGE_DIFFUSION, context, secretManager, backendGateway)

    @Provides
    @IntoMap
    @IntKey(9)
    fun provideVideoDiffusionEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        MotionVisualCinemaEngineAdapter(CinematicEngineType.VIDEO_DIFFUSION, context, secretManager, backendGateway)

    // ── Production & Post: Audio & Voice Synthesis (Engines 10..13) ──

    @Provides
    @IntoMap
    @IntKey(10)
    fun provideVoiceSynthesisEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        AudioCinemaEngineAdapter(CinematicEngineType.VOICE_SYNTHESIS, context, secretManager, backendGateway)

    @Provides
    @IntoMap
    @IntKey(11)
    fun provideLipSyncEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        AudioCinemaEngineAdapter(CinematicEngineType.LIP_SYNC, context, secretManager, backendGateway)

    @Provides
    @IntoMap
    @IntKey(12)
    fun provideMusicScoreEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        AudioCinemaEngineAdapter(CinematicEngineType.MUSIC_SCORE, context, secretManager, backendGateway)

    @Provides
    @IntoMap
    @IntKey(13)
    fun provideSoundEffectsEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        AudioCinemaEngineAdapter(CinematicEngineType.SOUND_EFFECTS, context, secretManager, backendGateway)

    // ── Post-Production & Mastering (Engines 14..18) ──

    @Provides
    @IntoMap
    @IntKey(14)
    fun provideVfxParticleEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        RenderingCinemaEngineAdapter(CinematicEngineType.VFX_PARTICLE, context, secretManager, backendGateway)

    @Provides
    @IntoMap
    @IntKey(15)
    fun provideColorGradingEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        RenderingCinemaEngineAdapter(CinematicEngineType.COLOR_GRADING, context, secretManager, backendGateway)

    @Provides
    @IntoMap
    @IntKey(16)
    fun provideContinuityEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        CharacterWorldCinemaEngineAdapter(CinematicEngineType.CONTINUITY, context, secretManager, backendGateway)

    @Provides
    @IntoMap
    @IntKey(17)
    fun provideFilmAssemblyEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        RenderingCinemaEngineAdapter(CinematicEngineType.FILM_ASSEMBLY, context, secretManager, backendGateway)

    @Provides
    @IntoMap
    @IntKey(18)
    fun provideCinemaRenderingEngine(
        @ApplicationContext context: Context,
        secretManager: EncryptedSecretManager,
        backendGateway: CinemaBackendGateway
    ): ProjectFactory =
        RenderingCinemaEngineAdapter(CinematicEngineType.CINEMA_RENDERING, context, secretManager, backendGateway)

    // ── System & Quality Control Orchestration (Engines 19..20) ──

    @Provides
    @IntoMap
    @IntKey(19)
    fun provideQualityControlEngine(): ProjectFactory =
        ProjectFactory.createEngine(CinematicEngineType.QUALITY_CONTROL)

    @Provides
    @IntoMap
    @IntKey(20)
    fun provideSelfHealingEngine(): ProjectFactory =
        ProjectFactory.createEngine(CinematicEngineType.SELF_HEALING)
}
