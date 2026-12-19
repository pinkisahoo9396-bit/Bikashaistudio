package com.example.orchestrator25

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.ai.CinemaGeminiAiService
import com.example.ai.FirebaseAiLogicPhase22Gateway
import com.example.ai.Phase22MovieIntelligenceWorkflow
import com.example.audio24.HttpsSecureAudioBackendGateway
import com.example.audio24.Phase24AudioProviderManager
import com.example.data.local.CinemaAppDatabase
import com.example.video23.HttpsSecureVideoBackendGateway
import com.example.video23.SecureBackendConfiguration
import com.example.video23.VideoProviderManager
import java.util.UUID

/**
 * Persistent Android WorkManager worker for executing resumable Phase 25 orchestration passes
 * off the main thread.
 *
 * Architectural boundary:
 * - Local Android DAG coordination, Room persistence, and Firebase AI Logic text calls run
 *   safely inside this [CoroutineWorker] on a background dispatcher.
 * - Long-running external cloud video/audio/VFX generation tasks are NEVER executed inline on
 *   the Android main thread; when configured, they dispatch to a trusted HTTPS backend worker.
 */
class Phase25ProductionWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val jobId = inputData.getString(KEY_JOB_ID)?.trim().orEmpty()
        if (jobId.isEmpty()) {
            return Result.failure(
                Data.Builder().putString(KEY_ERROR, "Missing Phase 25 jobId input.").build()
            )
        }

        val orchestrator = testOrchestratorOverride ?: createDefaultOrchestrator(applicationContext)
        return try {
            val updatedJob = orchestrator.runOrchestrationPass(jobId)
            if (updatedJob == null) {
                Result.failure(
                    Data.Builder().putString(KEY_ERROR, "Production job $jobId not found.").build()
                )
            } else {
                Result.success(
                    Data.Builder()
                        .putString(KEY_JOB_ID, updatedJob.jobId)
                        .putString(KEY_OVERALL_STATUS, updatedJob.overallStatus)
                        .putInt(KEY_CURRENT_STEP, updatedJob.currentStepNumber)
                        .build()
                )
            }
        } catch (e: Exception) {
            Result.failure(
                Data.Builder()
                    .putString(KEY_JOB_ID, jobId)
                    .putString(KEY_ERROR, e.localizedMessage ?: e.javaClass.simpleName)
                    .build()
            )
        }
    }

    companion object {
        const val KEY_JOB_ID = "phase25_job_id"
        const val KEY_OVERALL_STATUS = "phase25_overall_status"
        const val KEY_CURRENT_STEP = "phase25_current_step"
        const val KEY_ERROR = "phase25_error"

        @Volatile
        internal var testOrchestratorOverride: Phase25MovieOrchestrator? = null

        fun uniqueWorkName(jobId: String): String = "phase25_movie_orchestrator_$jobId"

        fun enqueueUniqueOrchestrationWork(context: Context, jobId: String): UUID {
            val input = Data.Builder()
                .putString(KEY_JOB_ID, jobId)
                .build()
            val request = OneTimeWorkRequestBuilder<Phase25ProductionWorker>()
                .setInputData(input)
                .addTag("phase25_orchestrator")
                .addTag(uniqueWorkName(jobId))
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                uniqueWorkName(jobId),
                ExistingWorkPolicy.KEEP,
                request
            )
            return request.id
        }

        fun cancelOrchestrationWork(context: Context, jobId: String) {
            runCatching {
                WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName(jobId))
            }
        }

        suspend fun createDefaultOrchestrator(context: Context): Phase25MovieOrchestrator {
            val db = CinemaAppDatabase.getDatabase(context)
            val savedBackend = db.videoBackendConfigDao().getConfig()
            val backendConfig = if (savedBackend != null) {
                SecureBackendConfiguration(
                    backendBaseUrl = savedBackend.backendBaseUrl,
                    requireFirebaseAuth = true,
                    requireAppCheck = true,
                    maxRequestsPerMinute = savedBackend.rateLimitPerMinute
                )
            } else {
                SecureBackendConfiguration()
            }
            if (!com.example.util.CinemaFirebaseInitializer.isRobolectricRuntime()) {
                com.example.util.CinemaFirebaseInitializer.ensureFirebaseAppInitialized(context)
            }
            val videoGateway = HttpsSecureVideoBackendGateway(context = context, initialConfig = backendConfig)
            val audioGateway = HttpsSecureAudioBackendGateway(context = context, initialConfig = backendConfig)
            val geminiGateway = FirebaseAiLogicPhase22Gateway(
                context = context,
                geminiAiService = CinemaGeminiAiService()
            )
            val phase22Workflow = Phase22MovieIntelligenceWorkflow(
                context = context,
                database = db,
                gateway = geminiGateway
            )
            val router = Phase25ProviderRouter(
                context = context,
                geminiGateway = geminiGateway,
                videoProviderManager = VideoProviderManager(backendGateway = videoGateway),
                videoBackendGateway = videoGateway,
                audioProviderManager = Phase24AudioProviderManager.createDefault(context, audioGateway),
                audioBackendGateway = audioGateway
            )
            return Phase25MovieOrchestrator(
                context = context,
                database = db,
                providerRouter = router,
                phase22Workflow = phase22Workflow
            )
        }
    }
}
