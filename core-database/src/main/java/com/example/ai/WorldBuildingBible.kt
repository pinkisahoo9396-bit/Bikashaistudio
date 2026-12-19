package com.example.ai

import org.json.JSONArray
import org.json.JSONObject

data class WorldBuildingBible(
    val projectId: String,
    val worldName: String,
    val eraAndGeography: String,
    val architectureAndSetDesign: String,
    val lightingAndAtmosphere: String,
    val culturalAndWorldRules: List<String>,
    val keyLocations: List<String>,
    val signaturePropsAndTextures: List<String>,
    val cameraAndColorNotes: String,
    val worldOverview: String = "",
    val locationAndEnvironmentDescriptions: String = "",
    val geographyAndClimate: String = eraAndGeography,
    val historicalBackground: String = "",
    val culturalDetails: String = culturalAndWorldRules.joinToString("; "),
    val importantLocations: List<String> = keyLocations,
    val characterWorldRelationships: List<String> = emptyList(),
    val visualConsistencyInstructions: String = cameraAndColorNotes,
    val sceneSpecificWorldDetails: List<String> = emptyList(),
    val sourcePrompt: String = "",
    val atmosphere: String = "",
    val genre: String = "",
    val modelId: String = "gemini-3.8-flash",
    val generatedAtEpochMs: Long = System.currentTimeMillis()
) {
    fun toFormattedLog(): String = buildString {
        appendLine("[ENGINE 07: WORLD BUILDING BIBLE — ${modelId.uppercase()}]")
        appendLine("World / Setting: $worldName")
        if (worldOverview.isNotBlank()) {
            appendLine("World Overview: $worldOverview")
        }
        val geoText = geographyAndClimate.ifBlank { eraAndGeography }
        if (geoText.isNotBlank()) {
            appendLine("Geography & Climate: $geoText")
        }
        if (historicalBackground.isNotBlank()) {
            appendLine("Historical Background: $historicalBackground")
        }
        val envText = locationAndEnvironmentDescriptions.ifBlank { architectureAndSetDesign }
        if (envText.isNotBlank()) {
            appendLine("Locations & Environment: $envText")
        }
        if (architectureAndSetDesign.isNotBlank() && architectureAndSetDesign != envText) {
            appendLine("Architecture & Set Design: $architectureAndSetDesign")
        }
        if (lightingAndAtmosphere.isNotBlank()) {
            appendLine("Lighting & Atmosphere: $lightingAndAtmosphere")
        }
        if (culturalDetails.isNotBlank()) {
            appendLine("Cultural Details: $culturalDetails")
        }
        val resolvedLocations = importantLocations.ifEmpty { keyLocations }
        if (resolvedLocations.isNotEmpty()) {
            appendLine("Important Locations:")
            resolvedLocations.forEach { appendLine("  • $it") }
        }
        if (culturalAndWorldRules.isNotEmpty()) {
            appendLine("World Rules & Lore:")
            culturalAndWorldRules.forEach { appendLine("  • $it") }
        }
        if (characterWorldRelationships.isNotEmpty()) {
            appendLine("Character-to-World Relationships:")
            characterWorldRelationships.forEach { appendLine("  • $it") }
        }
        if (signaturePropsAndTextures.isNotEmpty()) {
            appendLine("Signature Props & Materials:")
            signaturePropsAndTextures.forEach { appendLine("  • $it") }
        }
        val visualGuide = visualConsistencyInstructions.ifBlank { cameraAndColorNotes }
        if (visualGuide.isNotBlank()) {
            appendLine("Visual Consistency Instructions: $visualGuide")
        }
        if (sceneSpecificWorldDetails.isNotEmpty()) {
            appendLine("Scene-Specific World Details:")
            sceneSpecificWorldDetails.forEach { appendLine("  • $it") }
        }
        if (cameraAndColorNotes.isNotBlank() && cameraAndColorNotes != visualGuide) {
            append("Cinematography & Color Notes: $cameraAndColorNotes")
        }
    }.trimEnd()

    fun toJsonString(): String = JSONObject().apply {
        put("projectId", projectId)
        put("worldName", worldName)
        put("worldOverview", worldOverview)
        put("locationAndEnvironmentDescriptions", locationAndEnvironmentDescriptions)
        put("geographyAndClimate", geographyAndClimate)
        put("eraAndGeography", eraAndGeography)
        put("historicalBackground", historicalBackground)
        put("culturalDetails", culturalDetails)
        put("architectureAndSetDesign", architectureAndSetDesign)
        put("lightingAndAtmosphere", lightingAndAtmosphere)
        put("culturalAndWorldRules", JSONArray(culturalAndWorldRules))
        put("importantLocations", JSONArray(importantLocations.ifEmpty { keyLocations }))
        put("keyLocations", JSONArray(keyLocations.ifEmpty { importantLocations }))
        put("characterWorldRelationships", JSONArray(characterWorldRelationships))
        put("signaturePropsAndTextures", JSONArray(signaturePropsAndTextures))
        put("visualConsistencyInstructions", visualConsistencyInstructions)
        put("sceneSpecificWorldDetails", JSONArray(sceneSpecificWorldDetails))
        put("cameraAndColorNotes", cameraAndColorNotes)
        put("sourcePrompt", sourcePrompt)
        put("atmosphere", atmosphere)
        put("genre", genre)
        put("modelId", modelId)
        put("generatedAtEpochMs", generatedAtEpochMs)
    }.toString()

    companion object {
        fun fromJsonString(rawJson: String, fallbackProjectId: String = ""): WorldBuildingBible? {
            if (rawJson.isBlank() || rawJson.trim() == "{}") return null
            return runCatching {
                val obj = JSONObject(rawJson)
                fun readList(key: String): List<String> {
                    val arr = obj.optJSONArray(key) ?: return emptyList()
                    return (0 until arr.length()).mapNotNull { idx ->
                        arr.optString(idx).trim().takeIf { it.isNotEmpty() }
                    }
                }
                val worldName = obj.optString("worldName").trim()
                if (worldName.isBlank()) return@runCatching null
                val geography = obj.optString("geographyAndClimate").trim()
                    .ifBlank { obj.optString("eraAndGeography").trim() }
                val keyLocs = readList("keyLocations")
                val impLocs = readList("importantLocations").ifEmpty { keyLocs }
                val rules = readList("culturalAndWorldRules")
                val camera = obj.optString("cameraAndColorNotes").trim()
                val visual = obj.optString("visualConsistencyInstructions").trim().ifBlank { camera }
                WorldBuildingBible(
                    projectId = obj.optString("projectId").trim().ifBlank { fallbackProjectId },
                    worldName = worldName,
                    eraAndGeography = obj.optString("eraAndGeography").trim().ifBlank { geography },
                    architectureAndSetDesign = obj.optString("architectureAndSetDesign").trim(),
                    lightingAndAtmosphere = obj.optString("lightingAndAtmosphere").trim(),
                    culturalAndWorldRules = rules,
                    keyLocations = keyLocs.ifEmpty { impLocs },
                    signaturePropsAndTextures = readList("signaturePropsAndTextures"),
                    cameraAndColorNotes = camera.ifBlank { visual },
                    worldOverview = obj.optString("worldOverview").trim(),
                    locationAndEnvironmentDescriptions = obj.optString("locationAndEnvironmentDescriptions").trim(),
                    geographyAndClimate = geography,
                    historicalBackground = obj.optString("historicalBackground").trim(),
                    culturalDetails = obj.optString("culturalDetails").trim().ifBlank { rules.joinToString("; ") },
                    importantLocations = impLocs,
                    characterWorldRelationships = readList("characterWorldRelationships"),
                    visualConsistencyInstructions = visual,
                    sceneSpecificWorldDetails = readList("sceneSpecificWorldDetails"),
                    sourcePrompt = obj.optString("sourcePrompt").trim(),
                    atmosphere = obj.optString("atmosphere").trim(),
                    genre = obj.optString("genre").trim(),
                    modelId = obj.optString("modelId").trim().ifBlank { "gemini-3.8-flash" },
                    generatedAtEpochMs = obj.optLong("generatedAtEpochMs", System.currentTimeMillis())
                )
            }.getOrNull()
        }
    }
}
