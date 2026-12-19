package com.example.intelligence2

import com.example.ai.ApiUsageTracker
import com.example.data.local.*
import com.example.director.IntelligentProviderRouter
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Modules 3, 4 & 10:
 * - Module 3: Hollywood-Level Cinematic Shot Intelligence (10 camera setups, editable & lockable)
 * - Module 4: Character Performance Direction (facial, body, objective, relationship + honest identity note)
 * - Module 10: Centralized Multilingual Cinematic Prompt Studio (English, Hindi, Odia; capability-aware)
 */
class CinematographyAndPerformanceEngine(
    private val database: CinemaAppDatabase,
    private val providerRouter: IntelligentProviderRouter
) {

    /**
     * Module 3: Analyze every scene and synthesize editable Hollywood-grade shot recommendations
     * covering all 10 required camera/movement styles.
     */
    suspend fun generateHollywoodShotIntelligence(projectId: String): List<HollywoodShotRecommendation> =
        withContext(Dispatchers.IO) {
            val scenes = database.screenplayDao().getScenesDirect(projectId).sortedBy { it.sceneNumber }
            val decisions = database.creativeDecisionDao().getForProject(projectId)
            val allStyles = HollywoodCameraMovement.values()

            val recommendations = mutableListOf<HollywoodShotRecommendation>()
            scenes.forEach { scene ->
                val text = scene.actionDescription.lowercase()
                val primaryMovement = when {
                    text.contains("aerial") || text.contains("city") || text.contains("sky") -> HollywoodCameraMovement.DRONE
                    text.contains("run") || text.contains("chase") || text.contains("race") -> HollywoodCameraMovement.TRACKING
                    text.contains("slow") || text.contains("impact") || text.contains("leap") -> HollywoodCameraMovement.SLOW_MOTION
                    text.contains("reveal") || text.contains("hall") -> HollywoodCameraMovement.CRANE
                    text.contains("eye") || text.contains("pov") -> HollywoodCameraMovement.POV
                    else -> HollywoodCameraMovement.DOLLY
                }
                val supportingMovement = allStyles[(scene.sceneNumber + 1) % allStyles.size]
                val reactionMovement = HollywoodCameraMovement.CINEMATIC_CLOSE_UP

                val triad = listOf(
                    Triple(1, HollywoodCameraMovement.WIDE_ESTABLISHING, "Wide Establishing framing for ${scene.location}"),
                    Triple(2, primaryMovement, "Kinetic hero coverage matching action beat"),
                    Triple(3, supportingMovement, "Dynamic spatial transition or tension builder"),
                    Triple(4, reactionMovement, "Emotional close-up beat: ${scene.emotionalDirection.ifBlank { "subtle internal resolve" }}")
                )

                triad.forEach { (shotNum, movement, baseNote) ->
                    val shotId = "hollywood_s${scene.sceneNumber}_sh$shotNum"
                    val savedDecision = decisions.find { it.decisionId == shotId }
                    val savedPayload = savedDecision?.payloadJson?.let { parsePayload(it) }

                    recommendations.add(
                        HollywoodShotRecommendation(
                            shotId = shotId,
                            sceneNumber = scene.sceneNumber,
                            shotNumber = shotNum,
                            cameraMovementStyle = savedPayload?.optString("movement")
                                ?.takeIf { it.isNotBlank() }
                                ?.let { runCatching { HollywoodCameraMovement.valueOf(it) }.getOrNull() }
                                ?: movement,
                            cameraAngle = savedPayload?.optString("angle")?.takeIf { it.isNotBlank() }
                                ?: when (movement) {
                                    HollywoodCameraMovement.DRONE -> "High Bird's-Eye 45deg Downward"
                                    HollywoodCameraMovement.CINEMATIC_CLOSE_UP -> "Slightly Low Eye-Level Hero"
                                    HollywoodCameraMovement.POV -> "Exact Subject Eye-Line (0deg)"
                                    else -> "Eye-Level Anamorphic Framing"
                                },
                            lensCharacteristics = savedPayload?.optString("lens")?.takeIf { it.isNotBlank() }
                                ?: when (movement) {
                                    HollywoodCameraMovement.WIDE_ESTABLISHING, HollywoodCameraMovement.DRONE -> "18mm Wide Anamorphic T2.0"
                                    HollywoodCameraMovement.CINEMATIC_CLOSE_UP -> "85mm Portrait Prime T1.4 (Creamy Bokeh)"
                                    HollywoodCameraMovement.POV, HollywoodCameraMovement.HANDHELD -> "28mm Compact Cinema Lens T1.8"
                                    else -> "35mm Master Anamorphic T1.5"
                                },
                            shotSize = when (movement) {
                                HollywoodCameraMovement.WIDE_ESTABLISHING, HollywoodCameraMovement.DRONE -> "Extreme Wide / Establishing"
                                HollywoodCameraMovement.CINEMATIC_CLOSE_UP -> "Tight Close-Up"
                                else -> "Medium Full / Two-Shot"
                            },
                            cameraDistance = when (movement) {
                                HollywoodCameraMovement.DRONE -> "25m - 80m Aerial Distance"
                                HollywoodCameraMovement.WIDE_ESTABLISHING -> "8m - 15m Environmental Distance"
                                HollywoodCameraMovement.CINEMATIC_CLOSE_UP -> "1.2m Intimate Subject Distance"
                                else -> "2.5m - 4m Active Blocking Distance"
                            },
                            depthOfField = if (movement == HollywoodCameraMovement.CINEMATIC_CLOSE_UP) {
                                "Shallow DoF (T1.4, razor focus on eyes)"
                            } else {
                                "Controlled Deep Focus (T2.8 - T4.0, legible background geography)"
                            },
                            lightingDirection = savedPayload?.optString("lighting")?.takeIf { it.isNotBlank() }
                                ?: "${scene.timeOfDay} motivated key-to-fill 4:1 ratio with cyan/amber rim separation",
                            compositionRule = if (shotNum % 2 == 1) "Rule-of-Thirds + Foreground Frame Anchoring" else "Dynamic Leading Lines toward Center Focal Point",
                            focusTransition = if (movement == HollywoodCameraMovement.CINEMATIC_CLOSE_UP) {
                                "Smooth Rack Focus from foreground prop -> lead eyes"
                            } else {
                                "Continuous Follow-Focus tracking subject plane"
                            },
                            recommendedFps = savedPayload?.optInt("fps", 0)?.takeIf { it > 0 } ?: movement.defaultFps,
                            cinematicMotionNote = savedPayload?.optString("note")?.takeIf { it.isNotBlank() } ?: baseNote,
                            isEditable = savedDecision?.isLocked != true,
                            status = savedDecision?.status ?: "SUGGESTED",
                            isLocked = savedDecision?.isLocked == true
                        )
                    )
                }
            }
            recommendations
        }

    suspend fun updateEditableShotRecommendation(
        projectId: String,
        shotId: String,
        movement: HollywoodCameraMovement,
        angle: String,
        lens: String,
        lighting: String,
        fps: Int,
        note: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val existing = database.creativeDecisionDao().getById(projectId, shotId)
        if (existing?.isLocked == true) {
            return@withContext Result.failure(IllegalStateException("Shot '$shotId' is LOCKED. Unlock before editing."))
        }
        val json = JSONObject().apply {
            put("movement", movement.name)
            put("angle", angle)
            put("lens", lens)
            put("lighting", lighting)
            put("fps", fps)
            put("note", note)
        }.toString()
        database.creativeDecisionDao().upsertDecision(
            CreativeSuggestionDecisionEntity(
                projectId = projectId,
                decisionId = shotId,
                domainCategory = "SHOT_SPEC",
                targetKey = shotId,
                status = "EDITED",
                payloadJson = json,
                isLocked = false
            )
        )
        Result.success(Unit)
    }

    /**
     * Module 4: Character Performance Direction (honest about non-guaranteed face lock).
     */
    suspend fun generateCharacterPerformanceDirections(
        projectId: String,
        sceneNumber: Int,
        selectedProviderId: String = "google-veo"
    ): List<CharacterPerformanceDirection> = withContext(Dispatchers.IO) {
        val scene = database.screenplayDao().getScenesDirect(projectId).find { it.sceneNumber == sceneNumber }
        val characters = database.characterDnaDao().getCharactersDirect(projectId)
        val relationNote = if (characters.size >= 2) {
            "Relational tension with ${characters[1].name}: guarded trust mixed with unspoken urgency."
        } else {
            "Internal confrontation: quiet isolation driving deliberate action."
        }

        val charsToDirect = if (characters.isNotEmpty()) {
            characters
        } else {
            listOf(
                CharacterDnaEntity(
                    projectId = projectId,
                    characterId = "default-lead",
                    name = "PROTAGONIST",
                    ageDescription = "Adult",
                    facialAppearance = "Focused features",
                    hairstyle = "Production default",
                    clothing = "Primary costume",
                    bodyAppearance = "Balanced posture",
                    personality = "Determined",
                    voiceDescription = "Controlled cadence",
                    referenceImageUri = null,
                    consistencyDisclaimer = "No Character DNA stored yet."
                )
            )
        }

        charsToDirect.map { char ->
            val emotion = scene?.emotionalDirection?.ifBlank { "Focused resolve" } ?: "Focused resolve"
            val hasRef = !char.referenceImageUri.isNullOrBlank()
            val disclaimer = "Performance & Identity Notice: Provider '$selectedProviderId' receives descriptive facial/wardrobe prompts" +
                if (hasRef) " + reference URI (${char.referenceImageUri}), but generative diffusion models CANNOT guarantee 100% pixel-identical face or micro-expression lock across clips."
                else " WITHOUT a bound reference image; expect noticeable identity drift unless you attach a character portrait."

            CharacterPerformanceDirection(
                directionId = "perf_s${sceneNumber}_${char.characterId}",
                sceneNumber = sceneNumber,
                characterName = char.name,
                emotionalState = emotion,
                facialExpressionCue = "Grounded eye contact, subtle tension along brow and jaw (${char.facialAppearance.take(60)})",
                bodyLanguageBlocking = "Square shoulders entering ${scene?.location ?: "set"}, controlled weight shift reflecting '${char.personality.take(50)}'",
                dialogueDeliveryCue = "Measured breathing before operative word; match voice profile '${char.voiceDescription.take(50)}'",
                movementTrajectory = "2-step purposeful advance -> hold beat on mark for reaction cut",
                reactionCue = "0.5s micro-hesitation before responding, eyes tracking off-camera counterpoint",
                sceneObjective = "Achieve immediate scene goal: '${scene?.actionDescription?.take(80) ?: "Advance conflict"}'",
                relationshipDynamic = relationNote,
                imagePromptDirective = "${char.name}, ${char.facialAppearance}, wearing ${char.clothing}, ${char.hairstyle}, expression: $emotion",
                videoMotionDirective = "${char.name} moves subtly in 24fps natural tempo, realistic blinking and breathing micro-motion, camera holds steady",
                voiceDirectionCue = "${char.voiceDescription} | Emotional tone: $emotion | Clean pause phrasing",
                usesReferenceImage = hasRef,
                referenceImageUri = char.referenceImageUri,
                consistencyDisclosure = disclaimer
            )
        }
    }

    /**
     * Module 10: Centralized Multi-Language Cinematic Prompt Studio.
     * Enforces provider-capability honesty (image-only models receive capability warning on video prompts).
     */
    suspend fun generatePromptPackage(
        projectId: String,
        sceneNumber: Int,
        category: PromptCategory,
        language: PromptLanguage,
        providerId: String
    ): CinematicPromptTemplateEntity = withContext(Dispatchers.IO) {
        val scene = database.screenplayDao().getScenesDirect(projectId).find { it.sceneNumber == sceneNumber }
        val chars = database.characterDnaDao().getCharactersDirect(projectId)
        val shot = database.sceneShotSelectionDao().getForScene(projectId, sceneNumber).firstOrNull()

        val route = providerRouter.evaluateRouting(
            IntelligentProviderRouter.TaskRequirements(
                taskCategory = when {
                    category.requiredCapabilityTag.contains("VIDEO") -> "VIDEO"
                    category.requiredCapabilityTag == "IMAGE" -> "IMAGE"
                    else -> "STORY_TEXT"
                },
                requestedProviderId = providerId,
                requiresReferenceImageSupport = category == PromptCategory.IMAGE_TO_VIDEO || category == PromptCategory.CHARACTER_REFERENCE
            )
        )

        val capabilityNotice = if (!route.isAllowedToExecute) {
            "CAPABILITY/CONNECTIVITY NOTICE (${route.verifiedStatus.label}): ${route.blockedReason ?: "External cloud API unconfigured."}"
        } else {
            "Compatible with '${route.activeProviderId}' (${route.verifiedStatus.label}). Ref images supported: ${route.supportsReferenceImages}."
        }

        val charBlock = chars.joinToString("; ") { "${it.name} (${it.facialAppearance.take(45)}, ${it.clothing.take(40)})" }
            .ifBlank { "Lead Character (define Character DNA for stronger prompt fidelity)" }
        val sceneLoc = scene?.location ?: "CINEMATIC SET"
        val sceneAction = scene?.actionDescription?.ifBlank { "Dramatic turning point in scene" } ?: "Dramatic turning point"
        val cameraSpec = shot?.let { "${it.shotType}, ${it.lensSpec}, ${it.cameraMovement}" } ?: "35mm Anamorphic, Controlled Push-In"

        val promptText = when (language) {
            PromptLanguage.ENGLISH -> "[${category.label}] $sceneLoc (${scene?.timeOfDay ?: "NIGHT"}). Action: $sceneAction. Subjects: $charBlock. Optics: $cameraSpec. Mood: ${scene?.emotionalDirection ?: "High-tension realism"}."
            PromptLanguage.HINDI -> "[${category.label}] स्थान: $sceneLoc (${scene?.timeOfDay ?: "रात्रि"})। दृश्य क्रिया: $sceneAction। पात्र: $charBlock। कैमरा एवं प्रकाश: $cameraSpec। भाव: ${scene?.emotionalDirection ?: "गहन सिनेमाई तनाव"}।"
            PromptLanguage.ODIA -> "[${category.label}] ସ୍ଥାନ: $sceneLoc (${scene?.timeOfDay ?: "ରାତ୍ରି"})। ଦୃଶ୍ୟ ବିବରଣୀ: $sceneAction। ଚରିତ୍ର: $charBlock। କ୍ୟାମେରା ଓ ଆଲୋକ: $cameraSpec। ଭାବନା: ${scene?.emotionalDirection ?: "ଗଭୀର ସିନେମାଟିକ୍ ଉତ୍ତେଜନା"}।"
        }

        val entity = CinematicPromptTemplateEntity(
            promptId = "prm_${category.name.lowercase()}_${language.name.lowercase()}_s${sceneNumber}_${UUID.randomUUID().toString().take(6)}",
            projectId = projectId,
            sceneNumber = sceneNumber,
            promptCategory = category.name,
            language = language.displayName,
            providerId = providerId,
            capabilityNotes = capabilityNotice,
            title = "${category.label} (${language.displayName}) — Scene #$sceneNumber",
            promptBody = promptText,
            isSaved = true
        )
        database.cinematicPromptStudioDao().upsertPrompt(entity)
        entity
    }

    suspend fun saveEditedPrompt(prompt: CinematicPromptTemplateEntity, newBody: String): CinematicPromptTemplateEntity =
        withContext(Dispatchers.IO) {
            val updated = prompt.copy(promptBody = newBody, updatedAt = System.currentTimeMillis())
            database.cinematicPromptStudioDao().upsertPrompt(updated)
            updated
        }

    /**
     * AI Director of Photography optical breakdown for a scene via Firebase AI Logic (gemini-3.8-flash).
     * Respects locked shots in CreativeSuggestionDecisionEntity and tracks usage via ApiUsageTracker.
     */
    suspend fun generateAiCinematographyBreakdown(
        projectId: String,
        sceneNumber: Int,
        cameraBody: String,
        focalLengthMm: Int,
        aperture: String,
        kelvinTemp: Int,
        targetFps: Int,
        lightingRatio: String,
        visualStyle: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val scene = database.screenplayDao().getScenesDirect(projectId).find { it.sceneNumber == sceneNumber }
        val tracker = ApiUsageTracker.getInstance()
        val started = System.currentTimeMillis()
        try {
            val sceneDesc = scene?.let {
                "Scene ${it.sceneNumber} - ${it.sceneTitle} (${it.intExt} ${it.location} - ${it.timeOfDay}): ${it.actionDescription}. Mood: ${it.emotionalDirection}"
            } ?: "Scene $sceneNumber cinematic dramatic sequence"

            val prompt = """
                You are an ASC/BSC Master Cinematographer & Director of Photography.
                Configure 4 optical shot specs for:
                $sceneDesc
                Rig: $cameraBody, Primary Lens: ${focalLengthMm}mm $aperture, Color Temp: ${kelvinTemp}K,
                FPS: $targetFps, Lighting Contrast Ratio: $lightingRatio, Look: $visualStyle.

                Respond ONLY with JSON object:
                {
                  "cinematographySummary": "Brief DoP visual strategy",
                  "shots": [
                    {
                      "shotNumber": 1,
                      "movement": "WIDE_ESTABLISHING | DOLLY | TRACKING | CRANE | DRONE | HANDHELD | STEADICAM | ZOOM | POV | SLOW_MOTION | CINEMATIC_CLOSE_UP",
                      "angle": "Camera angle and framing",
                      "lens": "Specific lens mm and aperture",
                      "lighting": "Key/fill/rim & Kelvin spec",
                      "fps": $targetFps,
                      "note": "Action & focus pull note"
                    }
                  ]
                }
            """.trimIndent()

            val (response, _) = withTimeout(45_000L) {
                com.example.ai.providers.GeminiResilientExecutor.generateTextWithFallback(prompt)
            }
            val raw = response.text?.trim().orEmpty()
            val cleaned = raw.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val root = JSONObject(cleaned)
            val shotsArr = root.optJSONArray("shots") ?: JSONArray()
            var updatedCount = 0
            var skippedLocked = 0

            for (i in 0 until shotsArr.length().coerceAtMost(4)) {
                val obj = shotsArr.optJSONObject(i) ?: continue
                val shotNo = obj.optInt("shotNumber", i + 1).coerceIn(1, 4)
                val shotId = "hollywood_s${sceneNumber}_sh$shotNo"
                val existing = database.creativeDecisionDao().getById(projectId, shotId)
                if (existing?.isLocked == true) {
                    skippedLocked++
                    continue
                }
                val mvName = obj.optString("movement", "DOLLY")
                val movement = runCatching { HollywoodCameraMovement.valueOf(mvName) }
                    .getOrDefault(if (shotNo == 1) HollywoodCameraMovement.WIDE_ESTABLISHING else HollywoodCameraMovement.DOLLY)
                val payload = JSONObject().apply {
                    put("movement", movement.name)
                    put("angle", obj.optString("angle", "Eye-Level Anamorphic"))
                    put("lens", obj.optString("lens", "${focalLengthMm}mm Prime $aperture"))
                    put("lighting", obj.optString("lighting", "${kelvinTemp}K $lightingRatio Rim"))
                    put("fps", obj.optInt("fps", targetFps).coerceIn(24, 120))
                    put("note", obj.optString("note", "$cameraBody rig optical blocking"))
                }.toString()
                database.creativeDecisionDao().upsertDecision(
                    CreativeSuggestionDecisionEntity(
                        projectId = projectId,
                        decisionId = shotId,
                        domainCategory = "SHOT_SPEC",
                        targetKey = shotId,
                        status = "GEMINI_DP_PLANNED",
                        payloadJson = payload,
                        isLocked = false
                    )
                )
                updatedCount++
            }

            tracker.trackRequest(
                serviceName = ApiUsageTracker.SERVICE_GEMINI,
                engineNumber = 10,
                operation = "generateAiCinematographyBreakdown(S$sceneNumber)",
                durationMs = System.currentTimeMillis() - started,
                isSuccess = true,
                costOverride = 0.0
            )
            val summary = root.optString("cinematographySummary").ifBlank { "Applied $cameraBody (${focalLengthMm}mm, ${kelvinTemp}K)" }
            Result.success("$summary • Updated $updatedCount shot(s)" + if (skippedLocked > 0) " ($skippedLocked locked untouched)" else "")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            tracker.trackRequest(
                serviceName = ApiUsageTracker.SERVICE_GEMINI,
                engineNumber = 10,
                operation = "generateAiCinematographyBreakdown(S$sceneNumber)",
                durationMs = System.currentTimeMillis() - started,
                isSuccess = false,
                costOverride = 0.0,
                errorMessage = e.localizedMessage
            )
            Result.failure(IllegalStateException("Gemini Cinematography Planner failed: ${e.localizedMessage ?: "network/AppCheck unavailable"}", e))
        }
    }

    private fun parsePayload(raw: String): JSONObject? = runCatching { JSONObject(raw) }.getOrNull()
}
