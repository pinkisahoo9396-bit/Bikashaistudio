package com.example.missutoox75

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import java.io.File

/**
 * Adaptive Media3 / ExoPlayer streaming manager for MISS U TOO X – XXX International.
 * Handles HTTPS-only URL validation, HLS/DASH/MP4 protocol detection, subtitle attachment,
 * and network-aware health checks without ever emitting fake streaming URLs or mock success.
 */
class XxxInternationalStreamingManager(
    private val context: Context? = null
) {

    fun checkNetworkStatus(): Pair<Boolean, Boolean> {
        val ctx = context ?: return false to false
        return runCatching {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return@runCatching false to false
            val active = cm.activeNetwork ?: return@runCatching false to false
            val caps = cm.getNetworkCapabilities(active) ?: return@runCatching false to false
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val isMetered = cm.isActiveNetworkMetered
            hasInternet to isMetered
        }.getOrDefault(false to false)
    }

    fun evaluateStreamingHealth(
        item: OttCatalogItem?,
        ageGateSession: AgeGateSession,
        privateFilesDirPath: String? = context?.filesDir?.absolutePath
    ): StreamingHealthCheck {
        val (networkAvailable, isMetered) = checkNetworkStatus()
        if (!ageGateSession.isVerified18Plus || !ageGateSession.policyAccepted) {
            return StreamingHealthCheck(
                itemId = item?.itemId,
                statusCode = "BLOCKED_AGE_GATE",
                protocol = OttStreamProtocol.UNSUPPORTED,
                networkAvailable = networkAvailable,
                isMeteredNetwork = isMetered,
                isSecureHttps = false,
                canAttemptExoPlayer = false,
                message = "18+ age verification and policy acceptance required before playback."
            )
        }
        if (item == null) {
            return StreamingHealthCheck(
                itemId = null,
                statusCode = "EMPTY_NO_AUTHORIZED_MEDIA",
                protocol = OttStreamProtocol.UNSUPPORTED,
                networkAvailable = networkAvailable,
                isMeteredNetwork = isMetered,
                isSecureHttps = false,
                canAttemptExoPlayer = false,
                message = "No authorized 18+ media selected. Add verified HTTPS HLS/DASH/MP4 metadata to stream."
            )
        }
        if (item.moderationStatus == ModerationStatus.TAKEN_DOWN || item.moderationStatus == ModerationStatus.REJECTED_POLICY) {
            return StreamingHealthCheck(
                itemId = item.itemId,
                statusCode = "BLOCKED_TAKEDOWN",
                protocol = item.protocol,
                networkAvailable = networkAvailable,
                isMeteredNetwork = isMetered,
                isSecureHttps = false,
                canAttemptExoPlayer = false,
                message = "Playback blocked: item status is ${item.moderationStatus.name}."
            )
        }
        val (urlValid, detectedProtocol) = AdultSeriesComplianceGate.validateStreamUrl(
            url = item.streamUrl,
            privateFilesDirPath = privateFilesDirPath
        )
        if (!urlValid || detectedProtocol == OttStreamProtocol.UNSUPPORTED) {
            return StreamingHealthCheck(
                itemId = item.itemId,
                statusCode = "BLOCKED_UNSAFE_URL",
                protocol = OttStreamProtocol.UNSUPPORTED,
                networkAvailable = networkAvailable,
                isMeteredNetwork = isMetered,
                isSecureHttps = false,
                canAttemptExoPlayer = false,
                message = "Stream URL rejected: only verified HTTPS or app-private local MP4 allowed."
            )
        }
        val isHttps = item.streamUrl.trim().lowercase().startsWith("https://")
        if (isHttps && !networkAvailable) {
            return StreamingHealthCheck(
                itemId = item.itemId,
                statusCode = "OFFLINE_NETWORK_UNAVAILABLE",
                protocol = detectedProtocol,
                networkAvailable = false,
                isMeteredNetwork = false,
                isSecureHttps = true,
                canAttemptExoPlayer = false,
                message = "No active network connection for HTTPS ${detectedProtocol.name} streaming."
            )
        }
        return StreamingHealthCheck(
            itemId = item.itemId,
            statusCode = "READY_FOR_DEVICE_EXOPLAYER",
            protocol = detectedProtocol,
            networkAvailable = networkAvailable,
            isMeteredNetwork = isMetered,
            isSecureHttps = isHttps,
            canAttemptExoPlayer = true,
            message = buildString {
                append("Validated ${detectedProtocol.name} source ready for Media3 ExoPlayer")
                if (isHttps && isMetered) append(" (metered network warning: adaptive bitrate recommended)")
                append(".")
            }
        )
    }

    fun buildMediaItem(item: OttCatalogItem, privateFilesDirPath: String? = context?.filesDir?.absolutePath): MediaItem? {
        val (urlValid, detectedProtocol) = AdultSeriesComplianceGate.validateStreamUrl(
            url = item.streamUrl,
            privateFilesDirPath = privateFilesDirPath
        )
        if (!urlValid) return null

        val uri = when (detectedProtocol) {
            OttStreamProtocol.LOCAL_PRIVATE_MP4 -> Uri.fromFile(File(item.streamUrl.trim()))
            else -> Uri.parse(item.streamUrl.trim())
        }
        val mimeType = when (detectedProtocol) {
            OttStreamProtocol.HLS_M3U8 -> MimeTypes.APPLICATION_M3U8
            OttStreamProtocol.DASH_MPD -> MimeTypes.APPLICATION_MPD
            OttStreamProtocol.PROGRESSIVE_MP4,
            OttStreamProtocol.LOCAL_PRIVATE_MP4 -> MimeTypes.VIDEO_MP4
            OttStreamProtocol.UNSUPPORTED -> return null
        }

        val subtitleConfigs = item.subtitles
            .filter { it.httpsVttUrl.trim().lowercase().startsWith("https://") }
            .map { sub ->
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.httpsVttUrl.trim()))
                    .setMimeType(MimeTypes.TEXT_VTT)
                    .setLanguage(sub.languageCode)
                    .setLabel(sub.label)
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()
            }

        return MediaItem.Builder()
            .setMediaId(item.itemId)
            .setUri(uri)
            .setMimeType(mimeType)
            .setSubtitleConfigurations(subtitleConfigs)
            .build()
    }
}
