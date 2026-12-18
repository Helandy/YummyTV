plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.settings.presentation"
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
            implementation(project(":core:error:api"))
            implementation(project(":core:model"))
            api(project(":core:mvi"))
            implementation(project(":feature:update:domain"))
            implementation(project(":feature:video-download:domain"))
            implementation(project(":core:preferences:api"))
            implementation(project(":core:common"))
            api(project(":feature:settings:domain"))
            api(project(":feature:settings:api"))
            api(libs.kotlinx.collections.immutable)
            implementation(libs.multiplatformRuntime)
            api(libs.androidx.lifecycle.viewmodel)

            implementation(libs.koinCore)
            implementation(project(":feature:update:api"))
            implementation(project(":core:navigation"))
            implementation(project(":core:preferences"))
            implementation(project(":core:storage"))
            implementation(project(":feature:account:api"))
            implementation(project(":feature:library:api"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        androidMain.dependencies {
            implementation(project(":core:featuretoggle"))
            implementation(project(":core:analytics"))
            implementation(project(":core:tv"))
            implementation(project(":core:utils"))
            implementation(libs.androidx.lifecycle.viewmodelCompose)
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
    packageOfResClass = "su.afk.yummy.tv.feature.settings.resources"
}
