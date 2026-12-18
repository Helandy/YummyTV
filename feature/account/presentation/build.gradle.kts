plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.account.presentation"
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
            implementation(project(":feature:details:domain"))
            api(libs.compose.resources)
            api(libs.androidx.lifecycle.viewmodel)
            implementation(project(":feature:comments:domain"))
            implementation(project(":core:error:api"))
            api(project(":core:mvi"))
            implementation(project(":feature:account:domain"))
            implementation(project(":feature:home:domain"))
            implementation(project(":feature:collection:domain"))

            implementation(project(":core:preferences:api"))
            implementation(project(":core:common"))
            api(project(":core:paging"))
            implementation(libs.multiplatformRuntime)
            api(libs.kotlinx.collections.immutable)
            implementation(libs.koinCore)
            implementation(project(":feature:comments:api"))
            implementation(project(":core:navigation"))
            implementation(project(":core:preferences"))
            implementation(project(":feature:account:api"))
            implementation(project(":feature:collection:api"))
            implementation(project(":feature:details:api"))
            implementation(project(":feature:faq:api"))
            implementation(project(":feature:messages:api"))
            implementation(project(":feature:pages:api"))
            implementation(project(":feature:posts:api"))
            implementation(project(":feature:reviews:api"))
            implementation(project(":feature:settings:api"))
            implementation(project(":feature:player:domain"))
            implementation(project(":feature:video-download:api"))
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
    packageOfResClass = "su.afk.yummy.tv.feature.account.resources"
}
