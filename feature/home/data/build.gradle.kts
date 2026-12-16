plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.data.home"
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
            implementation(libs.koinCore)
            implementation(project(":feature:home:domain"))
            implementation(project(":core:common"))
            implementation(project(":core:network:transport"))
            implementation(project(":core:preferences"))
            implementation(project(":core:storage:api"))
            implementation(libs.ktor.client.core)
            implementation(project(":core:preferences:api"))
            implementation(project(":core:model"))
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        androidMain.dependencies {
            implementation(project(":core:network"))
            implementation(project(":core:error:api"))
            implementation(project(":core:tv:api"))
            implementation(project(":core:preferences"))
            implementation(project(":core:storage"))
        }
        named("androidHostTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test.network)
            }
        }
    }
}
