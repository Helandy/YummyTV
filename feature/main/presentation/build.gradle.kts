plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.main.presentation"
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
            implementation(project(":core:network:transport"))
            implementation(project(":core:common"))
            implementation(project(":core:preferences:api"))
            api(libs.kotlinx.collections.immutable)
            implementation(libs.multiplatformRuntime)
            implementation(project(":core:error:api"))
            implementation(project(":core:model"))
            api(project(":core:mvi"))
            implementation(project(":feature:update:domain"))
            implementation(project(":feature:account:domain"))
            implementation(project(":feature:library:domain"))
            implementation(libs.koinCore)
            implementation(project(":core:navigation"))
            implementation(project(":core:preferences"))
            implementation(project(":feature:update:api"))
            implementation(project(":feature:account:api"))
            implementation(project(":feature:collection:api"))
            implementation(project(":feature:community:api"))
            implementation(project(":feature:home:api"))
            implementation(project(":feature:library:api"))
            implementation(project(":feature:posts:api"))
            implementation(project(":feature:schedule:api"))
            implementation(project(":feature:catalog:api"))
            implementation(project(":feature:playersetup:api"))
            implementation(project(":feature:settings:api"))
        }
        named("desktopMain") {
            dependencies {
                implementation(libs.androidx.lifecycle.viewmodel)
                implementation(project(":feature:home:domain"))
                api(project(":feature:settings:domain"))
                implementation(project(":feature:video-download:domain"))
            }
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(project(":core:analytics"))
            implementation(project(":core:featuretoggle"))
            implementation(project(":core:network"))
            implementation(project(":core:utils"))
            implementation(libs.bundles.compose.presentation)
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
    packageOfResClass = "su.afk.yummy.tv.feature.main.resources"
}
