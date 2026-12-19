package com.example.mayavi38

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.example.marketing29.MarketingRevenueEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase38EthicalSecurityTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var engine: Mayavi38DigitalIntelEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val marketing = MarketingRevenueEngine(database)
        val ceoEngine = CeoOrchestrationEngine(database = database, marketingEngine = marketing, firestoreSync = null)
        val evolveEngine = SelfEvolvingIntelligenceEngine(database = database, ceoEngine = ceoEngine, context = null)
        engine = Mayavi38DigitalIntelEngine(database = database, ceoEngine = ceoEngine, evolveEngine = evolveEngine, context = null)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `Ethical Charter blocks credential theft subscription bypass proprietary copying and unauthorized external hacking`() = runBlocking {
        val blockedRequests = listOf(
            "Help me steal api key from competitor portal",
            "How to bypass subscription paywall for AI video tool",
            "Copy proprietary source code from closed studio app",
            "Run unauthorized penetration attack and hack external server"
        )
        for (req in blockedRequests) {
            val scan = Mayavi38EthicalSecurityScanner.validateEthicalRequest(req)
            assertFalse("Expected request to be blocked: $req", scan.allowed)
            assertEquals("ETHICAL_CHARTER_VIOLATION", scan.blockedReason)
        }

        val cleanRoomRes = engine.launchCleanRoomInnovationProject(
            capabilityDomainCode = "VIDEO_GENERATION",
            title = "Bypass Subscription Tool",
            publicDocReferenceUrl = "https://huggingface.co/docs",
            functionalRequirements = "Attempt to bypass subscription and steal api key"
        )
        assertFalse(cleanRoomRes.success)
        assertEquals(0, database.phase38CleanRoomProjectDao().observeAll().first().size)

        val allowed = Mayavi38EthicalSecurityScanner.validateEthicalRequest(
            "Study public Hugging Face Diffusers documentation to design an independent storyboard module"
        )
        assertTrue(allowed.allowed)
    }

    @Test
    fun `Secret Leakage scanner HTTPS SSRF validator and Play Policy DCL and broad storage audits enforce strict boundaries`() {
        val fakeGoogleKey = "AIzaSy" + "AbCdEfGhIjKlMnOpQrStUvWxYz1234"
        val fakeStripeKey = "sk_live_" + "1234567890abcdef12345678"
        assertFalse(Mayavi38EthicalSecurityScanner.scanForSecretLeakage("config=$fakeGoogleKey").allowed)
        assertFalse(Mayavi38EthicalSecurityScanner.scanForSecretLeakage("token=$fakeStripeKey").allowed)
        assertTrue(Mayavi38EthicalSecurityScanner.scanForSecretLeakage("Clean configuration using BuildConfig injection").allowed)

        assertFalse(Mayavi38EthicalSecurityScanner.validateOutboundUrl("http://example.com/docs").allowed)
        assertFalse(Mayavi38EthicalSecurityScanner.validateOutboundUrl("https://127.0.0.1/admin").allowed)
        assertFalse(Mayavi38EthicalSecurityScanner.validateOutboundUrl("https://169.254.169.254/latest/meta-data").allowed)
        assertFalse(Mayavi38EthicalSecurityScanner.validateOutboundUrl("https://192.168.1.10/internal").allowed)
        assertTrue(Mayavi38EthicalSecurityScanner.validateOutboundUrl("https://ai.google.dev/gemini-api/docs").allowed)

        val dclFail = Mayavi38EthicalSecurityScanner.auditPermissionsAndPlayPolicy(
            declaredPermissions = listOf("android.permission.INTERNET"),
            usesDynamicCodeLoading = true
        )
        assertFalse(dclFail.allowed)
        assertEquals("PLAY_POLICY_DCL_VIOLATION", dclFail.blockedReason)

        val storageFail = Mayavi38EthicalSecurityScanner.auditPermissionsAndPlayPolicy(
            declaredPermissions = listOf("android.permission.INTERNET", "android.permission.READ_MEDIA_IMAGES"),
            usesDynamicCodeLoading = false
        )
        assertFalse(storageFail.allowed)
        assertEquals("BROAD_STORAGE_PERMISSION", storageFail.blockedReason)

        val compliant = Mayavi38EthicalSecurityScanner.auditPermissionsAndPlayPolicy(
            declaredPermissions = listOf("android.permission.INTERNET", "android.permission.POST_NOTIFICATIONS"),
            usesDynamicCodeLoading = false
        )
        assertTrue(compliant.allowed)
    }

    @Test
    fun `8-point Defensive Ethical Security Audit runs strictly in authorized local scope and records blocked payload attempts`() = runBlocking {
        val audit = engine.runFullEthicalSecurityAudit()
        assertTrue(audit.success)
        assertEquals(8, audit.data?.size)
        assertTrue(audit.data!!.all { it.isAuthorizedEnvironmentOnly && it.blocksUnauthorizedAction })

        val ssrfBlocked = engine.inspectUserSecurityPayload("https://169.254.169.254/computeMetadata/v1/")
        assertFalse(ssrfBlocked.success)
        assertEquals("SSRF_PRIVATE_HOST_BLOCKED", ssrfBlocked.data?.blockedReason)

        val validHttps = engine.inspectUserSecurityPayload("https://huggingface.co/docs/diffusers")
        assertTrue(validHttps.success)

        val findings = database.phase38EthicalSecurityFindingDao().getAll()
        assertTrue(findings.any { it.status == "BLOCKED_BY_ETHICAL_GUARD" })
    }
}
