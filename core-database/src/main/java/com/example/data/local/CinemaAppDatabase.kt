package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        EngineProjectStateEntity::class,
        MovieProjectEntity::class,
        StoryIntelligenceEntity::class,
        ScreenplaySceneEntity::class,
        CharacterDnaEntity::class,
        StoryboardShotEntity::class,
        GenerationJobEntity::class,
        GeneratedAssetEntity::class,
        ProviderConfigEntity::class,
        com.example.editor.EditorTimelineClip::class,
        ProductionPlanEntity::class,
        ProductionTaskEntity::class,
        SceneOperationStateEntity::class,
        SceneShotSelectionEntity::class,
        CreativeAssetApprovalEntity::class,
        ProductionReportEntity::class,
        SceneRevisionHistoryEntity::class,
        CinematicPromptTemplateEntity::class,
        ContinuityAlertResolutionEntity::class,
        CreativeSuggestionDecisionEntity::class,
        CreditLedgerEntity::class,
        StudioNotificationEntity::class,
        SecurityAuditLogEntity::class,
        AssetCatalogMetadataEntity::class,
        VisualStylePresetEntity::class,
        VisualAssetVersionEntity::class,
        VisualQualityControlEntity::class,
        SupremeCharacterProfileEntity::class,
        CharacterReferenceAssetEntity::class,
        CharacterSceneMemoryEntity::class,
        CharacterCostumeTimelineEntity::class,
        CharacterVoiceDnaEntity::class,
        CharacterSceneMappingEntity::class,
        CharacterVersionHistoryEntity::class,
        MovieAutomationWorkflowEntity::class,
        StoryVersionHistoryEntity::class,
        ScreenplayVersionSnapshotEntity::class,
        SceneProductionBreakdownEntity::class,
        SceneProductionJobMatrixEntity::class,
        AudioProductionCueEntity::class,
        MovieExportRecordEntity::class,
        DialogueLineItemEntity::class,
        DialogueLineVersionEntity::class,
        ActingDirectionEntity::class,
        VoiceConsentRecordEntity::class,
        LipSyncJobVersionEntity::class,
        SceneVoiceProductionJobEntity::class,
        AudioQcReportEntity::class,
        AudioCompositionAssetEntity::class,
        CharacterAudioIdentityEntity::class,
        AudioTimelineClipEntity::class,
        AudioTimelineVersionEntity::class,
        SceneAudioDirectorPlanEntity::class,
        AudioProviderStatusRecordEntity::class,
        AudioMixExportRecordEntity::class,
        VfxAssetEntity::class,
        Cgi3dAssetEntity::class,
        VfxCompositeLayerEntity::class,
        VfxTimelineItemEntity::class,
        VfxTimelineVersionEntity::class,
        SceneVfxRecommendationEntity::class,
        VfxRenderJobEntity::class,
        VfxQcReportEntity::class,
        VfxProviderStatusEntity::class,
        Phase19ClipMetadataEntity::class,
        FilmEditVersionEntity::class,
        SubtitleCueEntity::class,
        EditColorGradeEntity::class,
        DirectorEditSuggestionEntity::class,
        StoryContinuityReportEntity::class,
        OneClickAssemblyJobEntity::class,
        MasterRenderJobEntity::class,
        MovieProductionDataEntity::class,
        WorldBuildingEntity::class,
        VideoGenerationJobEntity::class,
        VideoAssetVaultEntity::class,
        CharacterClipMappingEntity::class,
        VideoBackendConfigEntity::class,
        CharacterVoiceProfileEntity::class,
        VoiceProfileVersionEntity::class,
        CharacterDialogueMappingEntity::class,
        SceneMusicPlanEntity::class,
        CharacterMusicalMotifEntity::class,
        SoundDesignCueEntity::class,
        LipSyncSessionEntity::class,
        Phase24AudioTimelineClipEntity::class,
        Phase24AudioJobEntity::class,
        Phase25ProductionJobEntity::class,
        Phase25StepStateEntity::class,
        Phase25SceneMatrixEntity::class,
        Phase25TaskHistoryEntity::class,
        Phase25CostApprovalEntity::class,
        Phase25DirectorSuggestionEntity::class,
        PartnerCompanyEntity::class,
        PartnershipProposalEntity::class,
        PartnershipAgreementEntity::class,
        PartnershipEmailMessageEntity::class,
        PartnershipFollowUpEntity::class,
        PartnershipAgentConfigEntity::class,
        PartnershipAuditLogEntity::class,
        MarketingPlatformAccountEntity::class,
        MarketingCampaignEntity::class,
        CustomerLeadEntity::class,
        MonetizationPlanEntity::class,
        VerifiedRevenueRecordEntity::class,
        MarketingOwnerPolicyEntity::class,
        MarketingAuditLogEntity::class,
        AiCompanyDepartmentEntity::class,
        AiCeoTaskEntity::class,
        AiOwnerApprovalEntity::class,
        AiAgentMessageEntity::class,
        AiSoftwareImprovementEntity::class,
        AiCeoCompanyConfigEntity::class,
        AiCeoAuditLogEntity::class,
        SocialOAuthIntegrationEntity::class,
        PaymentGatewayIntegrationEntity::class,
        DepartmentExecutionRunEntity::class,
        BikashVisionModelRecordEntity::class,
        MayaviCinemaAgentEntity::class,
        MayaviProductionSessionEntity::class,
        MayaviAgentStageRunEntity::class,
        MayaviVideoSoftwareModuleEntity::class,
        SelfEvolvingAuditReportEntity::class,
        SelfEvolvingFeatureProposalEntity::class,
        SelfEvolvingTechRadarEntity::class,
        SelfEvolvingOptimizationRepairEntity::class,
        Phase38AiTechProfileEntity::class,
        Phase38CapabilityBenchmarkEntity::class,
        Phase38CleanRoomProjectEntity::class,
        Phase38EthicalSecurityFindingEntity::class,
        Phase38OpenModelEntity::class,
        Phase38ProprietaryLabEntity::class,
        Phase38EvolutionCycleEntity::class,
        Phase39StudioDepartmentEntity::class,
        Phase39MovieProductionEntity::class,
        Phase39CharacterContinuityEntity::class,
        Phase39SceneQcReviewEntity::class,
        Phase39VideoPipelineStageEntity::class,
        Phase39OwnerAuthorityActionEntity::class,
        Phase40OttMovieEntity::class,
        Phase40OttSeriesEntity::class,
        Phase40OttSeasonEntity::class,
        Phase40OttEpisodeEntity::class,
        Phase40OttLanguageVersionEntity::class,
        Phase40OttReleaseCalendarEntity::class,
        Phase40OttSubscriptionEntity::class,
        Phase40OttWatchlistEntity::class,
        Phase40OttViewingHistoryEntity::class,
        Phase40OttStreamingAssetEntity::class,
        Phase40OttContentRightsEntity::class,
        Phase40OttModerationRecordEntity::class,
        Phase40OttAnalyticsEntity::class,
        Phase40OttGovernanceStateEntity::class,
        Phase40OttAuditLogEntity::class,
        Phase41EmpireSubCeoEntity::class,
        Phase41EmpireDailyCycleEntity::class,
        Phase41EmpireDailyStepEntity::class,
        Phase41EmpireInfraReadinessEntity::class,
        Phase41EmpireGovernanceEntity::class,
        Phase41EmpireOwnerGateEntity::class,
        Phase42SupremeCeoStateEntity::class,
        Phase42AutonomousWorkItemEntity::class,
        Phase42Level3ApprovalEntity::class,
        Phase42SelfMonitorCheckEntity::class,
        Phase42StableSnapshotEntity::class,
        Phase42CeoAuditLogEntity::class,
        Phase43SerialShowEntity::class,
        Phase43SerialContinuityEntity::class,
        Phase43SerialEpisodeEntity::class,
        Phase43DailyEpgSlotEntity::class,
        Phase43SerialLanguageVersionEntity::class,
        Phase43SerialNetworkControlEntity::class,
        Phase43SerialAuditLogEntity::class,
        Phase45GpuOpportunityEntity::class,
        Phase45ApplicationDraftEntity::class,
        Phase45GpuComputeJobEntity::class,
        Phase45ZeroCostControlEntity::class,
        Phase45AuditLogEntity::class,
        Phase47PaymentGatewayEntity::class,
        Phase47BankSettlementProfileEntity::class,
        Phase47FinancialLedgerEntity::class,
        Phase47FinanceApprovalGateEntity::class,
        Phase47FinanceControlEntity::class,
        Phase47FinanceAuditLogEntity::class,
        Phase48BrainDepartmentEntity::class,
        Phase48BikashTechEngineEntity::class,
        Phase48TechResearchIntelEntity::class,
        Phase48SoftwareUpgradeEntity::class,
        Phase48DailyOperationStepEntity::class,
        Phase48BrainActionRunEntity::class,
        Phase48BrainControlEntity::class,
        Phase48BrainAuditLogEntity::class,
        Phase49MoviePremierePlanEntity::class,
        Phase49TerritoryReleaseEntity::class,
        Phase49BigScreenInfraEntity::class,
        Phase49PremiereEventEntity::class,
        Phase49MarketingCampaignEntity::class,
        Phase49AudienceIntelEntity::class,
        Phase49DistributionPartnerEntity::class,
        Phase49PremiereApprovalGateEntity::class,
        Phase49PremiereControlEntity::class,
        Phase49PremiereAuditLogEntity::class,
        Phase50ResourceIntelEntity::class,
        Phase50StorageAdapterEntity::class,
        Phase50CdnAdapterEntity::class,
        Phase50TranscodingJobEntity::class,
        Phase50SmartTvBuildEntity::class,
        Phase50RightsPartnerEntity::class,
        Phase50TechModuleEntity::class,
        Phase50CostControlEntity::class,
        Phase50InfraApprovalGateEntity::class,
        Phase50InfraControlEntity::class,
        Phase50InfraAuditLogEntity::class,
        Phase51LegalKnowledgeEntity::class,
        Phase51CharacterDnaEntity::class,
        Phase51FullBodyCaptureEntity::class,
        Phase51TransformationProjectEntity::class,
        Phase51SceneTransformEntity::class,
        Phase51CostumeEnvironmentPresetEntity::class,
        Phase51StorySoundTransformEntity::class,
        Phase51GooglePartnershipEntity::class,
        Phase51PlayComplianceEntity::class,
        Phase51AiModelProviderEntity::class,
        Phase51ApprovalGateEntity::class,
        Phase51LegalMayaviControlEntity::class,
        Phase51AuditLogEntity::class,
        Phase52ProblemCaseEntity::class,
        Phase52FreeTechResourceEntity::class,
        Phase52BikashFreeEngineEntity::class,
        Phase52GlobalPartnershipEntity::class,
        Phase52GrantApplicationEntity::class,
        Phase52InfraLevelPlanEntity::class,
        Phase52SelfDevImprovementEntity::class,
        Phase52DepartmentCoordEntity::class,
        Phase52TaskHistoryEntity::class,
        Phase52ApprovalGateEntity::class,
        Phase52ZeroCostGeniusControlEntity::class,
        Phase52AuditLogEntity::class,
        MayaviSuperCrewDepartmentEntity::class,
        MayaviSuperCrewTaskEntity::class,
        MayaviSharedMemoryEntity::class,
        MayaviLegacyCinemaProjectEntity::class,
        MayaviGpuOrchestrationJobEntity::class,
        MayaviDigitalAgreementEntity::class,
        MayaviSupremeControlEntity::class,
        Tier31CompanyMemoryEntity::class,
        Tier31OrchestratedTaskEntity::class,
        Tier31DepartmentMessageEntity::class,
        Tier31KnowledgeGraphNodeEntity::class,
        Tier31KnowledgeGraphEdgeEntity::class,
        Tier31ErrorRecoveryEntity::class,
        MissUTooXDivisionControlEntity::class,
        MissUTooXContentItemEntity::class,
        MissUTooXComplianceRecordEntity::class,
        MissUTooXSubscriberAccountEntity::class,
        MissUTooXReleaseScheduleEntity::class,
        MissUTooXAnalyticsRevenueEntity::class,
        MissUTooXDepartmentAuditEntity::class,
        MissUTooXTakedownReportEntity::class,
        Ent17To30ProductionOrderEntity::class,
        Ent17To30PromoCampaignEntity::class,
        Ent17To30ReleaseCalendarEntity::class,
        Ent17To30RevenueIntelligenceEntity::class,
        Ent17To30ResourceAllocationEntity::class,
        Ent17To30Qc14AuditEntity::class,
        Ent17To30DepartmentDispatchEntity::class,
        M31SelfDevTaskEntity::class,
        M32ProblemSolvingRunEntity::class,
        M33ImprovementRecordEntity::class,
        M34TechDiscoveryEntity::class,
        M35ResourceSnapshotEntity::class,
        M36SoftwareEngAgentEntity::class,
        M41ContinuousCycleRunEntity::class,
        M51CinemaBrainLedgerEntity::class,
        M52MoviePipelineRunEntity::class,
        M54SongProductionEntity::class,
        M58LocalizationPackageEntity::class,
        M62Qc16ReportEntity::class,
        M64ReleaseAcceptanceEntity::class,
        P66ZeroBugAuditEntity::class,
        M68TreasuryMandateEntity::class,
        M68ProcurementOrderEntity::class,
        M68ExpansionProposalEntity::class,
        M68TreasuryAuditEntity::class
    ],
    version = 40,
    exportSchema = false
)
abstract class CinemaAppDatabase : RoomDatabase() {

    abstract fun engineProjectDao(): EngineProjectDao
    abstract fun movieProjectDao(): MovieProjectDao
    abstract fun storyIntelligenceDao(): StoryIntelligenceDao
    abstract fun screenplayDao(): ScreenplayDao
    abstract fun characterDnaDao(): CharacterDnaDao
    abstract fun storyboardDao(): StoryboardDao
    abstract fun generationJobDao(): GenerationJobDao
    abstract fun generatedAssetDao(): GeneratedAssetDao
    abstract fun providerConfigDao(): ProviderConfigDao
    abstract fun editorTimelineDao(): com.example.editor.EditorTimelineDao
    abstract fun phase10PlanDao(): Phase10PlanDao
    abstract fun productionTaskDao(): ProductionTaskDao
    abstract fun sceneOperationDao(): SceneOperationDao
    abstract fun sceneShotSelectionDao(): SceneShotSelectionDao
    abstract fun creativeApprovalDao(): CreativeApprovalDao
    abstract fun productionReportDao(): ProductionReportDao
    abstract fun sceneRevisionHistoryDao(): SceneRevisionHistoryDao
    abstract fun cinematicPromptStudioDao(): CinematicPromptStudioDao
    abstract fun continuityResolutionDao(): ContinuityResolutionDao
    abstract fun creativeDecisionDao(): CreativeDecisionDao
    abstract fun creditLedgerDao(): CreditLedgerDao
    abstract fun studioNotificationDao(): StudioNotificationDao
    abstract fun securityAuditLogDao(): SecurityAuditLogDao
    abstract fun assetCatalogDao(): AssetCatalogDao
    abstract fun visualStylePresetDao(): VisualStylePresetDao
    abstract fun visualAssetVersionDao(): VisualAssetVersionDao
    abstract fun visualQualityControlDao(): VisualQualityControlDao
    abstract fun supremeCharacterProfileDao(): SupremeCharacterProfileDao
    abstract fun characterReferenceAssetDao(): CharacterReferenceAssetDao
    abstract fun characterSceneMemoryDao(): CharacterSceneMemoryDao
    abstract fun characterCostumeTimelineDao(): CharacterCostumeTimelineDao
    abstract fun characterVoiceDnaDao(): CharacterVoiceDnaDao
    abstract fun characterSceneMappingDao(): CharacterSceneMappingDao
    abstract fun characterVersionHistoryDao(): CharacterVersionHistoryDao
    abstract fun movieAutomationWorkflowDao(): MovieAutomationWorkflowDao
    abstract fun storyVersionHistoryDao(): StoryVersionHistoryDao
    abstract fun screenplayVersionSnapshotDao(): ScreenplayVersionSnapshotDao
    abstract fun sceneProductionBreakdownDao(): SceneProductionBreakdownDao
    abstract fun sceneProductionJobMatrixDao(): SceneProductionJobMatrixDao
    abstract fun audioProductionCueDao(): AudioProductionCueDao
    abstract fun movieExportRecordDao(): MovieExportRecordDao
    abstract fun dialogueLineItemDao(): DialogueLineItemDao
    abstract fun dialogueLineVersionDao(): DialogueLineVersionDao
    abstract fun actingDirectionDao(): ActingDirectionDao
    abstract fun voiceConsentRecordDao(): VoiceConsentRecordDao
    abstract fun lipSyncJobVersionDao(): LipSyncJobVersionDao
    abstract fun sceneVoiceProductionJobDao(): SceneVoiceProductionJobDao
    abstract fun audioQcReportDao(): AudioQcReportDao
    abstract fun audioCompositionAssetDao(): AudioCompositionAssetDao
    abstract fun characterAudioIdentityDao(): CharacterAudioIdentityDao
    abstract fun audioTimelineClipDao(): AudioTimelineClipDao
    abstract fun audioTimelineVersionDao(): AudioTimelineVersionDao
    abstract fun sceneAudioDirectorPlanDao(): SceneAudioDirectorPlanDao
    abstract fun audioProviderStatusRecordDao(): AudioProviderStatusRecordDao
    abstract fun audioMixExportRecordDao(): AudioMixExportRecordDao
    abstract fun vfxAssetDao(): VfxAssetDao
    abstract fun cgi3dAssetDao(): Cgi3dAssetDao
    abstract fun vfxCompositeLayerDao(): VfxCompositeLayerDao
    abstract fun vfxTimelineItemDao(): VfxTimelineItemDao
    abstract fun vfxTimelineVersionDao(): VfxTimelineVersionDao
    abstract fun sceneVfxRecommendationDao(): SceneVfxRecommendationDao
    abstract fun vfxRenderJobDao(): VfxRenderJobDao
    abstract fun vfxQcReportDao(): VfxQcReportDao
    abstract fun vfxProviderStatusDao(): VfxProviderStatusDao
    abstract fun phase19ClipMetadataDao(): Phase19ClipMetadataDao
    abstract fun filmEditVersionDao(): FilmEditVersionDao
    abstract fun subtitleCueDao(): SubtitleCueDao
    abstract fun editColorGradeDao(): EditColorGradeDao
    abstract fun directorEditSuggestionDao(): DirectorEditSuggestionDao
    abstract fun storyContinuityReportDao(): StoryContinuityReportDao
    abstract fun oneClickAssemblyJobDao(): OneClickAssemblyJobDao
    abstract fun masterRenderJobDao(): MasterRenderJobDao
    abstract fun movieProductionDataDao(): MovieProductionDataDao
    abstract fun worldBuildingDao(): WorldBuildingDao
    abstract fun videoGenerationJobDao(): VideoGenerationJobDao
    abstract fun videoAssetVaultDao(): VideoAssetVaultDao
    abstract fun characterClipMappingDao(): CharacterClipMappingDao
    abstract fun videoBackendConfigDao(): VideoBackendConfigDao
    abstract fun phase24VoiceProfileDao(): Phase24VoiceProfileDao
    abstract fun phase24VoiceProfileVersionDao(): Phase24VoiceProfileVersionDao
    abstract fun phase24DialogueMappingDao(): Phase24DialogueMappingDao
    abstract fun phase24MusicPlanDao(): Phase24MusicPlanDao
    abstract fun phase24CharacterMotifDao(): Phase24CharacterMotifDao
    abstract fun phase24SoundDesignCueDao(): Phase24SoundDesignCueDao
    abstract fun phase24LipSyncSessionDao(): Phase24LipSyncSessionDao
    abstract fun phase24AudioTimelineClipDao(): Phase24AudioTimelineClipDao
    abstract fun phase24AudioJobDao(): Phase24AudioJobDao
    abstract fun phase25ProductionJobDao(): Phase25ProductionJobDao
    abstract fun phase25StepStateDao(): Phase25StepStateDao
    abstract fun phase25SceneMatrixDao(): Phase25SceneMatrixDao
    abstract fun phase25TaskHistoryDao(): Phase25TaskHistoryDao
    abstract fun phase25CostApprovalDao(): Phase25CostApprovalDao
    abstract fun phase25DirectorSuggestionDao(): Phase25DirectorSuggestionDao
    abstract fun partnerCompanyDao(): PartnerCompanyDao
    abstract fun partnershipProposalDao(): PartnershipProposalDao
    abstract fun partnershipAgreementDao(): PartnershipAgreementDao
    abstract fun partnershipEmailMessageDao(): PartnershipEmailMessageDao
    abstract fun partnershipFollowUpDao(): PartnershipFollowUpDao
    abstract fun partnershipAgentConfigDao(): PartnershipAgentConfigDao
    abstract fun partnershipAuditLogDao(): PartnershipAuditLogDao
    abstract fun marketingPlatformAccountDao(): MarketingPlatformAccountDao
    abstract fun marketingCampaignDao(): MarketingCampaignDao
    abstract fun customerLeadDao(): CustomerLeadDao
    abstract fun monetizationPlanDao(): MonetizationPlanDao
    abstract fun verifiedRevenueRecordDao(): VerifiedRevenueRecordDao
    abstract fun marketingOwnerPolicyDao(): MarketingOwnerPolicyDao
    abstract fun marketingAuditLogDao(): MarketingAuditLogDao
    abstract fun aiCompanyDepartmentDao(): AiCompanyDepartmentDao
    abstract fun aiCeoTaskDao(): AiCeoTaskDao
    abstract fun aiOwnerApprovalDao(): AiOwnerApprovalDao
    abstract fun aiAgentMessageDao(): AiAgentMessageDao
    abstract fun aiSoftwareImprovementDao(): AiSoftwareImprovementDao
    abstract fun aiCeoCompanyConfigDao(): AiCeoCompanyConfigDao
    abstract fun aiCeoAuditLogDao(): AiCeoAuditLogDao
    abstract fun socialOAuthIntegrationDao(): SocialOAuthIntegrationDao
    abstract fun paymentGatewayIntegrationDao(): PaymentGatewayIntegrationDao
    abstract fun departmentExecutionRunDao(): DepartmentExecutionRunDao
    abstract fun bikashVisionModelRecordDao(): BikashVisionModelRecordDao
    abstract fun mayaviCinemaAgentDao(): MayaviCinemaAgentDao
    abstract fun mayaviProductionSessionDao(): MayaviProductionSessionDao
    abstract fun mayaviAgentStageRunDao(): MayaviAgentStageRunDao
    abstract fun mayaviVideoSoftwareModuleDao(): MayaviVideoSoftwareModuleDao
    abstract fun selfEvolvingAuditReportDao(): SelfEvolvingAuditReportDao
    abstract fun selfEvolvingFeatureProposalDao(): SelfEvolvingFeatureProposalDao
    abstract fun selfEvolvingTechRadarDao(): SelfEvolvingTechRadarDao
    abstract fun selfEvolvingOptimizationRepairDao(): SelfEvolvingOptimizationRepairDao
    abstract fun phase38AiTechProfileDao(): Phase38AiTechProfileDao
    abstract fun phase38CapabilityBenchmarkDao(): Phase38CapabilityBenchmarkDao
    abstract fun phase38CleanRoomProjectDao(): Phase38CleanRoomProjectDao
    abstract fun phase38EthicalSecurityFindingDao(): Phase38EthicalSecurityFindingDao
    abstract fun phase38OpenModelDao(): Phase38OpenModelDao
    abstract fun phase38ProprietaryLabDao(): Phase38ProprietaryLabDao
    abstract fun phase38EvolutionCycleDao(): Phase38EvolutionCycleDao
    abstract fun phase39StudioDepartmentDao(): Phase39StudioDepartmentDao
    abstract fun phase39MovieProductionDao(): Phase39MovieProductionDao
    abstract fun phase39CharacterContinuityDao(): Phase39CharacterContinuityDao
    abstract fun phase39SceneQcReviewDao(): Phase39SceneQcReviewDao
    abstract fun phase39VideoPipelineStageDao(): Phase39VideoPipelineStageDao
    abstract fun phase39OwnerAuthorityActionDao(): Phase39OwnerAuthorityActionDao
    abstract fun phase40OttMovieDao(): Phase40OttMovieDao
    abstract fun phase40OttSeriesDao(): Phase40OttSeriesDao
    abstract fun phase40OttSeasonDao(): Phase40OttSeasonDao
    abstract fun phase40OttEpisodeDao(): Phase40OttEpisodeDao
    abstract fun phase40OttLanguageVersionDao(): Phase40OttLanguageVersionDao
    abstract fun phase40OttReleaseCalendarDao(): Phase40OttReleaseCalendarDao
    abstract fun phase40OttSubscriptionDao(): Phase40OttSubscriptionDao
    abstract fun phase40OttWatchlistDao(): Phase40OttWatchlistDao
    abstract fun phase40OttViewingHistoryDao(): Phase40OttViewingHistoryDao
    abstract fun phase40OttStreamingAssetDao(): Phase40OttStreamingAssetDao
    abstract fun phase40OttContentRightsDao(): Phase40OttContentRightsDao
    abstract fun phase40OttModerationDao(): Phase40OttModerationDao
    abstract fun phase40OttAnalyticsDao(): Phase40OttAnalyticsDao
    abstract fun phase40OttGovernanceDao(): Phase40OttGovernanceDao
    abstract fun phase40OttAuditLogDao(): Phase40OttAuditLogDao
    abstract fun phase41EmpireSubCeoDao(): Phase41EmpireSubCeoDao
    abstract fun phase41EmpireDailyCycleDao(): Phase41EmpireDailyCycleDao
    abstract fun phase41EmpireDailyStepDao(): Phase41EmpireDailyStepDao
    abstract fun phase41EmpireInfraReadinessDao(): Phase41EmpireInfraReadinessDao
    abstract fun phase41EmpireGovernanceDao(): Phase41EmpireGovernanceDao
    abstract fun phase41EmpireOwnerGateDao(): Phase41EmpireOwnerGateDao
    abstract fun phase42SupremeCeoStateDao(): Phase42SupremeCeoStateDao
    abstract fun phase42AutonomousWorkItemDao(): Phase42AutonomousWorkItemDao
    abstract fun phase42Level3ApprovalDao(): Phase42Level3ApprovalDao
    abstract fun phase42SelfMonitorCheckDao(): Phase42SelfMonitorCheckDao
    abstract fun phase42StableSnapshotDao(): Phase42StableSnapshotDao
    abstract fun phase42CeoAuditLogDao(): Phase42CeoAuditLogDao
    abstract fun phase43SerialShowDao(): Phase43SerialShowDao
    abstract fun phase43SerialContinuityDao(): Phase43SerialContinuityDao
    abstract fun phase43SerialEpisodeDao(): Phase43SerialEpisodeDao
    abstract fun phase43DailyEpgSlotDao(): Phase43DailyEpgSlotDao
    abstract fun phase43SerialLanguageVersionDao(): Phase43SerialLanguageVersionDao
    abstract fun phase43SerialNetworkControlDao(): Phase43SerialNetworkControlDao
    abstract fun phase43SerialAuditLogDao(): Phase43SerialAuditLogDao
    abstract fun phase45GpuOpportunityDao(): Phase45GpuOpportunityDao
    abstract fun phase45ApplicationDraftDao(): Phase45ApplicationDraftDao
    abstract fun phase45GpuComputeJobDao(): Phase45GpuComputeJobDao
    abstract fun phase45ZeroCostControlDao(): Phase45ZeroCostControlDao
    abstract fun phase45AuditLogDao(): Phase45AuditLogDao
    abstract fun phase47PaymentGatewayDao(): Phase47PaymentGatewayDao
    abstract fun phase47BankSettlementProfileDao(): Phase47BankSettlementProfileDao
    abstract fun phase47FinancialLedgerDao(): Phase47FinancialLedgerDao
    abstract fun phase47FinanceApprovalGateDao(): Phase47FinanceApprovalGateDao
    abstract fun phase47FinanceControlDao(): Phase47FinanceControlDao
    abstract fun phase47FinanceAuditLogDao(): Phase47FinanceAuditLogDao
    abstract fun phase48BrainDepartmentDao(): Phase48BrainDepartmentDao
    abstract fun phase48BikashTechEngineDao(): Phase48BikashTechEngineDao
    abstract fun phase48TechResearchIntelDao(): Phase48TechResearchIntelDao
    abstract fun phase48SoftwareUpgradeDao(): Phase48SoftwareUpgradeDao
    abstract fun phase48DailyOperationStepDao(): Phase48DailyOperationStepDao
    abstract fun phase48BrainActionRunDao(): Phase48BrainActionRunDao
    abstract fun phase48BrainControlDao(): Phase48BrainControlDao
    abstract fun phase48BrainAuditLogDao(): Phase48BrainAuditLogDao
    abstract fun phase49MoviePremierePlanDao(): Phase49MoviePremierePlanDao
    abstract fun phase49TerritoryReleaseDao(): Phase49TerritoryReleaseDao
    abstract fun phase49BigScreenInfraDao(): Phase49BigScreenInfraDao
    abstract fun phase49PremiereEventDao(): Phase49PremiereEventDao
    abstract fun phase49MarketingCampaignDao(): Phase49MarketingCampaignDao
    abstract fun phase49AudienceIntelDao(): Phase49AudienceIntelDao
    abstract fun phase49DistributionPartnerDao(): Phase49DistributionPartnerDao
    abstract fun phase49PremiereApprovalGateDao(): Phase49PremiereApprovalGateDao
    abstract fun phase49PremiereControlDao(): Phase49PremiereControlDao
    abstract fun phase49PremiereAuditLogDao(): Phase49PremiereAuditLogDao
    abstract fun phase50ResourceIntelDao(): Phase50ResourceIntelDao
    abstract fun phase50StorageAdapterDao(): Phase50StorageAdapterDao
    abstract fun phase50CdnAdapterDao(): Phase50CdnAdapterDao
    abstract fun phase50TranscodingJobDao(): Phase50TranscodingJobDao
    abstract fun phase50SmartTvBuildDao(): Phase50SmartTvBuildDao
    abstract fun phase50RightsPartnerDao(): Phase50RightsPartnerDao
    abstract fun phase50TechModuleDao(): Phase50TechModuleDao
    abstract fun phase50CostControlDao(): Phase50CostControlDao
    abstract fun phase50InfraApprovalGateDao(): Phase50InfraApprovalGateDao
    abstract fun phase50InfraControlDao(): Phase50InfraControlDao
    abstract fun phase50InfraAuditLogDao(): Phase50InfraAuditLogDao
    abstract fun phase51LegalKnowledgeDao(): Phase51LegalKnowledgeDao
    abstract fun phase51CharacterDnaDao(): Phase51CharacterDnaDao
    abstract fun phase51FullBodyCaptureDao(): Phase51FullBodyCaptureDao
    abstract fun phase51TransformationProjectDao(): Phase51TransformationProjectDao
    abstract fun phase51SceneTransformDao(): Phase51SceneTransformDao
    abstract fun phase51CostumeEnvironmentPresetDao(): Phase51CostumeEnvironmentPresetDao
    abstract fun phase51StorySoundTransformDao(): Phase51StorySoundTransformDao
    abstract fun phase51GooglePartnershipDao(): Phase51GooglePartnershipDao
    abstract fun phase51PlayComplianceDao(): Phase51PlayComplianceDao
    abstract fun phase51AiModelProviderDao(): Phase51AiModelProviderDao
    abstract fun phase51ApprovalGateDao(): Phase51ApprovalGateDao
    abstract fun phase51LegalMayaviControlDao(): Phase51LegalMayaviControlDao
    abstract fun phase51AuditLogDao(): Phase51AuditLogDao
    abstract fun phase52ProblemCaseDao(): Phase52ProblemCaseDao
    abstract fun phase52FreeTechResourceDao(): Phase52FreeTechResourceDao
    abstract fun phase52BikashFreeEngineDao(): Phase52BikashFreeEngineDao
    abstract fun phase52GlobalPartnershipDao(): Phase52GlobalPartnershipDao
    abstract fun phase52GrantApplicationDao(): Phase52GrantApplicationDao
    abstract fun phase52InfraLevelPlanDao(): Phase52InfraLevelPlanDao
    abstract fun phase52SelfDevImprovementDao(): Phase52SelfDevImprovementDao
    abstract fun phase52DepartmentCoordDao(): Phase52DepartmentCoordDao
    abstract fun phase52TaskHistoryDao(): Phase52TaskHistoryDao
    abstract fun phase52ApprovalGateDao(): Phase52ApprovalGateDao
    abstract fun phase52ZeroCostGeniusControlDao(): Phase52ZeroCostGeniusControlDao
    abstract fun phase52AuditLogDao(): Phase52AuditLogDao
    abstract fun mayaviSuperCrewDepartmentDao(): MayaviSuperCrewDepartmentDao
    abstract fun mayaviSuperCrewTaskDao(): MayaviSuperCrewTaskDao
    abstract fun mayaviSharedMemoryDao(): MayaviSharedMemoryDao
    abstract fun mayaviLegacyCinemaProjectDao(): MayaviLegacyCinemaProjectDao
    abstract fun mayaviGpuOrchestrationJobDao(): MayaviGpuOrchestrationJobDao
    abstract fun mayaviDigitalAgreementDao(): MayaviDigitalAgreementDao
    abstract fun mayaviSupremeControlDao(): MayaviSupremeControlDao
    abstract fun tier31CompanyMemoryDao(): Tier31CompanyMemoryDao
    abstract fun tier31OrchestratedTaskDao(): Tier31OrchestratedTaskDao
    abstract fun tier31DepartmentMessageDao(): Tier31DepartmentMessageDao
    abstract fun tier31KnowledgeGraphDao(): Tier31KnowledgeGraphDao
    abstract fun tier31ErrorRecoveryDao(): Tier31ErrorRecoveryDao
    abstract fun missUTooXDao(): MissUTooXDao
    abstract fun module17To30Dao(): Module17To30Dao
    abstract fun module31To42Dao(): Module31To42Dao
    abstract fun module51To67Dao(): Module51To67Dao
    abstract fun module68TreasuryDao(): Module68TreasuryDao

    companion object {
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase11_scene_revisions` (
                        `revisionId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `improvementGoal` TEXT NOT NULL,
                        `previousActionSnapshot` TEXT NOT NULL,
                        `previousEmotionalSnapshot` TEXT NOT NULL,
                        `previousPromptSnapshot` TEXT NOT NULL,
                        `proposedAction` TEXT NOT NULL,
                        `proposedEmotionalDirection` TEXT NOT NULL,
                        `proposedPrompt` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `aiSource` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`revisionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase11_prompt_studio` (
                        `promptId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER,
                        `promptCategory` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `capabilityNotes` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `promptBody` TEXT NOT NULL,
                        `isSaved` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`promptId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase11_continuity_resolutions` (
                        `projectId` TEXT NOT NULL,
                        `warningKey` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `dimension` TEXT NOT NULL,
                        `decision` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`projectId`, `warningKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase11_creative_decisions` (
                        `projectId` TEXT NOT NULL,
                        `decisionId` TEXT NOT NULL,
                        `domainCategory` TEXT NOT NULL,
                        `targetKey` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `isLocked` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`projectId`, `decisionId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase12_credit_ledger` (
                        `entryId` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `reservedDelta` INTEGER NOT NULL,
                        `balanceAfter` INTEGER NOT NULL,
                        `reservedAfter` INTEGER NOT NULL,
                        `description` TEXT NOT NULL,
                        `relatedJobId` TEXT,
                        `userConfirmed` INTEGER NOT NULL,
                        `backendBillingVerified` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`entryId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase12_notifications` (
                        `notificationId` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `triggerType` TEXT NOT NULL,
                        `severity` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `message` TEXT NOT NULL,
                        `isRead` INTEGER NOT NULL,
                        `dispatchedToSystem` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`notificationId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase12_security_audit_logs` (
                        `logId` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `actorRole` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `targetResource` TEXT NOT NULL,
                        `sanitizedDetail` TEXT NOT NULL,
                        `outcome` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`logId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase12_asset_catalog` (
                        `assetId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `assetCategory` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `fileUri` TEXT NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `versionHistorySummary` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`assetId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase13_visual_style_presets` (
                        `presetId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `lightingDirective` TEXT NOT NULL,
                        `colorPaletteDirective` TEXT NOT NULL,
                        `cameraLookDirective` TEXT NOT NULL,
                        `negativeDirectives` TEXT NOT NULL,
                        `isCustom` INTEGER NOT NULL,
                        `isDefault` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`presetId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase13_asset_versions` (
                        `versionId` TEXT NOT NULL,
                        `assetId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER,
                        `versionNumber` INTEGER NOT NULL,
                        `parentVersionId` TEXT,
                        `mediaType` TEXT NOT NULL,
                        `fileUri` TEXT NOT NULL,
                        `thumbnailUri` TEXT,
                        `originalAssetUri` TEXT NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `promptUsed` TEXT NOT NULL,
                        `nativeWidth` INTEGER NOT NULL,
                        `nativeHeight` INTEGER NOT NULL,
                        `outputWidth` INTEGER NOT NULL,
                        `outputHeight` INTEGER NOT NULL,
                        `nativeResolutionLabel` TEXT NOT NULL,
                        `outputResolutionLabel` TEXT NOT NULL,
                        `isNativeResolution` INTEGER NOT NULL,
                        `isUpscaled` INTEGER NOT NULL,
                        `upscaleMethod` TEXT,
                        `enhancementOperationsJson` TEXT NOT NULL,
                        `approvalStatus` TEXT NOT NULL,
                        `regenerationNotes` TEXT NOT NULL,
                        `isOriginalPreserved` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`versionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase13_visual_qc_reports` (
                        `qcId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `assetId` TEXT NOT NULL,
                        `sceneNumber` INTEGER,
                        `overallStatus` TEXT NOT NULL,
                        `actualWidth` INTEGER NOT NULL,
                        `actualHeight` INTEGER NOT NULL,
                        `aspectRatioActual` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `fileExists` INTEGER NOT NULL,
                        `isPlayableOrDecodable` INTEGER NOT NULL,
                        `checksJson` TEXT NOT NULL,
                        `realismSuggestionsJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`qcId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase14_character_profiles` (
                        `projectId` TEXT NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `characterName` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `biography` TEXT NOT NULL,
                        `ageAppearance` TEXT NOT NULL,
                        `faceDescription` TEXT NOT NULL,
                        `hairStyle` TEXT NOT NULL,
                        `hairColor` TEXT NOT NULL,
                        `eyeDescription` TEXT NOT NULL,
                        `skinAppearance` TEXT NOT NULL,
                        `bodyProportions` TEXT NOT NULL,
                        `clothing` TEXT NOT NULL,
                        `accessories` TEXT NOT NULL,
                        `distinctiveFeatures` TEXT NOT NULL,
                        `personality` TEXT NOT NULL,
                        `emotionalCharacteristics` TEXT NOT NULL,
                        `voiceDescription` TEXT NOT NULL,
                        `dialogueStyle` TEXT NOT NULL,
                        `relationshipsSummary` TEXT NOT NULL,
                        `isFaceLocked` INTEGER NOT NULL,
                        `isHairLocked` INTEGER NOT NULL,
                        `isClothingLocked` INTEGER NOT NULL,
                        `isAccessoriesLocked` INTEGER NOT NULL,
                        `isBodyLocked` INTEGER NOT NULL,
                        `isDistinctiveLocked` INTEGER NOT NULL,
                        `isVoiceLocked` INTEGER NOT NULL,
                        `profileVersion` INTEGER NOT NULL,
                        `approvalStatus` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`projectId`, `characterId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase14_character_references` (
                        `referenceId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `angleType` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `imageUri` TEXT NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `isLocked` INTEGER NOT NULL,
                        `providerNotes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`referenceId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase14_character_scene_memory` (
                        `memoryId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `location` TEXT NOT NULL,
                        `clothing` TEXT NOT NULL,
                        `physicalCondition` TEXT NOT NULL,
                        `emotionalState` TEXT NOT NULL,
                        `facialExpression` TEXT NOT NULL,
                        `bodyPosture` TEXT NOT NULL,
                        `props` TEXT NOT NULL,
                        `injuries` TEXT NOT NULL,
                        `dialogueContext` TEXT NOT NULL,
                        `previousSceneEvents` TEXT NOT NULL,
                        `currentSceneObjective` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`memoryId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase14_costume_timeline` (
                        `costumeId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `costumeName` TEXT NOT NULL,
                        `costumeDescription` TEXT NOT NULL,
                        `sceneStart` INTEGER NOT NULL,
                        `sceneEnd` INTEGER NOT NULL,
                        `isPlannedChange` INTEGER NOT NULL,
                        `changeJustification` TEXT NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`costumeId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase14_character_voice_dna` (
                        `projectId` TEXT NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `voiceId` TEXT NOT NULL,
                        `voiceDescription` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `accent` TEXT NOT NULL,
                        `pitch` REAL NOT NULL,
                        `speakingSpeed` REAL NOT NULL,
                        `emotionalDelivery` TEXT NOT NULL,
                        `approvedVoiceRefUri` TEXT,
                        `authorizedProviderId` TEXT NOT NULL,
                        `voiceCloningConsentGranted` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`projectId`, `characterId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase14_character_scene_mappings` (
                        `mappingId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `characterName` TEXT NOT NULL,
                        `requiredReferenceIdsJson` TEXT NOT NULL,
                        `costumeId` TEXT,
                        `emotionalState` TEXT NOT NULL,
                        `location` TEXT NOT NULL,
                        `props` TEXT NOT NULL,
                        `dialogueSummary` TEXT NOT NULL,
                        `voiceId` TEXT,
                        `continuityRequirements` TEXT NOT NULL,
                        `hasMissingReferences` INTEGER NOT NULL,
                        `userApprovedWithoutRefs` INTEGER NOT NULL,
                        `generatedPrompt` TEXT NOT NULL,
                        `targetProviderId` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`mappingId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase14_character_versions` (
                        `versionId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `changeType` TEXT NOT NULL,
                        `snapshotJson` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `approvalStatus` TEXT NOT NULL,
                        `createdByAction` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`versionId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase15_movie_workflows` (
                        `projectId` TEXT NOT NULL,
                        `movieTitle` TEXT NOT NULL,
                        `storyConcept` TEXT NOT NULL,
                        `genre` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `targetDurationMinutes` INTEGER NOT NULL,
                        `visualStyle` TEXT NOT NULL,
                        `selectedCharacterIdsJson` TEXT NOT NULL,
                        `referenceImageUrisJson` TEXT NOT NULL,
                        `preferredImageProviderId` TEXT NOT NULL,
                        `preferredVideoProviderId` TEXT NOT NULL,
                        `targetOutputQuality` TEXT NOT NULL,
                        `includeNarration` INTEGER NOT NULL,
                        `aspectRatio` TEXT NOT NULL,
                        `fps` INTEGER NOT NULL,
                        `advancedSettingsJson` TEXT NOT NULL,
                        `currentStage` TEXT NOT NULL,
                        `executionStatus` TEXT NOT NULL,
                        `paidGenerationApproved` INTEGER NOT NULL,
                        `estimatedCredits` INTEGER NOT NULL,
                        `totalScenesPlanned` INTEGER NOT NULL,
                        `completedScenesCount` INTEGER NOT NULL,
                        `statusMessage` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`projectId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase15_story_versions` (
                        `versionId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `logline` TEXT NOT NULL,
                        `completeSynopsis` TEXT NOT NULL,
                        `mainPlot` TEXT NOT NULL,
                        `subplotsJson` TEXT NOT NULL,
                        `characterArcsJson` TEXT NOT NULL,
                        `openingSequence` TEXT NOT NULL,
                        `turningPointsJson` TEXT NOT NULL,
                        `climax` TEXT NOT NULL,
                        `ending` TEXT NOT NULL,
                        `aiSource` TEXT NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `isLocked` INTEGER NOT NULL,
                        `editorNotes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`versionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase15_screenplay_versions` (
                        `versionId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `language` TEXT NOT NULL,
                        `sceneCount` INTEGER NOT NULL,
                        `totalEstimatedSeconds` INTEGER NOT NULL,
                        `scenesSnapshotJson` TEXT NOT NULL,
                        `aiSource` TEXT NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `changeNotes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`versionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase15_scene_breakdowns` (
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `sceneHeading` TEXT NOT NULL,
                        `sceneObjective` TEXT NOT NULL,
                        `characterListJson` TEXT NOT NULL,
                        `location` TEXT NOT NULL,
                        `actionSequence` TEXT NOT NULL,
                        `dialogueLinesJson` TEXT NOT NULL,
                        `shotListSummary` TEXT NOT NULL,
                        `requiredImagesCount` INTEGER NOT NULL,
                        `requiredVideoClipsCount` INTEGER NOT NULL,
                        `requiredVoiceAssetsCount` INTEGER NOT NULL,
                        `soundEffectsRequired` TEXT NOT NULL,
                        `musicRequirements` TEXT NOT NULL,
                        `continuityRequirements` TEXT NOT NULL,
                        `plannedDurationSeconds` INTEGER NOT NULL,
                        `assembledDurationSeconds` INTEGER NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`projectId`, `sceneNumber`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase15_scene_job_matrix` (
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `stepNumber` INTEGER NOT NULL,
                        `stepName` TEXT NOT NULL,
                        `engineName` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `payloadHash` TEXT NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `outputAssetId` TEXT,
                        `details` TEXT NOT NULL,
                        `errorMessage` TEXT,
                        `retryCount` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`projectId`, `sceneNumber`, `stepNumber`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase15_audio_cues` (
                        `cueId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER,
                        `cueType` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `speakerCharacterId` TEXT,
                        `speakerName` TEXT NOT NULL,
                        `textOrPrompt` TEXT NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `providerStatus` TEXT NOT NULL,
                        `audioFileUri` TEXT,
                        `volumeGain` REAL NOT NULL,
                        `startOffsetMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `isOptionalNarration` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`cueId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase15_movie_exports` (
                        `exportId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `outputFileName` TEXT NOT NULL,
                        `outputFilePath` TEXT,
                        `requestedResolution` TEXT NOT NULL,
                        `actualResolution` TEXT NOT NULL,
                        `fps` INTEGER NOT NULL,
                        `aspectRatio` TEXT NOT NULL,
                        `colorGradingPreset` TEXT NOT NULL,
                        `includeSubtitles` INTEGER NOT NULL,
                        `exportStatus` TEXT NOT NULL,
                        `progressPercent` INTEGER NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `verifiedRealMp4` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `qcStatus` TEXT NOT NULL,
                        `blockerOrFailureReason` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`exportId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase16_dialogue_lines` (
                        `lineId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `speakingOrder` INTEGER NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `characterName` TEXT NOT NULL,
                        `voiceProfileId` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `primaryText` TEXT NOT NULL,
                        `hindiText` TEXT NOT NULL,
                        `englishText` TEXT NOT NULL,
                        `odiaText` TEXT NOT NULL,
                        `deliveryStyle` TEXT NOT NULL,
                        `emotionalState` TEXT NOT NULL,
                        `emotionalIntensity` REAL NOT NULL,
                        `listeningCharacterName` TEXT NOT NULL,
                        `reactionShotNote` TEXT NOT NULL,
                        `startTimeMs` INTEGER NOT NULL,
                        `endTimeMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `audioCueId` TEXT,
                        `audioFileUri` TEXT,
                        `audioProviderId` TEXT NOT NULL,
                        `audioStatus` TEXT NOT NULL,
                        `pronunciationHints` TEXT NOT NULL,
                        `speakingSpeed` REAL NOT NULL,
                        `pitch` REAL NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `approvalStatus` TEXT NOT NULL,
                        `aiSource` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`lineId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase16_dialogue_versions` (
                        `versionId` TEXT NOT NULL,
                        `lineId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `characterName` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `textSnapshot` TEXT NOT NULL,
                        `startTimeMs` INTEGER NOT NULL,
                        `endTimeMs` INTEGER NOT NULL,
                        `audioFileUri` TEXT,
                        `changeReason` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`versionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase16_acting_directions` (
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `characterName` TEXT NOT NULL,
                        `emotionTag` TEXT NOT NULL,
                        `emotionalIntensity` REAL NOT NULL,
                        `facialExpression` TEXT NOT NULL,
                        `eyeMovement` TEXT NOT NULL,
                        `bodyLanguage` TEXT NOT NULL,
                        `posture` TEXT NOT NULL,
                        `handGestures` TEXT NOT NULL,
                        `walkingStyle` TEXT NOT NULL,
                        `reactionTiming` TEXT NOT NULL,
                        `dialogueDelivery` TEXT NOT NULL,
                        `sceneSpecificDirection` TEXT NOT NULL,
                        `emotionalVoiceStyle` TEXT NOT NULL,
                        `descriptiveProviderCue` TEXT NOT NULL,
                        `preservesCharacterIdentityNote` TEXT NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`projectId`, `sceneNumber`, `characterId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase16_voice_consents` (
                        `consentId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `voiceOwnerName` TEXT NOT NULL,
                        `consentStatement` TEXT NOT NULL,
                        `explicitPermissionGranted` INTEGER NOT NULL,
                        `authorizedSampleUri` TEXT NOT NULL,
                        `sampleSourceType` TEXT NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `policyComplianceNote` TEXT NOT NULL,
                        `isRevokedOrDeleted` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`consentId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase16_lipsync_jobs` (
                        `jobId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `lineId` TEXT,
                        `characterId` TEXT NOT NULL,
                        `inputVideoUri` TEXT NOT NULL,
                        `inputAudioUri` TEXT NOT NULL,
                        `characterRefUri` TEXT,
                        `language` TEXT NOT NULL,
                        `timingOffsetMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `jobStatus` TEXT NOT NULL,
                        `speechSegmentsJson` TEXT NOT NULL,
                        `facialPreservationNotes` TEXT NOT NULL,
                        `outputVideoUri` TEXT,
                        `versionNumber` INTEGER NOT NULL,
                        `parentVersionId` TEXT,
                        `errorOrHonestyReason` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`jobId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase16_scene_voice_jobs` (
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `currentStep` TEXT NOT NULL,
                        `completedStepsCount` INTEGER NOT NULL,
                        `totalStepsCount` INTEGER NOT NULL,
                        `overallStatus` TEXT NOT NULL,
                        `spokenLinesCount` INTEGER NOT NULL,
                        `synthesizedAudioCount` INTEGER NOT NULL,
                        `continuityWarningsCount` INTEGER NOT NULL,
                        `lipSyncStatus` TEXT NOT NULL,
                        `sceneApproved` INTEGER NOT NULL,
                        `statusDetail` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`projectId`, `sceneNumber`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase16_audio_qc_reports` (
                        `qcId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER,
                        `overallStatus` TEXT NOT NULL,
                        `checksJson` TEXT NOT NULL,
                        `warningsJson` TEXT NOT NULL,
                        `blockingReasonsJson` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`qcId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase17_audio_assets` (
                        `assetId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER,
                        `characterId` TEXT,
                        `category` TEXT NOT NULL,
                        `subCategory` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `promptOrDescription` TEXT NOT NULL,
                        `genre` TEXT NOT NULL,
                        `atmosphere` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `culturalInfluence` TEXT NOT NULL,
                        `instruments` TEXT NOT NULL,
                        `tempoBpm` INTEGER NOT NULL,
                        `intensityLevel` REAL NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `format` TEXT NOT NULL,
                        `filePath` TEXT,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `providerStatus` TEXT NOT NULL,
                        `licenseType` TEXT NOT NULL,
                        `licenseNotes` TEXT NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `parentVersionId` TEXT,
                        `isApproved` INTEGER NOT NULL,
                        `isOriginalPreserved` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`assetId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase17_character_audio_identities` (
                        `projectId` TEXT NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `characterName` TEXT NOT NULL,
                        `characterRole` TEXT NOT NULL,
                        `motifSignature` TEXT NOT NULL,
                        `scaleAndInstruments` TEXT NOT NULL,
                        `themeMusicAssetId` TEXT,
                        `entranceSoundAssetId` TEXT,
                        `transitionSoundAssetId` TEXT,
                        `defaultIntensity` REAL NOT NULL,
                        `linkedSceneNumbersJson` TEXT NOT NULL,
                        `linkedVoiceProfileId` TEXT,
                        `continuityAcrossScenes` INTEGER NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`projectId`, `characterId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase17_audio_timeline_clips` (
                        `clipId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER,
                        `trackType` TEXT NOT NULL,
                        `assetId` TEXT,
                        `title` TEXT NOT NULL,
                        `filePath` TEXT,
                        `language` TEXT NOT NULL,
                        `startOffsetMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `trimStartMs` INTEGER NOT NULL,
                        `trimEndMs` INTEGER NOT NULL,
                        `volume` REAL NOT NULL,
                        `pan` REAL NOT NULL,
                        `fadeInMs` INTEGER NOT NULL,
                        `fadeOutMs` INTEGER NOT NULL,
                        `isLooping` INTEGER NOT NULL,
                        `isMuted` INTEGER NOT NULL,
                        `isSolo` INTEGER NOT NULL,
                        `eqLowDb` REAL NOT NULL,
                        `eqMidDb` REAL NOT NULL,
                        `eqHighDb` REAL NOT NULL,
                        `compressionRatio` REAL NOT NULL,
                        `reverbMix` REAL NOT NULL,
                        `noiseReductionAmount` REAL NOT NULL,
                        `transitionStyle` TEXT NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `syncedVideoOffsetMs` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`clipId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase17_audio_timeline_versions` (
                        `versionId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER,
                        `versionNumber` INTEGER NOT NULL,
                        `snapshotLabel` TEXT NOT NULL,
                        `clipsSnapshotJson` TEXT NOT NULL,
                        `mixParametersJson` TEXT NOT NULL,
                        `mixedOutputAssetId` TEXT,
                        `mixedOutputPath` TEXT,
                        `measuredLoudnessLufs` REAL NOT NULL,
                        `measuredPeakAmplitude` REAL NOT NULL,
                        `clippingDetected` INTEGER NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`versionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase17_scene_audio_plans` (
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `emotionalAtmosphere` TEXT NOT NULL,
                        `characterActionsSummary` TEXT NOT NULL,
                        `environmentMatch` TEXT NOT NULL,
                        `dialogueSectionsCount` INTEGER NOT NULL,
                        `recommendedBgm` TEXT NOT NULL,
                        `recommendedSfxJson` TEXT NOT NULL,
                        `recommendedAmbience` TEXT NOT NULL,
                        `recommendedTransition` TEXT NOT NULL,
                        `placementPlanSummary` TEXT NOT NULL,
                        `completedStepsCount` INTEGER NOT NULL,
                        `totalStepsCount` INTEGER NOT NULL,
                        `approvalStatus` TEXT NOT NULL,
                        `videoSyncStatus` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`projectId`, `sceneNumber`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase17_audio_provider_statuses` (
                        `providerId` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `capabilitiesJson` TEXT NOT NULL,
                        `connectionStatus` TEXT NOT NULL,
                        `configStatus` TEXT NOT NULL,
                        `lastTestedAt` INTEGER,
                        `lastTestResult` TEXT NOT NULL,
                        `lastErrorMessage` TEXT,
                        `licensingRestrictionNote` TEXT NOT NULL,
                        `requiresPaidApproval` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`providerId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase17_audio_exports` (
                        `exportId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER,
                        `exportScope` TEXT NOT NULL,
                        `requestedFormat` TEXT NOT NULL,
                        `actualFormat` TEXT NOT NULL,
                        `outputFileName` TEXT NOT NULL,
                        `outputFilePath` TEXT,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `progressPercent` INTEGER NOT NULL,
                        `exportStatus` TEXT NOT NULL,
                        `qcStatus` TEXT NOT NULL,
                        `statusDetail` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`exportId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase18_vfx_assets` (
                        `assetId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER,
                        `libraryCategory` TEXT NOT NULL,
                        `presetCode` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `assetKind` TEXT NOT NULL,
                        `filePath` TEXT NOT NULL,
                        `previewThumbnailPath` TEXT NOT NULL,
                        `format` TEXT NOT NULL,
                        `width` INTEGER NOT NULL,
                        `height` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `isOriginalPreserved` INTEGER NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `licenseNotes` TEXT NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`assetId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase18_cgi_assets` (
                        `cgiId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `assetType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `supportedImportFormat` TEXT NOT NULL,
                        `previewRasterPath` TEXT NOT NULL,
                        `externalSourceUri` TEXT NOT NULL,
                        `lightingRigNote` TEXT NOT NULL,
                        `polyBudgetNote` TEXT NOT NULL,
                        `colorPaletteHex` TEXT NOT NULL,
                        `pipelineSupportStatus` TEXT NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`cgiId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase18_vfx_layers` (
                        `layerId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `layerName` TEXT NOT NULL,
                        `layerRole` TEXT NOT NULL,
                        `assetId` TEXT,
                        `sourcePath` TEXT NOT NULL,
                        `zOrder` INTEGER NOT NULL,
                        `opacity` REAL NOT NULL,
                        `offsetXNorm` REAL NOT NULL,
                        `offsetYNorm` REAL NOT NULL,
                        `scale` REAL NOT NULL,
                        `rotationDeg` REAL NOT NULL,
                        `blendMode` TEXT NOT NULL,
                        `maskShape` TEXT NOT NULL,
                        `maskFeather` REAL NOT NULL,
                        `chromaKeyEnabled` INTEGER NOT NULL,
                        `chromaKeyColorHex` TEXT NOT NULL,
                        `chromaKeyTolerance` REAL NOT NULL,
                        `exposureAdjust` REAL NOT NULL,
                        `contrastAdjust` REAL NOT NULL,
                        `saturationAdjust` REAL NOT NULL,
                        `tempAdjust` REAL NOT NULL,
                        `motionTrackingEnabled` INTEGER NOT NULL,
                        `rotoscopingEnabled` INTEGER NOT NULL,
                        `isVisible` INTEGER NOT NULL,
                        `isLocked` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`layerId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase18_vfx_timeline_items` (
                        `itemId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `layerIndex` INTEGER NOT NULL,
                        `effectCode` TEXT NOT NULL,
                        `effectTitle` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `assetId` TEXT,
                        `filePath` TEXT NOT NULL,
                        `startTimeMs` INTEGER NOT NULL,
                        `endTimeMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `keyframesJson` TEXT NOT NULL,
                        `effectDirection` TEXT NOT NULL,
                        `colorPaletteTag` TEXT NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `undoSnapshotJson` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`itemId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase18_vfx_versions` (
                        `versionId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `snapshotLabel` TEXT NOT NULL,
                        `timelineSnapshotJson` TEXT NOT NULL,
                        `isUndone` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`versionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase18_scene_vfx_recommendations` (
                        `recId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `recommendedEffectCode` TEXT NOT NULL,
                        `recommendedEffectName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `rationale` TEXT NOT NULL,
                        `continuityNotes` TEXT NOT NULL,
                        `effectDirection` TEXT NOT NULL,
                        `matchingPaletteHex` TEXT NOT NULL,
                        `suggestedStartMs` INTEGER NOT NULL,
                        `suggestedDurationMs` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `modifiedNotes` TEXT NOT NULL,
                        `connectedEnginesSummary` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`recId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase18_vfx_render_jobs` (
                        `jobId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `jobTitle` TEXT NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `targetResolution` TEXT NOT NULL,
                        `targetFps` INTEGER NOT NULL,
                        `executionMode` TEXT NOT NULL,
                        `progressPercent` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `outputFilePath` TEXT NOT NULL,
                        `outputFormat` TEXT NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `errorMessage` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`jobId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase18_vfx_qc_reports` (
                        `qcId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `overallStatus` TEXT NOT NULL,
                        `checksJson` TEXT NOT NULL,
                        `warningsJson` TEXT NOT NULL,
                        `recommendationsJson` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`qcId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase18_vfx_providers` (
                        `providerId` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `providerType` TEXT NOT NULL,
                        `capabilitiesJson` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `configDetail` TEXT NOT NULL,
                        `lastTestedAt` INTEGER,
                        `lastTestResult` TEXT NOT NULL,
                        `requiresBackendCredentials` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`providerId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase19_clip_metadata` (
                        `clipId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `shotNumber` INTEGER NOT NULL,
                        `characterNamesCsv` TEXT NOT NULL,
                        `assetType` TEXT NOT NULL,
                        `generationVersion` INTEGER NOT NULL,
                        `transitionType` TEXT NOT NULL,
                        `transitionDurationMs` INTEGER NOT NULL,
                        `fadeInMs` INTEGER NOT NULL,
                        `fadeOutMs` INTEGER NOT NULL,
                        `trimStartMs` INTEGER NOT NULL,
                        `trimEndMs` INTEGER NOT NULL,
                        `audioSyncOffsetMs` INTEGER NOT NULL,
                        `isUserApproved` INTEGER NOT NULL,
                        `isLocked` INTEGER NOT NULL,
                        `isMissingSource` INTEGER NOT NULL,
                        `sourceStatusDetail` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`clipId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase19_edit_versions` (
                        `versionId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `versionType` TEXT NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `label` TEXT NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `timelineSnapshotJson` TEXT NOT NULL,
                        `colorGradeSnapshotJson` TEXT NOT NULL,
                        `subtitlesSnapshotJson` TEXT NOT NULL,
                        `clipCount` INTEGER NOT NULL,
                        `totalDurationMs` INTEGER NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `isLocked` INTEGER NOT NULL,
                        `isUndone` INTEGER NOT NULL,
                        `parentVersionId` TEXT,
                        `notes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`versionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase19_subtitle_cues` (
                        `cueId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `speakerName` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `startTimeMs` INTEGER NOT NULL,
                        `endTimeMs` INTEGER NOT NULL,
                        `fontFamily` TEXT NOT NULL,
                        `fontSizeSp` INTEGER NOT NULL,
                        `position` TEXT NOT NULL,
                        `textColorHex` TEXT NOT NULL,
                        `bgColorHex` TEXT NOT NULL,
                        `bgOpacity` REAL NOT NULL,
                        `sourceType` TEXT NOT NULL,
                        `isBurnInEnabled` INTEGER NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`cueId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase19_color_grades` (
                        `gradeId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `presetCode` TEXT NOT NULL,
                        `exposure` REAL NOT NULL,
                        `contrast` REAL NOT NULL,
                        `highlights` REAL NOT NULL,
                        `shadows` REAL NOT NULL,
                        `saturation` REAL NOT NULL,
                        `temperature` REAL NOT NULL,
                        `tint` REAL NOT NULL,
                        `whiteBalanceKelvin` INTEGER NOT NULL,
                        `lutName` TEXT NOT NULL,
                        `lutUri` TEXT NOT NULL,
                        `lutEngineStatus` TEXT NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`gradeId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase19_director_suggestions` (
                        `suggestionId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `rationale` TEXT NOT NULL,
                        `recommendedValue` TEXT NOT NULL,
                        `targetClipId` TEXT,
                        `payloadJson` TEXT NOT NULL,
                        `aiSource` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `userNotes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`suggestionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase19_continuity_reports` (
                        `reportId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `overallStatus` TEXT NOT NULL,
                        `totalChecks` INTEGER NOT NULL,
                        `passedCount` INTEGER NOT NULL,
                        `warningCount` INTEGER NOT NULL,
                        `issueCount` INTEGER NOT NULL,
                        `checksJson` TEXT NOT NULL,
                        `suggestedFixesJson` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`reportId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase19_assembly_jobs` (
                        `jobId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `versionType` TEXT NOT NULL,
                        `colorPresetCode` TEXT NOT NULL,
                        `subtitleLanguage` TEXT NOT NULL,
                        `targetResolution` TEXT NOT NULL,
                        `targetFps` INTEGER NOT NULL,
                        `currentStepNumber` INTEGER NOT NULL,
                        `totalSteps` INTEGER NOT NULL,
                        `currentStepLabel` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `stepsStatusJson` TEXT NOT NULL,
                        `dependencySummary` TEXT NOT NULL,
                        `previewReady` INTEGER NOT NULL,
                        `userApprovedFinalRender` INTEGER NOT NULL,
                        `outputExportJobId` TEXT,
                        `outputMp4Path` TEXT,
                        `errorMessage` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`jobId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase19_render_jobs` (
                        `jobId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `versionId` TEXT,
                        `movieTitle` TEXT NOT NULL,
                        `codecName` TEXT NOT NULL,
                        `containerFormat` TEXT NOT NULL,
                        `requestedResolution` TEXT NOT NULL,
                        `actualResolution` TEXT NOT NULL,
                        `sourceMaxResolution` TEXT NOT NULL,
                        `fps` INTEGER NOT NULL,
                        `bitrateBps` INTEGER NOT NULL,
                        `audioQuality` TEXT NOT NULL,
                        `includeSubtitles` INTEGER NOT NULL,
                        `subtitleLanguage` TEXT NOT NULL,
                        `burnInSubtitles` INTEGER NOT NULL,
                        `exportSrtSidecar` INTEGER NOT NULL,
                        `destinationType` TEXT NOT NULL,
                        `outputFileName` TEXT NOT NULL,
                        `outputFilePath` TEXT NOT NULL,
                        `sharedMediaUri` TEXT NOT NULL,
                        `srtFilePath` TEXT NOT NULL,
                        `mixedAudioPath` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `estimatedSizeBytes` INTEGER NOT NULL,
                        `actualFileSizeBytes` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `progressPercent` INTEGER NOT NULL,
                        `stageMessage` TEXT NOT NULL,
                        `recoveryActionHint` TEXT NOT NULL,
                        `billingAuditNote` TEXT NOT NULL,
                        `verifiedRealMp4` INTEGER NOT NULL,
                        `errorMessage` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`jobId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `movie_production_data` (
                        `projectId` TEXT NOT NULL,
                        `projectTitle` TEXT NOT NULL,
                        `scriptTitle` TEXT NOT NULL,
                        `scriptContent` TEXT NOT NULL,
                        `scriptBreakdownJson` TEXT NOT NULL,
                        `scriptWordCount` INTEGER NOT NULL,
                        `sensorMotionConfigJson` TEXT NOT NULL,
                        `sensorMotionDirective` TEXT NOT NULL,
                        `sensorMotionMode` TEXT NOT NULL,
                        `activeColorGradePresetName` TEXT NOT NULL,
                        `activeColorGradeGenre` TEXT NOT NULL,
                        `activeColorGradeJson` TEXT NOT NULL,
                        `savedColorGradePresetsJson` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`projectId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `project_world_building` (
                        `projectId` TEXT NOT NULL,
                        `worldName` TEXT NOT NULL,
                        `worldOverview` TEXT NOT NULL,
                        `locationAndEnvironmentDescriptions` TEXT NOT NULL,
                        `geographyAndClimate` TEXT NOT NULL,
                        `historicalBackground` TEXT NOT NULL,
                        `culturalDetails` TEXT NOT NULL,
                        `architectureAndSetDesign` TEXT NOT NULL,
                        `lightingAndAtmosphere` TEXT NOT NULL,
                        `importantLocationsJson` TEXT NOT NULL,
                        `culturalAndWorldRulesJson` TEXT NOT NULL,
                        `characterWorldRelationshipsJson` TEXT NOT NULL,
                        `signaturePropsAndTexturesJson` TEXT NOT NULL,
                        `visualConsistencyInstructions` TEXT NOT NULL,
                        `sceneSpecificWorldDetailsJson` TEXT NOT NULL,
                        `cameraAndColorNotes` TEXT NOT NULL,
                        `sourcePrompt` TEXT NOT NULL,
                        `atmosphere` TEXT NOT NULL,
                        `genre` TEXT NOT NULL,
                        `modelId` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`projectId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase23_video_jobs` (
                        `jobId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneId` TEXT,
                        `sceneNumber` INTEGER,
                        `providerId` TEXT NOT NULL,
                        `modelId` TEXT NOT NULL,
                        `generationKind` TEXT NOT NULL,
                        `providerJobId` TEXT,
                        `idempotencyKey` TEXT NOT NULL,
                        `promptVersion` INTEGER NOT NULL,
                        `sceneDescription` TEXT NOT NULL,
                        `detailedPrompt` TEXT NOT NULL,
                        `compiledPrompt` TEXT NOT NULL,
                        `visualStyle` TEXT NOT NULL,
                        `aspectRatio` TEXT NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `resolution` TEXT NOT NULL,
                        `frameRate` INTEGER,
                        `negativePrompt` TEXT,
                        `lighting` TEXT NOT NULL,
                        `motionIntensity` TEXT NOT NULL,
                        `cameraControlsJson` TEXT NOT NULL,
                        `startingImageUri` TEXT,
                        `sceneImageUri` TEXT,
                        `motionPrompt` TEXT NOT NULL,
                        `subjectMovement` TEXT NOT NULL,
                        `environmentalMovement` TEXT NOT NULL,
                        `characterIdsJson` TEXT NOT NULL,
                        `characterReferencesJson` TEXT NOT NULL,
                        `userApprovedPaidGeneration` INTEGER NOT NULL,
                        `estimatedCostUsd` REAL,
                        `status` TEXT NOT NULL,
                        `queuePosition` INTEGER,
                        `progressPercent` INTEGER,
                        `retryCount` INTEGER NOT NULL,
                        `outputVideoAssetId` TEXT,
                        `remoteVideoUrl` TEXT,
                        `statusMessage` TEXT NOT NULL,
                        `errorMessage` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`jobId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase23_video_assets` (
                        `assetId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneId` TEXT,
                        `sceneNumber` INTEGER,
                        `jobId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `filePath` TEXT NOT NULL,
                        `thumbnailPath` TEXT,
                        `remoteSourceUrl` TEXT,
                        `providerId` TEXT NOT NULL,
                        `modelId` TEXT NOT NULL,
                        `generationKind` TEXT NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `resolution` TEXT NOT NULL,
                        `aspectRatio` TEXT NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `promptVersion` INTEGER NOT NULL,
                        `compiledPrompt` TEXT NOT NULL,
                        `characterIdsJson` TEXT NOT NULL,
                        `characterReferenceMappingJson` TEXT NOT NULL,
                        `approvalStatus` TEXT NOT NULL,
                        `isAddedToTimeline` INTEGER NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `parentAssetId` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`assetId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase23_character_clip_mappings` (
                        `mappingId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneId` TEXT,
                        `sceneNumber` INTEGER,
                        `jobId` TEXT NOT NULL,
                        `videoAssetId` TEXT,
                        `characterId` TEXT NOT NULL,
                        `characterName` TEXT NOT NULL,
                        `approvedReferenceImageUri` TEXT,
                        `appearanceSnapshot` TEXT NOT NULL,
                        `costumeSnapshot` TEXT NOT NULL,
                        `sceneAppearanceSnapshot` TEXT NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `modelId` TEXT NOT NULL,
                        `passedAsImageReference` INTEGER NOT NULL,
                        `consistencyDisclosure` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`mappingId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase23_backend_config` (
                        `configId` TEXT NOT NULL,
                        `backendBaseUrl` TEXT NOT NULL,
                        `requireFirebaseAuth` INTEGER NOT NULL,
                        `requireAppCheck` INTEGER NOT NULL,
                        `rateLimitPerMinute` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`configId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase24_voice_profiles` (
                        `profileId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `characterName` TEXT NOT NULL,
                        `archetype` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `defaultEmotion` TEXT NOT NULL,
                        `pitch` REAL NOT NULL,
                        `speakingSpeed` REAL NOT NULL,
                        `timbreDescription` TEXT NOT NULL,
                        `preferredProviderId` TEXT NOT NULL,
                        `providerVoiceId` TEXT NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `currentVersion` INTEGER NOT NULL,
                        `voiceCloningConsentGranted` INTEGER NOT NULL,
                        `voiceCloningOwnerName` TEXT NOT NULL,
                        `voiceCloningConsentStatement` TEXT NOT NULL,
                        `voiceCloningAuthorizedProviderId` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`profileId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase24_voice_profile_versions` (
                        `versionId` TEXT NOT NULL,
                        `profileId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `archetype` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `defaultEmotion` TEXT NOT NULL,
                        `pitch` REAL NOT NULL,
                        `speakingSpeed` REAL NOT NULL,
                        `timbreDescription` TEXT NOT NULL,
                        `preferredProviderId` TEXT NOT NULL,
                        `isApprovedSnapshot` INTEGER NOT NULL,
                        `changeNote` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`versionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase24_dialogue_mappings` (
                        `mappingId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `speakingOrder` INTEGER NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `characterName` TEXT NOT NULL,
                        `voiceProfileId` TEXT NOT NULL,
                        `voiceProfileVersion` INTEGER NOT NULL,
                        `language` TEXT NOT NULL,
                        `emotion` TEXT NOT NULL,
                        `dialogueText` TEXT NOT NULL,
                        `deliveryNotes` TEXT NOT NULL,
                        `startOffsetMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `audioFilePath` TEXT,
                        `audioProviderId` TEXT,
                        `audioStatus` TEXT NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`mappingId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase24_music_plans` (
                        `planId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `intensity` REAL NOT NULL,
                        `tempoBpm` INTEGER NOT NULL,
                        `moodPrompt` TEXT NOT NULL,
                        `instrumentationNotes` TEXT NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `audioFilePath` TEXT,
                        `licenseAttribution` TEXT NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`planId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase24_character_motifs` (
                        `motifId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `characterName` TEXT NOT NULL,
                        `themeTitle` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `leadInstrument` TEXT NOT NULL,
                        `keySignature` TEXT NOT NULL,
                        `recurringScenesCsv` TEXT NOT NULL,
                        `motifNotes` TEXT NOT NULL,
                        `referenceAudioPath` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`motifId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase24_sound_cues` (
                        `cueId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `isAmbience` INTEGER NOT NULL,
                        `placementStartMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `volume` REAL NOT NULL,
                        `isMuted` INTEGER NOT NULL,
                        `importedAudioPath` TEXT,
                        `licenseAttribution` TEXT NOT NULL,
                        `verifiedAudioFormat` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`cueId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase24_lipsync_sessions` (
                        `sessionId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `characterName` TEXT NOT NULL,
                        `dialogueMappingId` TEXT,
                        `voiceAudioPath` TEXT,
                        `sceneVideoPath` TEXT,
                        `linkedVideoAssetId` TEXT,
                        `dialogueStartMs` INTEGER NOT NULL,
                        `dialogueDurationMs` INTEGER NOT NULL,
                        `avOffsetMs` INTEGER NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `providerJobId` TEXT,
                        `status` TEXT NOT NULL,
                        `outputVideoPath` TEXT,
                        `statusDetail` TEXT NOT NULL,
                        `userApprovedPaid` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`sessionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase24_audio_timeline_clips` (
                        `clipId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `trackType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `sourceAudioPath` TEXT,
                        `linkedEntityId` TEXT,
                        `linkedVideoAssetId` TEXT,
                        `startOffsetMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `trimStartMs` INTEGER NOT NULL,
                        `trimEndMs` INTEGER NOT NULL,
                        `volume` REAL NOT NULL,
                        `isMuted` INTEGER NOT NULL,
                        `videoSyncOffsetMs` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`clipId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase24_audio_jobs` (
                        `jobId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `jobType` TEXT NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `targetEntityId` TEXT NOT NULL,
                        `providerJobId` TEXT,
                        `userApprovedPaid` INTEGER NOT NULL,
                        `estimatedCostUsd` REAL,
                        `status` TEXT NOT NULL,
                        `outputFilePath` TEXT,
                        `statusMessage` TEXT NOT NULL,
                        `errorMessage` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`jobId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase25_production_jobs` (
                        `jobId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `idempotencyKey` TEXT NOT NULL,
                        `movieTitle` TEXT NOT NULL,
                        `genre` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `targetDurationMinutes` INTEGER NOT NULL,
                        `storyConcept` TEXT NOT NULL,
                        `visualStyle` TEXT NOT NULL,
                        `cinematicQuality` TEXT NOT NULL,
                        `aspectRatio` TEXT NOT NULL,
                        `targetFps` INTEGER NOT NULL,
                        `heroProfileJson` TEXT NOT NULL,
                        `heroineProfileJson` TEXT NOT NULL,
                        `villainProfileJson` TEXT NOT NULL,
                        `characterRefUrisJson` TEXT NOT NULL,
                        `overallStatus` TEXT NOT NULL,
                        `isPaused` INTEGER NOT NULL,
                        `isCancelled` INTEGER NOT NULL,
                        `currentStepNumber` INTEGER NOT NULL,
                        `approvedBudgetUsd` REAL,
                        `verifiedEstimatedCostUsd` REAL,
                        `actualRecordedCostUsd` REAL,
                        `paidServicesApproved` INTEGER NOT NULL,
                        `activeWorkRequestId` TEXT,
                        `lastError` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`jobId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase25_step_states` (
                        `stepRecordId` TEXT NOT NULL,
                        `jobId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `stepNumber` INTEGER NOT NULL,
                        `stepKey` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `engineNumber` INTEGER NOT NULL,
                        `dependenciesCsv` TEXT NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `capabilityDomain` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `progressPercent` INTEGER NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `maxRetries` INTEGER NOT NULL,
                        `isRetryable` INTEGER NOT NULL,
                        `requiresApproval` INTEGER NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `approvalAssetCategory` TEXT,
                        `outputSummary` TEXT NOT NULL,
                        `outputAssetIdsJson` TEXT NOT NULL,
                        `errorMessage` TEXT,
                        `startedAt` INTEGER,
                        `completedAt` INTEGER,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`stepRecordId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase25_scene_matrix` (
                        `sceneMatrixId` TEXT NOT NULL,
                        `jobId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `sceneTitle` TEXT NOT NULL,
                        `sceneDescription` TEXT NOT NULL,
                        `characterListCsv` TEXT NOT NULL,
                        `dialogueSummary` TEXT NOT NULL,
                        `cameraDirection` TEXT NOT NULL,
                        `imageStatus` TEXT NOT NULL,
                        `videoStatus` TEXT NOT NULL,
                        `voiceStatus` TEXT NOT NULL,
                        `musicStatus` TEXT NOT NULL,
                        `vfxStatus` TEXT NOT NULL,
                        `finalSceneStatus` TEXT NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `linkedVideoAssetId` TEXT,
                        `linkedAudioClipIdsCsv` TEXT NOT NULL,
                        `lastError` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`sceneMatrixId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase25_task_history` (
                        `eventId` TEXT NOT NULL,
                        `jobId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `stepNumber` INTEGER,
                        `sceneNumber` INTEGER,
                        `eventType` TEXT NOT NULL,
                        `previousStatus` TEXT,
                        `newStatus` TEXT NOT NULL,
                        `providerId` TEXT,
                        `message` TEXT NOT NULL,
                        `errorDetail` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`eventId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase25_cost_approvals` (
                        `approvalId` TEXT NOT NULL,
                        `jobId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `stepNumber` INTEGER,
                        `providerId` TEXT NOT NULL,
                        `operationName` TEXT NOT NULL,
                        `isPricingVerified` INTEGER NOT NULL,
                        `verifiedEstimatedCostUsd` REAL,
                        `pricingDisclosure` TEXT NOT NULL,
                        `approvedBudgetUsd` REAL,
                        `actualChargeUsd` REAL,
                        `decision` TEXT NOT NULL,
                        `approvedAt` INTEGER,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`approvalId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase25_director_suggestions` (
                        `suggestionId` TEXT NOT NULL,
                        `jobId` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `sceneObjective` TEXT NOT NULL,
                        `cameraAngles` TEXT NOT NULL,
                        `shotDurationSeconds` INTEGER NOT NULL,
                        `visualStyleRecommendation` TEXT NOT NULL,
                        `characterContinuityNotes` TEXT NOT NULL,
                        `transitionSuggestion` TEXT NOT NULL,
                        `productionInstructions` TEXT NOT NULL,
                        `approvalStatus` TEXT NOT NULL,
                        `replacesApprovedAsset` INTEGER NOT NULL,
                        `aiSource` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`suggestionId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase26_partner_companies` (
                        `partnerId` TEXT NOT NULL,
                        `companyName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `officialWebsiteUrl` TEXT NOT NULL,
                        `officialPartnershipPageUrl` TEXT NOT NULL,
                        `startupProgramUrl` TEXT NOT NULL,
                        `developerProgramUrl` TEXT NOT NULL,
                        `officialSubmissionUrl` TEXT NOT NULL,
                        `devRelEmail` TEXT NOT NULL,
                        `businessDevContact` TEXT NOT NULL,
                        `verifiedSourceUrl` TEXT NOT NULL,
                        `discoveryDateMs` INTEGER NOT NULL,
                        `contactStatus` TEXT NOT NULL,
                        `dateContactedMs` INTEGER,
                        `lastResponseReceivedMs` INTEGER,
                        `nextFollowUpDateMs` INTEGER,
                        `isOptedOut` INTEGER NOT NULL,
                        `integrationStatus` TEXT NOT NULL,
                        `backendConfigRef` TEXT NOT NULL,
                        `sponsoredCreditsUsd` REAL NOT NULL,
                        `usedCreditsUsd` REAL NOT NULL,
                        `quotaSummary` TEXT NOT NULL,
                        `rateLimitSummary` TEXT NOT NULL,
                        `apiHealthStatus` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`partnerId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase26_proposals` (
                        `proposalId` TEXT NOT NULL,
                        `partnerId` TEXT NOT NULL,
                        `companyName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `proposalTitle` TEXT NOT NULL,
                        `proposedRevenueSharePercent` REAL NOT NULL,
                        `requestedBenefitsCsv` TEXT NOT NULL,
                        `introductionSection` TEXT NOT NULL,
                        `platformVisionSection` TEXT NOT NULL,
                        `technicalIntegrationSection` TEXT NOT NULL,
                        `mutualBenefitsSection` TEXT NOT NULL,
                        `negotiationTermsSection` TEXT NOT NULL,
                        `ownerContactName` TEXT NOT NULL,
                        `ownerContactEmail` TEXT NOT NULL,
                        `fullProposalBody` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `pdfFilePath` TEXT,
                        `versionNumber` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`proposalId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase26_agreements` (
                        `agreementId` TEXT NOT NULL,
                        `partnerId` TEXT NOT NULL,
                        `companyName` TEXT NOT NULL,
                        `proposalId` TEXT,
                        `versionNumber` INTEGER NOT NULL,
                        `revenueSharePercent` REAL NOT NULL,
                        `clauseAParties` TEXT NOT NULL,
                        `clauseBPurpose` TEXT NOT NULL,
                        `clauseCRevenueSharing` TEXT NOT NULL,
                        `clauseDApiAccess` TEXT NOT NULL,
                        `clauseEApiUsage` TEXT NOT NULL,
                        `clauseFIntellectualProperty` TEXT NOT NULL,
                        `clauseGDataProtection` TEXT NOT NULL,
                        `clauseHSecurity` TEXT NOT NULL,
                        `clauseIPaymentReporting` TEXT NOT NULL,
                        `clauseJTermination` TEXT NOT NULL,
                        `clauseKLegalAcceptance` TEXT NOT NULL,
                        `partnerRepresentativeName` TEXT NOT NULL,
                        `partnerRepresentativeTitle` TEXT NOT NULL,
                        `studioSignatoryName` TEXT NOT NULL,
                        `studioSignatoryTitle` TEXT NOT NULL,
                        `studioSignedAtMs` INTEGER,
                        `partnerSignedAtMs` INTEGER,
                        `eSignatureProviderName` TEXT NOT NULL,
                        `eSignatureEnvelopeId` TEXT,
                        `eSignatureVerificationHash` TEXT,
                        `status` TEXT NOT NULL,
                        `isLegallyBindingVerified` INTEGER NOT NULL,
                        `draftPdfPath` TEXT,
                        `signedArchivePdfPath` TEXT,
                        `negotiationSummary` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`agreementId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase26_email_messages` (
                        `messageId` TEXT NOT NULL,
                        `partnerId` TEXT NOT NULL,
                        `companyName` TEXT NOT NULL,
                        `proposalId` TEXT,
                        `direction` TEXT NOT NULL,
                        `senderAddress` TEXT NOT NULL,
                        `recipientAddress` TEXT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `attachmentPdfPath` TEXT,
                        `providerMessageId` TEXT,
                        `deliveryStatus` TEXT NOT NULL,
                        `replyCategory` TEXT,
                        `sentiment` TEXT,
                        `aiRecommendedReply` TEXT,
                        `aiNegotiationStrategy` TEXT,
                        `requiresOwnerApproval` INTEGER NOT NULL,
                        `ownerApproved` INTEGER NOT NULL,
                        `autoReplyEligible` INTEGER NOT NULL,
                        `errorDetail` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `sentOrReceivedAtMs` INTEGER,
                        PRIMARY KEY(`messageId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase26_follow_ups` (
                        `followUpId` TEXT NOT NULL,
                        `partnerId` TEXT NOT NULL,
                        `companyName` TEXT NOT NULL,
                        `proposalId` TEXT,
                        `sequenceNumber` INTEGER NOT NULL,
                        `scheduledAtMs` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `stopReason` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`followUpId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase26_agent_config` (
                        `configId` TEXT NOT NULL,
                        `operatingMode` TEXT NOT NULL,
                        `isAgentPaused` INTEGER NOT NULL,
                        `isAllEmailsStopped` INTEGER NOT NULL,
                        `isEmailAccessRevoked` INTEGER NOT NULL,
                        `reviewBeforeSendingEnabled` INTEGER NOT NULL,
                        `authorizedBusinessEmail` TEXT NOT NULL,
                        `gmailOAuthStatus` TEXT NOT NULL,
                        `trustedEmailBackendUrl` TEXT NOT NULL,
                        `trustedESignatureBackendUrl` TEXT NOT NULL,
                        `maxEmailsPerDay` INTEGER NOT NULL,
                        `maxEmailsPerCampaign` INTEGER NOT NULL,
                        `emailsSentToday` INTEGER NOT NULL,
                        `lastResetEpochDay` INTEGER NOT NULL,
                        `campaignAuthEmailAccount` INTEGER NOT NULL,
                        `campaignAuthRecipientList` INTEGER NOT NULL,
                        `campaignAuthProposalContent` INTEGER NOT NULL,
                        `campaignAuthRevenueTerms` INTEGER NOT NULL,
                        `campaignAuthSendingLimits` INTEGER NOT NULL,
                        `ownerAuthorizedAtMs` INTEGER,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`configId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase26_audit_logs` (
                        `logId` TEXT NOT NULL,
                        `partnerId` TEXT,
                        `actor` TEXT NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `details` TEXT NOT NULL,
                        `severity` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`logId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase29_platform_accounts` (
                        `platformId` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `platformCategory` TEXT NOT NULL,
                        `authorizationStatus` TEXT NOT NULL,
                        `accountHandle` TEXT NOT NULL,
                        `officialApiDocsUrl` TEXT NOT NULL,
                        `dailyPublishLimit` INTEGER NOT NULL,
                        `publishedTodayCount` INTEGER NOT NULL,
                        `policySummary` TEXT NOT NULL,
                        `lastVerifiedAtMs` INTEGER,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`platformId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase29_campaigns` (
                        `campaignId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `platformId` TEXT NOT NULL,
                        `adFormat` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `targetCountry` TEXT NOT NULL,
                        `targetCurrency` TEXT NOT NULL,
                        `targetAudienceSegment` TEXT NOT NULL,
                        `creativeHeadline` TEXT NOT NULL,
                        `creativeCopy` TEXT NOT NULL,
                        `callToActionUrl` TEXT NOT NULL,
                        `plannedBudgetUsd` REAL NOT NULL,
                        `verifiedSpendUsd` REAL NOT NULL,
                        `discountPercentOffered` REAL NOT NULL,
                        `status` TEXT NOT NULL,
                        `requiresOwnerApproval` INTEGER NOT NULL,
                        `ownerApproved` INTEGER NOT NULL,
                        `scheduledAtMs` INTEGER NOT NULL,
                        `publishedExternalPostId` TEXT,
                        `impressionsVerified` INTEGER NOT NULL,
                        `clicksVerified` INTEGER NOT NULL,
                        `conversionsVerified` INTEGER NOT NULL,
                        `verifiedRevenueAttributedUsd` REAL NOT NULL,
                        `dataProvenance` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`campaignId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase29_leads` (
                        `leadId` TEXT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `contactChannel` TEXT NOT NULL,
                        `companyOrRole` TEXT NOT NULL,
                        `segment` TEXT NOT NULL,
                        `country` TEXT NOT NULL,
                        `preferredLanguage` TEXT NOT NULL,
                        `sourcePlatformId` TEXT NOT NULL,
                        `sourceCampaignId` TEXT,
                        `consentGranted` INTEGER NOT NULL,
                        `consentRecordedAtMs` INTEGER,
                        `optedOut` INTEGER NOT NULL,
                        `stage` TEXT NOT NULL,
                        `followUpCount` INTEGER NOT NULL,
                        `estimatedLtvUsd` REAL NOT NULL,
                        `verifiedPaidUsd` REAL NOT NULL,
                        `notes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`leadId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase29_monetization_plans` (
                        `planId` TEXT NOT NULL,
                        `modelCode` TEXT NOT NULL,
                        `modelName` TEXT NOT NULL,
                        `billingCycle` TEXT NOT NULL,
                        `priceUsd` REAL NOT NULL,
                        `priceInr` REAL NOT NULL,
                        `priceEur` REAL NOT NULL,
                        `maxApprovedDiscountPercent` REAL NOT NULL,
                        `description` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`planId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase29_revenue_records` (
                        `recordId` TEXT NOT NULL,
                        `recordType` TEXT NOT NULL,
                        `monetizationModelCode` TEXT NOT NULL,
                        `platformId` TEXT NOT NULL,
                        `campaignId` TEXT,
                        `leadId` TEXT,
                        `customerLabel` TEXT NOT NULL,
                        `grossAmountUsd` REAL NOT NULL,
                        `taxAmountUsd` REAL NOT NULL,
                        `netAmountUsd` REAL NOT NULL,
                        `currency` TEXT NOT NULL,
                        `invoiceNumber` TEXT NOT NULL,
                        `paymentProvider` TEXT NOT NULL,
                        `externalTransactionId` TEXT NOT NULL,
                        `verificationStatus` TEXT NOT NULL,
                        `isRecurringMonthly` INTEGER NOT NULL,
                        `isNewCustomer` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`recordId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase29_owner_policy` (
                        `policyId` TEXT NOT NULL,
                        `ownerName` TEXT NOT NULL,
                        `monthlyAdBudgetLimitUsd` REAL NOT NULL,
                        `spendingAlertThresholdPercent` INTEGER NOT NULL,
                        `maxAutoDiscountPercent` REAL NOT NULL,
                        `campaignsPaused` INTEGER NOT NULL,
                        `campaignsStopped` INTEGER NOT NULL,
                        `trustedMarketingBackendUrl` TEXT NOT NULL,
                        `trustedBillingBackendUrl` TEXT NOT NULL,
                        `requireOwnerApprovalForAllAdSpend` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`policyId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase29_audit_logs` (
                        `logId` TEXT NOT NULL,
                        `actor` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `severity` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`logId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase33_departments` (
                        `departmentId` TEXT NOT NULL,
                        `code` TEXT NOT NULL,
                        `departmentName` TEXT NOT NULL,
                        `assignedAgentName` TEXT NOT NULL,
                        `missionSummary` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `permissionBoundary` TEXT NOT NULL,
                        `implementationMaturity` TEXT NOT NULL,
                        `activeTasksCount` INTEGER NOT NULL,
                        `completedTasksCount` INTEGER NOT NULL,
                        `failedTasksCount` INTEGER NOT NULL,
                        `healthScorePercent` INTEGER NOT NULL,
                        `lastErrorSummary` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`departmentId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase33_tasks` (
                        `taskId` TEXT NOT NULL,
                        `dedupKey` TEXT NOT NULL,
                        `departmentId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `instruction` TEXT NOT NULL,
                        `priority` TEXT NOT NULL,
                        `dependsOnTaskId` TEXT,
                        `status` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `maxRetries` INTEGER NOT NULL,
                        `requiresOwnerApproval` INTEGER NOT NULL,
                        `approvalId` TEXT,
                        `resultSummary` TEXT,
                        `errorMessage` TEXT,
                        `sourceCommand` TEXT,
                        `deadlineAtMs` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`taskId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase33_approvals` (
                        `approvalId` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `requestedByDepartmentId` TEXT NOT NULL,
                        `requestedByAgentName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `details` TEXT NOT NULL,
                        `riskLevel` TEXT NOT NULL,
                        `riskAssessment` TEXT NOT NULL,
                        `estimatedFinancialImpactUsd` REAL NOT NULL,
                        `status` TEXT NOT NULL,
                        `ownerDecisionNote` TEXT,
                        `decidedBy` TEXT,
                        `decidedAtMs` INTEGER,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`approvalId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase33_agent_messages` (
                        `messageId` TEXT NOT NULL,
                        `fromDepartmentId` TEXT NOT NULL,
                        `toDepartmentId` TEXT NOT NULL,
                        `messageType` TEXT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `payloadSummary` TEXT NOT NULL,
                        `relatedTaskId` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`messageId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase33_software_improvements` (
                        `proposalId` TEXT NOT NULL,
                        `targetModule` TEXT NOT NULL,
                        `detectedIssueSummary` TEXT NOT NULL,
                        `proposedFixSummary` TEXT NOT NULL,
                        `isolatedBranchName` TEXT NOT NULL,
                        `automatedTestStatus` TEXT NOT NULL,
                        `implementationReport` TEXT NOT NULL,
                        `approvalId` TEXT,
                        `ownerApprovedForProduction` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`proposalId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase33_company_config` (
                        `configId` TEXT NOT NULL,
                        `founderOwnerName` TEXT NOT NULL,
                        `companyName` TEXT NOT NULL,
                        `platformName` TEXT NOT NULL,
                        `visionStatement` TEXT NOT NULL,
                        `missionStatement` TEXT NOT NULL,
                        `slogan` TEXT NOT NULL,
                        `operatingMode` TEXT NOT NULL,
                        `isGlobalAiPaused` INTEGER NOT NULL,
                        `isEmergencyStopped` INTEGER NOT NULL,
                        `maxTasksPerHour` INTEGER NOT NULL,
                        `maxTasksPerDay` INTEGER NOT NULL,
                        `tasksExecutedToday` INTEGER NOT NULL,
                        `lastResetEpochDay` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`configId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase33_audit_logs` (
                        `logId` TEXT NOT NULL,
                        `actor` TEXT NOT NULL,
                        `departmentId` TEXT,
                        `actionType` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `details` TEXT NOT NULL,
                        `severity` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`logId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase34_social_integrations` (
                        `platformId` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `officialOAuthAuthorizeUrl` TEXT NOT NULL,
                        `officialApiDocsUrl` TEXT NOT NULL,
                        `requiredScopesCsv` TEXT NOT NULL,
                        `grantedScopesCsv` TEXT NOT NULL,
                        `backendOAuthBaseUrl` TEXT NOT NULL,
                        `backendTokenVaultRef` TEXT,
                        `pkceStateNonce` TEXT,
                        `connectionStatus` TEXT NOT NULL,
                        `accountHandle` TEXT NOT NULL,
                        `ownerApprovalRequiredBeforePublish` INTEGER NOT NULL,
                        `analyticsLastSyncedAtMs` INTEGER,
                        `verifiedFollowersCount` INTEGER NOT NULL,
                        `verifiedViewsCount` INTEGER NOT NULL,
                        `verifiedPostsCount` INTEGER NOT NULL,
                        `lastVerifiedAtMs` INTEGER,
                        `lastErrorSummary` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`platformId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase34_payment_gateways` (
                        `gatewayId` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `supportedCurrenciesCsv` TEXT NOT NULL,
                        `backendVerifyEndpointUrl` TEXT NOT NULL,
                        `webhookAlgorithm` TEXT NOT NULL,
                        `connectionStatus` TEXT NOT NULL,
                        `liveBillingEnabledByOwner` INTEGER NOT NULL,
                        `liveBillingApprovalId` TEXT,
                        `duplicatePaymentProtectionEnabled` INTEGER NOT NULL,
                        `activeSubscriptionsCount` INTEGER NOT NULL,
                        `verifiedTransactionsCount` INTEGER NOT NULL,
                        `verifiedRefundsCount` INTEGER NOT NULL,
                        `lastWebhookVerifiedAtMs` INTEGER,
                        `lastErrorSummary` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`gatewayId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase34_execution_runs` (
                        `runId` TEXT NOT NULL,
                        `departmentId` TEXT NOT NULL,
                        `departmentName` TEXT NOT NULL,
                        `linkedTaskId` TEXT,
                        `actionTitle` TEXT NOT NULL,
                        `executionType` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `maxRetries` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `resultSummary` TEXT NOT NULL,
                        `errorSummary` TEXT,
                        `requiresOwnerApproval` INTEGER NOT NULL,
                        `approvalId` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`runId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase34_vision_model_records` (
                        `recordId` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `technicalSpecSummary` TEXT NOT NULL,
                        `readinessStatus` TEXT NOT NULL,
                        `licenseOrComplianceNote` TEXT NOT NULL,
                        `gpuClusterEndpointUrl` TEXT NOT NULL,
                        `metricScoreLabel` TEXT NOT NULL,
                        `isProprietaryModelTrained` INTEGER NOT NULL,
                        `isProprietaryModelDeployed` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`recordId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase35_cinema_agents` (
                        `agentId` TEXT NOT NULL,
                        `divisionCode` TEXT NOT NULL,
                        `divisionName` TEXT NOT NULL,
                        `agentName` TEXT NOT NULL,
                        `responsibilitySummary` TEXT NOT NULL,
                        `linkedEngineNumber` INTEGER,
                        `status` TEXT NOT NULL,
                        `readinessTier` TEXT NOT NULL,
                        `tasksCompletedCount` INTEGER NOT NULL,
                        `revisionsRequestedCount` INTEGER NOT NULL,
                        `conflictsDetectedCount` INTEGER NOT NULL,
                        `lastOutputSummary` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`agentId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase35_production_sessions` (
                        `sessionId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `userIdeaPrompt` TEXT NOT NULL,
                        `productionType` TEXT NOT NULL,
                        `languageCode` TEXT NOT NULL,
                        `languageDisplayName` TEXT NOT NULL,
                        `operatingMode` TEXT NOT NULL,
                        `currentStageIndex` INTEGER NOT NULL,
                        `currentStageCode` TEXT NOT NULL,
                        `completedStagesCount` INTEGER NOT NULL,
                        `totalStagesCount` INTEGER NOT NULL,
                        `characterDnaSummaryJson` TEXT NOT NULL,
                        `characterConsistencyHonestyNote` TEXT NOT NULL,
                        `qcScorePercent` INTEGER NOT NULL,
                        `qcChecksSummaryJson` TEXT NOT NULL,
                        `exportStatus` TEXT NOT NULL,
                        `requiresOwnerApproval` INTEGER NOT NULL,
                        `ownerApprovalId` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`sessionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase35_stage_runs` (
                        `stageRunId` TEXT NOT NULL,
                        `sessionId` TEXT NOT NULL,
                        `stageIndex` INTEGER NOT NULL,
                        `stageCode` TEXT NOT NULL,
                        `stageDisplayName` TEXT NOT NULL,
                        `assignedAgentId` TEXT NOT NULL,
                        `assignedAgentName` TEXT NOT NULL,
                        `dependsOnStageCode` TEXT,
                        `status` TEXT NOT NULL,
                        `executionProvenance` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `conflictDetected` INTEGER NOT NULL,
                        `revisionRequestNote` TEXT,
                        `structuredOutputJson` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`stageRunId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase35_video_software_modules` (
                        `moduleId` TEXT NOT NULL,
                        `moduleCode` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `architectureSummary` TEXT NOT NULL,
                        `implementationStatus` TEXT NOT NULL,
                        `objectiveMetricLabel` TEXT NOT NULL,
                        `requiresCommercialApi` INTEGER NOT NULL,
                        `isProprietaryModelTrained` INTEGER NOT NULL,
                        `isProprietaryModelDeployed` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`moduleId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase36_audit_reports` (
                        `auditId` TEXT NOT NULL,
                        `systemIntelligenceScore` INTEGER NOT NULL,
                        `softwareHealthScore` INTEGER NOT NULL,
                        `dimensionsAuditedCount` INTEGER NOT NULL,
                        `criticalFindingsCount` INTEGER NOT NULL,
                        `prioritizedFindingsJson` TEXT NOT NULL,
                        `testsPassedCount` INTEGER NOT NULL,
                        `testsFailedCount` INTEGER NOT NULL,
                        `honestyBoundaryNote` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`auditId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase36_feature_proposals` (
                        `featureId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `businessPurpose` TEXT NOT NULL,
                        `technicalDesign` TEXT NOT NULL,
                        `dependenciesCsv` TEXT NOT NULL,
                        `securityAssessment` TEXT NOT NULL,
                        `testPlan` TEXT NOT NULL,
                        `rollbackPlan` TEXT NOT NULL,
                        `permissionLevel` TEXT NOT NULL,
                        `pipelineStage` TEXT NOT NULL,
                        `isolatedBranchName` TEXT NOT NULL,
                        `requiresOwnerApproval` INTEGER NOT NULL,
                        `ownerApprovalId` TEXT,
                        `featureFlagKey` TEXT NOT NULL,
                        `featureFlagEnabled` INTEGER NOT NULL,
                        `backupSnapshotRef` TEXT,
                        `releaseVersionLabel` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`featureId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase36_tech_radar` (
                        `radarId` TEXT NOT NULL,
                        `domainCode` TEXT NOT NULL,
                        `technologyName` TEXT NOT NULL,
                        `officialSourceReference` TEXT NOT NULL,
                        `qualityScore` INTEGER NOT NULL,
                        `performanceScore` INTEGER NOT NULL,
                        `costEfficiencyScore` INTEGER NOT NULL,
                        `commercialLicenseStatus` TEXT NOT NULL,
                        `securityScore` INTEGER NOT NULL,
                        `androidCompatibilityScore` INTEGER NOT NULL,
                        `integrationDifficulty` TEXT NOT NULL,
                        `measurableValueRecommendation` TEXT NOT NULL,
                        `evaluationSummary` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`radarId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase36_optimization_repairs` (
                        `recordId` TEXT NOT NULL,
                        `recordType` TEXT NOT NULL,
                        `targetArea` TEXT NOT NULL,
                        `capturedErrorOrBottleneck` TEXT NOT NULL,
                        `rootCauseAnalysis` TEXT NOT NULL,
                        `proposedFixSummary` TEXT NOT NULL,
                        `beforeMetricLabel` TEXT NOT NULL,
                        `afterMetricLabel` TEXT NOT NULL,
                        `isolatedTestResult` TEXT NOT NULL,
                        `repairStepIndex` INTEGER NOT NULL,
                        `requiresOwnerApproval` INTEGER NOT NULL,
                        `ownerApprovalId` TEXT,
                        `status` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`recordId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase38_ai_tech_profiles` (
                        `profileId` TEXT NOT NULL,
                        `organizationName` TEXT NOT NULL,
                        `technologyName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `officialPublicDocUrl` TEXT NOT NULL,
                        `publicCapabilitiesSummary` TEXT NOT NULL,
                        `architectureDescription` TEXT NOT NULL,
                        `publicPerformanceClaim` TEXT NOT NULL,
                        `integrationRequirements` TEXT NOT NULL,
                        `evidenceReferenceNote` TEXT NOT NULL,
                        `researchStatus` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`profileId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase38_capability_benchmarks` (
                        `domainId` TEXT NOT NULL,
                        `domainCode` TEXT NOT NULL,
                        `domainDisplayName` TEXT NOT NULL,
                        `publicReferenceLeaders` TEXT NOT NULL,
                        `publicLeaderStrengthSummary` TEXT NOT NULL,
                        `bikashCurrentCapability` TEXT NOT NULL,
                        `bikashReadinessScore` INTEGER NOT NULL,
                        `identifiedGapSummary` TEXT NOT NULL,
                        `cleanRoomOpportunity` TEXT NOT NULL,
                        `evidenceSourceUrl` TEXT NOT NULL,
                        `verificationProvenance` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`domainId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase38_clean_room_projects` (
                        `projectId` TEXT NOT NULL,
                        `capabilityDomainCode` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `publicDocReferenceUrl` TEXT NOT NULL,
                        `functionalRequirements` TEXT NOT NULL,
                        `independentDesignSpec` TEXT NOT NULL,
                        `originalArchitectureSpec` TEXT NOT NULL,
                        `originalModulePlan` TEXT NOT NULL,
                        `automatedTestPlan` TEXT NOT NULL,
                        `benchmarkMetricLabel` TEXT NOT NULL,
                        `improvementRecommendations` TEXT NOT NULL,
                        `completedStepsCount` INTEGER NOT NULL,
                        `currentStepLabel` TEXT NOT NULL,
                        `respectsPatentsAndLicenses` INTEGER NOT NULL,
                        `copiesProprietaryCode` INTEGER NOT NULL,
                        `bypassesSubscriptionsOrKeys` INTEGER NOT NULL,
                        `dynamicCodeLoadingUsed` INTEGER NOT NULL,
                        `ceoTaskId` TEXT,
                        `evolveProposalId` TEXT,
                        `ownerApprovalId` TEXT,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`projectId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase38_ethical_security_findings` (
                        `findingId` TEXT NOT NULL,
                        `auditCategory` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `targetScope` TEXT NOT NULL,
                        `severity` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `technicalDetail` TEXT NOT NULL,
                        `secureCodingRecommendation` TEXT NOT NULL,
                        `isAuthorizedEnvironmentOnly` INTEGER NOT NULL,
                        `blocksUnauthorizedAction` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`findingId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase38_open_models` (
                        `modelId` TEXT NOT NULL,
                        `categoryCode` TEXT NOT NULL,
                        `modelName` TEXT NOT NULL,
                        `maintainerOrg` TEXT NOT NULL,
                        `officialRepoUrl` TEXT NOT NULL,
                        `licenseName` TEXT NOT NULL,
                        `commercialLicenseStatus` TEXT NOT NULL,
                        `minGpuVramGb` INTEGER NOT NULL,
                        `estimatedInferenceCostTier` TEXT NOT NULL,
                        `deploymentFeasibility` TEXT NOT NULL,
                        `cinemaUseCaseSummary` TEXT NOT NULL,
                        `licenseRestrictionNote` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`modelId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase38_proprietary_labs` (
                        `labId` TEXT NOT NULL,
                        `programCode` TEXT NOT NULL,
                        `programName` TEXT NOT NULL,
                        `researchStage` TEXT NOT NULL,
                        `datasetStrategyAndLicensing` TEXT NOT NULL,
                        `gpuClusterRequirement` TEXT NOT NULL,
                        `experimentsLoggedCount` INTEGER NOT NULL,
                        `latestBenchmarkNote` TEXT NOT NULL,
                        `isModelTrained` INTEGER NOT NULL,
                        `isModelDeployed` INTEGER NOT NULL,
                        `honestyStatusBanner` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`labId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase38_evolution_cycles` (
                        `cycleId` TEXT NOT NULL,
                        `focusDomain` TEXT NOT NULL,
                        `discoveredTechnologySummary` TEXT NOT NULL,
                        `marketTrendAnalysis` TEXT NOT NULL,
                        `missingCapabilityIdentified` TEXT NOT NULL,
                        `proposedFeatureTitle` TEXT NOT NULL,
                        `developmentPlanSummary` TEXT NOT NULL,
                        `testVerificationResult` TEXT NOT NULL,
                        `measuredOutcomeNote` TEXT NOT NULL,
                        `linkedCeoTaskId` TEXT,
                        `linkedApprovalId` TEXT,
                        `requiresOwnerApprovalForProd` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`cycleId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase39_studio_departments` (
                        `roleId` TEXT NOT NULL,
                        `divisionCode` TEXT NOT NULL,
                        `divisionName` TEXT NOT NULL,
                        `roleTitle` TEXT NOT NULL,
                        `responsibilitySummary` TEXT NOT NULL,
                        `styleSpecialization` TEXT NOT NULL,
                        `linkedStudioRouteKey` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `tasksCompletedCount` INTEGER NOT NULL,
                        `qualityScorePercent` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`roleId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase39_movie_productions` (
                        `productionId` TEXT NOT NULL,
                        `movieTitle` TEXT NOT NULL,
                        `movieIdea` TEXT NOT NULL,
                        `genre` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `targetDurationMinutes` INTEGER NOT NULL,
                        `visualStyle` TEXT NOT NULL,
                        `targetAudience` TEXT NOT NULL,
                        `characterReferencesSummary` TEXT NOT NULL,
                        `preferredQuality` TEXT NOT NULL,
                        `studioStyle` TEXT NOT NULL,
                        `operatingMode` TEXT NOT NULL,
                        `currentStageIndex` INTEGER NOT NULL,
                        `totalStagesCount` INTEGER NOT NULL,
                        `currentStageLabel` TEXT NOT NULL,
                        `storySynopsis` TEXT NOT NULL,
                        `screenplayOutline` TEXT NOT NULL,
                        `costumesAndLocationsPlan` TEXT NOT NULL,
                        `storyboardAndScenePlan` TEXT NOT NULL,
                        `dialogueAndVoicePlan` TEXT NOT NULL,
                        `musicAndVfxPlan` TEXT NOT NULL,
                        `editingTimelinePlan` TEXT NOT NULL,
                        `projectMemoryLog` TEXT NOT NULL,
                        `videoBackendStatus` TEXT NOT NULL,
                        `liveExternalVideoGenerated` INTEGER NOT NULL,
                        `realMp4Exported` INTEGER NOT NULL,
                        `linkedCeoTaskId` TEXT,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`productionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase39_character_continuity` (
                        `characterRecordId` TEXT NOT NULL,
                        `productionId` TEXT NOT NULL,
                        `characterName` TEXT NOT NULL,
                        `roleArchetype` TEXT NOT NULL,
                        `faceReferencesSummary` TEXT NOT NULL,
                        `facialFeatures` TEXT NOT NULL,
                        `hairstyle` TEXT NOT NULL,
                        `clothingSpec` TEXT NOT NULL,
                        `bodyProportions` TEXT NOT NULL,
                        `voiceIdentity` TEXT NOT NULL,
                        `personalityTraits` TEXT NOT NULL,
                        `ageAppearance` TEXT NOT NULL,
                        `characterRelationships` TEXT NOT NULL,
                        `referenceConditioningSupported` INTEGER NOT NULL,
                        `continuityErrorsCount` INTEGER NOT NULL,
                        `continuityReportNote` TEXT NOT NULL,
                        `correctionRequested` INTEGER NOT NULL,
                        `isIdentityLocked` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`characterRecordId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase39_scene_qc_reviews` (
                        `qcReviewId` TEXT NOT NULL,
                        `productionId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `sceneTitle` TEXT NOT NULL,
                        `qcExecuted` INTEGER NOT NULL,
                        `characterConsistencyPassed` INTEGER NOT NULL,
                        `visualDefectsPassed` INTEGER NOT NULL,
                        `sceneContinuityPassed` INTEGER NOT NULL,
                        `audioQualityPassed` INTEGER NOT NULL,
                        `dialogueSyncPassed` INTEGER NOT NULL,
                        `lightingConsistencyPassed` INTEGER NOT NULL,
                        `renderingDefectsPassed` INTEGER NOT NULL,
                        `storyContinuityPassed` INTEGER NOT NULL,
                        `qcScorePercent` INTEGER NOT NULL,
                        `approvalStatus` TEXT NOT NULL,
                        `revisionProposal` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`qcReviewId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase39_video_pipeline_stages` (
                        `stageId` TEXT NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        `componentName` TEXT NOT NULL,
                        `layerCategory` TEXT NOT NULL,
                        `operationalReadiness` TEXT NOT NULL,
                        `licenseAndComplianceNote` TEXT NOT NULL,
                        `gpuOrApiRequirement` TEXT NOT NULL,
                        `honestyStatusDetail` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`stageId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phase39_owner_authority_actions` (
                        `actionId` TEXT NOT NULL,
                        `productionId` TEXT,
                        `gateCode` TEXT NOT NULL,
                        `gateDisplayName` TEXT NOT NULL,
                        `requestedByAgent` TEXT NOT NULL,
                        `actionTitle` TEXT NOT NULL,
                        `impactSummary` TEXT NOT NULL,
                        `estimatedCostLabel` TEXT NOT NULL,
                        `linkedCeoApprovalId` TEXT,
                        `status` TEXT NOT NULL,
                        `executedAfterApproval` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`actionId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_movies` (`movieId` TEXT NOT NULL, `linkedProductionId` TEXT, `title` TEXT NOT NULL, `logline` TEXT NOT NULL, `formatType` TEXT NOT NULL, `styleCategory` TEXT NOT NULL, `genre` TEXT NOT NULL, `primaryLanguageCode` TEXT NOT NULL, `durationMinutes` INTEGER NOT NULL, `ageRating` TEXT NOT NULL, `premiereStageIndex` INTEGER NOT NULL, `premiereStageLabel` TEXT NOT NULL, `productionStatus` TEXT NOT NULL, `isFeaturedBanner` INTEGER NOT NULL, `isTrending` INTEGER NOT NULL, `isLatestRelease` INTEGER NOT NULL, `isUpcomingPremiere` INTEGER NOT NULL, `monetizationModel` TEXT NOT NULL, `releaseTimestampMs` INTEGER NOT NULL, `videoAssetVerified` INTEGER NOT NULL, `audioSyncedVerified` INTEGER NOT NULL, `subtitlesVerified` INTEGER NOT NULL, `metadataVerified` INTEGER NOT NULL, `rightsVerified` INTEGER NOT NULL, `liveStreamAvailable` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`movieId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_series` (`seriesId` TEXT NOT NULL, `linkedProductionId` TEXT, `title` TEXT NOT NULL, `premise` TEXT NOT NULL, `seriesFormat` TEXT NOT NULL, `styleCategory` TEXT NOT NULL, `genre` TEXT NOT NULL, `primaryLanguageCode` TEXT NOT NULL, `defaultEpisodeMinutes` INTEGER NOT NULL, `plannedEpisodesCount` INTEGER NOT NULL, `ageRating` TEXT NOT NULL, `releaseTimezone` TEXT NOT NULL, `dailyReleaseTimeLocal` TEXT NOT NULL, `regionalScheduleNote` TEXT NOT NULL, `holidaySchedulePolicy` TEXT NOT NULL, `isTrending` INTEGER NOT NULL, `productionStatus` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`seriesId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_seasons` (`seasonId` TEXT NOT NULL, `seriesId` TEXT NOT NULL, `seasonNumber` INTEGER NOT NULL, `arcTitle` TEXT NOT NULL, `storyArcSummary` TEXT NOT NULL, `episodeCountPlanned` INTEGER NOT NULL, `status` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`seasonId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_episodes` (`episodeId` TEXT NOT NULL, `seriesId` TEXT NOT NULL, `seasonId` TEXT NOT NULL, `episodeNumber` INTEGER NOT NULL, `title` TEXT NOT NULL, `synopsis` TEXT NOT NULL, `cliffhangerHook` TEXT NOT NULL, `recapSummary` TEXT NOT NULL, `nextEpisodePreview` TEXT NOT NULL, `durationMinutes` INTEGER NOT NULL, `characterConsistencyAnchor` TEXT NOT NULL, `scheduledReleaseEpochMs` INTEGER NOT NULL, `releaseTimezone` TEXT NOT NULL, `productionStatus` TEXT NOT NULL, `videoFileVerified` INTEGER NOT NULL, `audioSyncedVerified` INTEGER NOT NULL, `subtitlesVerified` INTEGER NOT NULL, `qcPassed` INTEGER NOT NULL, `rightsVerified` INTEGER NOT NULL, `delayReason` TEXT, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`episodeId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_languages` (`langVersionId` TEXT NOT NULL, `contentId` TEXT NOT NULL, `contentType` TEXT NOT NULL, `languageCode` TEXT NOT NULL, `languageName` TEXT NOT NULL, `nativeLabel` TEXT NOT NULL, `translationStatus` TEXT NOT NULL, `dubbingStatus` TEXT NOT NULL, `lipSyncStatus` TEXT NOT NULL, `subtitleStatus` TEXT NOT NULL, `audioAssetExists` INTEGER NOT NULL, `subtitleAssetExists` INTEGER NOT NULL, `qcPassed` INTEGER NOT NULL, `completionStatus` TEXT NOT NULL, `localizedTitle` TEXT NOT NULL, `regionalReleaseRegionsCsv` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`langVersionId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_release_calendar` (`calendarId` TEXT NOT NULL, `calendarType` TEXT NOT NULL, `contentId` TEXT NOT NULL, `contentTitle` TEXT NOT NULL, `milestoneLabel` TEXT NOT NULL, `scheduledEpochMs` INTEGER NOT NULL, `timezoneId` TEXT NOT NULL, `localReleaseTime` TEXT NOT NULL, `regionScope` TEXT NOT NULL, `holidayAdjusted` INTEGER NOT NULL, `status` TEXT NOT NULL, `releaseMode` TEXT NOT NULL, `ownerApproved` INTEGER NOT NULL, `rescheduleNote` TEXT, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`calendarId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_subscriptions` (`planId` TEXT NOT NULL, `planName` TEXT NOT NULL, `monetizationModel` TEXT NOT NULL, `gatewayAdapter` TEXT NOT NULL, `currencyCode` TEXT NOT NULL, `priceDisplayAmount` REAL NOT NULL, `billingCycle` TEXT NOT NULL, `taxAndInvoiceSupport` TEXT NOT NULL, `refundPolicySummary` TEXT NOT NULL, `status` TEXT NOT NULL, `liveBillingEnabled` INTEGER NOT NULL, `revenueGuaranteeNote` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`planId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_watchlists` (`watchlistId` TEXT NOT NULL, `contentId` TEXT NOT NULL, `contentType` TEXT NOT NULL, `contentTitle` TEXT NOT NULL, `languageCode` TEXT NOT NULL, `notifyNewEpisodes` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`watchlistId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_viewing_history` (`historyId` TEXT NOT NULL, `contentId` TEXT NOT NULL, `episodeId` TEXT, `contentType` TEXT NOT NULL, `contentTitle` TEXT NOT NULL, `genre` TEXT NOT NULL, `languageCode` TEXT NOT NULL, `watchedSeconds` INTEGER NOT NULL, `totalSeconds` INTEGER NOT NULL, `completionPercent` INTEGER NOT NULL, `selectedAudioLang` TEXT NOT NULL, `selectedSubtitleLang` TEXT NOT NULL, `selectedQualityLabel` TEXT NOT NULL, `playbackMode` TEXT NOT NULL, `lastWatchedAt` INTEGER NOT NULL, PRIMARY KEY(`historyId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_streaming_assets` (`assetId` TEXT NOT NULL, `contentId` TEXT NOT NULL, `componentLayer` TEXT NOT NULL, `adapterName` TEXT NOT NULL, `protocolSpec` TEXT NOT NULL, `readinessStatus` TEXT NOT NULL, `externalConfigRequired` INTEGER NOT NULL, `estimatedMonthlyCostUsd` TEXT NOT NULL, `healthStatus` TEXT NOT NULL, `honestyNote` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`assetId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_content_rights` (`rightsId` TEXT NOT NULL, `contentId` TEXT NOT NULL, `contentTitle` TEXT NOT NULL, `rightsHolderName` TEXT NOT NULL, `originalContentDeclared` INTEGER NOT NULL, `copyrightVerified` INTEGER NOT NULL, `musicAndVoiceLicensesVerified` INTEGER NOT NULL, `allowedRegionsCsv` TEXT NOT NULL, `restrictedRegionsCsv` TEXT NOT NULL, `ageRating` TEXT NOT NULL, `ownerSignedOff` INTEGER NOT NULL, `status` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`rightsId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_moderation_records` (`moderationId` TEXT NOT NULL, `contentId` TEXT NOT NULL, `contentTitle` TEXT NOT NULL, `ageRatingAssigned` TEXT NOT NULL, `violenceAndLanguageCheck` TEXT NOT NULL, `copyrightSafetyCheck` TEXT NOT NULL, `regionalComplianceCheck` TEXT NOT NULL, `decisionStatus` TEXT NOT NULL, `reviewerActor` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`moderationId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_analytics` (`metricId` TEXT NOT NULL, `metricCategory` TEXT NOT NULL, `metricKey` TEXT NOT NULL, `metricLabel` TEXT NOT NULL, `metricValue` REAL NOT NULL, `dataProvenance` TEXT NOT NULL, `regionCode` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`metricId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_governance_state` (`configId` TEXT NOT NULL, `ottCeoName` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `releaseMode` TEXT NOT NULL, `emergencyStopActive` INTEGER NOT NULL, `publishingPaused` INTEGER NOT NULL, `advertisingPaused` INTEGER NOT NULL, `paymentsPaused` INTEGER NOT NULL, `monthlyAdSpendLimitUsd` REAL NOT NULL, `monthlyInfraSpendLimitUsd` REAL NOT NULL, `privacyAnalyticsConsentGranted` INTEGER NOT NULL, `personalizedRecsEnabled` INTEGER NOT NULL, `defaultTimezone` TEXT NOT NULL, `preferredLanguageCode` TEXT NOT NULL, `selectedInterestsCsv` TEXT NOT NULL, `recentSearchQueriesCsv` TEXT NOT NULL, `lastDailyBusinessReport` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`configId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase40_ott_audit_logs` (`auditId` TEXT NOT NULL, `actor` TEXT NOT NULL, `actionCategory` TEXT NOT NULL, `summary` TEXT NOT NULL, `targetContentId` TEXT, `severity` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`auditId`))""")
            }
        }

        val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase41_empire_executive_ceos` (`subCeoCode` TEXT NOT NULL, `displayTitle` TEXT NOT NULL, `domainMandate` TEXT NOT NULL, `linkedStudioRoute` TEXT NOT NULL, `operationalStatus` TEXT NOT NULL, `delegatedTasksCount` INTEGER NOT NULL, `lastDirectiveSummary` TEXT NOT NULL, `requiresExternalBackendForLive` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`subCeoCode`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase41_empire_daily_cycles` (`cycleId` TEXT NOT NULL, `cycleTitle` TEXT NOT NULL, `contentFormatCode` TEXT NOT NULL, `primaryLanguageCode` TEXT NOT NULL, `linkedOttContentId` TEXT, `linkedCampaignId` TEXT, `linkedResearchProposalId` TEXT, `stepsCompletedLocal` INTEGER NOT NULL, `stepsBlockedOwnerOrExternal` INTEGER NOT NULL, `overallStatus` TEXT NOT NULL, `executiveSummary` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`cycleId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase41_empire_daily_steps` (`stepRecordId` TEXT NOT NULL, `cycleId` TEXT NOT NULL, `stepNumber` INTEGER NOT NULL, `stepTitle` TEXT NOT NULL, `assignedSubCeoCode` TEXT NOT NULL, `executionStatus` TEXT NOT NULL, `outputSummary` TEXT NOT NULL, `honestyNote` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`stepRecordId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase41_empire_infra_readiness` (`pillarCode` TEXT NOT NULL, `displayName` TEXT NOT NULL, `category` TEXT NOT NULL, `currentStatus` TEXT NOT NULL, `isLiveExternalOperational` INTEGER NOT NULL, `requirementSummary` TEXT NOT NULL, `ownerActionNeeded` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`pillarCode`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase41_empire_governance_state` (`configId` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `empireMode` TEXT NOT NULL, `empireEmergencyStop` INTEGER NOT NULL, `autonomousLoopPaused` INTEGER NOT NULL, `externalActionsLocked` INTEGER NOT NULL, `financialSpendingLocked` INTEGER NOT NULL, `dailyAutoBudgetCapUsd` REAL NOT NULL, `totalCyclesExecuted` INTEGER NOT NULL, `lastUnifiedBusinessReport` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`configId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase41_empire_owner_gates` (`gateId` TEXT NOT NULL, `authorityDomain` TEXT NOT NULL, `requestedBySubCeoCode` TEXT NOT NULL, `title` TEXT NOT NULL, `justification` TEXT NOT NULL, `estimatedFinancialImpactUsd` REAL NOT NULL, `status` TEXT NOT NULL, `ownerDecisionNote` TEXT, `createdAt` INTEGER NOT NULL, `resolvedAt` INTEGER, PRIMARY KEY(`gateId`))""")
            }
        }

        val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase42_supreme_ceo_state` (`configId` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `ownerVisionHindi` TEXT NOT NULL, `ownerVisionEnglish` TEXT NOT NULL, `level1RoutineAutonomyEnabled` INTEGER NOT NULL, `level2LimitedBusinessEnabled` INTEGER NOT NULL, `monthlySpendingLimitInr` REAL NOT NULL, `verifiedActualExpensesInr` REAL NOT NULL, `verifiedActualRevenueInr` REAL NOT NULL, `operationsPaused` INTEGER NOT NULL, `emergencyStopAllActive` INTEGER NOT NULL, `currentStableVersionTag` TEXT NOT NULL, `totalAutonomousCyclesRun` INTEGER NOT NULL, `lastDailyReportHindi` TEXT NOT NULL, `lastMonthlyReportHindi` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`configId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase42_autonomous_work_items` (`workId` TEXT NOT NULL, `title` TEXT NOT NULL, `hindiExplanation` TEXT NOT NULL, `departmentName` TEXT NOT NULL, `autonomyLevel` TEXT NOT NULL, `workStatus` TEXT NOT NULL, `honestVerificationTag` TEXT NOT NULL, `priorityRank` INTEGER NOT NULL, `estimatedCostInr` REAL NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`workId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase42_level3_approvals` (`approvalId` TEXT NOT NULL, `triggerType` TEXT NOT NULL, `title` TEXT NOT NULL, `hindiSimpleExplanation` TEXT NOT NULL, `riskLevel` TEXT NOT NULL, `estimatedCostInr` REAL NOT NULL, `status` TEXT NOT NULL, `ownerDecisionNote` TEXT, `createdAt` INTEGER NOT NULL, `resolvedAt` INTEGER, PRIMARY KEY(`approvalId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase42_self_monitor_checks` (`monitorCode` TEXT NOT NULL, `displayTitle` TEXT NOT NULL, `hindiTitle` TEXT NOT NULL, `honestStatusTag` TEXT NOT NULL, `healthLevel` TEXT NOT NULL, `diagnosticSummary` TEXT NOT NULL, `hindiOwnerGuidance` TEXT NOT NULL, `lastRecoveryAction` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`monitorCode`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase42_stable_snapshots` (`snapshotId` TEXT NOT NULL, `versionTag` TEXT NOT NULL, `descriptionHindi` TEXT NOT NULL, `savedMonthlyLimitInr` REAL NOT NULL, `savedLevel1Enabled` INTEGER NOT NULL, `savedLevel2Enabled` INTEGER NOT NULL, `savedOperationsPaused` INTEGER NOT NULL, `isCurrentActive` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`snapshotId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase42_ceo_audit_logs` (`auditId` TEXT NOT NULL, `actor` TEXT NOT NULL, `category` TEXT NOT NULL, `summaryEnglish` TEXT NOT NULL, `summaryHindi` TEXT NOT NULL, `severity` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`auditId`))""")
            }
        }

        val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase43_serial_shows` (`serialId` TEXT NOT NULL, `title` TEXT NOT NULL, `titleHindi` TEXT NOT NULL, `universePremise` TEXT NOT NULL, `genre` TEXT NOT NULL, `primaryLanguageCode` TEXT NOT NULL, `targetEpisodeCount` INTEGER NOT NULL, `totalSeasonsPlanned` INTEGER NOT NULL, `episodesCreatedCount` INTEGER NOT NULL, `verifiedBufferCount` INTEGER NOT NULL, `defaultEpisodeMinutes` INTEGER NOT NULL, `categoryShelf` TEXT NOT NULL, `isOriginalOrLicensed` INTEGER NOT NULL, `isOwnerApprovedBackup` INTEGER NOT NULL, `posterAndTrailerStatus` TEXT NOT NULL, `operationalStatus` TEXT NOT NULL, `nextEpisodeToAir` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`serialId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase43_serial_continuity` (`serialId` TEXT NOT NULL, `characterDnaSummary` TEXT NOT NULL, `characterRelationships` TEXT NOT NULL, `familyTrees` TEXT NOT NULL, `storyTimeline` TEXT NOT NULL, `keyLocations` TEXT NOT NULL, `importantEventsLog` TEXT NOT NULL, `previousEpisodeSummary` TEXT NOT NULL, `futureStoryPlans` TEXT NOT NULL, `unresolvedMysteries` TEXT NOT NULL, `seasonObjectives` TEXT NOT NULL, `lastVerifiedEpisodeNumber` INTEGER NOT NULL, `contradictionsBlockedCount` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`serialId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase43_serial_episodes` (`episodeId` TEXT NOT NULL, `serialId` TEXT NOT NULL, `seasonNumber` INTEGER NOT NULL, `episodeNumber` INTEGER NOT NULL, `episodeTitle` TEXT NOT NULL, `durationMinutes` INTEGER NOT NULL, `scriptSummary` TEXT NOT NULL, `sceneListSummary` TEXT NOT NULL, `dialoguePreview` TEXT NOT NULL, `currentStageCode` TEXT NOT NULL, `videoCompleted` INTEGER NOT NULL, `audioVerified` INTEGER NOT NULL, `dialogueSynced` INTEGER NOT NULL, `subtitlesVerified` INTEGER NOT NULL, `characterConsistencyPassed` INTEGER NOT NULL, `storyContinuityPassed` INTEGER NOT NULL, `technicalPlaybackVerified` INTEGER NOT NULL, `streamingAssetRef` TEXT, `streamingAssetVerified` INTEGER NOT NULL, `broadcastStatus` TEXT NOT NULL, `failureReason` TEXT, `retryCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`episodeId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase43_serial_episodes_serialId_episodeNumber` ON `phase43_serial_episodes` (`serialId`, `episodeNumber`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase43_daily_epg_slots` (`slotId` TEXT NOT NULL, `broadcastDateIst` TEXT NOT NULL, `slotIndex` INTEGER NOT NULL, `timezoneId` TEXT NOT NULL, `startTimeIst` TEXT NOT NULL, `endTimeIst` TEXT NOT NULL, `serialId` TEXT NOT NULL, `serialTitle` TEXT NOT NULL, `episodeId` TEXT, `episodeNumber` INTEGER NOT NULL, `languageCode` TEXT NOT NULL, `slotStatus` TEXT NOT NULL, `isBackupSubstituted` INTEGER NOT NULL, `honestyStatusTag` TEXT NOT NULL, `statusNoteHindi` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`slotId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase43_daily_epg_slots_broadcastDateIst_slotIndex` ON `phase43_daily_epg_slots` (`broadcastDateIst`, `slotIndex`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase43_serial_language_versions` (`versionId` TEXT NOT NULL, `serialId` TEXT NOT NULL, `languageCode` TEXT NOT NULL, `languageName` TEXT NOT NULL, `nativeLabel` TEXT NOT NULL, `translationStatus` TEXT NOT NULL, `dubbingStatus` TEXT NOT NULL, `lipSyncStatus` TEXT NOT NULL, `subtitleStatus` TEXT NOT NULL, `audioAssetVerified` INTEGER NOT NULL, `subtitleAssetVerified` INTEGER NOT NULL, `videoAssetVerified` INTEGER NOT NULL, `qcPassed` INTEGER NOT NULL, `readyForBroadcast` INTEGER NOT NULL, `regionalSlotTimeIst` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`versionId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase43_serial_language_versions_serialId_languageCode` ON `phase43_serial_language_versions` (`serialId`, `languageCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase43_serial_network_control` (`configId` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `businessContactEmail` TEXT NOT NULL, `defaultTimezone` TEXT NOT NULL, `fullAutonomousModeEnabled` INTEGER NOT NULL, `publishingPaused` INTEGER NOT NULL, `emergencyStopActive` INTEGER NOT NULL, `monthlyExpenseLimitInr` REAL NOT NULL, `verifiedExpensesInr` REAL NOT NULL, `verifiedRevenueInr` REAL NOT NULL, `currentLiveSlotIndex` INTEGER NOT NULL, `lastScheduleDateIst` TEXT NOT NULL, `minEpisodeBufferTarget` INTEGER NOT NULL, `continueWatchingSummary` TEXT NOT NULL, `lastDailyReportHindi` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`configId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase43_serial_audit_logs` (`auditId` TEXT NOT NULL, `actor` TEXT NOT NULL, `category` TEXT NOT NULL, `summaryEnglish` TEXT NOT NULL, `summaryHindi` TEXT NOT NULL, `severity` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`auditId`))""")
            }
        }

        val MIGRATION_28_29 = object : Migration(28, 29) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Phase 45 Free GPU Discovery & Cloud Grants
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase45_gpu_opportunities` (`opportunityId` TEXT NOT NULL, `programCode` TEXT NOT NULL, `providerName` TEXT NOT NULL, `programTitle` TEXT NOT NULL, `categoryCode` TEXT NOT NULL, `zeroCostTier` INTEGER NOT NULL, `officialSourceUrl` TEXT NOT NULL, `gpuHardwareSummary` TEXT NOT NULL, `estimatedCreditValueUsd` REAL NOT NULL, `verifiedApprovedCreditUsd` REAL NOT NULL, `creditExpirationNote` TEXT NOT NULL, `regionEligibilityNote` TEXT NOT NULL, `companyRequirementsNote` TEXT NOT NULL, `mvpWebsiteEmailCheckSummary` TEXT NOT NULL, `eligibilityScorePercent` INTEGER NOT NULL, `isEligibilityVerified` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `restrictionsSummary` TEXT NOT NULL, `renewalReminderDays` INTEGER NOT NULL, `submittedAtEpochMs` INTEGER, `expiresAtEpochMs` INTEGER, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`opportunityId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase45_gpu_opportunities_programCode` ON `phase45_gpu_opportunities` (`programCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase45_application_drafts` (`draftId` TEXT NOT NULL, `opportunityId` TEXT NOT NULL, `programTitle` TEXT NOT NULL, `documentType` TEXT NOT NULL, `officialContactEmail` TEXT NOT NULL, `subjectLine` TEXT NOT NULL, `bodyContent` TEXT NOT NULL, `containsFabricatedClaims` INTEGER NOT NULL, `status` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`draftId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase45_gpu_compute_jobs` (`jobId` TEXT NOT NULL, `workloadType` TEXT NOT NULL, `title` TEXT NOT NULL, `targetOpportunityId` TEXT NOT NULL, `targetTier` INTEGER NOT NULL, `estimatedGpuHours` REAL NOT NULL, `estimatedCostInr` REAL NOT NULL, `autoShutdownEnabled` INTEGER NOT NULL, `isTemporaryNotebookTarget` INTEGER NOT NULL, `status` TEXT NOT NULL, `compatibilityNote` TEXT NOT NULL, `retryCount` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`jobId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase45_zero_cost_control` (`configId` TEXT NOT NULL, `companyName` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `officialContactEmail` TEXT NOT NULL, `zeroCostFirstEnforced` INTEGER NOT NULL, `paidGpuActivationLocked` INTEGER NOT NULL, `emergencyStopActive` INTEGER NOT NULL, `verifiedFreeGpuConnectedCount` INTEGER NOT NULL, `verifiedApprovedCreditsUsd` REAL NOT NULL, `verifiedMonthlyInfraCostInr` REAL NOT NULL, `lastDiscoverySweepAt` INTEGER NOT NULL, `lastHonestReportSummary` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`configId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase45_audit_logs` (`auditId` TEXT NOT NULL, `actor` TEXT NOT NULL, `category` TEXT NOT NULL, `summary` TEXT NOT NULL, `severity` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`auditId`))""")

                // Phases 46-47 Unified AI Finance CEO & Bank Settlement
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase47_payment_gateways` (`gatewayId` TEXT NOT NULL, `providerName` TEXT NOT NULL, `regionScope` TEXT NOT NULL, `supportsIndividualSavingsOnboarding` INTEGER NOT NULL, `mode` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `merchantKycStatus` TEXT NOT NULL, `settlementCycleLabel` TEXT NOT NULL, `webhookEndpointConfigured` INTEGER NOT NULL, `duplicateWebhookProtectionEnabled` INTEGER NOT NULL, `productionApprovedByOwner` INTEGER NOT NULL, `supportsSubscriptions` INTEGER NOT NULL, `supportsPpvAndRentals` INTEGER NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`gatewayId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase47_bank_settlement_profile` (`profileId` TEXT NOT NULL, `accountHolderName` TEXT NOT NULL, `accountType` TEXT NOT NULL, `maskedAccountHint` TEXT NOT NULL, `linkedGatewayId` TEXT NOT NULL, `bankVerificationStatus` TEXT NOT NULL, `kycStatus` TEXT NOT NULL, `settlementCycleLabel` TEXT NOT NULL, `nextExpectedSettlementDateLabel` TEXT NOT NULL, `failedSettlementAlertCount` INTEGER NOT NULL, `availableCashBalanceLabel` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`profileId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase47_financial_ledger` (`entryId` TEXT NOT NULL, `idempotencyKey` TEXT NOT NULL, `ledgerType` TEXT NOT NULL, `revenueOrExpenseChannel` TEXT NOT NULL, `gatewayId` TEXT NOT NULL, `grossAmountInr` REAL NOT NULL, `gatewayFeeInr` REAL NOT NULL, `netAmountInr` REAL NOT NULL, `currencyCode` TEXT NOT NULL, `invoiceNumber` TEXT NOT NULL, `settlementStatus` TEXT NOT NULL, `isSandboxOrSimulated` INTEGER NOT NULL, `isVerifiedActual` INTEGER NOT NULL, `fraudFlagged` INTEGER NOT NULL, `taxComplianceNote` TEXT NOT NULL, `description` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`entryId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase47_financial_ledger_idempotencyKey` ON `phase47_financial_ledger` (`idempotencyKey`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase47_finance_approval_gates` (`gateId` TEXT NOT NULL, `actionCategory` TEXT NOT NULL, `title` TEXT NOT NULL, `hindiExplanation` TEXT NOT NULL, `amountInr` REAL NOT NULL, `requestedBy` TEXT NOT NULL, `status` TEXT NOT NULL, `ownerNote` TEXT, `createdAt` INTEGER NOT NULL, `resolvedAt` INTEGER, PRIMARY KEY(`gateId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase47_finance_control` (`configId` TEXT NOT NULL, `companyName` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `ottPlatformName` TEXT NOT NULL, `businessEmail` TEXT NOT NULL, `monthlyBudgetLimitInr` REAL NOT NULL, `largeRefundApprovalThresholdInr` REAL NOT NULL, `nonEssentialSpendingPaused` INTEGER NOT NULL, `emergencyPaymentStopActive` INTEGER NOT NULL, `verifiedActualRevenueInr` REAL NOT NULL, `verifiedActualExpensesInr` REAL NOT NULL, `projectedMonthlyRevenueInr` REAL NOT NULL, `sandboxTestCollectedInr` REAL NOT NULL, `sandboxTestSettledInr` REAL NOT NULL, `lastDailyFinanceReport` TEXT NOT NULL, `lastAiCeoDispatchSummary` TEXT NOT NULL, `taxDisclaimer` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`configId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase47_finance_audit_logs` (`auditId` TEXT NOT NULL, `actor` TEXT NOT NULL, `category` TEXT NOT NULL, `summary` TEXT NOT NULL, `severity` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`auditId`))""")

                // Phase 48 One-Click Supreme AI Company Brain
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase48_brain_departments` (`deptCode` TEXT NOT NULL, `displayName` TEXT NOT NULL, `responsibilitiesSummary` TEXT NOT NULL, `linkedStudioRoute` TEXT NOT NULL, `permissionLevel` TEXT NOT NULL, `monthlyBudgetLimitInr` REAL NOT NULL, `measurableTarget` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `lastTaskSummary` TEXT NOT NULL, `healthPercent` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`deptCode`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase48_bikash_tech_engines` (`engineCode` TEXT NOT NULL, `displayName` TEXT NOT NULL, `moduleCapabilitySummary` TEXT NOT NULL, `licenseAndDatasetRecord` TEXT NOT NULL, `cleanRoomIndependent` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `externalInfraRequirement` TEXT NOT NULL, `measurableBenchmarkNote` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`engineCode`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase48_tech_research_intel` (`domainCode` TEXT NOT NULL, `domainTitle` TEXT NOT NULL, `lawfulPublicSourceSummary` TEXT NOT NULL, `capabilityComparison` TEXT NOT NULL, `qualityAndPerformanceNote` TEXT NOT NULL, `infraAndCostProfile` TEXT NOT NULL, `licenseAndSecurityNote` TEXT NOT NULL, `integrationCompatibility` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`domainCode`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase48_software_upgrades` (`upgradeId` TEXT NOT NULL, `title` TEXT NOT NULL, `targetModule` TEXT NOT NULL, `permissionLevel` TEXT NOT NULL, `stageCode` TEXT NOT NULL, `rollbackPointTag` TEXT NOT NULL, `testVerificationNote` TEXT NOT NULL, `securityAuditPassed` INTEGER NOT NULL, `dynamicCodeLoadingUsed` INTEGER NOT NULL, `requiresOwnerApprovalForProd` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`upgradeId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase48_daily_operation_steps` (`stepKey` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `stepTitle` TEXT NOT NULL, `assignedDepartmentCode` TEXT NOT NULL, `permissionLevel` TEXT NOT NULL, `taskBucket` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `resultDetail` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`stepKey`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase48_brain_action_runs` (`runId` TEXT NOT NULL, `actionCode` TEXT NOT NULL, `actionTitle` TEXT NOT NULL, `connectedEnginesSummary` TEXT NOT NULL, `status` TEXT NOT NULL, `resultSummary` TEXT NOT NULL, `errorMessage` TEXT, `retryCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`runId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase48_brain_control` (`configId` TEXT NOT NULL, `companyName` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `ottPlatformName` TEXT NOT NULL, `level1AutonomousEnabled` INTEGER NOT NULL, `level2ControlledExecutionEnabled` INTEGER NOT NULL, `level3OwnerApprovalEnforced` INTEGER NOT NULL, `emergencyStopActive` INTEGER NOT NULL, `companyHealthScorePercent` INTEGER NOT NULL, `totalOneClickRuns` INTEGER NOT NULL, `operationalMemorySummary` TEXT NOT NULL, `lastDailyCompanyReport` TEXT NOT NULL, `selfModHonestyNote` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`configId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase48_brain_audit_logs` (`auditId` TEXT NOT NULL, `actor` TEXT NOT NULL, `category` TEXT NOT NULL, `summary` TEXT NOT NULL, `severity` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`auditId`))""")
            }
        }

        val MIGRATION_29_30 = object : Migration(29, 30) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Phase 49 World Class Global Premiere, Big-Screen Distribution & Autonomous Worldwide OTT Promotion Engine
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase49_movie_premiere_plans` (`premiereId` TEXT NOT NULL, `contentId` TEXT NOT NULL, `movieTitle` TEXT NOT NULL, `contentType` TEXT NOT NULL, `genre` TEXT NOT NULL, `primaryLanguageCode` TEXT NOT NULL, `qualityScorePercent` INTEGER NOT NULL, `productionCompleted` INTEGER NOT NULL, `rightsVerified` INTEGER NOT NULL, `masterExportVerified` INTEGER NOT NULL, `transcodingHlsDashVerified` INTEGER NOT NULL, `subtitlesAndDubbingVerified` INTEGER NOT NULL, `storageAndCdnConfigured` INTEGER NOT NULL, `playbackVerified` INTEGER NOT NULL, `liveVerified` INTEGER NOT NULL, `currentPipelineStageIndex` INTEGER NOT NULL, `currentPipelineStageLabel` TEXT NOT NULL, `targetTerritoriesCsv` TEXT NOT NULL, `recommendedReleaseDateIst` TEXT NOT NULL, `promoKitGeneratedCount` INTEGER NOT NULL, `promoKitSummary` TEXT NOT NULL, `ownerRightsApproved` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`premiereId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase49_movie_premiere_plans_contentId` ON `phase49_movie_premiere_plans` (`contentId`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase49_territory_releases` (`territoryId` TEXT NOT NULL, `territoryCode` TEXT NOT NULL, `territoryName` TEXT NOT NULL, `timezoneId` TEXT NOT NULL, `primaryLanguagesCsv` TEXT NOT NULL, `subtitleLanguagesCsv` TEXT NOT NULL, `dubbingLanguagesCsv` TEXT NOT NULL, `regionalAgeRating` TEXT NOT NULL, `licensingStatus` TEXT NOT NULL, `rightsVerified` INTEGER NOT NULL, `distributionAllowed` INTEGER NOT NULL, `scheduledReleaseWindowLocal` TEXT NOT NULL, `currencyCode` TEXT NOT NULL, `suggestedSvodMonthlyPrice` REAL NOT NULL, `suggestedPpvRentalPrice` REAL NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`territoryId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase49_territory_releases_territoryCode` ON `phase49_territory_releases` (`territoryCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase49_bigscreen_infra` (`componentId` TEXT NOT NULL, `category` TEXT NOT NULL, `platformOrLayerName` TEXT NOT NULL, `supports4kPresentation` INTEGER NOT NULL, `supportsRemoteDpadNav` INTEGER NOT NULL, `supportsMultilingualAudioSubtitles` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `externalDependencyNote` TEXT NOT NULL, `budgetGuardNote` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`componentId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase49_premiere_events` (`eventId` TEXT NOT NULL, `premiereId` TEXT NOT NULL, `eventType` TEXT NOT NULL, `eventTitle` TEXT NOT NULL, `territoryScope` TEXT NOT NULL, `timezoneId` TEXT NOT NULL, `scheduledDateTimeLabel` TEXT NOT NULL, `liveStreamingInfraConfigured` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`eventId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase49_marketing_campaigns` (`campaignId` TEXT NOT NULL, `premiereId` TEXT NOT NULL, `channelCode` TEXT NOT NULL, `channelDisplayName` TEXT NOT NULL, `assetTypesCsv` TEXT NOT NULL, `timezoneId` TEXT NOT NULL, `scheduledWindowLabel` TEXT NOT NULL, `isPaidAdvertising` INTEGER NOT NULL, `proposedBudgetInr` REAL NOT NULL, `ownerBudgetApproved` INTEGER NOT NULL, `apiAccountConnected` INTEGER NOT NULL, `talentMusicPermissionsVerified` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `contentPlanSummary` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`campaignId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase49_audience_intel` (`intelId` TEXT NOT NULL, `territoryCode` TEXT NOT NULL, `topLanguagesNote` TEXT NOT NULL, `topGenresNote` TEXT NOT NULL, `dataProvenance` TEXT NOT NULL, `verifiedTrailerViews` INTEGER NOT NULL, `verifiedRetentionPercent` REAL, `verifiedSubscriptionConversionPercent` REAL, `strategicRecommendation` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`intelId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase49_distribution_partners` (`partnerId` TEXT NOT NULL, `partnerCategory` TEXT NOT NULL, `partnerName` TEXT NOT NULL, `contactEmailUsed` TEXT NOT NULL, `proposalPrepared` INTEGER NOT NULL, `proposalSummary` TEXT NOT NULL, `responseStatus` TEXT NOT NULL, `contractSignedByOwner` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`partnerId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase49_premiere_approval_gates` (`gateId` TEXT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `hindiExplanation` TEXT NOT NULL, `estimatedCostInr` REAL NOT NULL, `requestedBy` TEXT NOT NULL, `status` TEXT NOT NULL, `ownerDecisionNote` TEXT, `createdAt` INTEGER NOT NULL, `resolvedAt` INTEGER, PRIMARY KEY(`gateId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase49_premiere_control` (`configId` TEXT NOT NULL, `companyName` TEXT NOT NULL, `ottPlatformName` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `officialContactEmail` TEXT NOT NULL, `defaultTimezone` TEXT NOT NULL, `activeViewerProfileName` TEXT NOT NULL, `selectedAudioLanguage` TEXT NOT NULL, `selectedSubtitleLanguage` TEXT NOT NULL, `watchlistCount` INTEGER NOT NULL, `emergencyReleaseSuspensionActive` INTEGER NOT NULL, `verifiedActualPremiereRevenueInr` REAL NOT NULL, `projectedPremiereRevenueInr` REAL NOT NULL, `totalOneClickPremiereRuns` INTEGER NOT NULL, `lastOneClick12StepReport` TEXT NOT NULL, `lastDailyMarketingReport` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`configId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase49_premiere_audit_logs` (`auditId` TEXT NOT NULL, `actor` TEXT NOT NULL, `category` TEXT NOT NULL, `summary` TEXT NOT NULL, `severity` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`auditId`))""")
            }
        }

        val MIGRATION_30_31 = object : Migration(30, 31) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Phase 50 Supreme Autonomous Global Infrastructure, Technology Development & Resource Acquisition Engine
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase50_resource_intel` (`resourceId` TEXT NOT NULL, `providerCode` TEXT NOT NULL, `categoryCode` TEXT NOT NULL, `providerName` TEXT NOT NULL, `programTitle` TEXT NOT NULL, `officialSourceUrl` TEXT NOT NULL, `actualFreeQuota` TEXT NOT NULL, `eligibilityNote` TEXT NOT NULL, `durationLabel` TEXT NOT NULL, `isLimitedTrial` INTEGER NOT NULL, `usageLimitsNote` TEXT NOT NULL, `geoAvailability` TEXT NOT NULL, `commercialUsePermitted` INTEGER NOT NULL, `termsComplianceNote` TEXT NOT NULL, `securityRatingNote` TEXT NOT NULL, `scalabilityAndFuturePricing` TEXT NOT NULL, `exitMigrationPlan` TEXT NOT NULL, `applicationPrepared` INTEGER NOT NULL, `applicationStatus` TEXT NOT NULL, `accountConnectionStatus` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `expiryReminderDays` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`resourceId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase50_resource_intel_providerCode` ON `phase50_resource_intel` (`providerCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase50_storage_adapters` (`adapterId` TEXT NOT NULL, `adapterCode` TEXT NOT NULL, `providerName` TEXT NOT NULL, `protocolStandard` TEXT NOT NULL, `freeQuotaSummary` TEXT NOT NULL, `estimatedMonthlyCostInr` REAL NOT NULL, `accountConnected` INTEGER NOT NULL, `copyrightUploadAuthorized` INTEGER NOT NULL, `managedBucketsSummary` TEXT NOT NULL, `duplicateFilesDetectedCount` INTEGER NOT NULL, `integrityStatus` TEXT NOT NULL, `backupDrPlanSummary` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`adapterId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase50_storage_adapters_adapterCode` ON `phase50_storage_adapters` (`adapterCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase50_cdn_adapters` (`cdnId` TEXT NOT NULL, `cdnCode` TEXT NOT NULL, `providerName` TEXT NOT NULL, `freeTierSummary` TEXT NOT NULL, `usageLimitNote` TEXT NOT NULL, `estimatedMonthlyCostInr` REAL NOT NULL, `accountConnected` INTEGER NOT NULL, `originProtectionReady` INTEGER NOT NULL, `cachePolicySummary` TEXT NOT NULL, `geoDeliveryStrategy` TEXT NOT NULL, `termsCompliant` INTEGER NOT NULL, `recommendedPrimary` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`cdnId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase50_cdn_adapters_cdnCode` ON `phase50_cdn_adapters` (`cdnCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase50_transcoding_jobs` (`jobId` TEXT NOT NULL, `assetTitle` TEXT NOT NULL, `sourceResolution` TEXT NOT NULL, `sourceSupportsHdr` INTEGER NOT NULL, `pipelineSupports4kHdr` INTEGER NOT NULL, `playbackSupports4kHdr` INTEGER NOT NULL, `claimed4kHdrOutput` INTEGER NOT NULL, `targetCodecsCsv` TEXT NOT NULL, `abrLadderSummary` TEXT NOT NULL, `openSourceToolingNote` TEXT NOT NULL, `subtitlesAndAudioIntegrated` INTEGER NOT NULL, `thumbnailsGenerated` INTEGER NOT NULL, `qcValidated` INTEGER NOT NULL, `computeTarget` TEXT NOT NULL, `queueStatus` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`jobId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase50_smart_tv_builds` (`buildId` TEXT NOT NULL, `platformCode` TEXT NOT NULL, `platformName` TEXT NOT NULL, `featuresChecklistCsv` TEXT NOT NULL, `platformTestsPassed` INTEGER NOT NULL, `developerAccountAuthorized` INTEGER NOT NULL, `publishedToStore` INTEGER NOT NULL, `buildPackageStatus` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `remainingRequirements` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`buildId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase50_smart_tv_builds_platformCode` ON `phase50_smart_tv_builds` (`platformCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase50_rights_partners` (`partnerId` TEXT NOT NULL, `partnerCode` TEXT NOT NULL, `partnerCategory` TEXT NOT NULL, `partnerName` TEXT NOT NULL, `officialContactChannel` TEXT NOT NULL, `territoryCoverage` TEXT NOT NULL, `licensingRequirements` TEXT NOT NULL, `revenueShareComparison` TEXT NOT NULL, `technicalRequirements` TEXT NOT NULL, `riskAndBenefitAnalysis` TEXT NOT NULL, `rightsDocumented` INTEGER NOT NULL, `proposalPrepared` INTEGER NOT NULL, `draftEmailSummary` TEXT NOT NULL, `partnershipStatus` TEXT NOT NULL, `bindingAgreementSignedByOwner` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`partnerId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase50_rights_partners_partnerCode` ON `phase50_rights_partners` (`partnerCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase50_tech_modules` (`moduleId` TEXT NOT NULL, `moduleCode` TEXT NOT NULL, `displayName` TEXT NOT NULL, `capabilitySummary` TEXT NOT NULL, `openSourceLicensesAndAttribution` TEXT NOT NULL, `dependencySecurityStatus` TEXT NOT NULL, `cleanRoomOriginal` INTEGER NOT NULL, `unitTested` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`moduleId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase50_tech_modules_moduleCode` ON `phase50_tech_modules` (`moduleCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase50_cost_controls` (`costId` TEXT NOT NULL, `costLayerCode` TEXT NOT NULL, `displayName` TEXT NOT NULL, `currentPriorityLevel` INTEGER NOT NULL, `ownerMonthlyLimitInr` REAL NOT NULL, `verifiedActualSpendInr` REAL NOT NULL, `nonEssentialWorkloadPaused` INTEGER NOT NULL, `paidPurchaseOwnerApproved` INTEGER NOT NULL, `providerRecommendation` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`costId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase50_cost_controls_costLayerCode` ON `phase50_cost_controls` (`costLayerCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase50_infra_approval_gates` (`gateId` TEXT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `hindiExplanation` TEXT NOT NULL, `estimatedCostInr` REAL NOT NULL, `requestedBy` TEXT NOT NULL, `status` TEXT NOT NULL, `ownerDecisionNote` TEXT, `createdAt` INTEGER NOT NULL, `resolvedAt` INTEGER, PRIMARY KEY(`gateId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase50_infra_control` (`configId` TEXT NOT NULL, `companyName` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `ottPlatformName` TEXT NOT NULL, `officialContactEmail` TEXT NOT NULL, `zeroCostFirstEnforced` INTEGER NOT NULL, `globalMonthlyInfraLimitInr` REAL NOT NULL, `verifiedActualInfraSpendInr` REAL NOT NULL, `emergencyShutdownActive` INTEGER NOT NULL, `nonEssentialWorkloadsPaused` INTEGER NOT NULL, `lastRollbackSnapshotTag` TEXT NOT NULL, `completed14StepCodesCsv` TEXT NOT NULL, `totalOneClickInfraRuns` INTEGER NOT NULL, `safeAutoRecoveriesCount` INTEGER NOT NULL, `last14StepInfraReport` TEXT NOT NULL, `lastOpsHealthSummary` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`configId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase50_infra_audit_logs` (`auditId` TEXT NOT NULL, `actor` TEXT NOT NULL, `category` TEXT NOT NULL, `summary` TEXT NOT NULL, `severity` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`auditId`))""")
            }
        }

        val MIGRATION_31_32 = object : Migration(31, 32) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Phase 51 Supreme Legal Intelligence, Mayavi AI Creative Transformation & Full-Body Character Reconstruction Engine
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase51_legal_knowledge` (`legalId` TEXT NOT NULL, `topicCode` TEXT NOT NULL, `domainCategory` TEXT NOT NULL, `assignedAgentName` TEXT NOT NULL, `lawOrPolicyTitle` TEXT NOT NULL, `applicableJurisdiction` TEXT NOT NULL, `officialSourceUrl` TEXT NOT NULL, `simpleLanguageExplanation` TEXT NOT NULL, `complianceRequirements` TEXT NOT NULL, `potentialRisks` TEXT NOT NULL, `recommendedActions` TEXT NOT NULL, `professionalLegalReviewRequired` INTEGER NOT NULL, `impersonatesLicensedLawyerOrCourt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`legalId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase51_legal_knowledge_topicCode` ON `phase51_legal_knowledge` (`topicCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase51_character_dna` (`characterId` TEXT NOT NULL, `characterCode` TEXT NOT NULL, `displayName` TEXT NOT NULL, `sourceType` TEXT NOT NULL, `facialStructureSpec` TEXT NOT NULL, `hairSpec` TEXT NOT NULL, `bodyProportionsSpec` TEXT NOT NULL, `costumeSpec` TEXT NOT NULL, `ageAppearanceSpec` TEXT NOT NULL, `expressionsSpec` TEXT NOT NULL, `voiceProfileSpec` TEXT NOT NULL, `movementCharacteristicsSpec` TEXT NOT NULL, `visualIdentitySummary` TEXT NOT NULL, `referenceImagesCount` INTEGER NOT NULL, `hasFullBodyReferences` INTEGER NOT NULL, `isRealPersonLikeness` INTEGER NOT NULL, `likenessConsentVerified` INTEGER NOT NULL, `consentRecordRef` TEXT NOT NULL, `rightsOwnershipRecord` TEXT NOT NULL, `sensitiveAttributesInferred` INTEGER NOT NULL, `revokedOrDeleted` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`characterId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase51_character_dna_characterCode` ON `phase51_character_dna` (`characterCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase51_full_body_captures` (`captureId` TEXT NOT NULL, `linkedCharacterId` TEXT, `subjectLabel` TEXT NOT NULL, `cameraSourceType` TEXT NOT NULL, `frontViewCaptured` INTEGER NOT NULL, `sideViewsCaptured` INTEGER NOT NULL, `multiAngleCount` INTEGER NOT NULL, `faceReferenceCaptured` INTEGER NOT NULL, `poseSkeletonDetected` INTEGER NOT NULL, `clothingReferenceCaptured` INTEGER NOT NULL, `lightingAnalysisNote` TEXT NOT NULL, `framingDistanceGuidance` TEXT NOT NULL, `backgroundRemovedReady` INTEGER NOT NULL, `sensitiveAttributesInferred` INTEGER NOT NULL, `reusablePackageReady` INTEGER NOT NULL, `consentConfirmed` INTEGER NOT NULL, `capturedPhotoUri` TEXT, `honestStatus` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`captureId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase51_transformation_projects` (`projectId` TEXT NOT NULL, `projectCode` TEXT NOT NULL, `title` TEXT NOT NULL, `durationSeconds` INTEGER NOT NULL, `is30SecondPilotTest` INTEGER NOT NULL, `originalSourceUri` TEXT NOT NULL, `originalSourcePreservedSeparately` INTEGER NOT NULL, `copyrightOwnershipVerified` INTEGER NOT NULL, `editingAndDistributionPermitted` INTEGER NOT NULL, `concealsUnauthorizedAlterations` INTEGER NOT NULL, `enabledTransformsCsv` TEXT NOT NULL, `selectedReplacementCharacterId` TEXT, `activeCostumePresetCode` TEXT, `activeEnvironmentPresetCode` TEXT, `current14StepIndex` INTEGER NOT NULL, `visualConsistencyQcScore` INTEGER NOT NULL, `audioSyncQcScore` INTEGER NOT NULL, `aiDisclosureLabelApplied` INTEGER NOT NULL, `manipulatedMediaDisclosureText` TEXT NOT NULL, `provenanceMetadataSummary` TEXT NOT NULL, `reversibleHistoryVersion` INTEGER NOT NULL, `lastSnapshotNote` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`projectId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase51_transformation_projects_projectCode` ON `phase51_transformation_projects` (`projectCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase51_scene_transforms` (`sceneTransformId` TEXT NOT NULL, `projectId` TEXT NOT NULL, `sceneNumber` INTEGER NOT NULL, `sceneTitle` TEXT NOT NULL, `timecodeRange` TEXT NOT NULL, `detectedCharactersCsv` TEXT NOT NULL, `trackedIdentityMapSummary` TEXT NOT NULL, `replacedCharacterCode` TEXT, `insertedCharactersCsv` TEXT NOT NULL, `cameraPerspectiveSpec` TEXT NOT NULL, `lightingAndShadowMatchNote` TEXT NOT NULL, `scaleAndPostureMatchNote` TEXT NOT NULL, `costumeOverrideCode` TEXT, `environmentOverrideCode` TEXT, `lipSyncVerified` INTEGER NOT NULL, `continuityScorePercent` INTEGER NOT NULL, `previewGenerated` INTEGER NOT NULL, `directorApproved` INTEGER NOT NULL, `reversibleBackupNote` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`sceneTransformId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase51_costume_env_presets` (`presetId` TEXT NOT NULL, `presetCode` TEXT NOT NULL, `presetType` TEXT NOT NULL, `categoryTag` TEXT NOT NULL, `displayName` TEXT NOT NULL, `visualContinuitySpec` TEXT NOT NULL, `lightingAndTextureNote` TEXT NOT NULL, `scopeMode` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`presetId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase51_costume_env_presets_presetCode` ON `phase51_costume_env_presets` (`presetCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase51_story_sound_transforms` (`soundTransformId` TEXT NOT NULL, `projectId` TEXT NOT NULL, `transformType` TEXT NOT NULL, `title` TEXT NOT NULL, `languageCode` TEXT NOT NULL, `musicLicenseRecord` TEXT NOT NULL, `musicLicenseVerified` INTEGER NOT NULL, `voiceConsentRecord` TEXT NOT NULL, `voiceConsentVerified` INTEGER NOT NULL, `lipSyncAligned` INTEGER NOT NULL, `emotionalToneTag` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`soundTransformId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase51_google_partnerships` (`partnershipId` TEXT NOT NULL, `programCode` TEXT NOT NULL, `programTitle` TEXT NOT NULL, `officialSourceUrl` TEXT NOT NULL, `creditOrBenefitCapNote` TEXT NOT NULL, `eligibilitySummary` TEXT NOT NULL, `includesProposed10PercentShare` INTEGER NOT NULL, `representedAsExistingAgreement` INTEGER NOT NULL, `claimsUnlimitedFreeAccess` INTEGER NOT NULL, `proposalPrepared` INTEGER NOT NULL, `proposalSummary` TEXT NOT NULL, `applicationStatus` TEXT NOT NULL, `ownerApprovedContract` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`partnershipId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase51_google_partnerships_programCode` ON `phase51_google_partnerships` (`programCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase51_play_compliance` (`complianceId` TEXT NOT NULL, `policyCode` TEXT NOT NULL, `policyTitle` TEXT NOT NULL, `requirementSummary` TEXT NOT NULL, `implementedControlSummary` TEXT NOT NULL, `status` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`complianceId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase51_play_compliance_policyCode` ON `phase51_play_compliance` (`policyCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase51_ai_model_providers` (`providerId` TEXT NOT NULL, `pipelineCode` TEXT NOT NULL, `displayName` TEXT NOT NULL, `candidateModelsAndLicenses` TEXT NOT NULL, `gpuRequirementNote` TEXT NOT NULL, `backendConnected` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`providerId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase51_ai_model_providers_pipelineCode` ON `phase51_ai_model_providers` (`pipelineCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase51_approval_gates` (`gateId` TEXT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `hindiExplanation` TEXT NOT NULL, `requestedBy` TEXT NOT NULL, `status` TEXT NOT NULL, `ownerNote` TEXT, `createdAt` INTEGER NOT NULL, `resolvedAt` INTEGER, PRIMARY KEY(`gateId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase51_legal_mayavi_control` (`configId` TEXT NOT NULL, `companyName` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `ottPlatformName` TEXT NOT NULL, `officialContactEmail` TEXT NOT NULL, `aiDisclosureEnforced` INTEGER NOT NULL, `likenessConsentEnforced` INTEGER NOT NULL, `copyrightRightsEnforced` INTEGER NOT NULL, `emergencyShutdownActive` INTEGER NOT NULL, `totalMasterTransformRuns` INTEGER NOT NULL, `totalAbuseReportsLogged` INTEGER NOT NULL, `totalDataDeletionsCompleted` INTEGER NOT NULL, `lastMasterTransformReport` TEXT NOT NULL, `lastLegalComplianceSummary` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`configId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase51_audit_logs` (`auditId` TEXT NOT NULL, `actor` TEXT NOT NULL, `category` TEXT NOT NULL, `summary` TEXT NOT NULL, `severity` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`auditId`))""")
            }
        }

        val MIGRATION_32_33 = object : Migration(32, 33) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Phase 52: Zero-Cost Supreme Genius Autonomous Resource Discovery, Innovation & Self-Managing AI System
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase52_problem_cases` (`problemId` TEXT NOT NULL, `problemCode` TEXT NOT NULL, `title` TEXT NOT NULL, `departmentCode` TEXT NOT NULL, `problemDescription` TEXT NOT NULL, `rootCauseAnalysis` TEXT NOT NULL, `researchedSolutionsSummary` TEXT NOT NULL, `freeAlternativesSummary` TEXT NOT NULL, `openSourceComparisonSummary` TEXT NOT NULL, `independentSolutionDesign` TEXT NOT NULL, `implementationRequirements` TEXT NOT NULL, `prototypeStatus` TEXT NOT NULL, `testVerificationSummary` TEXT NOT NULL, `deploymentPolicyApproved` INTEGER NOT NULL, `monitoringResultSummary` TEXT NOT NULL, `lessonsLearnedSummary` TEXT NOT NULL, `failedApproachesCsv` TEXT NOT NULL, `failureRootCauseInvestigated` INTEGER NOT NULL, `currentStepIndex` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`problemId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase52_problem_cases_problemCode` ON `phase52_problem_cases` (`problemCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase52_free_tech_resources` (`resourceId` TEXT NOT NULL, `resourceCode` TEXT NOT NULL, `domainCategory` TEXT NOT NULL, `resourceName` TEXT NOT NULL, `providerOrProject` TEXT NOT NULL, `officialSourceUrl` TEXT NOT NULL, `licenseType` TEXT NOT NULL, `commercialUsePermitted` INTEGER NOT NULL, `actualQuotaDetails` TEXT NOT NULL, `expiryOrTrialWindow` TEXT NOT NULL, `technicalLimitations` TEXT NOT NULL, `isLimitedTrial` INTEGER NOT NULL, `claimsUnlimitedFreeForTrial` INTEGER NOT NULL, `paidAlternativeComparison` TEXT NOT NULL, `cpuVsGpuNotes` TEXT NOT NULL, `actualVerifiedCostUsd` REAL NOT NULL, `estimatedOperatingCostUsd` REAL NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`resourceId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase52_free_tech_resources_resourceCode` ON `phase52_free_tech_resources` (`resourceCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase52_bikash_free_engines` (`engineId` TEXT NOT NULL, `engineCode` TEXT NOT NULL, `engineName` TEXT NOT NULL, `missionSummary` TEXT NOT NULL, `openSourceStack` TEXT NOT NULL, `dependencyLicenses` TEXT NOT NULL, `securityAuditRecord` TEXT NOT NULL, `commercialUsePermitted` INTEGER NOT NULL, `computeRequirementNote` TEXT NOT NULL, `actualQuotaDetails` TEXT NOT NULL, `technicalLimitations` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`engineId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase52_bikash_free_engines_engineCode` ON `phase52_bikash_free_engines` (`engineCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase52_global_partnerships` (`partnerId` TEXT NOT NULL, `partnerCode` TEXT NOT NULL, `category` TEXT NOT NULL, `organizationName` TEXT NOT NULL, `officialProgramName` TEXT NOT NULL, `officialProgramUrl` TEXT NOT NULL, `eligibilityRequirements` TEXT NOT NULL, `potentialCreditsAndBenefits` TEXT NOT NULL, `companyIntroductionDraft` TEXT NOT NULL, `technicalProposalDraft` TEXT NOT NULL, `commercialProposalDraft` TEXT NOT NULL, `outreachEmailDraft` TEXT NOT NULL, `senderEmail` TEXT NOT NULL, `responseTrackingStatus` TEXT NOT NULL, `offerAnalysisNotes` TEXT NOT NULL, `aiRecommendation` TEXT NOT NULL, `fabricatedAgreement` INTEGER NOT NULL, `unauthorizedContractOrEquityPromised` INTEGER NOT NULL, `requiresOwnerApprovalToSign` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`partnerId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase52_global_partnerships_partnerCode` ON `phase52_global_partnerships` (`partnerCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase52_grant_applications` (`applicationId` TEXT NOT NULL, `applicationCode` TEXT NOT NULL, `programCategory` TEXT NOT NULL, `programName` TEXT NOT NULL, `providerName` TEXT NOT NULL, `verifiedCompanyFactsUsed` TEXT NOT NULL, `fabricatedCompanyInfo` INTEGER NOT NULL, `applicationDateIso` TEXT NOT NULL, `eligibilitySummary` TEXT NOT NULL, `benefitsSummary` TEXT NOT NULL, `approvalStatus` TEXT NOT NULL, `expiryDateIso` TEXT NOT NULL, `creditsAwardedUsd` REAL NOT NULL, `creditsUsedUsd` REAL NOT NULL, `remainingCreditsUsd` REAL NOT NULL, `commercialUsePermitted` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`applicationId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase52_grant_applications_applicationCode` ON `phase52_grant_applications` (`applicationCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase52_infra_level_plans` (`planId` TEXT NOT NULL, `levelNumber` INTEGER NOT NULL, `levelTitle` TEXT NOT NULL, `description` TEXT NOT NULL, `coveredWorkloadsCsv` TEXT NOT NULL, `currentUsagePercent` INTEGER NOT NULL, `autoPauseThresholdPercent` INTEGER NOT NULL, `workloadsAutoPaused` INTEGER NOT NULL, `ownerApprovalRequiredToActivate` INTEGER NOT NULL, `actualVerifiedCostInr` REAL NOT NULL, `estimatedMonthlyCostInr` REAL NOT NULL, `availableFreeQuota` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`planId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase52_infra_level_plans_levelNumber` ON `phase52_infra_level_plans` (`levelNumber`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase52_self_dev_improvements` (`improvementId` TEXT NOT NULL, `improvementCode` TEXT NOT NULL, `auditCategory` TEXT NOT NULL, `title` TEXT NOT NULL, `technicalFinding` TEXT NOT NULL, `proposedIsolatedFix` TEXT NOT NULL, `isolatedTestsPassed` INTEGER NOT NULL, `securityPolicyPassed` INTEGER NOT NULL, `usesDynamicCodeLoading` INTEGER NOT NULL, `rollbackSnapshotTag` TEXT NOT NULL, `ownerApprovalRequiredForProd` INTEGER NOT NULL, `ownerApproved` INTEGER NOT NULL, `rolledBack` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`improvementId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase52_self_dev_improvements_improvementCode` ON `phase52_self_dev_improvements` (`improvementCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase52_department_coords` (`deptCode` TEXT NOT NULL, `departmentName` TEXT NOT NULL, `zeroCostMandate` TEXT NOT NULL, `activeFreeStackSummary` TEXT NOT NULL, `lastOptimizationNote` TEXT NOT NULL, `actualCostInr` REAL NOT NULL, `estimatedSavingsInr` REAL NOT NULL, `honestStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`deptCode`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase52_department_coords_deptCode` ON `phase52_department_coords` (`deptCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase52_task_history` (`taskId` TEXT NOT NULL, `runId` TEXT NOT NULL, `stepNumber` INTEGER NOT NULL, `stepTitle` TEXT NOT NULL, `taskFingerprint` TEXT NOT NULL, `executionResult` TEXT NOT NULL, `status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`taskId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase52_approval_gates` (`gateId` TEXT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `reasonAndRiskSummary` TEXT NOT NULL, `actualCostInr` REAL NOT NULL, `estimatedCostInr` REAL NOT NULL, `freeAlternativeEvaluated` TEXT NOT NULL, `status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`gateId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase52_zerocost_genius_control` (`configId` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `companyName` TEXT NOT NULL, `ottPlatformName` TEXT NOT NULL, `officialBusinessEmail` TEXT NOT NULL, `zeroCostFirstEnforced` INTEGER NOT NULL, `paidSubscriptionLocked` INTEGER NOT NULL, `gpuRentalLocked` INTEGER NOT NULL, `paymentBypassBlocked` INTEGER NOT NULL, `unauthorizedAccountUseBlocked` INTEGER NOT NULL, `autoPauseOnQuotaLimitEnabled` INTEGER NOT NULL, `emergencyShutdownActive` INTEGER NOT NULL, `actualVerifiedCostInr` REAL NOT NULL, `estimatedMonthlyCostInr` REAL NOT NULL, `availableFreeQuotaSummary` TEXT NOT NULL, `totalOneClickRuns` INTEGER NOT NULL, `totalProblemsSolved` INTEGER NOT NULL, `totalUnresolvedProblems` INTEGER NOT NULL, `lastOneClickSummary` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`configId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase52_audit_logs` (`auditId` TEXT NOT NULL, `actor` TEXT NOT NULL, `category` TEXT NOT NULL, `summary` TEXT NOT NULL, `severity` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`auditId`))""")
            }
        }

        val MIGRATION_33_34 = object : Migration(33, 34) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // MAYAVI Supreme Intelligence — Unified Super Crew, Shared Memory, Personal/Family Cinema, Firebase GPU Queue & Digital Agreements
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mayavi_supercrew_departments` (`departmentCode` TEXT NOT NULL, `crewNumber` INTEGER NOT NULL, `displayName` TEXT NOT NULL, `clusterName` TEXT NOT NULL, `mappedExistingRoute` TEXT NOT NULL, `mappedExistingEngine` TEXT NOT NULL, `mandateSummary` TEXT NOT NULL, `activeTasksCount` INTEGER NOT NULL, `completedTasksCount` INTEGER NOT NULL, `revisionRequestsCount` INTEGER NOT NULL, `honestCapabilityStatus` TEXT NOT NULL, `lastDeliverableSummary` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`departmentCode`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_mayavi_supercrew_departments_departmentCode` ON `mayavi_supercrew_departments` (`departmentCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mayavi_supercrew_tasks` (`taskId` TEXT NOT NULL, `projectId` TEXT NOT NULL, `commandCode` TEXT NOT NULL, `departmentCode` TEXT NOT NULL, `dependsOnTaskId` TEXT, `parallelGroup` TEXT NOT NULL, `title` TEXT NOT NULL, `instruction` TEXT NOT NULL, `sharedMemoryKey` TEXT NOT NULL, `status` TEXT NOT NULL, `revisionCount` INTEGER NOT NULL, `revisionRequestedByDept` TEXT, `revisionNote` TEXT, `requiresOwnerApproval` INTEGER NOT NULL, `honestOutputStatus` TEXT NOT NULL, `outputArtifactNote` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`taskId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mayavi_shared_memory` (`memoryId` TEXT NOT NULL, `scopeType` TEXT NOT NULL, `projectOrCompanyId` TEXT NOT NULL, `memoryKey` TEXT NOT NULL, `authorDepartmentCode` TEXT NOT NULL, `title` TEXT NOT NULL, `contentSummary` TEXT NOT NULL, `honestStatus` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`memoryId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_mayavi_shared_memory_memoryKey` ON `mayavi_shared_memory` (`memoryKey`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mayavi_legacy_cinema_projects` (`legacyProjectId` TEXT NOT NULL, `projectCode` TEXT NOT NULL, `title` TEXT NOT NULL, `cinemaMode` TEXT NOT NULL, `captureSourceMode` TEXT NOT NULL, `participantsCsv` TEXT NOT NULL, `allParticipantsConsented` INTEGER NOT NULL, `copyrightRightsVerified` INTEGER NOT NULL, `originalCreatorCredits` TEXT NOT NULL, `originalActorCredits` TEXT NOT NULL, `originalMusicCredits` TEXT NOT NULL, `creditsOnlyRightsDisclaimerAccepted` INTEGER NOT NULL, `aiDisclosureApplied` INTEGER NOT NULL, `linkedCharacterCodesCsv` TEXT NOT NULL, `mediaArtifactVerified` INTEGER NOT NULL, `honestRenderStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`legacyProjectId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_mayavi_legacy_cinema_projects_projectCode` ON `mayavi_legacy_cinema_projects` (`projectCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mayavi_gpu_orchestration_jobs` (`jobId` TEXT NOT NULL, `jobCode` TEXT NOT NULL, `projectId` TEXT NOT NULL, `workloadType` TEXT NOT NULL, `providerAdapterCode` TEXT NOT NULL, `queueStatus` TEXT NOT NULL, `priorityRank` INTEGER NOT NULL, `retryCount` INTEGER NOT NULL, `maxRetries` INTEGER NOT NULL, `isPaidProvider` INTEGER NOT NULL, `estimatedCostInr` REAL NOT NULL, `ownerPaidApprovalGranted` INTEGER NOT NULL, `firebaseOrchestrationNote` TEXT NOT NULL, `outputArtifactVerified` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `lastErrorNote` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`jobId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_mayavi_gpu_orchestration_jobs_jobCode` ON `mayavi_gpu_orchestration_jobs` (`jobCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mayavi_digital_agreements` (`agreementId` TEXT NOT NULL, `agreementCode` TEXT NOT NULL, `partnerName` TEXT NOT NULL, `partnerEmail` TEXT NOT NULL, `agreementType` TEXT NOT NULL, `officialSenderEmail` TEXT NOT NULL, `gmailOAuthStatus` TEXT NOT NULL, `emailDeliveryStatus` TEXT NOT NULL, `eSignatureProviderStatus` TEXT NOT NULL, `eSignatureWorkflowStatus` TEXT NOT NULL, `pdfDraftPath` TEXT, `includesEquityProposal` INTEGER NOT NULL, `proposedEquityPercent` REAL NOT NULL, `legalAndCaReviewCompleted` INTEGER NOT NULL, `ownerWrittenApprovalGranted` INTEGER NOT NULL, `claimsUnlimitedFreeAccess` INTEGER NOT NULL, `honestStatus` TEXT NOT NULL, `termsSummary` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`agreementId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_mayavi_digital_agreements_agreementCode` ON `mayavi_digital_agreements` (`agreementCode`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mayavi_supreme_control` (`configId` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `companyName` TEXT NOT NULL, `ottPlatformName` TEXT NOT NULL, `officialPartnershipEmail` TEXT NOT NULL, `autonomyMode` TEXT NOT NULL, `defaultMonthlyBudgetCapInr` REAL NOT NULL, `paidGpuHardLocked` INTEGER NOT NULL, `autoEquityTransferBlocked` INTEGER NOT NULL, `emergencyStopActive` INTEGER NOT NULL, `totalUnifiedCommandsRun` INTEGER NOT NULL, `lastCommandCode` TEXT NOT NULL, `lastUnifiedReport` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`configId`))""")
            }
        }

        val MIGRATION_34_35 = object : Migration(34, 35) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Tier 3.1 Supreme AI Company Brain — Shared Memory, Autonomous Task Orchestrator, Dept Messaging, Knowledge Graph & Error Recovery
                db.execSQL("""CREATE TABLE IF NOT EXISTS `tier31_company_memory` (`memoryId` TEXT NOT NULL, `projectId` TEXT NOT NULL, `memoryCategory` TEXT NOT NULL, `memoryKey` TEXT NOT NULL, `ownerDepartment` TEXT NOT NULL, `allowedDepartmentsCsv` TEXT NOT NULL, `title` TEXT NOT NULL, `contentJson` TEXT NOT NULL, `version` INTEGER NOT NULL, `previousVersionHash` TEXT, `contentSha256` TEXT NOT NULL, `approvedByOwner` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`memoryId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_tier31_company_memory_projectId_memoryCategory_memoryKey` ON `tier31_company_memory` (`projectId`, `memoryCategory`, `memoryKey`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_tier31_company_memory_projectId` ON `tier31_company_memory` (`projectId`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `tier31_orchestrated_tasks` (`taskId` TEXT NOT NULL, `dedupKey` TEXT NOT NULL, `projectId` TEXT NOT NULL, `title` TEXT NOT NULL, `responsibleDepartment` TEXT NOT NULL, `assignedAgent` TEXT NOT NULL, `inputReferencesJson` TEXT NOT NULL, `dependenciesCsv` TEXT NOT NULL, `priority` INTEGER NOT NULL, `status` TEXT NOT NULL, `retryCount` INTEGER NOT NULL, `maxRetries` INTEGER NOT NULL, `retryBackoffMs` INTEGER NOT NULL, `outputReferencesJson` TEXT NOT NULL, `lastErrorMessage` TEXT, `errorRootCause` TEXT, `requiresOwnerApproval` INTEGER NOT NULL, `ownerApprovalStatus` TEXT NOT NULL, `estimatedCostInr` REAL NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`taskId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_tier31_orchestrated_tasks_projectId_dedupKey` ON `tier31_orchestrated_tasks` (`projectId`, `dedupKey`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_tier31_orchestrated_tasks_projectId_status` ON `tier31_orchestrated_tasks` (`projectId`, `status`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `tier31_department_messages` (`messageId` TEXT NOT NULL, `projectId` TEXT NOT NULL, `fromDepartment` TEXT NOT NULL, `toDepartment` TEXT NOT NULL, `taskId` TEXT, `messageType` TEXT NOT NULL, `approvedInputRefsJson` TEXT NOT NULL, `structuredOutputPayloadJson` TEXT NOT NULL, `acknowledged` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`messageId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_tier31_department_messages_projectId_createdAt` ON `tier31_department_messages` (`projectId`, `createdAt`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `tier31_knowledge_graph_nodes` (`nodeId` TEXT NOT NULL, `projectId` TEXT NOT NULL, `nodeType` TEXT NOT NULL, `refId` TEXT NOT NULL, `label` TEXT NOT NULL, `ownerDepartment` TEXT NOT NULL, `status` TEXT NOT NULL, `lockedFromDeletion` INTEGER NOT NULL, `metadataJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`nodeId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_tier31_knowledge_graph_nodes_projectId_nodeType_refId` ON `tier31_knowledge_graph_nodes` (`projectId`, `nodeType`, `refId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_tier31_knowledge_graph_nodes_projectId` ON `tier31_knowledge_graph_nodes` (`projectId`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `tier31_knowledge_graph_edges` (`edgeId` TEXT NOT NULL, `projectId` TEXT NOT NULL, `fromNodeId` TEXT NOT NULL, `toNodeId` TEXT NOT NULL, `relationType` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`edgeId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_tier31_knowledge_graph_edges_projectId_fromNodeId_toNodeId_relationType` ON `tier31_knowledge_graph_edges` (`projectId`, `fromNodeId`, `toNodeId`, `relationType`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_tier31_knowledge_graph_edges_toNodeId` ON `tier31_knowledge_graph_edges` (`toNodeId`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `tier31_error_recovery_history` (`recoveryId` TEXT NOT NULL, `projectId` TEXT NOT NULL, `taskId` TEXT NOT NULL, `department` TEXT NOT NULL, `capturedError` TEXT NOT NULL, `identifiedCause` TEXT NOT NULL, `actionTaken` TEXT NOT NULL, `attemptNumber` INTEGER NOT NULL, `preservedOutputsJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`recoveryId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_tier31_error_recovery_history_taskId_createdAt` ON `tier31_error_recovery_history` (`taskId`, `createdAt`)""")
            }
        }

        val MIGRATION_35_36 = object : Migration(35, 36) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // MISS U TOO X — Independent 18+ Mature Entertainment OTT Business Division (Strictly Isolated from PaAbXstreem)
                db.execSQL("""CREATE TABLE IF NOT EXISTS `missutoox_division_control` (`controlId` TEXT NOT NULL, `divisionBoundaryId` TEXT NOT NULL, `divisionDisplayName` TEXT NOT NULL, `parentCompanyName` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `autonomyMode` TEXT NOT NULL, `ageGateMinimumYears` INTEGER NOT NULL, `explicitPornographyHardBlocked` INTEGER NOT NULL, `ownerApprovalRequiredForPublish` INTEGER NOT NULL, `ownerApprovalRequiredForFinance` INTEGER NOT NULL, `monthlyBudgetCapInr` REAL NOT NULL, `verifiedActualExpensesInr` REAL NOT NULL, `verifiedActualRevenueInr` REAL NOT NULL, `emergencyStopActive` INTEGER NOT NULL, `streamingCdnStatus` TEXT NOT NULL, `billingGatewayStatus` TEXT NOT NULL, `totalCyclesRun` INTEGER NOT NULL, `lastBriefingHindi` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`controlId`))""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `missutoox_content_library` (`contentId` TEXT NOT NULL, `divisionBoundaryId` TEXT NOT NULL, `sourceStudioProjectId` TEXT NOT NULL, `title` TEXT NOT NULL, `synopsis` TEXT NOT NULL, `formatCode` TEXT NOT NULL, `genre` TEXT NOT NULL, `maturityRating` TEXT NOT NULL, `primaryLanguageCode` TEXT NOT NULL, `multilingualMetadataJson` TEXT NOT NULL, `subtitleLanguagesCsv` TEXT NOT NULL, `authorizedDubbingLanguagesCsv` TEXT NOT NULL, `verifiedMp4Path` TEXT, `mp4Sha256` TEXT, `streamingManifestStatus` TEXT NOT NULL, `qcPassed` INTEGER NOT NULL, `qcScorePercent` REAL NOT NULL, `ageVerificationPassed` INTEGER NOT NULL, `informedConsentPassed` INTEGER NOT NULL, `copyrightVerified` INTEGER NOT NULL, `moderationPassed` INTEGER NOT NULL, `regionalLegalCompliant` INTEGER NOT NULL, `allowedRegionsCsv` TEXT NOT NULL, `blockedRegionsCsv` TEXT NOT NULL, `ownerApprovedForPublish` INTEGER NOT NULL, `releaseStatus` TEXT NOT NULL, `scheduledPremiereUtcIso` TEXT, `publishedAt` INTEGER, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`contentId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_missutoox_content_library_divisionBoundaryId` ON `missutoox_content_library` (`divisionBoundaryId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_missutoox_content_library_sourceStudioProjectId` ON `missutoox_content_library` (`sourceStudioProjectId`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `missutoox_compliance_records` (`complianceId` TEXT NOT NULL, `divisionBoundaryId` TEXT NOT NULL, `contentId` TEXT NOT NULL, `performerName` TEXT NOT NULL, `performerAgeYears` INTEGER NOT NULL, `idVerificationReference` TEXT NOT NULL, `informedConsentSigned` INTEGER NOT NULL, `consentDocumentSha256` TEXT NOT NULL, `copyrightClearanceRef` TEXT NOT NULL, `copyrightVerified` INTEGER NOT NULL, `moderationVerdict` TEXT NOT NULL, `moderationNotes` TEXT NOT NULL, `regionalComplianceSummary` TEXT NOT NULL, `allGatesPassed` INTEGER NOT NULL, `verifiedByActor` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`complianceId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_missutoox_compliance_records_contentId` ON `missutoox_compliance_records` (`contentId`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `missutoox_user_subscriptions` (`accountId` TEXT NOT NULL, `divisionBoundaryId` TEXT NOT NULL, `displayName` TEXT NOT NULL, `verifiedAgeYears` INTEGER NOT NULL, `ageGateVerified18Plus` INTEGER NOT NULL, `planCode` TEXT NOT NULL, `subscriptionStatus` TEXT NOT NULL, `billingProviderStatus` TEXT NOT NULL, `regionCode` TEXT NOT NULL, `preferredLanguageCode` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`accountId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_missutoox_user_subscriptions_divisionBoundaryId` ON `missutoox_user_subscriptions` (`divisionBoundaryId`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `missutoox_release_schedule` (`scheduleId` TEXT NOT NULL, `divisionBoundaryId` TEXT NOT NULL, `contentId` TEXT NOT NULL, `premiereTitle` TEXT NOT NULL, `scheduledUtcIso` TEXT NOT NULL, `targetRegionsCsv` TEXT NOT NULL, `multilingualSubtitlesCsv` TEXT NOT NULL, `authorizedDubsCsv` TEXT NOT NULL, `ownerApproved` INTEGER NOT NULL, `schedulerStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`scheduleId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_missutoox_release_schedule_contentId` ON `missutoox_release_schedule` (`contentId`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `missutoox_analytics_revenue` (`recordId` TEXT NOT NULL, `divisionBoundaryId` TEXT NOT NULL, `contentId` TEXT NOT NULL, `verifiedViews` INTEGER NOT NULL, `completionRatePercent` REAL NOT NULL, `activeSubscribers` INTEGER NOT NULL, `verifiedRevenueInr` REAL NOT NULL, `estimatedCostInr` REAL NOT NULL, `actualCostInr` REAL NOT NULL, `paymentGatewayStatus` TEXT NOT NULL, `campaignChannel` TEXT NOT NULL, `recordedAt` INTEGER NOT NULL, PRIMARY KEY(`recordId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_missutoox_analytics_revenue_contentId` ON `missutoox_analytics_revenue` (`contentId`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `missutoox_department_audit` (`auditId` TEXT NOT NULL, `divisionBoundaryId` TEXT NOT NULL, `departmentCode` TEXT NOT NULL, `actor` TEXT NOT NULL, `actionType` TEXT NOT NULL, `targetId` TEXT, `summary` TEXT NOT NULL, `severity` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`auditId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_missutoox_department_audit_divisionBoundaryId_createdAt` ON `missutoox_department_audit` (`divisionBoundaryId`, `createdAt`)""")
            }
        }

        val MIGRATION_36_37 = object : Migration(36, 37) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `missutoox_takedown_reports` (`reportId` TEXT NOT NULL, `divisionBoundaryId` TEXT NOT NULL, `contentId` TEXT NOT NULL, `reporterIdentifier` TEXT NOT NULL, `reasonCategory` TEXT NOT NULL, `details` TEXT NOT NULL, `status` TEXT NOT NULL, `resolutionNote` TEXT, `createdAt` INTEGER NOT NULL, `resolvedAt` INTEGER, PRIMARY KEY(`reportId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_missutoox_takedown_reports_divisionBoundaryId` ON `missutoox_takedown_reports` (`divisionBoundaryId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_missutoox_takedown_reports_contentId` ON `missutoox_takedown_reports` (`contentId`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `ent_production_orders` (`orderId` TEXT NOT NULL, `linkedStudioProjectId` TEXT, `linkedOttContentId` TEXT, `title` TEXT NOT NULL, `storyConcept` TEXT NOT NULL, `directionNotes` TEXT NOT NULL, `contentCategoryCode` TEXT NOT NULL, `genre` TEXT NOT NULL, `primaryLanguageCode` TEXT NOT NULL, `targetDivision` TEXT NOT NULL, `characterPhotoUrisCsv` TEXT NOT NULL, `characterNamesCsv` TEXT NOT NULL, `photoConsentSha256` TEXT NOT NULL, `likenessRightsVerified` INTEGER NOT NULL, `current28StepNumber` INTEGER NOT NULL, `completed28StepsCsv` TEXT NOT NULL, `targetDurationMinutes` INTEGER NOT NULL, `cadenceType` TEXT NOT NULL, `targetPremiereEpochMs` INTEGER NOT NULL, `adjustedPremiereEpochMs` INTEGER NOT NULL, `rescheduleReason` TEXT, `qc14PassedCount` INTEGER NOT NULL, `qc14ScorePercent` REAL NOT NULL, `finalReleaseLabelUnlocked` INTEGER NOT NULL, `releaseStatus` TEXT NOT NULL, `actualCostInr` REAL NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`orderId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_production_orders_contentCategoryCode` ON `ent_production_orders` (`contentCategoryCode`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_production_orders_targetDivision` ON `ent_production_orders` (`targetDivision`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_production_orders_updatedAt` ON `ent_production_orders` (`updatedAt`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `ent_promo_campaigns` (`campaignId` TEXT NOT NULL, `productionOrderId` TEXT NOT NULL, `movieOrShowTitle` TEXT NOT NULL, `deliverableCode` TEXT NOT NULL, `deliverableTitle` TEXT NOT NULL, `platformCode` TEXT NOT NULL, `languageCode` TEXT NOT NULL, `localizedCaption` TEXT NOT NULL, `hashtagsCsv` TEXT NOT NULL, `isPaidAd` INTEGER NOT NULL, `budgetInr` REAL NOT NULL, `ownerBudgetApproved` INTEGER NOT NULL, `copyrightChecked` INTEGER NOT NULL, `privacyChecked` INTEGER NOT NULL, `ageGateChecked` INTEGER NOT NULL, `adDisclosureChecked` INTEGER NOT NULL, `regionalAdLawChecked` INTEGER NOT NULL, `officialApiConnected` INTEGER NOT NULL, `apiPostConfirmed` INTEGER NOT NULL, `honestDispatchStatus` TEXT NOT NULL, `scheduledPublishEpochMs` INTEGER NOT NULL, `verifiedImpressions` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`campaignId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_promo_campaigns_productionOrderId` ON `ent_promo_campaigns` (`productionOrderId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_promo_campaigns_platformCode` ON `ent_promo_campaigns` (`platformCode`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_promo_campaigns_deliverableCode` ON `ent_promo_campaigns` (`deliverableCode`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `ent_release_calendar` (`entryId` TEXT NOT NULL, `productionOrderId` TEXT NOT NULL, `title` TEXT NOT NULL, `cadenceSlotLabel` TEXT NOT NULL, `milestoneCode` TEXT NOT NULL, `milestoneLabel` TEXT NOT NULL, `plannedEpochMs` INTEGER NOT NULL, `adjustedEpochMs` INTEGER NOT NULL, `timezoneId` TEXT NOT NULL, `blockedByQcOrCapacity` INTEGER NOT NULL, `shiftReason` TEXT, `milestoneStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`entryId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_release_calendar_productionOrderId` ON `ent_release_calendar` (`productionOrderId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_release_calendar_milestoneCode` ON `ent_release_calendar` (`milestoneCode`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_release_calendar_adjustedEpochMs` ON `ent_release_calendar` (`adjustedEpochMs`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `ent_revenue_intelligence` (`recordId` TEXT NOT NULL, `channelCode` TEXT NOT NULL, `channelName` TEXT NOT NULL, `isActivated` INTEGER NOT NULL, `verifiedActualRevenueInr` REAL NOT NULL, `trackedProductionCostInr` REAL NOT NULL, `trackedCampaignCostInr` REAL NOT NULL, `forecastScenarioNote` TEXT NOT NULL, `paymentProviderAdapterStatus` TEXT NOT NULL, `roiStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`recordId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_ent_revenue_intelligence_channelCode` ON `ent_revenue_intelligence` (`channelCode`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `ent_resource_allocations` (`allocationId` TEXT NOT NULL, `productionOrderId` TEXT NOT NULL, `workloadTitle` TEXT NOT NULL, `gpuRequired` INTEGER NOT NULL, `gpuAvailable` INTEGER NOT NULL, `requiredVramMb` INTEGER NOT NULL, `availableVramMb` INTEGER NOT NULL, `storageRequiredMb` INTEGER NOT NULL, `availableStorageMb` INTEGER NOT NULL, `estimatedRenderMinutes` INTEGER NOT NULL, `queueDepth` INTEGER NOT NULL, `budgetCapInr` REAL NOT NULL, `estimatedCostInr` REAL NOT NULL, `activeProviderId` TEXT NOT NULL, `fallbackProviderId` TEXT NOT NULL, `capacityVerdict` TEXT NOT NULL, `explanation` TEXT NOT NULL, `evaluatedAt` INTEGER NOT NULL, PRIMARY KEY(`allocationId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_resource_allocations_productionOrderId` ON `ent_resource_allocations` (`productionOrderId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_resource_allocations_capacityVerdict` ON `ent_resource_allocations` (`capacityVerdict`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `ent_qc14_audits` (`auditId` TEXT NOT NULL, `productionOrderId` TEXT NOT NULL, `title` TEXT NOT NULL, `passedChecksCount` INTEGER NOT NULL, `totalChecksCount` INTEGER NOT NULL, `qcScorePercent` REAL NOT NULL, `failedChecksCsv` TEXT NOT NULL, `reworkDepartmentCodesCsv` TEXT NOT NULL, `finalReleasePermitted` INTEGER NOT NULL, `honestVerdict` TEXT NOT NULL, `remediationSummary` TEXT NOT NULL, `auditedAt` INTEGER NOT NULL, PRIMARY KEY(`auditId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_qc14_audits_productionOrderId` ON `ent_qc14_audits` (`productionOrderId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_qc14_audits_finalReleasePermitted` ON `ent_qc14_audits` (`finalReleasePermitted`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `ent_dept22_dispatches` (`dispatchId` TEXT NOT NULL, `productionOrderId` TEXT NOT NULL, `departmentNumber` INTEGER NOT NULL, `departmentCode` TEXT NOT NULL, `departmentTitle` TEXT NOT NULL, `assignedEngineRoute` TEXT NOT NULL, `dependencyDeptCodesCsv` TEXT NOT NULL, `brainMemoryKey` TEXT NOT NULL, `status` TEXT NOT NULL, `outputSummary` TEXT NOT NULL, `verificationEvidence` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`dispatchId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_dept22_dispatches_productionOrderId` ON `ent_dept22_dispatches` (`productionOrderId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_ent_dept22_dispatches_departmentCode` ON `ent_dept22_dispatches` (`departmentCode`)""")
            }
        }

        val MIGRATION_37_38 = object : Migration(37, 38) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `m31_self_dev_tasks` (`taskId` TEXT NOT NULL, `dedupKey` TEXT NOT NULL, `discoveryCategory` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `affectedModule` TEXT NOT NULL, `priorityScore` INTEGER NOT NULL, `feasibilityScore` INTEGER NOT NULL, `estimatedCostInr` REAL NOT NULL, `riskLevel` TEXT NOT NULL, `ownerActionRequired` INTEGER NOT NULL, `ownerActionReasonHindi` TEXT NOT NULL, `status` TEXT NOT NULL, `retryCount` INTEGER NOT NULL, `maxRetries` INTEGER NOT NULL, `assignedSweAgentCode` TEXT NOT NULL, `branchProposalName` TEXT NOT NULL, `rollbackTag` TEXT NOT NULL, `lastError` TEXT, `verificationEvidence` TEXT NOT NULL, `discoveredAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`taskId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_m31_self_dev_tasks_dedupKey` ON `m31_self_dev_tasks` (`dedupKey`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m31_self_dev_tasks_status` ON `m31_self_dev_tasks` (`status`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m31_self_dev_tasks_priorityScore` ON `m31_self_dev_tasks` (`priorityScore`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `m32_problem_solving_runs` (`runId` TEXT NOT NULL, `taskId` TEXT NOT NULL, `title` TEXT NOT NULL, `currentStep` TEXT NOT NULL, `completedStepsCsv` TEXT NOT NULL, `rootCauseSummary` TEXT NOT NULL, `researchFindings` TEXT NOT NULL, `isolatedBranchName` TEXT NOT NULL, `beforeMetricLabel` TEXT NOT NULL, `beforeMetricValue` REAL NOT NULL, `afterMetricLabel` TEXT NOT NULL, `afterMetricValue` REAL NOT NULL, `regressionTestsPassed` INTEGER NOT NULL, `rolledBackOnFailure` INTEGER NOT NULL, `retryAttempt` INTEGER NOT NULL, `maxRetries` INTEGER NOT NULL, `retryExhausted` INTEGER NOT NULL, `verdictStatus` TEXT NOT NULL, `executionEvidence` TEXT NOT NULL, `startedAt` INTEGER NOT NULL, `completedAt` INTEGER NOT NULL, PRIMARY KEY(`runId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m32_problem_solving_runs_taskId` ON `m32_problem_solving_runs` (`taskId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m32_problem_solving_runs_verdictStatus` ON `m32_problem_solving_runs` (`verdictStatus`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `m33_improvement_records` (`recordId` TEXT NOT NULL, `domainCode` TEXT NOT NULL, `domainTitle` TEXT NOT NULL, `improvementLayer` TEXT NOT NULL, `claimsModelWeightLearning` INTEGER NOT NULL, `targetSystem` TEXT NOT NULL, `kpiName` TEXT NOT NULL, `beforeKpiValue` REAL NOT NULL, `afterKpiValue` REAL NOT NULL, `kpiDelta` REAL NOT NULL, `verificationStatus` TEXT NOT NULL, `evidenceDetail` TEXT NOT NULL, `recordedAt` INTEGER NOT NULL, PRIMARY KEY(`recordId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m33_improvement_records_domainCode` ON `m33_improvement_records` (`domainCode`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m33_improvement_records_recordedAt` ON `m33_improvement_records` (`recordedAt`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `m34_tech_discoveries` (`discoveryId` TEXT NOT NULL, `techKey` TEXT NOT NULL, `category` TEXT NOT NULL, `name` TEXT NOT NULL, `sourceOrLicense` TEXT NOT NULL, `commercialRightsSummary` TEXT NOT NULL, `minVramMb` INTEGER NOT NULL, `estimatedCostInr` REAL NOT NULL, `compatibilityScore` INTEGER NOT NULL, `securityCleared` INTEGER NOT NULL, `adoptionDecision` TEXT NOT NULL, `realityStatus` TEXT NOT NULL, `evidenceNotes` TEXT NOT NULL, `evaluatedAt` INTEGER NOT NULL, PRIMARY KEY(`discoveryId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_m34_tech_discoveries_techKey` ON `m34_tech_discoveries` (`techKey`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m34_tech_discoveries_category` ON `m34_tech_discoveries` (`category`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `m35_resource_snapshots` (`snapshotId` TEXT NOT NULL, `environmentLabel` TEXT NOT NULL, `cpuCoresAvailable` INTEGER NOT NULL, `jvmHeapUsedMb` INTEGER NOT NULL, `jvmHeapMaxMb` INTEGER NOT NULL, `internalStorageFreeMb` INTEGER NOT NULL, `networkOnline` INTEGER NOT NULL, `gpuWorkerConfigured` INTEGER NOT NULL, `gpuHardwareDetected` INTEGER NOT NULL, `gpuVramFreeMb` INTEGER NOT NULL, `workerHealthStatus` TEXT NOT NULL, `actualSpentInr` REAL NOT NULL, `budgetCapInr` REAL NOT NULL, `fallbackRecommendation` TEXT NOT NULL, `capturedAt` INTEGER NOT NULL, PRIMARY KEY(`snapshotId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m35_resource_snapshots_capturedAt` ON `m35_resource_snapshots` (`capturedAt`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `m36_software_eng_agents` (`agentCode` TEXT NOT NULL, `agentNumber` INTEGER NOT NULL, `agentTitle` TEXT NOT NULL, `domainFocus` TEXT NOT NULL, `linkedBrainDepartment` TEXT NOT NULL, `lockedScopeModule` TEXT, `currentTaskId` TEXT, `status` TEXT NOT NULL, `tasksCompletedCount` INTEGER NOT NULL, `sharedMemoryKey` TEXT NOT NULL, `lastActionSummary` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`agentCode`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_m36_software_eng_agents_agentNumber` ON `m36_software_eng_agents` (`agentNumber`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `m41_continuous_cycles` (`cycleId` TEXT NOT NULL, `cycleNumber` INTEGER NOT NULL, `triggerSource` TEXT NOT NULL, `currentStage` TEXT NOT NULL, `completedStagesCsv` TEXT NOT NULL, `problemsDiscoveredCount` INTEGER NOT NULL, `autoRepairsCompletedCount` INTEGER NOT NULL, `autoRepairsRolledBackCount` INTEGER NOT NULL, `ownerActionsPausedCount` INTEGER NOT NULL, `cycleStatus` TEXT NOT NULL, `actualCostInr` REAL NOT NULL, `summaryHindi` TEXT NOT NULL, `startedAt` INTEGER NOT NULL, `finishedAt` INTEGER NOT NULL, PRIMARY KEY(`cycleId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m41_continuous_cycles_cycleNumber` ON `m41_continuous_cycles` (`cycleNumber`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m41_continuous_cycles_startedAt` ON `m41_continuous_cycles` (`startedAt`)""")
            }
        }

        val MIGRATION_38_39 = object : Migration(38, 39) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `m51_cinema_brain_ledgers` (`ledgerId` TEXT NOT NULL, `projectId` TEXT NOT NULL, `title` TEXT NOT NULL, `syncedFacetsCsv` TEXT NOT NULL, `continuityScorePercent` INTEGER NOT NULL, `continuityIssuesJson` TEXT NOT NULL, `sharedMemoryVersion` INTEGER NOT NULL, `realityStatus` TEXT NOT NULL, `evidenceSummary` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`ledgerId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_m51_cinema_brain_ledgers_projectId` ON `m51_cinema_brain_ledgers` (`projectId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m51_cinema_brain_ledgers_updatedAt` ON `m51_cinema_brain_ledgers` (`updatedAt`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `m52_movie_pipeline_runs` (`runId` TEXT NOT NULL, `projectId` TEXT NOT NULL, `title` TEXT NOT NULL, `genre` TEXT NOT NULL, `styleFamily` TEXT NOT NULL, `languageCode` TEXT NOT NULL, `completedStepsCount` INTEGER NOT NULL, `completedStepsCsv` TEXT NOT NULL, `ownerDirectionApproved` INTEGER NOT NULL, `realVideoRendered` INTEGER NOT NULL, `playbackVerified` INTEGER NOT NULL, `completedMovieClaimPermitted` INTEGER NOT NULL, `releaseState` TEXT NOT NULL, `realityStatus` TEXT NOT NULL, `mp4Path` TEXT, `mp4Sha256` TEXT, `honestSummary` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`runId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m52_movie_pipeline_runs_projectId` ON `m52_movie_pipeline_runs` (`projectId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m52_movie_pipeline_runs_releaseState` ON `m52_movie_pipeline_runs` (`releaseState`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m52_movie_pipeline_runs_updatedAt` ON `m52_movie_pipeline_runs` (`updatedAt`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `m54_song_productions` (`songId` TEXT NOT NULL, `title` TEXT NOT NULL, `languageCode` TEXT NOT NULL, `songTypeCode` TEXT NOT NULL, `lyricsSnippet` TEXT NOT NULL, `completedWorkflowsCsv` TEXT NOT NULL, `audioWavPath` TEXT, `audioSha256` TEXT, `commercialLicenseVerified` INTEGER NOT NULL, `voiceCloningAuthorized` INTEGER NOT NULL, `musicVideoStatus` TEXT NOT NULL, `overallStatus` TEXT NOT NULL, `evidenceSummary` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`songId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m54_song_productions_languageCode` ON `m54_song_productions` (`languageCode`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m54_song_productions_createdAt` ON `m54_song_productions` (`createdAt`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `m58_localization_packages` (`packageId` TEXT NOT NULL, `projectId` TEXT NOT NULL, `languageCode` TEXT NOT NULL, `languageName` TEXT NOT NULL, `localizedTitle` TEXT NOT NULL, `localizedDescription` TEXT NOT NULL, `srtContentSample` TEXT NOT NULL, `srtValid` INTEGER NOT NULL, `dubbingScriptReady` INTEGER NOT NULL, `qualityCheckPassed` INTEGER NOT NULL, `regionalRatingCode` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`packageId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m58_localization_packages_projectId` ON `m58_localization_packages` (`projectId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m58_localization_packages_languageCode` ON `m58_localization_packages` (`languageCode`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `m62_qc16_reports` (`reportId` TEXT NOT NULL, `projectId` TEXT NOT NULL, `passedCount` INTEGER NOT NULL, `totalChecks` INTEGER NOT NULL, `failedDimensionsCsv` TEXT NOT NULL, `autoRepairTasksCreated` INTEGER NOT NULL, `releasePermitted` INTEGER NOT NULL, `realityStatus` TEXT NOT NULL, `summary` TEXT NOT NULL, `auditedAt` INTEGER NOT NULL, PRIMARY KEY(`reportId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m62_qc16_reports_projectId` ON `m62_qc16_reports` (`projectId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m62_qc16_reports_auditedAt` ON `m62_qc16_reports` (`auditedAt`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `m64_release_acceptances` (`acceptanceId` TEXT NOT NULL, `projectId` TEXT NOT NULL, `filmTitle` TEXT NOT NULL, `currentState` TEXT NOT NULL, `passedChecksCount` INTEGER NOT NULL, `failedChecksCsv` TEXT NOT NULL, `readyForLiveRelease` INTEGER NOT NULL, `blockerReason` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`acceptanceId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_m64_release_acceptances_projectId` ON `m64_release_acceptances` (`projectId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_m64_release_acceptances_currentState` ON `m64_release_acceptances` (`currentState`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `p66_zero_bug_audits` (`auditId` TEXT NOT NULL, `verifiedCount` INTEGER NOT NULL, `blockedOrPendingCount` INTEGER NOT NULL, `failedCount` INTEGER NOT NULL, `totalDimensions` INTEGER NOT NULL, `criticalBugsOpenCount` INTEGER NOT NULL, `zeroKnownCriticalBugsCertified` INTEGER NOT NULL, `repairTasksCreatedCount` INTEGER NOT NULL, `dimensionStatusesJson` TEXT NOT NULL, `honestScopeNote` TEXT NOT NULL, `auditedAt` INTEGER NOT NULL, PRIMARY KEY(`auditId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_p66_zero_bug_audits_auditedAt` ON `p66_zero_bug_audits` (`auditedAt`)""")
            }
        }

        val MIGRATION_39_40 = object : Migration(39, 40) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase68_treasury_mandates` (`mandateId` TEXT NOT NULL, `budgetMode` TEXT NOT NULL, `mandateActive` INTEGER NOT NULL, `emergencySpendingSuspended` INTEGER NOT NULL, `ownerVerifiedPaymentAccountConfigured` INTEGER NOT NULL, `verifiedPaymentAccountLabel` TEXT NOT NULL, `paymentProviderAutoAuthSupported` INTEGER NOT NULL, `maxSingleTransactionInr` REAL NOT NULL, `dailySpendingLimitInr` REAL NOT NULL, `monthlySpendingLimitInr` REAL NOT NULL, `taxReservePercent` REAL NOT NULL, `refundReservePercent` REAL NOT NULL, `emergencyReservePercent` REAL NOT NULL, `minEmergencyReserveFloorInr` REAL NOT NULL, `approvedCategoriesCsv` TEXT NOT NULL, `approvedMerchantsCsv` TEXT NOT NULL, `revokedAtEpochMs` INTEGER, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`mandateId`))""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase68_procurement_orders` (`procurementId` TEXT NOT NULL, `idempotencyKey` TEXT NOT NULL, `title` TEXT NOT NULL, `categoryCode` TEXT NOT NULL, `selectedVendorId` TEXT NOT NULL, `selectedVendorName` TEXT NOT NULL, `vendorComparisonJson` TEXT NOT NULL, `unitPriceInr` REAL NOT NULL, `quantity` INTEGER NOT NULL, `totalAmountInr` REAL NOT NULL, `expectedValueScore` REAL NOT NULL, `isDuplicateServiceSuspected` INTEGER NOT NULL, `suspiciousFlagged` INTEGER NOT NULL, `suspiciousReason` TEXT NOT NULL, `invoiceRef` TEXT NOT NULL, `invoiceVerified` INTEGER NOT NULL, `paymentProviderId` TEXT NOT NULL, `paymentConfirmationRef` TEXT NOT NULL, `refundStatus` TEXT NOT NULL, `refundAmountInr` REAL NOT NULL, `executionStatus` TEXT NOT NULL, `governanceDecisionReason` TEXT NOT NULL, `ownerGateId` TEXT, `createdAt` INTEGER NOT NULL, `executedAt` INTEGER, PRIMARY KEY(`procurementId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase68_procurement_orders_idempotencyKey` ON `phase68_procurement_orders` (`idempotencyKey`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_phase68_procurement_orders_executionStatus` ON `phase68_procurement_orders` (`executionStatus`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_phase68_procurement_orders_categoryCode` ON `phase68_procurement_orders` (`categoryCode`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase68_expansion_proposals` (`proposalId` TEXT NOT NULL, `areaCode` TEXT NOT NULL, `title` TEXT NOT NULL, `rationale` TEXT NOT NULL, `proposedInvestmentInr` REAL NOT NULL, `necessityScore` INTEGER NOT NULL, `affordabilityPassed` INTEGER NOT NULL, `expectedBenefitSummary` TEXT NOT NULL, `estimatedAnnualReturnInr` REAL NOT NULL, `measuredActualRevenueInr` REAL NOT NULL, `measuredActualRoiPercent` REAL, `riskLevel` TEXT NOT NULL, `lawfulness18PlusVerified` INTEGER NOT NULL, `decisionStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`proposalId`))""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_phase68_expansion_proposals_areaCode` ON `phase68_expansion_proposals` (`areaCode`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_phase68_expansion_proposals_decisionStatus` ON `phase68_expansion_proposals` (`decisionStatus`)""")

                db.execSQL("""CREATE TABLE IF NOT EXISTS `phase68_treasury_audit_logs` (`auditId` TEXT NOT NULL, `actor` TEXT NOT NULL, `eventCategory` TEXT NOT NULL, `amountInr` REAL NOT NULL, `summary` TEXT NOT NULL, `severity` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`auditId`))""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_phase68_treasury_audit_logs_createdAt` ON `phase68_treasury_audit_logs` (`createdAt`)""")
            }
        }

        @Volatile
        private var INSTANCE: CinemaAppDatabase? = null

        fun getDatabase(context: Context): CinemaAppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CinemaAppDatabase::class.java,
                    "adya_cinema_studio.db"
                )
                    .addMigrations(
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15,
                        MIGRATION_15_16,
                        MIGRATION_16_17,
                        MIGRATION_17_18,
                        MIGRATION_18_19,
                        MIGRATION_19_20,
                        MIGRATION_20_21,
                        MIGRATION_21_22,
                        MIGRATION_22_23,
                        MIGRATION_23_24,
                        MIGRATION_24_25,
                        MIGRATION_25_26,
                        MIGRATION_26_27,
                        MIGRATION_27_28,
                        MIGRATION_28_29,
                        MIGRATION_29_30,
                        MIGRATION_30_31,
                        MIGRATION_31_32,
                        MIGRATION_32_33,
                        MIGRATION_33_34,
                        MIGRATION_34_35,
                        MIGRATION_35_36,
                        MIGRATION_36_37,
                        MIGRATION_37_38,
                        MIGRATION_38_39,
                        MIGRATION_39_40
                    )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
