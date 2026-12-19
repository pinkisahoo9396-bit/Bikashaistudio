package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.providers.GenerationProviderRegistry
import com.example.character14.*
import com.example.data.local.*
import com.example.director.IntelligentProviderRouter
import com.example.ui.screens.CharacterDashboardAndAuditTab
import com.example.ui.screens.CharacterDnaAndLocksTab
import com.example.ui.screens.CharacterVersionControlTab
import com.example.ui.theme.DarkCinematicTheme
import com.example.testing.FirebaseTestIsolation
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase14CharacterConsistencyE2ETest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var providerRegistry: GenerationProviderRegistry
    private lateinit var providerRouter: IntelligentProviderRouter
    private lateinit var engine: SupremeCharacterConsistencyEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        FirebaseTestIsolation.initIsolatedDefaultFirebaseApp(
            context = context,
            applicationId = "1:1234567890:android:phase14test",
            projectId = "bikash-ai-studio-test",
            apiKey = "test-init-placeholder-key"
        )
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        providerRegistry = GenerationProviderRegistry(database.providerConfigDao())
        providerRouter = IntelligentProviderRouter(context, providerRegistry, database.providerConfigDao())
        engine = SupremeCharacterConsistencyEngine(context, database, providerRegistry, providerRouter)
    }

    @After
    fun tearDown() {
        database.close()
        File(context.filesDir, "phase14_test_media").deleteRecursively()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
    }

    private fun saveSolidBitmap(fileName: String, rgbColor: Int): String {
        val dir = File(context.filesDir, "phase14_test_media").apply { mkdirs() }
        val file = File(dir, fileName)
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(rgbColor)
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return Uri.fromFile(file).toString()
    }

    @Test
    fun testFull5SceneMultiCharacterMovieWithHeroHeroineVillainAndPlannedCostumes() = runBlocking {
        val pid = "proj-p14-movie"

        // Seed 5 connected screenplay scenes
        database.screenplayDao().insertAll(
            (1..5).map { num ->
                ScreenplaySceneEntity(
                    projectId = pid,
                    sceneNumber = num,
                    id = "s-$num",
                    sceneTitle = "Scene $num Confrontation",
                    intExt = "EXT",
                    location = if (num <= 3) "Sandstone Fort" else "Midnight Harbor",
                    timeOfDay = if (num <= 2) "GOLDEN_HOUR" else "NIGHT",
                    characterNamesJson = "[\"Arjun\", \"Meera\", \"Kaal\"]",
                    actionDescription = "Connected action beat $num",
                    dialoguesJson = "[]",
                    emotionalDirection = "Tense",
                    sceneTransition = "CUT TO"
                )
            }
        )

        // Legacy Character DNA synced cleanly
        database.characterDnaDao().insertCharacter(
            CharacterDnaEntity(
                projectId = pid,
                characterId = "char-hero",
                name = "Arjun",
                ageDescription = "30",
                facialAppearance = "Sharp jawline, determined dark eyes",
                hairstyle = "Swept-back jet black",
                clothing = "Crimson ceremonial sherwani",
                bodyAppearance = "Athletic tall build",
                personality = "Courageous",
                voiceDescription = "Deep resolute baritone",
                referenceImageUri = null,
                consistencyDisclaimer = ""
            )
        )

        val synced = engine.syncFromLegacyCharacterDna(pid)
        assertEquals(1, synced.size)
        assertEquals("Arjun", synced.first().characterName)

        // Create Heroine and Villain profiles
        val heroine = SupremeCharacterProfileEntity(
            projectId = pid,
            characterId = "char-heroine",
            characterName = "Meera",
            role = "Heroine",
            biography = "Royal archivist",
            ageAppearance = "27",
            faceDescription = "Oval face, subtle mole under left eye",
            hairStyle = "Braided waves",
            hairColor = "Dark chestnut",
            eyeDescription = "Warm amber eyes",
            skinAppearance = "Natural golden undertone",
            bodyProportions = "Graceful medium height",
            clothing = "Ivory silk tunic",
            accessories = "Silver crescent pendant",
            distinctiveFeatures = "Mole under left eye",
            personality = "Perceptive",
            emotionalCharacteristics = "Compassionate yet fearless",
            voiceDescription = "Clear melodic alto",
            dialogueStyle = "Poetic precision",
            relationshipsSummary = "Ally to Arjun"
        )
        val villain = SupremeCharacterProfileEntity(
            projectId = pid,
            characterId = "char-villain",
            characterName = "Kaal",
            role = "Villain",
            biography = "Syndicate commander",
            ageAppearance = "42",
            faceDescription = "Angular cheekbones, silver temple streak",
            hairStyle = "Slicked charcoal hair",
            hairColor = "Salt-and-pepper",
            eyeDescription = "Cold steel-gray eyes",
            skinAppearance = "Weathered pale complexion",
            bodyProportions = "Imposing broad shoulders",
            clothing = "Obsidian leather trench coat",
            accessories = "Gold signet ring",
            distinctiveFeatures = "Vertical scar over right eyebrow",
            personality = "Calculating",
            emotionalCharacteristics = "Controlled menace",
            voiceDescription = "Low gravelly rasp",
            dialogueStyle = "Sparse intimidating cadence",
            relationshipsSummary = "Antagonist"
        )
        assertTrue(engine.saveOrUpdateProfile(heroine).isSuccess)
        assertTrue(engine.saveOrUpdateProfile(villain).isSuccess)

        // Multi-angle reference images + approval + lock
        val heroFrontUri = saveSolidBitmap("hero_front.png", Color.rgb(180, 70, 50))
        val heroProfileUri = saveSolidBitmap("hero_left.png", Color.rgb(175, 72, 52))
        val heroineUri = saveSolidBitmap("heroine_front.png", Color.rgb(220, 200, 170))
        val villainUri = saveSolidBitmap("villain_front.png", Color.rgb(30, 35, 45))

        val heroRef = engine.addCharacterReference(pid, "char-hero", ReferenceAngleType.FRONT_FACE, heroFrontUri, approveImmediately = true, lockImmediately = true).getOrThrow()
        engine.addCharacterReference(pid, "char-hero", ReferenceAngleType.LEFT_PROFILE, heroProfileUri, approveImmediately = true, lockImmediately = true).getOrThrow()
        engine.addCharacterReference(pid, "char-heroine", ReferenceAngleType.THREE_QUARTER, heroineUri, approveImmediately = true, lockImmediately = true).getOrThrow()
        engine.addCharacterReference(pid, "char-villain", ReferenceAngleType.FULL_BODY, villainUri, approveImmediately = true, lockImmediately = true).getOrThrow()

        // Approved reference delete must fail without explicit confirmation
        val blockedDel = engine.deleteReferenceGuarded(heroRef.referenceId, confirmDeleteApproved = false)
        assertTrue(blockedDel.isFailure)

        // 2 Planned Costume Changes for Hero (Scenes 1-3 -> Crimson sherwani, Scenes 4-5 -> Tactical armored coat)
        engine.upsertCostumeTimeline(pid, "char-hero", "Crimson Sherwani", "Crimson ceremonial sherwani", 1, 3, isPlannedChange = true, changeJustification = "Royal prologue scenes").getOrThrow()
        engine.upsertCostumeTimeline(pid, "char-hero", "Tactical Coat", "Dark rainproof tactical coat", 4, 5, isPlannedChange = true, changeJustification = "Midnight harbor infiltration").getOrThrow()

        // Record 5 connected scenes for Hero with varied emotions & carried injury
        val emotions = listOf(
            EmotionalPerformanceState.CALM,
            EmotionalPerformanceState.DETERMINED,
            EmotionalPerformanceState.ANGRY,
            EmotionalPerformanceState.FEAR,
            EmotionalPerformanceState.SAD
        )
        for (sceneNum in 1..5) {
            val outfit = if (sceneNum <= 3) "Crimson ceremonial sherwani" else "Dark rainproof tactical coat"
            val injury = if (sceneNum >= 3) "Cut on left forearm" else "None"
            val mem = engine.recordCharacterSceneMemory(
                projectId = pid,
                characterId = "char-hero",
                sceneNumber = sceneNum,
                location = if (sceneNum <= 3) "Sandstone Fort" else "Midnight Harbor",
                clothing = outfit,
                physicalCondition = if (sceneNum >= 3) "Bruised" else "Peak",
                emotionalState = emotions[sceneNum - 1],
                props = "Ancient key",
                injuries = injury
            ).getOrThrow()
            if (sceneNum > 1) {
                assertTrue(mem.previousSceneEvents.contains("Scene ${sceneNum - 1}"))
            }

            engine.mapCharacterToScene(
                projectId = pid,
                sceneNumber = sceneNum,
                characterId = "char-hero",
                props = "Ancient key",
                dialogueSummary = "Beat $sceneNum line",
                emotionalState = emotions[sceneNum - 1],
                location = mem.location,
                targetProviderId = "gemini-image-services"
            ).getOrThrow()
        }

        // Pixel similarity comparison: matching color passes cleanly; mismatched color triggers drift warning
        val matchingFrame = saveSolidBitmap("scene1_match.png", Color.rgb(180, 70, 50))
        val mismatchedFrame = saveSolidBitmap("scene4_mismatch.png", Color.rgb(10, 240, 200))
        val audit = engine.runMultiSceneConsistencyAudit(
            projectId = pid,
            generatedFrameUriByScene = mapOf(1 to matchingFrame, 4 to mismatchedFrame)
        )
        assertEquals(3, audit.charactersAudited)
        assertEquals(5, audit.scenesAudited)
        assertTrue(audit.pixelSimilarityNote.contains("Compared 2"))
        assertTrue(audit.warnings.any { it.category == "VISUAL_DRIFT" && it.sceneNumber == 4 })
        assertTrue(audit.disclaimer.contains("cannot guarantee 100%"))

        // Dashboard reflects exact persisted counts
        val dash = engine.getDashboardSummary(pid)
        assertEquals(3, dash.totalCharacters)
        assertEquals(4, dash.totalReferenceImages)
        assertEquals(4, dash.approvedReferenceImages)
        assertEquals(2, dash.activeCostumeCount)
        assertEquals(5, dash.mappedSceneLinksCount)
    }

    @Test
    fun testLocksMissingRefGateVoiceConsentAndVersionRestore() = runBlocking {
        val pid = "proj-p14-guards"
        val profile = SupremeCharacterProfileEntity(
            projectId = pid,
            characterId = "char-guard",
            characterName = "Vikram",
            role = "Lead",
            biography = "Inspector",
            ageAppearance = "34",
            faceDescription = "Square jaw",
            hairStyle = "Short fade",
            hairColor = "Black",
            eyeDescription = "Dark eyes",
            skinAppearance = "Natural",
            bodyProportions = "Medium",
            clothing = "Khaki jacket",
            accessories = "Wristwatch",
            distinctiveFeatures = "Scar on chin",
            personality = "Steady",
            emotionalCharacteristics = "Calm",
            voiceDescription = "Baritone",
            dialogueStyle = "Direct",
            relationshipsSummary = ""
        )
        val savedV1 = engine.saveOrUpdateProfile(profile, "Initial save").getOrThrow()
        assertEquals(1, savedV1.profileVersion)

        // Lock face & clothing
        val locked = engine.updateLocks(
            pid, "char-guard",
            CharacterLockStateUpdate(lockFace = true, lockClothing = true),
            approveProfile = true
        ).getOrThrow()
        assertEquals("APPROVED", locked.approvalStatus)
        assertTrue(locked.isFaceLocked)

        // Mutating locked face without explicit unlock fails
        val blockedEdit = engine.saveOrUpdateProfile(locked.copy(faceDescription = "Totally different face"))
        assertTrue(blockedEdit.isFailure)
        assertTrue(blockedEdit.exceptionOrNull()?.message?.contains("Locked", ignoreCase = true) == true)

        // Explicit unlock allows update -> v3, then restore v1 cleanly
        val unlockedEdit = engine.saveOrUpdateProfile(
            locked.copy(faceDescription = "Updated sharp cheekbone detail"),
            actionLabel = "Refined jawline",
            explicitUnlockOverride = true
        ).getOrThrow()
        val versions = database.characterVersionHistoryDao().getVersionsForCharacter(pid, "char-guard")
        val v1Entry = versions.first { it.versionNumber == 1 }
        val restored = engine.restoreCharacterVersion(v1Entry.versionId).getOrThrow()
        assertEquals("Square jaw", restored.faceDescription)
        assertTrue(restored.profileVersion > unlockedEdit.profileVersion)

        // Missing reference blocks scene mapping unless explicitly approved without refs
        val blockedMap = engine.mapCharacterToScene(
            projectId = pid, sceneNumber = 1, characterId = "char-guard",
            props = "Badge", dialogueSummary = "Hello", emotionalState = EmotionalPerformanceState.CALM,
            location = "Precinct", userApprovedWithoutRefs = false
        )
        assertTrue(blockedMap.isFailure)

        val approvedNoRefMap = engine.mapCharacterToScene(
            projectId = pid, sceneNumber = 1, characterId = "char-guard",
            props = "Badge", dialogueSummary = "Hello", emotionalState = EmotionalPerformanceState.CALM,
            location = "Precinct", userApprovedWithoutRefs = true
        )
        assertTrue(approvedNoRefMap.isSuccess)

        // Voice cloning without explicit consent blocked
        val blockedVoice = engine.saveVoiceDna(
            CharacterVoiceDnaEntity(
                projectId = pid,
                characterId = "char-guard",
                voiceId = "v-guard",
                voiceDescription = "Baritone",
                language = "Hindi",
                accent = "Delhi",
                emotionalDelivery = "Calm",
                approvedVoiceRefUri = "file:///sample_voice.wav",
                authorizedProviderId = "android-tts-local",
                voiceCloningConsentGranted = false
            )
        )
        assertTrue(blockedVoice.isFailure)

        // Provider-aware prompt pack withholds refs when target provider lacks ref image mode support
        engine.addCharacterReference(pid, "char-guard", ReferenceAngleType.FRONT_FACE, saveSolidBitmap("guard.png", Color.GRAY), approveImmediately = true).getOrThrow()
        val geminiPack = engine.buildConsistencyPromptPack(pid, "char-guard", 1, "gemini-image-services")
        assertTrue(geminiPack.providerSupportsReferences)
        assertEquals(1, geminiPack.attachedReferenceUris.size)
        assertTrue(geminiPack.compiledConsistencyPrompt.contains("Scar on chin"))
    }

    @Test
    fun testPhase14ComposeUiTabsAndAuditTrigger() {
        var auditTriggered = false
        val sampleSummary = CharacterDashboardSummary(
            projectId = "proj-ui-14",
            totalCharacters = 3,
            lockedCharacters = 2,
            approvedCharacters = 2,
            totalReferenceImages = 5,
            approvedReferenceImages = 4,
            charactersMissingReferences = emptyList(),
            activeCostumeCount = 2,
            mappedSceneLinksCount = 5,
            consistencyWarningsCount = 0,
            recentCharacterUpdates = listOf("v2 [APPROVAL] Locked Arjun")
        )

        composeTestRule.setContent {
            DarkCinematicTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    CharacterDashboardAndAuditTab(
                        summary = sampleSummary,
                        auditResult = CharacterConsistencyAuditResult(
                            projectId = "proj-ui-14",
                            charactersAudited = 3,
                            scenesAudited = 5,
                            pixelSimilarityNote = "Structural audit complete.",
                            warnings = emptyList(),
                            passedChecks = listOf("Arjun audited across 5 scenes.")
                        ),
                        onRunAudit = { auditTriggered = true }
                    )
                    CharacterDnaAndLocksTab(
                        projectId = "proj-ui-14",
                        selectedProfile = null,
                        onSaveProfile = { _, _ -> },
                        onUpdateLocks = { _, _, _ -> }
                    )
                    CharacterVersionControlTab(
                        versions = emptyList(),
                        onRestoreVersion = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Character Consistency Dashboard").assertIsDisplayed()
        composeTestRule.onNodeWithText("Characters: 3 • Locked: 2 • Approved: 2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ch14_run_audit_button").performScrollTo().performClick()
        assertTrue(auditTriggered)
    }
}
