package com.example.ai.providers

import android.content.Context
import com.example.data.models.AiModelProvider
import com.example.data.models.ImageGenerationRequest
import com.example.data.models.ProviderGenerationResult
import com.example.data.models.VideoGenerationRequest

/**
 * GenerationProviderAdapter
 *
 * Pluggable provider adapter interface for authorized image and video generation engines.
 * Adheres to zero-mock rules: providers report genuine connection status, real configurations,
 * and authentic errors if authorization or credentials are required.
 */
interface GenerationProviderAdapter {
    val provider: AiModelProvider

    suspend fun generateImage(
        context: Context,
        request: ImageGenerationRequest,
        customApiKey: String? = null
    ): ProviderGenerationResult

    suspend fun generateVideo(
        context: Context,
        request: VideoGenerationRequest,
        customApiKey: String? = null
    ): ProviderGenerationResult

    suspend fun pollJobStatus(
        jobId: String,
        customApiKey: String? = null
    ): ProviderGenerationResult

    suspend fun generateImageWithEndpoint(
        context: Context,
        request: ImageGenerationRequest,
        customApiKey: String? = null,
        endpointUrl: String? = null,
        httpClient: okhttp3.OkHttpClient = BackendProxyHttpTransport.defaultClient()
    ): ProviderGenerationResult = generateImage(context, request, customApiKey)

    suspend fun generateVideoWithEndpoint(
        context: Context,
        request: VideoGenerationRequest,
        customApiKey: String? = null,
        endpointUrl: String? = null,
        httpClient: okhttp3.OkHttpClient = BackendProxyHttpTransport.defaultClient()
    ): ProviderGenerationResult = generateVideo(context, request, customApiKey)

    suspend fun pollJobStatusWithEndpoint(
        context: Context? = null,
        jobId: String,
        customApiKey: String? = null,
        endpointUrl: String? = null,
        httpClient: okhttp3.OkHttpClient = BackendProxyHttpTransport.defaultClient()
    ): ProviderGenerationResult = pollJobStatus(jobId, customApiKey)
}
