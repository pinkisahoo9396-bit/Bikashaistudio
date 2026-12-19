package com.example.engines.di

import com.example.ai.GeminiScriptToCinemaService
import com.example.ai.ScriptToCinemaGenerator
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ScriptToCinemaModule {

    @Binds
    @Singleton
    abstract fun bindScriptToCinemaGenerator(
        impl: GeminiScriptToCinemaService
    ): ScriptToCinemaGenerator
}
