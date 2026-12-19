package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.SecureSecretManager
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric unit tests verifying SecureSecretManager cryptographic operations,
 * Android Keystore integration, AES-256 GCM encryption, and prevention of plaintext exposure.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecureSecretManagerTest {

    private lateinit var application: Application
    private lateinit var secretManager: SecureSecretManager

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        secretManager = SecureSecretManager(application, "TestGeminiKeyAlias")
        secretManager.clearAllSecrets()
    }

    @Test
    fun testStoreAndRetrieveGeminiApiKey() {
        val testApiKey = "AIzaSyD-TEST-GEMINI-API-KEY-7890abcdef12345"

        assertFalse("Should not have key initially", secretManager.hasGeminiApiKey())
        assertNull("Should return null before storing", secretManager.getGeminiApiKey())

        val stored = secretManager.storeGeminiApiKey(testApiKey)
        assertTrue("storeGeminiApiKey should succeed", stored)
        assertTrue("hasGeminiApiKey should be true", secretManager.hasGeminiApiKey())

        val retrievedKey = secretManager.getGeminiApiKey()
        assertNotNull("Retrieved key should not be null", retrievedKey)
        assertEquals("Retrieved key should match original", testApiKey, retrievedKey)
    }

    @Test
    fun testPlaintextKeyNeverExposedInSharedPreferences() {
        val testApiKey = "SUPER-SECRET-GEMINI-KEY-EXPOSURE-TEST"
        secretManager.storeGeminiApiKey(testApiKey)

        // Read raw SharedPreferences file directly
        val rawPrefs = application.getSharedPreferences("bikash_cinema_secure_vault", Context.MODE_PRIVATE)
        val allEntries = rawPrefs.all

        // Verify that the plaintext key never appears anywhere in raw storage
        for ((key, value) in allEntries) {
            val stringValue = value.toString()
            assertFalse(
                "Plaintext secret must NEVER appear in raw storage! Found in key '$key'",
                stringValue.contains(testApiKey)
            )
        }

        // Verify IV and ciphertext exist
        assertTrue(rawPrefs.contains("enc_GEMINI_API_KEY"))
        assertTrue(rawPrefs.contains("iv_GEMINI_API_KEY"))
    }

    @Test
    fun testClearGeminiApiKey() {
        val testApiKey = "AIzaSyD-CLEAR-TEST-KEY"
        secretManager.storeGeminiApiKey(testApiKey)
        assertTrue(secretManager.hasGeminiApiKey())

        val cleared = secretManager.clearGeminiApiKey()
        assertTrue("clearGeminiApiKey should succeed", cleared)
        assertFalse("hasGeminiApiKey should now be false", secretManager.hasGeminiApiKey())
        assertNull("getGeminiApiKey should return null", secretManager.getGeminiApiKey())
    }

    @Test
    fun testRejectBlankOrEmptyApiKey() {
        assertFalse("Empty key should be rejected", secretManager.storeGeminiApiKey(""))
        assertFalse("Whitespace key should be rejected", secretManager.storeGeminiApiKey("   "))
        assertFalse(secretManager.hasGeminiApiKey())
    }

    @Test
    fun testStoreAndRetrieveGenericSecrets() {
        val customKey = "VEO_API_KEY"
        val customSecret = "veo-secret-token-xyz-123"

        val stored = secretManager.storeSecret(customKey, customSecret)
        assertTrue(stored)
        assertTrue(secretManager.hasSecret(customKey))
        assertEquals(customSecret, secretManager.getSecret(customKey))

        secretManager.removeSecret(customKey)
        assertFalse(secretManager.hasSecret(customKey))
        assertNull(secretManager.getSecret(customKey))
    }

    @Test
    fun testClearAllSecrets() {
        secretManager.storeGeminiApiKey("key-1")
        secretManager.storeSecret("CUSTOM_TOKEN", "token-2")

        assertTrue(secretManager.hasGeminiApiKey())
        assertTrue(secretManager.hasSecret("CUSTOM_TOKEN"))

        secretManager.clearAllSecrets()

        assertFalse(secretManager.hasGeminiApiKey())
        assertFalse(secretManager.hasSecret("CUSTOM_TOKEN"))
    }

    @Test
    fun testSingletonInstance() {
        val instance1 = SecureSecretManager.getInstance(application)
        val instance2 = SecureSecretManager.getInstance(application)
        assertSame("getInstance should return the same singleton instance", instance1, instance2)
    }
}
