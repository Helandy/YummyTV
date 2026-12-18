plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.data.videodownload"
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
            implementation(project(":core:common"))
            implementation(project(":core:storage:api"))
            implementation(project(":core:preferences:api"))
            api(project(":feature:video-download:domain"))
            implementation(project(":core:network:transport"))
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        named("desktopMain") {
            dependencies {
                implementation(libs.koinCore)
                implementation(project(":feature:settings:domain"))
            }
        }
        androidMain.dependencies {
            implementation(libs.koinCore)
            implementation(project(":core:analytics"))
            implementation(project(":core:network"))
            implementation(project(":core:preferences"))
            implementation(project(":core:storage"))
            implementation(project(":core:utils"))
            implementation(project(":feature:player:domain"))
            implementation(project(":feature:video-download:api"))
            implementation(libs.androidx.core.ktx)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.work.runtime.ktx)
            implementation(libs.bundles.media3.player)
            implementation(libs.androidx.media3.datasource.okhttp)
            implementation(libs.media3.transformer)
            implementation(libs.okhttp)
            implementation(libs.kotlinx.serialization.json)
        }
        named("androidHostTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
            }
        }
    }
}
