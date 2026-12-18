plugins {
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.data.settings"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        withHostTest {}
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:settings:domain"))
            implementation(project(":feature:settings:api"))
        }
        named("desktopMain") {
            dependencies {
                implementation(libs.koinCore)
                implementation(project(":core:model"))
                implementation(project(":core:preferences"))
                implementation(libs.datastore.preferences.core)
                implementation(libs.okio)
            }
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
    }
}
