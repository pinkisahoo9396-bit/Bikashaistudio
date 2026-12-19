package com.example.security

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engines.di.CinemaEnginesModule
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecurityEncryptedSecretManagerTest {

    private lateinit var app: Application
    private lateinit var manager: EncryptedSecretManager

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        manager = EncryptedSecretManager.getInstance(app)
        manager.clearAllSecrets()
    }

    @After
    fun tearDown() {
        manager.clearAllSecrets()
    }

    @Test
    fun saveSecretAndGetSecret_encryptsPayloadWithoutPlaintextLeak() {
        val rawSecret = "sk-live-security-keystore-vault-987654"

        assertFalse(manager.hasSecret("veo_key"))
        assertNull(manager.getSecret("veo_key"))

        assertTrue(manager.saveSecret("veo_key", rawSecret))
        assertTrue(manager.hasSecret("veo_key"))
        assertEquals(rawSecret, manager.getSecret("veo_key"))

        val prefs = app.getSharedPreferences("bikash_cinema_encrypted_secret_store", Context.MODE_PRIVATE)
        for ((k, v) in prefs.all) {
            assertFalse(
                "Plaintext leaked in key $k",
                v.toString().contains(rawSecret)
            )
        }
        assertTrue(prefs.contains("enc_veo_key"))
        assertTrue(prefs.contains("iv_veo_key"))

        assertTrue(manager.removeSecret("veo_key"))
        assertFalse(manager.hasSecret("veo_key"))
        assertNull(manager.getSecret("veo_key"))
    }

    @Test
    fun saveSecret_rejectsBlankAndIgnoresReferenceTokens() {
        assertFalse(manager.saveSecret("", "secret"))
        assertFalse(manager.saveSecret("key", "   "))
        assertFalse(manager.saveSecret("key", "enc_ref:provider_api_key_test"))
        assertFalse(manager.saveSecret("key", "sk-1••••9999"))
    }

    @Test
    fun diModuleProvidesSingletonSecurityEncryptedSecretManager() {
        val first = CinemaEnginesModule.provideSecurityEncryptedSecretManager(app)
        val second = CinemaEnginesModule.provideSecurityEncryptedSecretManager(app)
        assertSame(first, second)
    }

    @Test
    fun geminiAndServiceCredentials_encryptAndRetrieveWithoutPlaintextExposure() {
        val geminiKey = "AIzaSy-Security-Pkg-Gemini-Test-123456"
        assertTrue(manager.storeGeminiApiKey(geminiKey))
        assertTrue(manager.hasGeminiApiKey())
        assertEquals(geminiKey, manager.getGeminiApiKey())

        val token = manager.storeProviderApiKey("google-veo", "sk-veo-test-key-9876")
        assertTrue(token.startsWith(EncryptedSecretManager.SECRET_REF_PREFIX))
        assertTrue(manager.hasProviderApiKey("google-veo"))
        assertEquals("sk-veo-test-key-9876", manager.retrieveProviderApiKey("google-veo"))
        assertTrue(manager.clearGeminiApiKey())
        assertFalse(manager.hasGeminiApiKey())
    }

    @Test
    fun encryptAndDecrypt_roundTripsSensitiveStringsSafely() {
        val secret = "sensitive-api-credential-xyz-999"
        val encrypted = manager.encrypt(secret)
        assertTrue(encrypted != null && encrypted.contains(":") && !encrypted.contains(secret))
        assertEquals(secret, manager.decrypt(encrypted!!))
        assertNull(manager.decrypt("malformed"))
        assertNull(manager.encrypt("   "))
    }
}
