package com.example.voice16

import android.content.Context
import com.example.ai.CinemaGeminiAiService
import com.example.character14.SupremeCharacterConsistencyEngine
import com.example.data.local.*
import com.example.director.IntelligentProviderRouter
import com.example.director.VerifiedProviderStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.util.UUID

/**
 * Coordinates Phase 16 Modules 1, 2, 3, 5, 7, 8, 9 & 11 cleanly while extending
 * Phase 2/14 Character DNA, Voice DNA, and Screenplay entities.
 */
class ActingDialogueAndMultilingualDirector(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val geminiService: CinemaGeminiAiService,
    private val providerRouter: IntelligentProviderRouter,
    private val characterEngine: SupremeCharacterConsistencyEngine
) {
    private val blockedImageExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp", "heic", "gif")

    private suspend fun isHttpsProxyReady(cfgDao: ProviderConfigDao, id: String): Boolean {
        val c = cfgDao.getConfig(id)
        return c != null && c.isEnabled &&
            com.example.util.ProviderSecretVault.hasConfiguredSecret(context, cfgDao, id, c) &&
            com.example.ai.providers.BackendProxyHttpTransport.isValidHttpsEndpoint(c.endpointUrl)
    }

    suspend fun getSpeechAndLipSyncProviderCapabilities(): List<SpeechProviderCapability> = withContext(Dispatchers.IO) {
        val cfgDao = database.providerConfigDao()
        val googleTtsConfigured = isHttpsProxyReady(cfgDao, "google-cloud-tts")
        val elevenConfigured = isHttpsProxyReady(cfgDao, "elevenlabs-tts")
        val openaiConfigured = isHttpsProxyReady(cfgDao, "openai-tts")
        val wav2LipConfigured = isHttpsProxyReady(cfgDao, "wav2lip-deploy")

        val syncLabsRouting = providerRouter.evaluateRouting(
            IntelligentProviderRouter.TaskRequirements("LIP_SYNC", "sync-labs")
        )
        val syncLabsConfigured = syncLabsRouting.isAllowedToExecute || isHttpsProxyReady(cfgDao, "sync-labs")

        listOf(
            SpeechProviderCapability(
                providerId = "android-tts-local",
                displayName = "Android Device TextToSpeech",
                category = "SPEECH_TTS",
                isLocalOnDevice = true,
                isCloudApiConfigured = true,
                status = VerifiedProviderStatus.LOCAL_ON_DEVICE,
                supportedLanguages = listOf("English (en-US)", "Hindi (hi-IN)", "Odia (or-IN, device pack dependent)"),
                supportedVoiceIds = listOf("device-default-voice", "device-hi-in", "device-or-in"),
                supportsPitchControl = true,
                supportsSpeedControl = true,
                supportsDedicatedEmotionParam = false,
                requiresPaidApproval = false,
                documentationSummary = "Standard Android Speech API (TextToSpeech.synthesizeToFile). Generates local PCM WAV.",
                honestyNote = "Free local synthesis. Does NOT have a dedicated emotion parameter — descriptive acting cues guide speed/pitch only."
            ),
            SpeechProviderCapability(
                providerId = "google-cloud-tts",
                displayName = "Google Cloud Text-to-Speech (Neural2)",
                category = "SPEECH_TTS",
                isLocalOnDevice = false,
                isCloudApiConfigured = googleTtsConfigured,
                status = if (googleTtsConfigured) VerifiedProviderStatus.VERIFIED_READY else VerifiedProviderStatus.UNCONFIGURED,
                supportedLanguages = listOf("Hindi (hi-IN)", "English (en-IN / en-US)", "Odia (or-IN)"),
                supportedVoiceIds = listOf("hi-IN-Neural2-A", "hi-IN-Neural2-B", "en-US-Neural2-J", "or-IN-Standard-A"),
                supportsPitchControl = true,
                supportsSpeedControl = true,
                supportsDedicatedEmotionParam = false,
                requiresPaidApproval = true,
                documentationSummary = "Google Cloud TTS Neural2 & Chirp voices via authorized HTTPS backend proxy.",
                honestyNote = if (googleTtsConfigured) {
                    "HTTPS backend proxy and Keystore secret configured."
                } else {
                    "API_NOT_CONFIGURED: Configure Google Cloud TTS HTTPS proxy credentials in AI Provider Control Center."
                }
            ),
            SpeechProviderCapability(
                providerId = "elevenlabs-tts",
                displayName = "ElevenLabs Neural Voice",
                category = "VOICE_CLONING",
                isLocalOnDevice = false,
                isCloudApiConfigured = elevenConfigured,
                status = if (elevenConfigured) VerifiedProviderStatus.VERIFIED_READY else VerifiedProviderStatus.UNCONFIGURED,
                supportedLanguages = listOf("English", "Hindi", "29+ Multilingual v2 (Odia limited/experimental)"),
                supportedVoiceIds = listOf("custom-authorized-clone", "eleven_multilingual_v2"),
                supportsPitchControl = false,
                supportsSpeedControl = true,
                supportsDedicatedEmotionParam = true,
                requiresPaidApproval = true,
                documentationSummary = "Cloud expressive speech & authorized voice cloning via secure HTTPS backend proxy.",
                honestyNote = if (elevenConfigured) {
                    "HTTPS backend proxy + Keystore credential configured. Explicit voice-owner consent enforced."
                } else {
                    "API_NOT_CONFIGURED: Enter backend proxy credentials in Provider Configuration to enable."
                }
            ),
            SpeechProviderCapability(
                providerId = "openai-tts",
                displayName = "OpenAI Audio Speech (gpt-4o-mini-tts)",
                category = "SPEECH_TTS",
                isLocalOnDevice = false,
                isCloudApiConfigured = openaiConfigured,
                status = if (openaiConfigured) VerifiedProviderStatus.VERIFIED_READY else VerifiedProviderStatus.UNCONFIGURED,
                supportedLanguages = listOf("English", "Hindi", "Odia (best-effort accent)"),
                supportedVoiceIds = listOf("alloy", "ash", "coral", "echo", "onyx", "sage", "verse"),
                supportsPitchControl = false,
                supportsSpeedControl = true,
                supportsDedicatedEmotionParam = true,
                requiresPaidApproval = true,
                documentationSummary = "Instruction-steered expressive TTS via HTTPS backend proxy.",
                honestyNote = if (openaiConfigured) {
                    "HTTPS backend proxy + Keystore credential configured."
                } else {
                    "API_NOT_CONFIGURED: Cloud OpenAI TTS proxy is not configured."
                }
            ),
            SpeechProviderCapability(
                providerId = "wav2lip-deploy",
                displayName = "Wav2Lip Neural Lip-Sync Deployment",
                category = "LIP_SYNC",
                isLocalOnDevice = false,
                isCloudApiConfigured = wav2LipConfigured,
                status = if (wav2LipConfigured) VerifiedProviderStatus.VERIFIED_READY else VerifiedProviderStatus.UNCONFIGURED,
                supportedLanguages = listOf("Hindi", "English", "Odia (phoneme-agnostic audio alignment)"),
                supportedVoiceIds = listOf("wav2lip-gan-hd", "wav2lip-base"),
                supportsPitchControl = false,
                supportsSpeedControl = false,
                supportsDedicatedEmotionParam = false,
                requiresPaidApproval = true,
                documentationSummary = "Aligns character mouth motion in video clips to dialogue WAV/MP3 audio via Wav2Lip HTTPS inference.",
                honestyNote = if (wav2LipConfigured) {
                    "Connected to authorized Wav2Lip HTTPS backend proxy."
                } else {
                    "API_NOT_CONFIGURED: Wav2Lip HTTPS backend server is not configured. Never fakes lip-synced video."
                }
            ),
            SpeechProviderCapability(
                providerId = "sync-labs",
                displayName = "Sync Labs / SadTalker Neural Lip-Sync",
                category = "LIP_SYNC",
                isLocalOnDevice = false,
                isCloudApiConfigured = syncLabsConfigured,
                status = if (syncLabsConfigured) VerifiedProviderStatus.VERIFIED_READY else syncLabsRouting.verifiedStatus,
                supportedLanguages = listOf("English", "Hindi", "Odia (phoneme-agnostic audio alignment)"),
                supportedVoiceIds = listOf("lipsync-2", "sadtalker-hd"),
                supportsPitchControl = false,
                supportsSpeedControl = false,
                supportsDedicatedEmotionParam = false,
                requiresPaidApproval = true,
                documentationSummary = "Aligns character mouth motion in video clips to dialogue WAV/MP3 audio.",
                honestyNote = if (syncLabsConfigured) {
                    "Connected to lip-sync backend proxy."
                } else {
                    "API_NOT_CONFIGURED: External neural lip-sync backend is not configured. Never fakes lip-synced video."
                }
            )
        )
    }

    // ─── MODULE 2: Character Voice DNA ─────────────────────────────────────────

    suspend fun saveExtendedVoiceProfile(
        projectId: String,
        characterId: String,
        voiceProfileId: String,
        language: String,
        accent: String,
        pitch: Float,
        speakingSpeed: Float,
        tone: String,
        voiceTexture: String,
        emotionalRange: String,
        pronunciationNotes: String,
        providerId: String,
        approvedVoiceRefUri: String? = null,
        voiceCloningConsentGranted: Boolean = false
    ): Result<CharacterVoiceDnaEntity> = withContext(Dispatchers.IO) {
        if (approvedVoiceRefUri != null) {
            val ext = approvedVoiceRefUri.substringAfterLast('.', "").lowercase()
            if (ext in blockedImageExtensions) {
                return@withContext Result.failure(
                    IllegalArgumentException("Policy block: Reference images (.$ext) cannot be used to create a voice clone. Upload an authorized audio sample.")
                )
            }
            if (!voiceCloningConsentGranted) {
                return@withContext Result.failure(
                    IllegalStateException("Explicit permission from the voice owner is required before attaching a voice reference sample.")
                )
            }
        }
        val packedDescription = "$tone | Texture: $voiceTexture | Range: $emotionalRange | Pronunciation: ${pronunciationNotes.ifBlank { "Natural" }}"
        val entity = CharacterVoiceDnaEntity(
            projectId = projectId,
            characterId = characterId,
            voiceId = voiceProfileId.ifBlank { "voice-$characterId" },
            voiceDescription = packedDescription,
            language = language,
            accent = accent.ifBlank { "Neutral Cinematic" },
            pitch = pitch.coerceIn(0.6f, 1.6f),
            speakingSpeed = speakingSpeed.coerceIn(0.6f, 1.6f),
            emotionalDelivery = "$tone ($emotionalRange)",
            approvedVoiceRefUri = approvedVoiceRefUri,
            authorizedProviderId = providerId.ifBlank { "android-tts-local" },
            voiceCloningConsentGranted = voiceCloningConsentGranted
        )
        characterEngine.saveVoiceDna(entity)
    }

    // ─── MODULE 5: Voice Cloning With Explicit Consent ─────────────────────────

    suspend fun registerAuthorizedVoiceSampleConsent(
        projectId: String,
        characterId: String,
        voiceOwnerName: String,
        explicitPermissionGranted: Boolean,
        authorizedSampleUri: String,
        providerId: String = "elevenlabs-tts"
    ): Result<VoiceConsentRecordEntity> = withContext(Dispatchers.IO) {
        if (!explicitPermissionGranted) {
            return@withContext Result.failure(
                IllegalStateException("Voice cloning blocked: explicit permission from the voice owner is mandatory.")
            )
        }
        if (voiceOwnerName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Voice owner name is required for consent record."))
        }
        val cleanUri = authorizedSampleUri.trim()
        val ext = cleanUri.substringAfterLast('.', "").lowercase()
        if (ext in blockedImageExtensions || cleanUri.contains("/images/", true)) {
            return@withContext Result.failure(
                IllegalArgumentException("Voice cloning policy violation: You cannot generate a voice clone from a person's image reference.")
            )
        }
        if (cleanUri.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Authorized audio sample URI is required."))
        }

        val consent = VoiceConsentRecordEntity(
            consentId = "vconsent-${UUID.randomUUID().toString().take(8)}",
            projectId = projectId,
            characterId = characterId,
            voiceOwnerName = voiceOwnerName.trim(),
            consentStatement = "I, ${voiceOwnerName.trim()}, grant explicit revocable permission to synthesize character '$characterId' voice for project '$projectId'.",
            explicitPermissionGranted = true,
            authorizedSampleUri = cleanUri,
            sampleSourceType = "AUDIO_SAMPLE_ONLY",
            providerId = providerId,
            policyComplianceNote = "Consent verified on ${java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())}; audio-only sample validated."
        )
        database.voiceConsentRecordDao().upsertConsent(consent)

        // Attach cleanly to existing CharacterVoiceDnaEntity if present
        val existingVoice = database.characterVoiceDnaDao().getVoiceForCharacter(projectId, characterId)
        val updatedVoice = (existingVoice ?: CharacterVoiceDnaEntity(
            projectId = projectId,
            characterId = characterId,
            voiceId = "clone-$characterId",
            voiceDescription = "Authorized clone for $characterId",
            language = "Hindi",
            accent = "Natural",
            emotionalDelivery = "Expressive"
        )).copy(
            approvedVoiceRefUri = cleanUri,
            authorizedProviderId = providerId,
            voiceCloningConsentGranted = true,
            updatedAt = System.currentTimeMillis()
        )
        database.characterVoiceDnaDao().upsertVoice(updatedVoice)
        Result.success(consent)
    }

    suspend fun revokeAndDeleteVoiceConsentSample(
        projectId: String,
        consentId: String
    ): Boolean = withContext(Dispatchers.IO) {
        val rec = database.voiceConsentRecordDao().getConsentById(consentId) ?: return@withContext false
        if (rec.authorizedSampleUri.startsWith("/") || rec.authorizedSampleUri.startsWith("file://")) {
            val f = RealAudioSynthesisAndQcService.resolveLocalFile(context, rec.authorizedSampleUri)
            if (f != null && f.exists() && f.absolutePath.contains(context.filesDir.absolutePath)) {
                runCatching { f.delete() }
            }
        }
        database.voiceConsentRecordDao().deleteConsent(consentId)
        val voice = database.characterVoiceDnaDao().getVoiceForCharacter(projectId, rec.characterId)
        if (voice != null && voice.approvedVoiceRefUri == rec.authorizedSampleUri) {
            database.characterVoiceDnaDao().upsertVoice(
                voice.copy(
                    approvedVoiceRefUri = null,
                    authorizedProviderId = "android-tts-local",
                    voiceCloningConsentGranted = false,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        true
    }

    // ─── MODULE 1 & MODULE 7: Supreme Dialogue Director (Multi-Char) ───────────

    suspend fun generateSceneDialogues(
        request: DialogueGenerationRequest
    ): Result<List<DialogueLineItemEntity>> = withContext(Dispatchers.IO) {
        val allProfiles = database.supremeCharacterProfileDao().getProfiles(request.projectId)
        val speakers = if (request.characterIds.isNotEmpty()) {
            allProfiles.filter { it.characterId in request.characterIds }.ifEmpty { allProfiles }
        } else {
            allProfiles
        }
        if (speakers.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Create or select at least one Character profile first so dialogue ownership stays bound to real character IDs.")
            )
        }

        val voiceMap = database.characterVoiceDnaDao().getVoicesForProject(request.projectId)
            .associateBy { it.characterId }

        val textRoute = providerRouter.evaluateRouting(
            IntelligentProviderRouter.TaskRequirements("STORY_TEXT", "gemini-ai-logic")
        )

        val generated = mutableListOf<DialogueLineItemEntity>()
        var cursorMs = 0L

        speakers.forEachIndexed { idx, speaker ->
            val listener = speakers[(idx + 1) % speakers.size]
            val listenerName = if (speakers.size > 1) listener.characterName else "Off-screen focal point"
            val voice = voiceMap[speaker.characterId]
            val lineId = "dlg-${request.projectId}-s${request.sceneNumber}-${speaker.characterId}-${idx + 1}"

            val geminiOut = if (textRoute.isAllowedToExecute) {
                geminiService.generateHindiCinematicDialogue(
                    characterName = speaker.characterName,
                    sceneContext = "${request.genre} • ${request.sceneSituation} • Listening: $listenerName • Personality: ${speaker.personality}",
                    emotion = "${request.emotion.label} (${request.deliveryStyle})",
                    targetLanguage = request.language
                ).getOrNull()
            } else null

            val defaultHindi = if (idx % 2 == 0) {
                "क्या तुम्हें सचमुच लगता है कि हम इस तूफ़ान के सामने झुक जाएंगे?"
            } else {
                "नहीं, जब तक आखिरी सांस बाकी है, हम पीछे नहीं हटेंगे।"
            }
            val defaultEnglish = if (idx % 2 == 0) {
                "Do you really believe we will yield before this storm?"
            } else {
                "Never. As long as a single breath remains, we hold the line."
            }
            val defaultOdia = if (idx % 2 == 0) {
                "ତୁମେ କ'ଣ ସତରେ ଭାବୁଛ ଯେ ଆମେ ଏହି ଝଡ଼ ଆଗରେ ହାର ମାନିବୁ?"
            } else {
                "ନାହିଁ, ଶେଷ ନିଶ୍ୱାସ ଥିବା ପର୍ଯ୍ୟନ୍ତ ଆମେ ପଛକୁ ହଟିବୁ ନାହିଁ।"
            }

            val hi = geminiOut?.dialogueHindiDevanagari?.ifBlank { defaultHindi } ?: defaultHindi
            val en = geminiOut?.dialogueEnglishSub?.ifBlank { defaultEnglish } ?: defaultEnglish
            val or = geminiOut?.dialogueOdia?.ifBlank { defaultOdia } ?: defaultOdia
            val primary = when {
                request.language.equals("Hindi", true) -> hi
                request.language.equals("Odia", true) -> or
                else -> en
            }
            val durMs = estimateSpeechDurationMs(primary, voice?.speakingSpeed ?: 1.0f)

            val item = DialogueLineItemEntity(
                lineId = lineId,
                projectId = request.projectId,
                sceneNumber = request.sceneNumber,
                speakingOrder = idx + 1,
                characterId = speaker.characterId,
                characterName = speaker.characterName,
                voiceProfileId = voice?.voiceId ?: "voice-${speaker.characterId}",
                language = request.language,
                primaryText = primary,
                hindiText = hi,
                englishText = en,
                odiaText = or,
                deliveryStyle = geminiOut?.deliveryInstructions?.ifBlank { request.deliveryStyle } ?: request.deliveryStyle,
                emotionalState = request.emotion.label,
                emotionalIntensity = 0.78f,
                listeningCharacterName = listenerName,
                reactionShotNote = "Cut to $listenerName subtle reaction (0.4s eye-line shift) after line ${idx + 1}.",
                startTimeMs = cursorMs,
                endTimeMs = cursorMs + durMs,
                durationMs = durMs,
                audioProviderId = voice?.authorizedProviderId ?: "android-tts-local",
                speakingSpeed = voice?.speakingSpeed ?: 1.0f,
                pitch = voice?.pitch ?: 1.0f,
                aiSource = if (geminiOut != null) "Firebase AI Logic (gemini-3.8-flash)" else "Structured Scene Dialogue Draft (Offline — Review/Edit)"
            )
            generated.add(item)
            saveDialogueVersionSnapshot(item, "Initial scene dialogue generation")
            cursorMs += durMs + 350L
        }

        val existingOtherScenes = database.dialogueLineItemDao().getLinesForProject(request.projectId)
            .filter { it.sceneNumber != request.sceneNumber }
        database.dialogueLineItemDao().upsertAll(existingOtherScenes + generated)

        // Generate paired AI Acting Directions for every character in the scene
        generateActingDirectionsForScene(
            projectId = request.projectId,
            sceneNumber = request.sceneNumber,
            emotion = request.emotion,
            voiceStyle = mapEmotionToVoiceStyle(request.emotion),
            sceneSituation = request.sceneSituation
        )

        Result.success(generated)
    }

    suspend fun editOrApproveDialogueLine(
        lineId: String,
        newText: String,
        newStartTimeMs: Long? = null,
        newEndTimeMs: Long? = null,
        newEmotion: String? = null,
        approve: Boolean = false
    ): Result<DialogueLineItemEntity> = withContext(Dispatchers.IO) {
        val current = database.dialogueLineItemDao().getLineById(lineId)
            ?: return@withContext Result.failure(IllegalArgumentException("Dialogue line '$lineId' not found."))
        val trimmed = newText.trim()
        if (trimmed.isBlank()) return@withContext Result.failure(IllegalArgumentException("Dialogue text cannot be blank."))

        val startMs = (newStartTimeMs ?: current.startTimeMs).coerceAtLeast(0L)
        val endMs = (newEndTimeMs ?: (startMs + maxOf(1000L, estimateSpeechDurationMs(trimmed, current.speakingSpeed))))
            .coerceAtLeast(startMs + 400L)
        val nextVer = current.versionNumber + 1
        val updated = current.copy(
            primaryText = trimmed,
            hindiText = if (current.language.equals("Hindi", true)) trimmed else current.hindiText,
            englishText = if (current.language.equals("English", true)) trimmed else current.englishText,
            odiaText = if (current.language.equals("Odia", true)) trimmed else current.odiaText,
            emotionalState = newEmotion ?: current.emotionalState,
            startTimeMs = startMs,
            endTimeMs = endMs,
            durationMs = endMs - startMs,
            versionNumber = nextVer,
            approvalStatus = if (approve) "APPROVED" else current.approvalStatus,
            updatedAt = System.currentTimeMillis()
        )
        database.dialogueLineItemDao().upsertLine(updated)
        saveDialogueVersionSnapshot(updated, if (approve) "Edited & approved v$nextVer" else "User edited text/timing v$nextVer")
        Result.success(updated)
    }

    suspend fun regenerateSingleDialogueLine(
        lineId: String,
        emotion: ActingEmotion,
        deliveryStyle: String
    ): Result<DialogueLineItemEntity> = withContext(Dispatchers.IO) {
        val current = database.dialogueLineItemDao().getLineById(lineId)
            ?: return@withContext Result.failure(IllegalArgumentException("Line '$lineId' not found."))
        val route = providerRouter.evaluateRouting(IntelligentProviderRouter.TaskRequirements("STORY_TEXT", "gemini-ai-logic"))
        val gemini = if (route.isAllowedToExecute) {
            geminiService.generateHindiCinematicDialogue(
                characterName = current.characterName,
                sceneContext = "Scene ${current.sceneNumber}, listening: ${current.listeningCharacterName}",
                emotion = "${emotion.label} • $deliveryStyle",
                targetLanguage = current.language
            ).getOrNull()
        } else null

        val regeneratedText = gemini?.let {
            when {
                current.language.equals("Hindi", true) -> it.dialogueHindiDevanagari
                current.language.equals("Odia", true) -> it.dialogueOdia
                else -> it.dialogueEnglishSub
            }
        }?.takeIf { it.isNotBlank() } ?: when {
            current.language.equals("Hindi", true) -> "${current.primaryText.substringBefore("।")} — इस बार सच छिपाया नहीं जा सकता।"
            current.language.equals("Odia", true) -> "${current.primaryText} — ଏଥର ସତ୍ୟ ଲୁଚି ରହିବ ନାହିଁ।"
            else -> "${current.primaryText} — the truth leaves no room for doubt now."
        }

        val nextVer = current.versionNumber + 1
        val newDur = estimateSpeechDurationMs(regeneratedText, current.speakingSpeed)
        val updated = current.copy(
            primaryText = regeneratedText,
            hindiText = if (current.language.equals("Hindi", true)) regeneratedText else current.hindiText,
            englishText = if (current.language.equals("English", true)) regeneratedText else current.englishText,
            odiaText = if (current.language.equals("Odia", true)) regeneratedText else current.odiaText,
            emotionalState = emotion.label,
            deliveryStyle = deliveryStyle,
            durationMs = newDur,
            endTimeMs = current.startTimeMs + newDur,
            versionNumber = nextVer,
            approvalStatus = "DRAFT",
            aiSource = if (gemini != null) "Regenerated via Gemini 3.8" else "Regenerated Draft (Offline)",
            updatedAt = System.currentTimeMillis()
        )
        database.dialogueLineItemDao().upsertLine(updated)
        saveDialogueVersionSnapshot(updated, "Regenerated line (${emotion.label})")
        Result.success(updated)
    }

    suspend fun approveDialogueSequenceForScene(projectId: String, sceneNumber: Int): Int =
        withContext(Dispatchers.IO) {
            val lines = database.dialogueLineItemDao().getLinesForScene(projectId, sceneNumber)
            val approved = lines.map { it.copy(approvalStatus = "APPROVED", updatedAt = System.currentTimeMillis()) }
            database.dialogueLineItemDao().upsertAll(approved)
            approved.size
        }

    // ─── MODULE 3 & MODULE 9: AI Acting Director + Emotional Performance ───────

    suspend fun generateActingDirectionsForScene(
        projectId: String,
        sceneNumber: Int,
        emotion: ActingEmotion,
        voiceStyle: EmotionalVoiceStyle,
        sceneSituation: String,
        targetSpeechProviderId: String = "android-tts-local"
    ): List<ActingDirectionEntity> = withContext(Dispatchers.IO) {
        val profiles = database.supremeCharacterProfileDao().getProfiles(projectId)
        val supportsDirectEmotionParam = targetSpeechProviderId == "elevenlabs-tts" || targetSpeechProviderId == "openai-tts"

        val directions = profiles.map { prof ->
            val providerCue = if (supportsDirectEmotionParam) {
                "Provider '$targetSpeechProviderId' receives style '${voiceStyle.label}' parameter + descriptive delivery notes."
            } else {
                "DESCRIPTIVE ACTING DIRECTION ONLY: '$targetSpeechProviderId' has NO dedicated emotion parameter; approximated with pitch=${emotion.suggestedPitchDelta}, rate=${emotion.suggestedRateDelta}. Cue: ${voiceStyle.deliveryDescriptor}"
            }
            ActingDirectionEntity(
                projectId = projectId,
                sceneNumber = sceneNumber,
                characterId = prof.characterId,
                characterName = prof.characterName,
                emotionTag = emotion.name,
                emotionalIntensity = 0.8f,
                facialExpression = "${emotion.label}: subtle tension matching facial traits (${prof.faceDescription.take(45)})",
                eyeMovement = "Focused eye-line, deliberate blink pause before operative beat",
                bodyLanguage = "Grounded weight distribution reflecting '${prof.personality.take(45)}'",
                posture = when (emotion) {
                    ActingEmotion.CONFIDENCE, ActingEmotion.DETERMINATION -> "Upright open shoulders, steady chin"
                    ActingEmotion.FEAR, ActingEmotion.EMOTIONAL_BREAKDOWN -> "Guarded drawn-in shoulders, bowed breath cadence"
                    else -> "Responsive dramatic stance"
                },
                handGestures = "Controlled minimalist hand accent on operative phrase",
                walkingStyle = if (emotion == ActingEmotion.CONFIDENCE) "Measured deliberate stride" else "Controlled hesitant pace",
                reactionTiming = "0.45s micro-beat intake before cue response",
                dialogueDelivery = voiceStyle.deliveryDescriptor,
                sceneSpecificDirection = "Scene #$sceneNumber: $sceneSituation",
                emotionalVoiceStyle = voiceStyle.name,
                descriptiveProviderCue = providerCue,
                preservesCharacterIdentityNote = "Locks core facial features (${prof.faceDescription.take(40)}) & personality while shifting expression.",
                isApproved = false
            )
        }
        database.actingDirectionDao().upsertAll(directions)
        directions
    }

    // ─── MODULE 11: Multilingual Dialogue Workflow (Literal vs Adaptation) ─────

    suspend fun buildMultilingualAdaptationPreview(
        lineId: String,
        targetLanguage: String
    ): Result<DialogueMultilingualAdaptationResult> = withContext(Dispatchers.IO) {
        val line = database.dialogueLineItemDao().getLineById(lineId)
            ?: return@withContext Result.failure(IllegalArgumentException("Line '$lineId' not found."))

        val route = providerRouter.evaluateRouting(IntelligentProviderRouter.TaskRequirements("STORY_TEXT", "gemini-ai-logic"))
        val gemini = if (route.isAllowedToExecute) {
            geminiService.generateHindiCinematicDialogue(
                characterName = line.characterName,
                sceneContext = "Translate & culturally adapt preserving emotion '${line.emotionalState}': \"${line.primaryText}\"",
                emotion = line.emotionalState,
                targetLanguage = targetLanguage
            ).getOrNull()
        } else null

        val cachedTarget = when {
            targetLanguage.equals("Hindi", true) -> gemini?.dialogueHindiDevanagari ?: line.hindiText
            targetLanguage.equals("Odia", true) -> gemini?.dialogueOdia ?: line.odiaText
            else -> gemini?.dialogueEnglishSub ?: line.englishText
        }

        val literal = "[Literal from ${line.language}] $cachedTarget"
        val cultural = cachedTarget

        Result.success(
            DialogueMultilingualAdaptationResult(
                lineId = line.lineId,
                sourceLanguage = line.language,
                targetLanguage = targetLanguage,
                literalTranslation = literal,
                culturalAdaptation = cultural,
                aiSource = if (gemini != null) "Firebase AI Logic (gemini-3.8-flash)" else "Offline Bilingual Script Cache (Requires Review)",
                requiresUserApprovalBeforeReplace = true
            )
        )
    }

    suspend fun applyApprovedLanguageAdaptation(
        lineId: String,
        targetLanguage: String,
        chosenText: String,
        userApprovedReplace: Boolean
    ): Result<DialogueLineItemEntity> = withContext(Dispatchers.IO) {
        if (!userApprovedReplace) {
            return@withContext Result.failure(
                IllegalStateException("User approval is required before replacing original dialogue with adapted '$targetLanguage' text.")
            )
        }
        val current = database.dialogueLineItemDao().getLineById(lineId)
            ?: return@withContext Result.failure(IllegalArgumentException("Line '$lineId' not found."))

        saveDialogueVersionSnapshot(current, "Preserved ${current.language} original before replacing with approved $targetLanguage adaptation")

        val nextVer = current.versionNumber + 1
        val newDur = estimateSpeechDurationMs(chosenText, current.speakingSpeed)
        val updated = current.copy(
            language = targetLanguage,
            primaryText = chosenText.trim(),
            hindiText = if (targetLanguage.equals("Hindi", true)) chosenText.trim() else current.hindiText,
            englishText = if (targetLanguage.equals("English", true)) chosenText.trim() else current.englishText,
            odiaText = if (targetLanguage.equals("Odia", true)) chosenText.trim() else current.odiaText,
            durationMs = newDur,
            endTimeMs = current.startTimeMs + newDur,
            versionNumber = nextVer,
            approvalStatus = "APPROVED",
            updatedAt = System.currentTimeMillis()
        )
        database.dialogueLineItemDao().upsertLine(updated)
        saveDialogueVersionSnapshot(updated, "Approved $targetLanguage adaptation v$nextVer")
        Result.success(updated)
    }

    private suspend fun saveDialogueVersionSnapshot(line: DialogueLineItemEntity, reason: String) {
        database.dialogueLineVersionDao().upsertVersion(
            DialogueLineVersionEntity(
                versionId = "dver-${line.lineId}-v${line.versionNumber}-${UUID.randomUUID().toString().take(5)}",
                lineId = line.lineId,
                projectId = line.projectId,
                sceneNumber = line.sceneNumber,
                versionNumber = line.versionNumber,
                characterName = line.characterName,
                language = line.language,
                textSnapshot = line.primaryText,
                startTimeMs = line.startTimeMs,
                endTimeMs = line.endTimeMs,
                audioFileUri = line.audioFileUri,
                changeReason = reason
            )
        )
    }

    companion object {
        fun estimateSpeechDurationMs(text: String, speed: Float): Long {
            val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }.coerceAtLeast(2)
            val baseMs = (words * 420L).coerceIn(1800L, 12000L)
            return (baseMs / speed.coerceIn(0.6f, 1.6f)).toLong().coerceAtLeast(1200L)
        }

        fun mapEmotionToVoiceStyle(emotion: ActingEmotion): EmotionalVoiceStyle = when (emotion) {
            ActingEmotion.ANGER -> EmotionalVoiceStyle.ANGRY_SHOUTING
            ActingEmotion.FEAR -> EmotionalVoiceStyle.FEARFUL
            ActingEmotion.LOVE -> EmotionalVoiceStyle.ROMANTIC
            ActingEmotion.SADNESS, ActingEmotion.EMOTIONAL_BREAKDOWN -> EmotionalVoiceStyle.QUIET_EMOTIONAL
            ActingEmotion.CONFIDENCE, ActingEmotion.DETERMINATION -> EmotionalVoiceStyle.CONFIDENT_ANNOUNCEMENT
            ActingEmotion.SURPRISE -> EmotionalVoiceStyle.DRAMATIC_REACTION
            ActingEmotion.SUSPENSE -> EmotionalVoiceStyle.WHISPERING
            ActingEmotion.HAPPINESS -> EmotionalVoiceStyle.ROMANTIC
        }
    }
}
