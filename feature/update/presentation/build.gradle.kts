plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.update.presentation"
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
            implementation(libs.multiplatformRuntime)
            implementation(project(":core:error:api"))
            implementation(project(":core:common"))
            api(project(":core:mvi"))
            api(project(":feature:update:domain"))
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(libs.koinCore)
            implementation(project(":core:utils"))
            implementation(project(":core:analytics"))
            implementation(project(":core:navigation"))
            implementation(project(":feature:update:api"))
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
    packageOfResClass = "su.afk.yummy.tv.feature.update.resources"
}
