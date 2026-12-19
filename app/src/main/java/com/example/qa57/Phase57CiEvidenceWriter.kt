package com.example.qa57

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * PHASE 57.1 — DEBUG-ONLY AUTONOMOUS CLOUD ANDROID EMULATOR CI EVIDENCE BRIDGE.
 *
 * Allows an authorized KVM Android Emulator CI runner (GitHub Actions Job 6) to trigger
 * the real in-app Phase57AutonomousTestLabEngine + 30-second Media3/MediaCodec MP4,
 * ExoPlayer playback, and Scoped MediaStore Gallery export verification via:
 *
 *   adb shell am start -W -n com.aistudio.bikashcinema.kmp/com.example.MainActivity \
 *       --ez com.aistudio.bikashcinema.PHASE57_AUTO_RUN true
 *
 * Strict Security & Honesty Guarantees:
 * - Completely disabled on Release builds (`BuildConfig.DEBUG` check enforced).
 * - Never logs or writes API keys, Bearer tokens, or user credentials.
 * - Never fabricates dummy MP4s or fakes physical-device results.
 * - Atomically writes machine-readable JSON evidence to `filesDir/qa57_ci_evidence.json`
 *   so CI can pull, validate, and archive real execution proof.
 */
object Phase57CiEvidenceWriter {

    const val EXTRA_PHASE57_AUTO_RUN = "com.aistudio.bikashcinema.PHASE57_AUTO_RUN"
    const val CI_EVIDENCE_FILE_NAME = "qa57_ci_evidence.json"
    const val CI_READY_LOG_MARKER = "PHASE57_CI_EVIDENCE_READY"
    private const val LOG_TAG = "Phase57CiLab"

    private val isRunInProgress = AtomicBoolean(false)

    fun shouldTriggerAutoRun(
        intent: Intent?,
        isDebugBuild: Boolean = BuildConfig.DEBUG
    ): Boolean {
        if (!isDebugBuild || intent == null) return false
        return intent.getBooleanExtra(EXTRA_PHASE57_AUTO_RUN, false)
    }

    fun triggerIfAuthorizedDebugIntent(activity: ComponentActivity, intent: Intent?) {
        if (!shouldTriggerAutoRun(intent, BuildConfig.DEBUG)) return
        if (!isRunInProgress.compareAndSet(false, true)) {
            Log.i(LOG_TAG, "Phase 57.1 autonomous CI run already in progress; ignoring duplicate trigger.")
            return
        }

        val appContext = activity.applicationContext
        activity.lifecycleScope.launch(Dispatchers.IO) {
            try {
                Log.i(LOG_TAG, "Starting Phase 57.1 Autonomous Cloud Android Lab verification inside running APK...")
                val engine = Phase57AutonomousTestLabEngine(appContext)
                val snapshot = engine.runFullAutonomousQaLab()
                val outFile = writeEvidenceJson(appContext, snapshot)
                Log.i(
                    LOG_TAG,
                    "$CI_READY_LOG_MARKER runId=${snapshot.runId} " +
                        "env=${snapshot.runtimeEnvironment} " +
                        "mp4=${snapshot.qaMediaPipeline.mp4GenerationStatus.label} " +
                        "exo=${snapshot.qaMediaPipeline.exoPlayerPlaybackStatus.label} " +
                        "gallery=${snapshot.qaMediaPipeline.galleryExportStatus.label} " +
                        "sizeBytes=${snapshot.qaMediaPipeline.actualFileSizeBytes} " +
                        "costInr=${snapshot.actualCostInr} " +
                        "file=${outFile.name}"
                )
            } catch (t: Throwable) {
                Log.e(LOG_TAG, "Phase 57.1 autonomous CI run failed: ${t.javaClass.simpleName}: ${t.message}")
            } finally {
                isRunInProgress.set(false)
            }
        }
    }

    fun writeEvidenceJson(context: Context, snapshot: Phase57SupremeQaSnapshot): File {
        val targetFile = File(context.filesDir, CI_EVIDENCE_FILE_NAME)
        val tmpFile = File(context.filesDir, "$CI_EVIDENCE_FILE_NAME.tmp")
        val jsonText = serializeSnapshotToJson(snapshot).toString(2)
        tmpFile.writeText(jsonText, Charsets.UTF_8)
        if (!tmpFile.renameTo(targetFile)) {
            targetFile.writeText(jsonText, Charsets.UTF_8)
            tmpFile.delete()
        }
        return targetFile
    }

    fun serializeSnapshotToJson(snapshot: Phase57SupremeQaSnapshot): JSONObject {
        val root = JSONObject()
        root.put("schemaVersion", "phase57.1-v1")
        root.put("runId", snapshot.runId)
        root.put("generatedAtIso", snapshot.generatedAtIso)
        root.put("runtimeEnvironment", snapshot.runtimeEnvironment)
        root.put("physicalDeviceActuallyTested", snapshot.physicalDeviceActuallyTested)
        root.put("actualCostInr", snapshot.actualCostInr)
        root.put("budgetCapInr", snapshot.budgetCapInr)

        root.put(
            "counts",
            JSONObject()
                .put("pass", snapshot.passCount)
                .put("liveVerified", snapshot.liveVerifiedCount)
                .put("fail", snapshot.failCount)
                .put("pending", snapshot.pendingCount)
                .put("blocked", snapshot.blockedCount)
                .put("ownerSetupRequired", snapshot.ownerSetupCount)
                .put("simulated", snapshot.simulatedCount)
        )

        root.put(
            "apkArtifact",
            JSONObject()
                .put("applicationId", snapshot.apkArtifact.applicationId)
                .put("versionName", snapshot.apkArtifact.versionName)
                .put("versionCode", snapshot.apkArtifact.versionCode)
                .put("debugApkStatus", snapshot.apkArtifact.debugApkStatus.label)
                .put("releaseApkStatus", snapshot.apkArtifact.releaseApkStatus.label)
                .put("ciWorkflowFile", snapshot.apkArtifact.ciWorkflowFile)
                .put("artifactName", snapshot.apkArtifact.artifactName)
        )

        val media = snapshot.qaMediaPipeline
        root.put(
            "qaMediaPipeline",
            JSONObject()
                .put("qaProjectId", media.qaProjectId)
                .put("qaOutputLabel", media.qaOutputLabel)
                .put("mp4GenerationStatus", media.mp4GenerationStatus.label)
                .put("exoPlayerPlaybackStatus", media.exoPlayerPlaybackStatus.label)
                .put("galleryExportStatus", media.galleryExportStatus.label)
                .put("h264VideoStreamVerified", media.h264VideoStreamVerified)
                .put("aacAudioStreamVerified", media.aacAudioStreamVerified)
                .put("avSyncVerified", media.avSyncVerified)
                .put("validIsoBmffContainer", media.validIsoBmffContainer)
                .put("dummyMp4Fabricated", media.dummyMp4Fabricated)
                .put("actualFilePath", media.actualFilePath ?: JSONObject.NULL)
                .put("actualFileSizeBytes", media.actualFileSizeBytes)
                .put("actualDurationSeconds", media.actualDurationSeconds)
                .put("sha256Checksum", media.sha256Checksum ?: JSONObject.NULL)
                .put("exoPlayerControlsVerified", JSONArray(media.exoPlayerControlsVerified))
                .put("galleryDestinationFolder", media.galleryDestinationFolder)
                .put("galleryContentUri", media.galleryContentUri ?: JSONObject.NULL)
                .put("testEnvironment", media.testEnvironment)
                .put("timestampIso", media.timestampIso)
                .put("evidence", media.evidence)
        )

        val gpu = snapshot.tier2GpuAudit
        root.put(
            "tier2GpuAudit",
            JSONObject()
                .put("overallStatus", gpu.overallStatus.label)
                .put("workerHealthStatus", gpu.workerHealthStatus.label)
                .put("endpointConfigured", gpu.endpointConfigured)
                .put("bearerTokenConfigured", gpu.bearerTokenConfigured)
                .put("httpsAndSsrfValidated", gpu.httpsAndSsrfValidated)
                .put("imageFluxStatus", gpu.imageFluxStatus.label)
                .put("videoLtxWanStatus", gpu.videoLtxWanStatus.label)
                .put("voiceKokoroStatus", gpu.voiceKokoroStatus.label)
                .put("lipSyncMuseTalkStatus", gpu.lipSyncMuseTalkStatus.label)
                .put("sha256BinaryValidationStatus", gpu.sha256BinaryValidationStatus.label)
                .put("retryAndFailureHandlingStatus", gpu.retryAndFailureHandlingStatus.label)
                .put("firestoreQueueSyncStatus", gpu.firestoreQueueSyncStatus.label)
                .put("evidence", gpu.evidence)
        )

        val profilesArr = JSONArray()
        snapshot.deviceLabProfiles.forEach { p ->
            profilesArr.put(
                JSONObject()
                    .put("profileId", p.profileId)
                    .put("displayName", p.displayName)
                    .put("formFactor", p.formFactor)
                    .put("apiLevel", p.apiLevel)
                    .put("resolutionPx", p.resolutionPx)
                    .put("densityDpi", p.densityDpi)
                    .put("orientation", p.orientation)
                    .put("ramMb", p.ramMb)
                    .put("splitScreenMode", p.splitScreenMode)
                    .put("executionTarget", p.executionTarget)
                    .put("status", p.status.label)
            )
        }
        root.put("deviceLabProfiles", profilesArr)

        val domainsArr = JSONArray()
        snapshot.domainCards.forEach { d ->
            domainsArr.put(
                JSONObject()
                    .put("id", d.id)
                    .put("title", d.title)
                    .put("category", d.category)
                    .put("status", d.status.label)
                    .put("summary", d.summary)
                    .put("testEnvironment", d.testEnvironment)
                    .put("timestampIso", d.timestampIso)
                    .put("evidence", d.evidence)
            )
        }
        root.put("domainCards", domainsArr)
        root.put("failedItems", JSONArray(snapshot.failedItems))
        root.put("pendingOrBlockedItems", JSONArray(snapshot.pendingOrBlockedItems))
        root.put("verifiedFixedBugs", JSONArray(snapshot.verifiedFixedBugs))
        return root
    }
}
