plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.catalog.presentation"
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
            api(project(":feature:catalog:domain"))
            implementation(project(":core:error:api"))
            api(project(":core:mvi"))
            implementation(project(":core:preferences:api"))
            implementation(project(":core:common"))
            api(project(":core:paging"))
            api(libs.kotlinx.collections.immutable)
            implementation(libs.multiplatformRuntime)
            api(libs.androidx.lifecycle.viewmodel)

            implementation(libs.koinCore)
            implementation(project(":feature:catalog:api"))
            implementation(project(":core:navigation"))
            implementation(project(":core:preferences"))
            implementation(project(":feature:details:api"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        androidMain.dependencies {
            implementation(project(":core:analytics"))
            implementation(project(":core:utils"))
            implementation(libs.androidx.paging.runtime)
            implementation(libs.bundles.compose.presentation)
            implementation(libs.compose.uiToolingPreview)
            api(libs.kotlinx.collections.immutable)
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
        }
        named("androidHostTest") {
            dependencies {
                implementation(libs.bundles.unit.test)
                implementation(project(":core:testing"))
            }
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "su.afk.yummy.tv.feature.catalog.resources"
}
