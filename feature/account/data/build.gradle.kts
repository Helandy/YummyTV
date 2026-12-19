plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.data.account"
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
            implementation(project(":core:common"))
            implementation(project(":core:storage:api"))
            implementation(project(":core:preferences:api"))
            implementation(project(":feature:account:domain"))
            implementation(project(":core:network:transport"))
            implementation(libs.kotlinx.serialization.json)
            implementation(project(":core:model"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        androidMain { kotlin.srcDir("src/jvmMain/kotlin") }
        named("desktopMain") {
            kotlin.srcDir("src/jvmMain/kotlin")
            dependencies {
                implementation(libs.jmdns)
                implementation(libs.ktor.server.core)
                implementation(libs.ktor.server.cio)
                implementation(libs.ktor.server.contentNegotiation)
                implementation(libs.ktor.client.cio)
                implementation(libs.ktor.client.contentNegotiation)
                implementation(libs.ktor.serialization.kotlinxJson)
            }
        }
        androidMain.dependencies {
            implementation(project(":core:analytics"))
            implementation(project(":core:network"))
            implementation(project(":core:preferences"))
            implementation(project(":core:storage"))
            implementation(project(":core:utils"))
            implementation(libs.kotlinx.coroutines.playServices)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.cio)
            implementation(libs.ktor.client.contentNegotiation)
            implementation(libs.ktor.server.core)
            implementation(libs.ktor.server.cio)
            implementation(libs.ktor.server.contentNegotiation)
            implementation(libs.ktor.serialization.kotlinxJson)
            implementation(libs.play.services.auth.blockstore)
        }
        named("androidHostTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
                implementation(libs.ktor.client.mock)
            }
        }
    }
}
