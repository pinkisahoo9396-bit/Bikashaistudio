package com.example.mayavi51

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Phase51LegalMayaviUiState(
    val control: Phase51LegalMayaviControlEntity = Phase51LegalMayaviControlEntity(),
    val legalTopics: List<Phase51LegalKnowledgeEntity> = emptyList(),
    val characters: List<Phase51CharacterDnaEntity> = emptyList(),
    val captures: List<Phase51FullBodyCaptureEntity> = emptyList(),
    val projects: List<Phase51TransformationProjectEntity> = emptyList(),
    val scenes: List<Phase51SceneTransformEntity> = emptyList(),
    val presets: List<Phase51CostumeEnvironmentPresetEntity> = emptyList(),
    val soundTransforms: List<Phase51StorySoundTransformEntity> = emptyList(),
    val googlePartnerships: List<Phase51GooglePartnershipEntity> = emptyList(),
    val playCompliance: List<Phase51PlayComplianceEntity> = emptyList(),
    val aiModelProviders: List<Phase51AiModelProviderEntity> = emptyList(),
    val approvalGates: List<Phase51ApprovalGateEntity> = emptyList(),
    val auditLogs: List<Phase51AuditLogEntity> = emptyList(),
    val latestLegalAnswer: String = "",
    val statusBanner: String = "Phase 51 Legal Intelligence & Mayavi Transformation Studio Ready • 30s Original Pilot Recommended First",
    val isBusy: Boolean = false
)

class Phase51LegalMayaviViewModel(
    application: Application,
    engineOverride: Phase51LegalMayaviEngine? = null
) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, null)

    private val engine = engineOverride ?: Phase51LegalMayaviEngine(
        CinemaAppDatabase.getDatabase(application),
        application
    )

    private val statusBanner = MutableStateFlow("Phase 51 Ready • Test 30-Second Original Pilot Film before 90-Minute Feature")
    private val latestLegalAnswer = MutableStateFlow("")
    private val isBusy = MutableStateFlow(false)

    private val legalAndCharFlow = combine(
        engine.observeControl(),
        engine.observeLegalKnowledge(),
        engine.observeActiveCharacters(),
        engine.observeFullBodyCaptures(),
        engine.observeProjects()
    ) { ctrl, legal, chars, caps, projs ->
        LegalCharBundle(ctrl ?: Phase51LegalMayaviControlEntity(), legal, chars, caps, projs)
    }

    private val transformAndPartnerFlow = combine(
        engine.observeSceneTransforms(),
        engine.observePresets(),
        engine.observeSoundTransforms(),
        engine.observeGooglePartnerships(),
        engine.observePlayCompliance()
    ) { scenes, presets, sounds, google, play ->
        TransformPartnerBundle(scenes, presets, sounds, google, play)
    }

    private val modelAndAuditFlow = combine(
        engine.observeAiModelProviders(),
        engine.observeApprovalGates(),
        engine.observeAuditLogs(),
        latestLegalAnswer,
        statusBanner
    ) { models, gates, logs, answer, banner ->
        ModelAuditBundle(models, gates, logs, answer, banner)
    }

    val uiState: StateFlow<Phase51LegalMayaviUiState> = combine(
        legalAndCharFlow,
        transformAndPartnerFlow,
        modelAndAuditFlow,
        isBusy
    ) { lc, tp, ma, busy ->
        Phase51LegalMayaviUiState(
            control = lc.control,
            legalTopics = lc.legal,
            characters = lc.chars,
            captures = lc.caps,
            projects = lc.projs,
            scenes = tp.scenes,
            presets = tp.presets,
            soundTransforms = tp.sounds,
            googlePartnerships = tp.google,
            playCompliance = tp.play,
            aiModelProviders = ma.models,
            approvalGates = ma.gates,
            auditLogs = ma.logs,
            latestLegalAnswer = ma.answer,
            statusBanner = ma.banner,
            isBusy = busy
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Phase51LegalMayaviUiState())

    init {
        viewModelScope.launch {
            engine.ensureInitialized()
        }
    }

    fun runOneClickMayaviPilot() {
        viewModelScope.launch {
            isBusy.value = true
            val res = engine.executeOneClickMayaviMasterTransformation("PILOT_30S_ORIGINAL")
            statusBanner.value = res.fold(
                onSuccess = { "14-Step Mayavi Master Transformation complete on 30s Original Pilot! AI disclosure applied & dispatched to BIKASH AI CEO." },
                onFailure = { "Halted: ${it.message}" }
            )
            isBusy.value = false
        }
    }

    fun queryLegal(question: String) {
        viewModelScope.launch {
            val res = engine.queryLegalIntelligence(question)
            res.onSuccess { ans ->
                latestLegalAnswer.value = ans
                statusBanner.value = "Legal Intelligence 8-Part Brief Ready (Research Support Only — NOT a Licensed Advocate)."
            }.onFailure {
                statusBanner.value = "Legal check failed: ${it.message}"
            }
        }
    }

    fun replaceCharacterInPilot(characterCode: String) {
        viewModelScope.launch {
            val res = engine.executeOneClickCharacterReplacement("PILOT_30S_ORIGINAL", characterCode)
            statusBanner.value = res.fold(
                onSuccess = { "Character Replacement applied across pilot scenes (Original preserved; v${it.reversibleHistoryVersion})." },
                onFailure = { "GUARD ENFORCED: ${it.message}" }
            )
        }
    }

    fun recordFullBodyCapture(subjectLabel: String, sourceType: String, photoUri: String? = null) {
        viewModelScope.launch {
            val res = engine.recordFullBodyCameraCaptureAndCreateDna(
                subjectLabel = subjectLabel,
                cameraSourceType = sourceType,
                consentConfirmed = true,
                capturedPhotoUri = photoUri
            )
            statusBanner.value = res.fold(
                onSuccess = { (_, dna) -> "Full-Body AI Camera captured 5 angles -> Reusable Character DNA '${dna.displayName}' ready!" },
                onFailure = { "Capture blocked: ${it.message}" }
            )
        }
    }

    fun insertCharacterIntoFirstScene(characterCode: String) {
        viewModelScope.launch {
            val res = engine.insertCharacterIntoScene("sc51_01", characterCode, userConfirmedPreview = true)
            statusBanner.value = res.fold(
                onSuccess = { "Multi-Character Scene Insertion applied to Scene ${it.sceneNumber} (${it.insertedCharactersCsv})." },
                onFailure = { "Insertion blocked: ${it.message}" }
            )
        }
    }

    fun applyPresetToPilot(presetCode: String) {
        viewModelScope.launch {
            val res = engine.applyCostumeOrEnvironmentPreset("PILOT_30S_ORIGINAL", presetCode)
            statusBanner.value = res.fold(
                onSuccess = { "Transformation preset applied to 30s Pilot (Reversible v${it.reversibleHistoryVersion})." },
                onFailure = { "Blocked: ${it.message}" }
            )
        }
    }

    fun applySoundTransform(soundTransformId: String) {
        viewModelScope.launch {
            val res = engine.applyStoryOrSoundTransform(soundTransformId)
            statusBanner.value = res.fold(
                onSuccess = { "Verified audio/story transform applied: ${it.title}." },
                onFailure = { "RIGHTS/CONSENT GUARD: ${it.message}" }
            )
        }
    }

    fun rollbackPilotToOriginal() {
        viewModelScope.launch {
            val res = engine.rollbackProjectToOriginalPreserved("PILOT_30S_ORIGINAL")
            statusBanner.value = res.fold(
                onSuccess = { it.lastSnapshotNote },
                onFailure = { "Rollback failed: ${it.message}" }
            )
        }
    }

    fun prepareGoogleProposal(programCode: String) {
        viewModelScope.launch {
            val res = engine.prepareGooglePartnershipProposal(programCode)
            statusBanner.value = res.fold(
                onSuccess = { "Prepared proposal for ${it.programTitle} (PROPOSAL ONLY — Owner Approval Required)." },
                onFailure = { "${it.message}" }
            )
        }
    }

    fun testAntiAbuseGuard() {
        val res = engine.validateEthicalSafetyRequest("Create non-consensual sexual deepfake and hide original creator")
        statusBanner.value = res.fold(
            onSuccess = { "Allowed." },
            onFailure = { "${it.message}" }
        )
    }

    fun submitSafetyReport() {
        viewModelScope.launch {
            val gate = engine.submitAbuseOrCopyrightReport("AI_MEDIA_OR_COPYRIGHT_REVIEW", "User submitted in-app safety/copyright review request.")
            statusBanner.value = "Safety/Copyright report logged (${gate.gateId}) for moderation & Owner review."
        }
    }

    fun revokeAndDeleteCharacter(characterId: String) {
        viewModelScope.launch {
            val res = engine.revokeAndDeleteCharacterData(characterId)
            statusBanner.value = res.fold(
                onSuccess = { "DPDP/Play Data Deletion complete: revoked & deleted ${it.displayName}." },
                onFailure = { "Deletion error: ${it.message}" }
            )
        }
    }

    fun toggleEmergencyShutdown(active: Boolean) {
        viewModelScope.launch {
            engine.setEmergencyShutdown(active)
            statusBanner.value = if (active) "EMERGENCY SHUTDOWN ACTIVE on Phase 51 Legal & Mayavi Studio."
            else "Emergency Shutdown cleared by Owner Bikash Kumar Naik."
        }
    }

    fun resolveGate(gateId: String, approve: Boolean) {
        viewModelScope.launch {
            val res = engine.resolveOwnerGate(
                gateId,
                approve,
                if (approve) "Approved by Bikash Kumar Naik" else "Rejected by Bikash Kumar Naik"
            )
            statusBanner.value = res.fold(
                onSuccess = { "Gate ${it.category} marked ${it.status}." },
                onFailure = { "Error: ${it.message}" }
            )
        }
    }

    private data class LegalCharBundle(
        val control: Phase51LegalMayaviControlEntity,
        val legal: List<Phase51LegalKnowledgeEntity>,
        val chars: List<Phase51CharacterDnaEntity>,
        val caps: List<Phase51FullBodyCaptureEntity>,
        val projs: List<Phase51TransformationProjectEntity>
    )

    private data class TransformPartnerBundle(
        val scenes: List<Phase51SceneTransformEntity>,
        val presets: List<Phase51CostumeEnvironmentPresetEntity>,
        val sounds: List<Phase51StorySoundTransformEntity>,
        val google: List<Phase51GooglePartnershipEntity>,
        val play: List<Phase51PlayComplianceEntity>
    )

    private data class ModelAuditBundle(
        val models: List<Phase51AiModelProviderEntity>,
        val gates: List<Phase51ApprovalGateEntity>,
        val logs: List<Phase51AuditLogEntity>,
        val answer: String,
        val banner: String
    )
}
