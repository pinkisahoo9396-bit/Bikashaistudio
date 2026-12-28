// Top-level build file where you can add configuration options common to all sub-projects/modules.
import java.time.Duration
import java.time.Instant
import java.util.Locale

plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.android.library) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
  alias(libs.plugins.secrets) apply false
  alias(libs.plugins.google.services) apply false
  alias(libs.plugins.hilt.android) apply false
  alias(libs.plugins.owasp.dependencycheck)
}

dependencyCheck {
  // Include test configurations explicitly so test-related dependencies in :app are audited.
  skipTestGroups = false
  scanConfigurations = listOf(
    "debugUnitTestCompileClasspath",
    "debugUnitTestRuntimeClasspath",
    "debugAndroidTestCompileClasspath",
    "debugAndroidTestRuntimeClasspath",
    "pitestRuntime"
  )
  formats = listOf("HTML", "JSON", "SARIF")
  outputDirectory.set(layout.buildDirectory.dir("reports/dependency-check"))
  failBuildOnCVSS = providers.gradleProperty("owaspFailBuildOnCvss")
    .map { it.toFloat() }
    .orElse(7.0f)
    .get()
  autoUpdate = providers.gradleProperty("owaspAutoUpdate")
    .map { it.equals("true", ignoreCase = true) }
    .orElse(true)
    .get()
  data {
    directory.set(
      providers.gradleProperty("owaspDataDir")
        .orElse(File(gradle.gradleUserHomeDir, "dependency-check-data").absolutePath)
        .get()
    )
  }
  val resolvedNvdApiKey = System.getenv("NVD_API_KEY")
    ?.trim()
    ?.takeIf { it.isNotEmpty() }
    ?: providers.gradleProperty("nvdApiKey").orNull
      ?.trim()
      ?.takeIf { it.isNotEmpty() }
  nvd {
    if (resolvedNvdApiKey != null) {
      apiKey = resolvedNvdApiKey
    }
    delay = providers.gradleProperty("owaspNvdDelayMs")
      .map { it.toInt() }
      .orElse(if (resolvedNvdApiKey == null) 8000 else 1500)
      .get()
    maxRetryCount = providers.gradleProperty("owaspNvdMaxRetryCount")
      .map { it.toInt() }
      .orElse(10)
      .get()
    validForHours = providers.gradleProperty("owaspNvdValidForHours")
      .map { it.toInt() }
      .orElse(24)
      .get()
  }
  analyzers {
    assemblyEnabled = false
    nodeAudit {
      enabled = false
    }
    nodePackage {
      enabled = false
    }
    retirejs {
      enabled = false
    }
  }
}

tasks.register<Delete>("cleanCIArtifacts") {
  group = "cleanup"
  description = "Deletes stale CI reports and benchmark artifacts from build/reports across the root project and :app module."
  dependsOn(":app:cleanCIArtifacts")
  delete(layout.buildDirectory.dir("reports"))
}

abstract class ClearTestDependencyCachesTask : DefaultTask() {

  @get:Input
  abstract val gradleUserHomePath: Property<String>

  @get:Input
  abstract val testDependencyCoordinates: ListProperty<String>

  @get:Input
  abstract val localTestCachePaths: ListProperty<String>

  @get:Input
  abstract val dryRun: Property<Boolean>

  @TaskAction
  fun clearCaches() {
    val isDryRun = dryRun.get()
    val filesCacheRoot = File(gradleUserHomePath.get(), "caches/modules-2/files-2.1")
    var removedEntries = 0
    var reclaimedBytes = 0L

    if (filesCacheRoot.isDirectory) {
      for (coord in testDependencyCoordinates.get()) {
        val targetDir = File(filesCacheRoot, coord)
        if (!targetDir.exists()) continue

        val dirBytes = computeSizeBytes(targetDir)
        if (isDryRun) {
          logger.lifecycle("[dryRun] Would clear Gradle test dependency cache: ${targetDir.absolutePath} (${formatBytes(dirBytes)})")
          removedEntries += 1
          reclaimedBytes += dirBytes
        } else if (targetDir.deleteRecursively()) {
          logger.lifecycle("Cleared Gradle test dependency cache: ${targetDir.absolutePath} (${formatBytes(dirBytes)})")
          removedEntries += 1
          reclaimedBytes += dirBytes
        } else {
          logger.warn("Could not fully delete Gradle test dependency cache: ${targetDir.absolutePath}")
        }
      }
    } else {
      logger.lifecycle("Gradle module files cache not found at ${filesCacheRoot.absolutePath}; skipping module cache cleanup.")
    }

    for (localPath in localTestCachePaths.get()) {
      val localDir = File(localPath)
      if (!localDir.exists()) continue

      val dirBytes = computeSizeBytes(localDir)
      if (isDryRun) {
        logger.lifecycle("[dryRun] Would clear local test cache: ${localDir.absolutePath} (${formatBytes(dirBytes)})")
        removedEntries += 1
        reclaimedBytes += dirBytes
      } else if (localDir.deleteRecursively()) {
        logger.lifecycle("Cleared local test cache: ${localDir.absolutePath} (${formatBytes(dirBytes)})")
        removedEntries += 1
        reclaimedBytes += dirBytes
      } else {
        logger.warn("Could not fully delete local test cache: ${localDir.absolutePath}")
      }
    }

    val modeLabel = if (isDryRun) "[dryRun] Matched" else "Cleared"
    logger.lifecycle(
      "$modeLabel $removedEntries test-dependency/test-execution cache directory(ies) (${formatBytes(reclaimedBytes)})."
    )
  }

  private fun computeSizeBytes(file: File): Long {
    if (!file.exists()) return 0L
    if (file.isFile) return file.length()
    return file.walkTopDown().filter { it.isFile }.sumOf { it.length() }
  }

  private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
  }
}

tasks.register<ClearTestDependencyCachesTask>("clearTestDependencyCaches") {
  group = "cleanup"
  description = "Clears Gradle module caches for test-related dependencies (JUnit, Robolectric, Hilt Testing, Coroutines Test, Compose UI Test, PITest, JaCoCo) and stale local test caches."
  outputs.upToDateWhen { false }

  gradleUserHomePath.set(gradle.gradleUserHomeDir.absolutePath)
  testDependencyCoordinates.set(
    listOf(
      "junit/junit",
      "org.robolectric",
      "org.pitest",
      "org.jacoco",
      "androidx.test",
      "androidx.test.ext",
      "androidx.test.espresso",
      "androidx.compose.ui/ui-test-junit4",
      "androidx.compose.ui/ui-test-manifest",
      "com.google.dagger/hilt-android-testing",
      "org.jetbrains.kotlinx/kotlinx-coroutines-test"
    )
  )
  localTestCachePaths.set(
    listOf(
      layout.projectDirectory.dir("app/build/test-results").asFile.absolutePath,
      layout.projectDirectory.dir("app/build/jacoco").asFile.absolutePath,
      layout.projectDirectory.dir("app/build/tmp/testCinemaEngine").asFile.absolutePath,
      layout.projectDirectory.dir("app/build/tmp/testDebugUnitTest").asFile.absolutePath
    )
  )
  dryRun.set(
    providers.gradleProperty("dryRun")
      .map { it.equals("true", ignoreCase = true) }
      .orElse(false)
  )
}

tasks.named("dependencyCheckAggregate") {
  notCompatibleWithConfigurationCache(
    "OWASP Dependency-Check Aggregate task accesses Project instances at execution time."
  )
}

tasks.register("auditTestDependencies") {
  group = "verification"
  description = "Audits test-related dependencies across the project for known vulnerabilities using OWASP Dependency-Check and generates HTML, JSON, and SARIF reports."
  dependsOn("dependencyCheckAggregate")

  val reportDirPath = layout.buildDirectory.dir("reports/dependency-check").get().asFile.absolutePath
  doLast {
    logger.lifecycle("OWASP Dependency-Check test-dependency audit reports generated in: $reportDirPath")
  }
}

tasks.register("analyzeTestPerformance") {
  group = "verification"
  description = "Delegates to :app:analyzeTestPerformance to compare cinema-engine-benchmark.json against the performance baseline and fail on critical regressions (>10% slowdown)."
  dependsOn(":app:analyzeTestPerformance")
}

abstract class DeleteStaleCIArtifactsTask : DefaultTask() {

  @get:Input
  abstract val reportDirectoryPaths: ListProperty<String>

  @get:Input
  abstract val maxAgeDays: Property<Long>

  @get:Input
  abstract val dryRun: Property<Boolean>

  @TaskAction
  fun deleteStaleArtifacts() {
    val retentionDays = maxAgeDays.get().coerceAtLeast(0L)
    val isDryRun = dryRun.get()
    val cutoffInstant = Instant.now().minus(Duration.ofDays(retentionDays))
    val cutoffEpochMs = cutoffInstant.toEpochMilli()

    var scannedFiles = 0
    var deletedFiles = 0
    var reclaimedBytes = 0L
    var prunedDirs = 0

    for (dirPath in reportDirectoryPaths.get()) {
      val rootDir = File(dirPath)
      if (!rootDir.exists() || !rootDir.isDirectory) {
        logger.lifecycle("Reports directory does not exist (skipping): ${rootDir.absolutePath}")
        continue
      }

      rootDir.walkTopDown()
        .filter { it.isFile }
        .forEach { file ->
          scannedFiles += 1
          if (file.lastModified() < cutoffEpochMs) {
            val fileSize = file.length()
            if (isDryRun) {
              logger.lifecycle(
                "[dryRun] Would delete stale report artifact (>${retentionDays}d): ${file.absolutePath} (${formatBytes(fileSize)})"
              )
              deletedFiles += 1
              reclaimedBytes += fileSize
            } else if (file.delete()) {
              deletedFiles += 1
              reclaimedBytes += fileSize
            } else {
              logger.warn("Failed to delete stale report artifact: ${file.absolutePath}")
            }
          }
        }

      if (!isDryRun) {
        // Prune empty subdirectories left behind after deleting stale files (preserve rootDir itself)
        rootDir.walkBottomUp()
          .filter { it.isDirectory && it != rootDir }
          .forEach { subDir ->
            val children = subDir.listFiles()
            if (children != null && children.isEmpty() && subDir.delete()) {
              prunedDirs += 1
            }
          }
      }
    }

    val verb = if (isDryRun) "[dryRun] Matched" else "Deleted"
    logger.lifecycle(
      "$verb $deletedFiles stale file(s) older than $retentionDays day(s) (cutoff=$cutoffInstant) out of $scannedFiles scanned file(s); reclaimed ${formatBytes(reclaimedBytes)}, pruned $prunedDirs empty dir(s)."
    )
  }

  private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
  }
}

tasks.register<DeleteStaleCIArtifactsTask>("deleteStaleCIArtifacts") {
  group = "cleanup"
  description = "Identifies and removes files in build/reports (root and :app) older than 7 days before CI builds."
  outputs.upToDateWhen { false }

  reportDirectoryPaths.set(
    listOf(
      layout.buildDirectory.dir("reports").get().asFile.absolutePath,
      layout.projectDirectory.dir("app/build/reports").asFile.absolutePath
    )
  )
  maxAgeDays.set(
    providers.gradleProperty("staleArtifactMaxAgeDays")
      .map { it.toLong() }
      .orElse(7L)
  )
  dryRun.set(
    providers.gradleProperty("dryRun")
      .map { it.equals("true", ignoreCase = true) }
      .orElse(false)
  )
}

tasks.register("generateBenchmarkTrendReport") {
  group = "verification"
  description = "Delegates to :app:generateBenchmarkTrendReport to aggregate historical cinema-engine-benchmark.json artifacts and render a D3.js performance trend line chart."
  dependsOn(":app:generateBenchmarkTrendReport")
}

abstract class CleanDependencyCacheTask : DefaultTask() {

  @get:Input
  abstract val targetDirectoryPaths: ListProperty<String>

  @get:Input
  abstract val dryRun: Property<Boolean>

  @TaskAction
  fun cleanDirectories() {
    val isDryRun = dryRun.get()
    var cleanedDirs = 0
    var removedFiles = 0
    var reclaimedBytes = 0L

    for (dirPath in targetDirectoryPaths.get()) {
      val dir = File(dirPath)
      if (!dir.exists()) {
        logger.lifecycle("Build purity target does not exist (skipping): ${dir.absolutePath}")
        continue
      }

      var fileCount = 0
      var dirBytes = 0L
      dir.walkTopDown().filter { it.isFile }.forEach { file ->
        fileCount += 1
        dirBytes += file.length()
      }

      if (isDryRun) {
        logger.lifecycle(
          "[dryRun] Would clean build purity directory: ${dir.absolutePath} ($fileCount file(s), ${formatBytes(dirBytes)})"
        )
        cleanedDirs += 1
        removedFiles += fileCount
        reclaimedBytes += dirBytes
      } else if (dir.deleteRecursively()) {
        logger.lifecycle(
          "Cleaned build purity directory: ${dir.absolutePath} ($fileCount file(s), ${formatBytes(dirBytes)})"
        )
        cleanedDirs += 1
        removedFiles += fileCount
        reclaimedBytes += dirBytes
      } else {
        throw GradleException("Failed to fully clean build purity directory: ${dir.absolutePath}")
      }
    }

    val verb = if (isDryRun) "[dryRun] Matched" else "Cleaned"
    logger.lifecycle(
      "$verb $cleanedDirs build cache directory(ies) ($removedFiles file(s), ${formatBytes(reclaimedBytes)})."
    )
  }

  private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
  }
}

tasks.register<CleanDependencyCacheTask>("cleanDependencyCache") {
  group = "cleanup"
  description = "Deletes app/build/intermediates and app/build/generated directories to ensure build purity in CI (supports -PdryRun=true)."
  outputs.upToDateWhen { false }

  targetDirectoryPaths.set(
    listOf(
      layout.projectDirectory.dir("app/build/intermediates").asFile.absolutePath,
      layout.projectDirectory.dir("app/build/generated").asFile.absolutePath
    )
  )
  dryRun.set(
    providers.gradleProperty("dryRun")
      .map { it.equals("true", ignoreCase = true) }
      .orElse(false)
  )
}

