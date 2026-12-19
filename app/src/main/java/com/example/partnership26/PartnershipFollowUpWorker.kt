package com.example.partnership26

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.CinemaAppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PartnershipFollowUpWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val engine = testEngineOverride ?: PartnershipRepositoryAndEngine(
            context = applicationContext,
            database = CinemaAppDatabase.getDatabase(applicationContext)
        )
        runCatching {
            val config = engine.ensureInitialized()
            if (config.isAgentPaused || config.isAllEmailsStopped || config.isEmailAccessRevoked) {
                return@withContext Result.success()
            }
            engine.executeDueFollowUps()
            if (config.trustedEmailBackendUrl.isNotBlank() && config.gmailOAuthStatus == "OAUTH_BACKEND_CONFIGURED") {
                engine.syncLiveInboxFromBackend()
            }
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "phase27_partnership_followup_cycle"

        @Volatile
        internal var testEngineOverride: PartnershipRepositoryAndEngine? = null

        fun enqueueOneTimeCycle(context: Context) {
            val request = OneTimeWorkRequestBuilder<PartnershipFollowUpWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }
    }
}
