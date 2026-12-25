plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.player.presentation"
        withHostTest { isIncludeAndroidResources = true }
        androidResources.enable = true
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.compose.resources)
            api(project(":feature:player:api"))
            implementation(project(":feature:player:domain"))
            implementation(project(":core:common"))
            implementation(project(":core:error:api"))
            implementation(project(":core:model"))
            api(project(":core:mvi"))
            implementation(project(":core:navigation"))
            implementation(project(":core:network:transport"))
            api(project(":core:preferences"))
            implementation(project(":feature:account:domain"))
            implementation(project(":feature:details:api"))
            implementation(project(":feature:details:domain"))
            implementation(project(":feature:library:domain"))
            implementation(project(":feature:video-download:domain"))
            implementation(libs.koinCore)
            implementation(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.collections.immutable)
            implementation(libs.multiplatformRuntime)
        }
        named("desktopMain") {
            dependencies {
                api(project(":feature:player:desktop-engine"))
                implementation(project(":feature:settings:domain"))
                implementation(project(":source:dreamerscast:parser"))
            }
        }
        named("desktopTest") {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }
        named("androidMain") {
            dependencies {
                implementation(project(":core:analytics"))
                implementation(project(":core:deeplink:api"))
                implementation(project(":core:network"))
                implementation(project(":core:utils"))
                implementation(libs.androidx.core.ktx)
                implementation(libs.kotlinx.coroutines.android)
            }
        }
        named("androidHostTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
            }
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "su.afk.yummy.tv.feature.player.resources"
}
