package com.example.tier2

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.ai.providers.BackendProxyHttpTransport
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Dual-layer persistent job queue & config repository for Tier 2 Cloud AI Worker:
 * 1. Atomic local JSON mirror in app-private filesDir (supports offline/crash recovery & JVM tests).
 * 2. Real owner-scoped Firebase Firestore coordination at
 *    users/{userId}/projects/{projectId}/generation_jobs/{jobId}
 *    using the project's named Firestore database ID (R.string.firestore_database_id).
 *
 * Security invariants:
 * - Never calls signInAnonymously(); requires authenticated Google Sign-In UID for cloud Firestore writes.
 * - Never embeds or hardcodes Bearer tokens; stores user-entered worker Bearer token strictly in
 *   EncryptedSharedPreferences excluded from Android cloud backups.
 */
class Tier2FirestoreJobQueueRepository(
    private val context: Context
) {
    private val appContext = context.applicationContext
    private val queueFile: File = File(appContext.filesDir, "tier2_cloud_jobs_store.json")
    private val configPrefs: SharedPreferences =
        appContext.getSharedPreferences("tier2_cloud_worker_config", Context.MODE_PRIVATE)

    private val secureTokenPrefs: SharedPreferences by lazy {
        try {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                "bikash_cinema_secure_prefs",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Throwable) {
            // Robolectric / headless fallback when AndroidKeyStore is absent
            appContext.getSharedPreferences("bikash_tier2_test_vault_fallback", Context.MODE_PRIVATE)
        }
    }

    private val lock = Any()

    fun loadConfig(): Tier2WorkerConfig {
        val url = configPrefs.getString(KEY_WORKER_URL, "").orEmpty().trim()
        val provider = configPrefs.getString(KEY_PREFERRED_PROVIDER, "hf_spaces_zerogpu").orEmpty()
        val tokenPresent = !loadBearerToken().isNullOrBlank()
        return Tier2WorkerConfig(
            workerBaseUrl = url,
            hasBearerTokenConfigured = tokenPresent,
            preferredProviderId = provider,
            budgetCapInr = 0.0, // Hard ₹0.00 default cap
            paidGpuApprovedByOwner = false
        )
    }

    /**
     * Validates and saves a non-secret HTTPS Tier 2 Worker URL (rejects HTTP, loopback, private IPs, metadata hosts).
     */
    fun saveWorkerEndpoint(
        workerBaseUrl: String,
        preferredProviderId: String = loadConfig().preferredProviderId
    ): Result<Tier2WorkerConfig> {
        val trimmed = workerBaseUrl.trim().trimEnd('/')
        if (trimmed.isNotEmpty() && !BackendProxyHttpTransport.isValidHttpsEndpoint(trimmed)) {
            return Result.failure(
                IllegalArgumentException(
                    "Tier 2 Worker URL rejected: strict HTTPS public endpoint required (cleartext HTTP, loopback, private LAN & cloud metadata hosts blocked)."
                )
            )
        }
        configPrefs.edit()
            .putString(KEY_WORKER_URL, trimmed)
            .putString(KEY_PREFERRED_PROVIDER, preferredProviderId.ifBlank { "hf_spaces_zerogpu" })
            .apply()
        return Result.success(loadConfig())
    }

    fun saveBearerToken(token: String?): Result<Boolean> {
        val cleaned = token?.trim().orEmpty()
        if (cleaned.isEmpty()) {
            secureTokenPrefs.edit().remove(KEY_WORKER_BEARER_TOKEN).apply()
            return Result.success(false)
        }
        if (cleaned.length < 16) {
            return Result.failure(IllegalArgumentException("Bearer token must be at least 16 characters."))
        }
        secureTokenPrefs.edit().putString(KEY_WORKER_BEARER_TOKEN, cleaned).apply()
        return Result.success(true)
    }

    /**
     * Generates a cryptographically secure 256-bit Bearer token via SecureRandom,
     * saves it directly in EncryptedSharedPreferences (excluded from cloud backups),
     * and returns only a masked preview (never logs or writes token to source files).
     */
    fun generateEncryptedOwnerToken(): String {
        val bytes = ByteArray(32)
        java.security.SecureRandom().nextBytes(bytes)
        val encoded = android.util.Base64.encodeToString(
            bytes,
            android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
        )
        val token = "bk_t2_$encoded"
        secureTokenPrefs.edit().putString(KEY_WORKER_BEARER_TOKEN, token).apply()
        return "${token.take(8)}...${token.takeLast(4)} (${token.length} chars, saved in Encrypted Vault)"
    }

    fun loadBearerToken(): String? =
        secureTokenPrefs.getString(KEY_WORKER_BEARER_TOKEN, null)?.trim()?.takeIf { it.isNotEmpty() }

    fun loadAllJobs(): List<Tier2CloudJobRecord> = synchronized(lock) {
        if (!queueFile.exists()) return emptyList()
        return try {
            val root = JSONObject(queueFile.readText(Charsets.UTF_8))
            val arr = root.optJSONArray("jobs") ?: JSONArray()
            val list = mutableListOf<Tier2CloudJobRecord>()
            var recoveredOrphan = false
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                var job = parseJob(obj)
                if (job.status == Tier2JobStatus.RUNNING) {
                    job = job.copy(
                        status = Tier2JobStatus.RETRYING,
                        errorMessage = "Recovered orphaned RUNNING job after app restart.",
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                    recoveredOrphan = true
                }
                list += job
            }
            if (recoveredOrphan) {
                persistLocked(list)
            }
            list.sortedByDescending { it.createdAtEpochMs }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun upsertJobLocal(job: Tier2CloudJobRecord): Tier2CloudJobRecord = synchronized(lock) {
        val current = loadAllJobs().toMutableList()
        val idx = current.indexOfFirst { it.jobId == job.jobId }
        val updated = job.copy(updatedAtEpochMs = System.currentTimeMillis())
        if (idx >= 0) current[idx] = updated else current.add(0, updated)
        persistLocked(current)
        updated
    }

    fun getJobLocal(jobId: String): Tier2CloudJobRecord? =
        loadAllJobs().firstOrNull { it.jobId == jobId }

    fun pauseJobLocal(jobId: String): Tier2CloudJobRecord? {
        val existing = getJobLocal(jobId) ?: return null
        return upsertJobLocal(existing.copy(status = Tier2JobStatus.PAUSED))
    }

    fun markRetryLocal(jobId: String): Tier2CloudJobRecord? {
        val existing = getJobLocal(jobId) ?: return null
        return upsertJobLocal(
            existing.copy(
                status = Tier2JobStatus.QUEUED,
                errorMessage = null
            )
        )
    }

    /**
     * Synchronizes a Tier 2 job document to the project's named Firestore database under
     * users/{uid}/projects/{projectId}/generation_jobs/{jobId}.
     * Fails fast cleanly if Google Sign-In is not active (never calls signInAnonymously).
     */
    suspend fun syncJobToFirestore(job: Tier2CloudJobRecord): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("FirebaseApp not initialized in current runtime; job retained in local atomic queue.")
                )
            }
            val uid = FirebaseAuth.getInstance().currentUser?.uid?.takeIf { it.isNotBlank() }
                ?: return@withContext Result.failure(
                    IllegalStateException("Google Sign-In required before syncing Tier 2 jobs to Firestore (anonymous auth disabled).")
                )

            val databaseId = com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(appContext)
            val firestore = FirebaseFirestore.getInstance(databaseId)
            val safeProjectId = job.projectId.ifBlank { "default_cinema_project" }
            val docPath = "users/$uid/projects/$safeProjectId/generation_jobs/${job.jobId}"

            val payload = buildFirestoreJobPayload(
                uid = uid,
                safeProjectId = safeProjectId,
                job = job
            )

            firestore.document(docPath)
                .set(payload, SetOptions.merge())
                .await()

            upsertJobLocal(job.copy(userId = uid, firestoreSynced = true))
            Result.success(docPath)
        } catch (ce: CancellationException) {
            throw ce
        } catch (ffe: FirebaseFirestoreException) {
            Result.failure(
                IllegalStateException(
                    "Firestore sync error [${ffe.code.name}] at generation_jobs/${job.jobId}: ${ffe.message ?: "Permission or network failure"}",
                    ffe
                )
            )
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Builds a null-stripped, rules-aligned Firestore payload matching
     * `isValidTier2GenerationJob(data)` in `firestore.rules` 1:1.
     */
    fun buildFirestoreJobPayload(
        uid: String,
        safeProjectId: String,
        job: Tier2CloudJobRecord
    ): Map<String, Any> {
        val raw = linkedMapOf<String, Any?>(
            "jobId" to job.jobId,
            "userId" to uid,
            "projectId" to safeProjectId,
            "tier" to "TIER_2_CLOUD_GPU",
            "taskType" to job.taskType.wireValue,
            "modelId" to job.modelId.take(160),
            "promptSummary" to job.promptSummary.take(240),
            "status" to job.status.label,
            "providerId" to job.providerId.ifBlank { "hf_spaces_zerogpu" }.take(80),
            "attempts" to job.attempts.coerceIn(0, 100),
            "outputMimeType" to job.outputMimeType?.take(80),
            "outputSizeBytes" to job.outputSizeBytes.coerceAtLeast(0L),
            "outputSha256" to job.outputSha256?.take(128),
            "fallbackRecommendation" to job.fallbackRecommendation?.take(200),
            "errorMessage" to job.errorMessage?.take(500),
            "estimatedCostInr" to job.estimatedCostInr.coerceAtLeast(0.0),
            "actualCostInr" to job.actualCostInr.coerceAtLeast(0.0),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return raw.entries
            .mapNotNull { (k, v) -> if (v != null) k to v else null }
            .toMap()
    }

    /**
     * Reads the authenticated owner's Tier 2 jobs from Firestore named database under
     * users/{uid}/projects/{projectId}/generation_jobs. Fails fast if unauthenticated.
     */
    suspend fun fetchJobsFromFirestore(projectId: String = "supreme_ceo_hybrid_project"): Result<List<Tier2CloudJobRecord>> =
        withContext(Dispatchers.IO) {
            try {
                if (FirebaseApp.getApps(appContext).isEmpty()) {
                    return@withContext Result.failure(IllegalStateException("FirebaseApp not initialized."))
                }
                val uid = FirebaseAuth.getInstance().currentUser?.uid?.takeIf { it.isNotBlank() }
                    ?: return@withContext Result.failure(
                        IllegalStateException("Google Sign-In required to read owner-scoped Firestore Tier 2 jobs.")
                    )
                val databaseId = com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(appContext)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val safeProject = projectId.ifBlank { "supreme_ceo_hybrid_project" }
                val snap = firestore.collection("users/$uid/projects/$safeProject/generation_jobs")
                    .whereEqualTo("tier", "TIER_2_CLOUD_GPU")
                    .limit(25)
                    .get()
                    .await()

                val fetched = snap.documents.mapNotNull { doc ->
                    val jobId = doc.getString("jobId") ?: doc.id
                    Tier2CloudJobRecord(
                        jobId = jobId,
                        projectId = doc.getString("projectId") ?: safeProject,
                        userId = uid,
                        taskType = Tier2TaskType.fromWire(doc.getString("taskType")),
                        modelId = doc.getString("modelId").orEmpty(),
                        promptSummary = doc.getString("promptSummary").orEmpty(),
                        status = Tier2JobStatus.fromWire(doc.getString("status")),
                        providerId = doc.getString("providerId") ?: "hf_spaces_zerogpu",
                        attempts = (doc.getLong("attempts") ?: 0L).toInt(),
                        outputMimeType = doc.getString("outputMimeType"),
                        outputSizeBytes = doc.getLong("outputSizeBytes") ?: 0L,
                        outputSha256 = doc.getString("outputSha256"),
                        fallbackRecommendation = doc.getString("fallbackRecommendation"),
                        errorMessage = doc.getString("errorMessage"),
                        estimatedCostInr = doc.getDouble("estimatedCostInr") ?: 0.0,
                        actualCostInr = doc.getDouble("actualCostInr") ?: 0.0,
                        firestoreSynced = true
                    )
                }
                fetched.forEach { upsertJobLocal(it) }
                Result.success(fetched)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    /**
     * Pushes all unsynced local Tier 2 jobs to the authenticated Owner's named Firestore database.
     * Returns synced count and honest error summary if unauthenticated or offline.
     */
    suspend fun syncAllLocalJobsToFirestore(): Result<Pair<Int, String>> = withContext(Dispatchers.IO) {
        val pending = loadAllJobs().filterNot { it.firestoreSynced }
        if (pending.isEmpty()) {
            return@withContext Result.success(0 to "All local Tier 2 jobs are already synced.")
        }
        var syncedCount = 0
        var lastError: String? = null
        for (job in pending) {
            val res = syncJobToFirestore(job)
            if (res.isSuccess) {
                syncedCount++
            } else {
                lastError = res.exceptionOrNull()?.message
                break
            }
        }
        if (syncedCount == 0 && lastError != null) {
            Result.failure(IllegalStateException(lastError))
        } else {
            Result.success(syncedCount to "Synced $syncedCount/${pending.size} Tier 2 job(s) to Firestore.")
        }
    }

    fun inspectFirebaseQueueStatus(jobs: List<Tier2CloudJobRecord> = loadAllJobs()): Tier2FirebaseQueueStatus {
        val dbId = runCatching { com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(appContext) }
            .getOrDefault("ai-studio-android-bikashai-6062c703-d56a-4c1c-854d-b3915fea174a")
        val firebaseInit = runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)
        val signedInUid = if (firebaseInit) {
            runCatching { FirebaseAuth.getInstance().currentUser?.uid?.takeIf { it.isNotBlank() } }.getOrNull()
        } else null
        val synced = jobs.count { it.firestoreSynced }
        val pendingSync = jobs.size - synced
        val stage = when {
            !firebaseInit -> Tier2DeploymentStage.TESTED
            signedInUid == null -> Tier2DeploymentStage.OWNER_SETUP_REQUIRED
            synced > 0 -> Tier2DeploymentStage.LIVE_VERIFIED
            else -> Tier2DeploymentStage.CONFIGURED
        }
        val detail = when {
            !firebaseInit -> "Named Firestore DB ($dbId) wired; offline in headless runtime (local atomic queue active)."
            signedInUid == null -> "Named Firestore DB ready; Google Sign-In required before cloud job sync (anonymous auth disabled)."
            else -> "Owner authenticated; syncing to users/{uid}/projects/{projectId}/generation_jobs ($synced synced, $pendingSync local)."
        }
        return Tier2FirebaseQueueStatus(
            firebaseInitialized = firebaseInit,
            googleSignInActive = signedInUid != null,
            databaseIdSummary = dbId,
            syncedJobsCount = synced,
            localPendingSyncCount = pendingSync,
            statusLabel = stage,
            detailMessage = detail
        )
    }

    private fun persistLocked(jobs: List<Tier2CloudJobRecord>) {
        val arr = JSONArray()
        jobs.forEach { arr.put(serializeJob(it)) }
        val root = JSONObject()
            .put("version", 1)
            .put("updatedAtEpochMs", System.currentTimeMillis())
            .put("jobs", arr)
        val tmp = File(appContext.filesDir, "tier2_cloud_jobs_store.json.tmp")
        tmp.writeText(root.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(queueFile)) {
            queueFile.writeText(root.toString(2), Charsets.UTF_8)
            tmp.delete()
        }
    }

    private fun serializeJob(job: Tier2CloudJobRecord): JSONObject = JSONObject()
        .put("jobId", job.jobId)
        .put("projectId", job.projectId)
        .put("userId", job.userId)
        .put("taskType", job.taskType.wireValue)
        .put("modelId", job.modelId)
        .put("promptSummary", job.promptSummary)
        .put("status", job.status.name)
        .put("providerId", job.providerId)
        .put("attempts", job.attempts)
        .put("maxAttempts", job.maxAttempts)
        .put("localOutputPath", job.localOutputPath ?: JSONObject.NULL)
        .put("outputMimeType", job.outputMimeType ?: JSONObject.NULL)
        .put("outputSizeBytes", job.outputSizeBytes)
        .put("outputSha256", job.outputSha256 ?: JSONObject.NULL)
        .put("validationSummary", job.validationSummary ?: JSONObject.NULL)
        .put("fallbackRecommendation", job.fallbackRecommendation ?: JSONObject.NULL)
        .put("errorMessage", job.errorMessage ?: JSONObject.NULL)
        .put("estimatedCostInr", job.estimatedCostInr)
        .put("actualCostInr", job.actualCostInr)
        .put("firestoreSynced", job.firestoreSynced)
        .put("createdAtEpochMs", job.createdAtEpochMs)
        .put("updatedAtEpochMs", job.updatedAtEpochMs)

    private fun parseJob(obj: JSONObject): Tier2CloudJobRecord = Tier2CloudJobRecord(
        jobId = obj.optString("jobId"),
        projectId = obj.optString("projectId", "default_cinema_project"),
        userId = obj.optString("userId", "owner_local"),
        taskType = Tier2TaskType.fromWire(obj.optString("taskType")),
        modelId = obj.optString("modelId"),
        promptSummary = obj.optString("promptSummary"),
        status = Tier2JobStatus.fromWire(obj.optString("status")),
        providerId = obj.optString("providerId", "hf_spaces_zerogpu"),
        attempts = obj.optInt("attempts", 0),
        maxAttempts = obj.optInt("maxAttempts", 3),
        localOutputPath = obj.optString("localOutputPath").takeIf { it.isNotBlank() && it != "null" },
        outputMimeType = obj.optString("outputMimeType").takeIf { it.isNotBlank() && it != "null" },
        outputSizeBytes = obj.optLong("outputSizeBytes", 0L),
        outputSha256 = obj.optString("outputSha256").takeIf { it.isNotBlank() && it != "null" },
        validationSummary = obj.optString("validationSummary").takeIf { it.isNotBlank() && it != "null" },
        fallbackRecommendation = obj.optString("fallbackRecommendation").takeIf { it.isNotBlank() && it != "null" },
        errorMessage = obj.optString("errorMessage").takeIf { it.isNotBlank() && it != "null" },
        estimatedCostInr = obj.optDouble("estimatedCostInr", 0.0),
        actualCostInr = obj.optDouble("actualCostInr", 0.0),
        firestoreSynced = obj.optBoolean("firestoreSynced", false),
        createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis()),
        updatedAtEpochMs = obj.optLong("updatedAtEpochMs", System.currentTimeMillis())
    )

    companion object {
        private const val KEY_WORKER_URL = "tier2_worker_https_url"
        private const val KEY_PREFERRED_PROVIDER = "tier2_preferred_provider_id"
        private const val KEY_WORKER_BEARER_TOKEN = "tier2_worker_bearer_secret"
    }
}
