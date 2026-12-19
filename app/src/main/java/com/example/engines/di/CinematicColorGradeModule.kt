package com.example.engines.di

import com.example.ai.CinematicColorGradeAnalyzer
import com.example.ai.GeminiCinematicColorGradeEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CinematicColorGradeModule {

    @Binds
    @Singleton
    abstract fun bindCinematicColorGradeAnalyzer(
        impl: GeminiCinematicColorGradeEngine
    ): CinematicColorGradeAnalyzer
}
