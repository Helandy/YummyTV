plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.androidTest) apply false
    alias(libs.plugins.baselineprofile) apply false
    alias(libs.plugins.kotlinAndroid) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.multiplatform) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.koinCompiler) apply false
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
}

ktlint {
    version.set(libs.versions.ktlint.engine.get())
    android.set(false)
    outputToConsole.set(true)
    ignoreFailures.set(false)
    filter {
        exclude { element ->
            val normalized = element.file.path.replace('\\', '/')
            normalized.contains("/build/") || normalized.contains("/generated/")
        }
    }
}

val detektSourceDirs = listOf(
    "app",
    "baselineprofile",
    "build-logic",
    "core",
    "desktopApp",
    "external",
    "feature",
    "iosShared",
    "source",
).map { layout.projectDirectory.dir(it) }
    .filter { it.asFile.isDirectory }

detekt {
    buildUponDefaultConfig.set(true)
    parallel.set(true)
    config.setFrom(layout.projectDirectory.file("config/detekt/detekt.yml"))
    baseline.set(layout.projectDirectory.file("config/detekt/baseline.xml"))
    source.setFrom(
        detektSourceDirs.map { dir ->
            fileTree(dir) {
                include("**/*.kt")
                exclude("**/build/**", "**/generated/**")
            }
        },
    )
}

tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
    reports {
        html.required.set(true)
        sarif.required.set(true)
    }
}
