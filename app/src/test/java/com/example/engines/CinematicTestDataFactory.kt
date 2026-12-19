package com.example.engines

import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

/**
 * Type-safe configuration profiles representing canonical runtime and fault scenarios
 * for mock [CinemaEngine] instances across unit test suites.
 */
sealed interface CinematicEngineTestProfile {
    data object CloudReady : CinematicEngineTestProfile
    data object ExternalProxyReady : CinematicEngineTestProfile
    data object LocalFallback : CinematicEngineTestProfile
    data object UnconfiguredApi : CinematicEngineTestProfile
    data class FailingInit(val reason: String = "Simulated initialization fault") : CinematicEngineTestProfile
    data class FailingExecution(val reason: String = "Simulated task execution fault") : CinematicEngineTestProfile
    data class PrePaused(val baseStatus: EngineProviderStatus = EngineProviderStatus.READY) : CinematicEngineTestProfile
    data class PreStopped(val baseStatus: EngineProviderStatus = EngineProviderStatus.READY) : CinematicEngineTestProfile
}

/**
 * Validated configuration blueprint for constructing a [MockCinematicEngine] in unit tests.
 */
data class MockCinemaEngineConfig(
    val engineNumber: Int,
    val engineType: CinematicEngineType?,
    val engineName: String,
    val category: String,
    val domain: CinemaEngineDomain,
    val binding: EngineProviderBinding,
    val providerStatus: EngineProviderStatus,
    val providerDiagnostic: String,
    val failOnInitialize: Boolean = false,
    val failOnExecuteTask: Boolean = false,
    val failureMessage: String = "Simulated failure in engine #$engineNumber",
    val initialState: EngineState = EngineState.IDLE
) {
    init {
        require(engineNumber >= 1) { "engineNumber must be >= 1, got $engineNumber" }
        require(engineName.isNotBlank()) { "engineName must not be blank" }
        require(category.isNotBlank()) { "category must not be blank" }
        require(binding.providerId.isNotBlank()) { "binding.providerId must not be blank" }
        require(binding.providerName.isNotBlank()) { "binding.providerName must not be blank" }
        require(binding.modelOrBackend.isNotBlank()) { "binding.modelOrBackend must not be blank" }
        require(providerDiagnostic.isNotBlank()) { "providerDiagnostic must not be blank" }
    }
}

/**
 * Thread-safe mock implementation of [BaseEngine] and [CinemaEngine] backed by a
 * [MockCinemaEngineConfig] and pluggable [CinemaBackendGateway].
 *
 * Honors the unified [CinemaEngine] contract with zero simulated delays:
 * - Returns [EngineState.ApiNotConfigured] from [evaluateBackendState] when unconfigured.
 * - Throws [NotImplementedError] from [executeStrictBackendTask] when unconfigured.
 * - Delegates async dispatch to [backendGateway] and records honest [ProviderExecutionOutcome]s.
 */
class MockCinematicEngine(
    val config: MockCinemaEngineConfig,
    private val backendGateway: CinemaBackendGateway = ErrorHandlingBackendStub()
) : BaseEngine(
    engineNumber = config.engineNumber,
    engineName = config.engineName,
    category = config.category
), CinemaEngine {

    override val domain: CinemaEngineDomain = config.domain
    override val binding: EngineProviderBinding = config.binding

    @Volatile
    override var lastProviderStatus: EngineProviderStatus = config.providerStatus
        private set

    @Volatile
    override var lastProviderDiagnostic: String = config.providerDiagnostic
        private set

    @Volatile
    override var lastExecutionOutcome: ProviderExecutionOutcome = ProviderExecutionOutcome.NotExecuted
        private set

    private val _initInvocations = AtomicInteger(0)
    val initInvocationCount: Int
        get() = _initInvocations.get()

    private val _taskInvocations = AtomicInteger(0)
    val taskInvocationCount: Int
        get() = _taskInvocations.get()

    private val _executedTasks = Collections.synchronizedList(mutableListOf<String>())
    val executedTasks: List<String>
        get() = synchronized(_executedTasks) { _executedTasks.toList() }

    init {
        currentState = config.initialState
    }

    override fun onInitialize() {
        _initInvocations.incrementAndGet()
        if (config.failOnInitialize) {
            throw IllegalStateException(config.failureMessage)
        }
    }

    override fun onExecuteTask(task: String): String {
        _taskInvocations.incrementAndGet()
        _executedTasks.add(task)
        if (config.failOnExecuteTask) {
            throw IllegalStateException(config.failureMessage)
        }
        val (status, diagnostic) = probeProviderReadiness()
        lastProviderStatus = status
        lastProviderDiagnostic = diagnostic
        lastExecutionOutcome = when (status) {
            EngineProviderStatus.READY -> ProviderExecutionOutcome.Dispatched(
                providerId = binding.providerId,
                formattedPayload = task,
                detail = diagnostic
            )
            EngineProviderStatus.LOCAL_FALLBACK -> ProviderExecutionOutcome.LocalOnly(
                providerId = binding.providerId,
                formattedPayload = task,
                detail = diagnostic
            )
            EngineProviderStatus.API_NOT_CONFIGURED -> ProviderExecutionOutcome.Blocked(
                statusCode = status.label,
                providerId = binding.providerId,
                reason = diagnostic
            )
        }
        return "[${binding.providerId}] Processed '$task' (${status.label})"
    }

    override fun probeProviderReadiness(): Pair<EngineProviderStatus, String> {
        return config.providerStatus to config.providerDiagnostic
    }

    override fun evaluateBackendState(): EngineState {
        val (status, diagnostic) = probeProviderReadiness()
        lastProviderStatus = status
        lastProviderDiagnostic = diagnostic
        return if (status == EngineProviderStatus.API_NOT_CONFIGURED) {
            EngineState.ApiNotConfigured(binding.providerId, diagnostic)
        } else {
            getStatus()
        }
    }

    override suspend fun dispatchToBackend(task: String): Result<BackendDispatchReceipt> {
        val (status, diagnostic) = probeProviderReadiness()
        lastProviderStatus = status
        lastProviderDiagnostic = diagnostic
        val result = backendGateway.dispatch(
            engineNumber = engineNumber,
            binding = binding,
            formattedPayload = task.trim(),
            status = status,
            diagnostic = diagnostic
        )
        lastExecutionOutcome = if (result.isSuccess) {
            val receipt = result.getOrThrow()
            if (receipt.status == EngineProviderStatus.LOCAL_FALLBACK) {
                ProviderExecutionOutcome.LocalOnly(receipt.providerId, receipt.formattedPayload, receipt.diagnostic)
            } else {
                ProviderExecutionOutcome.Dispatched(receipt.providerId, receipt.formattedPayload, receipt.diagnostic)
            }
        } else {
            ProviderExecutionOutcome.Blocked(
                statusCode = status.label,
                providerId = binding.providerId,
                reason = result.exceptionOrNull()?.message ?: diagnostic
            )
        }
        return result
    }

    override suspend fun executeStrictBackendTask(task: String): BackendDispatchReceipt {
        val (status, diagnostic) = probeProviderReadiness()
        lastProviderStatus = status
        lastProviderDiagnostic = diagnostic
        if (status == EngineProviderStatus.API_NOT_CONFIGURED) {
            lastExecutionOutcome = ProviderExecutionOutcome.Blocked(
                statusCode = status.label,
                providerId = binding.providerId,
                reason = diagnostic
            )
            throw NotImplementedError(
                "Engine #$engineNumber (${binding.providerId}) backend is not configured: $diagnostic"
            )
        }
        return dispatchToBackend(task).getOrThrow()
    }
}

/**
 * Factory providing randomized yet structurally valid mock [CinemaEngine] configurations,
 * type-safe [CinematicEngineTestProfile] presets, engine instances, task payloads, alert
 * thresholds, and pre-populated registries for use across all unit test suites in
 * `com.example.engines`.
 *
 * Pass a fixed seed via [withSeed] for deterministic reproduction in CI or debugging.
 */
class CinematicTestDataFactory(
    private val random: Random = Random.Default
) {

    fun randomEngineNumber(): Int = random.nextInt(1, ProjectFactory.TOTAL_CINEMA_ENGINES + 1)

    fun randomEngineType(): CinematicEngineType {
        val types = CinematicEngineType.values()
        return types[random.nextInt(types.size)]
    }

    fun randomDomain(): CinemaEngineDomain {
        val domains = CinemaEngineDomain.values()
        return domains[random.nextInt(domains.size)]
    }

    fun randomProviderStatus(): EngineProviderStatus {
        val statuses = EngineProviderStatus.values()
        return statuses[random.nextInt(statuses.size)]
    }

    /**
     * Generates a valid randomized [EngineProviderBinding] aligned to [engineNumber].
     */
    fun createProviderBinding(
        engineNumber: Int = randomEngineNumber(),
        requiresCloudAccess: Boolean? = null,
        requiresExternalProxy: Boolean? = null
    ): EngineProviderBinding {
        val vendor = PROVIDER_VENDORS[random.nextInt(PROVIDER_VENDORS.size)]
        val tier = BACKEND_TIERS[random.nextInt(BACKEND_TIERS.size)]
        val suffix = random.nextInt(100, 999)
        val cloud = requiresCloudAccess ?: random.nextBoolean()
        val proxy = requiresExternalProxy ?: (cloud && random.nextBoolean())

        return EngineProviderBinding(
            providerId = "${vendor.lowercase()}-engine-$engineNumber-$suffix",
            providerName = "$vendor Cinema Provider #$engineNumber",
            modelOrBackend = "$vendor-$tier-v${random.nextInt(1, 5)}.${random.nextInt(0, 10)}",
            requiresCloudAccess = cloud,
            requiresExternalProxy = proxy
        )
    }

    /**
     * Generates a randomized, invariant-checked [MockCinemaEngineConfig].
     * When [engineNumber] is within `1..20`, metadata automatically aligns with [CinematicEngineType]
     * and [CinemaEngineDomain.forEngineNumber]. For custom slots (`>= 21`), valid synthetic metadata
     * is produced.
     */
    fun createEngineConfig(
        engineNumber: Int = randomEngineNumber(),
        providerStatus: EngineProviderStatus = randomProviderStatus(),
        failOnInitialize: Boolean = false,
        failOnExecuteTask: Boolean = false,
        initialState: EngineState = EngineState.IDLE,
        requiresCloudAccess: Boolean? = null,
        requiresExternalProxy: Boolean? = null,
        failureMessage: String? = null
    ): MockCinemaEngineConfig {
        val matchedType = CinematicEngineType.fromNumber(engineNumber)
        val domain = if (engineNumber in 1..ProjectFactory.TOTAL_CINEMA_ENGINES) {
            CinemaEngineDomain.forEngineNumber(engineNumber)
        } else {
            randomDomain()
        }
        val engineName = matchedType?.title
            ?: "${CUSTOM_PREFIXES[random.nextInt(CUSTOM_PREFIXES.size)]} Engine #$engineNumber"
        val category = matchedType?.category ?: domain.displayName
        val binding = createProviderBinding(
            engineNumber = engineNumber,
            requiresCloudAccess = requiresCloudAccess,
            requiresExternalProxy = requiresExternalProxy
        )
        val diagnostic = when (providerStatus) {
            EngineProviderStatus.READY -> "Live backend '${binding.modelOrBackend}' verified ready"
            EngineProviderStatus.LOCAL_FALLBACK -> "Running on local on-device fallback for '${binding.providerId}'"
            EngineProviderStatus.API_NOT_CONFIGURED -> "API credentials not configured for '${binding.providerId}'"
        }

        return MockCinemaEngineConfig(
            engineNumber = engineNumber,
            engineType = matchedType,
            engineName = engineName,
            category = category,
            domain = domain,
            binding = binding,
            providerStatus = providerStatus,
            providerDiagnostic = diagnostic,
            failOnInitialize = failOnInitialize,
            failOnExecuteTask = failOnExecuteTask,
            failureMessage = failureMessage ?: "Simulated fault in $engineName (#$engineNumber)",
            initialState = initialState
        )
    }

    /**
     * Generates a type-safe [MockCinemaEngineConfig] tailored to a specific
     * [CinematicEngineTestProfile] scenario.
     */
    fun createEngineConfigForProfile(
        engineNumber: Int = randomEngineNumber(),
        profile: CinematicEngineTestProfile
    ): MockCinemaEngineConfig = when (profile) {
        CinematicEngineTestProfile.CloudReady -> createEngineConfig(
            engineNumber = engineNumber,
            providerStatus = EngineProviderStatus.READY,
            requiresCloudAccess = true,
            requiresExternalProxy = false
        )
        CinematicEngineTestProfile.ExternalProxyReady -> createEngineConfig(
            engineNumber = engineNumber,
            providerStatus = EngineProviderStatus.READY,
            requiresCloudAccess = true,
            requiresExternalProxy = true
        )
        CinematicEngineTestProfile.LocalFallback -> createEngineConfig(
            engineNumber = engineNumber,
            providerStatus = EngineProviderStatus.LOCAL_FALLBACK,
            requiresCloudAccess = false,
            requiresExternalProxy = false
        )
        CinematicEngineTestProfile.UnconfiguredApi -> createEngineConfig(
            engineNumber = engineNumber,
            providerStatus = EngineProviderStatus.API_NOT_CONFIGURED,
            requiresCloudAccess = true,
            requiresExternalProxy = true
        )
        is CinematicEngineTestProfile.FailingInit -> createEngineConfig(
            engineNumber = engineNumber,
            providerStatus = EngineProviderStatus.READY,
            failOnInitialize = true,
            failureMessage = profile.reason
        )
        is CinematicEngineTestProfile.FailingExecution -> createEngineConfig(
            engineNumber = engineNumber,
            providerStatus = EngineProviderStatus.READY,
            failOnExecuteTask = true,
            failureMessage = profile.reason
        )
        is CinematicEngineTestProfile.PrePaused -> createEngineConfig(
            engineNumber = engineNumber,
            providerStatus = profile.baseStatus,
            initialState = EngineState.Paused
        )
        is CinematicEngineTestProfile.PreStopped -> createEngineConfig(
            engineNumber = engineNumber,
            providerStatus = profile.baseStatus,
            initialState = EngineState.Stopped
        )
    }

    /** Convenience preset: cloud-ready configuration for [type]. */
    fun createReadyConfig(type: CinematicEngineType): MockCinemaEngineConfig =
        createEngineConfigForProfile(type.engineNumber, CinematicEngineTestProfile.CloudReady)

    /** Convenience preset: local on-device fallback configuration for [type]. */
    fun createLocalFallbackConfig(type: CinematicEngineType): MockCinemaEngineConfig =
        createEngineConfigForProfile(type.engineNumber, CinematicEngineTestProfile.LocalFallback)

    /** Convenience preset: unconfigured API configuration for [type]. */
    fun createUnconfiguredConfig(type: CinematicEngineType): MockCinemaEngineConfig =
        createEngineConfigForProfile(type.engineNumber, CinematicEngineTestProfile.UnconfiguredApi)

    /** Convenience preset: initialization-failing configuration for [type]. */
    fun createFailingInitConfig(
        type: CinematicEngineType,
        reason: String = "Simulated initialization fault for ${type.title}"
    ): MockCinemaEngineConfig =
        createEngineConfigForProfile(type.engineNumber, CinematicEngineTestProfile.FailingInit(reason))

    /** Convenience preset: task-execution-failing configuration for [type]. */
    fun createFailingExecutionConfig(
        type: CinematicEngineType,
        reason: String = "Simulated execution fault for ${type.title}"
    ): MockCinemaEngineConfig =
        createEngineConfigForProfile(type.engineNumber, CinematicEngineTestProfile.FailingExecution(reason))

    /**
     * Generates a complete matrix of canonical [CinematicEngineTestProfile] configurations
     * for [type], useful for contract & boundary verification across all engine states.
     */
    fun createProfileMatrixForType(
        type: CinematicEngineType
    ): Map<CinematicEngineTestProfile, MockCinemaEngineConfig> {
        val profiles = listOf(
            CinematicEngineTestProfile.CloudReady,
            CinematicEngineTestProfile.ExternalProxyReady,
            CinematicEngineTestProfile.LocalFallback,
            CinematicEngineTestProfile.UnconfiguredApi,
            CinematicEngineTestProfile.FailingInit(),
            CinematicEngineTestProfile.FailingExecution(),
            CinematicEngineTestProfile.PrePaused(),
            CinematicEngineTestProfile.PreStopped()
        )
        return profiles.associateWith { profile ->
            createEngineConfigForProfile(type.engineNumber, profile)
        }
    }

    /**
     * Generates a heterogeneous 20-engine configuration map guaranteeing every readiness mode
     * (`CloudReady`, `ExternalProxyReady`, `LocalFallback`, `UnconfiguredApi`) is represented.
     */
    fun createMixedStatus20EngineConfigMap(): Map<Int, MockCinemaEngineConfig> {
        val rotation = listOf(
            CinematicEngineTestProfile.CloudReady,
            CinematicEngineTestProfile.ExternalProxyReady,
            CinematicEngineTestProfile.LocalFallback,
            CinematicEngineTestProfile.UnconfiguredApi
        )
        return CinematicEngineType.values().associate { type ->
            val profile = rotation[(type.engineNumber - 1) % rotation.size]
            type.engineNumber to createEngineConfigForProfile(type.engineNumber, profile)
        }
    }

    /**
     * Creates a ready-to-use [MockCinematicEngine] from a type-safe [CinematicEngineTestProfile].
     */
    fun createEngineForProfile(
        type: CinematicEngineType,
        profile: CinematicEngineTestProfile,
        gateway: CinemaBackendGateway = ErrorHandlingBackendStub()
    ): MockCinematicEngine {
        return createEngine(
            config = createEngineConfigForProfile(type.engineNumber, profile),
            gateway = gateway
        )
    }

    /**
     * Creates a ready-to-use [MockCinematicEngine] from a randomized or caller-supplied config.
     */
    fun createEngine(
        config: MockCinemaEngineConfig = createEngineConfig(),
        gateway: CinemaBackendGateway = ErrorHandlingBackendStub()
    ): MockCinematicEngine {
        return MockCinematicEngine(config = config, backendGateway = gateway)
    }

    /**
     * Creates a valid [MockCinematicEngine] bound to a specific [CinematicEngineType].
     */
    fun createEngineForType(
        type: CinematicEngineType,
        providerStatus: EngineProviderStatus = randomProviderStatus(),
        failOnInitialize: Boolean = false,
        failOnExecuteTask: Boolean = false,
        gateway: CinemaBackendGateway = ErrorHandlingBackendStub()
    ): MockCinematicEngine {
        val config = createEngineConfig(
            engineNumber = type.engineNumber,
            providerStatus = providerStatus,
            failOnInitialize = failOnInitialize,
            failOnExecuteTask = failOnExecuteTask
        )
        return createEngine(config = config, gateway = gateway)
    }

    /**
     * Generates a complete map of 20 distinct, valid [MockCinemaEngineConfig]s covering slots 1..20.
     * Pass a fixed [providerStatus] or leave `null` to randomize per engine.
     */
    fun createFull20EngineConfigMap(
        providerStatus: EngineProviderStatus? = null
    ): Map<Int, MockCinemaEngineConfig> {
        return CinematicEngineType.values().associate { type ->
            val resolvedStatus = providerStatus ?: randomProviderStatus()
            type.engineNumber to createEngineConfig(
                engineNumber = type.engineNumber,
                providerStatus = resolvedStatus
            )
        }
    }

    /**
     * Generates a complete map of 20 distinct [MockCinematicEngine] instances keyed by engine number (1..20).
     */
    fun createFull20EngineMap(
        providerStatus: EngineProviderStatus? = null,
        gateway: CinemaBackendGateway = ErrorHandlingBackendStub()
    ): Map<Int, MockCinematicEngine> {
        return createFull20EngineConfigMap(providerStatus).mapValues { (_, config) ->
            createEngine(config = config, gateway = gateway)
        }
    }

    /**
     * Generates [count] distinct custom mock engines starting at [startEngineNumber], useful for
     * dynamic registration and concurrency stress tests.
     */
    fun createCustomEngineBatch(
        count: Int,
        startEngineNumber: Int = 101,
        providerStatus: EngineProviderStatus? = null,
        gateway: CinemaBackendGateway = ErrorHandlingBackendStub()
    ): List<MockCinematicEngine> {
        require(count >= 0) { "count must be >= 0, got $count" }
        require(startEngineNumber >= 1) { "startEngineNumber must be >= 1, got $startEngineNumber" }
        return (0 until count).map { offset ->
            val engineNumber = startEngineNumber + offset
            val config = createEngineConfig(
                engineNumber = engineNumber,
                providerStatus = providerStatus ?: randomProviderStatus()
            )
            createEngine(config = config, gateway = gateway)
        }
    }

    /**
     * Creates a [CinematicEngineRegistry] populated with 20 randomized valid [MockCinematicEngine]s
     * wired to [telemetryLogger].
     */
    fun createPopulatedRegistry(
        providerStatus: EngineProviderStatus? = null,
        telemetryLogger: EngineTelemetryLogger = EngineTelemetry(),
        gateway: CinemaBackendGateway = ErrorHandlingBackendStub()
    ): CinematicEngineRegistry {
        val engines: Map<Int, ProjectFactory> = createFull20EngineMap(
            providerStatus = providerStatus,
            gateway = gateway
        )
        return CinematicEngineRegistry(
            injectedEngines = engines,
            telemetryLogger = telemetryLogger
        )
    }

    /**
     * Generates a valid non-blank cinematic task payload tailored to [domain].
     */
    fun createRandomTaskPayload(domain: CinemaEngineDomain = randomDomain()): String {
        val sceneNumber = random.nextInt(1, 120)
        val takeNumber = random.nextInt(1, 12)
        val verb = when (domain) {
            CinemaEngineDomain.SCRIPTING -> listOf("draft_scene", "refine_dialogue", "outline_act")
            CinemaEngineDomain.CHARACTER_AND_WORLD -> listOf("lock_character_dna", "build_world_set", "audit_continuity")
            CinemaEngineDomain.VISUAL_AND_MOTION -> listOf("compose_dolly_shot", "synthesize_keyframe", "generate_motion_clip")
            CinemaEngineDomain.AUDIO_AND_VOICE -> listOf("synthesize_voice_line", "align_visemes", "mix_spatial_foley")
            CinemaEngineDomain.RENDERING_AND_POST -> listOf("apply_35mm_lut", "composite_vfx_pass", "encode_4k_master")
            CinemaEngineDomain.SYSTEM_ORCHESTRATION -> listOf("run_qc_audit", "rebalance_thermals", "verify_pipeline_health")
        }.let { verbs -> verbs[random.nextInt(verbs.size)] }

        return "${verb}_sc${sceneNumber}_tk${takeNumber}"
    }

    /**
     * Generates randomized yet valid [EngineAlertThresholds] satisfying strict positive and
     * warning <= critical invariants.
     */
    fun createAlertThresholds(): EngineAlertThresholds {
        val warningMemory = random.nextDouble(64.0, 384.0)
        val criticalMemory = warningMemory + random.nextDouble(32.0, 256.0)
        val warningLatency = random.nextLong(25L, 250L)
        val criticalLatency = warningLatency + random.nextLong(50L, 600L)
        return EngineAlertThresholds(
            memoryThresholdMb = warningMemory,
            criticalMemoryThresholdMb = criticalMemory,
            latencyThresholdMs = warningLatency,
            criticalLatencyThresholdMs = criticalLatency
        )
    }

    companion object {
        private val PROVIDER_VENDORS = listOf(
            "AdyaCore",
            "VertexStage",
            "OptiFrame",
            "CineSynth",
            "KinoRender",
            "StudioLocal"
        )

        private val BACKEND_TIERS = listOf(
            "pro",
            "ultra",
            "realtime",
            "master",
            "edge"
        )

        private val CUSTOM_PREFIXES = listOf(
            "Anamorphic",
            "Volumetric",
            "DolbyAtmos",
            "NeuralFoley",
            "Telecine",
            "OpticalFlow"
        )

        fun withSeed(seed: Long): CinematicTestDataFactory = CinematicTestDataFactory(Random(seed))

        private fun resolveFactory(seed: Long?): CinematicTestDataFactory =
            if (seed != null) withSeed(seed) else CinematicTestDataFactory()

        fun readyConfig(type: CinematicEngineType, seed: Long? = null): MockCinemaEngineConfig =
            resolveFactory(seed).createReadyConfig(type)

        fun localFallbackConfig(type: CinematicEngineType, seed: Long? = null): MockCinemaEngineConfig =
            resolveFactory(seed).createLocalFallbackConfig(type)

        fun unconfiguredConfig(type: CinematicEngineType, seed: Long? = null): MockCinemaEngineConfig =
            resolveFactory(seed).createUnconfiguredConfig(type)

        fun failingInitConfig(
            type: CinematicEngineType,
            reason: String = "Simulated initialization fault for ${type.title}",
            seed: Long? = null
        ): MockCinemaEngineConfig = resolveFactory(seed).createFailingInitConfig(type, reason)

        fun failingExecutionConfig(
            type: CinematicEngineType,
            reason: String = "Simulated execution fault for ${type.title}",
            seed: Long? = null
        ): MockCinemaEngineConfig = resolveFactory(seed).createFailingExecutionConfig(type, reason)

        fun engineForProfile(
            type: CinematicEngineType,
            profile: CinematicEngineTestProfile,
            gateway: CinemaBackendGateway = ErrorHandlingBackendStub(),
            seed: Long? = null
        ): MockCinematicEngine = resolveFactory(seed).createEngineForProfile(type, profile, gateway)

        fun profileMatrixForType(
            type: CinematicEngineType,
            seed: Long? = null
        ): Map<CinematicEngineTestProfile, MockCinemaEngineConfig> =
            resolveFactory(seed).createProfileMatrixForType(type)

        fun mixedStatus20EngineConfigMap(seed: Long? = null): Map<Int, MockCinemaEngineConfig> =
            resolveFactory(seed).createMixedStatus20EngineConfigMap()
    }
}
