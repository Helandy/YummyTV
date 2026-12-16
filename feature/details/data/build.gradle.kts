plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.data.details"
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
            implementation(project(":feature:details:domain"))
            implementation(project(":core:preferences:api"))
            implementation(project(":core:network:transport"))
            implementation(project(":core:storage:api"))
            implementation(project(":core:common"))
            implementation(project(":core:model"))
            implementation(project(":feature:catalog:domain"))
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        androidMain.dependencies {
            implementation(project(":core:model"))
            implementation(project(":core:network"))
            implementation(project(":core:preferences"))
            implementation(project(":core:storage"))
            implementation(project(":core:utils"))
            implementation(libs.kotlinx.serialization.json)
        }
        named("androidHostTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test.network)
            }
        }
    }
}
