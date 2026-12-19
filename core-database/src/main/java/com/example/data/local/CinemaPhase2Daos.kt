package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StoryIntelligenceDao {
    @Query("SELECT * FROM project_story_intelligence WHERE projectId = :projectId LIMIT 1")
    fun observeStory(projectId: String): Flow<StoryIntelligenceEntity?>

    @Query("SELECT * FROM project_story_intelligence WHERE projectId = :projectId LIMIT 1")
    suspend fun getStory(projectId: String): StoryIntelligenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(story: StoryIntelligenceEntity)

    @Query("DELETE FROM project_story_intelligence WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface ScreenplayDao {
    @Query("SELECT * FROM project_screenplay_scenes WHERE projectId = :projectId ORDER BY sceneNumber ASC")
    fun observeScenes(projectId: String): Flow<List<ScreenplaySceneEntity>>

    @Query("SELECT * FROM project_screenplay_scenes WHERE projectId = :projectId ORDER BY sceneNumber ASC")
    suspend fun getScenesDirect(projectId: String): List<ScreenplaySceneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScene(scene: ScreenplaySceneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(scenes: List<ScreenplaySceneEntity>)

    @Query("DELETE FROM project_screenplay_scenes WHERE projectId = :projectId AND sceneNumber = :sceneNumber")
    suspend fun deleteScene(projectId: String, sceneNumber: Int)

    @Query("DELETE FROM project_screenplay_scenes WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface CharacterDnaDao {
    @Query("SELECT * FROM project_character_dna WHERE projectId = :projectId ORDER BY name ASC")
    fun observeCharacters(projectId: String): Flow<List<CharacterDnaEntity>>

    @Query("SELECT * FROM project_character_dna WHERE projectId = :projectId ORDER BY name ASC")
    suspend fun getCharactersDirect(projectId: String): List<CharacterDnaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacter(character: CharacterDnaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(characters: List<CharacterDnaEntity>)

    @Query("DELETE FROM project_character_dna WHERE projectId = :projectId AND characterId = :characterId")
    suspend fun deleteCharacter(projectId: String, characterId: String)

    @Query("DELETE FROM project_character_dna WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface StoryboardDao {
    @Query("SELECT * FROM project_storyboard_shots WHERE projectId = :projectId ORDER BY sceneNumber ASC, shotNumber ASC")
    fun observeShots(projectId: String): Flow<List<StoryboardShotEntity>>

    @Query("SELECT * FROM project_storyboard_shots WHERE projectId = :projectId ORDER BY sceneNumber ASC, shotNumber ASC")
    suspend fun getShotsDirect(projectId: String): List<StoryboardShotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShot(shot: StoryboardShotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(shots: List<StoryboardShotEntity>)

    @Query("DELETE FROM project_storyboard_shots WHERE projectId = :projectId AND sceneNumber = :sceneNumber AND shotNumber = :shotNumber")
    suspend fun deleteShot(projectId: String, sceneNumber: Int, shotNumber: Int)

    @Query("DELETE FROM project_storyboard_shots WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}
