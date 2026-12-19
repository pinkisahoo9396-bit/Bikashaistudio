package com.example

import com.example.data.models.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class Phase2EnginesUnitTest {

    @Test
    fun testStoryIntelligenceModel() {
        val story = AiStoryIntelligence(
            projectId = "proj-mayaavi-01",
            movieTitle = "MAYAAVI 2049",
            genre = "Cyberpunk Neo-Noir",
            language = "Hindi",
            durationMinutes = 145,
            storyConcept = "Anomalous neural timeline in Neo-Kashi",
            targetAudience = "Pan-India Action & Global Sci-Fi",
            visualStyle = "Hollywood Nolan IMAX 70mm",
            logline = "A memory architect uncovers an anomalous neural sequence that foretells humanity's extinction.",
            synopsis = "In 2049, Mayaavi discovers the shadow syndicates.",
            completeStory = "Full 3-act narrative arc with rising stakes.",
            beginning = "Act I: Inciting incident in the subterranean neon alleys.",
            middle = "Act II: The betrayal at the council tower.",
            climax = "Act III: The showdown inside the quantum core.",
            ending = "Resolution: A bittersweet dawn breaks over Neo-Kashi."
        )

        assertEquals("MAYAAVI 2049", story.movieTitle)
        assertEquals("Cyberpunk Neo-Noir", story.genre)
        assertTrue(story.beginning.startsWith("Act I"))
        assertTrue(story.climax.startsWith("Act III"))
        assertTrue(story.durationMinutes > 0)
    }

    @Test
    fun testScreenplaySceneModelAndJsonSerialization() {
        val dialogues = listOf(
            SceneDialogue(
                character = "VIKRAM",
                dialogueText = "The timeline was engineered to collapse.",
                deliveryInstruction = "(whispered intensity)",
                language = "Hindi",
                emotionalExpression = "Cold determination"
            ),
            SceneDialogue(
                character = "MAYA",
                dialogueText = "Then we only have four minutes left.",
                deliveryInstruction = "(breathless alarm)",
                language = "Hindi",
                emotionalExpression = "Widening eyes"
            )
        )

        val scene = ScreenplayScene(
            id = "scene-proj-01-1",
            projectId = "proj-mayaavi-01",
            sceneNumber = 1,
            sceneTitle = "THE QUANTUM AWAKENING",
            intExt = "INT.",
            location = "NEO-KASHI UNDERGROUND VAULT",
            timeOfDay = "NIGHT",
            characterNames = listOf("VIKRAM", "MAYA"),
            actionDescription = "Atmospheric mist swirls through amber light beams. Vikram steps to the console.",
            dialogues = dialogues,
            emotionalDirection = "Impending catastrophe breaking into focused desperation",
            sceneTransition = "SMASH CUT TO:"
        )

        assertEquals(1, scene.sceneNumber)
        assertEquals("INT.", scene.intExt)
        assertEquals("SMASH CUT TO:", scene.sceneTransition)
        assertEquals(2, scene.dialogues.size)
        assertEquals("VIKRAM", scene.dialogues[0].character)

        // Test dialogues properties
        val d1 = scene.dialogues[0]
        assertEquals("VIKRAM", d1.character)
        assertEquals("The timeline was engineered to collapse.", d1.dialogueText)
        assertEquals("(whispered intensity)", d1.deliveryInstruction)
        assertEquals("Cold determination", d1.emotionalExpression)
        val d2 = scene.dialogues[1]
        assertEquals("MAYA", d2.character)
        assertEquals("Then we only have four minutes left.", d2.dialogueText)
        assertEquals("(breathless alarm)", d2.deliveryInstruction)
        assertEquals("Widening eyes", d2.emotionalExpression)
    }

    @Test
    fun testHindiCinematicDialogueModel() {
        val dialogue = HindiDialogueResult(
            characterName = "VIKRAM",
            dialogueHindiDevanagari = "हम इतिहास लिखने नहीं आए हैं, हम वक़्त का रुख मोड़ने आए हैं।",
            dialogueHinglish = "Hum itihaas likhne nahi aaye hain, hum waqt ka rukh modne aaye hain.",
            dialogueEnglishSub = "We haven't come to write history; we've come to bend time itself.",
            dialogueOdia = "ଆମେ ଇତିହାସ ଲେଖିବାକୁ ଆସିନାହୁଁ, ଆମେ ସମୟର ଗତି ବଦଳାଇବାକୁ ଆସିଛୁ।",
            emotionalExpressions = "Unblinking gaze, jaw set firmly",
            deliveryInstructions = "(low register, quiet authority, slight pause before final phrase)",
            sceneContext = "Final confrontation before activating the temporal dampener"
        )

        assertEquals("VIKRAM", dialogue.characterName)
        assertTrue(dialogue.dialogueHindiDevanagari.contains("वक़्त"))
        assertTrue(dialogue.dialogueHinglish.contains("itihaas"))
        assertTrue(dialogue.dialogueOdia.contains("ଇତିହାସ"))
        assertTrue(dialogue.dialogueEnglishSub.contains("history"))
    }

    @Test
    fun testCharacterDnaModelAndConsistencyDisclaimer() {
        val charDna = CharacterDnaProfile(
            characterId = "char-vikram-99",
            projectId = "proj-mayaavi-01",
            name = "Vikram Rathore",
            ageDescription = "36 years old, combat veteran",
            facialAppearance = "Chiseled jawline, dark hazel eyes, small surgical scar over right temple",
            hairstyle = "Textured military fade with silver strands",
            clothing = "Heavy charcoal ballistic trench coat over matte titanium fiber",
            bodyAppearance = "6'1 athletic tactical build",
            personality = "Stoic, analytical, fiercely loyal, dark wit",
            voiceDescription = "Deep resonant baritone with slow, deliberate pacing",
            referenceImageUri = "content://media/picker/101"
        )

        assertEquals("Vikram Rathore", charDna.name)
        assertNotNull(charDna.referenceImageUri)
        assertTrue(charDna.consistencyDisclaimer.contains("neural", ignoreCase = true))
    }

    @Test
    fun testStoryboardShotModelAndPrompts() {
        val shot = StoryboardShotEntry(
            id = "shot-proj-01-s1-sh1",
            projectId = "proj-mayaavi-01",
            sceneNumber = 1,
            shotNumber = 1,
            visualDescription = "Extreme wide anamorphic establishing shot of Neo-Kashi illuminated in amber volumetric rain.",
            characterPositioning = "Vikram silhouette foreground left, looking towards towering citadel",
            cameraAngle = "Low-Angle 24mm Hero Framing",
            cameraMovement = "Slow creeping push-in on 3-axis gimbal with subtle Dutch tilt",
            lighting = "Chiaroscuro amber rim light, deep charcoal shadow drop, anamorphic bokeh",
            environment = "Rain-slicked obsidian asphalt, rising steam vents, holographic reflections",
            imageGenerationPrompt = "Cinematic movie still, 8k, photorealistic, IMAX 70mm, 2.39:1 aspect ratio, cyberpunk neo-Kashi",
            videoGenerationPrompt = "Cinematic camera push-in at 24fps, steady motion blur, realistic atmospheric rain"
        )

        assertEquals(1, shot.sceneNumber)
        assertEquals(1, shot.shotNumber)
        assertTrue(shot.imageGenerationPrompt.contains("IMAX 70mm"))
        assertTrue(shot.videoGenerationPrompt.contains("24fps"))
        assertTrue(shot.cameraAngle.contains("24mm"))
    }
}
