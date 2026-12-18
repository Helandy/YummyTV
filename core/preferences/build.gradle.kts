plugins {
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.core.preferences"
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
            implementation(libs.koinCore)
            api(project(":core:preferences:api"))
            api(project(":core:model"))
            implementation(project(":core:common"))
            implementation(libs.datastore.preferences.core)
            implementation(libs.okio)
        }
        named("desktopMain") {
            dependencies {
                implementation("net.java.dev.jna:jna-platform:${libs.versions.jna.get()}")
            }
        }
        androidMain.dependencies {
            implementation(project(":core:analytics"))
            implementation(project(":core:utils"))
            implementation(libs.datastore.preferences)
            implementation(libs.kotlinx.coroutines.android)
        }
        named("androidHostTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
            }
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
