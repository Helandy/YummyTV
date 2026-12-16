plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.details.presentation"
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
            implementation(project(":core:preferences:api"))
            implementation(project(":feature:watch-later:domain"))
            implementation(project(":feature:video-download:domain"))
            implementation(project(":feature:library:domain"))
            implementation(project(":feature:catalog:domain"))
            implementation(project(":feature:bloggers:domain"))
            implementation(project(":feature:account:domain"))
            api(project(":feature:details:domain"))
            implementation(project(":core:common"))
            implementation(project(":core:error:api"))
            implementation(project(":core:model"))
            api(project(":core:mvi"))
            api(libs.kotlinx.collections.immutable)
            api(libs.androidx.lifecycle.viewmodel)
            implementation(libs.multiplatformRuntime)

            implementation(libs.koinCore)
            implementation(project(":core:navigation"))
            implementation(project(":core:preferences"))
            implementation(project(":feature:comments:api"))
            implementation(project(":feature:commonScreen:api"))
            implementation(project(":feature:bloggers:api"))
            implementation(project(":feature:catalog:api"))
            implementation(project(":feature:collection:api"))
            implementation(project(":feature:details:api"))
            implementation(project(":feature:player:api"))
            implementation(project(":feature:reviews:api"))
            implementation(project(":feature:player:domain"))
            implementation(project(":feature:video-download:api"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        androidMain.dependencies {
            implementation(project(":core:deeplink:api"))
            implementation(project(":core:analytics"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:utils"))
            implementation(libs.bundles.compose.presentation)
            implementation(libs.compose.uiToolingPreview)
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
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
    packageOfResClass = "su.afk.yummy.tv.feature.details.resources"
}
