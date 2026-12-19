package com.example.engines

import org.junit.After
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runners.MethodSorters
import java.io.File
import java.time.Instant
import java.util.Collections
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.ceil
import kotlin.math.sqrt

/**
 * Performance benchmark suite targeting core operations in `com.example.engines`.
 *
 * Executed via `gradle :app:benchmarkCinemaEngine` in an isolated single-JVM fork
 * with JaCoCo bytecode instrumentation disabled for accurate wall-clock timing.
 *
 * Emits a structured JSON artifact (`app/build/reports/benchmarks/cinema-engine-benchmark.json`)
 * containing per-operation latency distributions (`min`, `mean`, `p50`, `p95`, `p99`, `max`,
 * `stdDev`, `opsPerSecond`) for historical performance tracking in CI.
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class CinemaEnginePerformanceBenchmarkTest {

    data class BenchmarkSampleResult(
        val name: String,
        val category: String,
        val description: String,
        val warmupIterations: Int,
        val measuredIterations: Int,
        val operationsPerIteration: Int,
        val minMs: Double,
        val meanMs: Double,
        val p50Ms: Double,
        val p95Ms: Double,
        val p99Ms: Double,
        val maxMs: Double,
        val stdDevMs: Double,
        val totalMs: Double,
        val opsPerSecond: Double,
        val thresholdMaxMeanMs: Double,
        val passed: Boolean
    )

    @After
    fun tearDown() {
        EngineRegistry.resetInstance()
    }

    @Test
    fun benchmark01_registryFull20EngineInstantiation() {
        val result = runBenchmark(
            name = "registry_full_20_engine_instantiation",
            category = "Registry",
            description = "Instantiate EngineRegistry with all 20 standard cinematic engines and telemetry wiring",
            defaultWarmup = 5,
            defaultIterations = 30,
            operationsPerIteration = ProjectFactory.TOTAL_CINEMA_ENGINES,
            thresholdMaxMeanMs = 250.0
        ) {
            val registry = EngineRegistry()
            assertEquals(ProjectFactory.TOTAL_CINEMA_ENGINES, registry.getEngineCount())
        }
        assertTrue(
            "Mean instantiation time ${result.meanMs}ms exceeded budget ${result.thresholdMaxMeanMs}ms",
            result.passed
        )
    }

    @Test
    fun benchmark02_registryLookupAndResolutionBatch() {
        val registry = EngineRegistry()
        val types = CinematicEngineType.values()
        val phases = listOf("Pre-Production", "Production", "Post-Production", "Mastering", "System")

        val result = runBenchmark(
            name = "registry_lookup_and_resolution_batch",
            category = "Registry",
            description = "Resolve all 20 engines by number, enum type, name, pipeline phase, category, and ordered sequence",
            defaultWarmup = 10,
            defaultIterations = 50,
            operationsPerIteration = 50,
            thresholdMaxMeanMs = 150.0
        ) {
            var resolved = 0
            for (type in types) {
                if (registry.getEngine(type.engineNumber) != null) resolved++
                registry.getEngine(type)
                if (registry.getEngineByName(type.title) != null) resolved++
            }
            for (phase in phases) {
                resolved += registry.getEnginesByPhase(phase).size
            }
            resolved += registry.getEnginesByCategory("AI").size
            resolved += registry.getPipelineSequence().size
            assertTrue(resolved >= 60)
        }
        assertTrue(
            "Mean lookup batch time ${result.meanMs}ms exceeded budget ${result.thresholdMaxMeanMs}ms",
            result.passed
        )
    }

    @Test
    fun benchmark03_registryLifecycleOrchestrationCycle() {
        val registry = EngineRegistry()

        val result = runBenchmark(
            name = "registry_lifecycle_orchestration_cycle",
            category = "Registry",
            description = "Execute full initialize -> pause -> resume -> stop -> reset lifecycle across all 20 engines",
            defaultWarmup = 5,
            defaultIterations = 25,
            operationsPerIteration = ProjectFactory.TOTAL_CINEMA_ENGINES * 5,
            thresholdMaxMeanMs = 500.0
        ) {
            registry.initializeAllEngines()
            registry.pauseAllEngines()
            registry.resumeAllEngines()
            registry.stopAllEngines()
            registry.resetAllEngines()
            assertEquals(EngineState.IDLE, registry.getStatus())
        }
        assertTrue(
            "Mean lifecycle cycle time ${result.meanMs}ms exceeded budget ${result.thresholdMaxMeanMs}ms",
            result.passed
        )
    }

    @Test
    fun benchmark04_registryConcurrentRegistrationAndLookup() {
        val factory = CinematicTestDataFactory.withSeed(2026L)
        val engineCount = 100
        val workerCount = 4
        val executor = Executors.newFixedThreadPool(workerCount)

        try {
            val result = runBenchmark(
                name = "registry_concurrent_registration_and_lookup",
                category = "Registry",
                description = "Concurrently register and resolve 100 simulated engines across 4 worker threads",
                defaultWarmup = 3,
                defaultIterations = 15,
                operationsPerIteration = engineCount * 2,
                thresholdMaxMeanMs = 750.0
            ) {
                val registry = EngineRegistry()
                val batch = factory.createCustomEngineBatch(
                    count = engineCount,
                    startEngineNumber = 101,
                    providerStatus = EngineProviderStatus.READY
                )
                val startGate = CountDownLatch(1)
                val doneGate = CountDownLatch(workerCount)
                val chunkSize = engineCount / workerCount

                for (workerIdx in 0 until workerCount) {
                    val slice = batch.subList(workerIdx * chunkSize, (workerIdx + 1) * chunkSize)
                    executor.execute {
                        try {
                            startGate.await(5, TimeUnit.SECONDS)
                            for (engine in slice) {
                                registry.registerEngine(engine.engineNumber, engine)
                                val fetched = registry.getEngine(engine.engineNumber)
                                requireNotNull(fetched)
                            }
                        } finally {
                            doneGate.countDown()
                        }
                    }
                }

                startGate.countDown()
                assertTrue(doneGate.await(15, TimeUnit.SECONDS))
                assertEquals(ProjectFactory.TOTAL_CINEMA_ENGINES + engineCount, registry.getEngineCount())
            }
            assertTrue(
                "Mean concurrent registration time ${result.meanMs}ms exceeded budget ${result.thresholdMaxMeanMs}ms",
                result.passed
            )
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun benchmark05_controllerFull20EnginePipelineExecution() {
        val telemetry = EngineTelemetry(maxEntriesPerEngine = 50)
        val alerting = AlertingSystem(telemetry)
        val registry = EngineRegistry(injectedEngines = emptyMap(), telemetryLogger = telemetry)
        val controller = EngineController(
            registry = registry,
            telemetryLogger = telemetry,
            alertingSystem = alerting
        )
        controller.initializeEngine()

        try {
            val result = runBenchmark(
                name = "controller_full_20_engine_pipeline_execution",
                category = "Controller",
                description = "Execute full 20-engine sequential production pipeline via EngineController.startPipeline",
                defaultWarmup = 5,
                defaultIterations = 25,
                operationsPerIteration = ProjectFactory.TOTAL_CINEMA_ENGINES,
                thresholdMaxMeanMs = 500.0
            ) {
                val finalState = controller.startPipeline("benchmark_full_scene_render")
                assertEquals(EngineState.COMPLETED, finalState)
            }
            assertTrue(
                "Mean full pipeline time ${result.meanMs}ms exceeded budget ${result.thresholdMaxMeanMs}ms",
                result.passed
            )
        } finally {
            alerting.close()
        }
    }

    @Test
    fun benchmark06_controllerFifoQueueBatchProcessing() {
        val telemetry = EngineTelemetry(maxEntriesPerEngine = 50)
        val alerting = AlertingSystem(telemetry)
        val registry = EngineRegistry(injectedEngines = emptyMap(), telemetryLogger = telemetry)
        val controller = EngineController(
            registry = registry,
            telemetryLogger = telemetry,
            alertingSystem = alerting
        )
        controller.initializeEngine()
        val batchSize = 60

        try {
            val result = runBenchmark(
                name = "controller_fifo_queue_batch_processing",
                category = "Controller",
                description = "Enqueue and drain 60 FIFO tasks distributed across all 20 engines via EngineController",
                defaultWarmup = 3,
                defaultIterations = 15,
                operationsPerIteration = batchSize,
                thresholdMaxMeanMs = 800.0
            ) {
                for (i in 0 until batchSize) {
                    val engineNumber = (i % ProjectFactory.TOTAL_CINEMA_ENGINES) + 1
                    controller.queueTask(engineNumber, "queued_scene_pass_$i")
                }
                val processed = controller.processQueue()
                assertEquals(batchSize, processed.size)
                assertEquals(0, controller.getQueueSize())
            }
            assertTrue(
                "Mean FIFO queue batch time ${result.meanMs}ms exceeded budget ${result.thresholdMaxMeanMs}ms",
                result.passed
            )
        } finally {
            alerting.close()
        }
    }

    @Test
    fun benchmark07_controllerDashboardAndHealthSnapshot() {
        val telemetry = EngineTelemetry(maxEntriesPerEngine = 50)
        val alerting = AlertingSystem(telemetry)
        val registry = EngineRegistry(injectedEngines = emptyMap(), telemetryLogger = telemetry)
        val controller = EngineController(
            registry = registry,
            telemetryLogger = telemetry,
            alertingSystem = alerting
        )
        controller.startPipeline("prime_dashboard_state")

        try {
            val result = runBenchmark(
                name = "controller_dashboard_and_health_snapshot",
                category = "Controller",
                description = "Compute DashboardStatusSummary, StudioEcosystemSummary, and 20-engine health snapshots",
                defaultWarmup = 10,
                defaultIterations = 60,
                operationsPerIteration = ProjectFactory.TOTAL_CINEMA_ENGINES,
                thresholdMaxMeanMs = 100.0
            ) {
                val dashboard = controller.getStatusSummaryForDashboard()
                val ecosystem = controller.getEcosystemSummary()
                val snapshots = controller.getHealthSnapshots()
                assertEquals(ProjectFactory.TOTAL_CINEMA_ENGINES, dashboard.totalEngines)
                assertEquals(ProjectFactory.TOTAL_CINEMA_ENGINES, ecosystem.totalEngines)
                assertEquals(ProjectFactory.TOTAL_CINEMA_ENGINES, snapshots.size)
            }
            assertTrue(
                "Mean dashboard snapshot time ${result.meanMs}ms exceeded budget ${result.thresholdMaxMeanMs}ms",
                result.passed
            )
        } finally {
            alerting.close()
        }
    }

    @Test
    fun benchmark08_telemetryMetricLoggingAndSummary() {
        val metricBatchSize = 100
        val types = CinematicEngineType.values()

        val result = runBenchmark(
            name = "telemetry_metric_logging_and_summary",
            category = "Telemetry",
            description = "Record 100 execution metrics across 20 engines and compute EngineTelemetrySummary + averages",
            defaultWarmup = 5,
            defaultIterations = 25,
            operationsPerIteration = metricBatchSize,
            thresholdMaxMeanMs = 500.0
        ) {
            val telemetry = EngineTelemetry(maxEntriesPerEngine = 100)
            for (i in 0 until metricBatchSize) {
                val type = types[i % types.size]
                telemetry.logExecutionMetric(
                    engineNumber = type.engineNumber,
                    engineName = type.title,
                    taskName = "render_pass_$i",
                    executionTimeMs = (5L + (i % 45)).toLong(),
                    memoryUsedMb = 48.0 + (i % 32),
                    memoryDeltaMb = 1.25,
                    state = EngineState.COMPLETED
                )
            }
            val summary = telemetry.getTelemetrySummary()
            assertEquals(metricBatchSize, summary.totalTasksRecorded)
            assertEquals(ProjectFactory.TOTAL_CINEMA_ENGINES, summary.activeMonitoredEngines)
            assertTrue(telemetry.getAverageExecutionTimeMs(1) > 0.0)
        }
        assertTrue(
            "Mean telemetry logging time ${result.meanMs}ms exceeded budget ${result.thresholdMaxMeanMs}ms",
            result.passed
        )
    }

    @Test
    fun benchmark09_alertingThresholdEvaluationBurst() {
        val alertBatchSize = 100
        val types = CinematicEngineType.values()
        val prebuiltMetrics = (0 until alertBatchSize).map { i ->
            val type = types[i % types.size]
            val isLatencyBreach = i % 4 == 0
            val isMemoryBreach = i % 5 == 0
            EnginePerformanceMetric(
                engineNumber = type.engineNumber,
                engineName = type.title,
                taskName = "alert_probe_$i",
                executionTimeMs = if (isLatencyBreach) 650L else 24L,
                memoryUsedMb = if (isMemoryBreach) 540.0 else 96.0,
                memoryDeltaMb = 4.5,
                state = EngineState.COMPLETED,
                timestamp = 1_700_000_000_000L + i
            )
        }

        val result = runBenchmark(
            name = "alerting_threshold_evaluation_burst",
            category = "Alerting",
            description = "Evaluate a burst of 100 mixed healthy/warning/critical metrics in AlertingSystem",
            defaultWarmup = 5,
            defaultIterations = 25,
            operationsPerIteration = alertBatchSize,
            thresholdMaxMeanMs = 500.0
        ) {
            val telemetry = EngineTelemetry(maxEntriesPerEngine = 100)
            val alerting = AlertingSystem(
                telemetryLogger = telemetry,
                initialThresholds = EngineAlertThresholds(
                    memoryThresholdMb = 256.0,
                    criticalMemoryThresholdMb = 512.0,
                    latencyThresholdMs = 100L,
                    criticalLatencyThresholdMs = 500L
                )
            )
            try {
                var triggered = 0
                for (metric in prebuiltMetrics) {
                    triggered += alerting.evaluateMetric(metric).size
                }
                assertTrue(triggered > 0)
                assertTrue(alerting.uiState.value.totalAlertsTriggered == triggered)
            } finally {
                alerting.close()
            }
        }
        assertTrue(
            "Mean alerting burst time ${result.meanMs}ms exceeded budget ${result.thresholdMaxMeanMs}ms",
            result.passed
        )
    }

    private fun runBenchmark(
        name: String,
        category: String,
        description: String,
        defaultWarmup: Int,
        defaultIterations: Int,
        operationsPerIteration: Int,
        thresholdMaxMeanMs: Double,
        block: () -> Unit
    ): BenchmarkSampleResult {
        val warmupIterations = System.getProperty("cinema.benchmark.warmup")
            ?.toIntOrNull()
            ?.coerceAtLeast(1)
            ?: defaultWarmup
        val measuredIterations = System.getProperty("cinema.benchmark.iterations")
            ?.toIntOrNull()
            ?.coerceAtLeast(1)
            ?: defaultIterations

        repeat(warmupIterations) {
            block()
        }

        val samplesMs = DoubleArray(measuredIterations)
        for (i in 0 until measuredIterations) {
            val startNanos = System.nanoTime()
            block()
            val elapsedNanos = System.nanoTime() - startNanos
            samplesMs[i] = elapsedNanos / 1_000_000.0
        }

        val sorted = samplesMs.sortedArray()
        val totalMs = samplesMs.sum()
        val meanMs = totalMs / measuredIterations
        val minMs = sorted.first()
        val maxMs = sorted.last()
        val p50Ms = percentile(sorted, 50.0)
        val p95Ms = percentile(sorted, 95.0)
        val p99Ms = percentile(sorted, 99.0)
        val variance = samplesMs.sumOf { value ->
            val diff = value - meanMs
            diff * diff
        } / measuredIterations
        val stdDevMs = sqrt(variance)
        val opsPerSecond = if (totalMs > 0.0) {
            (measuredIterations.toDouble() * operationsPerIteration) / (totalMs / 1_000.0)
        } else {
            0.0
        }

        val result = BenchmarkSampleResult(
            name = name,
            category = category,
            description = description,
            warmupIterations = warmupIterations,
            measuredIterations = measuredIterations,
            operationsPerIteration = operationsPerIteration,
            minMs = round3(minMs),
            meanMs = round3(meanMs),
            p50Ms = round3(p50Ms),
            p95Ms = round3(p95Ms),
            p99Ms = round3(p99Ms),
            maxMs = round3(maxMs),
            stdDevMs = round3(stdDevMs),
            totalMs = round3(totalMs),
            opsPerSecond = round2(opsPerSecond),
            thresholdMaxMeanMs = thresholdMaxMeanMs,
            passed = meanMs <= thresholdMaxMeanMs
        )

        recordedResults.add(result)
        return result
    }

    private fun percentile(sortedValues: DoubleArray, percentile: Double): Double {
        if (sortedValues.isEmpty()) return 0.0
        val rank = ceil((percentile / 100.0) * sortedValues.size).toInt().coerceIn(1, sortedValues.size)
        return sortedValues[rank - 1]
    }

    companion object {
        private val recordedResults = Collections.synchronizedList(mutableListOf<BenchmarkSampleResult>())

        @JvmStatic
        @BeforeClass
        fun resetRecordedResults() {
            recordedResults.clear()
        }

        @JvmStatic
        @AfterClass
        fun writeJsonBenchmarkArtifact() {
            val snapshot = synchronized(recordedResults) { recordedResults.toList() }
            if (snapshot.isEmpty()) return

            val outputPath = System.getProperty("cinema.benchmark.outputFile")
                ?: "build/reports/benchmarks/cinema-engine-benchmark.json"
            val outputFile = File(outputPath)
            outputFile.parentFile?.mkdirs()

            val runtime = Runtime.getRuntime()
            val totalMeasuredMs = round3(snapshot.sumOf { it.totalMs })
            val passedCount = snapshot.count { it.passed }
            val slowest = snapshot.maxByOrNull { it.meanMs }?.name.orEmpty()
            val fastest = snapshot.minByOrNull { it.meanMs }?.name.orEmpty()
            val maxHeapMb = runtime.maxMemory() / (1024L * 1024L)

            val json = buildString {
                appendLine("{")
                appendLine("  \"schemaVersion\": \"1.0.0\",")
                appendLine("  \"suite\": \"benchmarkCinemaEngine\",")
                appendLine("  \"targetPackage\": \"com.example.engines\",")
                appendLine("  \"generatedAtUtc\": \"${escapeJson(Instant.now().toString())}\",")
                appendLine("  \"environment\": {")
                appendLine("    \"javaVersion\": \"${escapeJson(System.getProperty("java.version") ?: "unknown")}\",")
                appendLine("    \"osName\": \"${escapeJson(System.getProperty("os.name") ?: "unknown")}\",")
                appendLine("    \"osArch\": \"${escapeJson(System.getProperty("os.arch") ?: "unknown")}\",")
                appendLine("    \"availableProcessors\": ${runtime.availableProcessors()},")
                appendLine("    \"maxHeapMb\": $maxHeapMb")
                appendLine("  },")
                appendLine("  \"summary\": {")
                appendLine("    \"totalBenchmarks\": ${snapshot.size},")
                appendLine("    \"passedBenchmarks\": $passedCount,")
                appendLine("    \"totalMeasuredDurationMs\": ${formatDecimal(totalMeasuredMs, 3)},")
                appendLine("    \"slowestBenchmark\": \"${escapeJson(slowest)}\",")
                appendLine("    \"fastestBenchmark\": \"${escapeJson(fastest)}\"")
                appendLine("  },")
                appendLine("  \"benchmarks\": [")
                snapshot.forEachIndexed { index, item ->
                    val trailingComma = if (index < snapshot.lastIndex) "," else ""
                    appendLine("    {")
                    appendLine("      \"name\": \"${escapeJson(item.name)}\",")
                    appendLine("      \"category\": \"${escapeJson(item.category)}\",")
                    appendLine("      \"description\": \"${escapeJson(item.description)}\",")
                    appendLine("      \"unit\": \"ms\",")
                    appendLine("      \"warmupIterations\": ${item.warmupIterations},")
                    appendLine("      \"measuredIterations\": ${item.measuredIterations},")
                    appendLine("      \"operationsPerIteration\": ${item.operationsPerIteration},")
                    appendLine("      \"minMs\": ${formatDecimal(item.minMs, 3)},")
                    appendLine("      \"meanMs\": ${formatDecimal(item.meanMs, 3)},")
                    appendLine("      \"p50Ms\": ${formatDecimal(item.p50Ms, 3)},")
                    appendLine("      \"p95Ms\": ${formatDecimal(item.p95Ms, 3)},")
                    appendLine("      \"p99Ms\": ${formatDecimal(item.p99Ms, 3)},")
                    appendLine("      \"maxMs\": ${formatDecimal(item.maxMs, 3)},")
                    appendLine("      \"stdDevMs\": ${formatDecimal(item.stdDevMs, 3)},")
                    appendLine("      \"totalMs\": ${formatDecimal(item.totalMs, 3)},")
                    appendLine("      \"opsPerSecond\": ${formatDecimal(item.opsPerSecond, 2)},")
                    appendLine("      \"thresholdMaxMeanMs\": ${formatDecimal(item.thresholdMaxMeanMs, 3)},")
                    appendLine("      \"passed\": ${item.passed}")
                    appendLine("    }$trailingComma")
                }
                appendLine("  ]")
                appendLine("}")
            }

            outputFile.writeText(json, Charsets.UTF_8)
        }

        private fun round3(value: Double): Double =
            String.format(Locale.US, "%.3f", value).toDouble()

        private fun round2(value: Double): Double =
            String.format(Locale.US, "%.2f", value).toDouble()

        private fun formatDecimal(value: Double, decimals: Int): String =
            String.format(Locale.US, "%.${decimals}f", value)

        private fun escapeJson(value: String): String = buildString(value.length + 8) {
            for (ch in value) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
        }
    }
}
