package com.example.data.repository

import com.example.data.local.GeneratedAssetDao
import com.example.data.local.GeneratedAssetEntity
import com.example.data.local.MovieProductionDataCodec
import com.example.data.local.MovieProductionDataDao
import com.example.data.local.MovieProductionDataEntity
import com.example.data.local.MovieProjectDao
import com.example.data.local.MovieProjectEntity
import com.example.data.local.VisualAssetVersionDao
import com.example.data.local.VisualAssetVersionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Rich, Room-backed projection for a cinematic project shown in the Project Gallery UI.
 * Combines core project metadata (`movie_projects`), per-project production state
 * (`movie_production_data`), and thumbnail frame URIs from generated visual assets.
 */
data class ProjectGalleryItem(
    val projectId: String,
    val title: String,
    val genre: String,
    val language: String,
    val director: String,
    val synopsis: String,
    val visualStyle: String,
    val videoQuality: String,
    val status: String,
    val durationMinutes: Int,
    val scenesCount: Int,
    val completionPercent: Int,
    val lastEditedLabel: String,
    val lastUpdatedEpochMs: Long,
    val primaryThumbnailUri: String?,
    val storyboardStripUris: List<String>,
    val generatedAssetsCount: Int,
    val hasScript: Boolean,
    val scriptTitle: String,
    val scriptWordCount: Int,
    val hasSensorMotion: Boolean,
    val sensorMotionMode: String,
    val sensorMotionDirective: String,
    val activeColorGradePreset: String,
    val activeColorGradeGenre: String,
    val savedColorGradeCount: Int,
    val colorPaletteHex: List<String>
)

/**
 * Repository aggregating cinematic projects and their visual thumbnails directly from Room DAOs.
 * Strictly adheres to MVVM/Repository separation so Composables never access Room DAOs directly.
 */
class ProjectGalleryRepository(
    private val movieProjectDao: MovieProjectDao,
    private val productionDataDao: MovieProductionDataDao,
    private val generatedAssetDao: GeneratedAssetDao,
    private val visualAssetVersionDao: VisualAssetVersionDao
) {

    fun observeGalleryProjects(): Flow<List<ProjectGalleryItem>> {
        return combine(
            movieProjectDao.observeAllProjects(),
            productionDataDao.observeAllProductionData(),
            generatedAssetDao.observeAllAssets(),
            visualAssetVersionDao.observeAllVersions()
        ) { projects, productionRecords, generatedAssets, assetVersions ->
            buildGalleryItems(
                projects = projects,
                productionRecords = productionRecords,
                generatedAssets = generatedAssets,
                assetVersions = assetVersions
            )
        }
    }

    suspend fun deleteProjectFromRoom(projectId: String) {
        movieProjectDao.deleteProject(projectId)
        productionDataDao.deleteByProjectId(projectId)
    }

    companion object {
        fun buildGalleryItems(
            projects: List<MovieProjectEntity>,
            productionRecords: List<MovieProductionDataEntity>,
            generatedAssets: List<GeneratedAssetEntity>,
            assetVersions: List<VisualAssetVersionEntity>
        ): List<ProjectGalleryItem> {
            val projectMap = projects.associateBy { it.projectId }
            val prodMap = productionRecords.associateBy { it.projectId }
            val assetsByProject = generatedAssets.groupBy { it.projectId }
            val versionsByProject = assetVersions.groupBy { it.projectId }

            val allProjectIds = linkedSetOf<String>().apply {
                projects.forEach { add(it.projectId) }
                productionRecords.forEach { add(it.projectId) }
            }

            return allProjectIds.map { pid ->
                val proj = projectMap[pid]
                val prod = prodMap[pid]
                val assets = assetsByProject[pid].orEmpty()
                val versions = versionsByProject[pid].orEmpty()

                val candidateUris = linkedSetOf<String>()
                // Prefer approved or latest generated assets with explicit thumbnails
                assets.sortedByDescending { (if (it.isApproved) 1L else 0L) * 1_000_000_000_000L + it.createdAt }
                    .forEach { asset ->
                        asset.thumbnailUri?.trim()?.takeIf { it.isNotEmpty() }?.let { candidateUris.add(it) }
                        if (asset.mediaType.equals("IMAGE", ignoreCase = true) || asset.assetUri.isNotBlank()) {
                            asset.assetUri.trim().takeIf { it.isNotEmpty() }?.let { candidateUris.add(it) }
                        }
                    }
                versions.forEach { version ->
                    version.thumbnailUri?.trim()?.takeIf { it.isNotEmpty() }?.let { candidateUris.add(it) }
                    version.fileUri.trim().takeIf { it.isNotEmpty() }?.let { candidateUris.add(it) }
                }

                val uriList = candidateUris.toList()
                val primaryThumbnail = uriList.firstOrNull()
                val stripUris = uriList.take(4)

                val decodedPresets = prod?.let {
                    MovieProductionDataCodec.decodeColorGradePresets(it.savedColorGradePresetsJson)
                }.orEmpty()
                val paletteSwatches = decodedPresets
                    .firstOrNull { it.presetName.equals(prod?.activeColorGradePresetName, ignoreCase = true) }
                    ?.colorPaletteHex
                    ?.takeIf { it.isNotEmpty() }
                    ?: decodedPresets.firstOrNull()?.colorPaletteHex
                    ?: defaultGenrePalette(proj?.genre ?: prod?.activeColorGradeGenre.orEmpty())

                val resolvedTitle = proj?.title?.takeIf { it.isNotBlank() }
                    ?: prod?.projectTitle?.takeIf { it.isNotBlank() }
                    ?: prod?.scriptTitle?.takeIf { it.isNotBlank() }
                    ?: pid

                val hasScript = prod != null && prod.scriptContent.isNotBlank()
                val hasSensorMotion = prod != null && (
                    prod.sensorMotionDirective.isNotBlank() ||
                        (prod.sensorMotionConfigJson.isNotBlank() && prod.sensorMotionConfigJson != "{}")
                    )

                val lastUpdated = maxOf(
                    proj?.lastUpdatedTimestamp ?: 0L,
                    prod?.updatedAt ?: 0L,
                    assets.firstOrNull()?.createdAt ?: 0L,
                    versions.firstOrNull()?.createdAt ?: 0L
                )

                ProjectGalleryItem(
                    projectId = pid,
                    title = resolvedTitle,
                    genre = proj?.genre?.ifBlank { "Cinema" } ?: prod?.activeColorGradeGenre?.ifBlank { "Cinema" } ?: "Cinema",
                    language = proj?.language?.ifBlank { "English" } ?: "English",
                    director = proj?.director?.ifBlank { "Studio Director" } ?: "Studio Director",
                    synopsis = proj?.synopsis?.ifBlank {
                        prod?.scriptContent?.lineSequence()?.firstOrNull { it.isNotBlank() }?.take(140).orEmpty()
                    } ?: prod?.scriptContent?.lineSequence()?.firstOrNull { it.isNotBlank() }?.take(140).orEmpty(),
                    visualStyle = proj?.visualStyle?.ifBlank { "Anamorphic 70mm Cinema" } ?: "Anamorphic 70mm Cinema",
                    videoQuality = proj?.videoQuality?.ifBlank { "4K UHD" } ?: "4K UHD",
                    status = proj?.status?.ifBlank { if (hasScript) "In Production" else "Draft" } ?: "In Production",
                    durationMinutes = proj?.durationMinutes ?: 12,
                    scenesCount = proj?.scenesCount ?: 1,
                    completionPercent = (proj?.completionPercent ?: computeDerivedCompletion(hasScript, hasSensorMotion, decodedPresets.isNotEmpty())).coerceIn(0, 100),
                    lastEditedLabel = proj?.lastEdited?.ifBlank { "Saved locally" } ?: "Saved locally",
                    lastUpdatedEpochMs = lastUpdated,
                    primaryThumbnailUri = primaryThumbnail,
                    storyboardStripUris = stripUris,
                    generatedAssetsCount = assets.size + versions.size,
                    hasScript = hasScript,
                    scriptTitle = prod?.scriptTitle.orEmpty(),
                    scriptWordCount = prod?.scriptWordCount ?: 0,
                    hasSensorMotion = hasSensorMotion,
                    sensorMotionMode = prod?.sensorMotionMode.orEmpty(),
                    sensorMotionDirective = prod?.sensorMotionDirective.orEmpty(),
                    activeColorGradePreset = prod?.activeColorGradePresetName?.ifBlank { "Neutral Monitor" } ?: "Neutral Monitor",
                    activeColorGradeGenre = prod?.activeColorGradeGenre?.ifBlank { proj?.genre ?: "Cinema" } ?: "Cinema",
                    savedColorGradeCount = decodedPresets.size,
                    colorPaletteHex = paletteSwatches
                )
            }.sortedByDescending { it.lastUpdatedEpochMs }
        }

        private fun computeDerivedCompletion(
            hasScript: Boolean,
            hasSensorMotion: Boolean,
            hasGrades: Boolean
        ): Int {
            var score = 15
            if (hasScript) score += 35
            if (hasSensorMotion) score += 25
            if (hasGrades) score += 25
            return score.coerceAtMost(100)
        }

        private fun defaultGenrePalette(genre: String): List<String> = when {
            genre.contains("Sci-Fi", ignoreCase = true) || genre.contains("Cyber", ignoreCase = true) ->
                listOf("#091624", "#0E4F69", "#00E5FF", "#FFD700")
            genre.contains("Noir", ignoreCase = true) || genre.contains("Thriller", ignoreCase = true) ->
                listOf("#0E141B", "#1F3B4D", "#C9852E", "#F1D9A7")
            genre.contains("Horror", ignoreCase = true) ->
                listOf("#120507", "#3A0D12", "#8E1B24", "#D8A47F")
            genre.contains("Historical", ignoreCase = true) || genre.contains("Drama", ignoreCase = true) ->
                listOf("#24150B", "#5B3214", "#C98A32", "#F7E2B5")
            else ->
                listOf("#101725", "#243554", "#C89B3C", "#F4EFE6")
        }
    }
}
