package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "phase38_ai_tech_profiles")
data class Phase38AiTechProfileEntity(
    @PrimaryKey val profileId: String,
    val organizationName: String,
    val technologyName: String,
    val category: String,
    val officialPublicDocUrl: String,
    val publicCapabilitiesSummary: String,
    val architectureDescription: String,
    val publicPerformanceClaim: String,
    val integrationRequirements: String,
    val evidenceReferenceNote: String,
    val researchStatus: String,
    val updatedAt: Long
)

@Entity(tableName = "phase38_capability_benchmarks")
data class Phase38CapabilityBenchmarkEntity(
    @PrimaryKey val domainId: String,
    val domainCode: String,
    val domainDisplayName: String,
    val publicReferenceLeaders: String,
    val publicLeaderStrengthSummary: String,
    val bikashCurrentCapability: String,
    val bikashReadinessScore: Int,
    val identifiedGapSummary: String,
    val cleanRoomOpportunity: String,
    val evidenceSourceUrl: String,
    val verificationProvenance: String,
    val updatedAt: Long
)

@Entity(tableName = "phase38_clean_room_projects")
data class Phase38CleanRoomProjectEntity(
    @PrimaryKey val projectId: String,
    val capabilityDomainCode: String,
    val title: String,
    val publicDocReferenceUrl: String,
    val functionalRequirements: String,
    val independentDesignSpec: String,
    val originalArchitectureSpec: String,
    val originalModulePlan: String,
    val automatedTestPlan: String,
    val benchmarkMetricLabel: String,
    val improvementRecommendations: String,
    val completedStepsCount: Int,
    val currentStepLabel: String,
    val respectsPatentsAndLicenses: Boolean,
    val copiesProprietaryCode: Boolean,
    val bypassesSubscriptionsOrKeys: Boolean,
    val dynamicCodeLoadingUsed: Boolean,
    val ceoTaskId: String?,
    val evolveProposalId: String?,
    val ownerApprovalId: String?,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "phase38_ethical_security_findings")
data class Phase38EthicalSecurityFindingEntity(
    @PrimaryKey val findingId: String,
    val auditCategory: String,
    val title: String,
    val targetScope: String,
    val severity: String,
    val status: String,
    val technicalDetail: String,
    val secureCodingRecommendation: String,
    val isAuthorizedEnvironmentOnly: Boolean,
    val blocksUnauthorizedAction: Boolean,
    val createdAt: Long
)

@Entity(tableName = "phase38_open_models")
data class Phase38OpenModelEntity(
    @PrimaryKey val modelId: String,
    val categoryCode: String,
    val modelName: String,
    val maintainerOrg: String,
    val officialRepoUrl: String,
    val licenseName: String,
    val commercialLicenseStatus: String,
    val minGpuVramGb: Int,
    val estimatedInferenceCostTier: String,
    val deploymentFeasibility: String,
    val cinemaUseCaseSummary: String,
    val licenseRestrictionNote: String,
    val updatedAt: Long
)

@Entity(tableName = "phase38_proprietary_labs")
data class Phase38ProprietaryLabEntity(
    @PrimaryKey val labId: String,
    val programCode: String,
    val programName: String,
    val researchStage: String,
    val datasetStrategyAndLicensing: String,
    val gpuClusterRequirement: String,
    val experimentsLoggedCount: Int,
    val latestBenchmarkNote: String,
    val isModelTrained: Boolean,
    val isModelDeployed: Boolean,
    val honestyStatusBanner: String,
    val updatedAt: Long
)

@Entity(tableName = "phase38_evolution_cycles")
data class Phase38EvolutionCycleEntity(
    @PrimaryKey val cycleId: String,
    val focusDomain: String,
    val discoveredTechnologySummary: String,
    val marketTrendAnalysis: String,
    val missingCapabilityIdentified: String,
    val proposedFeatureTitle: String,
    val developmentPlanSummary: String,
    val testVerificationResult: String,
    val measuredOutcomeNote: String,
    val linkedCeoTaskId: String?,
    val linkedApprovalId: String?,
    val requiresOwnerApprovalForProd: Boolean,
    val createdAt: Long
)
