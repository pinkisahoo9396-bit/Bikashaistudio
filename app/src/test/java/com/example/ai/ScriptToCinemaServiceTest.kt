package com.example.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScriptToCinemaServiceTest {

    @Test
    fun parseStructureJson_parsesMultiActScreenplayStructureCleanly() {
        val rawJson = """
            {
              "title": "MONSOON CHRONICLES",
              "logline": "A rogue sound archivist decodes a hidden warning in Mumbai's monsoon rain.",
              "theme": "Truth echoes through noise",
              "characterRoster": ["KABIR (Sound Archivist)", "MEERA (Investigator)"],
              "acts": [
                {
                  "actNumber": 1,
                  "actTitle": "ACT I: STATIC IN THE RAIN",
                  "summary": "Kabir captures an impossible acoustic anomaly.",
                  "scenes": [
                    {
                      "sceneNumber": 1,
                      "slugline": "EXT. MARINE DRIVE - NIGHT",
                      "summary": "Rain lashes the promenade while Kabir records sub-audible frequencies.",
                      "characters": ["KABIR"],
                      "cameraNote": "50mm anamorphic low-angle track",
                      "audioCue": "Hydrophone thunder distortion",
                      "estimatedDurationSec": 85
                    },
                    {
                      "sceneNumber": 2,
                      "slugline": "INT. SOUND ARCHIVE BASEMENT - NIGHT",
                      "summary": "Meera bursts in with a classified tape reel.",
                      "characters": ["KABIR", "MEERA"],
                      "cameraNote": "Handheld claustrophobic two-shot",
                      "audioCue": "Tape hiss building to heartbeat pulse",
                      "estimatedDurationSec": 100
                    }
                  ]
                },
                {
                  "actNumber": 2,
                  "actTitle": "ACT II: FREQUENCY LOCK",
                  "summary": "Tracing the broadcast tower before dawn.",
                  "scenes": [
                    {
                      "sceneNumber": 3,
                      "slugline": "EXT. WORLI SEA FACE TOWER - DAWN",
                      "summary": "High-altitude confrontation amid lightning.",
                      "characters": ["KABIR", "MEERA"],
                      "cameraNote": "Drone crane reveal through storm mist",
                      "audioCue": "Orchestral strings crescendo",
                      "estimatedDurationSec": 140
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val request = ScriptStructurePromptRequest(
            prompt = "An audio archivist finds a warning hidden in Mumbai rain.",
            genre = "Cyberpunk Thriller",
            visualStyle = "Cyber Neon High-Contrast",
            language = "Hindi + English",
            targetActs = 3,
            targetDurationMinutes = 128
        )

        val parsed = GeminiScriptToCinemaService.parseStructureJson(rawJson, request)

        assertEquals("MONSOON CHRONICLES", parsed.title)
        assertEquals("A rogue sound archivist decodes a hidden warning in Mumbai's monsoon rain.", parsed.logline)
        assertEquals("Truth echoes through noise", parsed.theme)
        assertEquals(2, parsed.characterRoster.size)
        assertEquals(2, parsed.acts.size)
        assertEquals(2, parsed.acts[0].scenes.size)
        assertEquals("EXT. MARINE DRIVE - NIGHT", parsed.acts[0].scenes[0].slugline)
        assertEquals("KABIR", parsed.acts[0].scenes[0].characters.first())
        assertEquals(85, parsed.acts[0].scenes[0].estimatedDurationSec)
        assertEquals(SCRIPT_TO_CINEMA_MODEL_NAME, parsed.modelUsed)
    }

    @Test(expected = IllegalStateException::class)
    fun parseStructureJson_rejectsEmptyActsArray() {
        val rawJson = """
            {
              "title": "EMPTY",
              "logline": "No acts provided.",
              "theme": "None",
              "characterRoster": [],
              "acts": []
            }
        """.trimIndent()
        val request = ScriptStructurePromptRequest(prompt = "Test prompt")
        GeminiScriptToCinemaService.parseStructureJson(rawJson, request)
        assertTrue(false)
    }

    @Test
    fun parseCinemaBreakdownJson_parsesScenesCharactersAndVisualShotList() {
        val rawJson = """
            {
              "scriptTitle": "THE MERIDIAN LOCK",
              "logline": "A rogue chronometrist races to stabilize a temporal anomaly before a detective shuts down the vault.",
              "visualTreatment": "IMAX 70mm tungsten key light against cold cyan monsoon glass reflections",
              "scenes": [
                {
                  "sceneNumber": 1,
                  "slugline": "INT. SUBTERRANEAN OBSERVATORY - NIGHT",
                  "intExt": "INT.",
                  "location": "Subterranean Observatory",
                  "timeOfDay": "NIGHT",
                  "summary": "Dr. Aarav adjusts a brass chronometer as Inspector Kavya breaches the bulkhead.",
                  "emotionalTone": "High-stakes suspense",
                  "lightingMood": "Warm amber console glow vs cold blue storm shadows",
                  "propsAndVfx": ["Brass chronometer", "Steam mist", "Holographic meridian arcs"],
                  "characters": ["DR. AARAV SEN", "INSPECTOR KAVYA RAO"],
                  "estimatedDurationSec": 75
                }
              ],
              "characters": [
                {
                  "name": "DR. AARAV SEN",
                  "role": "Protagonist",
                  "ageAppearance": "Mid-30s, intense focused posture",
                  "visualAppearance": "Sharp jawline, dark tousled hair, tired amber eyes",
                  "wardrobe": "Weathered charcoal linen coat over dark turtleneck",
                  "personalityAndArc": "Brilliant but obsessed; learns trust outweighs control",
                  "voiceAndDelivery": "Measured low baritone with urgent clipped cadence",
                  "scenesAppearing": [1]
                },
                {
                  "name": "INSPECTOR KAVYA RAO",
                  "role": "Deuteragonist",
                  "ageAppearance": "Early 30s, athletic authoritative stance",
                  "visualAppearance": "Focused dark eyes, rain-damp braided hair",
                  "wardrobe": "Tailored waterproof trench coat, tactical shoulder torch",
                  "personalityAndArc": "Duty-bound investigator confronting impossible physics",
                  "voiceAndDelivery": "Crisp commanding alto cutting through ambient noise",
                  "scenesAppearing": [1]
                }
              ],
              "shotList": [
                {
                  "shotCode": "SC1-A",
                  "sceneNumber": 1,
                  "shotNumber": 1,
                  "shotSize": "Wide Shot",
                  "cameraAngle": "Low Angle",
                  "cameraMovement": "Dolly Push-In",
                  "lensSpec": "28mm Anamorphic T1.5",
                  "visualComposition": "Rain-streaked dome fills upper frame while Aarav stands silhouetted beside the glowing marble pedestal.",
                  "lightingDirection": "Backlit cyan rain rim + warm 2900K practical key from pedestal",
                  "audioAndFoley": "Heavy rain against glass, ticking brass gears",
                  "editTransition": "CUT TO:",
                  "durationSec": 7
                },
                {
                  "shotCode": "SC1-B",
                  "sceneNumber": 1,
                  "shotNumber": 2,
                  "shotSize": "Close-Up",
                  "cameraAngle": "Eye-Level",
                  "cameraMovement": "Handheld Micro-Drift",
                  "lensSpec": "65mm Anamorphic T2.0",
                  "visualComposition": "Kavya enters through billowing steam, flashlight flare grazing lens.",
                  "lightingDirection": "Hard volumetric beam through steam haze",
                  "audioAndFoley": "Pneumatic bulkhead hiss, footsteps on wet stone",
                  "editTransition": "J-CUT",
                  "durationSec": 5
                }
              ]
            }
        """.trimIndent()

        val request = ScriptBreakdownRequest(
            scriptText = "INT. SUBTERRANEAN OBSERVATORY - NIGHT\nAarav adjusts the chronometer.",
            visualStyle = "Hollywood Nolan IMAX 70mm",
            genre = "Science Fiction",
            aspectRatio = "2.39:1 Anamorphic"
        )

        val parsed = GeminiScriptToCinemaService.parseCinemaBreakdownJson(rawJson, request)

        assertEquals("THE MERIDIAN LOCK", parsed.scriptTitle)
        assertEquals(1, parsed.scenes.size)
        assertEquals("INT. SUBTERRANEAN OBSERVATORY - NIGHT", parsed.scenes[0].slugline)
        assertEquals(3, parsed.scenes[0].propsAndVfx.size)
        assertEquals(2, parsed.characters.size)
        assertEquals("DR. AARAV SEN", parsed.characters[0].name)
        assertEquals("Protagonist", parsed.characters[0].role)
        assertEquals(listOf(1), parsed.characters[0].scenesAppearing)
        assertEquals(2, parsed.shotList.size)
        assertEquals("SC1-A", parsed.shotList[0].shotCode)
        assertEquals("Dolly Push-In", parsed.shotList[0].cameraMovement)
        assertEquals(7, parsed.shotList[0].durationSec)
        assertEquals("J-CUT", parsed.shotList[1].editTransition)
    }

    @Test(expected = IllegalStateException::class)
    fun parseCinemaBreakdownJson_rejectsEmptyScenesAndShots() {
        val rawJson = """
            {
              "scriptTitle": "EMPTY BREAKDOWN",
              "logline": "Nothing extracted.",
              "visualTreatment": "None",
              "scenes": [],
              "characters": [],
              "shotList": []
            }
        """.trimIndent()
        val request = ScriptBreakdownRequest(scriptText = "INT. EMPTY - DAY")
        GeminiScriptToCinemaService.parseCinemaBreakdownJson(rawJson, request)
        assertTrue(false)
    }
}
