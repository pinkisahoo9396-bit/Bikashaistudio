package com.example.data.repository

import com.example.ai.WorldBuildingBible
import com.example.ai.WorldBuildingProjectContext
import com.example.data.local.CharacterDnaDao
import com.example.data.local.EngineProjectDao
import com.example.data.local.EngineProjectStateEntity
import com.example.data.local.MovieProjectDao
import com.example.data.local.ScreenplayDao
import com.example.data.local.StoryIntelligenceDao
import com.example.data.local.WorldBuildingCodec
import com.example.data.local.WorldBuildingDao
import com.example.data.local.WorldBuildingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repository abstracting Room [WorldBuildingDao] persistence and project-context assembly
 * for Supreme World Building Engine 07.
 */
class WorldBuildingRepository(
    private val worldBuildingDao: WorldBuildingDao,
    private val movieProjectDao: MovieProjectDao? = null,
    private val storyIntelligenceDao: StoryIntelligenceDao? = null,
    private val characterDnaDao: CharacterDnaDao? = null,
    private val screenplayDao: ScreenplayDao? = null,
    private val engineProjectDao: EngineProjectDao? = null
) {

    fun observeWorldBuilding(projectId: String): Flow<WorldBuildingBible?> =
        worldBuildingDao.observeByProjectId(projectId).map { entity ->
            entity?.let { WorldBuildingCodec.toBible(it) }
        }

    fun observeWorldBuildingEntity(projectId: String): Flow<WorldBuildingEntity?> =
        worldBuildingDao.observeByProjectId(projectId)

    fun observeAllWorldBuildings(): Flow<List<WorldBuildingBible>> =
        worldBuildingDao.observeAll().map { list ->
            list.map { WorldBuildingCodec.toBible(it) }
        }

    suspend fun getWorldBuilding(projectId: String): WorldBuildingBible? =
        worldBuildingDao.getByProjectId(projectId)?.let { WorldBuildingCodec.toBible(it) }

    suspend fun getWorldBuildingEntity(projectId: String): WorldBuildingEntity? =
        worldBuildingDao.getByProjectId(projectId)

    suspend fun getAllWorldBuildings(): List<WorldBuildingBible> =
        worldBuildingDao.getAll().map { WorldBuildingCodec.toBible(it) }

    suspend fun saveWorldBuilding(
        bible: WorldBuildingBible,
        status: String = "Completed"
    ): WorldBuildingEntity {
        val existing = worldBuildingDao.getByProjectId(bible.projectId)
        val now = System.currentTimeMillis()
        val entity = WorldBuildingCodec.toEntity(
            bible = bible,
            status = status,
            existingCreatedAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        worldBuildingDao.upsert(entity)
        mirrorToEngineState(entity, bible)
        return entity
    }

    suspend fun updateWorldBuilding(
        bible: WorldBuildingBible,
        status: String = "Completed"
    ): WorldBuildingEntity {
        val existing = worldBuildingDao.getByProjectId(bible.projectId)
        val now = System.currentTimeMillis().let { candidate ->
            if (existing != null && candidate <= existing.updatedAt) existing.updatedAt + 1L else candidate
        }
        val entity = WorldBuildingCodec.toEntity(
            bible = bible,
            status = status,
            existingCreatedAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        if (existing != null) {
            worldBuildingDao.update(entity)
        } else {
            worldBuildingDao.upsert(entity)
        }
        mirrorToEngineState(entity, bible)
        return entity
    }

    suspend fun deleteWorldBuilding(projectId: String): Boolean {
        val deletedRows = worldBuildingDao.deleteByProjectId(projectId)
        return deletedRows > 0
    }

    /**
     * Loads the active movie project's actual Room-persisted story, characters, and screenplay scenes
     * to ground Engine 07 World Building prompts in real project content.
     */
    suspend fun buildProjectContext(
        projectId: String,
        locationPrompt: String,
        atmosphere: String,
        genreOverride: String? = null,
        fallbackMovieTitle: String = "",
        fallbackCharacters: List<String> = emptyList()
    ): WorldBuildingProjectContext {
        val project = movieProjectDao?.getProjectById(projectId)
        val story = storyIntelligenceDao?.getStory(projectId)
        val dnaCharacters = characterDnaDao?.getCharactersDirect(projectId).orEmpty()
        val scenes = screenplayDao?.getScenesDirect(projectId).orEmpty()

        val resolvedTitle = story?.movieTitle?.takeIf { it.isNotBlank() }
            ?: project?.title?.takeIf { it.isNotBlank() }
            ?: fallbackMovieTitle

        val resolvedGenre = genreOverride?.takeIf { it.isNotBlank() }
            ?: story?.genre?.takeIf { it.isNotBlank() }
            ?: project?.genre?.takeIf { it.isNotBlank() }
            ?: "Cinematic Drama"

        val resolvedLanguage = story?.language?.takeIf { it.isNotBlank() }
            ?: project?.language?.takeIf { it.isNotBlank() }
            ?: "English"

        val resolvedVisualStyle = story?.visualStyle?.takeIf { it.isNotBlank() }
            ?: project?.visualStyle?.takeIf { it.isNotBlank() }
            ?: "Cinematic Realism"

        val resolvedLogline = story?.logline.orEmpty()
        val resolvedSynopsis = story?.synopsis?.takeIf { it.isNotBlank() }
            ?: project?.synopsis.orEmpty()

        val storyArc = buildString {
            if (!story?.beginning.isNullOrBlank()) append("Act I: ${story!!.beginning}. ")
            if (!story?.middle.isNullOrBlank()) append("Act II: ${story!!.middle}. ")
            if (!story?.climax.isNullOrBlank()) append("Climax: ${story!!.climax}. ")
            if (!story?.ending.isNullOrBlank()) append("Ending: ${story!!.ending}.")
        }.trim()

        val characterDescriptions = if (dnaCharacters.isNotEmpty()) {
            dnaCharacters.map { c ->
                buildString {
                    append(c.name)
                    if (c.personality.isNotBlank()) append(" — Personality: ${c.personality}")
                    if (c.clothing.isNotBlank()) append("; Wardrobe: ${c.clothing}")
                    if (c.facialAppearance.isNotBlank()) append("; Look: ${c.facialAppearance}")
                }
            }
        } else {
            fallbackCharacters
        }

        val sceneSummaries = scenes.map { s ->
            val slug = listOf(s.intExt, s.location, s.timeOfDay)
                .filter { it.isNotBlank() }
                .joinToString(" ")
            "Scene ${s.sceneNumber} (${s.sceneTitle.ifBlank { slug }}): $slug — ${s.actionDescription.take(180)}"
        }

        return WorldBuildingProjectContext(
            projectId = projectId,
            movieTitle = resolvedTitle,
            genre = resolvedGenre,
            language = resolvedLanguage,
            visualStyle = resolvedVisualStyle,
            logline = resolvedLogline,
            synopsis = resolvedSynopsis,
            storyArcSummary = storyArc,
            characters = characterDescriptions,
            sceneSummaries = sceneSummaries,
            locationPrompt = locationPrompt.trim(),
            atmosphere = atmosphere.ifBlank { "Naturalistic" }
        )
    }

    private suspend fun mirrorToEngineState(
        entity: WorldBuildingEntity,
        bible: WorldBuildingBible
    ) {
        val dao = engineProjectDao ?: return
        val existing = dao.getEngineStateDirect(entity.projectId, 7)
        dao.insertOrUpdate(
            EngineProjectStateEntity(
                projectId = entity.projectId,
                engineNumber = 7,
                engineTitle = existing?.engineTitle ?: "World Building",
                status = entity.status,
                inputPrompt = entity.sourcePrompt,
                outputLog = bible.toFormattedLog(),
                parametersJson = bible.toJsonString(),
                progress = 1.0f,
                executionCount = (existing?.executionCount ?: 0) + 1,
                lastUpdatedTimestamp = entity.updatedAt,
                isSyncedToFirestore = false
            )
        )
    }
}
