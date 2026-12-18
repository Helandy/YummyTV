plugins {
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.player.desktopengine"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
        }
        named("desktopMain") {
            dependencies {
                implementation(libs.jna)
                implementation(libs.koinCore)
                implementation(project(":core:network:transport"))
                implementation(project(":feature:settings:domain"))
                implementation(project(":source:dreamerscast:parser"))
            }
        }
        named("desktopTest") {
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.kotlinx.coroutines.test)
                implementation(project(":core:network:transport"))
                implementation(project(":source:dreamerscast:parser"))
            }
        }
    }
}
