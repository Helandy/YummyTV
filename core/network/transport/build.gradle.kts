plugins {
    alias(libs.plugins.kotlinSerialization)
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.core.network.transport"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        withHostTest {}
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    sourceSets {
        named("androidHostTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
            }
        }
        commonMain.dependencies {
            api(libs.ktor.client.core)
            api(libs.ktor.client.contentNegotiation)
            api(libs.ktor.serialization.kotlinxJson)
            implementation(project(":core:common"))
            implementation(project(":core:preferences:api"))
        }
        androidMain.dependencies { implementation(libs.ktor.client.okhttp) }
        iosMain.dependencies { implementation(libs.ktor.client.darwin) }
        named("desktopMain") { dependencies { implementation(libs.ktor.client.cio) } }
    }
}
