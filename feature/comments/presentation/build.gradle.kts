plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.comments.presentation"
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
            api(project(":core:mvi"))
            implementation(project(":core:common"))
            api(project(":core:paging"))
            api(libs.kotlinx.collections.immutable)
            implementation(project(":core:model"))
            api(project(":feature:comments:domain"))
            implementation(libs.koinCore)
            implementation(project(":core:navigation"))
            implementation(project(":feature:comments:api"))
            implementation(project(":feature:details:api"))
            implementation(project(":feature:posts:api"))
            implementation(project(":core:preferences"))
            implementation(project(":feature:account:api"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        androidMain.dependencies {
            implementation(libs.bundles.compose.presentation)
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(project(":core:utils"))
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
    packageOfResClass = "su.afk.yummy.tv.feature.comments.resources"
}
