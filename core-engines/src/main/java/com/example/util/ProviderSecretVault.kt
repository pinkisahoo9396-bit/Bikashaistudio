package com.example.util

import android.content.Context
import com.example.data.local.ProviderConfigDao
import com.example.data.local.ProviderConfigEntity
import com.example.security.EncryptedSecretManager

/**
 * ProviderSecretVault
 *
 * Coordinates [ProviderConfigEntity] Room persistence with [EncryptedSecretManager] (Android Keystore
 * AES-256-GCM). Ensures raw third-party API keys NEVER touch Room SQLite plaintext, logs, or UI models.
 * SQLite [ProviderConfigEntity.apiKey] stores ONLY an opaque non-secret reference token
 * ("enc_ref:provider_api_key_<providerId>") or "".
 */
object ProviderSecretVault {

    const val SECRET_REF_PREFIX = EncryptedSecretManager.SECRET_REF_PREFIX

    fun secretKeyName(providerId: String): String =
        EncryptedSecretManager.providerSecretKeyName(providerId)

    fun makeReferenceToken(providerId: String): String =
        EncryptedSecretManager.makeReferenceToken(providerId)

    fun isReferenceToken(value: String?): Boolean =
        EncryptedSecretManager.isReferenceToken(value)

    fun isPlaintextScrubbed(value: String?): Boolean =
        EncryptedSecretManager.isPlaintextScrubbed(value)

    fun maskSecret(rawSecret: String?): String =
        EncryptedSecretManager.maskSecret(rawSecret)

    /**
     * Encrypts and persists [rawApiKey] via [EncryptedSecretManager] and updates [ProviderConfigEntity]
     * in Room so SQLite retains only an opaque reference token.
     */
    suspend fun saveProviderConfig(
        context: Context,
        dao: ProviderConfigDao,
        providerId: String,
        endpointUrl: String,
        rawApiKey: String,
        isEnabled: Boolean,
        customNotes: String = ""
    ) {
        val existing = dao.getConfig(providerId)
        migrateLegacyConfigIfNeeded(context, dao, existing)

        val securedEntity = ProviderConfigEntity.createSecure(
            context = context,
            providerId = providerId,
            rawApiKey = rawApiKey,
            endpointUrl = endpointUrl,
            isEnabled = isEnabled,
            customNotes = customNotes
        )
        dao.insertOrUpdate(securedEntity)
    }

    /**
     * Automatically migrates a legacy SQLite row containing a raw plaintext apiKey (or legacy sec_ref)
     * into Android Keystore-backed [EncryptedSecretManager] and scrubs the SQLite column to `enc_ref:`.
     */
    suspend fun migrateLegacyConfigIfNeeded(
        context: Context,
        dao: ProviderConfigDao?,
        config: ProviderConfigEntity?
    ): ProviderConfigEntity? {
        if (config == null) return null
        val sanitized = config.sanitizedForPersistence(context)
        if (sanitized != config) {
            dao?.insertOrUpdate(sanitized)
        }
        return sanitized
    }

    suspend fun migrateAllLegacyConfigs(
        context: Context,
        dao: ProviderConfigDao?
    ) {
        if (dao == null) return
        val configs = try {
            dao.getAllConfigs()
        } catch (_: Exception) {
            emptyList()
        }
        configs.forEach { cfg ->
            migrateLegacyConfigIfNeeded(context, dao, cfg)
        }
    }

    suspend fun hasConfiguredSecret(
        context: Context,
        dao: ProviderConfigDao?,
        providerId: String,
        preloadedConfig: ProviderConfigEntity? = null
    ): Boolean {
        val cfg = preloadedConfig ?: try {
            dao?.getConfig(providerId)
        } catch (_: Exception) {
            null
        }
        if (cfg != null) {
            val migrated = migrateLegacyConfigIfNeeded(context, dao, cfg)
            return migrated?.hasConfiguredApiKey(context) ?: false
        }
        return EncryptedSecretManager.getInstance(context).hasProviderApiKey(providerId, null)
    }

    suspend fun resolveSecret(
        context: Context,
        dao: ProviderConfigDao?,
        providerId: String
    ): String? {
        val cfg = try {
            dao?.getConfig(providerId)
        } catch (_: Exception) {
            null
        }
        if (cfg != null) {
            return cfg.retrieveApiKeyAndScrubLegacy(context, dao)
        }
        return EncryptedSecretManager.getInstance(context).retrieveProviderApiKey(providerId, null)
    }

    suspend fun getMaskedSecretLabel(
        context: Context,
        dao: ProviderConfigDao?,
        providerId: String
    ): String {
        val cfg = try {
            dao?.getConfig(providerId)
        } catch (_: Exception) {
            null
        }
        if (cfg != null) {
            val migrated = migrateLegacyConfigIfNeeded(context, dao, cfg)
            return migrated?.retrieveMaskedApiKey(context) ?: "NOT_CONFIGURED"
        }
        return EncryptedSecretManager.getInstance(context).getMaskedProviderApiKey(providerId, null)
    }

    fun removeProviderSecret(context: Context, providerId: String) {
        EncryptedSecretManager.getInstance(context).removeProviderApiKey(providerId)
    }
}
