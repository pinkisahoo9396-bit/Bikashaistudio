package com.example.data.local

import android.content.Context
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.security.EncryptedSecretManager

@Entity(tableName = "generation_jobs")
data class GenerationJobEntity(
    @PrimaryKey val jobId: String,
    val projectId: String,
    val sceneId: String?,
    val shotId: String?,
    val mediaType: String,            // IMAGE or VIDEO
    val generationMode: String,       // TEXT_TO_IMAGE, IMAGE_TO_IMAGE, etc.
    val providerId: String,
    val providerName: String,
    val status: String,               // QUEUED, SUBMITTED, PROCESSING, COMPLETED, FAILED, CANCELLED
    val prompt: String,
    val negativePrompt: String?,
    val characterId: String?,
    val characterName: String?,
    val referenceImageUri: String?,
    val firstFrameUri: String?,
    val lastFrameUri: String?,
    val aspectRatio: String,
    val resolution: String,
    val durationSeconds: Int?,
    val cameraMovement: String?,
    val lightingStyle: String?,
    val submittedTimestamp: Long,
    val completedTimestamp: Long?,
    val progressPercent: Int,
    val errorMessage: String?,
    val outputAssetUri: String?,
    val outputThumbnailUri: String?,
    val retryCount: Int = 0
)

@Entity(tableName = "generated_assets")
data class GeneratedAssetEntity(
    @PrimaryKey val assetId: String,
    val projectId: String,
    val sceneId: String?,
    val sceneNumber: Int?,
    val shotNumber: Int?,
    val title: String,
    val mediaType: String,            // IMAGE or VIDEO
    val assetUri: String,
    val thumbnailUri: String?,
    val providerName: String,
    val prompt: String,
    val aspectRatio: String,
    val resolution: String,
    val durationSeconds: Int?,
    val createdAt: Long,
    val isApproved: Boolean = false,
    val fileSizeBytes: Long = 0L
)

@Entity(tableName = "provider_configs")
data class ProviderConfigEntity(
    @PrimaryKey val providerId: String,
    val apiKey: String,
    val endpointUrl: String,
    val isEnabled: Boolean = true,
    val customNotes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    /**
     * Retrieves the decrypted API key through [EncryptedSecretManager] backed by Android Keystore.
     * Transparently migrates legacy plaintext or previous-vault entries if present.
     */
    fun retrieveApiKey(context: Context): String? =
        EncryptedSecretManager.getInstance(context).retrieveProviderApiKey(providerId, apiKey)

    /**
     * Retrieves the decrypted API key via [EncryptedSecretManager] and scrubs any legacy
     * plaintext stored in SQLite down to an opaque reference token (`enc_ref:...`).
     */
    suspend fun retrieveApiKeyAndScrubLegacy(
        context: Context,
        dao: ProviderConfigDao? = null
    ): String? {
        val secret = retrieveApiKey(context)
        if (!EncryptedSecretManager.isPlaintextScrubbed(apiKey) || apiKey.startsWith(EncryptedSecretManager.LEGACY_SECRET_REF_PREFIX)) {
            val sanitized = sanitizedForPersistence(context)
            dao?.insertOrUpdate(sanitized)
        }
        return secret
    }

    /**
     * Checks whether a sensitive API key is available in [EncryptedSecretManager] for this provider.
     */
    fun hasConfiguredApiKey(context: Context): Boolean =
        EncryptedSecretManager.getInstance(context).hasProviderApiKey(providerId, apiKey)

    /**
     * Returns a masked representation suitable for diagnostic/status UI without exposing raw keys.
     */
    fun retrieveMaskedApiKey(context: Context): String =
        EncryptedSecretManager.getInstance(context).getMaskedProviderApiKey(providerId, apiKey)

    /**
     * Builds sensitive HTTP authorization headers via [EncryptedSecretManager] on demand.
     */
    fun retrieveSensitiveHeaders(context: Context): Map<String, String> {
        val decrypted = retrieveApiKey(context)?.trim().orEmpty()
        return if (decrypted.isNotEmpty()) {
            mapOf("Authorization" to "Bearer $decrypted")
        } else {
            emptyMap()
        }
    }

    /**
     * Encrypts [rawApiKey] in [EncryptedSecretManager] and returns a copy holding only the
     * opaque reference token in [apiKey] for safe Room persistence.
     */
    fun withEncryptedApiKey(context: Context, rawApiKey: String): ProviderConfigEntity {
        val token = EncryptedSecretManager.getInstance(context).storeProviderApiKey(providerId, rawApiKey)
        return copy(
            apiKey = token,
            updatedAt = System.currentTimeMillis()
        )
    }

    /**
     * Ensures any raw secret or legacy token in [apiKey] is moved into [EncryptedSecretManager]
     * and replaced by its opaque `enc_ref:` token before persisting to SQLite.
     */
    fun sanitizedForPersistence(context: Context): ProviderConfigEntity {
        val secretManager = EncryptedSecretManager.getInstance(context)
        val trimmed = apiKey.trim()
        val refToken = when {
            trimmed.isEmpty() -> {
                if (secretManager.hasProviderApiKey(providerId, null)) {
                    EncryptedSecretManager.makeReferenceToken(providerId)
                } else {
                    ""
                }
            }
            trimmed.startsWith(EncryptedSecretManager.SECRET_REF_PREFIX) -> trimmed
            trimmed.startsWith(EncryptedSecretManager.LEGACY_SECRET_REF_PREFIX) -> {
                if (secretManager.hasProviderApiKey(providerId, trimmed)) {
                    EncryptedSecretManager.makeReferenceToken(providerId)
                } else {
                    ""
                }
            }
            else -> secretManager.storeProviderApiKey(providerId, trimmed)
        }
        return if (refToken == apiKey) this else copy(apiKey = refToken, updatedAt = System.currentTimeMillis())
    }

    override fun toString(): String {
        val safeKeyRef = if (EncryptedSecretManager.isReferenceToken(apiKey)) apiKey else "[REDACTED]"
        return "ProviderConfigEntity(providerId='$providerId', apiKeyRef='$safeKeyRef', endpointUrl='$endpointUrl', isEnabled=$isEnabled, customNotes='$customNotes', updatedAt=$updatedAt)"
    }

    companion object {
        /**
         * Creates a [ProviderConfigEntity] whose [rawApiKey] is immediately encrypted via
         * Android Keystore ([EncryptedSecretManager]) and replaced by an opaque reference token.
         */
        fun createSecure(
            context: Context,
            providerId: String,
            rawApiKey: String,
            endpointUrl: String,
            isEnabled: Boolean = true,
            customNotes: String = "",
            updatedAt: Long = System.currentTimeMillis()
        ): ProviderConfigEntity {
            val cleanInput = rawApiKey.trim()
            val secretManager = EncryptedSecretManager.getInstance(context)
            val storedToken = when {
                cleanInput.isEmpty() || cleanInput.contains("••••") || EncryptedSecretManager.isReferenceToken(cleanInput) -> {
                    if (secretManager.hasProviderApiKey(providerId, null)) {
                        EncryptedSecretManager.makeReferenceToken(providerId)
                    } else {
                        ""
                    }
                }
                else -> secretManager.storeProviderApiKey(providerId, cleanInput)
            }
            return ProviderConfigEntity(
                providerId = providerId,
                apiKey = storedToken,
                endpointUrl = endpointUrl.trim(),
                isEnabled = isEnabled,
                customNotes = customNotes,
                updatedAt = updatedAt
            )
        }
    }
}
