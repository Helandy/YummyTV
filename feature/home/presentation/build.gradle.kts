plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.home.presentation"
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
            api(project(":feature:home:domain"))
            implementation(project(":core:error:api"))
            implementation(project(":core:model"))
            api(project(":core:mvi"))
            implementation(project(":feature:details:domain"))
            implementation(project(":feature:library:domain"))
            implementation(project(":feature:schedule:domain"))
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.koinCore)
            implementation(project(":feature:home:api"))
            implementation(project(":core:navigation"))
            implementation(project(":core:preferences"))
            implementation(project(":feature:catalog:api"))
            implementation(project(":feature:collection:api"))
            implementation(project(":feature:details:api"))
            implementation(project(":feature:player:api"))
            implementation(project(":feature:reviews:api"))
            implementation(project(":feature:schedule:api"))
            implementation(project(":feature:watching:domain"))
            implementation(project(":feature:update:domain"))
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(project(":core:analytics"))
            implementation(project(":core:deeplink:api"))
            implementation(project(":core:featuretoggle"))
            implementation(project(":core:tv:api"))
            implementation(project(":core:utils"))
            implementation(libs.bundles.compose.presentation)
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
    packageOfResClass = "su.afk.yummy.tv.feature.home.resources"
}
