package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ai.WorldBuildingBible
import org.json.JSONArray

/**
 * Dedicated Room database entity persisting Engine 07 World Building data per movie project.
 * Maintains a strict 1:1 project-to-world relationship keyed by [projectId].
 */
@Entity(tableName = "project_world_building")
data class WorldBuildingEntity(
    @PrimaryKey val projectId: String,
    val worldName: String,
    val worldOverview: String = "",
    val locationAndEnvironmentDescriptions: String = "",
    val geographyAndClimate: String = "",
    val historicalBackground: String = "",
    val culturalDetails: String = "",
    val architectureAndSetDesign: String = "",
    val lightingAndAtmosphere: String = "",
    val importantLocationsJson: String = "[]",
    val culturalAndWorldRulesJson: String = "[]",
    val characterWorldRelationshipsJson: String = "[]",
    val signaturePropsAndTexturesJson: String = "[]",
    val visualConsistencyInstructions: String = "",
    val sceneSpecificWorldDetailsJson: String = "[]",
    val cameraAndColorNotes: String = "",
    val sourcePrompt: String = "",
    val atmosphere: String = "",
    val genre: String = "",
    val modelId: String = "gemini-3.8-flash",
    val status: String = "Completed",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Lossless codec converting between [WorldBuildingBible] domain models and [WorldBuildingEntity] rows.
 */
object WorldBuildingCodec {

    fun encodeStringList(items: List<String>): String = JSONArray().apply {
        items.map { it.trim() }.filter { it.isNotEmpty() }.forEach { put(it) }
    }.toString()

    fun decodeStringList(json: String): List<String> {
        if (json.isBlank() || json.trim() == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { idx ->
                arr.optString(idx).trim().takeIf { it.isNotEmpty() }
            }
        }.getOrDefault(emptyList())
    }

    fun toEntity(
        bible: WorldBuildingBible,
        status: String = "Completed",
        existingCreatedAt: Long? = null,
        updatedAt: Long = System.currentTimeMillis()
    ): WorldBuildingEntity {
        val resolvedLocations = bible.importantLocations.ifEmpty { bible.keyLocations }
        val resolvedGeography = bible.geographyAndClimate.ifBlank { bible.eraAndGeography }
        val resolvedVisual = bible.visualConsistencyInstructions.ifBlank { bible.cameraAndColorNotes }
        return WorldBuildingEntity(
            projectId = bible.projectId,
            worldName = bible.worldName,
            worldOverview = bible.worldOverview,
            locationAndEnvironmentDescriptions = bible.locationAndEnvironmentDescriptions
                .ifBlank { bible.architectureAndSetDesign },
            geographyAndClimate = resolvedGeography,
            historicalBackground = bible.historicalBackground,
            culturalDetails = bible.culturalDetails
                .ifBlank { bible.culturalAndWorldRules.joinToString("; ") },
            architectureAndSetDesign = bible.architectureAndSetDesign,
            lightingAndAtmosphere = bible.lightingAndAtmosphere,
            importantLocationsJson = encodeStringList(resolvedLocations),
            culturalAndWorldRulesJson = encodeStringList(bible.culturalAndWorldRules),
            characterWorldRelationshipsJson = encodeStringList(bible.characterWorldRelationships),
            signaturePropsAndTexturesJson = encodeStringList(bible.signaturePropsAndTextures),
            visualConsistencyInstructions = resolvedVisual,
            sceneSpecificWorldDetailsJson = encodeStringList(bible.sceneSpecificWorldDetails),
            cameraAndColorNotes = bible.cameraAndColorNotes.ifBlank { resolvedVisual },
            sourcePrompt = bible.sourcePrompt,
            atmosphere = bible.atmosphere,
            genre = bible.genre,
            modelId = bible.modelId,
            status = status,
            createdAt = existingCreatedAt ?: bible.generatedAtEpochMs,
            updatedAt = updatedAt
        )
    }

    fun toBible(entity: WorldBuildingEntity): WorldBuildingBible {
        val importantLocations = decodeStringList(entity.importantLocationsJson)
        return WorldBuildingBible(
            projectId = entity.projectId,
            worldName = entity.worldName,
            eraAndGeography = entity.geographyAndClimate,
            architectureAndSetDesign = entity.architectureAndSetDesign,
            lightingAndAtmosphere = entity.lightingAndAtmosphere,
            culturalAndWorldRules = decodeStringList(entity.culturalAndWorldRulesJson),
            keyLocations = importantLocations,
            signaturePropsAndTextures = decodeStringList(entity.signaturePropsAndTexturesJson),
            cameraAndColorNotes = entity.cameraAndColorNotes,
            worldOverview = entity.worldOverview,
            locationAndEnvironmentDescriptions = entity.locationAndEnvironmentDescriptions,
            geographyAndClimate = entity.geographyAndClimate,
            historicalBackground = entity.historicalBackground,
            culturalDetails = entity.culturalDetails,
            importantLocations = importantLocations,
            characterWorldRelationships = decodeStringList(entity.characterWorldRelationshipsJson),
            visualConsistencyInstructions = entity.visualConsistencyInstructions,
            sceneSpecificWorldDetails = decodeStringList(entity.sceneSpecificWorldDetailsJson),
            sourcePrompt = entity.sourcePrompt,
            atmosphere = entity.atmosphere,
            genre = entity.genre,
            modelId = entity.modelId,
            generatedAtEpochMs = entity.updatedAt
        )
    }
}
