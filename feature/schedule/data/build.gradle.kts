plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.data.schedule"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        withHostTest {}
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:schedule:domain"))
            implementation(project(":core:preferences:api"))
            implementation(project(":core:network:transport"))
            implementation(project(":core:storage:api"))
            implementation(project(":core:common"))
            implementation(project(":feature:catalog:domain"))
            implementation(libs.kotlinx.serialization.json)
            implementation(project(":feature:catalog:data"))
            implementation(libs.koinCore)
            implementation(project(":core:storage"))
            implementation(project(":core:preferences"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
    }
}
