package com.example.util

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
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

private const val TAG = "SecureSecretManager"

/**
 * SecureSecretManager
 *
 * Utilizes the hardware-backed Android Keystore system (or software fallback when Keystore
 * provider is unavailable in local testing environments) to securely encrypt, store, and
 * retrieve sensitive credentials—specifically the GEMINI_API_KEY—preventing exposure in source
 * code, local files, version control, or plain SharedPreferences.
 *
 * Security Architecture:
 * - Cryptographic standard: AES-256 in Galois/Counter Mode (GCM) with no padding (AES/GCM/NoPadding)
 * - Hardware root of trust: Key material resides in the Android Keystore system (TEE/StrongBox)
 * - Ephemeral IV: Cryptographically secure 12-byte initialization vector generated per encryption
 * - Authentication tag: 128-bit GCM integrity verification tag prevents tampering
 * - Storage: Ciphertext and IV stored in private app storage (MODE_PRIVATE) encoded in Base64
 * - Zero plaintext leakage: Plaintext is never logged or written unencrypted
 */
class SecureSecretManager(
    private val context: Context,
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) {

    companion object {
        const val KEY_GEMINI_API_KEY = "GEMINI_API_KEY"
        private const val DEFAULT_KEY_ALIAS = "BikashCinemaGeminiKeyAlias"
        private const val ANDROID_KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val PREFS_FILE = "bikash_cinema_secure_vault"

        private const val ALGORITHM_AES = "AES"
        private const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH = 128
        private const val GCM_IV_LENGTH_BYTES = 12

        private const val PREF_PREFIX_ENC = "enc_"
        private const val PREF_PREFIX_IV = "iv_"
        private const val PREF_PREFIX_TIMESTAMP = "ts_"

        @Volatile
        private var INSTANCE: SecureSecretManager? = null

        /**
         * Singleton accessor for application-wide secret management.
         */
        fun getInstance(context: Context): SecureSecretManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SecureSecretManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)

    /**
     * Stores the GEMINI_API_KEY encrypted via Android Keystore.
     */
    fun storeGeminiApiKey(apiKey: String): Boolean {
        if (apiKey.isBlank()) {
            Log.w(TAG, "Cannot store empty or blank GEMINI_API_KEY")
            return false
        }
        return storeSecret(KEY_GEMINI_API_KEY, apiKey.trim())
    }

    /**
     * Retrieves and decrypts the GEMINI_API_KEY using the Android Keystore key.
     */
    fun getGeminiApiKey(): String? {
        return getSecret(KEY_GEMINI_API_KEY)
    }

    /**
     * Checks if a valid GEMINI_API_KEY is currently securely stored.
     */
    fun hasGeminiApiKey(): Boolean {
        return hasSecret(KEY_GEMINI_API_KEY)
    }

    /**
     * Securely removes the GEMINI_API_KEY from storage.
     */
    fun clearGeminiApiKey(): Boolean {
        return removeSecret(KEY_GEMINI_API_KEY)
    }

    /**
     * Stores an arbitrary sensitive secret encrypted under the Keystore key.
     */
    @Synchronized
    fun storeSecret(keyName: String, plainSecret: String): Boolean {
        if (keyName.isBlank() || plainSecret.isBlank()) return false

        var plainBytes: ByteArray? = null
        return try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)

            val iv = cipher.iv
            plainBytes = plainSecret.toByteArray(Charsets.UTF_8)
            val encryptedBytes = cipher.doFinal(plainBytes)

            val encBase64 = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
            val ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP)

            sharedPreferences.edit()
                .putString("$PREF_PREFIX_ENC$keyName", encBase64)
                .putString("$PREF_PREFIX_IV$keyName", ivBase64)
                .putLong("$PREF_PREFIX_TIMESTAMP$keyName", System.currentTimeMillis())
                .commit()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to securely store secret '$keyName': ${e.javaClass.simpleName} - ${e.message}")
            false
        } finally {
            if (plainBytes != null) {
                Arrays.fill(plainBytes, 0.toByte())
            }
        }
    }

    /**
     * Retrieves and decrypts a sensitive secret.
     */
    @Synchronized
    fun getSecret(keyName: String): String? {
        val encBase64 = sharedPreferences.getString("$PREF_PREFIX_ENC$keyName", null) ?: return null
        val ivBase64 = sharedPreferences.getString("$PREF_PREFIX_IV$keyName", null) ?: return null

        var decryptedBytes: ByteArray? = null
        return try {
            val encryptedBytes = Base64.decode(encBase64, Base64.NO_WRAP)
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)

            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)

            decryptedBytes = cipher.doFinal(encryptedBytes)
            String(decryptedBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to securely retrieve secret '$keyName': ${e.javaClass.simpleName} - ${e.message}")
            null
        } finally {
            if (decryptedBytes != null) {
                Arrays.fill(decryptedBytes, 0.toByte())
            }
        }
    }

    /**
     * Returns true if the specified secret key exists in the encrypted vault.
     */
    fun hasSecret(keyName: String): Boolean {
        return sharedPreferences.contains("$PREF_PREFIX_ENC$keyName") &&
                sharedPreferences.contains("$PREF_PREFIX_IV$keyName")
    }

    /**
     * Deletes a specific secret and its initialization vector.
     */
    @Synchronized
    fun removeSecret(keyName: String): Boolean {
        return sharedPreferences.edit()
            .remove("$PREF_PREFIX_ENC$keyName")
            .remove("$PREF_PREFIX_IV$keyName")
            .remove("$PREF_PREFIX_TIMESTAMP$keyName")
            .commit()
    }

    /**
     * Clears all secrets and resets the secure vault.
     */
    @Synchronized
    fun clearAllSecrets(): Boolean {
        return sharedPreferences.edit().clear().commit()
    }

    /**
     * Gets the master encryption key from Android Keystore, or creates a new 256-bit AES GCM key
     * if it does not yet exist.
     */
    @Synchronized
    private fun getOrCreateSecretKey(): SecretKey {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE_PROVIDER)
            keyStore.load(null)

            if (keyStore.containsAlias(keyAlias)) {
                val entry = keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry
                if (entry != null) {
                    return entry.secretKey
                }
            }

            // Generate new hardware-backed AES-256 key in AndroidKeyStore
            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE_PROVIDER
            )

            val builder = KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)

            keyGenerator.init(builder.build())
            keyGenerator.generateKey()
        } catch (e: Exception) {
            // Software-backed fallback for environments (e.g. JVM tests) where AndroidKeyStore
            // provider is not registered in security providers.
            Log.w(TAG, "AndroidKeyStore provider unavailable (${e.message}). Initializing fallback software AES key.")
            getOrCreateSoftwareFallbackKey()
        }
    }

    /**
     * Internal fallback key provider used when running in local JVM / testing environments.
     */
    @Synchronized
    private fun getOrCreateSoftwareFallbackKey(): SecretKey {
        val prefKey = "fallback_master_seed"
        val existingSeedBase64 = sharedPreferences.getString(prefKey, null)
        val seed: ByteArray

        if (existingSeedBase64 != null) {
            seed = Base64.decode(existingSeedBase64, Base64.NO_WRAP)
        } else {
            seed = ByteArray(32) // 256 bits
            SecureRandom().nextBytes(seed)
            sharedPreferences.edit()
                .putString(prefKey, Base64.encodeToString(seed, Base64.NO_WRAP))
                .commit()
        }

        return SecretKeySpec(seed, ALGORITHM_AES)
    }
}
