plugins {
    `kotlin-dsl`
}

group = "su.afk.yummy.tv.buildlogic"

repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
}

dependencies {
    implementation(libs.desktopComposePlugin)
    implementation(libs.android.gradle.plugin)
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.compose.compiler.gradle.plugin)
    implementation(libs.ksp.gradle.plugin)
    implementation(libs.koin.compiler.gradle.plugin)
    implementation(libs.stability.analyzer.gradle.plugin)
    implementation(libs.baselineprofile.gradle.plugin)
    implementation(libs.ktlint.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("kmpDomain") {
            id = "yummytv.kmp.domain"
            implementationClass = "su.afk.yummy.tv.buildlogic.KmpDomainPlugin"
        }
        register("kmpLibrary") {
            id = "yummytv.kmp.library"
            implementationClass = "su.afk.yummy.tv.buildlogic.KmpLibraryPlugin"
        }
        register("kmpComposeLibrary") {
            id = "yummytv.kmp.compose.library"
            implementationClass = "su.afk.yummy.tv.buildlogic.KmpComposeLibraryPlugin"
        }
        register("kmpMobileCompose") {
            id = "yummytv.kmp.mobile.compose"
            implementationClass = "su.afk.yummy.tv.buildlogic.KmpMobileComposeLibraryPlugin"
        }
        register("kmpJvm") {
            id = "yummytv.kmp.jvm"
            implementationClass = "su.afk.yummy.tv.buildlogic.KmpJvmLibraryPlugin"
        }
        register("jvmLibrary") {
            id = "yummytv.jvm.library"
            implementationClass = "su.afk.yummy.tv.buildlogic.JvmLibraryPlugin"
        }
        register("desktopCompose") {
            id = "yummytv.desktop.compose"
            implementationClass = "su.afk.yummy.tv.buildlogic.DesktopComposeLibraryPlugin"
        }
        register("composeMultiplatform") {
            id = "yummytv.compose.multiplatform"
            implementationClass = "su.afk.yummy.tv.buildlogic.MultiplatformComposePlugin"
        }
        register("androidLibrary") {
            id = "yummytv.android.library"
            implementationClass = "su.afk.yummy.tv.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("androidLibraryCompose") {
            id = "yummytv.android.library.compose"
            implementationClass = "su.afk.yummy.tv.buildlogic.AndroidLibraryComposeConventionPlugin"
        }
        register("androidApplication") {
            id = "yummytv.android.application"
            implementationClass = "su.afk.yummy.tv.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("androidApplicationBaselineProfile") {
            id = "yummytv.android.application.baselineprofile"
            implementationClass = "su.afk.yummy.tv.buildlogic.AndroidApplicationBaselineProfileConventionPlugin"
        }
        register("baselineProfileTasks") {
            id = "yummytv.baselineprofile.tasks"
            implementationClass = "su.afk.yummy.tv.buildlogic.BaselineProfileTasksPlugin"
        }
        register("ktlint") {
            id = "yummytv.ktlint"
            implementationClass = "su.afk.yummy.tv.buildlogic.KtlintConventionPlugin"
        }
    }
}
