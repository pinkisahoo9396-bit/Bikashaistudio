package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Arrays
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val TAG = "EncryptedSecretManager"

/**
 * EncryptedSecretManager
 *
 * Canonical Android Keystore-backed credential vault for sensitive API keys and provider tokens.
 * Encrypts secrets with AES-256-GCM (`AES/GCM/NoPadding`), per-encryption 12-byte ephemeral IVs,
 * and 128-bit GCM authentication tags, storing only encrypted payloads in `MODE_PRIVATE` storage.
 *
 * In local JVM/Robolectric unit test environments where the `AndroidKeyStore` JCA provider is
 * unavailable, a per-app software AES-256 fallback key stored in private preferences is used so
 * cryptographic round-trips remain deterministic and testable without plaintext exposure.
 */
class EncryptedSecretManager(
    private val context: Context,
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) {

    companion object {
        const val KEY_GEMINI_API_KEY = "GEMINI_API_KEY"
        const val SECRET_REF_PREFIX = "enc_ref:"
        const val LEGACY_SECRET_REF_PREFIX = "sec_ref:"

        private const val DEFAULT_KEY_ALIAS = "BikashCinemaProviderMasterKey"
        private const val ANDROID_KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val PREFS_FILE = "bikash_cinema_encrypted_secret_store"

        private const val ALGORITHM_AES = "AES"
        private const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128

        private const val PREF_PREFIX_ENC = "enc_"
        private const val PREF_PREFIX_IV = "iv_"
        private const val PREF_PREFIX_TS = "ts_"
        private const val KEY_FALLBACK_SEED = "fallback_keystore_seed"

        @Volatile
        private var INSTANCE: EncryptedSecretManager? = null

        fun getInstance(context: Context): EncryptedSecretManager {
            val appCtx = context.applicationContext
            val existing = INSTANCE
            if (existing != null && existing.appContext === appCtx) {
                return existing
            }
            return synchronized(this) {
                val synced = INSTANCE
                if (synced != null && synced.appContext === appCtx) {
                    synced
                } else {
                    EncryptedSecretManager(appCtx).also { INSTANCE = it }
                }
            }
        }

        fun providerSecretKeyName(providerId: String): String =
            "provider_api_key_${providerId.trim()}"

        fun makeReferenceToken(providerId: String): String =
            "$SECRET_REF_PREFIX${providerSecretKeyName(providerId)}"

        fun isReferenceToken(value: String?): Boolean {
            if (value.isNullOrBlank()) return false
            return value.startsWith(SECRET_REF_PREFIX) || value.startsWith(LEGACY_SECRET_REF_PREFIX)
        }

        fun isPlaintextScrubbed(value: String?): Boolean =
            value.isNullOrBlank() || isReferenceToken(value)

        fun maskSecret(rawSecret: String?): String {
            val clean = rawSecret?.trim().orEmpty()
            if (clean.isEmpty()) return "NOT_CONFIGURED"
            return if (clean.length <= 8) {
                "••••••••"
            } else {
                "${clean.take(4)}••••${clean.takeLast(4)}"
            }
        }
    }

    private val appContext: Context = context.applicationContext
    private val sharedPreferences: SharedPreferences =
        appContext.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)

    /**
     * Encrypts [plainText] using Android Keystore (`AES/GCM/NoPadding`) and returns a Base64
     * `"iv:ciphertext"` payload, or null on blank input / failure.
     */
    @Synchronized
    fun encrypt(plainText: String): String? {
        val cleanValue = plainText.trim()
        if (cleanValue.isEmpty()) return null
        var plainBytes: ByteArray? = null
        return try {
            val masterKey = getOrCreateMasterKey()
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, masterKey)

            val iv = cipher.iv
            plainBytes = cleanValue.toByteArray(Charsets.UTF_8)
            val encryptedBytes = cipher.doFinal(plainBytes)

            val ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val encBase64 = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
            "$ivBase64:$encBase64"
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encrypt string payload: ${e.javaClass.simpleName}")
            null
        } finally {
            if (plainBytes != null) {
                Arrays.fill(plainBytes, 0.toByte())
            }
        }
    }

    /**
     * Decrypts a `"iv:ciphertext"` payload produced by [encrypt] using Android Keystore (`AES/GCM/NoPadding`).
     */
    @Synchronized
    fun decrypt(encryptedPayload: String): String? {
        val parts = encryptedPayload.trim().split(":")
        if (parts.size != 2) return null
        var decryptedBytes: ByteArray? = null
        return try {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val encryptedBytes = Base64.decode(parts[1], Base64.NO_WRAP)

            val masterKey = getOrCreateMasterKey()
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, masterKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))

            decryptedBytes = cipher.doFinal(encryptedBytes)
            String(decryptedBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decrypt string payload: ${e.javaClass.simpleName}")
            null
        } finally {
            if (decryptedBytes != null) {
                Arrays.fill(decryptedBytes, 0.toByte())
            }
        }
    }

    /**
     * Encrypts and stores [value] under [keyName] using the Android Keystore AES-256-GCM key.
     */
    @Synchronized
    fun saveSecret(keyName: String, value: String): Boolean {
        val cleanKey = keyName.trim()
        val cleanValue = value.trim()
        if (cleanKey.isEmpty() || cleanValue.isEmpty()) {
            return false
        }
        if (isReferenceToken(cleanValue) || cleanValue.contains("••••")) {
            return hasSecret(cleanKey)
        }

        val payload = encrypt(cleanValue) ?: return false
        val parts = payload.split(":")
        if (parts.size != 2) return false

        return sharedPreferences.edit()
            .putString("$PREF_PREFIX_ENC$cleanKey", parts[1])
            .putString("$PREF_PREFIX_IV$cleanKey", parts[0])
            .putLong("$PREF_PREFIX_TS$cleanKey", System.currentTimeMillis())
            .commit()
    }

    /**
     * Retrieves and decrypts the secret stored under [keyName], or null if missing/corrupted.
     */
    @Synchronized
    fun getSecret(keyName: String): String? {
        val cleanKey = keyName.trim()
        if (cleanKey.isEmpty()) return null

        val encBase64 = sharedPreferences.getString("$PREF_PREFIX_ENC$cleanKey", null) ?: return null
        val ivBase64 = sharedPreferences.getString("$PREF_PREFIX_IV$cleanKey", null) ?: return null
        return decrypt("$ivBase64:$encBase64")
    }

    fun hasSecret(keyName: String): Boolean {
        val cleanKey = keyName.trim()
        if (cleanKey.isEmpty()) return false
        return sharedPreferences.contains("$PREF_PREFIX_ENC$cleanKey") &&
            sharedPreferences.contains("$PREF_PREFIX_IV$cleanKey")
    }

    @Synchronized
    fun removeSecret(keyName: String): Boolean {
        val cleanKey = keyName.trim()
        if (cleanKey.isEmpty()) return false
        return sharedPreferences.edit()
            .remove("$PREF_PREFIX_ENC$cleanKey")
            .remove("$PREF_PREFIX_IV$cleanKey")
            .remove("$PREF_PREFIX_TS$cleanKey")
            .commit()
    }

    @Synchronized
    fun clearAllSecrets(): Boolean {
        return sharedPreferences.edit().clear().commit()
    }

    /** Convenience alias for [saveSecret] preserved from consolidated util facade. */
    fun storeApiKey(keyId: String, rawApiKey: String): Boolean = saveSecret(keyId, rawApiKey)

    /** Convenience alias for [getSecret] preserved from consolidated util facade. */
    fun retrieveApiKey(keyId: String): String? = getSecret(keyId)

    /** Convenience alias for [hasSecret] preserved from consolidated util facade. */
    fun hasApiKey(keyId: String): Boolean = hasSecret(keyId)

    /** Convenience alias for [removeSecret] preserved from consolidated util facade. */
    fun removeApiKey(keyId: String): Boolean = removeSecret(keyId)

    /** Convenience alias for [clearAllSecrets] preserved from consolidated util facade. */
    fun clearAllApiKeys(): Boolean = clearAllSecrets()

    /**
     * Encrypts and stores the GEMINI_API_KEY via Android Keystore, removing any legacy vault copy.
     */
    fun storeGeminiApiKey(apiKey: String): Boolean {
        val clean = apiKey.trim()
        if (clean.isEmpty()) return false
        val stored = saveSecret(KEY_GEMINI_API_KEY, clean)
        if (stored) {
            runCatching { com.example.util.SecureSecretManager.getInstance(appContext).clearGeminiApiKey() }
        }
        return stored
    }

    /**
     * Retrieves and decrypts the GEMINI_API_KEY, migrating any legacy vault secret automatically.
     */
    fun getGeminiApiKey(): String? {
        getSecret(KEY_GEMINI_API_KEY)?.let { return it }
        val legacy = runCatching { com.example.util.SecureSecretManager.getInstance(appContext).getGeminiApiKey() }.getOrNull()
        if (!legacy.isNullOrBlank()) {
            if (saveSecret(KEY_GEMINI_API_KEY, legacy)) {
                runCatching { com.example.util.SecureSecretManager.getInstance(appContext).clearGeminiApiKey() }
            }
            return legacy
        }
        return null
    }

    fun hasGeminiApiKey(): Boolean {
        if (hasSecret(KEY_GEMINI_API_KEY)) return true
        val legacy = runCatching { com.example.util.SecureSecretManager.getInstance(appContext).getGeminiApiKey() }.getOrNull()
        if (!legacy.isNullOrBlank()) {
            if (saveSecret(KEY_GEMINI_API_KEY, legacy)) {
                runCatching { com.example.util.SecureSecretManager.getInstance(appContext).clearGeminiApiKey() }
            }
            return true
        }
        return false
    }

    fun clearGeminiApiKey(): Boolean {
        val removedCurrent = removeSecret(KEY_GEMINI_API_KEY)
        val removedLegacy = runCatching { com.example.util.SecureSecretManager.getInstance(appContext).clearGeminiApiKey() }.getOrDefault(false)
        return removedCurrent || removedLegacy
    }

    /**
     * Encrypts [rawApiKey] for [providerId] and returns an opaque SQLite-safe reference token.
     */
    fun storeProviderApiKey(providerId: String, rawApiKey: String): String {
        val keyName = providerSecretKeyName(providerId)
        val cleanInput = rawApiKey.trim()
        if (cleanInput.isEmpty()) return ""

        if (isReferenceToken(cleanInput) || cleanInput.contains("••••")) {
            return if (hasProviderApiKey(providerId, cleanInput)) makeReferenceToken(providerId) else ""
        }

        val stored = saveSecret(keyName, cleanInput)
        runCatching { com.example.util.SecureSecretManager.getInstance(appContext).removeSecret(keyName) }
        return if (stored) makeReferenceToken(providerId) else ""
    }

    /**
     * Retrieves and decrypts the service credential for [providerId], migrating legacy secrets.
     */
    fun retrieveProviderApiKey(
        providerId: String,
        fallbackStoredValue: String? = null
    ): String? {
        val keyName = providerSecretKeyName(providerId)
        getSecret(keyName)?.let { return it }

        val legacyManager = com.example.util.SecureSecretManager.getInstance(appContext)
        val legacyVaultSecret = legacyManager.getSecret(keyName)
        if (!legacyVaultSecret.isNullOrBlank()) {
            if (saveSecret(keyName, legacyVaultSecret)) {
                legacyManager.removeSecret(keyName)
            }
            return legacyVaultSecret
        }

        val candidate = fallbackStoredValue?.trim().orEmpty()
        if (candidate.isNotEmpty() && !isReferenceToken(candidate) && !candidate.contains("••••")) {
            saveSecret(keyName, candidate)
            return candidate
        }

        return null
    }

    fun hasProviderApiKey(
        providerId: String,
        fallbackStoredValue: String? = null
    ): Boolean {
        val keyName = providerSecretKeyName(providerId)
        if (hasSecret(keyName)) return true

        val legacyManager = com.example.util.SecureSecretManager.getInstance(appContext)
        if (legacyManager.hasSecret(keyName)) {
            val migrated = legacyManager.getSecret(keyName)
            if (!migrated.isNullOrBlank() && saveSecret(keyName, migrated)) {
                legacyManager.removeSecret(keyName)
                return true
            }
            return true
        }

        val candidate = fallbackStoredValue?.trim().orEmpty()
        if (candidate.isNotEmpty() && !isReferenceToken(candidate) && !candidate.contains("••••")) {
            return saveSecret(keyName, candidate)
        }
        return false
    }

    fun removeProviderApiKey(providerId: String): Boolean {
        val keyName = providerSecretKeyName(providerId)
        val removedCurrent = removeSecret(keyName)
        val removedLegacy = runCatching { com.example.util.SecureSecretManager.getInstance(appContext).removeSecret(keyName) }
            .getOrDefault(false)
        return removedCurrent || removedLegacy
    }

    fun getMaskedProviderApiKey(
        providerId: String,
        fallbackStoredValue: String? = null
    ): String {
        val resolved = retrieveProviderApiKey(providerId, fallbackStoredValue)
        return maskSecret(resolved)
    }

    @Synchronized
    private fun getOrCreateMasterKey(): SecretKey {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE_PROVIDER)
            keyStore.load(null)

            if (keyStore.containsAlias(keyAlias)) {
                val entry = keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry
                if (entry != null) {
                    return entry.secretKey
                }
            }

            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE_PROVIDER
            )
            val spec = KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()

            keyGenerator.init(spec)
            keyGenerator.generateKey()
        } catch (e: Exception) {
            Log.w(TAG, "AndroidKeyStore unavailable (${e.javaClass.simpleName}); using software fallback key.")
            getOrCreateSoftwareFallbackKey()
        }
    }

    @Synchronized
    private fun getOrCreateSoftwareFallbackKey(): SecretKey {
        val existingSeedBase64 = sharedPreferences.getString(KEY_FALLBACK_SEED, null)
        val seed: ByteArray = if (existingSeedBase64 != null) {
            Base64.decode(existingSeedBase64, Base64.NO_WRAP)
        } else {
            ByteArray(32).also { generated ->
                SecureRandom().nextBytes(generated)
                sharedPreferences.edit()
                    .putString(KEY_FALLBACK_SEED, Base64.encodeToString(generated, Base64.NO_WRAP))
                    .commit()
            }
        }
        return SecretKeySpec(seed, ALGORITHM_AES)
    }
}
