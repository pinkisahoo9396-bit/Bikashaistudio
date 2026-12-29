import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.time.Duration
import java.time.Instant
import java.util.Locale
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
  alias(libs.plugins.hilt.android)
  jacoco
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.bikashcinema.kmp"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      isCrunchPngs = false
      isJniDebuggable = false
      isPseudoLocalesEnabled = false
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile>().configureEach {
  compilerOptions {
    freeCompilerArgs.add("-Xbackend-threads=2")
  }
}

tasks.withType<JavaCompile>().configureEach {
  options.isIncremental = true
  options.compilerArgs.add("-Xlint:none")
}

composeCompiler {
  includeSourceInformation.set(false)
  includeTraceMarkers.set(false)
}

ksp {
  arg("dagger.fastInit", "enabled")
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

val pitestRuntime by configurations.creating {
  description = "Isolated classpath for PITest mutation testing CLI."
  isCanBeConsumed = false
  isCanBeResolved = true
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(project(":core-database"))
  implementation(project(":core-engines"))
  implementation(project(":core-production"))
  implementation(project(":feature-enterprise"))
  pitestRuntime(libs.pitest.command.line)
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions) // Unused
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  // implementation(libs.androidx.compose.ui.tooling.preview) // Unused (no @Preview annotations)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences) // Unused
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi) // Unused
  implementation(libs.firebase.ai)
  // Firestore and Auth persistence dependencies:
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.play.services.auth)
  implementation(libs.firebase.appcheck.recaptcha)
  debugImplementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // debugImplementation(libs.logging.interceptor) // Unused
  // implementation(libs.moshi.kotlin) // Unused
  implementation(libs.okhttp)
  // implementation(libs.play.services.location) // Unused
  // implementation(libs.retrofit) // Unused
  implementation(libs.hilt.android)
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.ui)
  implementation(libs.androidx.media3.transformer)
  implementation(libs.androidx.media3.effect)
  implementation(libs.androidx.media3.common)
  implementation(libs.androidx.media3.exoplayer.hls)
  implementation(libs.androidx.media3.exoplayer.dash)
  implementation(libs.androidx.work.runtime.ktx)
  testImplementation(libs.androidx.work.testing)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.hilt.android.testing)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  // debugImplementation(libs.androidx.compose.ui.tooling) // Unused in runtime/tests; slows debug dexing
  // Room KSP compiler now runs exclusively inside :core-database (isolating Room from Compose/Hilt).
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen) // Unused — no @JsonClass annotations in project
  "ksp"(libs.hilt.compiler)
  "kspTest"(libs.hilt.compiler)
}

tasks.withType<Test> {
  failFast = false
  timeout.set(Duration.ofMinutes(10))
  listOf(
    "robolectric.offline",
    "robolectric.dependency.dir",
    "robolectric.dependency.repo.url"
  ).forEach { prop ->
    System.getProperty(prop)?.let { systemProperty(prop, it) }
  }
  if (System.getProperty("robolectric.dependency.dir") == null &&
      System.getProperty("robolectric.dependency.repo.url") == null) {
    val preCachedSdk36Dir = file("/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7")
    if (preCachedSdk36Dir.isDirectory) {
      systemProperty("robolectric.offline", "true")
      systemProperty("robolectric.dependency.dir", preCachedSdk36Dir.absolutePath)
    }
  }
  testLogging {
    events("passed", "failed", "skipped")
  }
  val skipJacoco = providers.gradleProperty("skipJacoco")
    .map { it.equals("true", ignoreCase = true) }
    .orElse(false)
  extensions.configure<JacocoTaskExtension> {
    isEnabled = !skipJacoco.get()
    isIncludeNoLocationClasses = true
    excludes = listOf("jdk.internal.*")
  }
}

val jacocoGeneratedExclusions = listOf(
  "**/R.class",
  "**/R$*.class",
  "**/BuildConfig.*",
  "**/Manifest*.*",
  "**/*Test*.*",
  "android/**/*.*",
  "androidx/**/*.*",
  "**/*_HiltModules*.*",
  "**/Hilt_*.*",
  "**/*_Factory*.*",
  "**/*_MembersInjector*.*",
  "**/*_Provide*Factory*.*",
  "**/*_ComponentTreeDeps*.*",
  "**/*_GeneratedInjector*.*",
  "**/dagger/hilt/**/*.*",
  "**/hilt_aggregated_deps/**/*.*",
  "**/*_Impl*.*",
  "**/*JsonAdapter*.*",
  "**/ComposableSingletons*.*",
  "**/*\$Lambda$*.*"
)

val mainSrcDirs = files(
  "${project.projectDir}/src/main/java",
  "${project.projectDir}/src/main/kotlin"
)

val debugKotlinClassesDir = layout.buildDirectory.dir(
  "intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes"
)
val debugJavaClassesDir = layout.buildDirectory.dir(
  "intermediates/javac/debug/compileDebugJavaWithJavac/classes"
)

tasks.register<JacocoReport>("jacocoTestReport") {
  group = "verification"
  description = "Generates JaCoCo HTML, XML, and CSV unit test coverage reports for the entire debug build."
  dependsOn("testDebugUnitTest")

  reports {
    xml.required.set(true)
    html.required.set(true)
    csv.required.set(true)
    xml.outputLocation.set(layout.buildDirectory.file("reports/jacoco/jacocoTestReport/jacocoTestReport.xml"))
    html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco/jacocoTestReport/html"))
    csv.outputLocation.set(layout.buildDirectory.file("reports/jacoco/jacocoTestReport/jacocoTestReport.csv"))
  }

  sourceDirectories.setFrom(mainSrcDirs)
  classDirectories.setFrom(
    files(
      fileTree(debugKotlinClassesDir) { exclude(jacocoGeneratedExclusions) },
      fileTree(debugJavaClassesDir) { exclude(jacocoGeneratedExclusions) }
    )
  )
  executionData.setFrom(
    fileTree(layout.buildDirectory) {
      include(
        "jacoco/testDebugUnitTest.exec",
        "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec"
      )
    }
  )
}

val testCinemaEngineTask = tasks.register<Test>("testCinemaEngine") {
  group = "verification"
  description = "Runs the CinemaEngine (com.example.engines), Hilt DI, and engine contract unit test suites in parallel with JaCoCo instrumentation."

  // Parallel JVM forks speed up com.example.engines and companion suites while keeping
  // Robolectric environments and engine singletons isolated per worker process.
  val availableCores = Runtime.getRuntime().availableProcessors()
  val defaultParallelForks = if (availableCores <= 1) 1 else (availableCores / 2).coerceIn(2, 4)
  maxParallelForks = providers.gradleProperty("cinemaEngineMaxParallelForks")
    .map { it.toInt().coerceAtLeast(1) }
    .orElse(defaultParallelForks)
    .get()
  forkEvery = 0L
  maxHeapSize = "1024m"

  filter {
    includeTestsMatching("com.example.engines.HiltEngineInjectionTest")
    includeTestsMatching("com.example.engines.AlertingSystemTest")
    includeTestsMatching("com.example.engines.BaseEngineTest")
    includeTestsMatching("com.example.engines.CinematicEngineRegistryTest")
    includeTestsMatching("com.example.engines.CinematicEngineRegistryLifecycleAndDependencyTest")
    includeTestsMatching("com.example.engines.CinematicEngineRegistryConcurrencyStressTest")
    includeTestsMatching("com.example.engines.CinematicTestDataFactoryTest")
    includeTestsMatching("com.example.engines.EngineContractsTest")
    includeTestsMatching("com.example.engines.EngineControllerTest")
    includeTestsMatching("com.example.engines.EngineTelemetryTest")
    includeTestsMatching("com.example.engines.ProjectFactoryEnginesTest")
    includeTestsMatching("com.example.ProjectFactoryEngineContractTest")
    includeTestsMatching("com.example.FiveEnginesCompletionTest")
    includeTestsMatching("com.example.EngineDiagnosticUnitTest")
    includeTestsMatching("com.example.EnginePersistenceUnitTest")
    includeTestsMatching("com.example.EngineStatusViewModelTest")
    includeTestsMatching("com.example.security.SecurityEncryptedSecretManagerTest")
    includeTestsMatching("com.example.EncryptedSecretManagerTest")
  }

  dependsOn(
    "compileDebugUnitTestKotlin",
    "compileDebugUnitTestJavaWithJavac",
    "hiltJavaCompileDebugUnitTest",
    "transformDebugUnitTestClassesWithAsm",
    "transformDebugClassesWithAsm",
    "processDebugUnitTestJavaRes",
    "generateDebugUnitTestConfig",
    "packageDebugUnitTestForUnitTest"
  )
  testClassesDirs = files(providers.provider { tasks.named<Test>("testDebugUnitTest").get().testClassesDirs })
  classpath = files(providers.provider { tasks.named<Test>("testDebugUnitTest").get().classpath })
}

tasks.register<JacocoReport>("jacocoCinemaEngineReport") {
  group = "verification"
  description = "Generates JaCoCo HTML, XML, and CSV unit test coverage reports scoped to the CinemaEngine module (com.example.engines)."
  dependsOn("testCinemaEngine", "compileDebugKotlin", "compileDebugJavaWithJavac")
  mustRunAfter("testDebugUnitTest")

  reports {
    xml.required.set(true)
    html.required.set(true)
    csv.required.set(true)
    xml.outputLocation.set(layout.buildDirectory.file("reports/jacoco/jacocoCinemaEngineReport/jacocoCinemaEngineReport.xml"))
    html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco/jacocoCinemaEngineReport/html"))
    csv.outputLocation.set(layout.buildDirectory.file("reports/jacoco/jacocoCinemaEngineReport/jacocoCinemaEngineReport.csv"))
  }

  sourceDirectories.setFrom(mainSrcDirs)
  classDirectories.setFrom(
    files(
      fileTree(debugKotlinClassesDir) {
        include("com/example/engines/**/*.class")
        exclude(jacocoGeneratedExclusions)
      },
      fileTree(debugJavaClassesDir) {
        include("com/example/engines/**/*.class")
        exclude(jacocoGeneratedExclusions)
      }
    )
  )
  executionData.setFrom(
    fileTree(layout.buildDirectory) {
      include(
        "jacoco/testCinemaEngine.exec",
        "jacoco/testDebugUnitTest.exec",
        "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec"
      )
    }
  )
}

val pitestCinemaEngineTask = tasks.register<JavaExec>("pitestCinemaEngine") {
  group = "verification"
  description = "Runs PITest mutation testing on the com.example.engines package and generates HTML, XML, and CSV mutation reports."

  mainClass.set("org.pitest.mutationtest.commandline.MutationCoverageReport")
  maxHeapSize = "1536m"

  val availableCores = Runtime.getRuntime().availableProcessors()
  val defaultThreads = if (availableCores <= 1) 1 else (availableCores / 2).coerceIn(2, 4)
  val pitestThreads = providers.gradleProperty("pitestThreads")
    .map { it.toInt().coerceAtLeast(1) }
    .orElse(defaultThreads)
    .get()
  val pitestTargetClasses = providers.gradleProperty("pitestTargetClasses")
    .orElse("com.example.engines.*")
    .get()
  val pitestTargetTests = providers.gradleProperty("pitestTargetTests")
    .orElse(
      listOf(
        "com.example.engines.AlertingSystemTest",
        "com.example.engines.CinematicEngineRegistryTest",
        "com.example.engines.CinematicEngineRegistryLifecycleAndDependencyTest",
        "com.example.engines.CinematicEngineRegistryConcurrencyStressTest",
        "com.example.engines.EngineContractsTest",
        "com.example.engines.EngineControllerTest",
        "com.example.engines.EngineTelemetryTest",
        "com.example.engines.ProjectFactoryEnginesTest"
      ).joinToString(",")
    )
    .get()

  val reportDir = layout.buildDirectory.dir("reports/pitest/cinemaEngine").get().asFile
  val kotlinClassesPath = debugKotlinClassesDir.get().asFile.absolutePath
  val javaClassesPath = debugJavaClassesDir.get().asFile.absolutePath
  val transformedClassesPath = layout.buildDirectory
    .dir("intermediates/classes/debug/transformDebugClassesWithAsm/dirs")
    .get().asFile.absolutePath
  val runtimeClassesJarPath = layout.buildDirectory
    .file("intermediates/runtime_app_classes_jar/debug/bundleDebugClassesToRuntimeJar/classes.jar")
    .get().asFile.absolutePath
  val compileClassesJarPath = layout.buildDirectory
    .file("intermediates/compile_app_classes_jar/debug/bundleDebugClassesToCompileJar/classes.jar")
    .get().asFile.absolutePath
  val sourcePath = "${project.projectDir}/src/main/java"

  doFirst {
    reportDir.mkdirs()
  }

  args(
    "--reportDir", reportDir.absolutePath,
    "--targetClasses", pitestTargetClasses,
    "--targetTests", pitestTargetTests,
    "--sourceDirs", sourcePath,
    "--mutableCodePaths", "$runtimeClassesJarPath,$compileClassesJarPath,$transformedClassesPath,$kotlinClassesPath,$javaClassesPath",
    "--excludedClasses", "*Hilt*,*_Factory*,*_MembersInjector*,*ComposableSingletons*,*\$DefaultImpls*,*\$WhenMappings*",
    "--mutators", "DEFAULTS",
    "--outputFormats", "HTML,XML,CSV",
    "--timestampedReports", "false",
    "--threads", pitestThreads.toString(),
    "--failWhenNoMutations", "true"
  )

  dependsOn(
    "compileDebugKotlin",
    "compileDebugJavaWithJavac",
    "compileDebugUnitTestKotlin",
    "compileDebugUnitTestJavaWithJavac",
    "hiltJavaCompileDebugUnitTest",
    "transformDebugUnitTestClassesWithAsm",
    "transformDebugClassesWithAsm",
    "processDebugUnitTestJavaRes",
    "generateDebugUnitTestConfig",
    "packageDebugUnitTestForUnitTest"
  )
  classpath = files(
    pitestRuntime,
    providers.provider { tasks.named<Test>("testDebugUnitTest").get().testClassesDirs },
    providers.provider { tasks.named<Test>("testDebugUnitTest").get().classpath }
  )
}

abstract class GenerateCoverageBadgeTask : DefaultTask() {

  @get:InputFile
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val jacocoHtmlReport: RegularFileProperty

  @get:Input
  abstract val badgeLabel: Property<String>

  @get:OutputFile
  abstract val outputSvgFile: RegularFileProperty

  @TaskAction
  fun generate() {
    val htmlFile = jacocoHtmlReport.get().asFile
    require(htmlFile.exists()) {
      "JaCoCo HTML report not found at ${htmlFile.absolutePath}. Run :app:jacocoCinemaEngineReport first."
    }

    val html = htmlFile.readText(Charsets.UTF_8)
    val theadMatch = Regex("<thead[^>]*>(.*?)</thead>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
      .find(html)
      ?: error("Could not locate <thead> summary headers in ${htmlFile.absolutePath}")
    val tfootMatch = Regex("<tfoot[^>]*>(.*?)</tfoot>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
      .find(html)
      ?: error("Could not locate <tfoot> summary totals in ${htmlFile.absolutePath}")

    val cellRegex = Regex("<td[^>]*>(.*?)</td>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val stripTagsRegex = Regex("<[^>]+>")

    val headers = cellRegex.findAll(theadMatch.groupValues[1])
      .map { stripTagsRegex.replace(it.groupValues[1], "").trim() }
      .toList()
    val totals = cellRegex.findAll(tfootMatch.groupValues[1])
      .map { stripTagsRegex.replace(it.groupValues[1], "").trim() }
      .toList()

    val linesIndex = headers.indexOfFirst { it.equals("Lines", ignoreCase = true) }
    require(linesIndex > 0 && linesIndex < totals.size) {
      "Could not locate 'Lines' column in JaCoCo HTML headers: $headers"
    }

    val missedLines = totals[linesIndex - 1].replace(",", "").replace("\u00A0", "").trim().toLongOrNull()
      ?: error("Failed to parse missed lines count from '${totals[linesIndex - 1]}'")
    val totalLines = totals[linesIndex].replace(",", "").replace("\u00A0", "").trim().toLongOrNull()
      ?: error("Failed to parse total lines count from '${totals[linesIndex]}'")

    val coveredLines = (totalLines - missedLines).coerceAtLeast(0L)
    val lineCoveragePct = if (totalLines > 0L) {
      (coveredLines.toDouble() / totalLines.toDouble()) * 100.0
    } else {
      0.0
    }

    val label = badgeLabel.get()
    val valueText = String.format(Locale.US, "%.1f%%", lineCoveragePct)
    val badgeColor = when {
      lineCoveragePct >= 90.0 -> "#4c1"
      lineCoveragePct >= 80.0 -> "#97ca00"
      lineCoveragePct >= 70.0 -> "#a4a61d"
      lineCoveragePct >= 60.0 -> "#dfb317"
      lineCoveragePct >= 50.0 -> "#fe7d37"
      else -> "#e05d44"
    }

    val labelWidth = (label.length * 6.5).toInt() + 16
    val valueWidth = (valueText.length * 7.0).toInt() + 16
    val totalWidth = labelWidth + valueWidth
    val labelX = labelWidth * 5
    val valueX = (labelWidth * 10) + (valueWidth * 5)
    val labelTextLength = (labelWidth - 10) * 10
    val valueTextLength = (valueWidth - 10) * 10
    val ariaLabel = "$label: $valueText"

    val svg = """
      |<svg xmlns="http://www.w3.org/2000/svg" width="$totalWidth" height="20" role="img" aria-label="$ariaLabel">
      |  <title>$ariaLabel</title>
      |  <linearGradient id="s" x2="0" y2="100%">
      |    <stop offset="0" stop-color="#bbb" stop-opacity=".1"/>
      |    <stop offset="1" stop-opacity=".1"/>
      |  </linearGradient>
      |  <clipPath id="r">
      |    <rect width="$totalWidth" height="20" rx="3" fill="#fff"/>
      |  </clipPath>
      |  <g clip-path="url(#r)">
      |    <rect width="$labelWidth" height="20" fill="#555"/>
      |    <rect x="$labelWidth" width="$valueWidth" height="20" fill="$badgeColor"/>
      |    <rect width="$totalWidth" height="20" fill="url(#s)"/>
      |  </g>
      |  <g fill="#fff" text-anchor="middle" font-family="Verdana,Geneva,DejaVu Sans,sans-serif" text-rendering="geometricPrecision" font-size="110">
      |    <text aria-hidden="true" x="$labelX" y="150" fill="#010101" fill-opacity=".3" transform="scale(.1)" textLength="$labelTextLength">$label</text>
      |    <text x="$labelX" y="140" transform="scale(.1)" fill="#fff" textLength="$labelTextLength">$label</text>
      |    <text aria-hidden="true" x="$valueX" y="150" fill="#010101" fill-opacity=".3" transform="scale(.1)" textLength="$valueTextLength">$valueText</text>
      |    <text x="$valueX" y="140" transform="scale(.1)" fill="#fff" textLength="$valueTextLength">$valueText</text>
      |  </g>
      |</svg>
    """.trimMargin() + "\n"

    val outFile = outputSvgFile.get().asFile
    outFile.parentFile?.mkdirs()
    outFile.writeText(svg, Charsets.UTF_8)

    logger.lifecycle(
      "Generated coverage badge: $label = $valueText ($coveredLines/$totalLines lines covered) -> ${outFile.absolutePath}"
    )
  }
}

tasks.register<GenerateCoverageBadgeTask>("generateCoverageBadge") {
  group = "verification"
  description = "Extracts the total line coverage percentage from the JaCoCo HTML report and generates an SVG badge for README documentation."
  dependsOn("jacocoCinemaEngineReport")

  jacocoHtmlReport.set(
    layout.buildDirectory.file("reports/jacoco/jacocoCinemaEngineReport/html/index.html")
  )
  badgeLabel.set("CinemaEngine line coverage")
  outputSvgFile.set(
    rootProject.layout.projectDirectory.file("docs/badges/cinema-engine-coverage.svg")
  )
}

abstract class SyncReadmeAndCoverageAssetsTask : DefaultTask() {
  @get:InputFile
  @get:Optional
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val readmeFile: RegularFileProperty

  @get:InputFile
  @get:Optional
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val coverageBadgeSvgFile: RegularFileProperty

  @get:Internal
  abstract val jacocoHtmlReportPath: Property<String>

  @get:OutputDirectory
  abstract val outputAssetsDir: DirectoryProperty

  @TaskAction
  fun syncAssets() {
    val outDir = outputAssetsDir.get().asFile
    outDir.mkdirs()

    val readme = readmeFile.orNull?.asFile
    if (readme != null && readme.exists()) {
      readme.copyTo(File(outDir, "README.md"), overwrite = true)
    }

    val badgeSvg = coverageBadgeSvgFile.orNull?.asFile
    if (badgeSvg != null && badgeSvg.exists()) {
      val badgeTarget = File(outDir, "docs/badges/cinema-engine-coverage.svg")
      badgeTarget.parentFile?.mkdirs()
      badgeSvg.copyTo(badgeTarget, overwrite = true)
    }

    val jacocoBase = jacocoHtmlReportPath.orNull?.let { File(it) }
    val jacocoTargetDir = File(outDir, "reports/jacoco/jacocoCinemaEngineReport/html")
    if (jacocoBase != null && jacocoBase.exists() && jacocoBase.isDirectory) {
      jacocoTargetDir.deleteRecursively()
      jacocoBase.copyRecursively(jacocoTargetDir, overwrite = true)
    }
  }
}

androidComponents {
  onVariants { variant ->
    val capName = variant.name.replaceFirstChar { it.uppercaseChar() }
    val jacocoHtmlPath = layout.buildDirectory
      .dir("reports/jacoco/jacocoCinemaEngineReport/html")
      .map { it.asFile.absolutePath }
    val syncTask = tasks.register<SyncReadmeAndCoverageAssetsTask>(
      "sync${capName}ReadmeAndCoverageAssets"
    ) {
      group = "documentation"
      description = "Bundles README.md, docs/badges/cinema-engine-coverage.svg, and locally generated JaCoCo HTML reports into ${variant.name} APK assets."
      readmeFile.set(rootProject.layout.projectDirectory.file("README.md"))
      coverageBadgeSvgFile.set(
        rootProject.layout.projectDirectory.file("docs/badges/cinema-engine-coverage.svg")
      )
      jacocoHtmlReportPath.set(jacocoHtmlPath)
      // Re-run only if README/badge inputs changed or a newer local JaCoCo HTML report exists
      outputs.upToDateWhen { task ->
        val sync = task as SyncReadmeAndCoverageAssetsTask
        val jacocoBase = sync.jacocoHtmlReportPath.orNull?.let { File(it) }
        if (jacocoBase == null || !jacocoBase.exists()) {
          true
        } else {
          val sourceIndex = File(jacocoBase, "index.html")
          val targetIndex = File(
            sync.outputAssetsDir.get().asFile,
            "reports/jacoco/jacocoCinemaEngineReport/html/index.html"
          )
          targetIndex.exists() &&
            (!sourceIndex.exists() || sourceIndex.lastModified() <= targetIndex.lastModified())
        }
      }
    }
    variant.sources.assets?.addGeneratedSourceDirectory(
      syncTask,
      SyncReadmeAndCoverageAssetsTask::outputAssetsDir
    )
  }
}

val benchmarkOutputFile = layout.buildDirectory.file("reports/benchmarks/cinema-engine-benchmark.json")

val benchmarkCinemaEngineTask = tasks.register<Test>("benchmarkCinemaEngine") {
  group = "verification"
  description = "Runs performance benchmarks for core com.example.engines operations and writes timing metrics to a JSON artifact for CI tracking."

  // Single dedicated JVM fork with JaCoCo disabled avoids cross-fork CPU contention and
  // bytecode instrumentation overhead distorting latency measurements.
  maxParallelForks = 1
  forkEvery = 0L
  maxHeapSize = "1024m"
  extensions.configure<JacocoTaskExtension> {
    isEnabled = false
  }

  val reportFile = benchmarkOutputFile.get().asFile
  outputs.file(benchmarkOutputFile)
  outputs.upToDateWhen { false }

  systemProperty("cinema.benchmark.outputFile", reportFile.absolutePath)
  providers.gradleProperty("benchmarkWarmup").orNull?.let {
    systemProperty("cinema.benchmark.warmup", it)
  }
  providers.gradleProperty("benchmarkIterations").orNull?.let {
    systemProperty("cinema.benchmark.iterations", it)
  }

  filter {
    includeTestsMatching("com.example.engines.CinemaEnginePerformanceBenchmarkTest")
  }

  doFirst {
    reportFile.parentFile?.mkdirs()
  }

  doLast {
    if (!reportFile.exists()) {
      throw GradleException(
        "Expected CinemaEngine benchmark JSON artifact was not generated at ${reportFile.absolutePath}"
      )
    }
    logger.lifecycle("Generated CinemaEngine benchmark JSON artifact: ${reportFile.absolutePath}")
  }

  dependsOn(
    "compileDebugUnitTestKotlin",
    "compileDebugUnitTestJavaWithJavac",
    "hiltJavaCompileDebugUnitTest",
    "transformDebugUnitTestClassesWithAsm",
    "transformDebugClassesWithAsm",
    "processDebugUnitTestJavaRes",
    "generateDebugUnitTestConfig",
    "packageDebugUnitTestForUnitTest"
  )
  testClassesDirs = files(providers.provider { tasks.named<Test>("testDebugUnitTest").get().testClassesDirs })
  classpath = files(providers.provider { tasks.named<Test>("testDebugUnitTest").get().classpath })
}

tasks.register<Delete>("cleanCIArtifacts") {
  group = "cleanup"
  description = "Deletes stale test, JaCoCo, PITest, and benchmark report artifacts from app/build/reports before CI test runs."

  val reportsDir = layout.buildDirectory.dir("reports")
  val reportsDirPath = reportsDir.get().asFile.absolutePath
  delete(reportsDir)

  doLast {
    logger.lifecycle("Cleaned CI report and benchmark artifacts from: $reportsDirPath")
  }
}

abstract class AnalyzeTestPerformanceTask : DefaultTask() {

  @get:InputFile
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val currentBenchmarkFile: RegularFileProperty

  @get:Optional
  @get:InputFile
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val baselineBenchmarkFile: RegularFileProperty

  @get:Input
  abstract val maxRegressionPercent: Property<Double>

  @get:Input
  abstract val minAbsoluteDeltaMs: Property<Double>

  @get:Input
  abstract val failOnMissingBaseline: Property<Boolean>

  @get:OutputFile
  abstract val analysisReportFile: RegularFileProperty

  private data class ParsedBenchmark(
    val name: String,
    val category: String,
    val meanMs: Double,
    val p50Ms: Double,
    val p95Ms: Double,
    val thresholdMaxMeanMs: Double,
    val passed: Boolean
  )

  private data class ComparisonRow(
    val name: String,
    val category: String,
    val currentMeanMs: Double,
    val baselineMeanMs: Double?,
    val deltaMs: Double?,
    val deltaPct: Double?,
    val budgetMs: Double,
    val status: String
  )

  @TaskAction
  fun analyze() {
    val currentFile = currentBenchmarkFile.get().asFile
    if (!currentFile.exists()) {
      throw GradleException(
        "Current benchmark file not found at ${currentFile.absolutePath}. Run :app:benchmarkCinemaEngine first."
      )
    }

    val currentBenchmarks = parseBenchmarks(currentFile)
    if (currentBenchmarks.isEmpty()) {
      throw GradleException("No benchmark entries found in ${currentFile.absolutePath}.")
    }

    val baselineFile = baselineBenchmarkFile.orNull?.asFile
    val baselineExists = baselineFile != null && baselineFile.exists()
    if (!baselineExists && failOnMissingBaseline.get()) {
      throw GradleException(
        "Performance baseline file not found at ${baselineFile?.absolutePath ?: "<unspecified>"}."
      )
    }

    val baselineByName: Map<String, ParsedBenchmark> = if (baselineExists) {
      parseBenchmarks(baselineFile!!).associateBy { it.name }
    } else {
      logger.warn(
        "Baseline benchmark file not found at ${baselineFile?.absolutePath ?: "<unspecified>"}; running budget-only checks."
      )
      emptyMap()
    }

    val maxPct = maxRegressionPercent.get()
    val minDelta = minAbsoluteDeltaMs.get()

    val rows = mutableListOf<ComparisonRow>()
    val criticalFailures = mutableListOf<String>()

    logger.lifecycle("==========================================================================================")
    logger.lifecycle("CinemaEngine Performance Regression Analysis (threshold: >${formatDecimal(maxPct, 1)}% slowdown & >=${formatDecimal(minDelta, 2)} ms)")
    logger.lifecycle("Current : ${currentFile.absolutePath}")
    logger.lifecycle("Baseline: ${if (baselineExists) baselineFile!!.absolutePath else "NONE (budget-only)"}")
    logger.lifecycle("------------------------------------------------------------------------------------------")
    logger.lifecycle(
      String.format(
        Locale.US,
        "%-44s | %9s | %9s | %10s | %9s | %s",
        "Benchmark",
        "Curr(ms)",
        "Base(ms)",
        "Delta(ms)",
        "Delta(%)",
        "Status"
      )
    )
    logger.lifecycle("------------------------------------------------------------------------------------------")

    for (curr in currentBenchmarks) {
      val base = baselineByName[curr.name]
      val deltaMs = if (base != null) curr.meanMs - base.meanMs else null
      val deltaPct = if (base != null && base.meanMs > 0.0) {
        ((curr.meanMs - base.meanMs) / base.meanMs) * 100.0
      } else {
        null
      }

      val status = when {
        !curr.passed -> {
          criticalFailures.add(
            "${curr.name}: mean ${formatDecimal(curr.meanMs, 3)} ms exceeded budget ${formatDecimal(curr.thresholdMaxMeanMs, 1)} ms"
          )
          "OVER_BUDGET"
        }
        deltaPct != null && deltaMs != null && deltaPct > maxPct && deltaMs >= minDelta -> {
          criticalFailures.add(
            "${curr.name}: regressed by +${formatDecimal(deltaPct, 1)}% (+${formatDecimal(deltaMs, 3)} ms; baseline=${formatDecimal(base!!.meanMs, 3)} ms -> current=${formatDecimal(curr.meanMs, 3)} ms)"
          )
          "REGRESSION"
        }
        deltaPct != null && deltaMs != null && deltaPct < -maxPct && deltaMs <= -minDelta -> "IMPROVED"
        base == null -> "NEW"
        else -> "PASS"
      }

      rows.add(
        ComparisonRow(
          name = curr.name,
          category = curr.category,
          currentMeanMs = curr.meanMs,
          baselineMeanMs = base?.meanMs,
          deltaMs = deltaMs,
          deltaPct = deltaPct,
          budgetMs = curr.thresholdMaxMeanMs,
          status = status
        )
      )

      logger.lifecycle(
        String.format(
          Locale.US,
          "%-44s | %9.3f | %9s | %10s | %9s | %s",
          curr.name,
          curr.meanMs,
          if (base != null) formatDecimal(base.meanMs, 3) else "N/A",
          if (deltaMs != null) String.format(Locale.US, "%+.3f", deltaMs) else "N/A",
          if (deltaPct != null) String.format(Locale.US, "%+.1f%%", deltaPct) else "N/A",
          status
        )
      )
    }
    logger.lifecycle("==========================================================================================")

    val reportFile = analysisReportFile.get().asFile
    reportFile.parentFile?.mkdirs()
    reportFile.writeText(
      buildAnalysisJson(
        currentPath = currentFile.absolutePath,
        baselinePath = if (baselineExists) baselineFile!!.absolutePath else null,
        maxPct = maxPct,
        minDelta = minDelta,
        rows = rows,
        failures = criticalFailures
      ),
      Charsets.UTF_8
    )
    logger.lifecycle("Wrote performance analysis report to: ${reportFile.absolutePath}")

    if (criticalFailures.isNotEmpty()) {
      val summary = criticalFailures.joinToString(separator = "\n  - ", prefix = "  - ")
      throw GradleException(
        "Critical CinemaEngine performance regression(s) detected (threshold >${formatDecimal(maxPct, 1)}% slowdown & >=${formatDecimal(minDelta, 2)} ms):\n$summary"
      )
    }

    logger.lifecycle("Performance regression check PASSED: ${rows.size} benchmark(s) evaluated with 0 critical regressions.")
  }

  @Suppress("UNCHECKED_CAST")
  private fun parseBenchmarks(file: File): List<ParsedBenchmark> {
    val parsed = groovy.json.JsonSlurper().parse(file) as? Map<String, Any?>
      ?: throw GradleException("Invalid benchmark JSON object in ${file.absolutePath}")
    val list = parsed["benchmarks"] as? List<Map<String, Any?>>
      ?: throw GradleException("Missing 'benchmarks' array in ${file.absolutePath}")

    return list.map { entry ->
      ParsedBenchmark(
        name = entry["name"]?.toString()
          ?: throw GradleException("Benchmark entry missing 'name' in ${file.absolutePath}"),
        category = entry["category"]?.toString() ?: "Unknown",
        meanMs = (entry["meanMs"] as? Number)?.toDouble()
          ?: throw GradleException("Benchmark '${entry["name"]}' missing numeric 'meanMs' in ${file.absolutePath}"),
        p50Ms = (entry["p50Ms"] as? Number)?.toDouble() ?: 0.0,
        p95Ms = (entry["p95Ms"] as? Number)?.toDouble() ?: 0.0,
        thresholdMaxMeanMs = (entry["thresholdMaxMeanMs"] as? Number)?.toDouble() ?: Double.MAX_VALUE,
        passed = (entry["passed"] as? Boolean) ?: true
      )
    }
  }

  private fun buildAnalysisJson(
    currentPath: String,
    baselinePath: String?,
    maxPct: Double,
    minDelta: Double,
    rows: List<ComparisonRow>,
    failures: List<String>
  ): String = buildString {
    appendLine("{")
    appendLine("  \"schemaVersion\": \"1.0.0\",")
    appendLine("  \"analyzedAtUtc\": \"${escapeJson(Instant.now().toString())}\",")
    appendLine("  \"currentFile\": \"${escapeJson(currentPath)}\",")
    appendLine("  \"baselineFile\": ${if (baselinePath != null) "\"${escapeJson(baselinePath)}\"" else "null"},")
    appendLine("  \"maxRegressionPercent\": ${formatDecimal(maxPct, 2)},")
    appendLine("  \"minAbsoluteDeltaMs\": ${formatDecimal(minDelta, 3)},")
    appendLine("  \"passed\": ${failures.isEmpty()},")
    appendLine("  \"regressionCount\": ${rows.count { it.status == "REGRESSION" }},")
    appendLine("  \"budgetFailureCount\": ${rows.count { it.status == "OVER_BUDGET" }},")
    appendLine("  \"improvedCount\": ${rows.count { it.status == "IMPROVED" }},")
    appendLine("  \"results\": [")
    rows.forEachIndexed { idx, row ->
      val comma = if (idx < rows.lastIndex) "," else ""
      appendLine("    {")
      appendLine("      \"name\": \"${escapeJson(row.name)}\",")
      appendLine("      \"category\": \"${escapeJson(row.category)}\",")
      appendLine("      \"currentMeanMs\": ${formatDecimal(row.currentMeanMs, 3)},")
      appendLine("      \"baselineMeanMs\": ${if (row.baselineMeanMs != null) formatDecimal(row.baselineMeanMs, 3) else "null"},")
      appendLine("      \"deltaMs\": ${if (row.deltaMs != null) formatDecimal(row.deltaMs, 3) else "null"},")
      appendLine("      \"deltaPercent\": ${if (row.deltaPct != null) formatDecimal(row.deltaPct, 2) else "null"},")
      appendLine("      \"budgetMs\": ${formatDecimal(row.budgetMs, 3)},")
      appendLine("      \"status\": \"${escapeJson(row.status)}\"")
      appendLine("    }$comma")
    }
    appendLine("  ]")
    appendLine("}")
  }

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

tasks.register<AnalyzeTestPerformanceTask>("analyzeTestPerformance") {
  group = "verification"
  description = "Compares current cinema-engine-benchmark.json metrics against a baseline file and fails the build on critical performance regressions (>10% slowdown)."

  val skipBenchmarkRun = providers.gradleProperty("skipBenchmarkRun")
    .map { it.equals("true", ignoreCase = true) }
    .orElse(false)
    .get()
  val customCurrentPath = providers.gradleProperty("benchmarkCurrentFile").orNull
  if (!skipBenchmarkRun && customCurrentPath == null) {
    dependsOn("benchmarkCinemaEngine")
  } else {
    mustRunAfter("benchmarkCinemaEngine")
  }

  outputs.upToDateWhen { false }

  if (customCurrentPath != null) {
    currentBenchmarkFile.set(file(customCurrentPath))
  } else {
    currentBenchmarkFile.set(benchmarkOutputFile)
  }

  val customBaselinePath = providers.gradleProperty("benchmarkBaselineFile").orNull
  if (customBaselinePath != null) {
    baselineBenchmarkFile.set(file(customBaselinePath))
  } else {
    baselineBenchmarkFile.set(
      rootProject.layout.projectDirectory.file("docs/benchmarks/cinema-engine-benchmark-baseline.json")
    )
  }

  maxRegressionPercent.set(
    providers.gradleProperty("benchmarkMaxRegressionPct")
      .map { it.toDouble() }
      .orElse(10.0)
  )
  minAbsoluteDeltaMs.set(
    providers.gradleProperty("benchmarkMinDeltaMs")
      .map { it.toDouble() }
      .orElse(0.5)
  )
  failOnMissingBaseline.set(
    providers.gradleProperty("benchmarkFailOnMissingBaseline")
      .map { it.equals("true", ignoreCase = true) }
      .orElse(true)
  )
  analysisReportFile.set(
    layout.buildDirectory.file("reports/benchmarks/cinema-engine-performance-analysis.json")
  )
}

abstract class GenerateBenchmarkTrendReportTask : DefaultTask() {

  @get:Input
  abstract val historyDirPath: Property<String>

  @get:Input
  abstract val baselineBenchmarkPath: Property<String>

  @get:Input
  abstract val currentBenchmarkPath: Property<String>

  @get:OutputFile
  abstract val outputHtmlFile: RegularFileProperty

  @get:OutputFile
  abstract val outputAggregatedJsonFile: RegularFileProperty

  private data class BenchmarkPoint(
    val name: String,
    val category: String,
    val meanMs: Double,
    val p50Ms: Double,
    val p95Ms: Double,
    val opsPerSecond: Double,
    val thresholdMaxMeanMs: Double,
    val passed: Boolean
  )

  private data class BenchmarkRunSnapshot(
    val runLabel: String,
    val source: String,
    val generatedAtUtc: String,
    val epochMs: Long,
    val totalMeasuredDurationMs: Double,
    val passedBenchmarks: Int,
    val totalBenchmarks: Int,
    val benchmarks: List<BenchmarkPoint>
  )

  @TaskAction
  fun generateTrendReport() {
    val candidateFiles = linkedMapOf<String, Pair<String, File>>()

    val baselinePathValue = baselineBenchmarkPath.get()
    if (baselinePathValue.isNotBlank()) {
      val baseline = File(baselinePathValue)
      if (baseline.exists() && baseline.isFile) {
        candidateFiles[baseline.canonicalPath] = "baseline" to baseline
      }
    }

    val historyDir = File(historyDirPath.get())
    if (historyDir.exists() && historyDir.isDirectory) {
      historyDir.walkTopDown()
        .filter { it.isFile && it.extension.equals("json", ignoreCase = true) }
        .sortedBy { it.path }
        .forEach { file ->
          val label = file.parentFile?.name?.takeIf { it != historyDir.name } ?: file.nameWithoutExtension
          candidateFiles[file.canonicalPath] = label to file
        }
    }

    val currentPathValue = currentBenchmarkPath.get()
    if (currentPathValue.isNotBlank()) {
      val current = File(currentPathValue)
      if (current.exists() && current.isFile) {
        candidateFiles[current.canonicalPath] = "current" to current
      }
    }

    val parsedSnapshots = mutableListOf<BenchmarkRunSnapshot>()
    val seenKeys = mutableSetOf<String>()

    for ((_, pair) in candidateFiles) {
      val (label, file) = pair
      val snapshot = parseSnapshot(label, file) ?: continue
      val dedupeKey = "${snapshot.generatedAtUtc}|${formatDecimal(snapshot.totalMeasuredDurationMs, 3)}"
      if (seenKeys.add(dedupeKey)) {
        parsedSnapshots.add(snapshot)
      }
    }

    if (parsedSnapshots.isEmpty()) {
      throw GradleException(
        "No valid cinema-engine-benchmark.json files found in history (${historyDir.absolutePath}), baseline, or current report. Run :app:benchmarkCinemaEngine first."
      )
    }

    val orderedRuns = parsedSnapshots.sortedWith(
      compareBy<BenchmarkRunSnapshot> { it.epochMs }.thenBy { it.runLabel }
    )

    val seriesMap = linkedMapOf<String, MutableList<Map<String, Any>>>()
    val categoryByName = linkedMapOf<String, String>()
    val budgetByName = linkedMapOf<String, Double>()

    orderedRuns.forEachIndexed { idx, run ->
      val runDisplayLabel = "${idx + 1}: ${run.runLabel}"
      for (b in run.benchmarks) {
        categoryByName[b.name] = b.category
        budgetByName[b.name] = b.thresholdMaxMeanMs
        seriesMap.getOrPut(b.name) { mutableListOf() }.add(
          mapOf(
            "runIndex" to idx,
            "runLabel" to runDisplayLabel,
            "rawLabel" to run.runLabel,
            "timestamp" to run.generatedAtUtc,
            "meanMs" to b.meanMs,
            "p50Ms" to b.p50Ms,
            "p95Ms" to b.p95Ms,
            "opsPerSecond" to b.opsPerSecond,
            "budgetMs" to b.thresholdMaxMeanMs,
            "passed" to b.passed
          )
        )
      }
    }

    val aggregatedJson = buildAggregatedJson(orderedRuns, seriesMap, categoryByName, budgetByName)
    val jsonOut = outputAggregatedJsonFile.get().asFile
    jsonOut.parentFile?.mkdirs()
    jsonOut.writeText(aggregatedJson, Charsets.UTF_8)

    val htmlOut = outputHtmlFile.get().asFile
    htmlOut.parentFile?.mkdirs()
    htmlOut.writeText(buildD3TrendHtml(aggregatedJson), Charsets.UTF_8)

    logger.lifecycle(
      "Generated CinemaEngine D3 benchmark trend report from ${orderedRuns.size} run(s) (${seriesMap.size} series): ${htmlOut.absolutePath}"
    )
    logger.lifecycle("Aggregated benchmark history JSON: ${jsonOut.absolutePath}")
  }

  @Suppress("UNCHECKED_CAST")
  private fun parseSnapshot(runLabel: String, file: File): BenchmarkRunSnapshot? {
    return try {
      val parsed = groovy.json.JsonSlurper().parse(file) as? Map<String, Any?> ?: return null
      val list = parsed["benchmarks"] as? List<Map<String, Any?>> ?: return null
      if (list.isEmpty()) return null

      val points = list.mapNotNull { entry ->
        val name = entry["name"]?.toString() ?: return@mapNotNull null
        val meanMs = (entry["meanMs"] as? Number)?.toDouble() ?: return@mapNotNull null
        BenchmarkPoint(
          name = name,
          category = entry["category"]?.toString() ?: "General",
          meanMs = meanMs,
          p50Ms = (entry["p50Ms"] as? Number)?.toDouble() ?: meanMs,
          p95Ms = (entry["p95Ms"] as? Number)?.toDouble() ?: meanMs,
          opsPerSecond = (entry["opsPerSecond"] as? Number)?.toDouble() ?: 0.0,
          thresholdMaxMeanMs = (entry["thresholdMaxMeanMs"] as? Number)?.toDouble() ?: 0.0,
          passed = (entry["passed"] as? Boolean) ?: true
        )
      }
      if (points.isEmpty()) return null

      val generatedAt = parsed["generatedAtUtc"]?.toString()
        ?: Instant.ofEpochMilli(file.lastModified()).toString()
      val epochMs = runCatching { Instant.parse(generatedAt).toEpochMilli() }
        .getOrElse { file.lastModified() }
      val summary = parsed["summary"] as? Map<String, Any?>
      val totalDuration = (summary?.get("totalMeasuredDurationMs") as? Number)?.toDouble()
        ?: points.sumOf { it.meanMs }
      val passedCount = (summary?.get("passedBenchmarks") as? Number)?.toInt()
        ?: points.count { it.passed }

      BenchmarkRunSnapshot(
        runLabel = runLabel,
        source = file.name,
        generatedAtUtc = generatedAt,
        epochMs = epochMs,
        totalMeasuredDurationMs = totalDuration,
        passedBenchmarks = passedCount,
        totalBenchmarks = points.size,
        benchmarks = points
      )
    } catch (e: Exception) {
      logger.warn("Skipping unreadable benchmark JSON ${file.absolutePath}: ${e.message}")
      null
    }
  }

  private fun buildAggregatedJson(
    runs: List<BenchmarkRunSnapshot>,
    seriesMap: Map<String, List<Map<String, Any>>>,
    categoryByName: Map<String, String>,
    budgetByName: Map<String, Double>
  ): String = buildString {
    appendLine("{")
    appendLine("  \"schemaVersion\": \"1.0.0\",")
    appendLine("  \"generatedAtUtc\": \"${escapeJson(Instant.now().toString())}\",")
    appendLine("  \"runCount\": ${runs.size},")
    appendLine("  \"seriesCount\": ${seriesMap.size},")
    appendLine("  \"runs\": [")
    runs.forEachIndexed { idx, run ->
      val comma = if (idx < runs.lastIndex) "," else ""
      appendLine("    {")
      appendLine("      \"index\": $idx,")
      appendLine("      \"label\": \"${escapeJson("${idx + 1}: ${run.runLabel}")}\",")
      appendLine("      \"rawLabel\": \"${escapeJson(run.runLabel)}\",")
      appendLine("      \"generatedAtUtc\": \"${escapeJson(run.generatedAtUtc)}\",")
      appendLine("      \"totalMeasuredDurationMs\": ${formatDecimal(run.totalMeasuredDurationMs, 3)},")
      appendLine("      \"passedBenchmarks\": ${run.passedBenchmarks},")
      appendLine("      \"totalBenchmarks\": ${run.totalBenchmarks}")
      appendLine("    }$comma")
    }
    appendLine("  ],")
    appendLine("  \"series\": [")
    val entries = seriesMap.entries.toList()
    entries.forEachIndexed { sIdx, (name, points) ->
      val sComma = if (sIdx < entries.lastIndex) "," else ""
      val cat = categoryByName[name] ?: "General"
      val budget = budgetByName[name] ?: 0.0
      appendLine("    {")
      appendLine("      \"name\": \"${escapeJson(name)}\",")
      appendLine("      \"category\": \"${escapeJson(cat)}\",")
      appendLine("      \"budgetMs\": ${formatDecimal(budget, 3)},")
      appendLine("      \"points\": [")
      points.forEachIndexed { pIdx, pt ->
        val pComma = if (pIdx < points.lastIndex) "," else ""
        appendLine("        {")
        appendLine("          \"runIndex\": ${pt["runIndex"]},")
        appendLine("          \"runLabel\": \"${escapeJson(pt["runLabel"].toString())}\",")
        appendLine("          \"timestamp\": \"${escapeJson(pt["timestamp"].toString())}\",")
        appendLine("          \"meanMs\": ${formatDecimal((pt["meanMs"] as Number).toDouble(), 3)},")
        appendLine("          \"p50Ms\": ${formatDecimal((pt["p50Ms"] as Number).toDouble(), 3)},")
        appendLine("          \"p95Ms\": ${formatDecimal((pt["p95Ms"] as Number).toDouble(), 3)},")
        appendLine("          \"opsPerSecond\": ${formatDecimal((pt["opsPerSecond"] as Number).toDouble(), 2)},")
        appendLine("          \"passed\": ${pt["passed"]}")
        appendLine("        }$pComma")
      }
      appendLine("      ]")
      appendLine("    }$sComma")
    }
    appendLine("  ]")
    appendLine("}")
  }

  private fun buildD3TrendHtml(aggregatedJson: String): String {
    val safeEmbeddedJson = aggregatedJson.replace("</", "<\\/")
    return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>CinemaEngine Performance Trend Report (D3.js)</title>
  <script src="https://cdn.jsdelivr.net/npm/d3@7/dist/d3.min.js"></script>
  <style>
    :root {
      --bg: #0f172a;
      --panel: #1e293b;
      --border: #334155;
      --text: #f8fafc;
      --muted: #94a3b8;
      --accent: #38bdf8;
      --ok: #4ade80;
      --warn: #fbbf24;
      --bad: #f87171;
    }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      padding: 24px;
      background: var(--bg);
      color: var(--text);
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    }
    .container { max-width: 1280px; margin: 0 auto; }
    h1 { margin: 0 0 6px; font-size: 24px; }
    .subtitle { color: var(--muted); margin: 0 0 20px; font-size: 14px; }
    .kpi-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
      gap: 14px;
      margin-bottom: 20px;
    }
    .card {
      background: var(--panel);
      border: 1px solid var(--border);
      border-radius: 10px;
      padding: 16px;
    }
    .kpi-label { font-size: 12px; color: var(--muted); text-transform: uppercase; letter-spacing: 0.06em; }
    .kpi-value { font-size: 22px; font-weight: 700; margin-top: 6px; }
    .controls {
      display: flex;
      flex-wrap: wrap;
      gap: 10px;
      align-items: center;
      margin-bottom: 16px;
    }
    .btn {
      background: #0f172a;
      color: var(--text);
      border: 1px solid var(--border);
      border-radius: 6px;
      padding: 6px 12px;
      font-size: 13px;
      cursor: pointer;
    }
    .btn.active {
      background: var(--accent);
      color: #0f172a;
      border-color: var(--accent);
      font-weight: 600;
    }
    .btn-export {
      background: rgba(56, 189, 248, 0.14);
      color: var(--accent);
      border-color: var(--accent);
      font-weight: 600;
    }
    .btn-export:hover:not(:disabled) {
      background: var(--accent);
      color: #0f172a;
    }
    .btn:disabled {
      opacity: 0.45;
      cursor: not-allowed;
    }
    .chart-panel { position: relative; margin-bottom: 20px; }
    #chart svg { width: 100%; height: auto; display: block; }
    .axis text { fill: var(--muted); font-size: 11px; }
    .axis path, .axis line { stroke: var(--border); }
    .grid line { stroke: #334155; stroke-opacity: 0.35; stroke-dasharray: 2,3; }
    .grid path { stroke-width: 0; }
    .tooltip {
      position: fixed;
      pointer-events: none;
      background: rgba(15, 23, 42, 0.96);
      border: 1px solid var(--accent);
      border-radius: 8px;
      padding: 10px 12px;
      font-size: 12px;
      line-height: 1.5;
      color: var(--text);
      box-shadow: 0 8px 24px rgba(0, 0, 0, 0.45);
      opacity: 0;
      transition: opacity 0.12s ease;
      z-index: 20;
    }
    .legend {
      display: flex;
      flex-wrap: wrap;
      gap: 10px;
      margin-top: 12px;
    }
    .legend-item {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 4px 10px;
      border-radius: 999px;
      background: #0f172a;
      border: 1px solid var(--border);
      font-size: 12px;
      cursor: pointer;
      user-select: none;
    }
    .legend-item.muted { opacity: 0.38; }
    .swatch { width: 10px; height: 10px; border-radius: 50%; display: inline-block; }
    table {
      width: 100%;
      border-collapse: collapse;
      font-size: 13px;
    }
    th, td {
      padding: 10px 12px;
      border-bottom: 1px solid var(--border);
      text-align: left;
    }
    th { color: var(--muted); font-weight: 600; }
    td.num, th.num { text-align: right; font-variant-numeric: tabular-nums; }
    .pill {
      display: inline-block;
      padding: 2px 8px;
      border-radius: 999px;
      font-size: 11px;
      font-weight: 600;
    }
    .pill-ok { background: rgba(74, 222, 128, 0.16); color: var(--ok); }
    .pill-warn { background: rgba(251, 191, 36, 0.16); color: var(--warn); }
    .pill-bad { background: rgba(248, 113, 113, 0.16); color: var(--bad); }
  </style>
</head>
<body>
  <div class="container">
    <h1>CinemaEngine Performance Stability Trend</h1>
    <p class="subtitle" id="meta-subtitle">Aggregated historical benchmark runs from CI artifacts (com.example.engines)</p>

    <div class="kpi-grid" id="kpi-grid"></div>

    <div class="card chart-panel">
      <div class="controls" id="controls"></div>
      <div id="chart"></div>
      <div class="legend" id="legend"></div>
    </div>

    <div class="card">
      <h2 style="margin:0 0 12px;font-size:16px;">Latest vs. Earliest Run Summary</h2>
      <div style="overflow-x:auto;">
        <table>
          <thead>
            <tr>
              <th>Benchmark</th>
              <th>Category</th>
              <th class="num">Earliest Mean (ms)</th>
              <th class="num">Latest Mean (ms)</th>
              <th class="num">Latest p95 (ms)</th>
              <th class="num">Delta vs Earliest</th>
              <th class="num">Budget (ms)</th>
              <th>Stability</th>
            </tr>
          </thead>
          <tbody id="summary-table-body"></tbody>
        </table>
      </div>
    </div>
  </div>

  <div class="tooltip" id="tooltip"></div>

  <script id="benchmark-trend-data" type="application/json">
$safeEmbeddedJson
  </script>

  <script>
    (function () {
      const data = JSON.parse(document.getElementById('benchmark-trend-data').textContent);
      const runs = data.runs || [];
      const allSeries = data.series || [];
      const categories = ['All', ...Array.from(new Set(allSeries.map(s => s.category)))];

      let selectedCategory = 'All';
      let useLogScale = false;
      const hiddenSeries = new Set();

      const palette = [
        '#38bdf8', '#4ade80', '#f472b6', '#fbbf24', '#a78bfa',
        '#fb923c', '#2dd4bf', '#f87171', '#818cf8', '#a3e635'
      ];
      const colorScale = d3.scaleOrdinal().domain(allSeries.map(s => s.name)).range(palette);

      document.getElementById('meta-subtitle').textContent =
        `Aggregated ${'$'}{data.runCount} run(s) across ${'$'}{data.seriesCount} core engine benchmarks • Generated ${'$'}{data.generatedAtUtc}`;

      // KPI cards
      const latestRun = runs[runs.length - 1];
      const earliestRun = runs[0];
      const totalDeltaPct = (earliestRun && latestRun && earliestRun.totalMeasuredDurationMs > 0)
        ? (((latestRun.totalMeasuredDurationMs - earliestRun.totalMeasuredDurationMs) / earliestRun.totalMeasuredDurationMs) * 100)
        : 0;
      const regressions = allSeries.filter(s => {
        if (s.points.length < 2) return false;
        const first = s.points[0].meanMs;
        const last = s.points[s.points.length - 1].meanMs;
        return first > 0 && ((last - first) / first) * 100 > 10 && (last - first) >= 0.5;
      }).length;

      const kpis = [
        { label: 'CI Runs Aggregated', value: String(data.runCount) },
        { label: 'Latest Total Duration', value: latestRun ? `${'$'}{latestRun.totalMeasuredDurationMs.toFixed(2)} ms` : 'N/A' },
        { label: 'Total Duration Trend', value: `${'$'}{totalDeltaPct >= 0 ? '+' : ''}${'$'}{totalDeltaPct.toFixed(1)}%` },
        { label: 'Regressing Benchmarks (>10%)', value: String(regressions) }
      ];
      const kpiGrid = document.getElementById('kpi-grid');
      kpis.forEach(k => {
        const card = document.createElement('div');
        card.className = 'card';
        card.innerHTML = `<div class="kpi-label">${'$'}{k.label}</div><div class="kpi-value">${'$'}{k.value}</div>`;
        kpiGrid.appendChild(card);
      });

      // Controls
      const controlsEl = document.getElementById('controls');
      function renderControls() {
        controlsEl.innerHTML = '';
        categories.forEach(cat => {
          const btn = document.createElement('button');
          btn.className = 'btn' + (selectedCategory === cat ? ' active' : '');
          btn.textContent = cat;
          btn.onclick = () => {
            selectedCategory = cat;
            renderControls();
            renderChart();
            renderLegend();
          };
          controlsEl.appendChild(btn);
        });

        const scaleBtn = document.createElement('button');
        scaleBtn.className = 'btn' + (useLogScale ? ' active' : '');
        scaleBtn.style.marginLeft = 'auto';
        scaleBtn.textContent = useLogScale ? 'Y-Axis: Log Scale' : 'Y-Axis: Linear Scale';
        scaleBtn.onclick = () => {
          useLogScale = !useLogScale;
          renderControls();
          renderChart();
        };
        controlsEl.appendChild(scaleBtn);

        const currentVisible = visibleSeries();
        const exportBtn = document.createElement('button');
        exportBtn.id = 'export-report-btn';
        exportBtn.className = 'btn btn-export';
        exportBtn.textContent = 'Export Report';
        exportBtn.disabled = currentVisible.length === 0;
        exportBtn.title = currentVisible.length === 0
          ? 'No visible series to export'
          : `Download ${'$'}{currentVisible.length} visualized series as CSV`;
        exportBtn.onclick = exportVisibleSeriesCsv;
        controlsEl.appendChild(exportBtn);
      }

      function csvCell(value) {
        if (value === null || value === undefined) return '';
        let str = String(value);
        if (typeof value === 'string' && /^[=+\-@\t\r]/.test(str)) {
          str = "'" + str;
        }
        if (/[",\r\n]/.test(str)) {
          return '"' + str.replace(/"/g, '""') + '"';
        }
        return str;
      }

      function exportVisibleSeriesCsv() {
        const seriesList = visibleSeries();
        if (!seriesList.length) return;

        const headers = [
          'benchmark',
          'category',
          'run_index',
          'run_label',
          'timestamp_utc',
          'mean_ms',
          'p50_ms',
          'p95_ms',
          'ops_per_second',
          'budget_ms',
          'passed'
        ];
        const rows = [headers.join(',')];

        seriesList.forEach(s => {
          (s.points || []).forEach(p => {
            rows.push([
              csvCell(s.name),
              csvCell(s.category),
              csvCell(p.runIndex),
              csvCell(p.runLabel),
              csvCell(p.timestamp),
              csvCell(Number(p.meanMs).toFixed(3)),
              csvCell(Number(p.p50Ms).toFixed(3)),
              csvCell(Number(p.p95Ms).toFixed(3)),
              csvCell(Number(p.opsPerSecond).toFixed(2)),
              csvCell(Number(s.budgetMs).toFixed(3)),
              csvCell(Boolean(p.passed))
            ].join(','));
          });
        });

        const csvContent = rows.join('\r\n') + '\r\n';
        const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
        const url = URL.createObjectURL(blob);
        const categorySlug = selectedCategory.toLowerCase().replace(/[^a-z0-9]+/g, '-');
        const dateSlug = (data.generatedAtUtc || new Date().toISOString()).slice(0, 10);
        const link = document.createElement('a');
        link.href = url;
        link.download = `cinema-engine-benchmark-trend-${'$'}{categorySlug}-${'$'}{dateSlug}.csv`;
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      }

      function visibleSeries() {
        return allSeries.filter(s =>
          (selectedCategory === 'All' || s.category === selectedCategory) && !hiddenSeries.has(s.name)
        );
      }

      const tooltip = d3.select('#tooltip');

      function renderChart() {
        const container = d3.select('#chart');
        container.selectAll('*').remove();

        const seriesList = visibleSeries();
        const width = 1160;
        const height = 430;
        const margin = { top: 24, right: 32, bottom: 72, left: 68 };
        const innerW = width - margin.left - margin.right;
        const innerH = height - margin.top - margin.bottom;

        const svg = container.append('svg')
          .attr('viewBox', `0 0 ${'$'}{width} ${'$'}{height}`);

        const g = svg.append('g')
          .attr('transform', `translate(${'$'}{margin.left},${'$'}{margin.top})`);

        const xDomain = runs.map(r => r.label);
        const x = d3.scalePoint()
          .domain(xDomain)
          .range([0, innerW])
          .padding(0.25);

        const allMeans = seriesList.flatMap(s => s.points.map(p => p.meanMs));
        const maxVal = d3.max(allMeans) || 1;
        const minPositive = d3.min(allMeans.filter(v => v > 0)) || 0.01;

        const y = useLogScale
          ? d3.scaleLog().domain([Math.max(0.01, minPositive * 0.8), maxVal * 1.25]).range([innerH, 0]).nice()
          : d3.scaleLinear().domain([0, maxVal * 1.15]).range([innerH, 0]).nice();

        // Horizontal gridlines
        g.append('g')
          .attr('class', 'grid')
          .call(d3.axisLeft(y).ticks(6).tickSize(-innerW).tickFormat(''));

        // Axes
        g.append('g')
          .attr('class', 'axis')
          .attr('transform', `translate(0,${'$'}{innerH})`)
          .call(d3.axisBottom(x))
          .selectAll('text')
          .attr('transform', 'rotate(-20)')
          .style('text-anchor', 'end');

        g.append('g')
          .attr('class', 'axis')
          .call(d3.axisLeft(y).ticks(6));

        g.append('text')
          .attr('transform', 'rotate(-90)')
          .attr('y', -52)
          .attr('x', -innerH / 2)
          .attr('fill', '#94a3b8')
          .attr('font-size', 12)
          .attr('text-anchor', 'middle')
          .text(useLogScale ? 'Mean Latency (ms, log scale)' : 'Mean Latency (ms)');

        const lineGen = d3.line()
          .x(d => x(d.runLabel))
          .y(d => y(useLogScale ? Math.max(0.01, d.meanMs) : d.meanMs))
          .curve(d3.curveMonotoneX);

        seriesList.forEach(s => {
          const color = colorScale(s.name);
          g.append('path')
            .datum(s.points)
            .attr('fill', 'none')
            .attr('stroke', color)
            .attr('stroke-width', 2.4)
            .attr('d', lineGen);

          g.selectAll(null)
            .data(s.points)
            .enter()
            .append('circle')
            .attr('cx', d => x(d.runLabel))
            .attr('cy', d => y(useLogScale ? Math.max(0.01, d.meanMs) : d.meanMs))
            .attr('r', 4.5)
            .attr('fill', color)
            .attr('stroke', '#0f172a')
            .attr('stroke-width', 1.5)
            .on('mouseenter', (event, d) => {
              tooltip.style('opacity', 1).html(
                `<strong>${'$'}{s.name}</strong><br/>` +
                `Category: ${'$'}{s.category}<br/>` +
                `Run: ${'$'}{d.runLabel}<br/>` +
                `Timestamp: ${'$'}{d.timestamp}<br/>` +
                `Mean: <strong>${'$'}{d.meanMs.toFixed(3)} ms</strong> (p50: ${'$'}{d.p50Ms.toFixed(3)}, p95: ${'$'}{d.p95Ms.toFixed(3)})<br/>` +
                `Throughput: ${'$'}{Math.round(d.opsPerSecond).toLocaleString()} ops/s`
              );
            })
            .on('mousemove', (event) => {
              tooltip
                .style('left', `${'$'}{event.clientX + 14}px`)
                .style('top', `${'$'}{event.clientY - 12}px`);
            })
            .on('mouseleave', () => tooltip.style('opacity', 0));
        });
      }

      function renderLegend() {
        const legend = document.getElementById('legend');
        legend.innerHTML = '';
        allSeries
          .filter(s => selectedCategory === 'All' || s.category === selectedCategory)
          .forEach(s => {
            const item = document.createElement('div');
            item.className = 'legend-item' + (hiddenSeries.has(s.name) ? ' muted' : '');
            item.innerHTML = `<span class="swatch" style="background:${'$'}{colorScale(s.name)}"></span><span>${'$'}{s.name}</span>`;
            item.onclick = () => {
              if (hiddenSeries.has(s.name)) hiddenSeries.delete(s.name);
              else hiddenSeries.add(s.name);
              renderControls();
              renderLegend();
              renderChart();
            };
            legend.appendChild(item);
          });
      }

      function renderTable() {
        const tbody = document.getElementById('summary-table-body');
        tbody.innerHTML = '';
        allSeries.forEach(s => {
          const first = s.points[0];
          const last = s.points[s.points.length - 1];
          const deltaMs = last.meanMs - first.meanMs;
          const deltaPct = first.meanMs > 0 ? (deltaMs / first.meanMs) * 100 : 0;
          const sign = deltaMs >= 0 ? '+' : '';
          let pillClass = 'pill-ok';
          let pillLabel = 'STABLE';
          if (!last.passed) {
            pillClass = 'pill-bad';
            pillLabel = 'OVER BUDGET';
          } else if (deltaPct > 10 && deltaMs >= 0.5) {
            pillClass = 'pill-bad';
            pillLabel = 'REGRESSION';
          } else if (deltaPct < -10 && deltaMs <= -0.2) {
            pillClass = 'pill-ok';
            pillLabel = 'IMPROVED';
          } else if (s.points.length === 1) {
            pillClass = 'pill-warn';
            pillLabel = 'SINGLE RUN';
          }

          const tr = document.createElement('tr');
          tr.innerHTML =
            `<td><code>${'$'}{s.name}</code></td>` +
            `<td>${'$'}{s.category}</td>` +
            `<td class="num">${'$'}{first.meanMs.toFixed(3)}</td>` +
            `<td class="num">${'$'}{last.meanMs.toFixed(3)}</td>` +
            `<td class="num">${'$'}{last.p95Ms.toFixed(3)}</td>` +
            `<td class="num">${'$'}{sign}${'$'}{deltaMs.toFixed(3)} ms (${'$'}{sign}${'$'}{deltaPct.toFixed(1)}%)</td>` +
            `<td class="num">${'$'}{s.budgetMs.toFixed(1)}</td>` +
            `<td><span class="pill ${'$'}{pillClass}">${'$'}{pillLabel}</span></td>`;
          tbody.appendChild(tr);
        });
      }

      renderControls();
      renderLegend();
      renderChart();
      renderTable();
    })();
  </script>
</body>
</html>
""".trimIndent() + "\n"
  }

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

tasks.register<GenerateBenchmarkTrendReportTask>("generateBenchmarkTrendReport") {
  group = "verification"
  description = "Aggregates historical cinema-engine-benchmark.json CI artifacts and generates an interactive D3.js line chart HTML report visualizing performance stability over time."
  mustRunAfter("benchmarkCinemaEngine")
  outputs.upToDateWhen { false }

  val customHistoryDir = providers.gradleProperty("benchmarkHistoryDir").orNull
  historyDirPath.set(
    customHistoryDir ?: layout.buildDirectory.dir("reports/benchmarks/history").get().asFile.absolutePath
  )

  baselineBenchmarkPath.set(
    rootProject.layout.projectDirectory
      .file("docs/benchmarks/cinema-engine-benchmark-baseline.json")
      .asFile
      .absolutePath
  )
  currentBenchmarkPath.set(benchmarkOutputFile.get().asFile.absolutePath)

  outputHtmlFile.set(
    layout.buildDirectory.file("reports/benchmarks/cinema-engine-benchmark-trend.html")
  )
  outputAggregatedJsonFile.set(
    layout.buildDirectory.file("reports/benchmarks/cinema-engine-benchmark-history.json")
  )
}



