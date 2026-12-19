plugins {
  alias(libs.plugins.android.library)
  alias(libs.plugins.google.devtools.ksp)
}

android {
  namespace = "com.example.core.database"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    minSdk = 24
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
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

ksp {
  arg("room.incremental", "true")
  arg("room.generateKotlin", "false")
}

dependencies {
  api(libs.androidx.room.runtime)
  api(libs.androidx.room.ktx)
  implementation(libs.androidx.core.ktx)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.coroutines.android)
  "ksp"(libs.androidx.room.compiler)
}
