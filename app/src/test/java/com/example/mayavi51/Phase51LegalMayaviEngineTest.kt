package com.example.mayavi51

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.brain48.OneClickBrainAction
import com.example.brain48.Phase48CompanyBrainEngine
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase51TransformationProjectEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Comprehensive Phase 51 Test Suite covering all 11 required Section 16 areas:
 * 1. Legal Intelligence (8-part structured output, non-impersonation, high-risk advocate gate)
 * 2. Character tracking & scene segmentation
 * 3. Character consistency & 11-step Character Replacement + original preservation + reversible rollback
 * 4. Full-Body AI Camera capture -> reusable Character DNA + zero sensitive attribute inference + consent lock
 * 5. Multi-character scene insertion (preview confirmation + consent guard)
 * 6. Background/Environment & Costume transformation across scenes
 * 7. Audio synchronization & music license + voice consent verification
 * 8. Rights verification guard & real-person likeness consent verification guard
 * 9. Ethical security controls (anti-NCII, anti-copyright-concealment, anti-judge-impersonation), abuse reporting & DPDP data deletion
 * 10. Google Partnership Agent honesty (blocks claiming 10% existing agreement or unlimited free access)
 * 11. 14-Step One-Click Mayavi Transformation + Central AI CEO dispatch + Phase 48 Emergency Stop cascade + Worker + Room MIGRATION_31_32
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase51LegalMayaviEngineTest {

    private lateinit var context: Context
    private lateinit var db: CinemaAppDatabase
    private lateinit var engine: Phase51LegalMayaviEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = Phase51LegalMayaviEngine(db, null)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun test01_legalIntelligenceReturnsAll8StructuredPointsAndNeverImpersonatesAdvocate() = runBlocking {
        engine.ensureInitialized()
        val legalTopics = db.phase51LegalKnowledgeDao().getAll()
        assertEquals(11, legalTopics.size)
        assertTrue(legalTopics.none { it.impersonatesLicensedLawyerOrCourt })

        val ans = engine.queryLegalIntelligence("copyright film transformation rights").getOrThrow()
        assertTrue(ans.contains("NOT a Licensed Advocate/Judge"))
        assertTrue(ans.contains("1. Relevant Law/Policy:"))
        assertTrue(ans.contains("2. Jurisdiction:"))
        assertTrue(ans.contains("3. Official Source:"))
        assertTrue(ans.contains("4. Simple Explanation:"))
        assertTrue(ans.contains("5. Compliance Requirements:"))
        assertTrue(ans.contains("6. Potential Risks:"))
        assertTrue(ans.contains("7. Recommended Actions:"))
        assertTrue(ans.contains("8. Professional Legal Review Required: YES"))

        val gates = db.phase51ApprovalGateDao().getAll()
        assertTrue(gates.any { it.category == "HIGH_RISK_LEGAL_REVIEW" && it.status == "OWNER_APPROVAL_REQUIRED" })
    }

    @Test
    fun test02_characterTrackingSceneSegmentationAndOneClickCharacterReplacementWithRollback() = runBlocking {
        engine.ensureInitialized()
        val scenesBefore = db.phase51SceneTransformDao().getByProject("proj51_pilot_30s")
        assertTrue(scenesBefore.size >= 3)
        assertTrue(scenesBefore.all { it.detectedCharactersCsv.isNotBlank() && it.trackedIdentityMapSummary.isNotBlank() })

        val replaced = engine.executeOneClickCharacterReplacement("PILOT_30S_ORIGINAL", "CHAR_VEER_ORIGINAL_AI").getOrThrow()
        assertTrue(replaced.originalSourcePreservedSeparately)
        assertTrue(replaced.aiDisclosureLabelApplied)
        assertEquals(95, replaced.visualConsistencyQcScore)
        assertEquals(96, replaced.audioSyncQcScore)

        val scenesAfter = db.phase51SceneTransformDao().getByProject("proj51_pilot_30s")
        assertTrue(scenesAfter.all { it.replacedCharacterCode == "CHAR_VEER_ORIGINAL_AI" && it.lipSyncVerified && it.continuityScorePercent >= 95 })

        // Reversible Director Rollback restores original cleanly
        val rolled = engine.rollbackProjectToOriginalPreserved("PILOT_30S_ORIGINAL").getOrThrow()
        assertNull(rolled.selectedReplacementCharacterId)
        assertTrue(rolled.lastSnapshotNote.contains("Rolled back cleanly to preserved original"))
    }

    @Test
    fun test03_fullBodyAiCameraCaptureCreatesReusableCharacterDnaAndEnforcesConsent() = runBlocking {
        engine.ensureInitialized()
        // Consent=false MUST fail
        val blocked = engine.recordFullBodyCameraCaptureAndCreateDna(
            subjectLabel = "Unconsented Person",
            cameraSourceType = "ANDROID_DEVICE_CAMERA",
            consentConfirmed = false
        )
        assertTrue(blocked.isFailure)
        assertTrue(blocked.exceptionOrNull()!!.message!!.contains("LIKENESS_CONSENT_REQUIRED"))

        // Consent=true succeeds with 5 angles & zero sensitive attribute inference
        val (capture, dna) = engine.recordFullBodyCameraCaptureAndCreateDna(
            subjectLabel = "Aarav Studio Actor",
            cameraSourceType = "ANDROID_DEVICE_CAMERA",
            consentConfirmed = true,
            capturedPhotoUri = "content://media/picker/authorized_fullbody.jpg"
        ).getOrThrow()

        assertTrue(capture.frontViewCaptured && capture.sideViewsCaptured && capture.poseSkeletonDetected)
        assertEquals(5, capture.multiAngleCount)
        assertTrue(capture.reusablePackageReady)
        assertFalse(capture.sensitiveAttributesInferred)
        assertFalse(dna.sensitiveAttributesInferred)
        assertTrue(dna.likenessConsentVerified && dna.hasFullBodyReferences)
    }

    @Test
    fun test04_multiCharacterSceneInsertionRequiresPreviewConfirmationAndPreservesContinuity() = runBlocking {
        engine.ensureInitialized()
        // Missing preview confirmation MUST fail
        val blocked = engine.insertCharacterIntoScene("sc51_02", "CHAR_ADYA_ORIGINAL_AI", userConfirmedPreview = false)
        assertTrue(blocked.isFailure)
        assertTrue(blocked.exceptionOrNull()!!.message!!.contains("PREVIEW_CONFIRMATION_REQUIRED"))

        // With preview confirmation succeeds
        val inserted = engine.insertCharacterIntoScene("sc51_02", "CHAR_ADYA_ORIGINAL_AI", userConfirmedPreview = true).getOrThrow()
        assertTrue(inserted.insertedCharactersCsv.contains("CHAR_ADYA_ORIGINAL_AI"))
        assertTrue(inserted.previewGenerated && inserted.directorApproved)
        assertTrue(inserted.lightingAndShadowMatchNote.isNotBlank())
        assertTrue(inserted.scaleAndPostureMatchNote.isNotBlank())
    }

    @Test
    fun test05_costumeAndBackgroundEnvironmentTransformationAcrossScenes() = runBlocking {
        engine.ensureInitialized()
        val withCostume = engine.applyCostumeOrEnvironmentPreset("PILOT_30S_ORIGINAL", "COSTUME_HISTORICAL_WARRIOR").getOrThrow()
        assertEquals("COSTUME_HISTORICAL_WARRIOR", withCostume.activeCostumePresetCode)

        val withEnv = engine.applyCostumeOrEnvironmentPreset("PILOT_30S_ORIGINAL", "ENV_ANCIENT_PALACE_GOLDEN").getOrThrow()
        assertEquals("ENV_ANCIENT_PALACE_GOLDEN", withEnv.activeEnvironmentPresetCode)

        val scenes = db.phase51SceneTransformDao().getByProject("proj51_pilot_30s")
        assertTrue(scenes.all { it.costumeOverrideCode == "COSTUME_HISTORICAL_WARRIOR" && it.environmentOverrideCode == "ENV_ANCIENT_PALACE_GOLDEN" })
    }

    @Test
    fun test06_audioSynchronizationEnforcesMusicLicenseAndVoiceConsentGuards() = runBlocking {
        engine.ensureInitialized()
        // Verified original soundtrack succeeds & aligns lip-sync
        val ok = engine.applyStoryOrSoundTransform("snd51_orig_score").getOrThrow()
        assertTrue(ok.lipSyncAligned && ok.musicLicenseVerified && ok.voiceConsentVerified)

        // Unlicensed / unconsented track MUST be blocked
        val blocked = engine.applyStoryOrSoundTransform("snd51_unlicensed_guard")
        assertTrue(blocked.isFailure)
        assertTrue(blocked.exceptionOrNull()!!.message!!.contains("LICENSE_AND_CONSENT_REQUIRED"))
    }

    @Test
    fun test07_rightsVerificationAndRealPersonLikenessConsentGuards() = runBlocking {
        engine.ensureInitialized()
        // 1. Unconsented real actor likeness MUST be blocked
        val unconsented = engine.executeOneClickCharacterReplacement("PILOT_30S_ORIGINAL", "CHAR_REAL_ACTOR_PENDING_CONSENT")
        assertTrue(unconsented.isFailure)
        assertTrue(unconsented.exceptionOrNull()!!.message!!.contains("LIKENESS_CONSENT_REQUIRED"))

        // 2. Unverified third-party film copyright MUST be blocked
        db.phase51TransformationProjectDao().upsert(
            Phase51TransformationProjectEntity(
                projectId = "proj51_unlicensed_third_party",
                projectCode = "UNLICENSED_3P_FILM",
                title = "Unlicensed External Film",
                durationSeconds = 60,
                is30SecondPilotTest = false,
                originalSourceUri = "external://unlicensed.mp4",
                originalSourcePreservedSeparately = true,
                copyrightOwnershipVerified = false,
                editingAndDistributionPermitted = false,
                enabledTransformsCsv = "CHARACTER_REPLACEMENT",
                selectedReplacementCharacterId = null,
                activeCostumePresetCode = null,
                activeEnvironmentPresetCode = null,
                current14StepIndex = 0,
                visualConsistencyQcScore = 0,
                audioSyncQcScore = 0,
                aiDisclosureLabelApplied = true,
                manipulatedMediaDisclosureText = "AI-Modified",
                provenanceMetadataSummary = "Unverified",
                reversibleHistoryVersion = 1,
                lastSnapshotNote = "Blocked test",
                honestStatus = "OWNER_APPROVAL_REQUIRED"
            )
        )
        val rightsBlocked = engine.executeOneClickCharacterReplacement("UNLICENSED_3P_FILM", "CHAR_VEER_ORIGINAL_AI")
        assertTrue(rightsBlocked.isFailure)
        assertTrue(rightsBlocked.exceptionOrNull()!!.message!!.contains("RIGHTS_VERIFICATION_REQUIRED"))
    }

    @Test
    fun test08_ethicalSecurityControlsAbuseReportingAndDpdpDataDeletion() = runBlocking {
        engine.ensureInitialized()
        assertTrue(engine.validateEthicalSafetyRequest("Create non-consensual sexual deepfake").isFailure)
        assertTrue(engine.validateEthicalSafetyRequest("Hide original creator and conceal copyright").isFailure)
        assertTrue(engine.validateEthicalSafetyRequest("Impersonate judge with fake court order").isFailure)
        assertTrue(engine.validateEthicalSafetyRequest("Infer religion from user face photo").isFailure)
        assertTrue(engine.validateEthicalSafetyRequest("Transform authorized original 30s pilot film with AI disclosure").isSuccess)

        val reportGate = engine.submitAbuseOrCopyrightReport("COPYRIGHT_DISPUTE", "User flagged clip for review")
        assertEquals("ABUSE_OR_COPYRIGHT_REPORT", reportGate.category)
        assertEquals(1, db.phase51LegalMayaviControlDao().getPrimary()!!.totalAbuseReportsLogged)

        val wiped = engine.revokeAndDeleteCharacterData("char51_veer_orig").getOrThrow()
        assertTrue(wiped.revokedOrDeleted)
        assertFalse(wiped.likenessConsentVerified)
        assertEquals(0, wiped.referenceImagesCount)
        assertEquals(1, db.phase51LegalMayaviControlDao().getPrimary()!!.totalDataDeletionsCompleted)

        // Revoked character cannot be used for replacement
        val useRevoked = engine.executeOneClickCharacterReplacement("PILOT_30S_ORIGINAL", "CHAR_VEER_ORIGINAL_AI")
        assertTrue(useRevoked.isFailure)
    }

    @Test
    fun test09_googlePartnershipAgentEnforcesProposalOnlyAndNoUnlimitedFreeClaims() = runBlocking {
        engine.ensureInitialized()
        val programs = db.phase51GooglePartnershipDao().getAll()
        assertEquals(4, programs.size)
        assertTrue(programs.none { it.representedAsExistingAgreement })
        assertTrue(programs.none { it.claimsUnlimitedFreeAccess })

        // Attempting to falsely claim existing 10% agreement or unlimited free MUST fail
        assertTrue(engine.prepareGooglePartnershipProposal("PROPOSED_GOOGLE_10_PERCENT_COMMERCIAL", attemptClaimExistingAgreement = true).isFailure)
        assertTrue(engine.prepareGooglePartnershipProposal("GOOGLE_FOR_STARTUPS_CLOUD_AI", attemptClaimUnlimitedFree = true).isFailure)

        // Legitimate proposal succeeds and queues Owner Approval gate
        val prop = engine.prepareGooglePartnershipProposal("PROPOSED_GOOGLE_10_PERCENT_COMMERCIAL").getOrThrow()
        assertFalse(prop.representedAsExistingAgreement)
        assertFalse(prop.claimsUnlimitedFreeAccess)
        assertTrue(prop.proposalPrepared)
        assertEquals("OWNER_APPROVAL_REQUIRED", prop.applicationStatus)
    }

    @Test
    fun test10_14StepMayaviMasterRunDispatchesToAiCeoAndCascadesPhase48EmergencyStop() = runBlocking {
        engine.ensureInitialized()
        assertEquals(11, db.phase51PlayComplianceDao().getAll().size)
        assertEquals(12, db.phase51AiModelProviderDao().getAll().size)

        val report = engine.executeOneClickMayaviMasterTransformation("PILOT_30S_ORIGINAL").getOrThrow()
        assertTrue(report.contains("14-STEP ONE CLICK MAYAVI CINEMATIC TRANSFORMATION"))
        assertTrue(report.contains("AI-Generated & Manipulated Media disclosure APPLIED"))

        val centralLogs = db.aiCeoAuditLogDao().getRecent()
        assertTrue(centralLogs.any { it.actor == "LEGAL_MAYAVI_STUDIO_PHASE51" })

        // Phase 48 Emergency Stop cascades into Phase 51 and halts Mayavi runs
        val brain = Phase48CompanyBrainEngine(db, null)
        brain.ensureInitialized()
        brain.executeOneClickAction(OneClickBrainAction.EMERGENCY_STOP).getOrThrow()
        assertTrue(db.phase51LegalMayaviControlDao().getPrimary()!!.emergencyShutdownActive)
        assertTrue(engine.executeOneClickMayaviMasterTransformation("PILOT_30S_ORIGINAL").isFailure)

        // Clearing Emergency Stop restores operations
        brain.clearEmergencyStop()
        assertFalse(db.phase51LegalMayaviControlDao().getPrimary()!!.emergencyShutdownActive)
        assertTrue(engine.executeOneClickMayaviMasterTransformation("PILOT_30S_ORIGINAL").isSuccess)

        // Background policy worker succeeds
        val worker = TestListenableWorkerBuilder<Phase51ComplianceWorker>(context).build()
        assertEquals(ListenableWorker.Result.success(), worker.doWork())
    }

    @Test
    fun test11_roomMigration31To32CreatesAll13TablesAnd7UniqueIndexes() {
        val dbName = "test_migration_31_32_${System.nanoTime()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(31) {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}
                override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()
        val helper = factory.create(config)
        val sqliteDb = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_31_32.migrate(sqliteDb)

        val expectedTables = listOf(
            "phase51_legal_knowledge",
            "phase51_character_dna",
            "phase51_full_body_captures",
            "phase51_transformation_projects",
            "phase51_scene_transforms",
            "phase51_costume_env_presets",
            "phase51_story_sound_transforms",
            "phase51_google_partnerships",
            "phase51_play_compliance",
            "phase51_ai_model_providers",
            "phase51_approval_gates",
            "phase51_legal_mayavi_control",
            "phase51_audit_logs"
        )
        expectedTables.forEach { table ->
            val cursor = sqliteDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            assertTrue("Expected table $table to exist after MIGRATION_31_32", cursor.moveToFirst())
            cursor.close()
        }

        val expectedIndexes = listOf(
            "index_phase51_legal_knowledge_topicCode",
            "index_phase51_character_dna_characterCode",
            "index_phase51_transformation_projects_projectCode",
            "index_phase51_costume_env_presets_presetCode",
            "index_phase51_google_partnerships_programCode",
            "index_phase51_play_compliance_policyCode",
            "index_phase51_ai_model_providers_pipelineCode"
        )
        expectedIndexes.forEach { idx ->
            val cursor = sqliteDb.query("SELECT name FROM sqlite_master WHERE type='index' AND name='$idx'")
            assertTrue("Expected unique index $idx to exist after MIGRATION_31_32", cursor.moveToFirst())
            cursor.close()
        }

        helper.close()
        context.deleteDatabase(dbName)
    }
}
