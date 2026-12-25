plugins {
    id("yummytv.kmp.compose.library")
}

val appVersionName = providers.gradleProperty("yummytv.versionName").get()
val hasMovyModule = findProject(":source:movy:data") != null

val generateSettingsBuildInfo by tasks.registering {
    val version = appVersionName
    val hasMovy = hasMovyModule
    val outputDir = layout.buildDirectory.dir("generated/settingsBuildInfo/kotlin")
    inputs.property("version", version)
    inputs.property("hasMovy", hasMovy)
    outputs.dir(outputDir)
    doLast {
        val file = outputDir.get().file("su/afk/yummy/tv/feature/settings/ui/mobile/SettingsBuildInfo.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            package su.afk.yummy.tv.feature.settings.ui.mobile

            internal object SettingsBuildInfo {
                const val HAS_MOVY: Boolean = $hasMovy
                const val VERSION_NAME: String = "$version"
            }
            """.trimIndent() + "\n",
        )
    }
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.settings.ui.mobile"
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generateSettingsBuildInfo)
            dependencies {
                implementation(libs.koinCore)
                implementation(project(":core:koin-compose"))
                implementation(project(":core:common"))
                implementation(project(":core:designsystem"))
                implementation(project(":core:model"))
                implementation(project(":core:navigation"))
                implementation(project(":core:preferences"))
                implementation(project(":feature:settings:api"))
                implementation(project(":feature:settings:presentation"))
                implementation(project(":feature:settings:ui-common-android"))

                implementation(libs.kotlinx.collections.immutable)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.desktopFoundation)
                implementation(libs.desktopMaterial)
                implementation(libs.compose.material.icons.core)
                implementation(libs.compose.material.icons.extended)
                implementation(libs.compose.resources)
                implementation(libs.jetbrains.navigation3.ui)
                implementation(libs.androidx.lifecycle.runtimeCompose)
            }
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(project(":core:utils"))
            implementation(libs.androidx.core.ktx)
        }
    }
}
