package com.example.ecosystem

import android.content.Context
import android.net.Uri
import android.os.StatFs
import com.example.auth.AuthManager
import com.example.billing.SubscriptionCreditManager
import com.example.data.local.*
import com.example.data.models.CreditTransactionType
import com.example.director.IntelligentProviderRouter
import com.example.director.VerifiedProviderStatus
import com.example.service.CinemaNotificationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Phase 12 Modules 7, 8, 9, 10 & 11:
 * - User Account & JSON Project Data Export (Module 7)
 * - User-Scoped Credit Reservation / Confirmation / Refund Ledger (Module 8)
 * - RBAC Admin Telemetry & Enforcement (Module 9)
 * - Persistent Notifications + System Dispatch across all 8 Triggers (Module 10)
 * - Secret Redaction, Input Validation, Rate Limiting & Audit Logging (Module 11)
 */
class AccountCreditSecurityAndNotificationManager(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val authManager: AuthManager,
    private val creditManager: SubscriptionCreditManager,
    private val notificationManager: CinemaNotificationManager,
    private val providerRouter: IntelligentProviderRouter
) {

    private val rateLimitBuckets = ConcurrentHashMap<String, ArrayDeque<Long>>()

    fun currentScopedUserId(): String {
        return authManager.currentUser.value?.uid ?: "user_default_creator"
    }

    fun syncCreditAccountWithAuthSession() {
        creditManager.setActiveUser(authManager.currentUser.value?.uid)
    }

    // ── Module 11: Global Security, Secret Redaction, Validation & Rate Limiting ──────────

    /**
     * Strips sensitive API keys, bearer tokens, and auth credentials from any log or UI string.
     */
    fun redactSecrets(input: String?): String {
        if (input.isNullOrBlank()) return ""
        var clean = input
        clean = clean.replace(Regex("AIza[0-9A-Za-z\\-_]{20,}"), "[REDACTED_GOOGLE_KEY]")
        clean = clean.replace(Regex("sk-[0-9A-Za-z\\-_]{16,}"), "[REDACTED_API_KEY]")
        clean = clean.replace(Regex("Bearer\\s+[0-9A-Za-z._\\-]+", RegexOption.IGNORE_CASE), "Bearer [REDACTED_TOKEN]")
        clean = clean.replace(Regex("(api[_-]?key|token|secret|password)\\s*[:=]\\s*[^\\s,;\"']+", RegexOption.IGNORE_CASE)) {
            "${it.groupValues[1]}=[REDACTED]"
        }
        return clean
    }

    /**
     * Validates and sanitizes user input text cleanly without silently executing unsafe payloads.
     */
    fun validateAndSanitizeInput(
        raw: String,
        fieldName: String,
        minLength: Int = 1,
        maxLength: Int = 2000
    ): Result<String> {
        val cleaned = raw.replace(Regex("[\\u0000-\\u001F&&[^\\n\\r\\t]]"), "").trim()
        if (cleaned.length < minLength) {
            return Result.failure(IllegalArgumentException("$fieldName must be at least $minLength character(s)."))
        }
        if (cleaned.length > maxLength) {
            return Result.failure(IllegalArgumentException("$fieldName exceeds max length of $maxLength characters."))
        }
        return Result.success(cleaned)
    }

    /**
     * Sliding-window rate-limiter protecting expensive AI, job, and admin actions.
     */
    @Synchronized
    fun checkRateLimit(
        bucketKey: String,
        maxRequests: Int = 10,
        windowMs: Long = 60_000L
    ): Boolean {
        val now = System.currentTimeMillis()
        val queue = rateLimitBuckets.getOrPut(bucketKey) { ArrayDeque() }
        while (queue.isNotEmpty() && now - queue.first() > windowMs) {
            queue.removeFirst()
        }
        if (queue.size >= maxRequests) {
            return false
        }
        queue.addLast(now)
        return true
    }

    suspend fun recordAuditLog(
        action: String,
        targetResource: String,
        detail: String,
        outcome: String = "ALLOWED"
    ) = withContext(Dispatchers.IO) {
        val user = authManager.currentUser.value
        val role = when {
            authManager.isAdminUser() -> "ADMIN"
            user != null -> "CREATOR"
            else -> "GUEST"
        }
        database.securityAuditLogDao().insert(
            SecurityAuditLogEntity(
                logId = "audit_" + UUID.randomUUID().toString().take(12),
                userId = currentScopedUserId(),
                actorRole = role,
                action = action,
                targetResource = targetResource,
                sanitizedDetail = redactSecrets(detail),
                outcome = outcome
            )
        )
    }

    fun observeAuditLogs(): Flow<List<SecurityAuditLogEntity>> =
        database.securityAuditLogDao().observeRecentLogs()

    // ── Module 8: Credit Reservation, User Approval Gate, Spend & Refund ─────────────────

    suspend fun reserveCreditsWithConfirmation(
        projectId: String,
        amount: Int,
        actionLabel: String,
        jobId: String,
        userConfirmed: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        syncCreditAccountWithAuthSession()
        val userId = currentScopedUserId()
        if (!checkRateLimit("credit_$userId", maxRequests = 30, windowMs = 60_000L)) {
            recordAuditLog("CREDIT_RESERVE", jobId, "Rate limit exceeded for $actionLabel", "RATE_LIMITED")
            return@withContext Result.failure(IllegalStateException("Rate limit exceeded. Wait a moment before queuing more paid tasks."))
        }
        if (!userConfirmed) {
            notifyUserApprovalRequired(
                projectId = projectId,
                operationTitle = actionLabel,
                detail = "Explicit confirmation required before spending $amount credit(s)."
            )
            recordAuditLog("CREDIT_RESERVE", jobId, "Blocked unconfirmed spend ($amount credits) for $actionLabel", "VALIDATION_ERROR")
            return@withContext Result.failure(IllegalStateException("User confirmation is required before spending $amount credit(s)."))
        }

        val reservedOk = creditManager.reserveCredits(
            amount = amount,
            description = actionLabel,
            relatedJobId = jobId,
            userConfirmed = true
        )
        if (!reservedOk) {
            val err = creditManager.billingError.value ?: "Insufficient unreserved credits"
            notifyCreditWarning(projectId, creditManager.getSpendableBalance())
            recordAuditLog("CREDIT_RESERVE", jobId, err, "ERROR")
            return@withContext Result.failure(IllegalStateException(err))
        }

        database.creditLedgerDao().insertEntry(
            CreditLedgerEntity(
                entryId = "cred_" + UUID.randomUUID().toString().take(12),
                userId = userId,
                projectId = projectId,
                actionType = "RESERVE",
                amount = 0,
                reservedDelta = amount,
                balanceAfter = creditManager.creditAccount.value.balance,
                reservedAfter = creditManager.reservedCredits.value,
                description = "Reserved $amount credits for $actionLabel",
                relatedJobId = jobId,
                userConfirmed = true,
                backendBillingVerified = creditManager.isBillingBackendConfigured
            )
        )
        recordAuditLog("CREDIT_RESERVE", jobId, "Reserved $amount credits for $actionLabel (confirmed)", "ALLOWED")
        Result.success(Unit)
    }

    suspend fun finalizeReservedCredits(
        projectId: String,
        amount: Int,
        type: CreditTransactionType,
        actionLabel: String,
        jobId: String
    ): Boolean = withContext(Dispatchers.IO) {
        syncCreditAccountWithAuthSession()
        val userId = currentScopedUserId()
        val ok = creditManager.commitReservedCredits(
            amount = amount,
            type = type,
            description = actionLabel,
            relatedJobId = jobId
        )
        database.creditLedgerDao().insertEntry(
            CreditLedgerEntity(
                entryId = "cred_" + UUID.randomUUID().toString().take(12),
                userId = userId,
                projectId = projectId,
                actionType = if (ok) "CONSUME" else "RELEASE_RESERVATION",
                amount = if (ok) -amount else 0,
                reservedDelta = -amount,
                balanceAfter = creditManager.creditAccount.value.balance,
                reservedAfter = creditManager.reservedCredits.value,
                description = if (ok) "Consumed $amount credits for $actionLabel" else "Failed commit; released reservation",
                relatedJobId = jobId,
                userConfirmed = true,
                backendBillingVerified = creditManager.isBillingBackendConfigured
            )
        )
        if (creditManager.getSpendableBalance() <= 20) {
            notifyCreditWarning(projectId, creditManager.getSpendableBalance())
        }
        ok
    }

    suspend fun refundOrReleaseFailedJob(
        projectId: String,
        amount: Int,
        jobId: String,
        reason: String,
        wasAlreadyCommitted: Boolean
    ) = withContext(Dispatchers.IO) {
        syncCreditAccountWithAuthSession()
        val userId = currentScopedUserId()
        val safeReason = redactSecrets(reason)
        if (wasAlreadyCommitted && amount > 0) {
            creditManager.refundCredits(amount, "Refund ($jobId): $safeReason", jobId)
        } else if (amount > 0) {
            creditManager.releaseReservedCredits(amount, safeReason)
        }
        database.creditLedgerDao().insertEntry(
            CreditLedgerEntity(
                entryId = "cred_" + UUID.randomUUID().toString().take(12),
                userId = userId,
                projectId = projectId,
                actionType = if (wasAlreadyCommitted) "REFUND" else "RELEASE_RESERVATION",
                amount = if (wasAlreadyCommitted) amount else 0,
                reservedDelta = if (wasAlreadyCommitted) 0 else -amount,
                balanceAfter = creditManager.creditAccount.value.balance,
                reservedAfter = creditManager.reservedCredits.value,
                description = "Failed job recovery ($jobId): $safeReason",
                relatedJobId = jobId,
                userConfirmed = true,
                backendBillingVerified = creditManager.isBillingBackendConfigured
            )
        )
    }

    suspend fun getCreditUsageSummary(): CreditUsageSummary = withContext(Dispatchers.IO) {
        syncCreditAccountWithAuthSession()
        val userId = currentScopedUserId()
        val account = creditManager.creditAccount.value
        val reserved = creditManager.reservedCredits.value
        val sub = creditManager.subscriptionDetails.value
        val entries = database.creditLedgerDao().getForUser(userId)

        val perProject = mutableMapOf<String, Int>()
        entries.filter { it.actionType == "CONSUME" && it.amount < 0 }.forEach { entry ->
            perProject[entry.projectId] = (perProject[entry.projectId] ?: 0) + (-entry.amount)
        }

        CreditUsageSummary(
            userId = userId,
            availableCredits = account.balance,
            spendableCredits = creditManager.getSpendableBalance(),
            usedCredits = account.totalDeducted,
            reservedCredits = reserved,
            refundedCredits = account.totalRefunded,
            tierTitle = sub.tier.title,
            billingBackendConfigured = creditManager.isBillingBackendConfigured,
            billingDisclosure = creditManager.billingDisclosure,
            perProjectSpend = perProject,
            recentEntries = entries
        )
    }

    // ── Module 9: RBAC-Protected Admin Control Telemetry & Actions ───────────────────────

    suspend fun getAdminTelemetrySummary(): AdminTelemetrySummary = withContext(Dispatchers.IO) {
        val isAdmin = authManager.isAdminUser()
        val userId = currentScopedUserId()
        val email = authManager.currentUser.value?.email
        if (!isAdmin) {
            recordAuditLog(
                action = "ADMIN_CONSOLE_READ",
                targetResource = "AdminTelemetrySummary",
                detail = "Non-admin user attempted to read admin metrics.",
                outcome = "DENIED_RBAC"
            )
            return@withContext AdminTelemetrySummary(
                isAuthorizedAdmin = false,
                activeUserId = userId,
                activeUserEmail = email,
                localProjectsCount = 0,
                syncedProjectsCount = 0,
                runningJobsCount = 0,
                failedJobsCount = 0,
                completedJobsCount = 0,
                calculatedFailureRatePercent = 0.0,
                storageUsedBytes = 0L,
                storageFreeBytes = 0L,
                providersReadyCount = 0,
                totalProvidersCount = 0,
                recentAuditErrors = emptyList(),
                multiTenantBackendDisclosure = "Access Denied: Studio Administrator role required."
            )
        }

        val allGenJobs = collectAllGenerationJobsAcrossProjects()
        val running = allGenJobs.count { it.status in setOf("QUEUED", "SUBMITTED", "PROCESSING", "RUNNING") }
        val failed = allGenJobs.count { it.status == "FAILED" }
        val completed = allGenJobs.count { it.status == "COMPLETED" }
        val finished = (failed + completed).coerceAtLeast(1)
        val failRate = if (failed + completed == 0) 0.0 else (failed * 100.0) / finished

        val providerDecisions = providerRouter.inspectAllProviderConnections()
        val readyProviders = providerDecisions.count {
            it.verifiedStatus == VerifiedProviderStatus.VERIFIED_READY ||
                it.verifiedStatus == VerifiedProviderStatus.LOCAL_ON_DEVICE
        }

        val usedBytes = computeDirectoryBytes(context.filesDir)
        val freeBytes = computeFreeStorageBytes()
        val errorLogs = database.securityAuditLogDao().getRecentErrorsAndBlocks()

        val allProjectsList = collectAllLocalProjects()
        val syncedCount = allProjectsList.count { it.isSyncedToFirestore }

        AdminTelemetrySummary(
            isAuthorizedAdmin = true,
            activeUserId = userId,
            activeUserEmail = email,
            localProjectsCount = allProjectsList.size,
            syncedProjectsCount = syncedCount,
            runningJobsCount = running,
            failedJobsCount = failed,
            completedJobsCount = completed,
            calculatedFailureRatePercent = failRate,
            storageUsedBytes = usedBytes,
            storageFreeBytes = freeBytes,
            providersReadyCount = readyProviders,
            totalProvidersCount = providerDecisions.size,
            recentAuditErrors = errorLogs,
            multiTenantBackendDisclosure =
                "Metrics reflect live on-device Room/Storage/Provider telemetry for signed-in admin. Global cross-user server fleet aggregation requires a dedicated Cloud Monitoring backend."
        )
    }

    suspend fun adminAdjustCreditsGuarded(
        newBalance: Int,
        reason: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!authManager.isAdminUser()) {
            recordAuditLog(
                action = "ADMIN_CREDIT_OVERRIDE",
                targetResource = currentScopedUserId(),
                detail = "Blocked unauthorized credit override attempt ($newBalance).",
                outcome = "DENIED_RBAC"
            )
            return@withContext Result.failure(SecurityException("RBAC Denied: Only studio administrators may adjust credit balances."))
        }
        if (newBalance < 0) {
            return@withContext Result.failure(IllegalArgumentException("Balance must be non-negative."))
        }
        val cleanReason = validateAndSanitizeInput(reason, "Audit Reason", minLength = 3, maxLength = 200)
            .getOrElse { return@withContext Result.failure(it) }

        syncCreditAccountWithAuthSession()
        creditManager.adminAdjustCredits(newBalance, cleanReason)
        database.creditLedgerDao().insertEntry(
            CreditLedgerEntity(
                entryId = "adm_" + UUID.randomUUID().toString().take(10),
                userId = currentScopedUserId(),
                projectId = "admin_console",
                actionType = "ADMIN_ADJUST",
                amount = newBalance,
                reservedDelta = 0,
                balanceAfter = creditManager.creditAccount.value.balance,
                reservedAfter = creditManager.reservedCredits.value,
                description = "Admin override ($newBalance): $cleanReason",
                userConfirmed = true,
                backendBillingVerified = false
            )
        )
        recordAuditLog("ADMIN_CREDIT_OVERRIDE", currentScopedUserId(), "Set balance to $newBalance: $cleanReason", "ALLOWED")
        Result.success(Unit)
    }

    // ── Module 10: Persistent Notification Center + System Dispatch (All 8 Triggers) ─────

    fun observeNotifications(): Flow<List<StudioNotificationEntity>> =
        database.studioNotificationDao().observeForUser(currentScopedUserId())

    suspend fun markNotificationRead(notificationId: String) = withContext(Dispatchers.IO) {
        database.studioNotificationDao().markRead(notificationId)
    }

    suspend fun markAllNotificationsRead() = withContext(Dispatchers.IO) {
        database.studioNotificationDao().markAllRead(currentScopedUserId())
    }

    suspend fun emitNotification(
        projectId: String,
        triggerType: String,
        severity: String,
        title: String,
        message: String,
        dispatchSystem: () -> Boolean
    ): StudioNotificationEntity = withContext(Dispatchers.IO) {
        val safeMsg = redactSecrets(message)
        val dispatched = runCatching { dispatchSystem() }.getOrDefault(false)
        val entity = StudioNotificationEntity(
            notificationId = "notif_" + UUID.randomUUID().toString().take(12),
            userId = currentScopedUserId(),
            projectId = projectId,
            triggerType = triggerType,
            severity = severity,
            title = title,
            message = safeMsg,
            isRead = false,
            dispatchedToSystem = dispatched
        )
        database.studioNotificationDao().insert(entity)
        entity
    }

    suspend fun notifyGenerationCompleted(projectId: String, title: String, detail: String) =
        emitNotification(projectId, "GENERATION_COMPLETED", "INFO", "Generation Completed: $title", detail) {
            notificationManager.notifyGenerationCompleted(title, detail)
        }

    suspend fun notifyVideoFailed(projectId: String, sceneTitle: String, reason: String) =
        emitNotification(projectId, "VIDEO_FAILED", "CRITICAL", "Video Generation Failed", "Scene '$sceneTitle': ${redactSecrets(reason)}") {
            notificationManager.notifyVideoGenerationFailed(sceneTitle, redactSecrets(reason))
        }

    suspend fun notifyRenderingCompleted(projectId: String, movieTitle: String, resolution: String) =
        emitNotification(projectId, "RENDERING_COMPLETED", "INFO", "Rendering Completed: $movieTitle", "Exported MP4 master ($resolution).") {
            notificationManager.notifyMovieCompleted(movieTitle, resolution)
        }

    suspend fun notifyProductionPaused(projectId: String, movieTitle: String, reason: String) =
        emitNotification(projectId, "PRODUCTION_PAUSED", "WARNING", "Production Paused: $movieTitle", reason) {
            notificationManager.notifyProductionPaused(movieTitle, reason)
        }

    suspend fun notifyProviderUnavailable(projectId: String, providerName: String, reason: String) =
        emitNotification(projectId, "PROVIDER_UNAVAILABLE", "WARNING", "Provider Unavailable: $providerName", reason) {
            notificationManager.notifyProviderUnavailable(providerName, reason)
        }

    suspend fun notifyStorageWarning(projectId: String, usedMb: Long, freeMb: Long) =
        emitNotification(projectId, "STORAGE_WARNING", "WARNING", "Storage Warning", "Used $usedMb MB in workspace; $freeMb MB free.") {
            notificationManager.notifyStorageWarning(usedMb, freeMb)
        }

    suspend fun notifyCreditWarning(projectId: String, remainingCredits: Int) =
        emitNotification(projectId, "CREDIT_WARNING", "WARNING", "Low Credit Warning", "Only $remainingCredits spendable credits remaining.") {
            notificationManager.notifyLowCreditBalance(remainingCredits)
        }

    suspend fun notifyUserApprovalRequired(projectId: String, operationTitle: String, detail: String) =
        emitNotification(projectId, "USER_APPROVAL_REQUIRED", "WARNING", "Approval Required: $operationTitle", detail) {
            notificationManager.notifyUserApprovalRequired(operationTitle, detail)
        }

    // ── Module 7: Real JSON Project Data Export (with Secret Redaction) ───────────────────

    suspend fun exportUserProjectDataJson(projectId: String): Result<File> = withContext(Dispatchers.IO) {
        return@withContext try {
            val project = database.movieProjectDao().getProjectById(projectId)
            val story = database.storyIntelligenceDao().getStory(projectId)
            val scenes = database.screenplayDao().getScenesDirect(projectId)
            val characters = database.characterDnaDao().getCharactersDirect(projectId)
            val shots = database.storyboardDao().getShotsDirect(projectId)
            val tasks = database.productionTaskDao().getTasksForProject(projectId)
            val ledger = database.creditLedgerDao().getForProject(projectId)

            val root = JSONObject().apply {
                put("exportVersion", "1.0-phase12")
                put("exportedAtEpochMs", System.currentTimeMillis())
                put("userId", currentScopedUserId())
                put("projectId", projectId)
                put("project", JSONObject().apply {
                    put("title", project?.title ?: "Mayaavi Studio Project")
                    put("genre", project?.genre ?: "")
                    put("language", project?.language ?: "")
                    put("durationMinutes", project?.durationMinutes ?: 0)
                    put("visualStyle", project?.visualStyle ?: "")
                    put("status", project?.status ?: "DRAFT")
                })
                put("story", JSONObject().apply {
                    put("logline", story?.logline ?: "")
                    put("synopsis", story?.synopsis ?: "")
                    put("completeStory", story?.completeStory ?: "")
                })
                put("scenesCount", scenes.size)
                put("scenes", JSONArray().apply {
                    scenes.forEach { s ->
                        put(JSONObject().apply {
                            put("sceneNumber", s.sceneNumber)
                            put("title", s.sceneTitle)
                            put("location", s.location)
                            put("timeOfDay", s.timeOfDay)
                            put("action", s.actionDescription)
                        })
                    }
                })
                put("charactersCount", characters.size)
                put("characters", JSONArray().apply {
                    characters.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.characterId)
                            put("name", c.name)
                            put("appearance", c.facialAppearance)
                            put("clothing", c.clothing)
                        })
                    }
                })
                put("shotsCount", shots.size)
                put("tasksCount", tasks.size)
                put("creditLedgerEntries", ledger.size)
            }

            val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, "bikash_project_${projectId.take(24)}_${System.currentTimeMillis()}.json")
            outFile.writeText(redactSecrets(root.toString(2)))
            recordAuditLog("DATA_EXPORT_JSON", projectId, "Exported ${outFile.name} (${outFile.length()} bytes)", "ALLOWED")
            Result.success(outFile)
        } catch (e: Exception) {
            recordAuditLog("DATA_EXPORT_JSON", projectId, "Failed JSON export: ${e.message}", "ERROR")
            Result.failure(e)
        }
    }

    // ── Shared File / Room Helpers ────────────────────────────────────────────────────────

    fun computeDirectoryBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        val stack = ArrayDeque<File>()
        stack.addLast(dir)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            if (current.isFile) {
                total += current.length()
            } else if (current.isDirectory) {
                current.listFiles()?.forEach { child -> stack.addLast(child) }
            }
        }
        return total
    }

    fun computeFreeStorageBytes(): Long {
        return try {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes
        } catch (_: Throwable) {
            0L
        }
    }

    private suspend fun collectAllLocalProjects(): List<MovieProjectEntity> {
        val db = database.openHelper.readableDatabase
        val list = mutableListOf<MovieProjectEntity>()
        db.query("SELECT projectId, title, genre, language, durationMinutes, visualStyle, videoQuality, status, scenesCount, completionPercent, lastEdited, synopsis, director, lastUpdatedTimestamp, isSyncedToFirestore FROM movie_projects").use { c ->
            while (c.moveToNext()) {
                list.add(
                    MovieProjectEntity(
                        projectId = c.getString(0),
                        title = c.getString(1),
                        genre = c.getString(2),
                        language = c.getString(3),
                        durationMinutes = c.getInt(4),
                        visualStyle = c.getString(5),
                        videoQuality = c.getString(6),
                        status = c.getString(7),
                        scenesCount = c.getInt(8),
                        completionPercent = c.getInt(9),
                        lastEdited = c.getString(10),
                        synopsis = c.getString(11),
                        director = c.getString(12),
                        lastUpdatedTimestamp = c.getLong(13),
                        isSyncedToFirestore = c.getInt(14) == 1
                    )
                )
            }
        }
        return list
    }

    private fun collectAllGenerationJobsAcrossProjects(): List<GenerationJobEntity> {
        val db = database.openHelper.readableDatabase
        val list = mutableListOf<GenerationJobEntity>()
        db.query("SELECT jobId, projectId, sceneId, shotId, mediaType, generationMode, providerId, providerName, status, prompt, aspectRatio, resolution, submittedTimestamp, progressPercent FROM generation_jobs").use { c ->
            while (c.moveToNext()) {
                list.add(
                    GenerationJobEntity(
                        jobId = c.getString(0),
                        projectId = c.getString(1),
                        sceneId = c.getString(2),
                        shotId = c.getString(3),
                        mediaType = c.getString(4),
                        generationMode = c.getString(5),
                        providerId = c.getString(6),
                        providerName = c.getString(7),
                        status = c.getString(8),
                        prompt = c.getString(9),
                        negativePrompt = null,
                        characterId = null,
                        characterName = null,
                        referenceImageUri = null,
                        firstFrameUri = null,
                        lastFrameUri = null,
                        aspectRatio = c.getString(10),
                        resolution = c.getString(11),
                        durationSeconds = null,
                        cameraMovement = null,
                        lightingStyle = null,
                        submittedTimestamp = c.getLong(12),
                        completedTimestamp = null,
                        progressPercent = c.getInt(13),
                        errorMessage = null,
                        outputAssetUri = null,
                        outputThumbnailUri = null
                    )
                )
            }
        }
        return list
    }
}
