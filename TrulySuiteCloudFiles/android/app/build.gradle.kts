plugins {
    id("com.android.application")
    // The Flutter Gradle Plugin must be applied after the Android and Kotlin Gradle plugins.
    id("dev.flutter.flutter-gradle-plugin")
}

// Push (the commands come by push, answered with the app closed) needs this
// app's google-services.json, from the Firebase console for
// com.trulysuite.cloudfiles in the server's Firebase project, as Cloud Text
// Messaging's: project "unified-hub-4ba13", app "Cloud File Server"
// (registered 2026-12-21). The file is git-ignored; it lives only here, as
// android/app/google-services.json. Without it the app builds, and takes
// up waiting commands only while open.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

// Cloud File Server by Truly (the user, 2026-12-21): a Truly One account,
// its profile, push and truly_cloud_files_phone. Its permissions are what
// its packages bring: the internet, notifications, and truly_find_ring's
// ring. NO storage permission: the folders come through Android's folder
// chooser only (truly_folder_access).
android {
    namespace = "com.trulysuite.cloudfiles"
    compileSdk = 37
    ndkVersion = flutter.ndkVersion

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // flutter_local_notifications (truly_notifications) uses Java 8+
        // time APIs on older Androids.
        isCoreLibraryDesugaringEnabled = true
    }

    defaultConfig {
        applicationId = "com.trulysuite.cloudfiles"
        // Only the ABIs asked for (--target-platform), as the other apps.
        val abiOf = mapOf(
            "android-arm" to "armeabi-v7a",
            "android-arm64" to "arm64-v8a",
            "android-x64" to "x86_64",
        )
        val askedAbis = (project.findProperty("target-platform") as String?)
            ?.split(",")?.mapNotNull { abiOf[it.trim()] }.orEmpty()
        if (askedAbis.isNotEmpty()) {
            ndk {
                abiFilters.clear()
                abiFilters += askedAbis
            }
        }
        minSdk = maxOf(flutter.minSdkVersion, 24)
        targetSdk = flutter.targetSdkVersion
        versionCode = flutter.versionCode
        versionName = flutter.versionName
    }

    // The Truly release key, as every Truly app (TRULY_KEYSTORE_PATH,
    // TRULY_KEYSTORE_PASSWORD, TRULY_KEY_ALIAS, TRULY_KEY_PASSWORD). A
    // release build never goes out on the debug key: it stops.
    val releaseStore = System.getenv("TRULY_KEYSTORE_PATH")
        ?.takeIf { it.isNotBlank() && file(it).exists() }
    signingConfigs {
        if (releaseStore != null) {
            create("release") {
                storeFile = file(releaseStore)
                storePassword = System.getenv("TRULY_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("TRULY_KEY_ALIAS") ?: "truly"
                keyPassword = System.getenv("TRULY_KEY_PASSWORD")
                    ?: System.getenv("TRULY_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (releaseStore != null) {
                signingConfigs.getByName("release")
            } else {
                gradle.taskGraph.whenReady {
                    if (allTasks.any { it.name.contains("Release") }) {
                        throw GradleException("TRULY_KEYSTORE_PATH is not set (or its file is missing): no release build on the debug key.")
                    }
                }
                signingConfigs.getByName("debug")
            }
            // No R8 shrinking: shared_preferences_android is called from
            // Dart over JNI by name (the Home Screen, 2026-10-20).
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

flutter {
    source = "../.."
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
}
