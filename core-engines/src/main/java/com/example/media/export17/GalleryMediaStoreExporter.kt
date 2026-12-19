package com.example.media.export17

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Abstraction for Android storage permission inspection and saving verified MP4 files
 * into the Android Gallery (Movies/BikashAIStudio).
 */
interface GalleryExporter {
    fun checkStoragePermissionStatus(): StoragePermissionStatus
    suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String): GallerySaveResult
    suspend fun reopenAndVerifyExportedMp4(
        contentUri: String,
        expectedSha256: String? = null
    ): GalleryReopenResult = GalleryReopenResult.Blocked(
        contentUri = contentUri,
        reason = "Gallery URI reopen verification requires real Android MediaStore ContentResolver."
    )
}

/**
 * Google Play Policy compliant Gallery exporter:
 * - API 29+ (Android 10+): Uses Scoped Storage via MediaStore.Video.Media with IS_PENDING atomic writes.
 *   Requires ZERO runtime storage permissions.
 * - API 24-28 (Android 7.0-9): Verifies WRITE_EXTERNAL_STORAGE (declared with maxSdkVersion="28"),
 *   copies to public Movies/BikashAIStudio, and indexes via MediaScannerConnection.
 */
class AndroidGalleryMediaStoreExporter(
    private val context: Context,
    private val sdkIntProvider: () -> Int = { Build.VERSION.SDK_INT }
) : GalleryExporter {

    override fun checkStoragePermissionStatus(): StoragePermissionStatus {
        val sdk = sdkIntProvider()
        return if (sdk >= Build.VERSION_CODES.Q) {
            StoragePermissionStatus(
                sdkInt = sdk,
                usesScopedMediaStore = true,
                isLegacyPermissionRequired = false,
                isGranted = true,
                statusTitle = "Scoped MediaStore Ready (Android 10+)",
                statusDetail = "Exports save directly to Gallery -> Movies/BikashAIStudio with zero broad storage permissions."
            )
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            StoragePermissionStatus(
                sdkInt = sdk,
                usesScopedMediaStore = false,
                isLegacyPermissionRequired = true,
                isGranted = granted,
                statusTitle = if (granted) {
                    "Legacy Storage Permission Granted"
                } else {
                    "Storage Write Permission Required"
                },
                statusDetail = if (granted) {
                    "Ready to save exported MP4 files to Android Gallery (Movies/BikashAIStudio)."
                } else {
                    "Android 7-9 requires WRITE_EXTERNAL_STORAGE permission before saving exported MP4 movies to Gallery."
                }
            )
        }
    }

    override suspend fun saveMp4ToGallery(
        sourceMp4File: File,
        displayName: String
    ): GallerySaveResult = withContext(Dispatchers.IO) {
        if (!sourceMp4File.exists() || sourceMp4File.length() <= 0L) {
            return@withContext GallerySaveResult.Failed(
                errorCode = "MP4_FILE_MISSING_OR_EMPTY",
                message = "Cannot save to Android Gallery: verified MP4 file does not exist or is 0 bytes."
            )
        }

        val sanitizedDisplayName = sanitizeMp4DisplayName(displayName)
        val permissionStatus = checkStoragePermissionStatus()
        if (!permissionStatus.isGranted) {
            return@withContext GallerySaveResult.PermissionRequired(
                message = "Storage permission is required on Android API ${permissionStatus.sdkInt} to save MP4 files to the Gallery."
            )
        }

        if (sdkIntProvider() >= Build.VERSION_CODES.Q) {
            saveViaScopedMediaStore(sourceMp4File, sanitizedDisplayName)
        } else {
            saveViaLegacyMoviesFolder(sourceMp4File, sanitizedDisplayName)
        }
    }

    private fun saveViaScopedMediaStore(
        sourceMp4File: File,
        displayName: String
    ): GallerySaveResult {
        val relativePath = "${Environment.DIRECTORY_MOVIES}/$GALLERY_SUBFOLDER"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, relativePath)
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }

        val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val itemUri = try {
            resolver.insert(collection, values)
        } catch (e: Exception) {
            return GallerySaveResult.Failed(
                errorCode = "MEDIASTORE_INSERT_FAILED",
                message = "MediaStore insert failed: ${e.localizedMessage ?: e::class.java.simpleName}"
            )
        } ?: return GallerySaveResult.Failed(
            errorCode = "MEDIASTORE_NULL_URI",
            message = "Android MediaStore returned a null URI while creating Gallery video entry."
        )

        return try {
            val outputStream = resolver.openOutputStream(itemUri)
                ?: throw IllegalStateException("ContentResolver could not open output stream for $itemUri")
            outputStream.use { out ->
                FileInputStream(sourceMp4File).use { input ->
                    input.copyTo(out)
                }
            }
            val finalizeValues = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            resolver.update(itemUri, finalizeValues, null, null)
            GallerySaveResult.Saved(
                contentUri = itemUri.toString(),
                displayName = displayName,
                relativeLocation = "$relativePath/$displayName"
            )
        } catch (e: Exception) {
            try {
                resolver.delete(itemUri, null, null)
            } catch (_: Exception) {
                // Best-effort cleanup of incomplete MediaStore row
            }
            GallerySaveResult.Failed(
                errorCode = "MEDIASTORE_WRITE_FAILED",
                message = "Failed writing MP4 bytes to Android Gallery: ${e.localizedMessage ?: e::class.java.simpleName}"
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun saveViaLegacyMoviesFolder(
        sourceMp4File: File,
        displayName: String
    ): GallerySaveResult {
        return try {
            val moviesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
            val targetDir = File(moviesDir, GALLERY_SUBFOLDER).apply { mkdirs() }
            val targetFile = File(targetDir, displayName)
            FileInputStream(sourceMp4File).use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (!targetFile.exists() || targetFile.length() <= 0L) {
                return GallerySaveResult.Failed(
                    errorCode = "LEGACY_GALLERY_WRITE_EMPTY",
                    message = "Copied file in Movies/$GALLERY_SUBFOLDER is empty or missing."
                )
            }
            MediaScannerConnection.scanFile(
                context,
                arrayOf(targetFile.absolutePath),
                arrayOf("video/mp4"),
                null
            )
            GallerySaveResult.Saved(
                contentUri = targetFile.toURI().toString(),
                displayName = displayName,
                relativeLocation = targetFile.absolutePath
            )
        } catch (e: Exception) {
            GallerySaveResult.Failed(
                errorCode = "LEGACY_GALLERY_WRITE_FAILED",
                message = "Legacy Gallery save failed: ${e.localizedMessage ?: e::class.java.simpleName}"
            )
        }
    }

    override suspend fun reopenAndVerifyExportedMp4(
        contentUri: String,
        expectedSha256: String?
    ): GalleryReopenResult = withContext(Dispatchers.IO) {
        if (contentUri.isBlank()) {
            return@withContext GalleryReopenResult.Failed(contentUri, "EMPTY_URI", "Gallery URI is blank.")
        }
        val parsedUri = runCatching { android.net.Uri.parse(contentUri) }.getOrNull()
            ?: return@withContext GalleryReopenResult.Failed(contentUri, "INVALID_URI", "Could not parse URI: $contentUri")

        val bytes = try {
            if (parsedUri.scheme.equals("file", ignoreCase = true)) {
                val path = parsedUri.path ?: ""
                val f = File(path)
                if (!f.exists()) {
                    return@withContext GalleryReopenResult.Failed(contentUri, "FILE_NOT_FOUND", "Reopened file missing: $path")
                }
                f.readBytes()
            } else {
                context.contentResolver.openInputStream(parsedUri)?.use { it.readBytes() }
                    ?: return@withContext GalleryReopenResult.Blocked(
                        contentUri = contentUri,
                        reason = "ContentResolver returned null InputStream for $contentUri (headless JVM or removed MediaStore item)."
                    )
            }
        } catch (e: Exception) {
            return@withContext GalleryReopenResult.Blocked(
                contentUri = contentUri,
                reason = "Cannot reopen $contentUri in current runtime (${e::class.java.simpleName}: ${e.localizedMessage})."
            )
        }

        if (bytes.size < 512) {
            return@withContext GalleryReopenResult.Failed(
                contentUri = contentUri,
                errorCode = "REOPENED_MP4_TOO_SMALL",
                reason = "Reopened Gallery MP4 has only ${bytes.size} bytes (< 512 bytes)."
            )
        }
        val hasFtyp = bytes.size >= 8 &&
            bytes[4] == 'f'.code.toByte() &&
            bytes[5] == 't'.code.toByte() &&
            bytes[6] == 'y'.code.toByte() &&
            bytes[7] == 'p'.code.toByte()
        val hasMoov = String(bytes, Charsets.ISO_8859_1).contains("moov")
        if (!hasFtyp || !hasMoov) {
            return@withContext GalleryReopenResult.Failed(
                contentUri = contentUri,
                errorCode = "INVALID_ISO_BMFF_AFTER_GALLERY_SAVE",
                reason = "Reopened Gallery file lacks valid ftyp/moov ISO-BMFF boxes."
            )
        }
        val sha256 = java.security.MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
        if (!expectedSha256.isNullOrBlank() && !expectedSha256.equals(sha256, ignoreCase = true)) {
            return@withContext GalleryReopenResult.Failed(
                contentUri = contentUri,
                errorCode = "SHA256_MISMATCH_AFTER_GALLERY_EXPORT",
                reason = "Reopened Gallery file SHA-256 ($sha256) differs from rendered master ($expectedSha256)."
            )
        }
        val tempCopy = File(context.cacheDir, "reopened_gallery_verify_${System.currentTimeMillis()}.mp4").apply {
            writeBytes(bytes)
        }
        GalleryReopenResult.Verified(
            contentUri = contentUri,
            byteSize = bytes.size.toLong(),
            sha256Hex = sha256,
            hasFtypAndMoov = true,
            verifiedCopyFile = tempCopy,
            detail = "Reopened $contentUri (${bytes.size} bytes, ftyp+moov valid, SHA-256=${sha256.take(12)}...)."
        )
    }

    companion object {
        const val GALLERY_SUBFOLDER = "BikashAIStudio"

        fun sanitizeMp4DisplayName(rawName: String): String {
            val cleaned = rawName
                .trim()
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .ifBlank { "Bikash_Cinema_Master" }
            return if (cleaned.endsWith(".mp4", ignoreCase = true)) cleaned else "$cleaned.mp4"
        }
    }
}
