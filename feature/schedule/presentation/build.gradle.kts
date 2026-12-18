plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.schedule.presentation"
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
        androidMain { kotlin.srcDir("src/jvmMain/kotlin") }
        named("desktopMain") { kotlin.srcDir("src/jvmMain/kotlin") }
        commonMain.dependencies {
            api(libs.compose.resources)
            api(project(":feature:schedule:domain"))
            implementation(project(":core:error:api"))
            api(project(":core:mvi"))
            implementation(project(":feature:library:domain"))
            implementation(project(":core:preferences:api"))
            implementation(project(":core:common"))
            api(project(":core:paging"))
            api(libs.kotlinx.collections.immutable)
            implementation(libs.multiplatformRuntime)
            api(libs.androidx.lifecycle.viewmodel)
            implementation(project(":feature:catalog:domain"))
            implementation(libs.koinCore)
            implementation(project(":feature:schedule:api"))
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
            implementation(project(":core:deeplink:api"))
            implementation(project(":core:utils"))
            implementation(project(":core:analytics"))
            implementation(libs.bundles.compose.presentation)
            implementation(libs.compose.uiToolingPreview)
            api(libs.kotlinx.collections.immutable)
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
    packageOfResClass = "su.afk.yummy.tv.feature.schedule.resources"
}
