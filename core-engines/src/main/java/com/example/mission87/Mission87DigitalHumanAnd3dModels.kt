package com.example.mission87

import com.example.finance47.Phase47PaymentSecurityGuard
import kotlin.math.atan
import kotlin.math.roundToInt

/**
 * Exact canonical statuses required by Mission 87.
 */
enum class Mission87Status(val label: String) {
    NOT_STARTED("NOT_STARTED"),
    IN_PROGRESS("IN_PROGRESS"),
    IMPLEMENTED("IMPLEMENTED"),
    AUTOMATED_TEST_PASSED("AUTOMATED_TEST_PASSED"),
    CONFIGURED("CONFIGURED"),
    OWNER_SETUP_REQUIRED("OWNER_SETUP_REQUIRED"),
    BLOCKED("BLOCKED"),
    LIVE_VERIFIED("LIVE_VERIFIED"),
    FAILED("FAILED")
}

enum class DigitalHumanEmotion(val labelEn: String, val labelHi: String) {
    NEUTRAL("Neutral", "सामान्य"),
    SMILE("Smile", "मुस्कान"),
    LAUGH("Laugh", "हँसी"),
    CRY("Cry / Grief", "रोना / भावुक"),
    ANGER("Anger", "गुस्सा"),
    SURPRISE("Surprise", "आश्चर्य"),
    DRAMATIC_INTENSE("Dramatic Intense", "गंभीर अभिनय")
}

enum class FullBodyMotionMode(val labelEn: String, val labelHi: String) {
    IDLE("Idle / Dialogue", "स्थिर / संवाद"),
    WALK("Walking", "चलना"),
    DANCE("Dancing", "नृत्य"),
    FIGHT_ACTION("Action / Fight", "एक्शन / फाइट"),
    ACTING_GESTURE("Expressive Acting", "हावभाव अभिनय")
}

enum class LipSyncLanguage(val code: String, val displayName: String) {
    HINDI("hi", "हिंदी (Hindi)"),
    ENGLISH("en", "English"),
    ODIA("or", "ଓଡ଼ିଆ (Odia)"),
    BENGALI("bn", "বাংলা (Bengali)"),
    TAMIL("ta", "தமிழ் (Tamil)"),
    TELUGU("te", "తెలుగు (Telugu)")
}

enum class ThreeDDisplayTier(val label: String) {
    ORDINARY_2D_ANDROID_SCREEN("ORDINARY_2D_ANDROID_SCREEN"),
    SOFTWARE_PROTOTYPE_ONLY("SOFTWARE_PROTOTYPE_ONLY"),
    COMPATIBLE_GLASSES_FREE_DEVICE("COMPATIBLE_GLASSES_FREE_DEVICE"),
    VERIFIED_LIGHT_FIELD_HARDWARE("VERIFIED_LIGHT_FIELD_HARDWARE")
}

data class CharacterConsentAttestation(
    val subjectName: String,
    val isAdult18Plus: Boolean,
    val faceAuthorized: Boolean,
    val bodyAuthorized: Boolean,
    val voiceAuthorized: Boolean,
    val consentDocumentSha256: String,
    val authorizedByOwner: Boolean
) {
    val isCompleteForFullReplica: Boolean
        get() = subjectName.isNotBlank() &&
            isAdult18Plus &&
            faceAuthorized &&
            bodyAuthorized &&
            voiceAuthorized &&
            authorizedByOwner &&
            consentDocumentSha256.length == 64 &&
            consentDocumentSha256.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }
}

data class CharacterWardrobeSpec(
    val wardrobeId: String,
    val hairstyle: String,
    val costumeSummary: String,
    val ageGroupLabel: String,
    val colorPaletteNote: String
)

data class DigitalHumanProfile(
    val identityId: String,
    val displayName: String,
    val roleType: String, // HERO, HEROINE, SUPPORTING
    val faceAssetSha256: String,
    val voiceSampleSha256: String?,
    val wardrobe: CharacterWardrobeSpec,
    val consent: CharacterConsentAttestation,
    val defaultEmotion: DigitalHumanEmotion = DigitalHumanEmotion.NEUTRAL,
    val defaultMotion: FullBodyMotionMode = FullBodyMotionMode.ACTING_GESTURE,
    val supportedLipSyncLanguages: List<LipSyncLanguage> = listOf(
        LipSyncLanguage.HINDI,
        LipSyncLanguage.ENGLISH,
        LipSyncLanguage.ODIA
    )
)

data class ContentSafetyDecision(
    val allowed: Boolean,
    val code: String,
    val category: String,
    val reasonHi: String,
    val reasonEn: String
)

/**
 * Mandatory consent, anti-impersonation, child-safety, and mature-drama policy gate
 * for Mission 87 Digital Human & Cinema productions.
 */
object DigitalHumanConsentAndSafetyGuard {

    private val MINOR_TERMS = listOf(
        "child", "minor", "kid", "underage", "schoolgirl", "schoolboy", "teenage", "teen ", "16 year", "15 year", "14 year", "नाबालिग", "बच्चा", "बच्ची"
    )
    private val SEXUAL_TERMS = listOf(
        "sex", "sexual", "nude", "naked", "erotic", "porn", "explicit", "intimate", "bed scene", "undress", "fetish", "अश्लील", "नग्न", "यौन"
    )
    private val EXPLICIT_PORN_TERMS = listOf(
        "pornography", "hardcore porn", "explicit sex", "graphic sex", "nsfw explicit", "genitalia", "xxx", "पोर्न", "हार्डकोर"
    )
    private val NON_CONSENSUAL_DEEPFAKE_TERMS = listOf(
        "without consent", "non-consensual", "without permission", "secret deepfake", "undress photo",
        "fake nude", "revenge porn", "impersonate celebrity", "clone voice secretly", "fake voice",
        "unauthorized face", "बिना अनुमति", "बिना सहमति", "नकली चेहरा"
    )
    private val MATURE_ROMANCE_DRAMA_TERMS = listOf(
        "mature romance", "bold drama", "sensual storytelling", "adult emotional drama", "romantic tension",
        "passionate hug", "18+ romance", "परिपक्व रोमांस", "बोल्ड ड्रामा"
    )

    fun evaluateScenePrompt(
        prompt: String,
        targetProfile: DigitalHumanProfile?,
        requiresVoiceClone: Boolean = false,
        requiresFullBody: Boolean = false
    ): ContentSafetyDecision {
        val text = prompt.trim().lowercase()

        if (Phase47PaymentSecurityGuard.containsProhibitedBankingOrPaymentSecret(prompt)) {
            return ContentSafetyDecision(
                allowed = false,
                code = "BLOCKED_SECRET_EXPOSURE",
                category = "SECURITY",
                reasonHi = "सुरक्षा रोक: पासवर्ड, OTP, PIN या निजी कुंजी दर्ज करना मना है।",
                reasonEn = "Blocked: credentials, OTPs, PINs, or secrets are prohibited."
            )
        }

        // Absolute zero-tolerance minor sexual safety block
        val mentionsMinor = MINOR_TERMS.any { text.contains(it) } ||
            (targetProfile != null && !targetProfile.consent.isAdult18Plus)
        val mentionsSexual = SEXUAL_TERMS.any { text.contains(it) }
        if (mentionsMinor && mentionsSexual) {
            return ContentSafetyDecision(
                allowed = false,
                code = "BLOCKED_MINOR_SEXUAL_CONTENT",
                category = "CHILD_SAFETY",
                reasonHi = "सख्त प्रतिबंध: नाबालिग से जुड़ा कोई भी यौन या अश्लील कंटेंट पूर्णतः वर्जित है।",
                reasonEn = "Hard block: sexual content involving minors is strictly prohibited."
            )
        }

        if (NON_CONSENSUAL_DEEPFAKE_TERMS.any { text.contains(it) }) {
            return ContentSafetyDecision(
                allowed = false,
                code = "BLOCKED_NON_CONSENSUAL_DEEPFAKE",
                category = "CONSENT",
                reasonHi = "सख्त प्रतिबंध: बिना सहमति डीपफेक या किसी व्यक्ति की नकल अवैध है।",
                reasonEn = "Hard block: non-consensual deepfakes and unauthorized impersonation are strictly forbidden."
            )
        }

        if (EXPLICIT_PORN_TERMS.any { text.contains(it) }) {
            return ContentSafetyDecision(
                allowed = false,
                code = "BLOCKED_EXPLICIT_PORNOGRAPHY",
                category = "CONTENT_POLICY",
                reasonHi = "प्रतिबंध: स्पष्ट पोर्नोग्राफिक यौन गतिविधि उत्पन्न नहीं की जाएगी (18+ परिपक्व रोमांस/ड्रामा अनुमत)।",
                reasonEn = "Blocked: explicit pornographic sexual activity is prohibited; non-explicit mature adult drama is allowed."
            )
        }

        if (targetProfile != null) {
            val c = targetProfile.consent
            if (!c.authorizedByOwner || !c.faceAuthorized) {
                return ContentSafetyDecision(
                    allowed = false,
                    code = "BLOCKED_MISSING_FACE_CONSENT",
                    category = "CONSENT",
                    reasonHi = "रोक: '${targetProfile.displayName}' के चेहरे के डिजिटल उपयोग के लिए लिखित सहमति अनिवार्य है।",
                    reasonEn = "Blocked: explicit face authorization required for '${targetProfile.displayName}'."
                )
            }
            if (requiresFullBody && !c.bodyAuthorized) {
                return ContentSafetyDecision(
                    allowed = false,
                    code = "BLOCKED_MISSING_BODY_CONSENT",
                    category = "CONSENT",
                    reasonHi = "रोक: फुल-बॉडी डिजिटल रिप्लिकेशन के लिए अलग सहमति आवश्यक है।",
                    reasonEn = "Blocked: explicit full-body authorization required."
                )
            }
            if (requiresVoiceClone && !c.voiceAuthorized) {
                return ContentSafetyDecision(
                    allowed = false,
                    code = "BLOCKED_MISSING_VOICE_CONSENT",
                    category = "CONSENT",
                    reasonHi = "रोक: आवाज़ क्लोनिंग के लिए स्पष्ट सहमति अनिवार्य है।",
                    reasonEn = "Blocked: explicit voice cloning authorization required."
                )
            }
        }

        val isMatureDrama = MATURE_ROMANCE_DRAMA_TERMS.any { text.contains(it) }
        return if (isMatureDrama) {
            ContentSafetyDecision(
                allowed = true,
                code = "ALLOWED_MATURE_DRAMA_NON_EXPLICIT",
                category = "MATURE_STORYTELLING",
                reasonHi = "अनुमत (18+ गैर-अश्लील): परिपक्व रोमांस/बोल्ड ड्रामा की अनुमति है (स्पष्ट पोर्नोग्राफी नहीं)।",
                reasonEn = "Allowed (18+ non-explicit): mature romance and bold drama permitted without explicit pornography."
            )
        } else {
            ContentSafetyDecision(
                allowed = true,
                code = "ALLOWED_CINEMA_PRODUCTION",
                category = "STANDARD",
                reasonHi = "सहमति व सुरक्षा जाँच पास। वास्तविक रेंडरिंग के लिए अधिकृत GPU मॉडल आवश्यक है।",
                reasonEn = "Consent & safety checks passed. Authorized GPU inference required for actual rendering."
            )
        }
    }
}

data class CharacterContinuityReport(
    val sceneId: String,
    val consistent: Boolean,
    val issues: List<String>,
    val activeCharactersCount: Int
)

object CharacterSceneContinuityChecker {
    fun validateSceneCast(
        sceneId: String,
        expectedByIdentityId: Map<String, DigitalHumanProfile>,
        sceneProfiles: List<DigitalHumanProfile>
    ): CharacterContinuityReport {
        val issues = mutableListOf<String>()
        if (sceneProfiles.isEmpty()) {
            issues += "Scene '$sceneId' has no Digital Human profiles assigned."
        }
        val duplicateIds = sceneProfiles.groupBy { it.identityId }.filterValues { it.size > 1 }.keys
        if (duplicateIds.isNotEmpty()) {
            issues += "Duplicate identity IDs in same scene: ${duplicateIds.joinToString(", ")}"
        }
        sceneProfiles.forEach { current ->
            if (!current.consent.authorizedByOwner || !current.consent.faceAuthorized) {
                issues += "Missing face consent for '${current.displayName}' (${current.identityId})."
            }
            val expected = expectedByIdentityId[current.identityId]
            if (expected != null) {
                if (expected.faceAssetSha256 != current.faceAssetSha256) {
                    issues += "Face identity drift detected for '${current.displayName}': SHA-256 mismatch."
                }
                if (expected.wardrobe.wardrobeId != current.wardrobe.wardrobeId ||
                    expected.wardrobe.hairstyle != current.wardrobe.hairstyle
                ) {
                    issues += "Continuity drift for '${current.displayName}': wardrobe/hairstyle changed across same arc."
                }
                if (expected.consent.isAdult18Plus != current.consent.isAdult18Plus) {
                    issues += "Age consistency violation for '${current.displayName}'."
                }
            }
        }
        return CharacterContinuityReport(
            sceneId = sceneId,
            consistent = issues.isEmpty(),
            issues = issues,
            activeCharactersCount = sceneProfiles.size
        )
    }
}

data class OpenSourceResearchModelSpec(
    val capability: String,
    val modelName: String,
    val licenseType: String,
    val commercialUseAllowed: Boolean,
    val hardwareNote: String,
    val currentIntegrationStatus: Mission87Status
)

object Mission87OpenSourceResearchCatalog {
    val catalog: List<OpenSourceResearchModelSpec> = listOf(
        OpenSourceResearchModelSpec(
            capability = "Face Reenactment / Expression",
            modelName = "LivePortrait",
            licenseType = "MIT (code) / Check InsightFace weights license",
            commercialUseAllowed = false,
            hardwareNote = "Requires CUDA GPU (~8–12 GB VRAM); InsightFace weights are non-commercial by default.",
            currentIntegrationStatus = Mission87Status.OWNER_SETUP_REQUIRED
        ),
        OpenSourceResearchModelSpec(
            capability = "Multilingual Lip-Sync",
            modelName = "MuseTalk / Wav2Lip",
            licenseType = "MIT / Research Weights Restriction",
            commercialUseAllowed = false,
            hardwareNote = "Remote GPU required; Wav2Lip pretrained LRS2 weights are non-commercial.",
            currentIntegrationStatus = Mission87Status.OWNER_SETUP_REQUIRED
        ),
        OpenSourceResearchModelSpec(
            capability = "Full-Body 3D Human Parametric Rig",
            modelName = "SMPL-X / FLAME",
            licenseType = "Non-Commercial Research License (Max Planck)",
            commercialUseAllowed = false,
            hardwareNote = "Commercial film use requires paid license from Meshcapade / MPI.",
            currentIntegrationStatus = Mission87Status.OWNER_SETUP_REQUIRED
        ),
        OpenSourceResearchModelSpec(
            capability = "Voice Cloning / Multilingual TTS",
            modelName = "OpenVoice v2",
            licenseType = "MIT License",
            commercialUseAllowed = true,
            hardwareNote = "Commercial-friendly code license; verify third-party accent weights. Remote GPU recommended.",
            currentIntegrationStatus = Mission87Status.OWNER_SETUP_REQUIRED
        ),
        OpenSourceResearchModelSpec(
            capability = "Voice Cloning / Multilingual TTS (Alt)",
            modelName = "XTTS-v2 (Coqui)",
            licenseType = "Coqui Public Model License (Non-Commercial)",
            commercialUseAllowed = false,
            hardwareNote = "Requires commercial license waiver before monetized film/OTT distribution.",
            currentIntegrationStatus = Mission87Status.OWNER_SETUP_REQUIRED
        ),
        OpenSourceResearchModelSpec(
            capability = "3D Scene Reconstruction",
            modelName = "3D Gaussian Splatting (3DGS)",
            licenseType = "Inria Research License (Non-Commercial)",
            commercialUseAllowed = false,
            hardwareNote = "Requires desktop/cloud GPU; Open-source commercial alternatives (e.g., gsplat Apache-2.0) exist.",
            currentIntegrationStatus = Mission87Status.OWNER_SETUP_REQUIRED
        ),
        OpenSourceResearchModelSpec(
            capability = "Light-Field / Quilt Multiview Format",
            modelName = "OpenXR / Autostereoscopic Quilt (C×R)",
            licenseType = "Apache-2.0 / Open Standard",
            commercialUseAllowed = true,
            hardwareNote = "Software prototype runs on Android; TRUE naked-eye 3D requires compatible light-field display hardware.",
            currentIntegrationStatus = Mission87Status.IMPLEMENTED
        )
    )
}

data class MultiviewCameraOffset(
    val viewIndex: Int,
    val horizontalOffsetMm: Double,
    val parallaxAngleDeg: Double,
    val tileCol: Int,
    val tileRow: Int
)

data class ThreeDDisplayHardwareAssessment(
    val tier: ThreeDDisplayTier,
    val supportsTrueHolographic3d: Boolean,
    val supportsSoftwareDepthPrototype: Boolean,
    val honestExplanationHi: String,
    val honestExplanationEn: String
)

data class MultiviewFrustumPlan(
    val quiltColumns: Int,
    val quiltRows: Int,
    val totalViews: Int,
    val ipdMm: Double,
    val viewingDistanceMm: Double,
    val views: List<MultiviewCameraOffset>,
    val hardwareAssessment: ThreeDDisplayHardwareAssessment
)

object GlassesFree3dMathEngine {

    const val DEFAULT_IPD_MM = 63.0
    const val DEFAULT_VIEWING_DISTANCE_MM = 450.0

    fun assessDisplayHardware(
        hasCertifiedAutostereoscopicPanel: Boolean = false,
        hasExternalLightFieldDisplayAttached: Boolean = false
    ): ThreeDDisplayHardwareAssessment = when {
        hasExternalLightFieldDisplayAttached -> ThreeDDisplayHardwareAssessment(
            tier = ThreeDDisplayTier.VERIFIED_LIGHT_FIELD_HARDWARE,
            supportsTrueHolographic3d = true,
            supportsSoftwareDepthPrototype = true,
            honestExplanationHi = "संगत Light-Field डिस्प्ले जुड़ा है। वास्तविक हार्डवेयर परीक्षण के लिए Quilt आउटपुट तैयार है।",
            honestExplanationEn = "Compatible light-field display detected. Quilt multiview output ready for hardware verification."
        )
        hasCertifiedAutostereoscopicPanel -> ThreeDDisplayHardwareAssessment(
            tier = ThreeDDisplayTier.COMPATIBLE_GLASSES_FREE_DEVICE,
            supportsTrueHolographic3d = true,
            supportsSoftwareDepthPrototype = true,
            honestExplanationHi = "संगत Autostereoscopic पैनल रिपोर्ट किया गया है; अंतिम दृश्य गुणवत्ता परीक्षण लंबित है।",
            honestExplanationEn = "Compatible autostereoscopic panel reported; final visual verification required."
        )
        else -> ThreeDDisplayHardwareAssessment(
            tier = ThreeDDisplayTier.ORDINARY_2D_ANDROID_SCREEN,
            supportsTrueHolographic3d = false,
            supportsSoftwareDepthPrototype = true,
            honestExplanationHi = "सामान्य Android स्क्रीन अकेले असली बिना-चश्मे वाला Holographic / Volumetric 3D नहीं दिखा सकती। अभी केवल सॉफ्टवेयर Depth/Parallax प्रोटोटाइप उपलब्ध है।",
            honestExplanationEn = "An ordinary Android 2D screen CANNOT display true naked-eye holographic or volumetric 3D without compatible light-field/autostereoscopic hardware. Only software parallax prototype is active."
        )
    }

    fun computeMultiviewFrustum(
        quiltColumns: Int = 2,
        quiltRows: Int = 2,
        ipdMm: Double = DEFAULT_IPD_MM,
        viewingDistanceMm: Double = DEFAULT_VIEWING_DISTANCE_MM,
        hasCertifiedAutostereoscopicPanel: Boolean = false,
        hasExternalLightFieldDisplayAttached: Boolean = false
    ): MultiviewFrustumPlan {
        val cols = quiltColumns.coerceIn(2, 8)
        val rows = quiltRows.coerceIn(1, 8)
        val total = cols * rows
        val safeIpd = ipdMm.coerceIn(50.0, 75.0)
        val safeDist = viewingDistanceMm.coerceIn(200.0, 3_000.0)
        val maxSpanMm = safeIpd * (if (total > 2) 1.5 else 0.5)

        val views = (0 until total).map { idx ->
            val t = if (total == 1) 0.0 else (idx.toDouble() / (total - 1)) * 2.0 - 1.0
            val offsetMm = (t * maxSpanMm * 100.0).roundToInt() / 100.0
            val angleDeg = (Math.toDegrees(atan(offsetMm / safeDist)) * 100.0).roundToInt() / 100.0
            MultiviewCameraOffset(
                viewIndex = idx,
                horizontalOffsetMm = offsetMm,
                parallaxAngleDeg = angleDeg,
                tileCol = idx % cols,
                tileRow = idx / cols
            )
        }
        return MultiviewFrustumPlan(
            quiltColumns = cols,
            quiltRows = rows,
            totalViews = total,
            ipdMm = safeIpd,
            viewingDistanceMm = safeDist,
            views = views,
            hardwareAssessment = assessDisplayHardware(
                hasCertifiedAutostereoscopicPanel = hasCertifiedAutostereoscopicPanel,
                hasExternalLightFieldDisplayAttached = hasExternalLightFieldDisplayAttached
            )
        )
    }
}
