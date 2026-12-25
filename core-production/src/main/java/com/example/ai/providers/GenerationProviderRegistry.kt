package com.example.ai.providers

import android.content.Context
import com.example.data.local.ProviderConfigDao
import com.example.data.models.AiModelProvider
import com.example.data.models.GenerationMediaType
import com.example.data.models.ProviderConnectionStatus
import com.example.util.ProviderSecretVault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ResolvedProviderCredentials(
    val apiKey: String?,
    val endpointUrl: String?,
    val isEnabled: Boolean
)

class GenerationProviderRegistry(
    private val providerConfigDao: ProviderConfigDao? = null,
    private val context: Context? = null
) {
    private val ltxZeroGpuAdapter = LtxZeroGpuVideoAdapter()
    private val geminiAdapter = GeminiImageProviderAdapter()
    private val veoAdapter = GoogleVeoProviderAdapter()
    private val seedanceAdapter = SeedanceProviderAdapter()
    private val standaloneAdapter = StandaloneStudioEngineAdapter()
    private val runwayAdapter = RunwayGen3Adapter()
    private val lumaAdapter = LumaDreamMachineAdapter()
    private val midjourneyAdapter = MidjourneyEnterpriseAdapter()

    private val adapters = listOf(
        geminiAdapter,
        ltxZeroGpuAdapter,
        standaloneAdapter,
        veoAdapter,
        seedanceAdapter,
        runwayAdapter,
        lumaAdapter,
        midjourneyAdapter
    )

    private val _selectedImageProviderId = MutableStateFlow(geminiAdapter.provider.id)
    val selectedImageProviderId = _selectedImageProviderId.asStateFlow()

    private val _selectedVideoProviderId = MutableStateFlow(veoAdapter.provider.id)
    val selectedVideoProviderId = _selectedVideoProviderId.asStateFlow()

    fun getAllProviders(): List<AiModelProvider> {
        return adapters.map { it.provider }
    }

    fun appContextOrNull(): Context? = context

    suspend fun resolveExecutionCredentials(providerId: String): ResolvedProviderCredentials {
        if (context == null || providerConfigDao == null) {
            return ResolvedProviderCredentials(apiKey = null, endpointUrl = null, isEnabled = false)
        }
        ExternalProviderSecretsBootstrap.syncBuildConfigSecrets(context, providerConfigDao)
        val config = providerConfigDao.getConfig(providerId)
        val secret = ProviderSecretVault.resolveSecret(context, providerConfigDao, providerId)
        val endpoint = config?.endpointUrl?.trim()?.takeIf { it.isNotBlank() }
        val enabled = config?.isEnabled ?: false
        return ResolvedProviderCredentials(
            apiKey = secret,
            endpointUrl = endpoint,
            isEnabled = enabled
        )
    }

    suspend fun getDynamicProviders(): List<AiModelProvider> {
        if (context != null && providerConfigDao != null) {
            ExternalProviderSecretsBootstrap.syncBuildConfigSecrets(context, providerConfigDao)
            ProviderSecretVault.migrateAllLegacyConfigs(context, providerConfigDao)
        }
        val configs = providerConfigDao?.getAllConfigs() ?: emptyList()
        val configMap = configs.associateBy { it.providerId }

        return adapters.map { adapter ->
            val base = adapter.provider
            val userConfig = configMap[base.id]
            val hasSecret = if (context != null) {
                userConfig?.hasConfiguredApiKey(context)
                    ?: ProviderSecretVault.hasConfiguredSecret(context, providerConfigDao, base.id, null)
            } else {
                userConfig != null && userConfig.apiKey.isNotBlank()
            }
            val hasHttpsEndpoint = userConfig != null && BackendProxyHttpTransport.isValidHttpsEndpoint(userConfig.endpointUrl)

            when {
                base.id == "gemini-image-services" ||
                    base.id == "standalone-seedance-original" ||
                    base.id == LtxZeroGpuVideoAdapter.PROVIDER_ID -> {
                    base.copy(status = ProviderConnectionStatus.CONNECTED, isApiKeyConfigured = true, customApiKey = null)
                }
                userConfig != null && userConfig.isEnabled && hasSecret && hasHttpsEndpoint -> {
                    base.copy(
                        status = ProviderConnectionStatus.CONNECTED,
                        statusDetail = "Configured via Keystore vault + verified HTTPS endpoint (${userConfig.endpointUrl}).",
                        isApiKeyConfigured = true,
                        customApiKey = null,
                        customEndpointUrl = userConfig.endpointUrl
                    )
                }
                userConfig != null && hasSecret && !hasHttpsEndpoint -> {
                    base.copy(
                        status = ProviderConnectionStatus.PENDING_CONFIGURATION,
                        statusDetail = "Encrypted API key stored, but HTTPS backend proxy URL is missing.",
                        isApiKeyConfigured = true,
                        customApiKey = null,
                        customEndpointUrl = null
                    )
                }
                else -> {
                    base.copy(
                        status = ProviderConnectionStatus.AUTH_REQUIRED,
                        statusDetail = "API key & HTTPS proxy endpoint not configured. Open Provider Control Center to set up.",
                        isApiKeyConfigured = false,
                        customApiKey = null
                    )
                }
            }
        }
    }

    fun getImageProviders(): List<AiModelProvider> {
        return adapters.filter { it.provider.category == GenerationMediaType.IMAGE }.map { it.provider }
    }

    fun getVideoProviders(): List<AiModelProvider> {
        return adapters.filter { it.provider.category == GenerationMediaType.VIDEO }.map { it.provider }
    }

    fun getAdapter(providerId: String): GenerationProviderAdapter {
        return adapters.find { it.provider.id == providerId } ?: geminiAdapter
    }

    fun setSelectedImageProvider(providerId: String) {
        if (adapters.any { it.provider.id == providerId && it.provider.category == GenerationMediaType.IMAGE }) {
            _selectedImageProviderId.value = providerId
        }
    }

    fun setSelectedVideoProvider(providerId: String) {
        if (adapters.any { it.provider.id == providerId && it.provider.category == GenerationMediaType.VIDEO }) {
            _selectedVideoProviderId.value = providerId
        }
    }
}
