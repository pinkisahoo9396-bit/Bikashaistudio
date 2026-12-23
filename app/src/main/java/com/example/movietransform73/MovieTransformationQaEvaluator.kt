package com.example.movietransform73

enum class QaCheckStatus { PASS, PENDING_DEVICE_OR_GPU, PENDING_USER_INPUT, BLOCKED }

data class TransformationQaItem(
    val number: Int,
    val name: String,
    val status: QaCheckStatus,
    val evidence: String
)

/**
 * Honest 14-point autonomous QA evaluator for Mission 74 Phase 11.
 * Never claims a step PASSED without real backing data or verification evidence.
 */
object MovieTransformationQaEvaluator {

    fun evaluate(
        project: TransformationProject,
        faceReport: CharacterIntelligenceReport? = null,
        extractedAudioPath: String? = null
    ): List<TransformationQaItem> {
        val safety = MovieTransformationSafetyGate.evaluate(project)
        val hasMovie = project.mediaInfo != null
        val refCount = project.characters.sumOf { it.referencePhotos.size }
        val selectedRoles = project.characters.count { it.referencePhotos.isNotEmpty() || it.appearanceNotes.isNotBlank() }
        val hasMotion = project.motionClips.isNotEmpty()
        val hasVoiceRecorded = project.voiceTracks.any { it.audioFilePath.isNotBlank() }
        val hasDialogueSpec = project.voiceTracks.any { it.dialogueText.isNotBlank() }
        val render = project.latestRender

        return listOf(
            TransformationQaItem(
                1, "Movie Import & Audio Extract",
                if (hasMovie) QaCheckStatus.PASS else QaCheckStatus.PENDING_USER_INPUT,
                if (hasMovie) "MP4 preserved (${project.mediaInfo!!.fileName}, SHA=${project.mediaInfo.sha256.take(10)}…) • AudioExtract=${extractedAudioPath != null}"
                else "Pick an MP4/MOV movie via Gallery Picker or SAF."
            ),
            TransformationQaItem(
                2, "Character & Face Detection",
                when {
                    faceReport != null && faceReport.totalFacesDetected > 0 -> QaCheckStatus.PASS
                    hasMovie && project.scenes.isNotEmpty() -> QaCheckStatus.PENDING_DEVICE_OR_GPU
                    else -> QaCheckStatus.PENDING_USER_INPUT
                },
                faceReport?.note ?: "Run movie & character analysis on Android device."
            ),
            TransformationQaItem(
                3, "Photo Upload (Multi-Angle Refs)",
                if (refCount > 0) QaCheckStatus.PASS else QaCheckStatus.PENDING_USER_INPUT,
                "$refCount authorized reference photo(s) attached."
            ),
            TransformationQaItem(
                4, "Character Selection (5 Roles)",
                if (selectedRoles > 0) QaCheckStatus.PASS else QaCheckStatus.PENDING_USER_INPUT,
                "$selectedRoles role(s) configured independently."
            ),
            TransformationQaItem(
                5, "Full-Body Transformation",
                if (project.vfxConfig.enableFullBodyReplacement && refCount > 0) QaCheckStatus.PENDING_DEVICE_OR_GPU else QaCheckStatus.PENDING_USER_INPUT,
                "Requires free Colab/Kaggle T4 GPU (ControlNet/MimicMotion)."
            ),
            TransformationQaItem(
                6, "CameraX Acting Recording",
                if (hasMotion) QaCheckStatus.PASS else QaCheckStatus.PENDING_DEVICE_OR_GPU,
                if (hasMotion) "${project.motionClips.size} motion clip(s) saved." else "Record acting take via CameraX / Video Capture on real device."
            ),
            TransformationQaItem(
                7, "Motion Transfer Pipeline",
                if (hasMotion) QaCheckStatus.PENDING_DEVICE_OR_GPU else QaCheckStatus.PENDING_USER_INPUT,
                "LivePortrait/MimicMotion executes in Colab T4 notebook."
            ),
            TransformationQaItem(
                8, "Voice Recording (AAC)",
                if (hasVoiceRecorded) QaCheckStatus.PASS else QaCheckStatus.PENDING_DEVICE_OR_GPU,
                if (hasVoiceRecorded) "Recorded AAC voice track attached." else "Record authorized voice via device microphone."
            ),
            TransformationQaItem(
                9, "Dialogue Generation (HI/EN/OR)",
                if (hasDialogueSpec) QaCheckStatus.PASS else QaCheckStatus.PENDING_USER_INPUT,
                if (hasDialogueSpec) "${project.voiceTracks.size} dialogue track(s) configured." else "Add Hindi, English, or Odia dialogue text."
            ),
            TransformationQaItem(
                10, "Neural Lip Synchronization",
                if (project.vfxConfig.enableLipSyncAlignment && project.voiceTracks.isNotEmpty()) QaCheckStatus.PENDING_DEVICE_OR_GPU else QaCheckStatus.PENDING_USER_INPUT,
                "MuseTalk/Wav2Lip alignment runs in Colab T4 notebook."
            ),
            TransformationQaItem(
                11, "Scene Rendering (Media3 Local)",
                if (render != null && render.hasValidMp4Container) QaCheckStatus.PASS else QaCheckStatus.PENDING_DEVICE_OR_GPU,
                if (render != null) "Mode=${render.renderMode}, ${render.fileSizeBytes / 1024} KB" else "Run Media3 Render on Android device."
            ),
            TransformationQaItem(
                12, "MP4 Assembly & Integrity",
                if (render != null && render.hasValidMp4Container && safety.isAllowed) QaCheckStatus.PASS else QaCheckStatus.PENDING_DEVICE_OR_GPU,
                if (render != null) "SHA-256=${render.sha256.take(12)}… • Label=${render.syntheticMediaLabeled}" else "Awaiting rendered MP4."
            ),
            TransformationQaItem(
                13, "Independent Android Playback",
                QaCheckStatus.PENDING_DEVICE_OR_GPU,
                "ExoPlayer playback verification requires a physical Android phone or emulator."
            ),
            TransformationQaItem(
                14, "Scoped Gallery Export",
                if (render?.galleryExportUri != null) QaCheckStatus.PASS else QaCheckStatus.PENDING_DEVICE_OR_GPU,
                render?.galleryExportUri ?: "Export via MediaStore Movies/BikashAIStudio on real Android device."
            )
        )
    }
}
