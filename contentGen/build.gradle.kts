plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    implementation(project(":userlocale"))
    implementation(project(":directive"))
    testImplementation(kotlin("test"))
}

// Tests read the shipped content from disk, so Gradle must see it as an input.
tasks.test {
    inputs.dir("../shared/content")
}
