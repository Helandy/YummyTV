plugins {
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.commonscreen"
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
            implementation(project(":core:common"))
            implementation(project(":core:preferences:api"))
            api(libs.kotlinx.collections.immutable)
            implementation(libs.multiplatformRuntime)
            implementation(project(":core:error:api"))
            implementation(project(":core:model"))
            api(project(":core:mvi"))
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.koinCore)
            implementation(project(":core:navigation"))
            implementation(project(":feature:commonScreen:api"))
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(project(":core:koin-compose"))
            api(project(":core:analytics"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:network"))
            implementation(libs.coil.compose)
            implementation(libs.okhttp)
            implementation(libs.compose.ui)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.androidx.material.icons.core)
            implementation(libs.androidx.material.icons.extended)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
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
    packageOfResClass = "su.afk.yummy.tv.feature.commonscreen.resources"
}
