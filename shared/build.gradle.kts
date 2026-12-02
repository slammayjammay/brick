plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
}

val contentGen by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
}

dependencies {
    contentGen(project(":contentGen"))
}

val contentDir = layout.projectDirectory.dir("content")
val generatedContentDir = layout.buildDirectory.dir("generated/content/commonMain/kotlin")
val generatedContentResourcesDir = layout.buildDirectory.dir("generated/content/composeResources")
val generatedContentMarkdownDir = layout.buildDirectory.dir("generated/content/markdown")

// Each content platform name and the source set that gets its resources.
val contentPlatforms = mapOf("android" to "androidMain", "ios" to "iosMain", "web" to "wasmJsMain")

val generateContent = tasks.register<JavaExec>("generateContent") {
    inputs.dir(contentDir).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.dir(generatedContentDir)
    outputs.dir(generatedContentResourcesDir)
    outputs.dir(generatedContentMarkdownDir)
    classpath(contentGen)
    mainClass.set("io.scottmckenzie.brick.contentgen.MainKt")
    args(
        contentDir.asFile.absolutePath,
        generatedContentDir.get().asFile.absolutePath,
        generatedContentResourcesDir.get().asFile.absolutePath,
        generatedContentMarkdownDir.get().asFile.absolutePath,
        *contentPlatforms.keys.toTypedArray(),
    )
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    android {
        namespace = "io.scottmckenzie.brick.shared"
        compileSdk = 36
        minSdk = 24
        androidResources.enable = true
        withHostTest {}
    }

    iosArm64 {
        binaries.framework {
            baseName = "Shared"
            isStatic = false
        }
    }
    iosSimulatorArm64 {
        binaries.framework {
            baseName = "Shared"
            isStatic = false
        }
    }

    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(files(generatedContentDir).builtBy(generateContent))
        }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.materialIconsExtended)
            implementation(compose.components.resources)
            implementation(project(":userlocale"))
            implementation(project(":directive"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktoml.core)
            implementation(libs.jetbrains.markdown)
            implementation(libs.jetbrains.navigation.compose)
            implementation(libs.jetbrains.navigationevent.compose)
        }
        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.lifecycle.runtime.ktx)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.activity.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.io.core)
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose.resources {
    packageOfResClass = "io.scottmckenzie.brick.appresources"


    for ((platform, sourceSet) in contentPlatforms) {
        customDirectory(sourceSet, generateContent.map { generatedContentResourcesDir.get().dir(platform) })
    }
}

// Tests read config.toml and the generated content markdown from the project
// directory at runtime via a plain relative-path file read, not through the
// Kotlin/Java resource system -- so Gradle has no built-in way to see them as
// task inputs. Without this, up-to-date checks ignore them entirely and a
// stale PASS/FAIL gets replayed even after they change.
tasks.withType<Test>().configureEach {
    inputs.file(layout.projectDirectory.file("src/commonMain/composeResources/files/config.toml"))
    inputs.dir(generateContent.map { generatedContentMarkdownDir.get() })
}
