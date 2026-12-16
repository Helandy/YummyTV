plugins {
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.core.error.api"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    sourceSets {
        commonMain.dependencies { api(project(":core:model")) }
        androidMain.dependencies { api(libs.jetbrains.navigation3.ui) }
    }
}
