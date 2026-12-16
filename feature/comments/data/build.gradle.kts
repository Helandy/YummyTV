plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.data.comments"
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
            implementation(project(":feature:comments:domain"))
            implementation(project(":core:common"))
            implementation(project(":core:storage:api"))
            implementation(libs.ktor.client.core)
            implementation(project(":feature:community:data"))
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.koinCore)
            implementation(project(":core:network:transport"))
            implementation(project(":core:storage"))
            implementation(project(":core:preferences"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        named("androidHostTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
            }
        }
    }
}
