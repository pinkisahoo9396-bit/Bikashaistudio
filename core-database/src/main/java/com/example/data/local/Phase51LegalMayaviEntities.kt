package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Phase 51 (Section 1): Supreme AI Legal Intelligence Knowledge Base.
 * Covers all 11 legal & regulatory domains with all 8 mandatory structured answer fields.
 * STRICT RULE: Never impersonate a licensed advocate, court, or judge; never fabricate legal orders/approvals.
 */
@Entity(
    tableName = "phase51_legal_knowledge",
    indices = [Index(value = ["topicCode"], unique = true)]
)
data class Phase51LegalKnowledgeEntity(
    @PrimaryKey val legalId: String,
    val topicCode: String,
    val domainCategory: String, // INDIAN_LAWS, COPYRIGHT_IP, TRADEMARK, CONTRACT_LAW, DATA_PRIVACY, AI_CONTENT_REGS, GOOGLE_PLAY_POLICY, GOOGLE_API_CLOUD_TERMS, OTT_DISTRIBUTION_REGS, INTL_LICENSING, ADVERTISING_CONSUMER
    val assignedAgentName: String, // BIKASH AI LEGAL RESEARCHER, COPYRIGHT INTELLIGENCE, CONTRACT ANALYZER, COMPLIANCE OFFICER, RIGHTS MANAGEMENT ENGINE
    val lawOrPolicyTitle: String,
    val applicableJurisdiction: String,
    val officialSourceUrl: String,
    val simpleLanguageExplanation: String,
    val complianceRequirements: String,
    val potentialRisks: String,
    val recommendedActions: String,
    val professionalLegalReviewRequired: Boolean,
    val impersonatesLicensedLawyerOrCourt: Boolean = false, // MUST ALWAYS BE FALSE
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 51 (Sections 3 & 4): Supreme Deepfake & Character DNA Gallery.
 * Stores authorized, consent-verified character profiles with full Character DNA & revocation/deletion support.
 * STRICT RULE: Never use a real person's likeness without documented consent or legal authorization.
 */
@Entity(
    tableName = "phase51_character_dna",
    indices = [Index(value = ["characterCode"], unique = true)]
)
data class Phase51CharacterDnaEntity(
    @PrimaryKey val characterId: String,
    val characterCode: String,
    val displayName: String,
    val sourceType: String, // USER_UPLOAD, AUTHORIZED_ACTOR, LICENSED_ASSET, AI_GENERATED, FULL_BODY_CAMERA
    val facialStructureSpec: String,
    val hairSpec: String,
    val bodyProportionsSpec: String,
    val costumeSpec: String,
    val ageAppearanceSpec: String,
    val expressionsSpec: String,
    val voiceProfileSpec: String,
    val movementCharacteristicsSpec: String,
    val visualIdentitySummary: String,
    val referenceImagesCount: Int,
    val hasFullBodyReferences: Boolean,
    val isRealPersonLikeness: Boolean,
    val likenessConsentVerified: Boolean,
    val consentRecordRef: String,
    val rightsOwnershipRecord: String,
    val sensitiveAttributesInferred: Boolean = false, // MUST ALWAYS BE FALSE
    val revokedOrDeleted: Boolean = false,
    val honestStatus: String, // IMPLEMENTED_AND_TESTED, LOCAL_OR_SIMULATED, OWNER_APPROVAL_REQUIRED, LIVE_AND_VERIFIED
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 51 (Section 5): BIKASH SUPREME AI FULL-BODY CAMERA Capture Sessions.
 * Guided multi-angle full-body & face capture with pose/skeleton estimation & zero sensitive attribute inference.
 */
@Entity(tableName = "phase51_full_body_captures")
data class Phase51FullBodyCaptureEntity(
    @PrimaryKey val captureId: String,
    val linkedCharacterId: String?,
    val subjectLabel: String,
    val cameraSourceType: String, // ANDROID_DEVICE_CAMERA, EXTERNAL_CAMERA_USB_UVC, ZERO_PERMISSION_PHOTO_PICKER
    val frontViewCaptured: Boolean,
    val sideViewsCaptured: Boolean,
    val multiAngleCount: Int,
    val faceReferenceCaptured: Boolean,
    val poseSkeletonDetected: Boolean,
    val clothingReferenceCaptured: Boolean,
    val lightingAnalysisNote: String,
    val framingDistanceGuidance: String,
    val backgroundRemovedReady: Boolean,
    val sensitiveAttributesInferred: Boolean = false, // MUST ALWAYS BE FALSE
    val reusablePackageReady: Boolean,
    val consentConfirmed: Boolean,
    val capturedPhotoUri: String?,
    val honestStatus: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Phase 51 (Sections 2, 10, 13): Mayavi Supreme Cinematic Transformation Projects.
 * Preserves original source separately, tracks 19 transformation controls, 14-step Master Workflow,
 * mandatory AI/manipulated-media disclosure, and reversible project history.
 */
@Entity(
    tableName = "phase51_transformation_projects",
    indices = [Index(value = ["projectCode"], unique = true)]
)
data class Phase51TransformationProjectEntity(
    @PrimaryKey val projectId: String,
    val projectCode: String, // e.g., PILOT_30S_ORIGINAL, FEATURE_90M_MASTER
    val title: String,
    val durationSeconds: Int,
    val is30SecondPilotTest: Boolean,
    val originalSourceUri: String,
    val originalSourcePreservedSeparately: Boolean,
    val copyrightOwnershipVerified: Boolean,
    val editingAndDistributionPermitted: Boolean,
    val concealsUnauthorizedAlterations: Boolean = false, // MUST ALWAYS BE FALSE
    val enabledTransformsCsv: String,
    val selectedReplacementCharacterId: String?,
    val activeCostumePresetCode: String?,
    val activeEnvironmentPresetCode: String?,
    val current14StepIndex: Int, // 0..14
    val visualConsistencyQcScore: Int, // 0..100
    val audioSyncQcScore: Int, // 0..100
    val aiDisclosureLabelApplied: Boolean,
    val manipulatedMediaDisclosureText: String,
    val provenanceMetadataSummary: String,
    val reversibleHistoryVersion: Int,
    val lastSnapshotNote: String,
    val honestStatus: String, // IMPLEMENTED_AND_TESTED, LOCAL_OR_SIMULATED, GPU_MODEL_REQUIRED, OWNER_APPROVAL_REQUIRED, LIVE_AND_VERIFIED, FAILED
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 51 (Sections 3, 6, 7, 8): Scene-Level Character Tracking, Replacement & Multi-Character Insertion Timeline.
 */
@Entity(tableName = "phase51_scene_transforms")
data class Phase51SceneTransformEntity(
    @PrimaryKey val sceneTransformId: String,
    val projectId: String,
    val sceneNumber: Int,
    val sceneTitle: String,
    val timecodeRange: String,
    val detectedCharactersCsv: String,
    val trackedIdentityMapSummary: String,
    val replacedCharacterCode: String?,
    val insertedCharactersCsv: String,
    val cameraPerspectiveSpec: String,
    val lightingAndShadowMatchNote: String,
    val scaleAndPostureMatchNote: String,
    val costumeOverrideCode: String?,
    val environmentOverrideCode: String?,
    val lipSyncVerified: Boolean,
    val continuityScorePercent: Int,
    val previewGenerated: Boolean,
    val directorApproved: Boolean,
    val reversibleBackupNote: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 51 (Sections 7 & 8): BIKASH SUPREME AI COSTUME DESIGNER & ENVIRONMENT ENGINE Presets.
 */
@Entity(
    tableName = "phase51_costume_env_presets",
    indices = [Index(value = ["presetCode"], unique = true)]
)
data class Phase51CostumeEnvironmentPresetEntity(
    @PrimaryKey val presetId: String,
    val presetCode: String,
    val presetType: String, // COSTUME, ENVIRONMENT
    val categoryTag: String, // ORIGINAL_COSTUME, HISTORICAL_COSTUME, FUTURISTIC_COSTUME, LOCATION_ENV, WEATHER_ENV, DAY_TO_NIGHT, INDOOR_OUTDOOR, FUTURISTIC_CITY, HISTORICAL_ENV, FOREST_NATURE, 3D_INTEGRATION
    val displayName: String,
    val visualContinuitySpec: String,
    val lightingAndTextureNote: String,
    val scopeMode: String, // SCENE_WIDE, SELECTED_SHOTS
    val honestStatus: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 51 (Section 9): BIKASH SUPREME STORY AND SOUND TRANSFORMATION ENGINE.
 * Enforces mandatory music licensing and authorized voice consent records.
 */
@Entity(tableName = "phase51_story_sound_transforms")
data class Phase51StorySoundTransformEntity(
    @PrimaryKey val soundTransformId: String,
    val projectId: String,
    val transformType: String, // ORIGINAL_SOUNDTRACK, LICENSED_MUSIC, BGM_SCORE, DIALOGUE_REWRITE, AUTHORIZED_VOICE, MULTILINGUAL_DUB, LIP_SYNC, SFX, EMOTIONAL_MUSIC
    val title: String,
    val languageCode: String,
    val musicLicenseRecord: String,
    val musicLicenseVerified: Boolean,
    val voiceConsentRecord: String,
    val voiceConsentVerified: Boolean,
    val lipSyncAligned: Boolean,
    val emotionalToneTag: String,
    val honestStatus: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 51 (Section 11): BIKASH GOOGLE GLOBAL PARTNERSHIP AGENT.
 * Tracks official Google programs & the proposed 10% revenue-sharing commercial model.
 * STRICT RULE: Never represent the 10% proposal as an existing Google agreement; never claim unlimited free access.
 */
@Entity(
    tableName = "phase51_google_partnerships",
    indices = [Index(value = ["programCode"], unique = true)]
)
data class Phase51GooglePartnershipEntity(
    @PrimaryKey val partnershipId: String,
    val programCode: String,
    val programTitle: String,
    val officialSourceUrl: String,
    val creditOrBenefitCapNote: String, // e.g., "Up to $350,000 over 2 years (Eligibility & Google Approval Required; NOT Unlimited Free Access)"
    val eligibilitySummary: String,
    val includesProposed10PercentShare: Boolean,
    val representedAsExistingAgreement: Boolean = false, // MUST ALWAYS BE FALSE
    val claimsUnlimitedFreeAccess: Boolean = false, // MUST ALWAYS BE FALSE
    val proposalPrepared: Boolean,
    val proposalSummary: String,
    val applicationStatus: String, // RESEARCHED, ELIGIBILITY_TRACKED, PROPOSAL_PREPARED, OWNER_APPROVAL_REQUIRED, SUBMITTED_BY_OWNER
    val ownerApprovedContract: Boolean = false,
    val honestStatus: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 51 (Section 12): Google Play Store Compliance Knowledge Base & Safety Controls.
 */
@Entity(
    tableName = "phase51_play_compliance",
    indices = [Index(value = ["policyCode"], unique = true)]
)
data class Phase51PlayComplianceEntity(
    @PrimaryKey val complianceId: String,
    val policyCode: String,
    val policyTitle: String,
    val requirementSummary: String,
    val implementedControlSummary: String,
    val status: String, // IMPLEMENTED_AND_TESTED, CONFIGURATION_REQUIRED, OWNER_APPROVAL_REQUIRED
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 51 (Section 14): Real Modular AI Model & Infrastructure Providers (12 Pipeline Layers).
 * Never pretends a model/feature is live when only its adapter interface exists.
 */
@Entity(
    tableName = "phase51_ai_model_providers",
    indices = [Index(value = ["pipelineCode"], unique = true)]
)
data class Phase51AiModelProviderEntity(
    @PrimaryKey val providerId: String,
    val pipelineCode: String, // VIDEO_SEGMENTATION, OBJECT_DETECTION, FACE_TRACKING, POSE_ESTIMATION, IMAGE_GENERATION, VIDEO_GENERATION, INPAINTING, BACKGROUND_REMOVAL, VOICE_GENERATION, LIP_SYNC, VIDEO_COMPOSITING, RENDERING
    val displayName: String,
    val candidateModelsAndLicenses: String,
    val gpuRequirementNote: String,
    val backendConnected: Boolean,
    val honestStatus: String, // IMPLEMENTED_AND_TESTED, LOCAL_OR_SIMULATED, GPU_MODEL_REQUIRED, CONFIGURATION_REQUIRED, LIVE_AND_VERIFIED
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 51 (Sections 1, 11, 12, 15): Owner Approval Gates, Abuse Reports & Legal Escalations.
 */
@Entity(tableName = "phase51_approval_gates")
data class Phase51ApprovalGateEntity(
    @PrimaryKey val gateId: String,
    val category: String, // HIGH_RISK_LEGAL_REVIEW, GOOGLE_COMMERCIAL_PROPOSAL, RIGHTS_VERIFICATION, LIKENESS_CONSENT, ABUSE_OR_COPYRIGHT_REPORT, DATA_DELETION_REVOCATION
    val title: String,
    val hindiExplanation: String,
    val requestedBy: String,
    val status: String, // OWNER_APPROVAL_REQUIRED, APPROVED_BY_OWNER, REJECTED_BY_OWNER, RESOLVED
    val ownerNote: String?,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
)

/**
 * Phase 51 (Sections 12, 13, 15): Singleton Control State (Emergency Shutdown, Disclosures, Abuse/Deletion Counts).
 */
@Entity(tableName = "phase51_legal_mayavi_control")
data class Phase51LegalMayaviControlEntity(
    @PrimaryKey val configId: String = "legal_mayavi_51_primary",
    val companyName: String = "BIKASH AI STUDIO",
    val ownerName: String = "Bikash Kumar Naik",
    val ottPlatformName: String = "PaAbXstreem",
    val officialContactEmail: String = "partnership.bikashaistudio@gmail.com",
    val aiDisclosureEnforced: Boolean = true,
    val likenessConsentEnforced: Boolean = true,
    val copyrightRightsEnforced: Boolean = true,
    val emergencyShutdownActive: Boolean = false,
    val totalMasterTransformRuns: Int = 0,
    val totalAbuseReportsLogged: Int = 0,
    val totalDataDeletionsCompleted: Int = 0,
    val lastMasterTransformReport: String = "",
    val lastLegalComplianceSummary: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 51 (Section 15): Immutable AI Legal, Transformation & Ethical Safety Audit Log.
 */
@Entity(tableName = "phase51_audit_logs")
data class Phase51AuditLogEntity(
    @PrimaryKey val auditId: String,
    val actor: String,
    val category: String, // LEGAL_RESEARCH, RIGHTS_GUARD, CONSENT_GUARD, FULL_BODY_CAMERA, CHARACTER_REPLACE, SCENE_INSERT, COSTUME_ENV, STORY_SOUND, GOOGLE_PARTNERSHIP, PLAY_COMPLIANCE, ABUSE_SAFETY, DATA_DELETION, EMERGENCY_SHUTDOWN
    val summary: String,
    val severity: String, // INFO, WARNING, CRITICAL
    val createdAt: Long = System.currentTimeMillis()
)
