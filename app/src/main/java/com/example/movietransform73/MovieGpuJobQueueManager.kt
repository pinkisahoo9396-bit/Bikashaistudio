package com.example.movietransform73

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class GpuJobState { QUEUED, RUNNING, CHECKPOINTED, FAILED_RETRYABLE, COMPLETED, BLOCKED_NO_GPU }

data class GpuSceneJobItem(
    val sceneNumber: Int,
    val startMs: Long,
    val endMs: Long,
    val pipelineModels: List<String>,
    val estimatedVramGb: Double,
    val estimatedMinutesT4: Double,
    val state: GpuJobState = GpuJobState.QUEUED,
    val retryCount: Int = 0,
    val maxRetries: Int = 3
)

data class GpuResourcePlan(
    val targetTier: String,
    val peakEstimatedVramGb: Double,
    val fitsFreeColabT4_15Gb: Boolean,
    val totalEstimatedMinutesT4: Double,
    val paidBillingActivated: Boolean = false,
    val gpuAvailableOnDevice: Boolean = false,
    val recommendedAction: String,
    val sceneJobs: List<GpuSceneJobItem>
)

/**
 * Autonomous GPU Capability, VRAM Estimator, Scene Job Queue & Checkpoint Bundle Manager.
 *
 * Strictly enforces INR 0.00 zero-cost cap — never assumes GPU availability and never
 * activates paid billing. Exports a resumable checkpoint manifest + job bundle ZIP
 * compatible with `notebooks/Mission73_MovieTransformation_ZeroCost_T4.ipynb`.
 */
class MovieGpuJobQueueManager(
    private val context: Context? = null
) {

    fun buildGpuPlan(project: TransformationProject): GpuResourcePlan {
        val vfx = project.vfxConfig
        val models = buildList {
            if (vfx.enableFaceReplacement) add("InsightFace/LivePortrait (consented)")
            if (vfx.enableFullBodyReplacement) add("ControlNet + MimicMotion")
            if (vfx.enableCostumeChange || vfx.enableHairStyleChange) add("SDXL Inpainting")
            if (vfx.enableBackgroundReplacement) add("Matting + Wan2.1/SDXL")
            if (vfx.enableLipSyncAlignment) add("MuseTalk/Wav2Lip")
            if (isEmpty()) add("Media3 On-Device Color/Trim Only")
        }

        val width = project.mediaInfo?.width?.takeIf { it > 0 } ?: 1280
        val height = project.mediaInfo?.height?.takeIf { it > 0 } ?: 720
        val resFactor = when {
            width * height >= 3840 * 2160 -> 1.8
            width * height >= 1920 * 1080 -> 1.25
            else -> 1.0
        }

        val baseVram = when {
            vfx.enableFullBodyReplacement || vfx.enableBackgroundReplacement -> 11.5
            vfx.enableCostumeChange || vfx.enableHairStyleChange -> 9.0
            vfx.enableFaceReplacement || vfx.enableLipSyncAlignment -> 6.5
            else -> 1.2
        }
        val estimatedVram = ((baseVram * resFactor) * 10.0).toInt() / 10.0
        val fitsT4 = estimatedVram <= 14.5

        val scenes = if (project.scenes.isNotEmpty()) {
            project.scenes
        } else {
            val dur = project.mediaInfo?.durationMs?.coerceAtLeast(1000L) ?: 10_000L
            listOf(DetectedScene(sceneNumber = 1, title = "Scene 1", startMs = 0L, endMs = dur, confidenceScore = 0.4f, detectionMethod = "SINGLE_CHUNK"))
        }

        val perSecFactor = when {
            vfx.enableFullBodyReplacement -> 0.45
            vfx.enableBackgroundReplacement -> 0.35
            vfx.enableFaceReplacement || vfx.enableLipSyncAlignment -> 0.22
            else -> 0.04
        } * resFactor

        val jobs = scenes.map { s ->
            val sec = (s.durationMs / 1000.0).coerceAtLeast(1.0)
            val mins = ((sec * perSecFactor) * 10.0).toInt().coerceAtLeast(1) / 10.0
            GpuSceneJobItem(
                sceneNumber = s.sceneNumber,
                startMs = s.startMs,
                endMs = s.endMs,
                pipelineModels = models,
                estimatedVramGb = estimatedVram,
                estimatedMinutesT4 = mins,
                state = if (models.first().startsWith("Media3")) GpuJobState.CHECKPOINTED else GpuJobState.BLOCKED_NO_GPU
            )
        }

        val totalMin = ((jobs.sumOf { it.estimatedMinutesT4 }) * 10.0).toInt() / 10.0
        val rec = when {
            models.first().startsWith("Media3") ->
                "All enabled effects run locally on Android via Media3 Transformer (₹0.00)."
            fitsT4 ->
                "Fits free-tier Colab T4 / Kaggle T4x2 (15 GB VRAM). Export job bundle ZIP and run Mission 73/74 notebook."
            else ->
                "Estimated ${estimatedVram} GB VRAM exceeds free T4 (15 GB). Downscale scenes to 720p/1080p before queuing in Colab T4."
        }

        return GpuResourcePlan(
            targetTier = if (models.first().startsWith("Media3")) "ANDROID_LOCAL_MEDIA3" else "FREE_COLAB_OR_KAGGLE_T4",
            peakEstimatedVramGb = estimatedVram,
            fitsFreeColabT4_15Gb = fitsT4,
            totalEstimatedMinutesT4 = totalMin,
            paidBillingActivated = false,
            gpuAvailableOnDevice = false,
            recommendedAction = rec,
            sceneJobs = jobs
        )
    }

    fun retryFailedJob(job: GpuSceneJobItem): GpuSceneJobItem {
        return if (job.retryCount < job.maxRetries) {
            job.copy(state = GpuJobState.QUEUED, retryCount = job.retryCount + 1)
        } else {
            job.copy(state = GpuJobState.FAILED_RETRYABLE)
        }
    }

    fun encodeCheckpointManifest(project: TransformationProject, plan: GpuResourcePlan): String =
        JSONObject().apply {
            put("schema", "bikash_m74_gpu_checkpoint_v1")
            put("projectId", project.projectId)
            put("title", project.title)
            put("costCapInr", 0.0)
            put("paidBillingActivated", false)
            put("targetTier", plan.targetTier)
            put("peakEstimatedVramGb", plan.peakEstimatedVramGb)
            put("fitsFreeColabT4_15Gb", plan.fitsFreeColabT4_15Gb)
            put("syntheticMediaLabelEnabled", project.rightsAttestation.syntheticMediaLabelEnabled)
            put("sourceSha256", project.mediaInfo?.sha256.orEmpty())
            put("sceneJobs", JSONArray().apply {
                plan.sceneJobs.forEach { j ->
                    put(JSONObject().apply {
                        put("sceneNumber", j.sceneNumber)
                        put("startMs", j.startMs)
                        put("endMs", j.endMs)
                        put("estimatedVramGb", j.estimatedVramGb)
                        put("estimatedMinutesT4", j.estimatedMinutesT4)
                        put("state", j.state.name)
                        put("retryCount", j.retryCount)
                        put("models", JSONArray(j.pipelineModels))
                    })
                }
            })
        }.toString(2)

    /**
     * Packages the checkpoint manifest, consent flags, and character/voice specs into a single
     * secret-free ZIP archive ready to upload to Google Colab or Kaggle T4.
     */
    suspend fun exportColabJobBundleZip(project: TransformationProject): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val ctx = context ?: error("Android Context required to write job bundle ZIP.")
                val safety = MovieTransformationSafetyGate.evaluate(project)
                require(safety.isAllowed) { "Safety gate blocked GPU bundle export: ${safety.blockers.first()}" }

                val plan = buildGpuPlan(project)
                val outDir = File(ctx.filesDir, "movie_transformation_studio/gpu_bundles").apply { mkdirs() }
                val zipFile = File(outDir, "m74_job_bundle_${project.projectId}.zip")
                ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                    zos.putNextEntry(ZipEntry("checkpoint_manifest.json"))
                    zos.write(encodeCheckpointManifest(project, plan).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    zos.putNextEntry(ZipEntry("consent_attestation.json"))
                    val consentJson = JSONObject().apply {
                        put("ownsOrLicensedSourceMovie", project.rightsAttestation.ownsOrLicensedSourceMovie)
                        put("rightsholderName", project.rightsAttestation.rightsholderName)
                        put("noDeceptiveImpersonation", project.rightsAttestation.noDeceptiveImpersonationConfirmed)
                        put("noSexualDeepfake", project.rightsAttestation.noSexualDeepfakeConfirmed)
                        put("noMinorIdentityManipulation", project.rightsAttestation.noMinorIdentityManipulationConfirmed)
                        put("syntheticMediaLabel", project.rightsAttestation.syntheticMediaLabelEnabled)
                    }.toString(2)
                    zos.write(consentJson.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    zos.putNextEntry(ZipEntry("voice_and_motion_spec.json"))
                    val vmJson = JSONObject().apply {
                        put("motionClips", JSONArray().apply {
                            project.motionClips.forEach {
                                put(JSONObject().apply {
                                    put("label", it.label)
                                    put("durationMs", it.durationMs)
                                    put("keyframes", it.keyframeCountEstimate)
                                    put("source", it.captureSource)
                                })
                            }
                        })
                        put("voiceTracks", JSONArray().apply {
                            project.voiceTracks.forEach {
                                put(JSONObject().apply {
                                    put("title", it.title)
                                    put("language", it.language.code)
                                    put("emotion", it.emotion.name)
                                    put("dialogueText", it.dialogueText)
                                    put("consentAttested", it.voiceConsentAttested)
                                })
                            }
                        })
                    }.toString(2)
                    zos.write(vmJson.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
                zipFile
            }
        }
}
