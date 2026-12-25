package su.afk.yummy.tv.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

/** KMP-библиотека с целями Android, Desktop JVM и iOS и общим слоем `jvmMain`. */
class KmpLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        configureAndroidDesktopKmp(includeIos = true)
    }
}

/** KMP-библиотека только для Android и Desktop JVM (без целей iOS) с общим слоем `jvmMain`. */
class KmpJvmLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        configureAndroidDesktopKmp(includeIos = false)
    }
}

class MultiplatformComposePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply("org.jetbrains.compose")
        target.pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
    }
}

/** KMP Compose-библиотека для Android, Desktop JVM и iOS (включая ресурсы). */
class KmpComposeLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("yummytv.kmp.library")
        pluginManager.apply("yummytv.compose.multiplatform")
        extensions.configure<KotlinMultiplatformExtension> {
            extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
                androidResources.enable = true
            }
        }
    }
}

/** Чистая JVM-библиотека (Kotlin/JVM 21 без Android Gradle Plugin) для Android и Desktop. */
class JvmLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        pluginManager.apply("io.insert-koin.compiler.plugin")
        extensions.configure<KotlinJvmProjectExtension> {
            jvmToolchain(21)
        }
        enforceLayering()
    }
}

/** Конвенционный плагин для UI-модулей Desktop (Kotlin/JVM 21 + Compose Multiplatform). */
class DesktopComposeLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        pluginManager.apply("yummytv.compose.multiplatform")
        pluginManager.apply("io.insert-koin.compiler.plugin")
        extensions.configure<KotlinJvmProjectExtension> {
            jvmToolchain(21)
        }
        enforceLayering()
    }
}

/** Чистый Kotlin для Android/JVM и библиотек iOS без Android Gradle Plugin. */
class KmpDomainPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        pluginManager.apply("io.insert-koin.compiler.plugin")
        extensions.configure<KotlinMultiplatformExtension> {
            jvmToolchain(21)
            jvm()
            iosArm64()
            iosSimulatorArm64()
        }
        enforceLayering()
    }
}

@OptIn(ExperimentalKotlinGradlePluginApi::class)
private fun Project.configureAndroidDesktopKmp(includeIos: Boolean) {
    pluginManager.apply("org.jetbrains.kotlin.multiplatform")
    pluginManager.apply("com.android.kotlin.multiplatform.library")
    pluginManager.apply("io.insert-koin.compiler.plugin")
    extensions.configure<KotlinMultiplatformExtension> {
        jvmToolchain(21)
        applyDefaultHierarchyTemplate {
            common {
                group("jvm") {
                    withJvm()
                    withCompilations { it.target.platformType == KotlinPlatformType.androidJvm }
                }
            }
        }
        extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
            compileSdk {
                version = release(libs.versionInt("android-compileSdk")) {
                    minorApiLevel = libs.versionInt("android-compileSdkMinor")
                }
            }
            minSdk = libs.versionInt("android-minSdk")
        }
        jvm("desktop")
        if (includeIos) {
            iosArm64()
            iosSimulatorArm64()
        }
    }
    enforceLayering()
}
