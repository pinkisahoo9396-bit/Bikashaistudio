package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * CinemaNotificationManager
 * Manages system & runtime-permission-safe production notifications across all 8 Phase 12 triggers:
 * 1. Generation completed
 * 2. Video generation failed
 * 3. Rendering completed
 * 4. Production paused
 * 5. Provider unavailable
 * 6. Storage warning
 * 7. Credit warning
 * 8. User approval required
 */
class CinemaNotificationManager(private val context: Context) {

    companion object {
        const val CHANNEL_PRODUCTION = "cinema_production_channel"
        const val CHANNEL_BILLING = "cinema_billing_channel"
        const val CHANNEL_SYSTEM = "cinema_system_alerts_channel"
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

            val productionChannel = NotificationChannel(
                CHANNEL_PRODUCTION,
                "Cinema Production & Rendering",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for movie rendering, video synthesis, and AI generation tasks"
            }

            val billingChannel = NotificationChannel(
                CHANNEL_BILLING,
                "Subscription & AI Credits",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts for credit balance warnings, renewals, and invoice receipts"
            }

            val systemChannel = NotificationChannel(
                CHANNEL_SYSTEM,
                "Studio Security, Storage & Approvals",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for storage warnings, provider unavailability, and user approval checkpoints"
            }

            notificationManager?.createNotificationChannel(productionChannel)
            notificationManager?.createNotificationChannel(billingChannel)
            notificationManager?.createNotificationChannel(systemChannel)
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun notifyMovieCompleted(movieTitle: String, resolution: String): Boolean {
        val notification = NotificationCompat.Builder(context, CHANNEL_PRODUCTION)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Cinema Rendering Completed")
            .setContentText("Movie '$movieTitle' is ready at $resolution master format.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        return notifySafe(1001, notification)
    }

    fun notifyGenerationCompleted(title: String, detail: String): Boolean {
        val notification = NotificationCompat.Builder(context, CHANNEL_PRODUCTION)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Generation Completed: $title")
            .setContentText(detail)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        return notifySafe(1003, notification)
    }

    fun notifyVideoGenerationFailed(sceneTitle: String, reason: String): Boolean {
        val notification = NotificationCompat.Builder(context, CHANNEL_PRODUCTION)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("Video Generation Failed")
            .setContentText("Scene '$sceneTitle': $reason.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        return notifySafe(1002, notification)
    }

    fun notifyProductionPaused(projectTitle: String, reason: String): Boolean {
        val notification = NotificationCompat.Builder(context, CHANNEL_SYSTEM)
            .setSmallIcon(android.R.drawable.ic_media_pause)
            .setContentTitle("Production Paused: $projectTitle")
            .setContentText(reason)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        return notifySafe(1004, notification)
    }

    fun notifyProviderUnavailable(providerName: String, reason: String): Boolean {
        val notification = NotificationCompat.Builder(context, CHANNEL_SYSTEM)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("AI Provider Unavailable: $providerName")
            .setContentText(reason)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        return notifySafe(1005, notification)
    }

    fun notifyStorageWarning(usedMb: Long, freeMb: Long): Boolean {
        val notification = NotificationCompat.Builder(context, CHANNEL_SYSTEM)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle("Studio Storage Warning")
            .setContentText("Used ${usedMb} MB in workspace; $freeMb MB free remaining on device.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        return notifySafe(1006, notification)
    }

    fun notifyUserApprovalRequired(operationTitle: String, detail: String): Boolean {
        val notification = NotificationCompat.Builder(context, CHANNEL_SYSTEM)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("User Approval Required: $operationTitle")
            .setContentText(detail)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        return notifySafe(1007, notification)
    }

    fun notifyLowCreditBalance(currentBalance: Int): Boolean {
        val notification = NotificationCompat.Builder(context, CHANNEL_BILLING)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle("Low AI Credits Warning")
            .setContentText("You have $currentBalance credits remaining. Approve carefully before queuing jobs.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        return notifySafe(2001, notification)
    }

    fun notifySubscriptionTierChanged(newTierName: String): Boolean {
        val notification = NotificationCompat.Builder(context, CHANNEL_BILLING)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Plan Updated to $newTierName")
            .setContentText("Your studio allowances and export limits have been updated.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        return notifySafe(2002, notification)
    }

    fun notifyEngineThresholdAlert(
        engineNumber: Int,
        engineName: String,
        message: String,
        isCritical: Boolean
    ): Boolean {
        val prefix = if (isCritical) "CRITICAL Telemetry Alert" else "Telemetry Warning"
        val notification = NotificationCompat.Builder(context, CHANNEL_PRODUCTION)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("$prefix: Engine #$engineNumber ($engineName)")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(
                if (isCritical) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .build()

        return notifySafe(3000 + engineNumber, notification)
    }

    private fun notifySafe(id: Int, notification: android.app.Notification): Boolean {
        return try {
            if (!hasNotificationPermission()) {
                return false
            }
            val manager = NotificationManagerCompat.from(context)
            if (manager.areNotificationsEnabled()) {
                manager.notify(id, notification)
                true
            } else {
                false
            }
        } catch (_: SecurityException) {
            false
        }
    }
}
