plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.community.presentation"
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
            implementation(libs.koinCore)
            api(libs.compose.resources)
            implementation(project(":core:common"))
            implementation(project(":core:navigation"))
            api(project(":feature:posts:domain"))
            api(project(":feature:bloggers:domain"))
            implementation(project(":feature:account:domain"))
            implementation(project(":feature:community:api"))
            implementation(project(":feature:posts:api"))
            implementation(project(":feature:bloggers:api"))
            implementation(project(":feature:messages:api"))
            implementation(project(":feature:pages:api"))
            implementation(project(":feature:glossary:api"))
            implementation(project(":feature:account:api"))
            implementation(project(":feature:reviews:api"))
            implementation(project(":feature:collection:api"))
            implementation(project(":feature:schedule:api"))
            implementation(project(":core:error:api"))
            implementation(project(":core:model"))
            api(project(":core:mvi"))
            api(libs.kotlinx.collections.immutable)
            api(libs.androidx.lifecycle.viewmodel)

        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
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
    packageOfResClass = "su.afk.yummy.tv.feature.community.resources"
}
