plugins {
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.watchlater.presentation"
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
            api(project(":core:mvi"))
            api(libs.kotlinx.collections.immutable)
            api(project(":feature:watch-later:domain"))
            implementation(libs.koinCore)
            implementation(project(":core:navigation"))
            implementation(project(":feature:watch-later:api"))
            implementation(project(":feature:details:api"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        androidMain.dependencies {
            implementation(libs.bundles.compose.presentation)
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
