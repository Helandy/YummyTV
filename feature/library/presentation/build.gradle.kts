plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.library.presentation"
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
            implementation(project(":feature:account:domain"))
            implementation(project(":feature:details:domain"))
            implementation(project(":feature:home:domain"))
            implementation(project(":feature:library:domain"))
            api(libs.kotlinx.collections.immutable)
            implementation(project(":core:preferences:api"))
            implementation(project(":core:common"))
            api(project(":core:paging"))
            api(libs.androidx.lifecycle.viewmodel)
            implementation(libs.multiplatformRuntime)
            implementation(project(":feature:catalog:domain"))
            implementation(libs.koinCore)
            implementation(project(":feature:library:api"))
            implementation(project(":core:navigation"))
            implementation(project(":core:preferences"))
            implementation(project(":feature:details:api"))
            implementation(project(":feature:player:api"))
            implementation(project(":feature:player:domain"))
            implementation(project(":feature:watching:domain"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        androidMain.dependencies {
            implementation(project(":core:analytics"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:utils"))
            implementation(libs.androidx.activity)
            implementation(libs.androidx.paging.runtime)
            implementation(libs.bundles.compose.presentation)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.coil.core)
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
    packageOfResClass = "su.afk.yummy.tv.feature.library.resources"
}
