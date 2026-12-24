import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Base64
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  // alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
  alias(libs.plugins.firebase.crashlytics)
}

// Automated Version Management via version.properties
val versionPropsFile = file("version.properties")
val versionProps = Properties().apply {
    if (versionPropsFile.exists()) {
        FileInputStream(versionPropsFile).use { load(it) }
    }
}

val currentVersionCode = (versionProps.getProperty("versionCode")?.toIntOrNull() ?: 51)
val versionMajor = (versionProps.getProperty("versionMajor")?.toIntOrNull() ?: 51)
val versionMinor = (versionProps.getProperty("versionMinor")?.toIntOrNull() ?: 0)
val versionPatch = (versionProps.getProperty("versionPatch")?.toIntOrNull() ?: 0)
val currentVersionName = "$versionMajor.$versionMinor.$versionPatch"

val rootDebugKeystore = file("${rootDir}/debug.keystore")
val rootDebugKeystoreB64 = file("${rootDir}/debug.keystore.base64")
if (!rootDebugKeystore.exists() && rootDebugKeystoreB64.exists()) {
    rootDebugKeystore.writeBytes(
        Base64.getDecoder().decode(rootDebugKeystoreB64.readText().replace("\\s".toRegex(), ""))
    )
}

val aoslJni by configurations.creating {
    isTransitive = false
}

val extractedAoslJniDir = file("build/generated/aoslJniLibs")

android {
  namespace = "com.example"
  compileSdk = 36

  defaultConfig {
    applicationId = "com.aistudio.devbhasha.kxmpzq"
    minSdk = 24
    targetSdk = 36
    versionCode = currentVersionCode
    versionName = currentVersionName
    
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    val defaultDebug = getByName("debug")
    val releaseStorePath = System.getenv("KEYSTORE_PATH")
      ?: System.getenv("DEVBHASHA_KEYSTORE_PATH")
      ?: (project.findProperty("DEVBHASHA_KEYSTORE_PATH") as? String)
    val releaseStorePwd = System.getenv("STORE_PASSWORD")
      ?: System.getenv("DEVBHASHA_KEYSTORE_PASSWORD")
      ?: (project.findProperty("DEVBHASHA_KEYSTORE_PASSWORD") as? String)
    val configuredKeyAlias = (System.getenv("KEY_ALIAS")
      ?: System.getenv("DEVBHASHA_KEY_ALIAS")
      ?: (project.findProperty("DEVBHASHA_KEY_ALIAS") as? String))
      ?.takeIf { it.isNotBlank() }
    val releaseKeyPwd = System.getenv("KEY_PASSWORD")
      ?: System.getenv("DEVBHASHA_KEY_PASSWORD")
      ?: (project.findProperty("DEVBHASHA_KEY_PASSWORD") as? String)

    create("release") {
      val customKeystore = releaseStorePath?.takeIf { it.isNotBlank() }?.let { file(it) }
      if (customKeystore != null && customKeystore.exists() &&
        !releaseStorePwd.isNullOrBlank() &&
        !releaseKeyPwd.isNullOrBlank()
      ) {
        storeFile = customKeystore
        storePassword = releaseStorePwd
        keyAlias = configuredKeyAlias ?: "upload"
        keyPassword = releaseKeyPwd
      } else {
        // Never silently sign a release build with debug credentials.
        val isReleaseSigningRequested = gradle.startParameter.taskNames.any { name ->
          val lower = name.lowercase()
          lower.endsWith("assemblerelease") ||
            lower.endsWith("bundlerelease") ||
            lower.endsWith("packagerelease") ||
            lower.endsWith("validatesigningrelease") ||
            lower.endsWith("installrelease") ||
            lower.endsWith("publishrelease") ||
            lower.endsWith("signreleasebundle")
        }
        if (isReleaseSigningRequested) {
          throw GradleException(
            "Release signing credentials are missing. Set KEYSTORE_PATH, STORE_PASSWORD, KEY_ALIAS, and KEY_PASSWORD (or DEVBHASHA_KEYSTORE_* equivalents) before building a release variant."
          )
        }
      }
    }
    create("debugConfig") {
      storeFile = if (rootDebugKeystore.exists()) rootDebugKeystore else defaultDebug.storeFile
      storePassword = defaultDebug.storePassword
      keyAlias = defaultDebug.keyAlias
      keyPassword = defaultDebug.keyPassword
    }
  }

  buildTypes {
    release {
      manifestPlaceholders["crashlyticsCollectionEnabled"] = "true"
      isMinifyEnabled = true
      isShrinkResources = true
      isCrunchPngs = false
      ndk {
        abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        debugSymbolLevel = "SYMBOL_TABLE"
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
      
      // Additional R8 configuration for better stability
      matchingFallbacks += listOf("release")

      configure<com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension> {
        mappingFileUploadEnabled = true
      }
    }
    debug {
      manifestPlaceholders["crashlyticsCollectionEnabled"] = "false"
      signingConfig = signingConfigs.getByName("debugConfig")
      configure<com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension> {
        mappingFileUploadEnabled = false
      }
    }
  }
  packaging {
    jniLibs {
      excludes += listOf("**/libagora-ffmpeg.so")
    }
  }
  androidResources {
    ignoreAssetsPattern = "!.svn:!.git:!.ds_store:!*.scc:.*:!CVS:!thumbs.db:!picasa.ini:!*~:ios:web:email:store"
  }
  sourceSets {
    getByName("main") {
      jniLibs.directories.add("build/generated/aoslJniLibs")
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
  lint {
    checkReleaseBuilds = true
    abortOnError = true
  }
  bundle {
    language {
      enableSplit = false
    }
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
}

configurations.all {
  exclude(group = "androidx.privacysandbox.ads")
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.biometric)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.core.splashscreen)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.androidx.exifinterface)
  // implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  implementation(libs.lottie.compose)
  // Retrofit / OkHttp now resolved from the version catalog only (single source of truth)
  // implementation(libs.converter.kotlinx.serialization)
  // implementation(libs.kotlinx.serialization.json)
  // implementation(libs.converter.moshi)
  // implementation(libs.converter.gson) // Unused after removing SecureNetworkClient

  // Razorpay Checkout SDK
  implementation(libs.razorpay.checkout)

  // Credentials & Play Integrity
  implementation(libs.play.integrity)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.agora.voice) {
    exclude(group = "io.agora.infra", module = "aosl")
  }
  aoslJni("io.agora.infra:aosl:1.2.13@aar")
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.coroutines.play.services)
  // implementation(libs.logging.interceptor) // Unused after removing SecureNetworkClient
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp) // Unused after removing SecureNetworkClient
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit) // Unused after removing SecureNetworkClient

  implementation(platform(libs.firebase.bom))
  implementation("com.google.firebase:firebase-appcheck-playintegrity")
  debugImplementation("com.google.firebase:firebase-appcheck-debug")
  implementation(libs.firebase.auth)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.messaging)
  // implementation(libs.firebase.ai)
  implementation(libs.firebase.functions)
  implementation(libs.firebase.analytics)
  implementation(libs.firebase.crashlytics)
  implementation(libs.firebase.config)
  implementation(libs.firebase.perf)
  implementation(libs.firebase.storage)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}

abstract class ExtractAoslJniTask : DefaultTask() {
  @get:org.gradle.api.tasks.InputFiles
  @get:org.gradle.api.tasks.PathSensitive(org.gradle.api.tasks.PathSensitivity.NONE)
  abstract val aarFiles: org.gradle.api.file.ConfigurableFileCollection

  @get:org.gradle.api.tasks.OutputDirectory
  abstract val outputDir: org.gradle.api.file.DirectoryProperty

  @get:javax.inject.Inject
  abstract val archiveOps: org.gradle.api.file.ArchiveOperations

  @get:javax.inject.Inject
  abstract val fsOps: org.gradle.api.file.FileSystemOperations

  @org.gradle.api.tasks.TaskAction
  fun extract() {
    val archiveOperations = archiveOps
    val targetDir = outputDir.get().asFile
    fsOps.sync {
      aarFiles.files.forEach { aar ->
        from(archiveOperations.zipTree(aar)) {
          include("jni/**/libaosl.so")
          eachFile {
            relativePath = RelativePath(true, *relativePath.segments.drop(1).toTypedArray())
          }
          includeEmptyDirs = false
        }
      }
      into(targetDir)
    }
  }
}

val extractAoslJniLibs = tasks.register<ExtractAoslJniTask>("extractAoslJniLibs") {
  aarFiles.from(aoslJni)
  outputDir.set(layout.projectDirectory.dir("build/generated/aoslJniLibs"))
}

tasks.matching { it.name.startsWith("merge") && it.name.endsWith("JniLibFolders") }.configureEach {
  dependsOn(extractAoslJniLibs)
}

// Tasks to automatically bump version in version.properties
tasks.register("incrementVersionCode") {
  description = "Increments the versionCode in version.properties"
  doLast {
    val nextCode = currentVersionCode + 1
    versionProps.setProperty("versionCode", nextCode.toString())
    versionProps.setProperty("versionMajor", versionMajor.toString())
    versionProps.setProperty("versionMinor", versionMinor.toString())
    versionProps.setProperty("versionPatch", (versionPatch + 1).toString())
    FileOutputStream(versionPropsFile).use { versionProps.store(it, "Updated by incrementVersionCode task") }
    println("Updated version: versionCode=$nextCode, versionName=$versionMajor.$versionMinor.${versionPatch + 1}")
  }
}

tasks.register("incrementVersionMinor") {
  description = "Increments minor version and versionCode in version.properties"
  doLast {
    val nextCode = currentVersionCode + 1
    val nextMinor = versionMinor + 1
    versionProps.setProperty("versionCode", nextCode.toString())
    versionProps.setProperty("versionMajor", versionMajor.toString())
    versionProps.setProperty("versionMinor", nextMinor.toString())
    versionProps.setProperty("versionPatch", "0")
    FileOutputStream(versionPropsFile).use { versionProps.store(it, "Updated by incrementVersionMinor task") }
    println("Updated version: versionCode=$nextCode, versionName=$versionMajor.$nextMinor")
  }
}

abstract class VerifyReleaseFirebaseIntegrationTask : DefaultTask() {
  @get:org.gradle.api.tasks.Input
  abstract val resolvedCoordinates: org.gradle.api.provider.SetProperty<String>

  @get:org.gradle.api.tasks.Input
  abstract val expectedAppId: org.gradle.api.provider.Property<String>

  @get:org.gradle.api.tasks.InputFile
  @get:org.gradle.api.tasks.PathSensitive(org.gradle.api.tasks.PathSensitivity.NONE)
  abstract val googleServicesJson: org.gradle.api.file.RegularFileProperty

  @org.gradle.api.tasks.TaskAction
  fun verify() {
    val coords = resolvedCoordinates.get()
    val requiredSdks = listOf(
      "com.google.firebase:firebase-crashlytics",
      "com.google.firebase:firebase-analytics",
      "com.google.firebase:firebase-perf"
    )

    println("=== Release Firebase Integration Verification ===")
    val missing = mutableListOf<String>()
    for (sdk in requiredSdks) {
      val match = coords.firstOrNull { it.startsWith("$sdk:") }
      if (match != null) {
        println("  [OK] Resolved in releaseRuntimeClasspath: $match")
      } else {
        println("  [MISSING] Not found in releaseRuntimeClasspath: $sdk")
        missing.add(sdk)
      }
    }

    val gsFile = googleServicesJson.get().asFile
    val appId = expectedAppId.get()
    if (!gsFile.exists() || !gsFile.readText().contains("\"package_name\": \"$appId\"")) {
      throw GradleException("google-services.json is missing or does not contain package_name '$appId'.")
    }
    println("  [OK] google-services.json verified for package: $appId")

    if (missing.isNotEmpty()) {
      throw GradleException("Missing required Firebase SDKs in releaseRuntimeClasspath: ${missing.joinToString(", ")}")
    }
    println("SUCCESS: Firebase Crashlytics, Analytics, and Performance Monitoring are integrated in the release variant.")
  }
}

tasks.register<VerifyReleaseFirebaseIntegrationTask>("verifyReleaseFirebaseIntegration") {
  group = "verification"
  description = "Verifies that Firebase Crashlytics, Analytics, and Performance Monitoring are integrated into the release build variant."
  dependsOn("processReleaseGoogleServices", "injectCrashlyticsMappingFileIdRelease")

  val releaseRuntime = configurations.named("releaseRuntimeClasspath")
  resolvedCoordinates.set(
    releaseRuntime.map { cfg ->
      cfg.incoming.resolutionResult.allComponents.mapNotNull { component ->
        val id = component.moduleVersion
        if (id != null) "${id.group}:${id.name}:${id.version}" else null
      }.toSet()
    }
  )
  expectedAppId.set(android.defaultConfig.applicationId ?: "com.aistudio.devbhasha.kxmpzq")
  googleServicesJson.set(layout.projectDirectory.file("google-services.json"))
}