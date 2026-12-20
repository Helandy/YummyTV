plugins {
    id("yummytv.kmp.jvm")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.player.presentation"
        withHostTest { isIncludeAndroidResources = true }
        androidResources.enable = true
    }
    sourceSets {
        named("jvmMain") {
            dependencies {
                api(project(":feature:player:api"))
                implementation(project(":feature:player:domain"))
                implementation(project(":core:common"))
                implementation(libs.kotlinx.coroutines.core)
            }
        }
        named("desktopMain") {
            dependencies {
                implementation(project(":core:navigation"))
                api(project(":feature:player:desktop-engine"))
                implementation(libs.koinCore)
                implementation(project(":core:network:transport"))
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
                implementation(libs.koinCore)
                api(project(":core:preferences"))
                implementation(project(":core:analytics"))
                implementation(project(":core:deeplink:api"))
                implementation(project(":core:error:api"))
                implementation(project(":core:model"))
                implementation(project(":core:network"))
                api(project(":core:mvi"))
                implementation(project(":core:navigation"))
                implementation(project(":core:utils"))
                implementation(project(":feature:account:domain"))
                implementation(project(":feature:details:api"))
                implementation(project(":feature:details:domain"))
                implementation(project(":feature:library:domain"))
                implementation(project(":feature:video-download:domain"))
                implementation(libs.androidx.core.ktx)
                implementation(libs.kotlinx.coroutines.android)
                api(libs.kotlinx.collections.immutable)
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
