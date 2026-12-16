plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.core.navigation"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:model"))
            implementation(libs.koinCore)
            implementation(libs.desktopFoundation)
            implementation(libs.desktopMaterial)
            api(libs.jetbrains.navigation3.ui)
        }
        androidMain.dependencies {
            implementation(libs.androidx.navigation3.viewmodel)
        }
    }
}
