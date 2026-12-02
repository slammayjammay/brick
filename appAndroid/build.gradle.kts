import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val signingPropertiesPath = providers.environmentVariable("BRICK_SIGNING_PROPERTIES").orNull
val signingProperties = signingPropertiesPath?.let { path ->
    if (!File(path).isAbsolute) error("BRICK_SIGNING_PROPERTIES must be an absolute path")
    val text = providers.fileContents(layout.projectDirectory.file(path)).asText.orNull
        ?: error("BRICK_SIGNING_PROPERTIES points to a missing file: $path")
    Properties().apply { load(text.reader()) }
}

android {
    namespace = "io.scottmckenzie.brick"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.scottmckenzie.brick"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (signingProperties != null) {
            create("release") {
                fun value(name: String) = signingProperties.getProperty(name)
                    ?: error("$signingPropertiesPath is missing $name")
                val store = File(value("storeFile"))
                if (!store.isAbsolute) error("storeFile in $signingPropertiesPath must be an absolute path: $store")
                storeFile = store
                storePassword = value("storePassword")
                keyAlias = value("keyAlias")
                keyPassword = signingProperties.getProperty("keyPassword") ?: value("storePassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingProperties?.let { signingConfigs.getByName("release") }
            vcsInfo {
                include = false
            }
        }
    }
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.bundles.androidx.compose.main)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.bundles.androidx.compose.debug)
}
