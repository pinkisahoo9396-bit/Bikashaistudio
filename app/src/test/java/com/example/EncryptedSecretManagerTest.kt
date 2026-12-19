package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.ProviderConfigEntity
import com.example.security.EncryptedSecretManager
import com.example.util.SecureSecretManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EncryptedSecretManagerTest {

    private lateinit var app: Application
    private lateinit var secretManager: EncryptedSecretManager
    private lateinit var database: CinemaAppDatabase

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        secretManager = EncryptedSecretManager(app, "TestEncryptedProviderMasterKey")
        secretManager.clearAllApiKeys()
        EncryptedSecretManager.getInstance(app).clearAllApiKeys()
        SecureSecretManager.getInstance(app).clearAllSecrets()
        database = Room.inMemoryDatabaseBuilder(app, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        secretManager.clearAllApiKeys()
        EncryptedSecretManager.getInstance(app).clearAllApiKeys()
        SecureSecretManager.getInstance(app).clearAllSecrets()
        database.close()
    }

    @Test
    fun storeAndRetrieveApiKey_encryptsInPreferencesWithoutPlaintextExposure() {
        val rawApiKey = "sk-live-encrypted-keystore-test-token-445566"

        assertFalse(secretManager.hasApiKey("runway_key"))
        assertNull(secretManager.retrieveApiKey("runway_key"))

        assertTrue(secretManager.storeApiKey("runway_key", rawApiKey))
        assertTrue(secretManager.hasApiKey("runway_key"))
        assertEquals(rawApiKey, secretManager.retrieveApiKey("runway_key"))

        val rawPrefs = app.getSharedPreferences("bikash_cinema_encrypted_secret_store", Context.MODE_PRIVATE)
        for ((entryKey, entryVal) in rawPrefs.all) {
            assertFalse(
                "Plaintext key leaked into SharedPreferences entry '$entryKey'",
                entryVal.toString().contains(rawApiKey)
            )
        }
        assertTrue(rawPrefs.contains("enc_runway_key"))
        assertTrue(rawPrefs.contains("iv_runway_key"))
    }

    @Test
    fun providerConfigEntity_createSecureAndRetrieveSensitiveConfigurationViaEncryptedSecretManager() = runBlocking {
        val rawKey = "sk-veo-enterprise-secret-998877"
        val dao = database.providerConfigDao()

        val secureEntity = ProviderConfigEntity.createSecure(
            context = app,
            providerId = "google-veo",
            rawApiKey = rawKey,
            endpointUrl = "https://proxy.bikashstudio.example/veo",
            isEnabled = true,
            customNotes = "Veo Production Endpoint"
        )
        dao.insertOrUpdate(secureEntity)

        val loaded = dao.getConfig("google-veo")
        assertNotNull(loaded)
        loaded!!

        // Room column never holds raw secret
        assertFalse(loaded.apiKey.contains(rawKey))
        assertTrue(loaded.apiKey.startsWith(EncryptedSecretManager.SECRET_REF_PREFIX))
        assertFalse(loaded.toString().contains(rawKey))

        // Entity retrieves all sensitive configuration through EncryptedSecretManager
        assertTrue(loaded.hasConfiguredApiKey(app))
        assertEquals(rawKey, loaded.retrieveApiKey(app))
        assertEquals("sk-v••••8877", loaded.retrieveMaskedApiKey(app))
        assertEquals(
            mapOf("Authorization" to "Bearer $rawKey"),
            loaded.retrieveSensitiveHeaders(app)
        )

        // Key rotation through Entity keeps SQLite opaque
        val rotatedSecret = "sk-veo-rotated-secret-112233"
        val rotatedEntity = loaded.withEncryptedApiKey(app, rotatedSecret)
        dao.insertOrUpdate(rotatedEntity)

        val reloaded = dao.getConfig("google-veo")!!
        assertFalse(reloaded.apiKey.contains(rotatedSecret))
        assertEquals(rotatedSecret, reloaded.retrieveApiKey(app))
        assertEquals(mapOf("Authorization" to "Bearer $rotatedSecret"), reloaded.retrieveSensitiveHeaders(app))
    }

    @Test
    fun providerConfigEntity_migratesLegacyPlaintextAndLegacyVaultRowsTransparently() = runBlocking {
        val dao = database.providerConfigDao()

        // Case 1: Legacy plaintext row in Room SQLite
        val legacyRaw = "AIzaSyLegacyRawKeyInSqlite9900"
        val legacyRow = ProviderConfigEntity(
            providerId = "seedance-video",
            apiKey = legacyRaw,
            endpointUrl = "https://seedance.bikashstudio.example/api",
            isEnabled = true,
            customNotes = "Keep notes"
        )
        assertFalse("toString must redact unmigrated raw apiKey", legacyRow.toString().contains(legacyRaw))
        dao.insertOrUpdate(legacyRow)

        val fetched = dao.getConfig("seedance-video")!!
        val decrypted = fetched.retrieveApiKeyAndScrubLegacy(app, dao)
        assertEquals(legacyRaw, decrypted)

        val scrubbed = dao.getConfig("seedance-video")!!
        assertFalse(scrubbed.apiKey.contains(legacyRaw))
        assertTrue(scrubbed.apiKey.startsWith(EncryptedSecretManager.SECRET_REF_PREFIX))
        assertEquals("Keep notes", scrubbed.customNotes)
        assertEquals("https://seedance.bikashstudio.example/api", scrubbed.endpointUrl)

        // Case 2: Legacy SecureSecretManager (sec_ref:) secret migrated on retrieval
        val legacySecureSecret = "sk-legacy-sec-ref-token-7766"
        val keyAlias = EncryptedSecretManager.providerSecretKeyName("runway-gen3")
        SecureSecretManager.getInstance(app).storeSecret(keyAlias, legacySecureSecret)
        val secRefRow = ProviderConfigEntity(
            providerId = "runway-gen3",
            apiKey = "${EncryptedSecretManager.LEGACY_SECRET_REF_PREFIX}$keyAlias",
            endpointUrl = "https://runway.bikashstudio.example/v3",
            isEnabled = true
        )
        dao.insertOrUpdate(secRefRow)

        val resolvedFromLegacyVault = secRefRow.retrieveApiKeyAndScrubLegacy(app, dao)
        assertEquals(legacySecureSecret, resolvedFromLegacyVault)
        assertFalse("Legacy vault entry should be moved cleanly", SecureSecretManager.getInstance(app).hasSecret(keyAlias))
        assertTrue(EncryptedSecretManager.getInstance(app).hasApiKey(keyAlias))
        assertEquals(
            EncryptedSecretManager.makeReferenceToken("runway-gen3"),
            dao.getConfig("runway-gen3")!!.apiKey
        )
    }

    @Test
    fun rejectBlankAndClearKeys_behavesSafely() {
        assertFalse(secretManager.storeApiKey("empty_id", ""))
        assertFalse(secretManager.storeApiKey("   ", "valid-secret"))
        assertEquals("NOT_CONFIGURED", secretManager.getMaskedProviderApiKey("missing-provider"))

        assertTrue(secretManager.storeApiKey("k1", "secret-1"))
        assertTrue(secretManager.removeApiKey("k1"))
        assertFalse(secretManager.hasApiKey("k1"))
        assertNull(secretManager.retrieveApiKey("k1"))
    }

    @Test
    fun diModuleProvidesSingletonAndGeminiKeyMigratesWithoutPlaintext() {
        val provided1 = com.example.engines.di.CinemaEnginesModule.provideSecurityEncryptedSecretManager(app)
        val provided2 = com.example.engines.di.CinemaEnginesModule.provideSecurityEncryptedSecretManager(app)
        assertSame(provided1, provided2)

        val geminiSecret = "AIzaSy-DI-Encrypted-Gemini-Test-001122"
        SecureSecretManager.getInstance(app).storeGeminiApiKey(geminiSecret)

        assertTrue(provided1.hasGeminiApiKey())
        assertEquals(geminiSecret, provided1.getGeminiApiKey())
        assertFalse(
            "Legacy vault Gemini secret should be removed after migration",
            SecureSecretManager.getInstance(app).hasGeminiApiKey()
        )
        assertTrue(provided1.clearGeminiApiKey())
        assertFalse(provided1.hasGeminiApiKey())
    }
}
