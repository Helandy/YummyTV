plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.videodownload.presentation"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        withHostTest { isIncludeAndroidResources = true }
        androidResources.enable = true
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.compose.resources)
            api(project(":feature:video-download:domain"))
            implementation(project(":core:error:api"))
            api(project(":core:mvi"))
            implementation(project(":feature:details:domain"))
            implementation(project(":core:preferences:api"))
            implementation(project(":core:common"))
            api(libs.kotlinx.collections.immutable)
            implementation(libs.multiplatformRuntime)
            api(libs.androidx.lifecycle.viewmodel)
            implementation(project(":core:network:transport"))
            implementation(libs.koinCore)
            implementation(project(":feature:video-download:api"))
            implementation(project(":feature:watch-later:api"))
            implementation(project(":core:preferences"))
            implementation(project(":core:navigation"))
            implementation(project(":feature:details:api"))
            implementation(project(":feature:player:api"))
            implementation(project(":feature:player:domain"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        androidMain.dependencies {
            implementation(project(":core:deeplink:api"))
            implementation(project(":core:network"))
            implementation(project(":core:utils"))
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.kotlinx.coroutines.android)
        }
        named("androidHostTest") {
            dependencies {
                implementation(project(":core:testing"))
            }
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "su.afk.yummy.tv.feature.videodownload.resources"
}
