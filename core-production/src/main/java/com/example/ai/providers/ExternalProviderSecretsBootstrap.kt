package com.example.ai.providers

import android.content.Context
import com.example.data.local.ProviderConfigDao
import com.example.util.ProviderSecretVault

/**
 * Specification for an explicitly opted-in third-party provider configuration supplied at runtime.
 * Never populated from APK BuildConfig constants so third-party secrets are never embedded in the APK.
 */
data class BuildConfigProviderSpec(
    val providerId: String,
    val displayName: String,
    val rawApiKey: String,
    val endpointUrl: String,
    val notes: String = "User opt-in runtime configuration (Android Keystore AES-256-GCM)"
)

/**
 * Summary of an explicit opt-in provider credential registration pass.
 */
data class SecretBootstrapReport(
    val syncedProviderIds: List<String>,
    val skippedPlaceholderIds: List<String>,
    val preservedExistingIds: List<String>
)

/**
 * ExternalProviderSecretsBootstrap
 *
 * Security-first provider credential validator and opt-in runtime registration helper.
 *
 * Security Guarantees:
 * - ZERO third-party API keys are read from `BuildConfig` or embedded in the APK.
 * - Gemini uses keyless Firebase AI Logic + Firebase App Check exclusively (no Gemini API key).
 * - Third-party providers (Seedance, Runway, Luma, Midjourney, OpenAI TTS, Lip Sync, Music, SFX)
 *   default to `API NOT CONFIGURED` and are only registered when a user explicitly enables and
 *   configures them at runtime.
 * - Placeholder strings and non-HTTPS endpoints are strictly rejected.
 */
object ExternalProviderSecretsBootstrap {

    private val PLACEHOLDER_PREFIXES = listOf(
        "YOUR_",
        "MY_",
        "REPLACE_",
        "ENTER_",
        "INSERT_",
        "TODO",
        "CHANGEME",
        "<"
    )

    fun isPlaceholderOrBlank(value: String?): Boolean {
        val clean = value?.trim().orEmpty()
        if (clean.isEmpty()) return true
        val upper = clean.uppercase()
        if (PLACEHOLDER_PREFIXES.any { upper.startsWith(it) }) return true
        if (upper.contains("PLACEHOLDER") || upper.contains("DEFAULT_VALUE")) return true
        return false
    }

    fun isUsableHttpsEndpoint(endpointUrl: String?): Boolean {
        val clean = endpointUrl?.trim().orEmpty()
        if (isPlaceholderOrBlank(clean)) return false
        if (!BackendProxyHttpTransport.isValidHttpsEndpoint(clean)) return false
        val lower = clean.lowercase()
        if (lower.contains(".example.com") || lower.contains("example.org") || lower.contains("your-")) {
            return false
        }
        return true
    }

    /**
     * Returns an empty list by design: third-party provider secrets are NEVER baked into APK BuildConfig.
     */
    fun buildConfigProviderSpecs(): List<BuildConfigProviderSpec> = emptyList()

    /**
     * No-op for APK BuildConfig secrets: never reads or embeds third-party secrets from the APK.
     */
    @Suppress("UNUSED_PARAMETER")
    suspend fun syncBuildConfigSecrets(
        context: Context,
        providerConfigDao: ProviderConfigDao?,
        force: Boolean = false
    ): SecretBootstrapReport = SecretBootstrapReport(
        syncedProviderIds = emptyList(),
        skippedPlaceholderIds = emptyList(),
        preservedExistingIds = emptyList()
    )

    /**
     * Encrypts and registers explicitly opted-in runtime [specs] into the Android Keystore vault
     * ([com.example.security.EncryptedSecretManager]) and Room metadata table ([ProviderConfigDao]).
     * Rejects placeholder values and non-HTTPS URLs; preserves existing valid configurations.
     */
    suspend fun syncSpecs(
        context: Context,
        providerConfigDao: ProviderConfigDao,
        specs: List<BuildConfigProviderSpec>
    ): SecretBootstrapReport {
        val synced = mutableListOf<String>()
        val skipped = mutableListOf<String>()
        val preserved = mutableListOf<String>()

        for (spec in specs) {
            val cleanKey = spec.rawApiKey.trim()
            val cleanEndpoint = spec.endpointUrl.trim()

            if (isPlaceholderOrBlank(cleanKey) || !isUsableHttpsEndpoint(cleanEndpoint)) {
                skipped.add(spec.providerId)
                continue
            }

            val existing = try {
                providerConfigDao.getConfig(spec.providerId)
            } catch (_: Exception) {
                null
            }
            val alreadyConfigured = existing != null &&
                existing.hasConfiguredApiKey(context) &&
                BackendProxyHttpTransport.isValidHttpsEndpoint(existing.endpointUrl)

            if (alreadyConfigured) {
                preserved.add(spec.providerId)
                continue
            }

            ProviderSecretVault.saveProviderConfig(
                context = context,
                dao = providerConfigDao,
                providerId = spec.providerId,
                endpointUrl = cleanEndpoint,
                rawApiKey = cleanKey,
                isEnabled = true,
                customNotes = spec.notes
            )
            synced.add(spec.providerId)
        }

        return SecretBootstrapReport(
            syncedProviderIds = synced,
            skippedPlaceholderIds = skipped,
            preservedExistingIds = preserved
        )
    }

    fun resetForTesting() {
        // Stateless: no BuildConfig secrets are cached or synced from APK.
    }
}
