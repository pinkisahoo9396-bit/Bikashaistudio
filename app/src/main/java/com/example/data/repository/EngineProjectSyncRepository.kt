package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.firestore.FirestoreEngineState
import com.example.data.firestore.FirestoreMovieProject
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.EngineProjectDao
import com.example.data.local.EngineProjectStateEntity
import com.example.data.local.MovieProjectDao
import com.example.data.local.MovieProjectEntity
import com.example.data.local.*
import com.example.data.models.*
import org.json.JSONArray
import org.json.JSONObject
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "EngineSyncRepo"

sealed interface SyncState {
    data object Idle : SyncState
    data object Syncing : SyncState
    data class Synced(val lastSyncTime: Long) : SyncState
    data class OfflineLocal(val pendingCount: Int) : SyncState
    data class Error(val message: String) : SyncState
}

/**
 * Repository coordinating offline-first Room local persistence with
 * real-time Cloud Firestore synchronization for the 20 Supreme Cinema Engines
 * and recent movie projects.
 */
class EngineProjectSyncRepository(
    private val context: Context,
    private val database: CinemaAppDatabase = CinemaAppDatabase.getDatabase(context),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
        com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(context.applicationContext)
    )
) {
    private val engineDao: EngineProjectDao = database.engineProjectDao()
    private val movieDao: MovieProjectDao = database.movieProjectDao()
    private val storyDao: StoryIntelligenceDao = database.storyIntelligenceDao()
    private val screenplayDao: ScreenplayDao = database.screenplayDao()
    private val characterDao: CharacterDnaDao = database.characterDnaDao()
    private val storyboardDao: StoryboardDao = database.storyboardDao()
    private val auth = Firebase.auth
    private var snapshotRegistration: ListenerRegistration? = null
    private var projectsSnapshotRegistration: ListenerRegistration? = null
    private var activeObservedProjectId: String? = null

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    /**
     * Local-first Flow of all 20 engine project states for the given project.
     */
    fun observeEngineStates(projectId: String): Flow<List<EngineProjectStateEntity>> {
        return engineDao.observeAllEngineStates(projectId)
    }

    /**
     * Local-first Flow of a single engine's state.
     */
    fun observeEngineState(projectId: String, engineNumber: Int): Flow<EngineProjectStateEntity?> {
        return engineDao.observeEngineState(projectId, engineNumber)
    }

    /**
     * Initialize project workspace: seeds default records in Room for all 20 engines if absent,
     * and attaches Firestore listener if authenticated.
     */
    suspend fun initializeProjectEngines(projectId: String, scope: CoroutineScope) = withContext(Dispatchers.IO) {
        val existing = engineDao.getAllEngineStatesDirect(projectId)
        if (existing.isEmpty()) {
            val initialEntities = SUPREME_20_ENGINES.map { module ->
                EngineProjectStateEntity(
                    projectId = projectId,
                    engineNumber = module.engineNumber,
                    engineTitle = module.title,
                    status = "Idle",
                    inputPrompt = "Cinema standard parameters configured for ${module.title}.",
                    outputLog = "Engine ${module.engineNumber} initialized in Adya Supreme Core.",
                    parametersJson = "{}",
                    progress = 0.0f,
                    executionCount = 0,
                    lastUpdatedTimestamp = System.currentTimeMillis(),
                    isSyncedToFirestore = false
                )
            }
            engineDao.insertAll(initialEntities)
            Log.d(TAG, "Seeded 20 default engine states in Room for project: $projectId")
        }

        // Attach remote Firestore sync listener
        startFirestoreSyncListener(projectId, scope)
    }

    /**
     * Initialize all 20 Supreme Cinema Engine states in Room using a [ProjectTemplatePreset]'s
     * coordinated default prompts, statuses, and JSON parameters.
     */
    suspend fun initializeProjectEnginesWithPreset(
        projectId: String,
        preset: ProjectTemplatePreset,
        scope: CoroutineScope
    ): List<EngineProjectStateEntity> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val mapped = TemplateEngineConfigMapper.mapPresetToEngineConfiguration(preset, projectId)
        val primaryNumbers = preset.engineDefaults.map { it.engineNumber }.toSet()
        val entities = SUPREME_20_ENGINES.map { module ->
            val resolved = mapped.engineConfigsByNumber.getValue(module.engineNumber)
            val isPrimary = module.engineNumber in primaryNumbers
            EngineProjectStateEntity(
                projectId = projectId,
                engineNumber = module.engineNumber,
                engineTitle = module.title,
                status = resolved.status,
                inputPrompt = resolved.defaultPrompt,
                outputLog = if (isPrimary) {
                    "Initialized from '${preset.name}' template: ${resolved.defaultPrompt}"
                } else {
                    "Engine ${module.engineNumber} primed for '${preset.name}' (${preset.genre})."
                },
                parametersJson = resolved.toParametersJson(preset.id, preset.name),
                progress = if (isPrimary) 0.25f else 0.0f,
                executionCount = 0,
                lastUpdatedTimestamp = now,
                isSyncedToFirestore = false
            )
        }
        engineDao.insertAll(entities)
        Log.d(TAG, "Seeded ${entities.size} preset-configured engine states (${preset.name}) for project: $projectId")
        startFirestoreSyncListener(projectId, scope)
        entities
    }

    /**
     * Save an engine's state with offline-first semantics:
     * 1. Updates Room database immediately (guaranteeing local zero-latency UI response).
     * 2. If authenticated, synchronizes to Cloud Firestore under users/{userId}/projects/{projectId}/engine_states/{engineNumber}.
     * 3. On remote confirmation, marks record as synced in Room.
     */
    suspend fun saveEngineState(
        projectId: String,
        engineNumber: Int,
        engineTitle: String,
        status: String,
        inputPrompt: String,
        outputLog: String,
        parametersJson: String = "{}",
        progress: Float,
        executionCount: Int
    ) = withContext(Dispatchers.IO) {
        val timestamp = System.currentTimeMillis()
        val localEntity = EngineProjectStateEntity(
            projectId = projectId,
            engineNumber = engineNumber,
            engineTitle = engineTitle,
            status = status,
            inputPrompt = inputPrompt,
            outputLog = outputLog,
            parametersJson = parametersJson,
            progress = progress,
            executionCount = executionCount,
            lastUpdatedTimestamp = timestamp,
            isSyncedToFirestore = false
        )

        // 1. Write to Room local cache first
        engineDao.insertOrUpdate(localEntity)
        _syncState.value = SyncState.Syncing

        // 2. Synchronize to Firestore if user is authenticated
        val currentUser = auth.currentUser
        if (currentUser == null) {
            val unsynced = engineDao.getUnsyncedEngineStates().size
            _syncState.value = SyncState.OfflineLocal(pendingCount = unsynced)
            Log.i(TAG, "User unauthenticated: state saved locally in Room, pending cloud sync ($unsynced items).")
            return@withContext
        }

        val uid = currentUser.uid
        val docPath = "users/$uid/projects/$projectId/engine_states/$engineNumber"
        val docRef = firestore.collection("users").document(uid)
            .collection("projects").document(projectId)
            .collection("engine_states").document(engineNumber.toString())

        val payload = mapOf(
            "userId" to uid,
            "projectId" to projectId,
            "engineNumber" to engineNumber,
            "engineTitle" to engineTitle,
            "status" to status,
            "inputPrompt" to inputPrompt,
            "outputLog" to outputLog,
            "parametersJson" to parametersJson,
            "progress" to progress.toDouble(),
            "executionCount" to executionCount.toLong(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            docRef.set(payload, SetOptions.merge()).await()
            engineDao.markAsSynced(projectId, engineNumber, System.currentTimeMillis())
            _syncState.value = SyncState.Synced(System.currentTimeMillis())
            Log.d(TAG, "Successfully synced engine $engineNumber to Firestore.")
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            val unsynced = engineDao.getUnsyncedEngineStates().size
            _syncState.value = SyncState.Error("Sync failed: ${e.localizedMessage ?: "Network error"}")
        }
    }

    /**
     * Real-time Firestore snapshot listener syncing remote changes into Room.
     */
    fun startFirestoreSyncListener(projectId: String, scope: CoroutineScope) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            _syncState.value = SyncState.OfflineLocal(pendingCount = 0)
            return
        }

        if (activeObservedProjectId == projectId && snapshotRegistration != null) {
            return
        }

        snapshotRegistration?.remove()
        activeObservedProjectId = projectId
        val uid = currentUser.uid
        val colPath = "users/$uid/projects/$projectId/engine_states"

        val collectionRef = firestore.collection("users").document(uid)
            .collection("projects").document(projectId)
            .collection("engine_states")

        snapshotRegistration = collectionRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, colPath)
                _syncState.value = SyncState.Error("Realtime sync error: ${error.localizedMessage}")
                return@addSnapshotListener
            }

            if (snapshot != null && !snapshot.isEmpty) {
                scope.launch(Dispatchers.IO) {
                    val remoteStates = snapshot.toObjects(FirestoreEngineState::class.java)
                    val entities = remoteStates.map { state ->
                        EngineProjectStateEntity(
                            projectId = if (state.projectId.isNotBlank()) state.projectId else projectId,
                            engineNumber = state.engineNumber,
                            engineTitle = state.engineTitle,
                            status = state.status,
                            inputPrompt = state.inputPrompt,
                            outputLog = state.outputLog,
                            parametersJson = state.parametersJson,
                            progress = state.progress.toFloat(),
                            executionCount = state.executionCount.toInt(),
                            lastUpdatedTimestamp = state.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                            isSyncedToFirestore = true
                        )
                    }
                    engineDao.insertAll(entities)
                    _syncState.value = SyncState.Synced(System.currentTimeMillis())
                    Log.d(TAG, "Merged ${entities.size} remote Firestore states into local Room cache.")
                }
            }
        }
    }

    /**
     * Flush all pending unsynced states from Room to Firestore upon network or sign-in reconnection.
     */
    suspend fun syncPendingOfflineStates() = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext
        val unsyncedList = engineDao.getUnsyncedEngineStates()
        if (unsyncedList.isEmpty()) return@withContext

        _syncState.value = SyncState.Syncing
        val uid = currentUser.uid

        for (state in unsyncedList) {
            val docPath = "users/$uid/projects/${state.projectId}/engine_states/${state.engineNumber}"
            val docRef = firestore.collection("users").document(uid)
                .collection("projects").document(state.projectId)
                .collection("engine_states").document(state.engineNumber.toString())

            val payload = mapOf(
                "userId" to uid,
                "projectId" to state.projectId,
                "engineNumber" to state.engineNumber,
                "engineTitle" to state.engineTitle,
                "status" to state.status,
                "inputPrompt" to state.inputPrompt,
                "outputLog" to state.outputLog,
                "parametersJson" to state.parametersJson,
                "progress" to state.progress.toDouble(),
                "executionCount" to state.executionCount.toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            try {
                docRef.set(payload, SetOptions.merge()).await()
                engineDao.markAsSynced(state.projectId, state.engineNumber, System.currentTimeMillis())
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, docPath)
            }
        }

        val remaining = engineDao.getUnsyncedEngineStates().size
        if (remaining == 0) {
            _syncState.value = SyncState.Synced(System.currentTimeMillis())
        } else {
            _syncState.value = SyncState.OfflineLocal(pendingCount = remaining)
        }
    }

    /**
     * Local-first Flow of recent movie projects.
     */
    fun observeMovieProjects(): Flow<List<MovieProject>> {
        return movieDao.observeAllProjects().map { entities ->
            if (entities.isEmpty()) {
                DEFAULT_MOVIE_PROJECTS
            } else {
                entities.map { entity ->
                    MovieProject(
                        id = entity.projectId,
                        title = entity.title,
                        genre = entity.genre,
                        language = entity.language,
                        durationMinutes = entity.durationMinutes,
                        visualStyle = entity.visualStyle,
                        videoQuality = entity.videoQuality,
                        status = entity.status,
                        scenesCount = entity.scenesCount,
                        completionPercent = entity.completionPercent,
                        lastEdited = entity.lastEdited,
                        synopsis = entity.synopsis,
                        director = entity.director
                    )
                }
            }
        }
    }

    /**
     * Seeds initial default projects into Room and starts Firestore sync.
     */
    suspend fun initializeProjects(scope: CoroutineScope) = withContext(Dispatchers.IO) {
        val existing = movieDao.getUnsyncedProjects()
        val allLocal = movieDao.observeAllProjects().first()
        if (allLocal.isEmpty()) {
            val defaultEntities = DEFAULT_MOVIE_PROJECTS.map { p ->
                MovieProjectEntity(
                    projectId = p.id,
                    title = p.title,
                    genre = p.genre,
                    language = p.language,
                    durationMinutes = p.durationMinutes,
                    visualStyle = p.visualStyle,
                    videoQuality = p.videoQuality,
                    status = p.status,
                    scenesCount = p.scenesCount,
                    completionPercent = p.completionPercent,
                    lastEdited = p.lastEdited,
                    synopsis = p.synopsis,
                    director = p.director,
                    lastUpdatedTimestamp = System.currentTimeMillis(),
                    isSyncedToFirestore = false
                )
            }
            movieDao.insertAll(defaultEntities)
            Log.d(TAG, "Seeded ${defaultEntities.size} default projects in Room database.")
        }
        startProjectsFirestoreSync(scope)
    }

    /**
     * Real-time Firestore observation for recent movie projects under /users/{userId}/projects
     */
    fun startProjectsFirestoreSync(scope: CoroutineScope) {
        val currentUser = auth.currentUser ?: return
        val uid = currentUser.uid
        val colPath = "users/$uid/projects"

        projectsSnapshotRegistration?.remove()
        projectsSnapshotRegistration = firestore.collection("users").document(uid)
            .collection("projects")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(15)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, colPath)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    scope.launch(Dispatchers.IO) {
                        if (snapshot.isEmpty) {
                            seedDefaultProjectsToFirestore(uid)
                        } else {
                            val remoteProjects = snapshot.toObjects(FirestoreMovieProject::class.java)
                            val entities = remoteProjects.map { fp ->
                                MovieProjectEntity(
                                    projectId = if (fp.projectId.isNotBlank()) fp.projectId else fp.id,
                                    title = fp.title,
                                    genre = fp.genre,
                                    language = fp.language,
                                    durationMinutes = fp.durationMinutes.toInt(),
                                    visualStyle = fp.visualStyle,
                                    videoQuality = fp.videoQuality,
                                    status = fp.status,
                                    scenesCount = fp.scenesCount.toInt(),
                                    completionPercent = fp.completionPercent.toInt(),
                                    lastEdited = "Synced from Cloud",
                                    synopsis = fp.synopsis,
                                    director = fp.director,
                                    lastUpdatedTimestamp = fp.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                                    isSyncedToFirestore = true
                                )
                            }
                            movieDao.insertAll(entities)
                            Log.d(TAG, "Merged ${entities.size} remote projects from Firestore into Room.")
                        }
                    }
                }
            }
    }

    private suspend fun seedDefaultProjectsToFirestore(uid: String) {
        for (project in DEFAULT_MOVIE_PROJECTS) {
            val docRef = firestore.collection("users").document(uid)
                .collection("projects").document(project.id)
            val payload = mapOf(
                "userId" to uid,
                "projectId" to project.id,
                "title" to project.title,
                "genre" to project.genre,
                "visualStyle" to project.visualStyle,
                "synopsis" to project.synopsis,
                "videoQuality" to project.videoQuality,
                "status" to project.status,
                "durationMinutes" to project.durationMinutes.toLong(),
                "completionPercent" to project.completionPercent.toLong(),
                "scenesCount" to project.scenesCount.toLong(),
                "director" to project.director,
                "language" to project.language,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                docRef.set(payload, SetOptions.merge()).await()
                movieDao.markAsSynced(project.id)
            } catch (e: Exception) {
                Log.w(TAG, "Failed seeding initial project ${project.id} to Firestore: ${e.message}")
            }
        }
    }

    suspend fun saveProject(project: MovieProject) = withContext(Dispatchers.IO) {
        val entity = MovieProjectEntity(
            projectId = project.id,
            title = project.title,
            genre = project.genre,
            language = project.language,
            durationMinutes = project.durationMinutes,
            visualStyle = project.visualStyle,
            videoQuality = project.videoQuality,
            status = project.status,
            scenesCount = project.scenesCount,
            completionPercent = project.completionPercent,
            lastEdited = "Just now",
            synopsis = project.synopsis,
            director = project.director,
            lastUpdatedTimestamp = System.currentTimeMillis(),
            isSyncedToFirestore = false
        )
        movieDao.insertOrUpdate(entity)

        val currentUser = auth.currentUser ?: return@withContext
        val uid = currentUser.uid
        val docPath = "users/$uid/projects/${project.id}"
        val docRef = firestore.collection("users").document(uid)
            .collection("projects").document(project.id)

        val payload = mapOf(
            "userId" to uid,
            "projectId" to project.id,
            "title" to project.title,
            "genre" to project.genre,
            "visualStyle" to project.visualStyle,
            "synopsis" to project.synopsis,
            "videoQuality" to project.videoQuality,
            "status" to project.status,
            "durationMinutes" to project.durationMinutes.toLong(),
            "completionPercent" to project.completionPercent.toLong(),
            "scenesCount" to project.scenesCount.toLong(),
            "director" to project.director,
            "language" to project.language,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            if (docRef.get().await().exists()) {
                val updatePayload = mapOf(
                    "title" to project.title,
                    "genre" to project.genre,
                    "visualStyle" to project.visualStyle,
                    "synopsis" to project.synopsis,
                    "videoQuality" to project.videoQuality,
                    "status" to project.status,
                    "durationMinutes" to project.durationMinutes.toLong().coerceIn(1L, 600L),
                    "completionPercent" to project.completionPercent.toLong().coerceIn(0L, 100L),
                    "scenesCount" to project.scenesCount.toLong().coerceIn(0L, 500L),
                    "director" to project.director,
                    "language" to project.language,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                docRef.set(payload).await()
            }
            movieDao.markAsSynced(project.id)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
        }
    }

    // ==========================================
    // PHASE 2: AI STORY INTELLIGENCE PERSISTENCE
    // ==========================================
    fun observeStory(projectId: String): Flow<StoryIntelligenceEntity?> {
        return storyDao.observeStory(projectId)
    }

    suspend fun saveStory(story: AiStoryIntelligence) = withContext(Dispatchers.IO) {
        val entity = StoryIntelligenceEntity(
            projectId = story.projectId,
            movieTitle = story.movieTitle,
            genre = story.genre,
            language = story.language,
            durationMinutes = story.durationMinutes,
            storyConcept = story.storyConcept,
            targetAudience = story.targetAudience,
            visualStyle = story.visualStyle,
            logline = story.logline,
            synopsis = story.synopsis,
            completeStory = story.completeStory,
            beginning = story.beginning,
            middle = story.middle,
            climax = story.climax,
            ending = story.ending,
            updatedAt = System.currentTimeMillis()
        )
        storyDao.insertOrUpdate(entity)

        val currentUser = auth.currentUser ?: return@withContext
        val uid = currentUser.uid
        val docRef = firestore.collection("users").document(uid)
            .collection("projects").document(story.projectId)
            .collection("phase2_content").document("story")

        val payload = mapOf(
            "projectId" to story.projectId,
            "movieTitle" to story.movieTitle,
            "genre" to story.genre,
            "logline" to story.logline,
            "synopsis" to story.synopsis,
            "completeStory" to story.completeStory,
            "beginning" to story.beginning,
            "middle" to story.middle,
            "climax" to story.climax,
            "ending" to story.ending,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(payload, SetOptions.merge()).await()
        } catch (e: Exception) {
            Log.w(TAG, "Failed syncing story to Firestore: ${e.message}")
        }
    }

    // ==========================================
    // PHASE 2: SCREENPLAY SCENE PERSISTENCE
    // ==========================================
    fun observeScreenplayScenes(projectId: String): Flow<List<ScreenplaySceneEntity>> {
        return screenplayDao.observeScenes(projectId)
    }

    suspend fun saveScreenplayScene(scene: ScreenplayScene) = withContext(Dispatchers.IO) {
        val charJson = JSONArray(scene.characterNames).toString()
        val dialoguesJsonArray = JSONArray()
        for (d in scene.dialogues) {
            val dObj = JSONObject().apply {
                put("character", d.character)
                put("dialogueText", d.dialogueText)
                put("deliveryInstruction", d.deliveryInstruction)
                put("language", d.language)
                put("emotionalExpression", d.emotionalExpression)
            }
            dialoguesJsonArray.put(dObj)
        }

        val entity = ScreenplaySceneEntity(
            projectId = scene.projectId,
            sceneNumber = scene.sceneNumber,
            id = scene.id,
            sceneTitle = scene.sceneTitle,
            intExt = scene.intExt,
            location = scene.location,
            timeOfDay = scene.timeOfDay,
            characterNamesJson = charJson,
            actionDescription = scene.actionDescription,
            dialoguesJson = dialoguesJsonArray.toString(),
            emotionalDirection = scene.emotionalDirection,
            sceneTransition = scene.sceneTransition,
            updatedAt = System.currentTimeMillis()
        )
        screenplayDao.insertScene(entity)

        val currentUser = auth.currentUser ?: return@withContext
        val uid = currentUser.uid
        val docRef = firestore.collection("users").document(uid)
            .collection("projects").document(scene.projectId)
            .collection("screenplay_scenes").document("scene_${scene.sceneNumber}")

        val payload = mapOf(
            "projectId" to scene.projectId,
            "sceneNumber" to scene.sceneNumber,
            "sceneTitle" to scene.sceneTitle,
            "intExt" to scene.intExt,
            "location" to scene.location,
            "timeOfDay" to scene.timeOfDay,
            "characterNames" to scene.characterNames,
            "actionDescription" to scene.actionDescription,
            "emotionalDirection" to scene.emotionalDirection,
            "sceneTransition" to scene.sceneTransition,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(payload, SetOptions.merge()).await()
        } catch (e: Exception) {
            Log.w(TAG, "Failed syncing screenplay scene to Firestore: ${e.message}")
        }
    }

    suspend fun deleteScreenplayScene(projectId: String, sceneNumber: Int) = withContext(Dispatchers.IO) {
        screenplayDao.deleteScene(projectId, sceneNumber)
        val currentUser = auth.currentUser ?: return@withContext
        try {
            firestore.collection("users").document(currentUser.uid)
                .collection("projects").document(projectId)
                .collection("screenplay_scenes").document("scene_$sceneNumber").delete().await()
        } catch (e: Exception) {
            Log.w(TAG, "Failed deleting scene from Firestore: ${e.message}")
        }
    }

    // ==========================================
    // PHASE 2: CHARACTER DNA PERSISTENCE
    // ==========================================
    fun observeCharacterDna(projectId: String): Flow<List<CharacterDnaEntity>> {
        return characterDao.observeCharacters(projectId)
    }

    suspend fun saveCharacterDna(character: CharacterDnaProfile) = withContext(Dispatchers.IO) {
        val entity = CharacterDnaEntity(
            projectId = character.projectId,
            characterId = character.characterId,
            name = character.name,
            ageDescription = character.ageDescription,
            facialAppearance = character.facialAppearance,
            hairstyle = character.hairstyle,
            clothing = character.clothing,
            bodyAppearance = character.bodyAppearance,
            personality = character.personality,
            voiceDescription = character.voiceDescription,
            referenceImageUri = character.referenceImageUri,
            consistencyDisclaimer = character.consistencyDisclaimer,
            updatedAt = System.currentTimeMillis()
        )
        characterDao.insertCharacter(entity)

        val currentUser = auth.currentUser ?: return@withContext
        val uid = currentUser.uid
        val docRef = firestore.collection("users").document(uid)
            .collection("projects").document(character.projectId)
            .collection("character_dna").document(character.characterId)

        val payload = mapOf(
            "projectId" to character.projectId,
            "characterId" to character.characterId,
            "name" to character.name,
            "ageDescription" to character.ageDescription,
            "facialAppearance" to character.facialAppearance,
            "hairstyle" to character.hairstyle,
            "clothing" to character.clothing,
            "bodyAppearance" to character.bodyAppearance,
            "personality" to character.personality,
            "voiceDescription" to character.voiceDescription,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(payload, SetOptions.merge()).await()
        } catch (e: Exception) {
            Log.w(TAG, "Failed syncing character DNA to Firestore: ${e.message}")
        }
    }

    suspend fun deleteCharacterDna(projectId: String, characterId: String) = withContext(Dispatchers.IO) {
        characterDao.deleteCharacter(projectId, characterId)
        val currentUser = auth.currentUser ?: return@withContext
        try {
            firestore.collection("users").document(currentUser.uid)
                .collection("projects").document(projectId)
                .collection("character_dna").document(characterId).delete().await()
        } catch (e: Exception) {
            Log.w(TAG, "Failed deleting character DNA from Firestore: ${e.message}")
        }
    }

    // ==========================================
    // PHASE 2: STORYBOARD SHOT PERSISTENCE
    // ==========================================
    fun observeStoryboardShots(projectId: String): Flow<List<StoryboardShotEntity>> {
        return storyboardDao.observeShots(projectId)
    }

    suspend fun saveStoryboardShot(shot: StoryboardShotEntry) = withContext(Dispatchers.IO) {
        val entity = StoryboardShotEntity(
            projectId = shot.projectId,
            sceneNumber = shot.sceneNumber,
            shotNumber = shot.shotNumber,
            id = shot.id,
            visualDescription = shot.visualDescription,
            characterPositioning = shot.characterPositioning,
            cameraAngle = shot.cameraAngle,
            cameraMovement = shot.cameraMovement,
            lighting = shot.lighting,
            environment = shot.environment,
            imageGenerationPrompt = shot.imageGenerationPrompt,
            videoGenerationPrompt = shot.videoGenerationPrompt,
            updatedAt = System.currentTimeMillis()
        )
        storyboardDao.insertShot(entity)

        val currentUser = auth.currentUser ?: return@withContext
        val uid = currentUser.uid
        val docRef = firestore.collection("users").document(uid)
            .collection("projects").document(shot.projectId)
            .collection("storyboard_shots").document("s${shot.sceneNumber}_sh${shot.shotNumber}")

        val payload = mapOf(
            "projectId" to shot.projectId,
            "sceneNumber" to shot.sceneNumber,
            "shotNumber" to shot.shotNumber,
            "visualDescription" to shot.visualDescription,
            "cameraAngle" to shot.cameraAngle,
            "cameraMovement" to shot.cameraMovement,
            "lighting" to shot.lighting,
            "environment" to shot.environment,
            "imageGenerationPrompt" to shot.imageGenerationPrompt,
            "videoGenerationPrompt" to shot.videoGenerationPrompt,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(payload, SetOptions.merge()).await()
        } catch (e: Exception) {
            Log.w(TAG, "Failed syncing storyboard shot to Firestore: ${e.message}")
        }
    }

    suspend fun deleteStoryboardShot(projectId: String, sceneNumber: Int, shotNumber: Int) = withContext(Dispatchers.IO) {
        storyboardDao.deleteShot(projectId, sceneNumber, shotNumber)
        val currentUser = auth.currentUser ?: return@withContext
        try {
            firestore.collection("users").document(currentUser.uid)
                .collection("projects").document(projectId)
                .collection("storyboard_shots").document("s${sceneNumber}_sh$shotNumber").delete().await()
        } catch (e: Exception) {
            Log.w(TAG, "Failed deleting storyboard shot from Firestore: ${e.message}")
        }
    }

    // ==========================================
    // PHASE 2: PROJECT DELETION & EXPORT
    // ==========================================
    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        movieDao.deleteProject(projectId)
        engineDao.deleteForProject(projectId)
        storyDao.deleteForProject(projectId)
        screenplayDao.deleteForProject(projectId)
        characterDao.deleteForProject(projectId)
        storyboardDao.deleteForProject(projectId)

        val currentUser = auth.currentUser ?: return@withContext
        try {
            firestore.collection("users").document(currentUser.uid)
                .collection("projects").document(projectId).delete().await()
            Log.d(TAG, "Deleted project $projectId from Firestore.")
        } catch (e: Exception) {
            Log.w(TAG, "Failed deleting project $projectId from Firestore: ${e.message}")
        }
    }

    suspend fun exportScreenplayAsText(projectId: String): String = withContext(Dispatchers.IO) {
        val project = movieDao.observeProject(projectId).firstOrNull()
        val title = project?.title ?: "UNTITLED SCREENPLAY"
        val director = project?.director ?: "Bikash Kumar Naik"
        val genre = project?.genre ?: "CINEMA"

        val scenes = screenplayDao.getScenesDirect(projectId)
        val sb = StringBuilder()
        sb.append("================================================================================\n")
        sb.append("                               ${title.uppercase()}\n")
        sb.append("                          A Screenplay Written By\n")
        sb.append("                            ${director.uppercase()}\n")
        sb.append("                           Genre: ${genre.uppercase()}\n")
        sb.append("                  ADYA SUPREME CINEMA ENGINE - PHASE 2 MASTER\n")
        sb.append("================================================================================\n\n")

        if (scenes.isEmpty()) {
            sb.append("FADE IN:\n\n")
            sb.append("SCENE 1 - INT. NEO-KASHI QUANTUM VAULT - NIGHT\n\n")
            sb.append("The metallic chamber hums with suppressed computational power. A singular beam of amber volumetric light slices through the atmospheric mist.\n\n")
            sb.append("VIKRAM (34, battle-hardened) steps forward from the shadows.\n\n")
            sb.append("                    VIKRAM\n")
            sb.append("          (gravelly whisper, eyes fixed ahead)\n")
            sb.append("     The timeline isn't broken. It was engineered to fail.\n\n")
            sb.append("MAYA steps to the console, her fingers flashing across holographic glyphs.\n\n")
            sb.append("                    MAYA\n")
            sb.append("          (alarm rising in her voice)\n")
            sb.append("     Then we have less than six minutes before total system collapse.\n\n")
            sb.append("SMASH CUT TO:\n")
        } else {
            sb.append("FADE IN:\n\n")
            for (scene in scenes) {
                sb.append("SCENE ${scene.sceneNumber} - ${scene.intExt} ${scene.location} - ${scene.timeOfDay}\n\n")
                sb.append("${scene.actionDescription}\n\n")

                try {
                    val dArray = JSONArray(scene.dialoguesJson)
                    for (i in 0 until dArray.length()) {
                        val dObj = dArray.getJSONObject(i)
                        val charName = dObj.optString("character", "CHARACTER")
                        val delivery = dObj.optString("deliveryInstruction", "")
                        val text = dObj.optString("dialogueText", "")

                        sb.append("                    ${charName.uppercase()}\n")
                        if (delivery.isNotBlank()) {
                            val formattedDelivery = if (delivery.startsWith("(") && delivery.endsWith(")")) delivery else "($delivery)"
                            sb.append("          $formattedDelivery\n")
                        }
                        sb.append("     $text\n\n")
                    }
                } catch (e: Exception) {
                    // Ignore JSON parsing issue on empty dialogues
                }

                sb.append("${scene.sceneTransition}\n\n")
            }
        }
        sb.append("\n                                   FADE OUT.\n")
        sb.append("================================================================================\n")
        sb.append("                              [ END OF SCREENPLAY ]\n")
        sb.toString()
    }

    fun stopFirestoreSync() {
        snapshotRegistration?.remove()
        snapshotRegistration = null
        projectsSnapshotRegistration?.remove()
        projectsSnapshotRegistration = null
        activeObservedProjectId = null
    }
}
